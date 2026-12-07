package com.justsomepren.gallery.data

import android.content.ContentValues
import android.content.Context
import android.provider.MediaStore
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebStorage
import androidx.annotation.VisibleForTesting
import androidx.core.content.FileProvider
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * The whole Google Photos library, read the same way the photos.google.com page reads it, with the
 * login from the app's own browser window. Google gives apps no official way to list the library,
 * so this can stop working when Google changes the page. It only reads and keeps small previews.
 */
object WebPhotos {
    data class Item(val key: String, val thumb: String, val taken: Long, val video: Boolean, val favorite: Boolean = false)
    data class Page(val items: List<Item>, val next: String?)
    data class Progress(
        val listed: Int = 0,
        val added: Int = 0,
        val failed: Int = 0,
        /** Why the last preview could not be saved. */
        val reason: String? = null,
        val done: Boolean = false,
        val error: String? = null,
    )

    val progress = MutableStateFlow<Progress?>(null)

    @VisibleForTesting
    var site = "https://photos.google.com"
    val login get() = "https://accounts.google.com/ServiceLogin?continue=" + URLEncoder.encode("$site/", "UTF-8")

    const val PAGE_SIZE = 500
    const val PHOTO = "https://photos.google.com/photo/"
    private const val PREVIEW = "=w300-h300"
    private const val PARALLEL = 8
    private const val GIVE_UP = 24

    /** Google refuses to sign in when the browser says it is a window inside an app. */
    fun agent(context: Context): String = WebSettings.getDefaultUserAgent(context).replace("; wv", "")

    fun signedIn() = CookieManager.getInstance().getCookie(site)?.contains("SID=") == true

    private var open: Pair<Long, WebSession>? = null

    /** Opening a visit downloads the whole page, so one is used again for a few minutes. */
    @Synchronized
    fun session(context: Context): WebSession {
        open?.takeIf { System.currentTimeMillis() - it.first < 10 * 60_000 }?.let { return it.second }
        val jar = CookieManager.getInstance()
        val session = WebSession(jar::getCookie, agent(context)) { url, cookie -> jar.setCookie(url, cookie) }
        open = System.currentTimeMillis() to session
        return session
    }

    /** The key Google Photos knows the photo by; only previews read from the page have one. */
    fun key(item: MediaItem): String? = item.link?.substringAfter(PHOTO, "")?.ifEmpty { null }

    /** One download per file at a time: the viewer and its read-ahead may ask for the same photo. */
    private val loading = java.util.concurrent.ConcurrentHashMap<String, kotlinx.coroutines.sync.Mutex>()

    /**
     * The photo loaded from Google Photos into the app's cache: as big as the screen, or as it was
     * uploaded when [original] (for zooming in). Only on Wi-Fi, unless the user asked for it on [overData].
     */
    suspend fun cached(
        context: Context,
        item: MediaItem,
        original: Boolean = false,
        overData: Boolean = false,
        /** False: only what is in the phone already, Google is not asked. */
        download: Boolean = true,
    ): File? =
        withContext(Dispatchers.IO) {
            val key = key(item) ?: return@withContext null
            // A video's original is a video, the viewer shows its picture only
            if (original && item.isVideo) return@withContext null
            val file = File(context.cacheDir, "cloud-full/$key-${if (original) "original" else "view"}.jpg")
            if (!file.exists() && (!download || (!overData && !onWifi(context)) || !signedIn())) return@withContext null
            val metrics = context.resources.displayMetrics
            val screen = maxOf(metrics.widthPixels, metrics.heightPixels)
            loading.getOrPut(file.path) { kotlinx.coroutines.sync.Mutex() }.withLock {
                runCatching { file.also { if (!it.exists()) session(context).fetch(key, item.isVideo, original, it, screen) } }.getOrNull()
            }
        }

    /** The photo or video as it was uploaded, as a file other apps can be given (e.g. for an Instagram story). */
    suspend fun original(context: Context, item: MediaItem, overData: Boolean = false): MediaItem = withContext(Dispatchers.IO) {
        val file = download(context, item, overData, File(context.cacheDir, "cloud-share/${item.name}"))
        item.copy(uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file), cloud = false)
    }

    /**
     * Brings the photo or video back into the phone as it was uploaded, into the camera folder with its
     * own name and date, so the preview gives way to it everywhere (albums too).
     */
    suspend fun saveToPhone(context: Context, item: MediaItem, overData: Boolean = false) = withContext(Dispatchers.IO) {
        val file = download(context, item, overData, File(context.cacheDir, "cloud-download/${item.name}"))
        val resolver = context.contentResolver
        val collection = if (item.isVideo) MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        else MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, item.name)
            put(MediaStore.MediaColumns.MIME_TYPE, item.mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "DCIM/Camera/")
            put(MediaStore.MediaColumns.DATE_TAKEN, item.date)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(collection, values) ?: throw IOException("Do telefonu nejde nic uložit")
        try {
            resolver.openOutputStream(uri)!!.use { out -> file.inputStream().use { it.copyTo(out) } }
            // Android reads the date from the file when it is done; the one from Google Photos is set again
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.DATE_TAKEN, item.date) }, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        } finally {
            file.delete()
        }
    }

    private suspend fun download(context: Context, item: MediaItem, overData: Boolean, file: File): File {
        if (!overData && !onWifi(context)) throw NotOnWifi()
        val key = key(item)
        if (key == null) {
            // Sent by this app: Google lets it download its own uploads
            val (account, id) = sentByApp(item) ?: throw IOException("„${item.name}“ jde otevřít jen v Google Fotkách")
            val token = GoogleAuth.silentToken(context, account, GoogleAuth.READ)
                ?: throw IOException("Účet $account je potřeba znovu přihlásit (Odesílání)")
            PhotosApi(context, token).original(id, item.isVideo, file)
            return file
        }
        if (!signedIn()) throw NeedsLogin()
        session(context).fetch(key, item.isVideo, original = true, file = file)
        return file
    }

    /** Account and Google id of a preview of a photo this app sent; the id is the end of its address. */
    fun sentByApp(item: MediaItem): Pair<String, String>? {
        val id = item.link?.substringAfter("/lr/photo/", "")?.ifEmpty { null } ?: return null
        return (item.account ?: return null) to id
    }

    /** Whether the photo can be had in full quality: read from the page, or sent by this app. */
    fun canDownload(item: MediaItem) = item.cloud && (key(item) != null || sentByApp(item) != null)

    /** Removes the login and everything else the browser window kept. */
    fun forgetLogin() {
        open = null
        CookieManager.getInstance().apply {
            removeAllCookies(null)
            flush()
        }
        WebStorage.getInstance().deleteAllData()
    }

    fun logout() {
        forgetLogin()
        progress.value = null
    }

    /**
     * Goes through the library from the newest photo and adds previews that are missing.
     * Skips photos that are in the phone ([onPhone]: name and minute); when one is deleted from the phone
     * later, the next run adds it. Previews of photos deleted in Google Photos are removed.
     */
    suspend fun sync(
        session: WebSession,
        library: CloudLibrary,
        names: WebNames,
        onPhone: Set<Pair<String, Long>>,
        stopped: () -> Boolean = { false },
        onFavorites: (Set<String>) -> Unit = {},
        onProgress: (Progress) -> Unit = {},
    ): Progress = coroutineScope {
        val seen = HashSet<String>()
        val account = session.email
        // By the same key the gallery uses for a photo: name and time
        val favorites = HashSet<String>()
        var progress = Progress()
        var next: String? = null
        do {
            val page = session.page(next)
            names.add(session.names(page.items.map { it.key }.filter { names[it] == null }))
            val missing = page.items.filter { item ->
                val name = names[item.key] ?: return@filter false
                seen += id(item)
                if (item.favorite) favorites += "$name|${item.taken}"
                !library.has(id(item)) && (name to item.taken / 60_000) !in onPhone
            }
            for (group in missing.chunked(PARALLEL)) {
                if (stopped()) return@coroutineScope progress
                val previews = group.map { async(Dispatchers.IO) { runCatching { session.preview(sized(it.thumb)) } } }.awaitAll()
                group.zip(previews).forEach { (item, preview) ->
                    val name = names[item.key]!!
                    val mime = Takeout.types[name.substringAfterLast('.', "").lowercase()] ?: if (item.video) "video/mp4" else "image/jpeg"
                    preview.onSuccess { library.add(CloudPhoto(id(item), item.taken, name, mime, account), it) }
                }
                val added = previews.count { it.isSuccess }
                val reason = previews.firstNotNullOfOrNull { it.exceptionOrNull() }?.message ?: progress.reason
                progress = progress.copy(added = progress.added + added, failed = progress.failed + group.size - added, reason = reason)
                // Nothing gets through: asking Google thousands of times more would not help
                if (progress.added == 0 && progress.failed >= GIVE_UP) throw IOException("Náhledy nejdou stáhnout: $reason")
            }
            progress = progress.copy(listed = progress.listed + page.items.size)
            onProgress(progress)
            next = page.next
        } while (next != null)
        // Another account read before keeps its previews; only this account's missing photos go
        if (account != null) library.setAccount(seen, account)
        library.remove(library.ids().filter { it.startsWith("web:") && it !in seen && library.accountOf(it).let { a -> a == null || a == account } })
        onFavorites(favorites)
        progress.copy(done = true)
    }

    private fun id(item: Item) = "web:${item.key}"

    /** The address ends with the size after "="; the page's own size is replaced by a small one. */
    private fun sized(thumb: String) = thumb.substringBefore('=') + PREVIEW

    /** One page of the library, as the page's "lcxiM" call returns it. */
    fun parsePage(data: JSONArray): Page {
        val list = data.optJSONArray(0) ?: JSONArray()
        val items = (0 until list.length()).mapNotNull { i ->
            val item = list.optJSONArray(i) ?: return@mapNotNull null
            val key = item.text(0) ?: return@mapNotNull null
            val thumb = item.optJSONArray(1)?.text(0) ?: return@mapNotNull null
            // The last field holds extras, this one only for videos
            val extras = item.optJSONObject(item.length() - 1)
            Item(key, thumb, item.optLong(2), extras?.has("76647426") == true, extras?.optJSONArray("163238866")?.optBoolean(0) == true)
        }
        return Page(items, data.text(1))
    }

    /** File names by photo key, as the page's "EWgK9e" call returns them. */
    fun parseNames(data: JSONArray): Map<String, String> {
        val list = data.optJSONArray(0)?.optJSONArray(1) ?: return emptyMap()
        return (0 until list.length()).mapNotNull { i ->
            val item = list.optJSONArray(i) ?: return@mapNotNull null
            val name = item.optJSONArray(1)?.text(3) ?: return@mapNotNull null
            (item.text(0) ?: return@mapNotNull null) to name
        }.toMap()
    }

}

// optString gives the text "null" for an empty field
internal fun JSONArray.text(index: Int): String? = if (isNull(index)) null else optString(index).ifEmpty { null }

/** The login into Google Photos is missing or has run out. */
class NeedsLogin : IOException("Přihlas se znovu do Google Fotek")

/** File names of photos seen before, so Google is asked for each only once. */
class WebNames(private val file: File) {
    private val names = HashMap<String, String>()

    init {
        if (file.exists()) file.forEachLine { line ->
            val parts = line.split('\t')
            if (parts.size == 2) names[parts[0]] = parts[1]
        }
    }

    operator fun get(key: String) = names[key]

    fun add(found: Map<String, String>) {
        if (found.isEmpty()) return
        val clean = found.mapValues { it.value.replace(Regex("[\t\n]"), " ") }
        names += clean
        file.appendText(clean.entries.joinToString("") { "${it.key}\t${it.value}\n" })
    }
}

/**
 * A signed-in visit of photos.google.com. [cookies] gives the login cookies for an address and [keep]
 * saves those an address sets; opening fails with [NeedsLogin] when Google does not see a signed-in user.
 */
class WebSession(
    private val cookies: (String) -> String?,
    private val agent: String,
    private val keep: (String, String) -> Unit = { _, _ -> },
) {
    private val home = String(read(get(WebPhotos.site + "/")))
    private val token = field("SNlM0e") ?: throw NeedsLogin()
    private val path = field("eptZe") ?: "/_/PhotosUi/"

    /** The signed-in account, as the page names it; null when the page does not say. */
    val email = field("oPEP7c")?.takeIf { '@' in it }
    private val query = listOf("source-path" to "/", "f.sid" to field("FdrFJe"), "bl" to field("cfb2h"), "pageId" to "none", "rt" to "c")
        .filter { it.second != null }
        .joinToString("") { "&${it.first}=${encode(it.second!!)}" }

    fun page(next: String?): WebPhotos.Page =
        WebPhotos.parsePage(call("lcxiM", JSONArray(listOf(next, null, WebPhotos.PAGE_SIZE, null, 1, 1)).toString()))

    fun names(keys: List<String>): Map<String, String> {
        if (keys.isEmpty()) return emptyMap()
        val wanted = JSONArray(keys.map { JSONArray(listOf(it)) })
        return WebPhotos.parseNames(call("EWgK9e", "[[[$wanted],[[$NAME_FIELDS]]]]"))
    }

    /** A small JPEG of the photo; fails when Google sends something else than a picture. */
    fun preview(url: String): ByteArray {
        val connection = get(url)
        val bytes = read(connection)
        return CloudLibrary.shrink(bytes)
            ?: throw IOException("Google místo obrázku poslal ${connection.contentType} (${connection.url.host}, ${bytes.size / 1024} kB)")
    }

    /**
     * Saves one photo to [file]: [screen] pixels on the longer side, or as it was uploaded when [original].
     * The page's "VrseUb" call gives the photo's current address.
     */
    fun fetch(key: String, video: Boolean, original: Boolean, file: File, screen: Int = 4096) {
        val url = address(key, video, original, screen)
        val connection = get(url)
        if (connection.responseCode !in 200..299) throw HttpException(connection.responseCode, connection.url.host)
        if (connection.contentType.orEmpty().startsWith("text/")) throw IOException("Google místo fotky poslal ${connection.contentType}")
        // Under another name first, so a download cut halfway is never taken for the photo
        val part = File(file.parentFile!!.apply { mkdirs() }, file.name + ".part")
        connection.inputStream.use { input -> part.outputStream().use { input.copyTo(it) } }
        part.renameTo(file)
    }

    /** Where Google has the photo now; the page's "VrseUb" call gives it. */
    fun address(key: String, video: Boolean, original: Boolean, screen: Int = 4096): String {
        val info = call("VrseUb", JSONArray(listOf(key, null, null, null, null)).toString())
        val base = info.optJSONArray(0)?.optJSONArray(1)?.text(0)?.substringBefore('=')
            ?: throw IOException("Google Fotky fotku nenašly")
        return when {
            // The screen's size is all the photo needs until zoomed in, and much quicker to load
            !original -> "$base=w$screen-h$screen"
            video -> info.text(1) ?: "$base=dv"
            else -> "$base=d"
        }
    }

    /** Headers a browser sends with it; the login cookies are added per address by the player. */
    val headers get() = mapOf("User-Agent" to agent, "Referer" to WebPhotos.site + "/")

    /**
     * Follows redirects by hand, as a browser does: each address gets its own cookies and those it sets
     * are kept. The pictures are on another address than the page and Google signs it in on the way.
     */
    private fun get(url: String): HttpURLConnection {
        var address = url
        repeat(10) {
            val connection = open(address).apply { instanceFollowRedirects = false }
            connection.headerFields.forEach { (name, values) ->
                if (name.equals("Set-Cookie", ignoreCase = true)) values.forEach { keep(address, it) }
            }
            val next = connection.getHeaderField("Location")
            if (connection.responseCode !in 300..399 || next == null) return connection
            address = URL(URL(address), next).toString()
        }
        throw IOException("Příliš mnoho přesměrování (${URL(address).host})")
    }

    /** One call of the page's own interface; the answer is wrapped in a line starting with "wrb.fr". */
    private fun call(id: String, data: String): JSONArray {
        val request = JSONArray().put(JSONArray().put(JSONArray(listOf(id, data, null, "generic"))))
        val connection = open("${WebPhotos.site}${path}data/batchexecute?rpcids=$id$query").apply {
            requestMethod = "POST"
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded;charset=UTF-8")
        }
        connection.outputStream.use { it.write("f.req=${encode(request.toString())}&at=${encode(token)}&".toByteArray()) }
        val line = String(read(connection)).lineSequence().firstOrNull { "wrb.fr" in it }
        val answer = runCatching { JSONArray(line).getJSONArray(0) }.getOrNull()
        if (answer == null || answer.isNull(2)) throw IOException("Google Fotky odpověděly jinak, než aplikace čeká ($id)")
        return JSONArray(answer.getString(2))
    }

    private fun field(name: String): String? =
        Regex("\"$name\":\"([^\"]*)\"").find(home)?.groupValues?.get(1)?.replace("\\/", "/")?.ifEmpty { null }

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 30_000
        readTimeout = 60_000
        setRequestProperty("User-Agent", agent)
        setRequestProperty("Referer", WebPhotos.site + "/")
        cookies(url)?.let { setRequestProperty("Cookie", it) }
    }

    private fun read(connection: HttpURLConnection): ByteArray {
        if (connection.responseCode !in 200..299) throw HttpException(connection.responseCode, connection.url.host)
        return connection.inputStream.use { it.readBytes() }
    }

    private fun encode(text: String) = URLEncoder.encode(text, "UTF-8")

    private companion object {
        // Which fields of a photo the page asks for; taken over as the page sends it
        val NAME_FIELDS = (List(24) { "null" } + "[]" + List(10) { "null" } + "[]").joinToString(",")
    }
}

/** Reads the library once after the login; tried again daily on Wi-Fi and when the app is opened until it gets through. */
class WebPhotosWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val context = applicationContext
        if (!Prefs.get(context).webPhotos.value || !onWifi(context)) return@withContext Result.success()
        runCatching {
            setForeground(
                context.progressNotice(
                    "web-photos", "Náhledy z Google Fotek", 3, "Načítám náhledy z Google Fotek", "Ukládám jen malé náhledy", 0, 0,
                    android.R.drawable.stat_sys_download,
                ),
            )
        }
        val library = CloudLibrary(context)
        if (library.repair()) CloudPhotos.version.value++
        val onPhone = MediaRepository(context).loadAll().map { it.name to it.date / 60_000 }.toSet()
        WebPhotos.progress.value = WebPhotos.Progress()
        val result = try {
            val session = WebPhotos.session(context)
            val names = WebNames(File(context.filesDir, "cloud/web-names.tsv"))
            WebPhotos.sync(session, library, names, onPhone, { isStopped }, Prefs.get(context)::googleFavorites) {
                WebPhotos.progress.value = it
                // New previews show up while the rest is still loading
                if (it.added > 0) CloudPhotos.version.value++
            }
        } catch (e: Exception) {
            WebPhotos.Progress(done = true, error = e.message?.take(120) ?: "Nepodařilo se načíst")
        }
        // The login is needed only until the whole library was read once
        if (result.done && result.error == null && !Prefs.get(context).webStay.value) {
            WebPhotos.forgetLogin()
            Prefs.get(context).setWebPhotos(false)
        }
        // Stopped halfway: the next run goes on, there is nothing to report
        WebPhotos.progress.value = result.takeIf { it.done }
        CloudPhotos.version.value++
        Result.success()
    }

    companion object {
        fun schedule(context: Context) = scheduleOnWifi<WebPhotosWorker>(context, "web-photos", 24, Prefs.get(context).webPhotos.value)
    }
}

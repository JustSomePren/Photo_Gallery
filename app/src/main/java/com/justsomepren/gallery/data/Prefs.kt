package com.justsomepren.gallery.data

import android.content.Context
import androidx.annotation.VisibleForTesting
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** A photo in an album, found by [key]; the id is kept only for reference. */
data class AlbumRef(val id: Long, val key: String)

data class CustomAlbum(val id: String, val name: String, val refs: List<AlbumRef>)

private fun MediaItem.ref() = AlbumRef(id, key)

/** A named shortcut to an app that uploads photos, e.g. "Shared cloud – Drive". */
data class UploadTarget(val name: String, val packageName: String, val activityName: String) {
    val appId get() = "$packageName/$activityName"
}

/** A photo this app put into Google Photos: the account, the item id there and the file size then. */
data class CloudCopy(val account: String, val mediaItemId: String, val size: Long)

/** A photo waiting to be uploaded to a Google account, optionally into an album. */
/** New camera photos taken since [since] go to [account] by themselves, over Wi-Fi only. */
data class CameraAuto(val account: String, val album: String?, val since: Long)

/** The event id of photos the camera rule queued. */
const val CAMERA_AUTO = "camera"

data class QueueItem(
    val key: String,
    val uri: String,
    val name: String,
    val mime: String,
    val account: String,
    val album: String?,
    /** Set when an auto-send event added it, so it can be taken back when the event changes. */
    val eventId: String? = null,
    val day: Long = 0,
) {
    val sentKey get() = "$account|$key"

    companion object {
        fun of(item: MediaItem, account: String, album: String?, eventId: String? = null) = QueueItem(
            item.key, item.uri.toString(), item.name, item.mime, account, album?.trim()?.ifBlank { null }, eventId, item.day,
        )
    }
}

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("gallery", Context.MODE_PRIVATE)

    /** An append-only file, so marking photos as sent stays cheap. */
    private val sentFile = File(context.filesDir, "sent.txt")
    private val sentLines = sentFile.takeIf { it.exists() }?.readLines().orEmpty().map { it.split('\t') }
    private val sent = sentLines.map { it[0] }.toMutableSet()

    /** Where each sent photo is in Google Photos: account|key → item id and file size at upload. */
    private val cloud = sentLines.filter { it.size >= 3 }
        .associate { it[0] to CloudCopy(it[0].substringBefore('|'), it[1], it[2].toLongOrNull() ?: -1) }
        .toMutableMap()

    private val albumList = Stored("albums", ::albumToJson, ::albumFromJson)
    private val targetList = Stored("targets", ::targetToJson, ::targetFromJson)
    private val eventList = Stored("events", ::eventToJson, ::eventFromJson)
    private val accountList = Stored("accounts", { JSONObject().put("email", it) }, { it.getString("email") })
    private val queueList = Stored("queue", ::queueToJson, ::queueFromJson)
    private val failedList = Stored("failed", ::queueToJson, ::queueFromJson)
    private val tripList = Stored("trips", ::tripToJson, ::tripFromJson)

    val albums = albumList.flow
    val targets = targetList.flow
    val events = eventList.flow
    val accounts = accountList.flow
    val queue = queueList.flow
    val failed = failedList.flow

    /** Trips found by "Najít výlety", waiting to be confirmed. */
    val trips = tripList.flow

    /** Places read / to read while searching for trips, otherwise null. */
    val tripSearch = MutableStateFlow<Pair<Int, Int>?>(null)

    val threshold = MutableStateFlow(sp.getInt("threshold", 70))

    val warmup = MutableStateFlow(sp.getBoolean("warmup", true))
    val calendarView = MutableStateFlow(sp.getBoolean("calendar", false))
    val gridColumns = MutableStateFlow(sp.getInt("gridColumns", 4))
    val calendarZoom = MutableStateFlow(sp.getInt("calendarZoom", CalendarZoom.MONTH))
    val mobileData = MutableStateFlow(sp.getBoolean("mobileData", false))

    /** Photos grouped by day (like most galleries) or only by month. */
    val groupByDay = MutableStateFlow(sp.getBoolean("groupByDay", true))
    val showCloud = MutableStateFlow(sp.getBoolean("showCloud", true))
    /** Previews in the Kalendář app, on their own: hiding them in the gallery keeps them there. */
    val calendarCloud = MutableStateFlow(sp.getBoolean("calendarCloud", true))
    val cloudWanted: Boolean get() = showCloud.value || calendarCloud.value

    /**
     * Nothing is loaded from Google Photos on its own (no full quality on opening, no reading ahead):
     * only what is tapped, so Google learns only about those. What was loaded before shows from the phone.
     */
    val privateViewing = MutableStateFlow(sp.getBoolean("privateViewing", false))

    fun setPrivateViewing(value: Boolean) = setBoolean(privateViewing, "privateViewing", value)

    /** Which places the photos tab shows ([PHONE], cloud accounts); empty shows everything. */
    val shownPlaces = MutableStateFlow(sp.getStringSet("shownPlaces", null).orEmpty().toSet())

    fun setShownPlaces(places: Set<String>) {
        shownPlaces.value = places
        sp.edit { putStringSet("shownPlaces", places) }
    }

    /** Signed in to Google Photos in the app's browser window, until the whole library was read once. */
    val webPhotos = MutableStateFlow(sp.getBoolean("webPhotos", false))

    /** The login stays after the library was read: new photos come daily, full quality loads in the viewer. */
    val webStay = MutableStateFlow(sp.getBoolean("webStay", false))

    /** Favorites among photos that are only in Google Photos, by [MediaItem.key]; the phone's own are marked in Android. */
    val cloudFavorites = MutableStateFlow(sp.getStringSet("cloudFavorites", null).orEmpty().toSet())

    /** "Odeslat hned" was tapped and its run has not finished yet. */
    val sendNowPending get() = sp.getBoolean("sendNowPending", false)

    fun setSendNowPending(value: Boolean) = sp.edit { putBoolean("sendNowPending", value) }

    /** Accounts whose Google login has to be confirmed again; saved, as the worker finds out while the app is closed. */
    val accountProblems = MutableStateFlow(sp.getStringSet("accountProblems", null).orEmpty().toSet())

    /** Photos the user removed from the queue; events do not add them again. */
    private val dismissed = sp.getStringSet("dismissed", null).orEmpty().toMutableSet()

    /**
     * Photos Google refused, per account (account|key); events never send them there again on their own,
     * only "Zkusit znovu" or picking them by hand does. Older entries without an account are dropped.
     */
    private val refused = sp.getStringSet("refused", null).orEmpty().filter { '@' in it || it.startsWith("${Braincell.ACCOUNT}|") }.toMutableSet()

    /** Done / total while the upload is running, otherwise null. */
    val uploading = MutableStateFlow<Pair<Int, Int>?>(null)

    val hasTargets get() = sp.contains("targets")

    fun setThreshold(value: Int) = setInt(threshold, "threshold", value)
    fun setWarmup(value: Boolean) = setBoolean(warmup, "warmup", value)
    fun setCalendarView(value: Boolean) = setBoolean(calendarView, "calendar", value)
    fun setGridColumns(value: Int) = setInt(gridColumns, "gridColumns", value.coerceIn(1, 14))
    fun setCalendarZoom(value: Int) = setInt(calendarZoom, "calendarZoom", value.coerceIn(CalendarZoom.YEAR, CalendarZoom.DAYS))
    fun setMobileData(value: Boolean) = setBoolean(mobileData, "mobileData", value)
    fun setGroupByDay(value: Boolean) = setBoolean(groupByDay, "groupByDay", value)

    fun setShowCloud(value: Boolean) = setBoolean(showCloud, "showCloud", value)
    fun setCalendarCloud(value: Boolean) = setBoolean(calendarCloud, "calendarCloud", value)
    fun setWebPhotos(value: Boolean) = setBoolean(webPhotos, "webPhotos", value)
    fun setWebStay(value: Boolean) = setBoolean(webStay, "webStay", value)

    fun setCloudFavorites(keys: Collection<String>, value: Boolean) =
        saveCloudFavorites(if (value) cloudFavorites.value + keys else cloudFavorites.value - keys.toSet())

    /**
     * Favorites as Google Photos has them [now]. Only what changed there since the last reading
     * changes here, so a heart given or taken in the gallery stays.
     */
    fun googleFavorites(now: Set<String>) {
        val before = sp.getStringSet("googleFavorites", null).orEmpty()
        saveCloudFavorites(cloudFavorites.value + (now - before) - (before - now))
        sp.edit { putStringSet("googleFavorites", now) }
    }

    private fun saveCloudFavorites(keys: Set<String>) {
        cloudFavorites.value = keys
        sp.edit { putStringSet("cloudFavorites", keys) }
    }

    // ---- Albums ----

    /** Returns the new album's id. */
    fun createAlbum(name: String, items: List<MediaItem> = emptyList()): String {
        val id = UUID.randomUUID().toString()
        albumList.update { it + CustomAlbum(id, name, items.map { item -> item.ref() }) }
        return id
    }

    fun deleteAlbum(id: String) = albumList.update { list -> list.filterNot { it.id == id } }

    fun addToAlbum(id: String, items: List<MediaItem>) = changeRefs(id) { refs ->
        (refs + items.map { it.ref() }).distinctBy { it.key }
    }

    fun removeFromAlbum(id: String, items: List<MediaItem>) = changeRefs(id) { refs ->
        val keys = items.map { it.key }.toSet()
        refs.filterNot { it.key in keys }
    }

    /** Albums from the first version used "name|date added" for photos without a capture date. */
    fun migrateKeys(media: List<MediaItem>) {
        val byId = media.associateBy { it.id }
        val migrated = albums.value.map { album ->
            album.copy(refs = album.refs.map { ref ->
                val item = byId[ref.id]
                if (item != null && ref.key != item.key && ref.key == "${item.name}|${item.date}") item.ref() else ref
            })
        }
        if (migrated != albums.value) albumList.update { migrated }
    }

    fun exportAlbums(): String = JSONArray(albums.value.map(::albumToJson)).toString(2)

    /** Returns how many albums were imported. Albums with the same id are replaced. */
    fun importAlbums(json: String): Int {
        val array = JSONArray(json)
        val imported = List(array.length()) { albumFromJson(array.getJSONObject(it)) }
        albumList.update { current -> current.filterNot { old -> imported.any { it.id == old.id } } + imported }
        return imported.size
    }

    /** Everything the app keeps, including which photos were already sent, so nothing goes twice. */
    fun exportAll(): String = Backup.export(sp, listOf(sentFile))

    /**
     * Accepts a full backup or an older file with albums only.
     * Returns true for a full backup; the app then has to start again to read it.
     */
    fun restore(json: String): Boolean {
        if (json.trimStart().startsWith("[")) {
            importAlbums(json)
            return false
        }
        Backup.restore(json, sp, listOf(sentFile))
        return true
    }

    private fun changeRefs(id: String, change: (List<AlbumRef>) -> List<AlbumRef>) = albumList.update { list ->
        list.map { if (it.id == id) it.copy(refs = change(it.refs)) else it }
    }

    // ---- Trips ----

    fun setTrips(found: List<TripProposal>) = tripList.update { found }

    fun renameTrip(id: String, name: String) = tripList.update { list -> list.map { if (it.id == id) it.copy(name = name) else it } }

    fun removeTrips(ids: Set<String>) = tripList.update { list -> list.filterNot { it.id in ids } }

    // ---- Share targets ----

    fun addTargets(new: List<UploadTarget>) = targetList.update { it + new }

    fun deleteTarget(target: UploadTarget) = targetList.update { it - target }

    // ---- Events ----

    fun saveEvent(event: Event) = eventList.update { list ->
        if (list.any { it.id == event.id }) list.map { if (it.id == event.id) event else it } else list + event
    }

    fun deleteEvent(event: Event) = eventList.update { list -> list.filterNot { it.id == event.id } }

    /** Replaces the vacations from the Kalendář app between [from] and [to] (epoch days). */
    fun syncLinked(from: Long, to: Long, linked: List<Event>) {
        val kept = events.value.filterNot { it.isLinked && it.overlaps(from, to) }
        val updated = (kept + linked).distinctBy { it.id }
        if (updated != events.value) eventList.update { updated }
    }

    // ---- Accounts ----

    /** Sending new camera photos by itself; null while switched off. */
    val cameraAuto = MutableStateFlow(
        sp.getString("cameraAuto", null)?.let { runCatching { JSONObject(it) }.getOrNull() }?.let {
            CameraAuto(it.getString("account"), it.optString("album").ifBlank { null }, it.getLong("since"))
        },
    )

    fun setCameraAuto(value: CameraAuto?) {
        cameraAuto.value = value
        sp.edit {
            if (value == null) remove("cameraAuto")
            else putString("cameraAuto", JSONObject().put("account", value.account).put("album", value.album.orEmpty()).put("since", value.since).toString())
        }
    }

    /** The account photos go to unless another one is picked. */
    val defaultAccount = MutableStateFlow(sp.getString("defaultAccount", null))

    /** The chosen default, or the first account while none is chosen. */
    val mainAccount: String? get() = defaultAccount.value?.takeIf { it in accounts.value } ?: accounts.value.firstOrNull()

    /** Without Braincell, which has no Google Photos to read. */
    val googleAccounts: List<String> get() = accounts.value - Braincell.ACCOUNT

    /** All accounts, the default first, as every account list shows them. */
    val accountsDefaultFirst: List<String> get() = listOfNotNull(mainAccount) + (accounts.value - setOfNotNull(mainAccount))

    fun setDefaultAccount(email: String) {
        defaultAccount.value = email
        sp.edit { putString("defaultAccount", email) }
    }

    fun addAccount(email: String) {
        accountList.update { (it + email).distinct() }
        setAccountProblem(email, false)
    }

    @Synchronized
    fun removeAccount(email: String) {
        accountList.update { it - email }
        queueList.update { list -> list.filterNot { it.account == email } }
        failedList.update { list -> list.filterNot { it.account == email } }
        setAccountProblem(email, false)
        // Events stop sending there too, otherwise the next refresh would queue everything again.
        eventList.update { list ->
            list.map { if (it.account == email) it.copy(autoSend = false, account = null, album = null) else it }
        }
    }

    fun setAccountProblem(email: String, problem: Boolean) {
        accountProblems.value = if (problem) accountProblems.value + email else accountProblems.value - email
        sp.edit { putStringSet("accountProblems", accountProblems.value) }
    }

    // ---- Upload queue ----

    fun isSent(item: QueueItem) = item.sentKey in sent

    /**
     * Adds what is not queued or sent yet; returns how many were added.
     * Photos that failed or that the user removed come back only when chosen by hand.
     */
    @Synchronized
    fun enqueue(items: List<QueueItem>, byHand: Boolean = true): Int {
        val queued = queue.value.associateBy { it.sentKey }
        // A photo listed as failed for an account counts as refused there too (it may have moved with its event).
        val failedKeys = failed.value.map { it.sentKey }.toSet()
        val connected = accounts.value.toSet()
        val new = items.distinctBy { it.sentKey }.filter {
            val waiting = queued[it.sentKey]
            it.account in connected && !isSent(it) && if (byHand) {
                // Picked by hand wins over an event's copy: it stays even if the event stops, in the chosen album.
                waiting != it
            } else {
                waiting == null && it.sentKey !in refused && it.sentKey !in failedKeys && it.sentKey !in dismissed
            }
        }
        if (new.isEmpty()) return 0
        if (byHand) {
            val keys = new.map { it.sentKey }.toSet()
            failedList.update { list -> list.filterNot { it.sentKey in keys } }
            dismissed.removeAll(keys)
            refused.removeAll(keys)
            sp.edit {
                putStringSet("dismissed", dismissed.toSet())
                putStringSet("refused", refused.toSet())
            }
        }
        val newKeys = new.map { it.sentKey }.toSet()
        queueList.update { list -> list.filterNot { it.sentKey in newKeys } + new }
        return new.size
    }

    /** Queues photos of active auto-send events, from their first to their last day. */
    @Synchronized
    fun collectAuto(media: List<MediaItem>): Int {
        val rules = events.value.filter { it.autoSend && it.account in accounts.value }
        val camera = cameraAuto.value?.takeIf { it.account in accounts.value }
        if (rules.isEmpty() && camera == null) return 0
        // Per account the most specific event decides the album, the same one the grid shows.
        // Previews of photos already in the cloud have nothing to send
        val wanted = media.filter { it.isCameraShot && !it.cloud }.flatMap { item ->
            val byEvents = rules.groupBy { it.account!! }.mapNotNull { (account, events) ->
                events.mostSpecific(item.day)?.let { QueueItem.of(item, account, it.album, it.id) }
            }
            // A new photo goes by the camera rule too, unless an event already sends it to that account
            val byCamera = camera?.takeIf { item.date >= it.since && byEvents.none { queued -> queued.account == it.account } }
                ?.let { QueueItem.of(item, it.account, it.album, CAMERA_AUTO) }
            byEvents + listOfNotNull(byCamera)
        }
        // Refused there before: list them as failed again, so "Zkusit znovu" can reach them.
        val listed = failed.value.map { it.sentKey }.toSet()
        val refusedAgain = wanted.filter { it.sentKey in refused && it.sentKey !in listed && !isSent(it) }
        if (refusedAgain.isNotEmpty()) failedList.update { (it + refusedAgain).distinctBy { item -> item.sentKey } }
        return enqueue(wanted, byHand = false)
    }

    /** Takes back photos an event added that it no longer sends (turned off, deleted, shortened, other account). */
    @Synchronized
    fun pruneAuto() {
        queueList.update { list -> list.filter { followEvent(it) == it } }
        // Failed photos follow the event's current account and album, or go when it no longer wants them.
        // A failed photo follows a new album, but not a new account: that account never refused it.
        failedList.update { list ->
            list.mapNotNull { item -> followEvent(item)?.takeIf { it.account == item.account } }.distinctBy { it.sentKey }
        }
    }

    /** The item as its event wants it now: same, moved to the current account/album, or null when not wanted. */
    private fun followEvent(item: QueueItem): QueueItem? {
        val id = item.eventId ?: return item
        if (id == CAMERA_AUTO) {
            val camera = cameraAuto.value?.takeIf { it.account in accounts.value } ?: return null
            return item.copy(account = camera.account, album = camera.album)
        }
        val event = events.value.firstOrNull { it.id == id } ?: return null
        if (!event.autoSend || event.account == null || !event.covers(item.day)) return null
        // A newer event inside this one takes these photos over.
        val sending = events.value.filter { it.autoSend && it.account == event.account }
        if (sending.mostSpecific(item.day) != event) return null
        return item.copy(account = event.account, album = event.album)
    }

    /** Points queued and failed photos at the current file with the same key (ids change on a reindex). */
    @Synchronized
    fun followFiles(byKey: Map<String, MediaItem>) {
        val follow = { item: QueueItem ->
            byKey[item.key]?.let { item.copy(uri = it.uri.toString(), name = it.name, mime = it.mime) } ?: item
        }
        queueList.update { it.map(follow) }
        failedList.update { it.map(follow) }
    }

    @Synchronized
    fun markSent(items: List<QueueItem>, ids: Map<String, String> = emptyMap(), sizes: Map<String, Long> = emptyMap()) {
        val keys = items.map { it.sentKey }
        sent += keys
        val lines = items.joinToString("") { item ->
            val id = ids[item.sentKey]
            if (id.isNullOrEmpty()) "${item.sentKey}\n" else {
                val size = sizes[item.key] ?: -1
                cloud[item.sentKey] = CloudCopy(item.account, id, size)
                "${item.sentKey}\t$id\t$size\n"
            }
        }
        sentFile.appendText(lines)
        removeFromQueue(items)
    }

    fun wasSent(key: String) = accounts.value.any { "$it|$key" in sent }

    /** The accounts this app has sent the photo to. */
    fun sentTo(key: String) = accounts.value.filter { "$it|$key" in sent }

    /** Copies of this photo the app put into Google Photos, in any account. */
    fun cloudCopies(key: String): List<CloudCopy> = accounts.value.mapNotNull { cloud["$it|$key"] }

    @Synchronized
    fun markFailed(items: List<QueueItem>) {
        refused += items.map { it.sentKey }
        sp.edit { putStringSet("refused", refused.toSet()) }
        failedList.update { (it + items).distinctBy { item -> item.sentKey } }
        removeFromQueue(items)
    }

    @Synchronized
    fun retryFailed() {
        val items = failed.value.mapNotNull(::followEvent)
        failedList.update { emptyList() }
        enqueue(items)
    }

    @Synchronized
    fun clearQueue() {
        dismissed += queue.value.map { it.sentKey }
        sp.edit { putStringSet("dismissed", dismissed.toSet()) }
        queueList.update { emptyList() }
    }

    /** Taken out of the queue by hand: events do not add them again, picking them by hand does. */
    @Synchronized
    fun dismiss(items: List<QueueItem>) {
        dismissed += items.map { it.sentKey }
        sp.edit { putStringSet("dismissed", dismissed.toSet()) }
        removeFromQueue(items)
    }

    /** Photos brought back from Google Photos are there already, so events do not send them again. */
    @Synchronized
    fun inCloudAlready(keys: List<String>) {
        dismissed += accounts.value.flatMap { account -> keys.map { "$account|$it" } }
        sp.edit { putStringSet("dismissed", dismissed.toSet()) }
    }

    /** How many photos this app sent to [account] so far. */
    fun sentCount(account: String) = sent.count { it.startsWith("$account|") }

    @Synchronized
    fun removeFromQueue(items: List<QueueItem>) {
        val keys = items.map { it.sentKey }.toSet()
        queueList.update { list -> list.filterNot { it.sentKey in keys } }
    }

    /** Where an unfinished upload can continue, per photo and account. */
    fun uploadSession(sentKey: String, size: Long): String? =
        sp.getString("upload|$sentKey", null)?.split('\n')?.takeIf { it.getOrNull(1) == size.toString() }?.first()

    fun setUploadSession(sentKey: String, url: String?, size: Long) =
        sp.edit { if (url == null) remove("upload|$sentKey") else putString("upload|$sentKey", "$url\n$size") }

    /** Google Photos album ids the app created, per account and title. */
    fun albumId(account: String, title: String): String? = sp.getString("albumId|$account|$title", null)

    fun setAlbumId(account: String, title: String, id: String?) =
        sp.edit { if (id == null) remove("albumId|$account|$title") else putString("albumId|$account|$title", id) }

    // ---- Storage helpers ----

    private fun setInt(flow: MutableStateFlow<Int>, key: String, value: Int) {
        flow.value = value
        sp.edit { putInt(key, value) }
    }

    private fun setBoolean(flow: MutableStateFlow<Boolean>, key: String, value: Boolean) {
        flow.value = value
        sp.edit { putBoolean(key, value) }
    }

    /** A list kept in memory as a flow and saved as JSON. */
    private inner class Stored<T>(
        private val key: String,
        private val toJson: (T) -> JSONObject,
        fromJson: (JSONObject) -> T,
    ) {
        val flow = MutableStateFlow(read(fromJson))

        @Synchronized
        fun update(change: (List<T>) -> List<T>) {
            flow.value = change(flow.value)
            sp.edit { putString(key, JSONArray(flow.value.map(toJson)).toString()) }
        }

        private fun read(fromJson: (JSONObject) -> T): List<T> {
            val array = JSONArray(sp.getString(key, null) ?: return emptyList())
            return List(array.length()) { fromJson(array.getJSONObject(it)) }
        }
    }

    private fun albumToJson(a: CustomAlbum) = JSONObject()
        .put("id", a.id)
        .put("name", a.name)
        .put("items", JSONArray(a.refs.map { JSONObject().put("id", it.id).put("key", it.key) }))

    private fun albumFromJson(o: JSONObject): CustomAlbum {
        val items = o.getJSONArray("items")
        val refs = List(items.length()) {
            val item = items.getJSONObject(it)
            AlbumRef(item.getLong("id"), item.getString("key"))
        }
        return CustomAlbum(o.getString("id"), o.getString("name"), refs)
    }

    private fun targetToJson(t: UploadTarget) = JSONObject()
        .put("name", t.name).put("pkg", t.packageName).put("activity", t.activityName)

    private fun targetFromJson(o: JSONObject) =
        UploadTarget(o.getString("name"), o.getString("pkg"), o.getString("activity"))

    private fun eventToJson(e: Event) = JSONObject()
        .put("id", e.id).put("name", e.name).put("color", e.color)
        .put("start", e.startDay).put("end", e.endDay)
        .put("auto", e.autoSend).put("account", e.account ?: "").put("album", e.album ?: "")
        .apply { if (e.linkedId != null) put("linkedId", e.linkedId).put("linkedBegin", e.linkedBegin) }

    private fun eventFromJson(o: JSONObject) = Event(
        id = o.getString("id"),
        name = o.getString("name"),
        color = o.getInt("color"),
        startDay = o.getLong("start"),
        endDay = o.getLong("end"),
        autoSend = o.getBoolean("auto"),
        account = o.getString("account").ifBlank { null },
        album = o.getString("album").ifBlank { null },
        linkedId = if (o.has("linkedId")) o.getLong("linkedId") else null,
        linkedBegin = if (o.has("linkedBegin")) o.getLong("linkedBegin") else null,
    )

    private fun tripToJson(t: TripProposal) = JSONObject()
        .put("id", t.id).put("name", t.name).put("start", t.startDay).put("end", t.endDay).put("photos", t.photos)
        .put("note", t.note)

    private fun tripFromJson(o: JSONObject) =
        TripProposal(o.getString("id"), o.getString("name"), o.getLong("start"), o.getLong("end"), o.getInt("photos"), o.optString("note"))

    private fun queueToJson(q: QueueItem) = JSONObject()
        .put("key", q.key).put("uri", q.uri).put("name", q.name).put("mime", q.mime)
        .put("account", q.account).put("album", q.album ?: "")
        .put("event", q.eventId ?: "").put("day", q.day)

    private fun queueFromJson(o: JSONObject) = QueueItem(
        key = o.getString("key"),
        uri = o.getString("uri"),
        name = o.getString("name"),
        mime = o.getString("mime"),
        account = o.getString("account"),
        album = o.getString("album").ifBlank { null },
        eventId = o.optString("event").ifBlank { null },
        day = o.optLong("day"),
    )

    companion object {
        @Volatile
        private var instance: Prefs? = null

        @VisibleForTesting
        fun reset() {
            instance = null
        }

        /** One shared instance, so the screens and the upload worker see the same data. */
        fun get(context: Context): Prefs = instance ?: synchronized(this) {
            instance ?: Prefs(context.applicationContext).also { instance = it }
        }
    }
}

/** How close the calendar is: a whole year, months, or each day with its photos. */
object CalendarZoom {
    const val YEAR = 0
    const val MONTH = 1
    const val DAYS = 2
}

package com.justsomepren.gallery.data

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Videos only in Google Photos play while they load: the player reads a little ahead and starts at once.
 * What was played stays in a cache on the phone (the longest unplayed goes first, at most [CACHE_BYTES]),
 * so a video played to the end plays again without asking Google anything.
 */
@OptIn(UnstableApi::class)
object CloudVideo {
    private const val CACHE_BYTES = 512L * 1024 * 1024

    /** Where the video is, what to send along, and a name for the cache that does not change with the address. */
    data class Stream(val url: String, val headers: Map<String, String>, val cacheKey: String, val withLogin: Boolean)

    @Volatile
    private var cache: SimpleCache? = null

    private fun cache(context: Context): SimpleCache = cache ?: synchronized(this) {
        cache ?: SimpleCache(
            File(context.cacheDir, "cloud-video"),
            LeastRecentlyUsedCacheEvictor(CACHE_BYTES),
            StandaloneDatabaseProvider(context),
        ).also { cache = it }
    }

    /** The login cookies of Google Photos, each only for the address it belongs to; no step down from HTTPS. */
    private val webClient by lazy {
        client(object : CookieJar {
            private val jar get() = android.webkit.CookieManager.getInstance()

            override fun loadForRequest(url: HttpUrl): List<Cookie> =
                jar.getCookie(url.toString())?.split(';')?.mapNotNull { Cookie.parse(url, it.trim()) }.orEmpty()

            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) =
                cookies.forEach { jar.setCookie(url.toString(), it.toString()) }
        })
    }

    /** Videos sent by this app go with the account's access, no cookies at all. */
    private val plainClient by lazy { client(CookieJar.NO_COOKIES) }

    private fun client(cookies: CookieJar) = OkHttpClient.Builder()
        .cookieJar(cookies)
        .followSslRedirects(false)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    /**
     * Where the video is: a video played whole before comes from the phone without a word to Google,
     * otherwise Google is asked for its current address (which works only for a while).
     */
    suspend fun stream(context: Context, item: MediaItem): Stream = withContext(Dispatchers.IO) {
        val cacheKey = "video:${item.key}"
        if (isCached(context, item)) return@withContext Stream("https://cache.invalid/$cacheKey", emptyMap(), cacheKey, withLogin = false)
        WebPhotos.key(item)?.let { key ->
            if (!WebPhotos.signedIn()) throw NeedsLogin()
            val session = WebPhotos.session(context)
            return@withContext Stream(session.address(key, video = true, original = true), session.headers, cacheKey, withLogin = true)
        }
        val (account, id) = WebPhotos.sentByApp(item) ?: throw IOException("Video jde přehrát jen v Google Fotkách")
        val token = GoogleAuth.silentToken(context, account, GoogleAuth.READ)
            ?: throw IOException("Účet $account je potřeba znovu přihlásit (Odesílání)")
        Stream(PhotosApi(context, token).address(id, video = true), mapOf("Authorization" to "Bearer $token"), cacheKey, withLogin = false)
    }

    fun canPlay(item: MediaItem) = item.cloud && item.isVideo && WebPhotos.canDownload(item)

    /** Reads from the cache first, from Google only what is missing, and keeps what it read. */
    fun dataSource(context: Context, stream: Stream): DataSource.Factory {
        val network = OkHttpDataSource.Factory(if (stream.withLogin) webClient else plainClient)
            .setDefaultRequestProperties(stream.headers)
        return CacheDataSource.Factory()
            .setCache(cache(context))
            .setUpstreamDataSourceFactory(network)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    /** Played to the end before, so all of it is in the phone. */
    fun isCached(context: Context, item: MediaItem): Boolean {
        val key = "video:${item.key}"
        val c = cache(context)
        val length = androidx.media3.datasource.cache.ContentMetadata.getContentLength(c.getContentMetadata(key))
        return length > 0 && c.isCached(key, 0, length)
    }

    /** Deletes the played videos from the phone. */
    fun clear(context: Context) {
        val c = cache(context)
        c.keys.toList().forEach(c::removeResource)
    }
}

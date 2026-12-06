package com.justsomepren.gallery.data

import android.os.Environment
import android.os.StatFs
import androidx.annotation.VisibleForTesting
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** How much the phone's photos and videos take, and how much room is left. */
data class PhoneSpace(val photos: Long, val videos: Long, val free: Long, val total: Long)

/** A Google account's storage, shared by Google Photos, Drive and Gmail. Null limit: unlimited. */
data class CloudSpace(val used: Long, val limit: Long?)

object Storage {
    fun phone(media: List<MediaItem>): PhoneSpace {
        val local = media.filterNot { it.cloud }
        val stat = StatFs(Environment.getDataDirectory().path)
        return PhoneSpace(
            photos = local.filterNot { it.isVideo }.sumOf { it.size },
            videos = local.filter { it.isVideo }.sumOf { it.size },
            free = stat.availableBytes,
            total = stat.totalBytes,
        )
    }

    @VisibleForTesting
    var aboutUrl = "https://www.googleapis.com/drive/v3/about?fields=storageQuota"

    /** Google tells it through Drive; the access allowed for it sees no files, only the numbers. */
    fun cloud(token: String): CloudSpace {
        val connection = (URL(aboutUrl).openConnection() as HttpURLConnection).apply {
            setRequestProperty("Authorization", "Bearer $token")
            connectTimeout = 15_000
            readTimeout = 15_000
        }
        if (connection.responseCode !in 200..299) throw HttpException(connection.responseCode, "storage")
        return parse(connection.inputStream.bufferedReader().use { it.readText() })
    }

    fun parse(json: String): CloudSpace {
        val quota = JSONObject(json).getJSONObject("storageQuota")
        return CloudSpace(quota.optString("usage").toLongOrNull() ?: 0, quota.optString("limit").toLongOrNull())
    }
}

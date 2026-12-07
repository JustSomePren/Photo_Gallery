package com.justsomepren.gallery.data

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CloudVideoTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun video(link: String?, account: String? = null) = MediaItem(
        id = -5, uri = Uri.parse("file:///preview.jpg"), mime = "video/mp4", isVideo = true, date = 1_000, dateTaken = 1_000,
        bucketId = -1, bucketName = "", isFavorite = false, name = "PXL_1.mp4", width = 0, height = 0, size = 0,
        relativePath = "", cloud = true, link = link, account = account,
    )

    @Test
    fun playsOnlyVideosItCanReach() {
        assertTrue(CloudVideo.canPlay(video(WebPhotos.PHOTO + "abc")))
        assertTrue(CloudVideo.canPlay(video("https://photos.google.com/lr/photo/xyz", "me@gmail.com")))
        // Picked by hand or from Takeout: no address the app may use
        assertFalse(CloudVideo.canPlay(video(null)))
    }

    @Test
    fun nothingInThePhoneBeforePlaying() {
        assertFalse(CloudVideo.isCached(context, video(WebPhotos.PHOTO + "abc")))
    }

    @Test(expected = IOException::class)
    fun withoutLoginItSaysSo() {
        runBlocking { CloudVideo.stream(context, video(WebPhotos.PHOTO + "abc")) }
    }
}

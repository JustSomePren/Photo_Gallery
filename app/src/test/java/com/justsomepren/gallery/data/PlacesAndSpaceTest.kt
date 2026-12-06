package com.justsomepren.gallery.data

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlacesAndSpaceTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun item(id: Long, cloud: Boolean = false, account: String? = null, day: LocalDate = LocalDate.of(2025, 7, 1)) = MediaItem(
        id = id, uri = Uri.parse("content://media/$id"), mime = "image/jpeg", isVideo = false,
        date = day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(), dateTaken = 0,
        bucketId = 1, bucketName = "Camera", isFavorite = false, name = "PXL_$id.jpg",
        width = 0, height = 0, size = id, relativePath = "DCIM/Camera/", cloud = cloud, account = account,
    )

    @Test
    fun onlyChosenPlacesShow() {
        val all = listOf(item(1), item(2, cloud = true, account = "a@gmail.com"), item(3, cloud = true, account = "b@gmail.com"), item(4, cloud = true))
        assertEquals(all, all.inPlaces(emptySet()))
        assertEquals(listOf(2L), all.inPlaces(setOf("cloud:a@gmail.com")).map { it.id })
        assertEquals(listOf(1L, 4L), all.inPlaces(setOf(PHONE, CLOUD_PREFIX)).map { it.id })
    }

    @Test
    fun cloudPreviewsRememberTheirAccount() {
        val library = CloudLibrary(context).apply { clear() }
        library.add(CloudPhoto("web:old", 1_000, "old.jpg", "image/jpeg"), byteArrayOf(1))
        library.add(CloudPhoto("web:new", 2_000, "new.jpg", "image/jpeg", "a@gmail.com"), byteArrayOf(1))
        library.setAccount(listOf("web:old", "web:new"), "b@gmail.com")

        // Read again from the file, as after a restart
        val again = CloudLibrary(context)
        assertEquals("b@gmail.com", again.accountOf("web:old"))
        assertEquals("a@gmail.com", again.accountOf("web:new"))
        assertEquals(setOf("cloud:a@gmail.com", "cloud:b@gmail.com"), again.asMediaItems(emptyList()).map { it.place }.toSet())
    }

    @Test
    fun accountStorageFromGoogle() {
        assertEquals(CloudSpace(5_000, 15_000), Storage.parse("""{"storageQuota":{"limit":"15000","usage":"5000"}}"""))
        assertNull(Storage.parse("""{"storageQuota":{"usage":"5000"}}""").limit)
    }

    @Test
    fun phoneSpaceCountsPhotosAndVideosApart() {
        val video = item(10).copy(isVideo = true)
        val space = Storage.phone(listOf(item(3), item(4), video, item(100, cloud = true)))
        assertEquals(7, space.photos)
        assertEquals(10, space.videos)
    }

    @Test
    fun instagramReadsAtLeastItsWidth() {
        assertEquals(1, Instagram.sampleFor(1500))
        assertEquals(2, Instagram.sampleFor(3072))
        assertEquals(1, Instagram.sampleFor(800))
    }

    @Test
    fun albumNameFromEventOrDates() {
        val trip = Event(name = "Chorvatsko", color = 0, startDay = LocalDate.of(2025, 7, 1).toEpochDay(), endDay = LocalDate.of(2025, 7, 10).toEpochDay())
        val inTrip = listOf(item(1), item(2, day = LocalDate.of(2025, 7, 3)))
        assertEquals("Chorvatsko", suggestAlbumName(inTrip, listOf(trip)))
        assertEquals(formatRange(LocalDate.of(2025, 7, 1).toEpochDay(), LocalDate.of(2025, 7, 3).toEpochDay()), suggestAlbumName(inTrip, emptyList()))
    }
}

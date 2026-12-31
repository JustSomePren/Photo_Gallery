package com.justsomepren.gallery.data

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.ProviderInfo
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.io.FileNotFoundException

@RunWith(RobolectricTestRunner::class)
class BraincellTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val realTrust = Braincell.trusted
    private val realToken = Braincell.driveToken
    private lateinit var braincell: FakeBraincell
    private lateinit var prefs: Prefs

    @Before
    fun setUp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        context.getSharedPreferences("gallery", Context.MODE_PRIVATE).edit().clear().commit()
        File(context.filesDir, "sent.txt").delete()
        Prefs.reset()
        prefs = Prefs.get(context)
        prefs.addAccount(Braincell.ACCOUNT)
        braincell = Robolectric.setupContentProvider(FakeBraincell::class.java, "cz.poznamky.gallery")
        shadowOf(context.packageManager).addOrUpdateProvider(ProviderInfo().apply {
            authority = "cz.poznamky.gallery"
            packageName = Braincell.PACKAGE
            name = "GalleryProvider"
        })
        Braincell.trusted = { true }
        // The test phone is neither on Wi-Fi nor charging
        prefs.setThreshold(0)
        prefs.setMobileData(true)
    }

    @After
    fun tearDown() {
        Braincell.trusted = realTrust
        Braincell.driveToken = realToken
    }

    private fun photos(count: Int, eventId: String? = null) = (1..count).map { n ->
        val file = File(context.cacheDir, "PXL_$n.jpg").apply { writeBytes(ByteArray(500 + n) { it.toByte() }) }
        QueueItem("PXL_$n.jpg|$n", Uri.fromFile(file).toString(), "PXL_$n.jpg", "image/jpeg", Braincell.ACCOUNT, "Chorvatsko", eventId)
    }.also { prefs.enqueue(it) }

    private fun send(items: List<QueueItem>) = runBlocking { TestListenableWorkerBuilder<UploadWorker>(context).build().sendToBraincell(items) {} }

    @Test
    fun photosArriveWholeAndOnlyOnce() {
        val items = photos(2)
        send(items)
        assertEquals(listOf("PXL_1.jpg", "PXL_2.jpg"), braincell.added.map { it.getString("name") })
        assertEquals("Chorvatsko", braincell.added.first().getString("album"))
        assertEquals(501L, braincell.added.first().getLong("size"))
        assertArrayEquals(File(context.cacheDir, "PXL_1.jpg").readBytes(), braincell.file("PXL_1.jpg|1").readBytes())
        assertTrue(prefs.queue.value.isEmpty() && items.all(prefs::isSent))
        assertEquals("Not proved to be in Google Photos, so they stay in the phone", emptyList<CloudCopy>(), prefs.cloudCopies(items[0].key))
        assertEquals(0, prefs.enqueue(items))
    }

    @Test
    fun fullBraincellLeavesTheRestInTheQueue() {
        braincell.room = 1
        val items = photos(3)
        send(items)
        assertEquals(items.drop(1), prefs.queue.value)
        assertTrue(prefs.failed.value.isEmpty())
    }

    @Test
    fun refusedPhotoIsListedAndADeletedOneForgotten() {
        val items = photos(2)
        braincell.accepts = false
        File(context.cacheDir, "PXL_2.jpg").delete()
        send(items)
        assertEquals(listOf(items[0]), prefs.failed.value)
        assertTrue(prefs.queue.value.isEmpty())
        // Remembered also after a restart, so an event does not send it again by itself
        Prefs.reset()
        assertEquals(0, Prefs.get(context).enqueue(items.take(1), byHand = false))
    }

    @Test
    fun mobileDataOnlyWhenAllowedAndNeverForNewPhotos() {
        prefs.setCameraAuto(CameraAuto(Braincell.ACCOUNT, null, 0))
        val (byHand, camera) = photos(2).let { it[0] to it[1].copy(eventId = CAMERA_AUTO) }
        prefs.clearQueue()
        prefs.enqueue(listOf(byHand, camera))
        send(listOf(byHand, camera))
        assertEquals(listOf(true, false), braincell.added.map { it.getBoolean("overData") })
    }

    @Test
    fun statusSaysWhatIsMissing() {
        assertEquals(Braincell.Status(null, CloudSpace(3, 15)), Braincell.status(context))
        braincell.problem = "Připoj Disk"
        assertEquals("Připoj Disk", Braincell.status(context).problem)
        Braincell.trusted = { false }
        assertFalse(Braincell.installed(context))
        assertTrue(Braincell.status(context).problem != null)
        assertTrue("Google Photos are not read from it", prefs.googleAccounts.isEmpty())
    }

    private fun lend(email: String?, caller: String = Braincell.PACKAGE): Bundle? {
        val link = Robolectric.setupContentProvider(LinkProvider::class.java, "com.justsomepren.gallery.link")
        shadowOf(link).setCallingPackage(caller)
        return link.call("drive", email, null)
    }

    @Test
    fun drivePassIsOnlyForBraincellAndConnectedAccounts() {
        prefs.addAccount("spolecny@gmail.com")
        Braincell.driveToken = { _, email -> "pass of $email" }
        assertArrayEquals(arrayOf("spolecny@gmail.com"), lend(null)!!.getStringArray("accounts"))
        assertEquals("pass of spolecny@gmail.com", lend("spolecny@gmail.com")!!.getString("token"))
        assertEquals("account", lend("cizi@gmail.com")!!.getString("refused"))
        assertEquals("account", lend(Braincell.ACCOUNT)!!.getString("refused"))
        assertEquals(null, lend("spolecny@gmail.com", caller = "cz.calendar"))
        Braincell.trusted = { false }
        assertEquals(null, lend("spolecny@gmail.com"))
    }

    @Test
    fun drivePassSaysWhyThereIsNone() {
        prefs.addAccount("spolecny@gmail.com")
        Braincell.driveToken = { _, _ -> null }
        assertEquals("login", lend("spolecny@gmail.com")!!.getString("refused"))
        Braincell.driveToken = { _, _ -> throw java.io.IOException() }
        assertEquals("offline", lend("spolecny@gmail.com")!!.getString("refused"))
    }
}

class FakeBraincell : ContentProvider() {
    val added = mutableListOf<Bundle>()
    var room = Int.MAX_VALUE
    var accepts = true
    var problem: String? = null

    fun file(key: String) = File(context!!.cacheDir, "braincell-${key.hashCode()}")

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (added.size >= room) throw FileNotFoundException("plno")
        return ParcelFileDescriptor.open(file(uri.lastPathSegment!!), ParcelFileDescriptor.parseMode("rwt"))
    }

    override fun call(method: String, arg: String?, extras: Bundle?) = Bundle().apply {
        if (method == "status") {
            putString("problem", problem)
            putLong("used", 3)
            putLong("limit", 15)
        } else {
            if (accepts) added += extras!!
            putBoolean("added", accepts)
        }
    }

    override fun onCreate() = true
    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?) = null
    override fun getType(uri: Uri) = null
    override fun insert(uri: Uri, values: ContentValues?) = null
    override fun update(uri: Uri, values: ContentValues?, s: String?, a: Array<out String>?) = 0
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
}

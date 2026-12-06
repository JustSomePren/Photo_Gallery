package com.justsomepren.gallery.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import androidx.core.content.FileProvider
import java.io.File

/**
 * Instagram keeps a photo as it is only when it is 1080 px wide; anything bigger it shrinks itself,
 * with visibly worse quality. So photos are made exactly that wide first, as a high quality JPEG.
 * Videos go as they are.
 */
object Instagram {
    const val PACKAGE = "com.instagram.android"
    const val WIDTH = 1080

    /** Instagram takes at most this many photos in one post. */
    const val MAX_ITEMS = 20

    /** Instagram's own share screens (post, story, chats…), named as Instagram names them. */
    fun targets(context: Context, items: List<MediaItem>): List<Pair<String, ComponentName>> {
        val pm = context.packageManager
        val intent = (if (items.size == 1) GooglePhotos.shareOne(items.single()) else GooglePhotos.shareIntent(items)).setPackage(PACKAGE)
        return pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0)).map {
            it.loadLabel(pm).toString() to ComponentName(it.activityInfo.packageName, it.activityInfo.name)
        }
    }

    fun isInstalled(context: Context) = context.packageManager.getLaunchIntentForPackage(PACKAGE) != null

    fun open(context: Context, items: List<MediaItem>, target: ComponentName) =
        context.startActivity(
            (if (items.size == 1) GooglePhotos.shareOne(items.single()) else GooglePhotos.shareIntent(items))
                .setComponent(target)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )

    /** Photos made [WIDTH] px wide in the app's cache (the GPS position is left out too); videos stay. */
    fun prepare(context: Context, items: List<MediaItem>): List<MediaItem> {
        val dir = File(context.cacheDir, "instagram").apply { deleteRecursively(); mkdirs() }
        return items.mapIndexed { index, item ->
            if (item.isVideo) return@mapIndexed item
            val file = File(dir, "${index}_${item.name.substringBeforeLast('.')}.jpg")
            file.outputStream().use { resize(decode(context, item)).compress(Bitmap.CompressFormat.JPEG, 95, it) }
            item.copy(uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file), mime = "image/jpeg")
        }
    }

    /** Read at about twice the final size, so the last step down stays sharp. */
    private fun decode(context: Context, item: MediaItem): Bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, item.uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetSampleSize(sampleFor(minOf(info.size.width, info.size.height)))
        }

    /** The largest halving that still leaves the shorter side at least [WIDTH] px. */
    fun sampleFor(shorterSide: Int): Int {
        var sample = 1
        while (shorterSide / (sample * 2) >= WIDTH) sample *= 2
        return sample
    }

    private fun resize(bitmap: Bitmap): Bitmap {
        if (bitmap.width <= WIDTH) return bitmap
        val height = (bitmap.height * WIDTH.toFloat() / bitmap.width).toInt()
        return Bitmap.createScaledBitmap(bitmap, WIDTH, height, true)
    }
}

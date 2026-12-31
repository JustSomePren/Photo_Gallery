package com.justsomepren.gallery.data

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.annotation.VisibleForTesting
import java.io.IOException
import kotlinx.coroutines.runBlocking

/**
 * The Braincell app of a couple. It takes photos from here, encrypts them and puts them on a shared Google Drive,
 * so both phones see them there. In the queue it is just another account; both apps check each other's signing key.
 */
object Braincell {
    const val ACCOUNT = "Braincell"
    const val PACKAGE = "cz.poznamky"
    private const val AUTHORITY = "cz.poznamky.gallery"
    private const val CERT = "374FF9987086010F6148D8EBCF45A975E6C7AC9B0B96E08BA2D21D1EC624F96D"

    /** What stands in the way (in words for the user, null when nothing) and how full its Drive is. */
    data class Status(val problem: String?, val space: CloudSpace?)

    @VisibleForTesting
    var trusted: (Context) -> Boolean = { context ->
        context.packageManager.hasSigningCertificate(
            PACKAGE, CERT.chunked(2).map { it.toInt(16).toByte() }.toByteArray(), PackageManager.CERT_INPUT_SHA256,
        )
    }

    /** Older versions of Braincell cannot take photos. */
    fun installed(context: Context) = context.packageManager.resolveContentProvider(AUTHORITY, 0) != null && trusted(context)

    fun isCaller(context: Context, pkg: String?) = pkg == PACKAGE && trusted(context)

    @VisibleForTesting
    var driveToken: suspend (Context, String) -> String? = { context, email ->
        GoogleAuth.silentToken(context, email, GoogleAuth.STORAGE, only = true)
    }

    /**
     * Without [email] the accounts to choose from. With it a pass to its Drive for an hour, good only for files these two apps
     * have put there. Neither the pass nor the files say anything about Google Photos or mail.
     */
    fun lendDrive(context: Context, email: String?) = Bundle().apply {
        val accounts = Prefs.get(context).let { prefs -> prefs.accountsDefaultFirst.filter { it in prefs.googleAccounts } }
        when (email) {
            null -> putStringArray("accounts", accounts.toTypedArray())
            !in accounts -> putString("refused", "account")
            else -> try {
                val token = runBlocking { driveToken(context, email) }
                if (token == null) putString("refused", "login") else putString("token", token)
            } catch (_: IOException) {
                putString("refused", "offline")
            }
        }
    }

    /** Asks Google for the free space, so never on the main thread. */
    fun status(context: Context): Status {
        if (!installed(context)) return Status("Braincell v telefonu není, nebo je to stará verze.", null)
        val answer = runCatching { context.contentResolver.call(AUTHORITY, "status", null, null) }.getOrNull()
            ?: return Status("Braincell neodpovídá, otevři ho a zkus to znovu.", null)
        val used = answer.getLong("used", -1)
        return Status(answer.getString("problem"), if (used < 0) null else CloudSpace(used, answer.getLong("limit", -1).takeIf { it >= 0 }))
    }

    /** True when Braincell has the photo, false when it refused it. IOException: it has no room right now. */
    fun send(context: Context, item: QueueItem, overData: Boolean): Boolean {
        val photo = context.contentResolver.openInputStream(originalUri(context, Uri.parse(item.uri)))!!
        val size = photo.use { input ->
            val target = Uri.Builder().scheme("content").authority(AUTHORITY).appendPath(item.key).build()
            val out = try {
                context.contentResolver.openOutputStream(target, "w")
            } catch (e: IOException) {
                // Not the same as a photo missing in the phone
                throw IOException("Braincell teď fotky nebere", e)
            } ?: throw IOException("Braincell teď fotky nebere")
            out.use { input.copyTo(it) }
        }
        val about = Bundle().apply {
            putString("name", item.name)
            putString("mime", item.mime)
            putString("album", item.album)
            putLong("size", size)
            putBoolean("overData", overData)
        }
        return context.contentResolver.call(AUTHORITY, "add", item.key, about)?.getBoolean("added") ?: throw IOException("Braincell neodpověděl")
    }
}

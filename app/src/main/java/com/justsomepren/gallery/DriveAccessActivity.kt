package com.justsomepren.gallery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.auth.api.identity.Identity
import com.justsomepren.gallery.data.Braincell
import com.justsomepren.gallery.data.GoogleAuth
import com.justsomepren.gallery.data.Prefs
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/** Shows only Google's own dialog. The answer says how it ended, Braincell then asks for the pass again. */
class DriveAccessActivity : ComponentActivity() {
    private val consent = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        finishWith(runCatching { Identity.getAuthorizationClient(this).getAuthorizationResultFromIntent(result.data) }.exceptionOrNull())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val email = intent.getStringExtra("email")
        if (!Braincell.isCaller(this, callingPackage) || email == null || email !in Prefs.get(this).googleAccounts) return finish()
        if (savedInstanceState != null) return
        lifecycleScope.launch {
            try {
                val result = Identity.getAuthorizationClient(this@DriveAccessActivity).authorize(GoogleAuth.request(email, GoogleAuth.STORAGE)).await()
                val dialog = result.pendingIntent
                if (result.hasResolution() && dialog != null) consent.launch(IntentSenderRequest.Builder(dialog.intentSender).build())
                else finishWith(null)
            } catch (e: Exception) {
                finishWith(e)
            }
        }
    }

    private fun finishWith(problem: Throwable?) {
        if (problem == null) setResult(RESULT_OK)
        else setResult(RESULT_CANCELED, intent.putExtra("problem", GoogleAuth.problem(problem)))
        finish()
    }
}

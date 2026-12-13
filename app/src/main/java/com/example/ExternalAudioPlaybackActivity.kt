package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import com.example.player.AudioPlaybackEngine
import com.example.player.ExternalAudioCacheHelper
import com.example.player.MediaPlaybackService

/**
 * Translucent, no-history handoff activity for Android "Open with Memorizer" intents from file
 * managers. Starts playback immediately in the background with a foreground media notification and
 * finishes right away so the user remains in their file manager.
 */
class ExternalAudioPlaybackActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleExternalAudioIntent(intent)
        finishSilently()
    }

    private fun handleExternalAudioIntent(incomingIntent: Intent?) {
        val audioUri = extractAudioUri(incomingIntent)
        if (audioUri == null) {
            Toast.makeText(
                applicationContext,
                getString(R.string.toast_unable_to_open_audio),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val displayName = ExternalAudioCacheHelper.resolveDisplayName(this, audioUri)
        val titleForToast = ExternalAudioCacheHelper.stripFileExtension(displayName)

        if (audioUri.scheme.equals("content", ignoreCase = true)) {
            runCatching {
                contentResolver.takePersistableUriPermission(
                    audioUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }

        // Open the descriptor while the Activity's temporary URI read grant is active so playback
        // remains reliable even after this handoff Activity finishes.
        val preOpenedPfd = if (audioUri.scheme.equals("content", ignoreCase = true)) {
            runCatching { contentResolver.openFileDescriptor(audioUri, "r") }.getOrNull()
        } else {
            null
        }

        // Start foreground playback service while this Activity is briefly foregrounded (Android 12–16 compliant).
        MediaPlaybackService.startForegroundPlayback(applicationContext)

        AudioPlaybackEngine.getInstance(applicationContext).playExternalAudioUri(
            uri = audioUri,
            preOpenedPfd = preOpenedPfd,
            displayName = displayName,
            mimeType = incomingIntent?.type
        )

        Toast.makeText(
            applicationContext,
            getString(R.string.toast_playing_from_file_manager, titleForToast),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun extractAudioUri(incomingIntent: Intent?): Uri? {
        if (incomingIntent == null) return null
        incomingIntent.data?.let { return it }
        val clip = incomingIntent.clipData
        if (clip != null && clip.itemCount > 0) {
            clip.getItemAt(0)?.uri?.let { return it }
        }
        return null
    }

    private fun finishSilently() {
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}

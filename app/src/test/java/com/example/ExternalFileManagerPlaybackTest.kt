package com.example

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Looper
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import com.example.player.AudioPlaybackEngine
import com.example.player.ExternalAudioCacheHelper
import com.example.player.MediaPlaybackService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ExternalFileManagerPlaybackTest {

    private fun createTempWav(dir: File, name: String): File {
        val outFile = File(dir, name)
        val sampleRate = 8000
        val numSamples = sampleRate // 1 second
        val dataSize = numSamples * 2
        val totalSize = 36 + dataSize
        FileOutputStream(outFile).use { fos ->
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
            header.put("RIFF".toByteArray(Charsets.US_ASCII))
            header.putInt(totalSize)
            header.put("WAVE".toByteArray(Charsets.US_ASCII))
            header.put("fmt ".toByteArray(Charsets.US_ASCII))
            header.putInt(16)
            header.putShort(1)
            header.putShort(1)
            header.putInt(sampleRate)
            header.putInt(sampleRate * 2)
            header.putShort(2)
            header.putShort(16)
            header.put("data".toByteArray(Charsets.US_ASCII))
            header.putInt(dataSize)
            fos.write(header.array())
            fos.write(ByteArray(dataSize))
        }
        return outFile
    }

    @Test
    fun openingFileManagerAudio_playsInBackgroundFinishesImmediatelyAndDoesNotClutterLibrary() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val tempAudio = createTempWav(app.filesDir, "Surah_Al_Fatihah.wav")
        val audioUri = Uri.fromFile(tempAudio)

        val engine = AudioPlaybackEngine.getInstance(app)
        val initialLibraryCount = engine.uiState.value.songs.size

        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(audioUri, "audio/wav")
        }

        val controller = Robolectric.buildActivity(ExternalAudioPlaybackActivity::class.java, viewIntent)
        val activity = controller.create().get()

        // Must finish immediately so user remains in their file manager
        assertTrue("ExternalAudioPlaybackActivity must finish immediately", activity.isFinishing)

        // Must start foreground media playback service for background audio
        val startedService = shadowOf(app).nextStartedService
        assertNotNull("Expected MediaPlaybackService to start for background playback", startedService)
        assertEquals(MediaPlaybackService::class.java.name, startedService.component?.className)
        assertEquals(MediaPlaybackService.ACTION_START_FOREGROUND, startedService.action)

        // Allow IO coroutine to finish preparing the temporary track
        Thread.sleep(150L)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(200L))

        val state = engine.uiState.value
        assertNotNull("Current song should be populated", state.currentSong)
        assertTrue(
            "Current song must be marked as a temporary external track",
            ExternalAudioCacheHelper.isExternalSong(state.currentSong)
        )
        assertEquals("Surah_Al_Fatihah", state.currentSong?.title)
        assertEquals(ExternalAudioCacheHelper.EXTERNAL_PLAYLIST_NAME, state.currentPlaylistName)
        assertTrue("Notification session should be visible", state.notificationSessionVisible)

        // Must NOT add the temporary external track to the saved library
        assertEquals(initialLibraryCount, state.songs.size)
        assertFalse(
            "External track must never be inserted into uiState.songs",
            state.songs.any { ExternalAudioCacheHelper.isExternalSong(it) }
        )

        tempAudio.delete()
    }

    @Test
    fun prepareExternalSong_stagesContentDescriptorToTempCacheAndCleansUp() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val sourceWav = createTempWav(app.filesDir, "Verse_Test.wav")
        val pfd = ParcelFileDescriptor.open(sourceWav, ParcelFileDescriptor.MODE_READ_ONLY)
        val fakeContentUri = Uri.parse("content://com.example.filemanager/external/Verse_Test.wav")

        val stagedSong = ExternalAudioCacheHelper.prepareExternalSong(
            context = app,
            sourceUri = fakeContentUri,
            preOpenedPfd = pfd,
            fallbackDisplayName = "Verse_Test.wav",
            mimeType = "audio/wav"
        )

        assertNotNull("Staged song should be resolved", stagedSong)
        assertTrue(ExternalAudioCacheHelper.isExternalSong(stagedSong))
        assertEquals("Verse_Test", stagedSong!!.title)
        val stagedFile = File(Uri.parse(stagedSong.uriString).path!!)
        assertTrue("Staged temp cache file should exist", stagedFile.exists() && stagedFile.length() > 0L)

        ExternalAudioCacheHelper.cleanupExternalCache(app)
        assertFalse("Temp cache file should be deleted on cleanup", stagedFile.exists())

        sourceWav.delete()
    }
}

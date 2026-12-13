package com.example.player

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.example.model.LocalSong
import java.io.File
import java.io.FileOutputStream

/**
 * Resolves and safely stages temporary audio files launched via Android "Open with Memorizer"
 * from external file managers without adding them to the user's saved library.
 */
object ExternalAudioCacheHelper {
    const val EXTERNAL_SONG_ID_PREFIX = "external_fm_"
    const val EXTERNAL_PLAYLIST_NAME = "File Manager"
    private const val CACHE_FILE_PREFIX = "memorizer_external_playback"

    fun isExternalSong(song: LocalSong?): Boolean =
        song?.id?.startsWith(EXTERNAL_SONG_ID_PREFIX) == true

    fun resolveDisplayName(context: Context, uri: Uri): String {
        var rawName = ""
        if (uri.scheme.equals("content", ignoreCase = true)) {
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) rawName = cursor.getString(idx).orEmpty()
                    }
                }
            }
        }
        if (rawName.isBlank()) {
            rawName = uri.lastPathSegment
                ?.substringAfterLast('/')
                ?.substringAfterLast(':')
                .orEmpty()
        }
        val cleaned = rawName.trim()
        return cleaned.ifBlank { "Audio Track" }
    }

    fun stripFileExtension(name: String): String {
        val trimmed = name.trim()
        val dotIndex = trimmed.lastIndexOf('.')
        return if (dotIndex > 0 && dotIndex < trimmed.length - 1) {
            trimmed.substring(0, dotIndex).ifBlank { trimmed }
        } else {
            trimmed.ifBlank { "Audio Track" }
        }
    }

    fun prepareExternalSong(
        context: Context,
        sourceUri: Uri,
        preOpenedPfd: ParcelFileDescriptor?,
        fallbackDisplayName: String?,
        mimeType: String?
    ): LocalSong? {
        val displayName = fallbackDisplayName?.takeIf { it.isNotBlank() }
            ?: resolveDisplayName(context, sourceUri)
        val fallbackTitle = stripFileExtension(displayName)

        val playableUri: Uri = if (sourceUri.scheme.equals("file", ignoreCase = true)) {
            closeQuietly(preOpenedPfd)
            val path = sourceUri.path ?: return null
            val file = File(path)
            if (!file.exists() || !file.canRead()) return null
            Uri.fromFile(file)
        } else {
            val stagedFile = stageContentToTempCache(
                context = context,
                sourceUri = sourceUri,
                preOpenedPfd = preOpenedPfd,
                displayName = displayName,
                mimeType = mimeType
            )
            if (stagedFile != null && stagedFile.exists() && stagedFile.length() > 0L) {
                Uri.fromFile(stagedFile)
            } else {
                // Fallback to direct URI if staging failed (e.g., unit test or custom scheme)
                sourceUri
            }
        }

        var title = fallbackTitle
        var artist = "File Manager"
        var album = ""
        var durationMs = 0L

        val retriever = MediaMetadataRetriever()
        try {
            if (playableUri.scheme.equals("file", ignoreCase = true) && !playableUri.path.isNullOrBlank()) {
                retriever.setDataSource(playableUri.path)
            } else {
                retriever.setDataSource(context, playableUri)
            }
            val metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            val metaArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            val metaAlbum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            val metaDuration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)

            if (!metaTitle.isNullOrBlank()) title = metaTitle.trim()
            if (!metaArtist.isNullOrBlank()) artist = metaArtist.trim()
            if (!metaAlbum.isNullOrBlank()) album = metaAlbum.trim()
            durationMs = metaDuration?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
        } finally {
            runCatching { retriever.release() }
        }

        return LocalSong(
            id = "${EXTERNAL_SONG_ID_PREFIX}${System.currentTimeMillis()}",
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs.coerceAtLeast(1000L),
            uriString = playableUri.toString(),
            isBuiltInSample = false,
            addedAt = System.currentTimeMillis(),
            folderName = EXTERNAL_PLAYLIST_NAME,
            lastPlayedAt = 0L
        )
    }

    fun cleanupExternalCache(context: Context) {
        runCatching {
            context.cacheDir?.listFiles()?.forEach { file ->
                if (file.isFile && file.name.startsWith(CACHE_FILE_PREFIX)) {
                    file.delete()
                }
            }
        }
    }

    private fun stageContentToTempCache(
        context: Context,
        sourceUri: Uri,
        preOpenedPfd: ParcelFileDescriptor?,
        displayName: String,
        mimeType: String?
    ): File? {
        val ext = resolveExtension(displayName, mimeType)
        val outFile = File(context.cacheDir, "${CACHE_FILE_PREFIX}_${System.nanoTime()}$ext")
        return try {
            val inputStream = if (preOpenedPfd != null) {
                ParcelFileDescriptor.AutoCloseInputStream(preOpenedPfd)
            } else {
                context.contentResolver.openInputStream(sourceUri)
            }
            if (inputStream == null) {
                closeQuietly(preOpenedPfd)
                return null
            }
            inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                    }
                    output.flush()
                }
            }
            // Remove older staged files after writing the new one cleanly
            runCatching {
                context.cacheDir?.listFiles()?.forEach { file ->
                    if (file.isFile && file.name.startsWith(CACHE_FILE_PREFIX) && file.name != outFile.name) {
                        file.delete()
                    }
                }
            }
            outFile
        } catch (_: Exception) {
            closeQuietly(preOpenedPfd)
            runCatching { outFile.delete() }
            null
        }
    }

    private fun resolveExtension(displayName: String, mimeType: String?): String {
        val fromName = displayName.substringAfterLast('.', "").lowercase()
            .takeIf { it.isNotBlank() && it.length <= 6 && it.all { ch -> ch.isLetterOrDigit() } }
        if (fromName != null) return ".$fromName"
        val fromMime = mimeType?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
            ?.takeIf { it.isNotBlank() }
        return if (fromMime != null) ".$fromMime" else ".audio"
    }

    private fun closeQuietly(pfd: ParcelFileDescriptor?) {
        if (pfd != null) {
            runCatching { pfd.close() }
        }
    }
}

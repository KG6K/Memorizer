package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.data.SongRepository
import com.example.model.AfterLoopAction
import com.example.model.FolderInfo
import com.example.model.LocalSong
import com.example.model.LoopConfig
import com.example.model.MainMenuTab
import com.example.model.Playlist
import com.example.model.RecentCollectionSession
import com.example.model.SortDirection
import com.example.model.SortOption
import com.example.model.songMatchesQuery
import com.example.model.sortAlbumEntries
import com.example.model.sortFolderGroups
import com.example.model.sortPlaylists
import com.example.model.sortSongs
import com.example.player.AudioPlaybackEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SearchSortAndRecentSessionTest {

    private fun sampleSong(
        id: String,
        title: String,
        artist: String = "Artist",
        album: String = "Album",
        durationMs: Long = 10_000L,
        addedAt: Long = 1_000L,
        folderName: String = "FolderA"
    ) = LocalSong(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        uriString = "content://media/external/audio/media/$id",
        addedAt = addedAt,
        folderName = folderName
    )

    @Test
    fun `songMatchesQuery matches title artist album and folder case-insensitively`() {
        val song = sampleSong(
            id = "1",
            title = "Surah Mulk",
            artist = "Mishary Alafasy",
            album = "Juz Tabarak",
            folderName = "Hifz_Track"
        )
        assertTrue(songMatchesQuery(song, "mulk"))
        assertTrue(songMatchesQuery(song, "afasy"))
        assertTrue(songMatchesQuery(song, "tabarak"))
        assertTrue(songMatchesQuery(song, "hifz"))
        assertFalse(songMatchesQuery(song, "baqarah"))
    }

    @Test
    fun `sortSongs supports Name DateAdded Duration and SongCount in Asc and Desc`() {
        val s1 = sampleSong("1", title = "Bravo", durationMs = 30_000L, addedAt = 200L)
        val s2 = sampleSong("2", title = "Alpha", durationMs = 10_000L, addedAt = 300L)
        val s3 = sampleSong("3", title = "Charlie", durationMs = 20_000L, addedAt = 100L)
        val list = listOf(s1, s2, s3)

        assertEquals(listOf("2", "1", "3"), sortSongs(list, SortOption.NAME, SortDirection.ASCENDING).map { it.id })
        assertEquals(listOf("3", "1", "2"), sortSongs(list, SortOption.NAME, SortDirection.DESCENDING).map { it.id })

        assertEquals(listOf("3", "1", "2"), sortSongs(list, SortOption.DATE_ADDED, SortDirection.ASCENDING).map { it.id })
        assertEquals(listOf("2", "1", "3"), sortSongs(list, SortOption.DATE_ADDED, SortDirection.DESCENDING).map { it.id })

        assertEquals(listOf("2", "3", "1"), sortSongs(list, SortOption.DURATION, SortDirection.ASCENDING).map { it.id })
        assertEquals(listOf("1", "3", "2"), sortSongs(list, SortOption.DURATION, SortDirection.DESCENDING).map { it.id })
    }

    @Test
    fun `sortFolderGroups Albums and Playlists honor all criteria`() {
        val a1 = sampleSong("a1", "A1", durationMs = 5_000L, addedAt = 500L, folderName = "Zeta", album = "BetaAlbum")
        val b1 = sampleSong("b1", "B1", durationMs = 20_000L, addedAt = 100L, folderName = "Alpha", album = "AlphaAlbum")
        val b2 = sampleSong("b2", "B2", durationMs = 20_000L, addedAt = 200L, folderName = "Alpha", album = "AlphaAlbum")

        val songsByFolder = mapOf(
            "Zeta" to listOf(a1),
            "Alpha" to listOf(b1, b2)
        )
        val folders = listOf(
            FolderInfo("Zeta", songCount = 1, totalDurationMs = 5_000L),
            FolderInfo("Alpha", songCount = 2, totalDurationMs = 40_000L)
        )

        assertEquals(
            listOf("Alpha", "Zeta"),
            sortFolderGroups(folders, songsByFolder, SortOption.NAME, SortDirection.ASCENDING).map { it.name }
        )
        assertEquals(
            listOf("Alpha", "Zeta"),
            sortFolderGroups(folders, songsByFolder, SortOption.DATE_ADDED, SortDirection.ASCENDING).map { it.name }
        )
        assertEquals(
            listOf("Zeta", "Alpha"),
            sortFolderGroups(folders, songsByFolder, SortOption.DATE_ADDED, SortDirection.DESCENDING).map { it.name }
        )
        assertEquals(
            listOf("Zeta", "Alpha"),
            sortFolderGroups(folders, songsByFolder, SortOption.SONG_COUNT, SortDirection.ASCENDING).map { it.name }
        )
        assertEquals(
            listOf("Alpha", "Zeta"),
            sortFolderGroups(folders, songsByFolder, SortOption.DURATION, SortDirection.DESCENDING).map { it.name }
        )

        val albumMap = mapOf(
            "BetaAlbum" to listOf(a1),
            "AlphaAlbum" to listOf(b1, b2)
        )
        assertEquals(
            listOf("AlphaAlbum", "BetaAlbum"),
            sortAlbumEntries(albumMap.entries.toList(), SortOption.SONG_COUNT, SortDirection.DESCENDING).map { it.key }
        )

        val songMap = mapOf("a1" to a1, "b1" to b1, "b2" to b2)
        val pl1 = Playlist(id = "p1", name = "Short", songIds = listOf("a1"), createdAt = 300L)
        val pl2 = Playlist(id = "p2", name = "Long", songIds = listOf("b1", "b2"), createdAt = 100L)
        assertEquals(
            listOf("p2", "p1"),
            sortPlaylists(listOf(pl1, pl2), songMap, SortOption.DURATION, SortDirection.DESCENDING).map { it.id }
        )
        assertEquals(
            listOf("p1", "p2"),
            sortPlaylists(listOf(pl1, pl2), songMap, SortOption.DATE_ADDED, SortDirection.DESCENDING).map { it.id }
        )
    }

    @Test
    fun `SongRepository persists sort preferences and recent sub-range sessions`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = SongRepository(app)

        repo.saveSortOption(SortOption.DURATION)
        repo.saveSortDirection(SortDirection.DESCENDING)
        assertEquals(SortOption.DURATION, repo.loadSortOption())
        assertEquals(SortDirection.DESCENDING, repo.loadSortDirection())

        val cfg = LoopConfig(
            repeatCount = 7,
            delaySeconds = 4,
            matchTrackDurationDelay = false,
            sectionStartMs = 1500L,
            sectionEndMs = 6000L,
            playbackSpeed = 1.25f,
            afterCompletionAction = AfterLoopAction.REPEAT_PLAYLIST
        )
        val session = RecentCollectionSession(
            key = "folder:Surahs",
            isPlaylist = false,
            name = "Surahs",
            folderName = "Surahs",
            songIds = listOf("c", "d", "e", "f"),
            lastSongId = "c",
            loopConfig = cfg,
            isSubSelection = true,
            lastPlayedAt = 9999L
        )
        repo.saveRecentSessions(listOf(session))

        val loaded = repo.loadRecentSessions()
        assertEquals(1, loaded.size)
        val restored = loaded.first()
        assertEquals("folder:Surahs", restored.key)
        assertEquals(listOf("c", "d", "e", "f"), restored.songIds)
        assertTrue(restored.isSubSelection)
        assertEquals(7, restored.loopConfig.repeatCount)
        assertEquals(4, restored.loopConfig.delaySeconds)
        assertEquals(1500L, restored.loopConfig.sectionStartMs)
        assertEquals(6000L, restored.loopConfig.sectionEndMs)
        assertEquals(1.25f, restored.loopConfig.playbackSpeed, 0.01f)
        assertEquals(AfterLoopAction.REPEAT_PLAYLIST, restored.loopConfig.afterCompletionAction)
    }

    @Test
    fun `AudioPlaybackEngine tracks C-to-F sub-selection and restores config on Recent play and open`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val songsAtoF = listOf("a", "b", "c", "d", "e", "f").map { label ->
            sampleSong(id = "song_$label", title = "Song $label", folderName = "PracticeFolder")
        }
        val otherSong = sampleSong(id = "song_other", title = "Other Track", folderName = "OtherFolder")
        val allSongs = songsAtoF + otherSong
        val repo = SongRepository(app)
        repo.saveSongs(allSongs)

        val engine = AudioPlaybackEngine.getInstance(app)
        try {
            // Allow AudioPlaybackEngine's initial async load on IO -> Main to finish
            val deadline = System.currentTimeMillis() + 3000L
            while (engine.uiState.value.songs.isEmpty() && System.currentTimeMillis() < deadline) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                Thread.sleep(25L)
            }
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

            val songsCtoF = songsAtoF.subList(2, 6)
            engine.playSelectedSongs(songs = songsCtoF, sourceFolderName = "PracticeFolder")
            engine.setRepeatCount(9)
            engine.setDelaySeconds(2)

            val folderSession = engine.uiState.value.recentSessions.firstOrNull { it.key == "folder:PracticeFolder" }
            assertNotNull(folderSession)
            assertTrue(folderSession!!.isSubSelection)
            assertEquals(listOf("song_c", "song_d", "song_e", "song_f"), folderSession.songIds)
            assertEquals(9, folderSession.loopConfig.repeatCount)
            assertEquals(2, folderSession.loopConfig.delaySeconds)

            engine.openFolderFromRecent("PracticeFolder")
            assertEquals(MainMenuTab.FOLDERS, engine.uiState.value.selectedTab)
            assertEquals("PracticeFolder", engine.uiState.value.expandedFolder)

            // Switch away to a standalone song and mutate loop config, then resume Recent folder session
            engine.selectSong(otherSong, autoPlay = false)
            engine.setRepeatCount(1)
            engine.setDelaySeconds(0)
            assertEquals(1, engine.uiState.value.loopConfig.repeatCount)

            engine.playRecentFolderSession("PracticeFolder")
            assertEquals(listOf("song_c", "song_d", "song_e", "song_f"), engine.uiState.value.customPlaybackQueue.map { it.id })
            assertEquals(9, engine.uiState.value.loopConfig.repeatCount)
            assertEquals(2, engine.uiState.value.loopConfig.delaySeconds)

            // Verify same behavior for a Playlist C-to-F sub-selection
            engine.createPlaylist("Hifz List", initialSongIds = songsAtoF.map { it.id })
            val createdPl = engine.uiState.value.playlists.first { it.name == "Hifz List" }
            engine.playSelectedSongs(
                songs = songsCtoF,
                sourcePlaylistId = createdPl.id,
                sourcePlaylistName = createdPl.name
            )
            engine.setRepeatCount(5)
            engine.setDelaySeconds(4)

            engine.selectSong(otherSong, autoPlay = false)
            engine.setRepeatCount(2)
            engine.setDelaySeconds(1)

            engine.playRecentPlaylistSession(createdPl.id)
            assertEquals(listOf("song_c", "song_d", "song_e", "song_f"), engine.uiState.value.customPlaybackQueue.map { it.id })
            assertEquals(5, engine.uiState.value.loopConfig.repeatCount)
            assertEquals(4, engine.uiState.value.loopConfig.delaySeconds)

            engine.openPlaylistFromRecent(createdPl.id)
            assertEquals(MainMenuTab.PLAYLISTS, engine.uiState.value.selectedTab)
            assertEquals(createdPl.id, engine.uiState.value.expandedPlaylistId)
        } finally {
            engine.stopAndReleaseForTaskRemoved()
        }
    }

    @Test
    fun `sortSongs uses natural number ordering for non-padded and zero-padded track names`() {
        val tracks = listOf(
            sampleSong("t27", title = "Track 27"),
            sampleSong("t2", title = "Track 2"),
            sampleSong("t10", title = "Track 10"),
            sampleSong("t1", title = "Track 1"),
            sampleSong("t3", title = "Track 3")
        )
        assertEquals(
            listOf("t1", "t2", "t3", "t10", "t27"),
            sortSongs(tracks, SortOption.NAME, SortDirection.ASCENDING).map { it.id }
        )
        assertEquals(
            listOf("t27", "t10", "t3", "t2", "t1"),
            sortSongs(tracks, SortOption.NAME, SortDirection.DESCENDING).map { it.id }
        )
    }

    @Test
    fun `folder playlist and album playback strictly follow active sort order instead of raw storage order`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        // Simulate Android 11 SAF / MediaStore modified-order list where Track 1 is right next to Track 27!
        val scrambledNumbers = listOf(
            1, 27, 14, 5, 30, 2, 19, 8, 3, 25,
            11, 4, 28, 6, 22, 9, 17, 7, 13, 10,
            29, 12, 24, 15, 26, 16, 20, 18, 21, 23
        )
        val folderSongs = scrambledNumbers.mapIndexed { storageIdx, num ->
            sampleSong(
                id = "ayah_$num",
                title = "Ayah $num",
                album = "Surah Mulk",
                durationMs = (10_000L + num * 500L),
                addedAt = 50_000L - storageIdx * 100L, // modified order != name order
                folderName = "067_Mulk"
            )
        }
        val repo = SongRepository(app)
        repo.saveSongs(folderSongs)
        repo.saveSortOption(SortOption.NAME)
        repo.saveSortDirection(SortDirection.ASCENDING)

        val engine = AudioPlaybackEngine.getInstance(app)
        try {
            val deadline = System.currentTimeMillis() + 3000L
            while (engine.uiState.value.songs.size < 30 && System.currentTimeMillis() < deadline) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                Thread.sleep(25L)
            }
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

            // Play folder sorted by Name ASC: must advance 1 -> 2 -> 3 (never jumping to 27!)
            engine.setSortOption(SortOption.NAME)
            engine.setSortDirection(SortDirection.ASCENDING)
            engine.playFolder("067_Mulk")
            assertEquals("ayah_1", engine.uiState.value.currentSong?.id)

            engine.playNextSong()
            assertEquals("ayah_2", engine.uiState.value.currentSong?.id)

            engine.playNextSong()
            assertEquals("ayah_3", engine.uiState.value.currentSong?.id)

            engine.playPreviousSong()
            assertEquals("ayah_2", engine.uiState.value.currentSong?.id)

            // Change sort direction mid-playback to Name DESC: next track from Ayah 2 must be Ayah 1
            engine.setSortDirection(SortDirection.DESCENDING)
            engine.playNextSong()
            assertEquals("ayah_1", engine.uiState.value.currentSong?.id)

            // Resume via Recent Folder card while sorted by Name DESC: must start at Ayah 30 -> Ayah 29
            engine.playRecentFolderSession("067_Mulk")
            assertEquals("ayah_30", engine.uiState.value.currentSong?.id)
            engine.playNextSong()
            assertEquals("ayah_29", engine.uiState.value.currentSong?.id)

            // Verify Album playback context ("Album: Surah Mulk") also respects current sort order
            engine.setSortOption(SortOption.NAME)
            engine.setSortDirection(SortDirection.ASCENDING)
            val ayah1 = engine.uiState.value.songs.first { it.id == "ayah_1" }
            engine.selectSong(ayah1, playlistName = "Album: Surah Mulk", folderName = "067_Mulk", autoPlay = false)
            engine.playNextSong()
            assertEquals("ayah_2", engine.uiState.value.currentSong?.id)

            // Verify Playlist playback also respects current sort order
            engine.createPlaylist(
                name = "Scrambled Playlist",
                initialSongIds = listOf("ayah_27", "ayah_3", "ayah_1", "ayah_2")
            )
            val pl = engine.uiState.value.playlists.first { it.name == "Scrambled Playlist" }
            engine.playPlaylist(pl)
            assertEquals("ayah_1", engine.uiState.value.currentSong?.id)
            engine.playNextSong()
            assertEquals("ayah_2", engine.uiState.value.currentSong?.id)
            engine.playNextSong()
            assertEquals("ayah_3", engine.uiState.value.currentSong?.id)
            engine.playNextSong()
            assertEquals("ayah_27", engine.uiState.value.currentSong?.id)
        } finally {
            engine.stopAndReleaseForTaskRemoved()
        }
    }

    @Test
    fun `app Typography uses Android native system font across all styles`() {
        assertEquals(androidx.compose.ui.text.font.FontFamily.Default, com.example.ui.theme.PlusJakartaSansFamily)
        assertEquals(androidx.compose.ui.text.font.FontFamily.Default, com.example.ui.theme.JetBrainsMonoFamily)
        assertEquals(androidx.compose.ui.text.font.FontFamily.Default, com.example.ui.theme.Typography.titleLarge.fontFamily)
        assertEquals(androidx.compose.ui.text.font.FontFamily.Default, com.example.ui.theme.Typography.bodyMedium.fontFamily)
        assertEquals(androidx.compose.ui.text.font.FontFamily.Default, com.example.ui.theme.Typography.labelSmall.fontFamily)
    }

    @Test
    fun `auto-advancing between songs waits the same pause delay while keeping finished song shown and manual Next stays instant`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val songs = listOf(
            sampleSong("s1", title = "Ayah 1", durationMs = 1_200L, folderName = "001_Fatiha"),
            sampleSong("s2", title = "Ayah 2", durationMs = 1_500L, folderName = "001_Fatiha")
        )
        val repo = SongRepository(app)
        repo.saveSongs(songs)
        repo.saveSortOption(SortOption.NAME)
        repo.saveSortDirection(SortDirection.ASCENDING)

        val engine = AudioPlaybackEngine.getInstance(app)
        try {
            val loadDeadline = System.currentTimeMillis() + 3_000L
            while (engine.uiState.value.songs.size < 2 && System.currentTimeMillis() < loadDeadline) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                Thread.sleep(25L)
            }
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

            // 1. Fixed delay (1s) with 1x repeat on NEXT_SONG: keeps Ayah 1 during pause, then switches to Ayah 2
            engine.playFolder("001_Fatiha")
            engine.setRepeatCount(1)
            engine.setDelaySeconds(1)
            engine.setAfterCompletionAction(AfterLoopAction.NEXT_SONG)
            assertEquals("s1", engine.uiState.value.currentSong?.id)

            engine.onCurrentRepetitionFinished()
            assertEquals(com.example.model.PlaybackPhase.WAITING_DELAY, engine.uiState.value.phase)
            assertEquals("s1", engine.uiState.value.currentSong?.id)
            assertEquals(1_000L, engine.uiState.value.delayTotalMs)

            // Advance Robolectric main looper clock so 1s inter-song pause countdown ticks to completion
            val mainLooperShadow = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
            repeat(25) {
                if (engine.uiState.value.currentSong?.id == "s2") return@repeat
                mainLooperShadow.idleFor(java.time.Duration.ofMillis(50L))
            }
            mainLooperShadow.idle()
            assertEquals("s2", engine.uiState.value.currentSong?.id)
            assertEquals(0L, engine.uiState.value.delayRemainingMs)

            // 2. Last track under NEXT_SONG has no next song -> completes immediately with NO dead pause
            engine.onCurrentRepetitionFinished()
            assertEquals(com.example.model.PlaybackPhase.COMPLETED_ALL_LOOPS, engine.uiState.value.phase)
            assertEquals(0L, engine.uiState.value.delayTotalMs)

            // 3. REPEAT_PLAYLIST on last track -> pauses before wrapping to s1, and manual Next cancels pause instantly
            engine.setAfterCompletionAction(AfterLoopAction.REPEAT_PLAYLIST)
            engine.onCurrentRepetitionFinished()
            assertEquals(com.example.model.PlaybackPhase.WAITING_DELAY, engine.uiState.value.phase)
            assertEquals("s2", engine.uiState.value.currentSong?.id)
            assertEquals(1_000L, engine.uiState.value.delayTotalMs)

            engine.playNextSong()
            assertEquals("s1", engine.uiState.value.currentSong?.id)
            assertEquals(0L, engine.uiState.value.delayRemainingMs)

            // 4. Echo mode (matchTrackDurationDelay = true) applies finished song's duration (1200ms) before advancing
            engine.setMatchTrackDurationDelay(true)
            engine.onCurrentRepetitionFinished()
            assertEquals(com.example.model.PlaybackPhase.WAITING_DELAY, engine.uiState.value.phase)
            assertEquals("s1", engine.uiState.value.currentSong?.id)
            assertEquals(1_200L, engine.uiState.value.delayTotalMs)

            // 5. AfterLoopAction.STOP skips inter-song pause and stops immediately
            engine.setAfterCompletionAction(AfterLoopAction.STOP)
            engine.selectSong(songs.first(), playlistName = "Folder: 001_Fatiha", folderName = "001_Fatiha", autoPlay = false)
            engine.setRepeatCount(1)
            engine.setDelaySeconds(2)
            engine.setAfterCompletionAction(AfterLoopAction.STOP)
            engine.onCurrentRepetitionFinished()
            assertEquals(com.example.model.PlaybackPhase.COMPLETED_ALL_LOOPS, engine.uiState.value.phase)
            assertEquals(0L, engine.uiState.value.delayTotalMs)
        } finally {
            engine.stopAndReleaseForTaskRemoved()
        }
    }
}

package com.example.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.model.AfterLoopAction
import com.example.model.LocalSong
import com.example.model.LoopConfig
import com.example.model.MainMenuTab
import com.example.model.PlaybackPhase
import com.example.model.Playlist
import com.example.model.RecentCollectionSession
import com.example.model.ScanFolderEntry
import com.example.player.PlayerUiState
import com.example.ui.theme.AppThemeSetting
import com.example.ui.theme.MyApplicationTheme

/**
 * Design-time Compose @Preview catalog for Memorizer.
 *
 * Every preview renders the exact production screen composable inside [MyApplicationTheme]
 * with realistic immutable [PlayerUiState] snapshots — zero duplicate or fake preview layouts.
 */
private fun buildPreviewUiState(
    selectedTab: MainMenuTab = MainMenuTab.RECENT,
    expandedFolder: String? = null,
    expandedPlaylistId: String? = null,
    songCount: Int = 8
): PlayerUiState {
    val songs = (1..songCount).map { idx ->
        val folder = if (idx <= 5) "Suratulbakara" else "Surah Ya Seen"
        val album = if (idx <= 5) "Juz 1 Recitations" else "Selected Surahs"
        LocalSong(
            id = "preview_song_$idx",
            title = "002${idx.toString().padStart(3, '0')}",
            artist = "Mishary Alafasy",
            album = album,
            durationMs = 11_000L + (idx * 1_500L),
            uriString = "content://media/external/audio/media/$idx",
            addedAt = 1_700_000_000_000L - (idx * 60_000L),
            folderName = folder,
            lastPlayedAt = 1_700_000_500_000L - (idx * 10_000L)
        )
    }
    val loopConfig = LoopConfig(
        repeatCount = 40,
        delaySeconds = 2,
        afterCompletionAction = AfterLoopAction.REPEAT_PLAYLIST
    )
    val playlist = Playlist(
        id = "preview_pl_1",
        name = "Morning Hifz",
        description = "Daily revision verses",
        songIds = songs.take(4).map { it.id },
        createdAt = 1_700_000_000_000L,
        lastPlayedAt = 1_700_000_400_000L
    )
    val recentFolderSession = RecentCollectionSession(
        key = "folder:Suratulbakara",
        isPlaylist = false,
        name = "Suratulbakara",
        folderName = "Suratulbakara",
        songIds = songs.filter { it.folderName == "Suratulbakara" }.map { it.id },
        lastSongId = songs.first().id,
        loopConfig = loopConfig,
        isSubSelection = false,
        lastPlayedAt = 1_700_000_490_000L
    )
    val recentPlaylistSession = RecentCollectionSession(
        key = "playlist:${playlist.id}",
        isPlaylist = true,
        name = playlist.name,
        playlistId = playlist.id,
        songIds = playlist.songIds,
        lastSongId = songs.first().id,
        loopConfig = loopConfig,
        isSubSelection = false,
        lastPlayedAt = 1_700_000_450_000L
    )
    return PlayerUiState(
        selectedTab = selectedTab,
        songs = songs,
        playlists = listOf(playlist),
        recentSessions = listOf(recentFolderSession, recentPlaylistSession),
        expandedFolder = expandedFolder,
        expandedPlaylistId = expandedPlaylistId,
        currentSong = songs.first(),
        currentFolderName = "Suratulbakara",
        currentPlaylistName = playlist.name,
        phase = PlaybackPhase.PAUSED,
        currentPositionMs = 4_200L,
        trackDurationMs = songs.first().durationMs,
        currentIteration = 1,
        loopConfig = loopConfig,
        volumePercent = 100,
        scanFolders = listOf(
            ScanFolderEntry(
                uriString = "content://com.android.externalstorage.documents/tree/primary%3AMusic%2FQuran",
                displayName = "Quran",
                trackCount = songCount,
                addedAt = 1_700_000_000_000L
            )
        )
    )
}

@Composable
private fun PreviewMainLibraryShell(
    uiState: PlayerUiState,
    themeSetting: AppThemeSetting
) {
    MyApplicationTheme(themeSetting = themeSetting) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                MainTopHeaderBar(
                    searchQuery = uiState.searchQuery,
                    onSearchQueryChange = {},
                    sortOption = uiState.sortOption,
                    sortDirection = uiState.sortDirection,
                    onSelectSortOption = {},
                    onSelectSortDirection = {},
                    onOpenSettings = {},
                    onOpenStudioPlayer = {}
                )
            },
            bottomBar = {
                LastPlayingBottomBar(
                    uiState = uiState,
                    onTogglePlayPause = {},
                    onNextSong = {},
                    onOpenStudioPlayer = {}
                )
            }
        ) { innerPadding ->
            LibraryTabsPager(
                uiState = uiState,
                onSelectTab = {},
                onSelectSong = { _, _, _ -> },
                onOpenFolderFromRecent = {},
                onPlayRecentFolderSession = {},
                onOpenPlaylistFromRecent = {},
                onPlayRecentPlaylistSession = {},
                onPlayFolder = {},
                onToggleExpandFolder = {},
                onPlaySelectedFolderSongs = { _, _ -> },
                onPlaySelectedAlbumSongs = {},
                onPlayPlaylist = {},
                onCreatePlaylistClick = {},
                onAddSongsToPlaylist = { _, _ -> },
                onRemoveSongFromPlaylist = { _, _ -> },
                onDeletePlaylist = {},
                onToggleExpandPlaylist = {},
                onPlaySelectedPlaylistSongs = { _, _, _ -> },
                onAddToPlaylistClick = {},
                onOpenStudioPlayer = {},
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        }
    }
}

@Preview(
    name = "Library - Recent (Dark)",
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun MemorizerLibraryRecentDarkPreview() {
    PreviewMainLibraryShell(
        uiState = buildPreviewUiState(selectedTab = MainMenuTab.RECENT),
        themeSetting = AppThemeSetting.DARK
    )
}

@Preview(
    name = "Library - Recent (Light)",
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
fun MemorizerLibraryRecentLightPreview() {
    PreviewMainLibraryShell(
        uiState = buildPreviewUiState(selectedTab = MainMenuTab.RECENT),
        themeSetting = AppThemeSetting.LIGHT
    )
}

@Preview(
    name = "Library - Folders Expanded (Dark)",
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun MemorizerFoldersExpandedPreview() {
    PreviewMainLibraryShell(
        uiState = buildPreviewUiState(
            selectedTab = MainMenuTab.FOLDERS,
            expandedFolder = "Suratulbakara",
            songCount = 24
        ),
        themeSetting = AppThemeSetting.DARK
    )
}

@Preview(
    name = "Library - Albums (Dark)",
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun MemorizerAlbumsTabPreview() {
    PreviewMainLibraryShell(
        uiState = buildPreviewUiState(selectedTab = MainMenuTab.ALBUMS_SINGERS),
        themeSetting = AppThemeSetting.DARK
    )
}

@Preview(
    name = "Library - Playlists (Dark)",
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun MemorizerPlaylistsTabPreview() {
    PreviewMainLibraryShell(
        uiState = buildPreviewUiState(
            selectedTab = MainMenuTab.PLAYLISTS,
            expandedPlaylistId = "preview_pl_1"
        ),
        themeSetting = AppThemeSetting.DARK
    )
}

@Preview(
    name = "Studio Player (Dark)",
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun MemorizerStudioPlayerDarkPreview() {
    MyApplicationTheme(themeSetting = AppThemeSetting.DARK) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            StudioPlayerScreen(
                uiState = buildPreviewUiState(),
                onTogglePlayPause = {},
                onSeekTo = {},
                onSkipBackward = {},
                onSkipForward = {},
                onPreviousSong = {},
                onNextSong = {},
                onResetLoopProgress = {},
                onSkipDelayNow = {},
                onAddExtraDelay = {},
                onSetRepeatCount = {},
                onIncrementRepeatCount = {},
                onSetDelaySeconds = {},
                onIncrementDelaySeconds = {},
                onSetMatchTrackDuration = {},
                onSetPlaybackSpeed = {},
                onSetAfterLoopAction = {},
                onMarkSectionStart = {},
                onMarkSectionEnd = {},
                onClearAbSection = {},
                onSaveConfigToSong = {},
                onPickAudioFiles = {},
                onOpenLibraryTab = {}
            )
        }
    }
}

@Preview(
    name = "Studio Player (Light)",
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_NO
)
@Composable
fun MemorizerStudioPlayerLightPreview() {
    MyApplicationTheme(themeSetting = AppThemeSetting.LIGHT) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            StudioPlayerScreen(
                uiState = buildPreviewUiState(),
                onTogglePlayPause = {},
                onSeekTo = {},
                onSkipBackward = {},
                onSkipForward = {},
                onPreviousSong = {},
                onNextSong = {},
                onResetLoopProgress = {},
                onSkipDelayNow = {},
                onAddExtraDelay = {},
                onSetRepeatCount = {},
                onIncrementRepeatCount = {},
                onSetDelaySeconds = {},
                onIncrementDelaySeconds = {},
                onSetMatchTrackDuration = {},
                onSetPlaybackSpeed = {},
                onSetAfterLoopAction = {},
                onMarkSectionStart = {},
                onMarkSectionEnd = {},
                onClearAbSection = {},
                onSaveConfigToSong = {},
                onPickAudioFiles = {},
                onOpenLibraryTab = {}
            )
        }
    }
}

@Preview(
    name = "Settings Screen (Dark)",
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun MemorizerSettingsScreenPreview() {
    MyApplicationTheme(themeSetting = AppThemeSetting.DARK) {
        SettingsScreen(
            uiState = buildPreviewUiState(),
            themeSetting = AppThemeSetting.DARK,
            onSelectThemeSetting = {},
            onAddScanFolder = {},
            onRemoveScanFolder = {},
            onRescanFolders = {},
            onResetAllDeviceScan = {},
            onOpenAbout = {},
            onBack = {}
        )
    }
}

@Preview(
    name = "About Dialog (Dark)",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
fun MemorizerAboutDialogPreview() {
    MyApplicationTheme(themeSetting = AppThemeSetting.DARK) {
        Box(modifier = Modifier.fillMaxSize()) {
            AboutAppDialog(onDismiss = {})
        }
    }
}

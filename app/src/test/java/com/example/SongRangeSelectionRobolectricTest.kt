package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.model.LocalSong
import com.example.ui.components.CreatePlaylistDialog
import com.example.ui.components.SongMultiSelectionBar
import com.example.ui.components.computeSelectionRangeGap
import com.example.ui.components.fillSelectionRangeBetween
import com.example.ui.components.rememberSongSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SongRangeSelectionRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleSongs(): List<LocalSong> = listOf("A", "B", "C", "D", "E", "F", "G").map { label ->
        LocalSong(
            id = "song_${label.lowercase()}",
            title = "Song $label",
            artist = "Artist $label",
            album = "Album $label",
            durationMs = 120_000L,
            uriString = "file:///music/song_${label.lowercase()}.mp3",
            folderName = "Surahs"
        )
    }

    @Test
    fun `computeSelectionRangeGap detects gaps only when unselected tracks lie between first and last`() {
        val songs = sampleSongs()

        assertFalse(computeSelectionRangeGap(songs, emptySet()).hasGap)
        assertFalse(computeSelectionRangeGap(songs, setOf("song_a")).hasGap)
        assertFalse(computeSelectionRangeGap(songs, setOf("song_a", "song_b")).hasGap)
        assertFalse(
            computeSelectionRangeGap(
                songs,
                setOf("song_a", "song_b", "song_c")
            ).hasGap
        )

        val gapAF = computeSelectionRangeGap(songs, setOf("song_a", "song_f"))
        assertTrue(gapAF.hasGap)
        assertEquals(0, gapAF.firstSelectedIndex)
        assertEquals(5, gapAF.lastSelectedIndex)
        assertEquals(4, gapAF.unselectedBetweenCount)

        val gapADF = computeSelectionRangeGap(songs, setOf("song_a", "song_d", "song_f"))
        assertTrue(gapADF.hasGap)
        assertEquals(0, gapADF.firstSelectedIndex)
        assertEquals(5, gapADF.lastSelectedIndex)
        assertEquals(3, gapADF.unselectedBetweenCount)
    }

    @Test
    fun `fillSelectionRangeBetween fills all songs from first selected through last selected`() {
        val songs = sampleSongs()

        val filledAF = fillSelectionRangeBetween(songs, setOf("song_a", "song_f"))
        assertEquals(
            setOf("song_a", "song_b", "song_c", "song_d", "song_e", "song_f"),
            filledAF
        )

        val filledADF = fillSelectionRangeBetween(songs, setOf("song_a", "song_d", "song_f"))
        assertEquals(
            setOf("song_a", "song_b", "song_c", "song_d", "song_e", "song_f"),
            filledADF
        )

        // Already contiguous selection remains unchanged
        val contiguous = setOf("song_b", "song_c", "song_d")
        assertEquals(contiguous, fillSelectionRangeBetween(songs, contiguous))
    }

    @Test
    fun `SongMultiSelectionBar shows Between only when a gap exists and fills A through F on tap`() {
        val songs = sampleSongs()
        var playedIds: List<String> = emptyList()

        composeTestRule.setContent {
            MaterialTheme {
                val selection = rememberSongSelection()
                val gap = remember(songs, selection.selectedIds) {
                    computeSelectionRangeGap(songs, selection.selectedIds)
                }
                Column {
                    SongMultiSelectionBar(
                        selectedCount = selection.selectedIds.size,
                        onClearSelection = selection.onClear,
                        showSelectBetween = gap.hasGap,
                        unselectedBetweenCount = gap.unselectedBetweenCount,
                        onSelectBetween = { selection.onSelectBetween(songs) },
                        onSelectAll = { selection.onSelectAll(songs) },
                        onPlaySelected = {
                            playedIds = songs.filter { it.id in selection.selectedIds }.map { it.id }
                        }
                    )
                    songs.forEach { song ->
                        Button(
                            onClick = { selection.onToggle(song) },
                            modifier = Modifier.testTag("toggle_${song.id}")
                        ) {
                            Text(song.title)
                        }
                    }
                }
            }
        }

        // Select Song A only -> Between button hidden
        composeTestRule.onNodeWithTag("toggle_song_a").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("1 selected").assertIsDisplayed()
        composeTestRule.onNodeWithTag("select_between_button").assertDoesNotExist()

        // Select adjacent Song B -> still no gap, Between button hidden
        composeTestRule.onNodeWithTag("toggle_song_b").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("2 selected").assertIsDisplayed()
        composeTestRule.onNodeWithTag("select_between_button").assertDoesNotExist()

        // Unselect Song B and select Song F -> A and F selected, Between button appears
        composeTestRule.onNodeWithTag("toggle_song_b").performClick()
        composeTestRule.onNodeWithTag("toggle_song_f").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("2 selected").assertIsDisplayed()
        composeTestRule.onNodeWithTag("select_between_button").assertIsDisplayed()

        // Tap Between -> selects A..F (6 selected) and hides Between button
        composeTestRule.onNodeWithTag("select_between_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("6 selected").assertIsDisplayed()
        composeTestRule.onNodeWithTag("select_between_button").assertDoesNotExist()

        // Tap Play -> plays A..F in displayed order
        composeTestRule.onNodeWithTag("play_selected_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(
            listOf("song_a", "song_b", "song_c", "song_d", "song_e", "song_f"),
            playedIds
        )
    }

    @Test
    fun `CreatePlaylistDialog shows Between button for A and F and preserves ordered range on confirm`() {
        val songs = sampleSongs()
        var confirmedIds: List<String> = emptyList()

        composeTestRule.setContent {
            MaterialTheme {
                CreatePlaylistDialog(
                    availableSongs = songs,
                    onDismiss = {},
                    onConfirm = { _, _, ids -> confirmedIds = ids }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("create_playlist_name_input").performTextInput("Hifz Set")
        composeTestRule.onNodeWithTag("create_playlist_select_between_button").assertDoesNotExist()

        // Select Song A and Song F
        composeTestRule.onNodeWithText("Song A").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("create_playlist_select_between_button").assertDoesNotExist()

        composeTestRule.onNodeWithTag("create_playlist_songs_list")
            .performScrollToNode(hasText("Song F"))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Song F").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Select Songs (2)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_playlist_select_between_button").assertIsDisplayed()

        // Tap Between -> selects Songs A..F and hides button
        composeTestRule.onNodeWithTag("create_playlist_select_between_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Select Songs (6)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_playlist_select_between_button").assertDoesNotExist()

        // Confirm playlist -> receives IDs in displayed order A..F
        composeTestRule.onNodeWithTag("confirm_create_playlist_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(
            listOf("song_a", "song_b", "song_c", "song_d", "song_e", "song_f"),
            confirmedIds
        )
    }
}

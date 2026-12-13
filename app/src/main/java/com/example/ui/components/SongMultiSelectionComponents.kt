package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.LocalSong

/**
 * Snapshot describing whether unselected songs exist strictly between the
 * first and last selected songs in an ordered song list.
 */
data class SelectionRangeGap(
    val firstSelectedIndex: Int,
    val lastSelectedIndex: Int,
    val unselectedBetweenCount: Int
) {
    val hasGap: Boolean get() = unselectedBetweenCount > 0
}

/**
 * Computes the span from the first selected song to the last selected song in [orderedSongs]
 * and counts how many unselected songs sit strictly between them.
 */
fun computeSelectionRangeGap(
    orderedSongs: List<LocalSong>,
    selectedIds: Set<String>
): SelectionRangeGap {
    if (orderedSongs.size < 3 || selectedIds.size < 2) {
        return SelectionRangeGap(firstSelectedIndex = -1, lastSelectedIndex = -1, unselectedBetweenCount = 0)
    }
    val firstIndex = orderedSongs.indexOfFirst { it.id in selectedIds }
    val lastIndex = orderedSongs.indexOfLast { it.id in selectedIds }
    if (firstIndex == -1 || lastIndex <= firstIndex + 1) {
        return SelectionRangeGap(firstSelectedIndex = firstIndex, lastSelectedIndex = lastIndex, unselectedBetweenCount = 0)
    }
    var unselectedCount = 0
    for (index in (firstIndex + 1) until lastIndex) {
        if (orderedSongs[index].id !in selectedIds) {
            unselectedCount++
        }
    }
    return SelectionRangeGap(
        firstSelectedIndex = firstIndex,
        lastSelectedIndex = lastIndex,
        unselectedBetweenCount = unselectedCount
    )
}

/**
 * Returns a new selection set with every song from the first selected song through
 * the last selected song in [orderedSongs] included.
 */
fun fillSelectionRangeBetween(
    orderedSongs: List<LocalSong>,
    selectedIds: Set<String>
): Set<String> {
    val gap = computeSelectionRangeGap(orderedSongs, selectedIds)
    if (!gap.hasGap) return selectedIds
    val rangeIds = orderedSongs
        .subList(gap.firstSelectedIndex, gap.lastSelectedIndex + 1)
        .map { it.id }
    return selectedIds + rangeIds
}

class SongSelectionState(
    val selectedIds: Set<String>,
    val anchorSong: LocalSong?,
    val onToggle: (LocalSong) -> Unit,
    val onRangeSelect: (LocalSong, List<LocalSong>) -> Unit,
    val onSelectBetween: (List<LocalSong>) -> Unit,
    val onSelectAll: (List<LocalSong>) -> Unit,
    val onClear: () -> Unit
) {
    val isSelectionMode: Boolean get() = selectedIds.isNotEmpty()
}

@Composable
fun rememberSongSelection(): SongSelectionState {
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var anchorSong by remember { mutableStateOf<LocalSong?>(null) }

    return remember(selectedIds, anchorSong) {
        SongSelectionState(
            selectedIds = selectedIds,
            anchorSong = anchorSong,
            onToggle = { song ->
                selectedIds = if (song.id in selectedIds) {
                    val next = selectedIds - song.id
                    if (next.isEmpty()) anchorSong = null
                    next
                } else {
                    anchorSong = song
                    selectedIds + song.id
                }
            },
            onRangeSelect = { target, list ->
                val anchor = anchorSong
                if (anchor == null || !selectedIds.contains(anchor.id)) {
                    anchorSong = target
                    selectedIds = selectedIds + target.id
                } else {
                    val idxA = list.indexOfFirst { it.id == anchor.id }
                    val idxB = list.indexOfFirst { it.id == target.id }
                    if (idxA != -1 && idxB != -1) {
                        val start = minOf(idxA, idxB)
                        val end = maxOf(idxA, idxB)
                        val rangeIds = list.subList(start, end + 1).map { it.id }.toSet()
                        selectedIds = selectedIds + rangeIds
                        anchorSong = target
                    } else {
                        anchorSong = target
                        selectedIds = selectedIds + target.id
                    }
                }
            },
            onSelectBetween = { list ->
                val updated = fillSelectionRangeBetween(list, selectedIds)
                if (updated != selectedIds) {
                    selectedIds = updated
                    val lastIdx = list.indexOfLast { it.id in updated }
                    if (lastIdx != -1) {
                        anchorSong = list[lastIdx]
                    }
                }
            },
            onSelectAll = { list ->
                selectedIds = list.map { it.id }.toSet()
                anchorSong = list.firstOrNull()
            },
            onClear = {
                selectedIds = emptySet()
                anchorSong = null
            }
        )
    }
}

/**
 * Contextual selection top bar that shows item count, Between (when a gap exists),
 * Select All, Clear, and Play button.
 */
@Composable
fun SongMultiSelectionBar(
    selectedCount: Int,
    onClearSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onPlaySelected: () -> Unit,
    showSelectBetween: Boolean = false,
    unselectedBetweenCount: Int = 0,
    onSelectBetween: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = selectedCount > 0,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("song_multi_selection_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onClearSelection,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("clear_selection_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.selection_clear_content_desc),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = stringResource(R.string.selection_count_label, selectedCount),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AnimatedVisibility(
                        visible = showSelectBetween,
                        enter = fadeIn() + expandHorizontally(),
                        exit = fadeOut() + shrinkHorizontally()
                    ) {
                        val betweenDesc = stringResource(
                            R.string.selection_between_content_desc,
                            unselectedBetweenCount.coerceAtLeast(1)
                        )
                        TextButton(
                            onClick = onSelectBetween,
                            colors = ButtonDefaults.textButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier
                                .testTag("select_between_button")
                                .semantics { contentDescription = betweenDesc }
                        ) {
                            Icon(
                                imageVector = Icons.Filled.UnfoldMore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = stringResource(R.string.selection_between),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    TextButton(
                        onClick = onSelectAll,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("select_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SelectAll,
                            contentDescription = stringResource(R.string.selection_all),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = stringResource(R.string.selection_all),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Button(
                        onClick = onPlaySelected,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("play_selected_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = stringResource(R.string.selection_play),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = stringResource(R.string.selection_play),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean circular checkmark badge for selection mode.
 */
@Composable
fun SelectionCheckBadge(
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    if (isSelected) {
        Surface(
            shape = androidx.compose.foundation.shape.CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = modifier.size(22.dp)
        ) {
            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    } else {
        Surface(
            shape = androidx.compose.foundation.shape.CircleShape,
            color = androidx.compose.ui.graphics.Color.Transparent,
            border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            modifier = modifier.size(22.dp)
        ) {}
    }
}

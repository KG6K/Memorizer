package com.example.model

/**
 * Natural alphanumeric comparator (case-insensitive) so numbered audio tracks sort in human order:
 * e.g. "Track 1", "Track 2", ..., "Track 10", "Track 27" and "002001", "002002", ..., "002027".
 */
fun compareNaturalIgnoreCase(a: String, b: String): Int {
    var i = 0
    var j = 0
    val lenA = a.length
    val lenB = b.length

    while (i < lenA && j < lenB) {
        val ca = a[i]
        val cb = b[j]
        if (ca.isDigit() && cb.isDigit()) {
            val startA = i
            while (i < lenA && a[i].isDigit()) i++
            val startB = j
            while (j < lenB && b[j].isDigit()) j++

            var nzA = startA
            while (nzA < i && a[nzA] == '0') nzA++
            var nzB = startB
            while (nzB < j && b[nzB] == '0') nzB++

            val sigLenA = i - nzA
            val sigLenB = j - nzB
            if (sigLenA != sigLenB) return sigLenA.compareTo(sigLenB)

            for (k in 0 until sigLenA) {
                val diff = a[nzA + k].compareTo(b[nzB + k])
                if (diff != 0) return diff
            }

            // Tie-break identical numeric values (e.g. "01" vs "1") by raw digit length for determinism
            val rawLenDiff = (i - startA).compareTo(j - startB)
            if (rawLenDiff != 0) return rawLenDiff
        } else {
            val diff = ca.lowercaseChar().compareTo(cb.lowercaseChar())
            if (diff != 0) return diff
            i++
            j++
        }
    }
    return (lenA - i).compareTo(lenB - j)
}

private val NaturalStringComparator = Comparator<String> { a, b ->
    compareNaturalIgnoreCase(a, b)
}

fun songMatchesQuery(song: LocalSong, normalizedQuery: String): Boolean {
    if (normalizedQuery.isBlank()) return true
    return song.title.lowercase().contains(normalizedQuery) ||
        song.artist.lowercase().contains(normalizedQuery) ||
        song.album.lowercase().contains(normalizedQuery) ||
        song.folderName.lowercase().contains(normalizedQuery)
}

fun sortSongs(
    songs: List<LocalSong>,
    option: SortOption,
    direction: SortDirection
): List<LocalSong> {
    val comparator = when (option) {
        SortOption.NAME, SortOption.SONG_COUNT -> compareBy(NaturalStringComparator) { s: LocalSong -> s.title }
            .thenBy { it.id }
        SortOption.DATE_ADDED -> compareBy<LocalSong> { it.addedAt }
            .thenBy(NaturalStringComparator) { it.title }
            .thenBy { it.id }
        SortOption.DURATION -> compareBy<LocalSong> { it.durationMs }
            .thenBy(NaturalStringComparator) { it.title }
            .thenBy { it.id }
    }
    val sorted = songs.sortedWith(comparator)
    return if (direction == SortDirection.ASCENDING) sorted else sorted.reversed()
}

fun sortFolderGroups(
    folders: List<FolderInfo>,
    songsByFolder: Map<String, List<LocalSong>>,
    option: SortOption,
    direction: SortDirection
): List<FolderInfo> {
    val comparator = when (option) {
        SortOption.NAME -> compareBy(NaturalStringComparator) { f: FolderInfo -> f.name }
        SortOption.DATE_ADDED -> compareBy<FolderInfo> { folder ->
            songsByFolder[folder.name]?.maxOfOrNull { it.addedAt } ?: 0L
        }.thenBy(NaturalStringComparator) { it.name }
        SortOption.DURATION -> compareBy<FolderInfo> { it.totalDurationMs }
            .thenBy(NaturalStringComparator) { it.name }
        SortOption.SONG_COUNT -> compareBy<FolderInfo> { it.songCount }
            .thenBy(NaturalStringComparator) { it.name }
    }
    val sorted = folders.sortedWith(comparator)
    return if (direction == SortDirection.ASCENDING) sorted else sorted.reversed()
}

fun sortAlbumEntries(
    entries: List<Map.Entry<String, List<LocalSong>>>,
    option: SortOption,
    direction: SortDirection
): List<Map.Entry<String, List<LocalSong>>> {
    val comparator = when (option) {
        SortOption.NAME -> compareBy(NaturalStringComparator) { e: Map.Entry<String, List<LocalSong>> -> e.key }
        SortOption.DATE_ADDED -> compareBy<Map.Entry<String, List<LocalSong>>> { entry ->
            entry.value.maxOfOrNull { it.addedAt } ?: 0L
        }.thenBy(NaturalStringComparator) { it.key }
        SortOption.DURATION -> compareBy<Map.Entry<String, List<LocalSong>>> { entry ->
            entry.value.sumOf { it.durationMs }
        }.thenBy(NaturalStringComparator) { it.key }
        SortOption.SONG_COUNT -> compareBy<Map.Entry<String, List<LocalSong>>> { it.value.size }
            .thenBy(NaturalStringComparator) { it.key }
    }
    val sorted = entries.sortedWith(comparator)
    return if (direction == SortDirection.ASCENDING) sorted else sorted.reversed()
}

fun sortPlaylists(
    playlists: List<Playlist>,
    songMap: Map<String, LocalSong>,
    option: SortOption,
    direction: SortDirection
): List<Playlist> {
    val comparator = when (option) {
        SortOption.NAME -> compareBy(NaturalStringComparator) { p: Playlist -> p.name }
        SortOption.DATE_ADDED -> compareBy<Playlist> { it.createdAt }
            .thenBy(NaturalStringComparator) { it.name }
        SortOption.DURATION -> compareBy<Playlist> { pl ->
            pl.songIds.mapNotNull { songMap[it] }.sumOf { it.durationMs }
        }.thenBy(NaturalStringComparator) { it.name }
        SortOption.SONG_COUNT -> compareBy<Playlist> { pl ->
            pl.songIds.count { it in songMap }
        }.thenBy(NaturalStringComparator) { it.name }
    }
    val sorted = playlists.sortedWith(comparator)
    return if (direction == SortDirection.ASCENDING) sorted else sorted.reversed()
}

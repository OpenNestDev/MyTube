package io.github.aedev.flow.ui.screens.home

import io.github.aedev.flow.data.local.WatchedThreshold
import io.github.aedev.flow.data.local.dao.WatchProgress
import io.github.aedev.flow.data.local.isWatched
import io.github.aedev.flow.data.shorts.isShortComplete

internal data class HomeHistoryFilterResult(
    val watchedVideoIds: Set<String>,
    /** Filters the Shorts shelf, under its own setting rather than the videos one. */
    val watchedShortIds: Set<String>,
)

internal fun filterHomeHistory(
    history: List<WatchProgress>,
    hideWatchedVideos: Boolean,
    watchedThreshold: WatchedThreshold,
    hideWatchedShorts: Boolean,
    countImported: Boolean = false,
): HomeHistoryFilterResult =
    HomeHistoryFilterResult(
        watchedVideoIds =
            if (hideWatchedVideos) {
                history
                    .filter { watchedThreshold.isWatched(it.position, it.duration, countImported) }
                    .mapTo(HashSet()) { it.videoId }
            } else {
                emptySet()
            },
        watchedShortIds =
            if (hideWatchedShorts) {
                history.filter { isShortComplete(it.position, it.duration) }.mapTo(HashSet()) { it.videoId }
            } else {
                emptySet()
            },
    )

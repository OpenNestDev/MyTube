package io.github.aedev.flow.ui.screens.home

import io.github.aedev.flow.data.model.Video

/** One slot of the home grid: a video card, or the Shorts shelf that owns a whole row. */
internal sealed interface HomeFeedRow {
    val key: String

    data class VideoCard(
        val video: Video,
    ) : HomeFeedRow {
        override val key: String get() = video.id
    }

    data object Shorts : HomeFeedRow {
        override val key: String = "shorts_shelf"
    }

    val spansRow: Boolean get() = this !is VideoCard
}

/**
 * The shelf spans every column, so it goes in after exactly one full first row; anywhere else
 * the row above it would render with holes in it.
 */
internal fun homeFeedRows(
    videos: List<Video>,
    columns: Int,
    showShorts: Boolean,
): List<HomeFeedRow> {
    if (videos.isEmpty()) return emptyList()
    val firstRun = columns.coerceAtLeast(1).coerceAtMost(videos.size)
    return buildList {
        videos.take(firstRun).mapTo(this, HomeFeedRow::VideoCard)
        if (showShorts) add(HomeFeedRow.Shorts)
        videos.drop(firstRun).mapTo(this, HomeFeedRow::VideoCard)
    }
}

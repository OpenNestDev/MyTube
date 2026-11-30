package io.github.aedev.flow.ui.components.search

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import io.github.aedev.flow.innertube.YouTube
import io.github.aedev.flow.innertube.pages.search.resultVideos
import java.util.concurrent.ConcurrentHashMap

/**
 * The picture a past search wears in Recent searches, as on YouTube: its top video's thumbnail. Looked up
 * once per query and kept for the app's run.
 */
// ponytail: unbounded per-run cache; a history holds tens of queries. Cap it if history grows to thousands.
internal object SearchHistoryThumbnails {
    private val found = ConcurrentHashMap<String, String>()
    private val none = ConcurrentHashMap.newKeySet<String>()

    suspend fun forQuery(query: String): String? {
        val key = query.trim().lowercase()
        found[key]?.let { return it }
        if (key.isEmpty() || key in none) return null
        val url =
            YouTube
                .videoSearch(query)
                .getOrNull()
                ?.resultVideos()
                ?.firstOrNull()
                ?.thumbnailUrl
                ?.takeIf(String::isNotBlank)
        if (url != null) found[key] = url else none += key
        return url
    }
}

@Composable
internal fun rememberSearchThumbnail(query: String): String? =
    produceState<String?>(initialValue = null, query) { value = SearchHistoryThumbnails.forQuery(query) }.value

package io.github.aedev.flow.ui.components.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.aedev.flow.R
import io.github.aedev.flow.data.local.SearchHistoryItem
import io.github.aedev.flow.data.local.SearchType
import io.github.aedev.flow.innertube.pages.search.SearchSuggestion
import io.github.aedev.flow.ui.components.layout.flowBottomContentPadding
import io.github.aedev.flow.ui.components.shared.DeepFlowState
import io.github.aedev.flow.ui.components.shared.FlowConfirmDialog
import io.github.aedev.flow.ui.components.shared.FlowSuggestionRow
import io.github.aedev.flow.ui.components.shared.FlowSwitchRow
import io.github.aedev.flow.ui.components.shared.deepFlowStatus
import io.github.aedev.flow.utils.NetworkState

/**
 * What the search screen shows before a query is submitted: the user's own history first, then
 * what YouTube suggests, on the screen's own background rather than a raised surface. When the
 * user turned it on in Settings, a Deep Flow switch leads the list until they start typing.
 */
@Composable
fun SearchSuggestionsPanel(
    query: String,
    history: List<SearchHistoryItem>,
    suggestions: List<SearchSuggestion>,
    onSubmit: (String) -> Unit,
    onHistorySelect: (SearchHistoryItem) -> Unit,
    onFill: (String) -> Unit,
    onDeleteHistoryItem: (SearchHistoryItem) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
    deepFlow: DeepFlowState = DeepFlowState(),
    onDeepFlowChange: (Boolean) -> Unit = {},
) {
    // As YouTube: every past search is listed, no "Show all".
    var showAllHistory by rememberSaveable { mutableStateOf(true) }
    val shownHistory = history.shownHistory(showAllHistory)
    val remoteRows = remember(suggestions, shownHistory) { suggestions.withoutShownHistory(shownHistory) { it.text } }
    // As YouTube does under Data Saver: a channel suggestion keeps its text and drops its picture.
    val context = LocalContext.current
    val showImages = remember(context) { !NetworkState.isDataSaverOn(context) }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = flowBottomContentPadding()),
    ) {
        if (deepFlow.showOnSearch && query.isBlank()) {
            item(key = "deepflow") {
                FlowSwitchRow(
                    title = stringResource(R.string.deep_flow_mode_title),
                    supportingText = deepFlowStatus(deepFlow) ?: stringResource(R.string.deep_flow_mode_subtitle),
                    checked = deepFlow.active,
                    onCheckedChange = onDeepFlowChange,
                    leadingIcon = Icons.Outlined.VisibilityOff,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.padding(horizontal = DeepFlowHorizontalPadding, vertical = DeepFlowVerticalPadding),
                )
            }
        }

        searchHistoryItems(
            query = query,
            history = history,
            showAll = showAllHistory,
            onShowAll = { showAllHistory = true },
            onSelect = onHistorySelect,
            onDeleteHistoryItem = onDeleteHistoryItem,
            onClearHistory = onClearHistory,
            onFill = onFill,
        )

        items(remoteRows, key = { "suggestion:${it.text}" }) { suggestion ->
            FlowSuggestionRow(
                text = suggestion.text,
                leadingIcon = Icons.Rounded.Search,
                onClick = { onSubmit(suggestion.text) },
                query = query,
                leadingImageUrl = suggestion.entity?.thumbnailUrl?.takeIf { showImages },
                supportingText = suggestion.entity?.description,
                trailingIcon = Icons.Rounded.NorthWest,
                trailingContentDescription = stringResource(R.string.resize_fill),
                onTrailingClick = { onFill(suggestion.text) },
            )
        }
    }
}

/**
 * The "Recent searches" header and rows, for any search surface's lazy list. Only the newest few
 * are drawn until [onShowAll] asks for the rest, which then scroll with the list.
 */
fun LazyListScope.searchHistoryItems(
    query: String,
    history: List<SearchHistoryItem>,
    showAll: Boolean,
    onShowAll: () -> Unit,
    onSelect: (SearchHistoryItem) -> Unit,
    onDeleteHistoryItem: (SearchHistoryItem) -> Unit,
    onClearHistory: () -> Unit,
    onFill: (String) -> Unit = {},
) {
    if (history.isEmpty()) return
    val shown = history.shownHistory(showAll)
    items(shown, key = { "history:${it.id}" }) { item ->
        // As YouTube: a long press asks before the search leaves the history.
        var removing by rememberSaveable(item.id) { mutableStateOf(false) }
        if (removing) {
            FlowConfirmDialog(
                title = item.query,
                text = stringResource(R.string.remove_from_search_history_question),
                confirmLabel = stringResource(R.string.remove),
                onConfirm = {
                    removing = false
                    onDeleteHistoryItem(item)
                },
                onDismiss = { removing = false },
            )
        }
        FlowSuggestionRow(
            text = item.query,
            leadingIcon = if (item.type == SearchType.VOICE) Icons.Rounded.Mic else Icons.Rounded.History,
            onClick = { onSelect(item) },
            query = query,
            supportingText = item.filters?.let { searchFilterSummary(it) },
            trailingIcon = Icons.Rounded.NorthWest,
            trailingContentDescription = stringResource(R.string.resize_fill),
            onTrailingClick = { onFill(item.query) },
            trailingImageUrl = rememberSearchThumbnail(item.query),
            onLongClick = { removing = true },
        )
    }
}

private val DeepFlowHorizontalPadding = 12.dp
private val DeepFlowVerticalPadding = 4.dp
private val HeaderStartPadding = 16.dp
private val HeaderEndPadding = 4.dp


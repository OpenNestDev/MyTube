/*
 * From OpenTune (https://github.com/justshivv/Opentune, commit 46ff8ba), GPL-3.0-or-later.
 * Ported into MyTube, also GPL-3.0; changes are marked "MyTube:".
 */
package com.opentune.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.opentune.data.model.BrowseType
import com.opentune.data.model.ShelfItem
import com.opentune.data.model.Song
import com.opentune.data.model.UiState
import io.ktor.client.plugins.ResponseException
import java.io.IOException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Something a person can read, rather than a stack of HTML from a refused request. */
fun friendlyError(e: Throwable): String = when (e) {
    is UnknownHostException -> "You're offline. Check your connection and try again."
    is ResponseException -> when (e.response.status.value) {
        403, 429 -> "YouTube Music turned the request away. Wait a moment and try again."
        in 500..599 -> "YouTube Music is having trouble right now."
        else -> com.opentune.i18n.Tr.f("YouTube Music answered with an error ({0}).", e.response.status.value)
    }
    is IOException -> "Network error. Check your connection and try again."
    else -> e.message?.take(160) ?: "Something went wrong."
}

fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

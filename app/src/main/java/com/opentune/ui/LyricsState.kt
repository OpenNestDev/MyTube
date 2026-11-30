/*
 * From OpenTune (https://github.com/justshivv/Opentune, commit 46ff8ba), GPL-3.0-or-later.
 * The lyrics state OpenTune's PlayerViewModel declares, on its own for MyTube's port.
 */
package com.opentune.ui

import com.opentune.data.lyrics.Lyrics

sealed interface LyricsState {
    data object Loading : LyricsState

    data class Found(
        val lyrics: Lyrics,
    ) : LyricsState

    data object NotFound : LyricsState
}

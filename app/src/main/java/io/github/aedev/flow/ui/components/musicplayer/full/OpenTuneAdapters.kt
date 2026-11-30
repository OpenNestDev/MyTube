package io.github.aedev.flow.ui.components.musicplayer.full

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.opentune.data.lyrics.LyricLine
import com.opentune.data.lyrics.LyricWord
import com.opentune.data.lyrics.Lyrics
import com.opentune.ui.LyricsState
import io.github.aedev.flow.data.lyrics.LyricsEntry
import io.github.aedev.flow.ui.components.musicplayer.lyrics.LyricsRomanizer

/**
 * MyTube's lyrics as the ported OpenTune player reads them. With [romanize], lines in another script
 * (Hindi, say) are shown in Latin letters, as OpenTune does; their word timings no longer line up, so
 * such a line lights as one piece.
 */
internal fun openTuneLyrics(
    entries: List<LyricsEntry>,
    loading: Boolean,
    romanize: Boolean,
): LyricsState =
    when {
        entries.isNotEmpty() ->
            LyricsState.Found(
                Lyrics.Synced(
                    entries.mapIndexed { index, entry ->
                        val end = entries.getOrNull(index + 1)?.time ?: (entry.time + LAST_LINE_MS)
                        val latin = if (romanize) entry.romanization ?: LyricsRomanizer.transliterate(entry.text) else null
                        val text = latin ?: entry.text
                        val words =
                            entry.words?.takeIf { latin == null }?.let { timed ->
                                spacedWordTexts(timed.map { it.text }, text).zip(timed) { word, t -> LyricWord(word, t.startTime, t.endTime) }
                            }
                        LyricLine(
                            startMs = entry.time,
                            endMs = end,
                            text = text,
                            words = words ?: listOf(LyricWord(text, entry.time, end)),
                            wordSynced = words != null,
                        )
                    },
                    source = "",
                ),
            )
        loading -> LyricsState.Loading
        else -> LyricsState.NotFound
    }

private const val LAST_LINE_MS = 5_000L

/**
 * OpenTune draws a line by joining its words as they are, but Flow's word timings are trimmed, so each
 * word takes back the spaces that follow it in [line]. A word [line] does not spell gets one space.
 */
internal fun spacedWordTexts(
    words: List<String>,
    line: String,
): List<String> {
    var cursor = 0
    return words.mapIndexed { index, word ->
        val at = line.indexOf(word, cursor)
        if (at < 0) return@mapIndexed if (index < words.lastIndex) "$word " else word
        var end = at + word.length
        while (end < line.length && line[end].isWhitespace()) end++
        cursor = end
        line.substring(at, end)
    }
}

/** Android's own picker of where the sound goes (Android 14 and up); before that, the Bluetooth settings. */
internal fun showOutputSwitcher(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        val shown = runCatching { android.media.MediaRouter2.getInstance(context).showSystemOutputSwitcher() }.getOrDefault(false)
        if (shown) return
    }
    runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

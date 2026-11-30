/*
 * From OpenTune (https://github.com/justshivv/Opentune, commit 46ff8ba), GPL-3.0-or-later.
 * Ported into MyTube, also GPL-3.0; changes are marked "MyTube:".
 * MyTube: only the sung line and the "setting up" badge from LyricsView.kt, which the player uses.
 */
package com.opentune.ui.player

import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import com.opentune.ui.theme.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import com.opentune.ui.theme.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import com.opentune.data.lyrics.LyricGap
import com.opentune.data.lyrics.LyricLine
import com.opentune.data.lyrics.LyricWord
import com.opentune.data.lyrics.instrumentalGaps
import com.opentune.data.lyrics.VOICE_SECOND
import com.opentune.data.lyrics.VOICE_TOGETHER
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.opentune.data.lyrics.Lyrics
import com.opentune.ui.LyricsState
import com.opentune.ui.components.MessageState
import com.opentune.ui.components.Placeholder
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import com.opentune.data.settings.LyricsAnimation
import androidx.compose.runtime.collectAsState
import com.opentune.data.settings.AppSettings
import com.opentune.data.settings.LyricsAlign
import kotlin.math.abs
import kotlinx.coroutines.delay

/** Where each of [line]'s words sits in [layout] of [text]: one box per row a word covers, trailing space left out. */
internal fun wordBoxesOf(layout: TextLayoutResult?, line: LyricLine, text: String): List<List<Rect>> {
    val l = layout ?: return emptyList()
    var start = 0
    // Where the word before ended on each row: a word's box reaches back to it, so the gap
    // between them (where a j's hook or a slanted letter's foot reaches) is lit with the
    // word that follows, not left lit from the start.
    val previousEdge = HashMap<Int, Float>()
    val rtl = com.opentune.data.lyrics.readsRightToLeft(line)
    return line.words.map { w ->
        val end = (start + w.text.length).coerceAtMost(text.length)
        var visibleEnd = end
        while (visibleEnd > start && text[visibleEnd - 1].isWhitespace()) visibleEnd--
        // Past the last row shown (an ellipsized preview), there's nothing to light.
        val shown = if (l.lineCount > 0) l.getLineEnd(l.lineCount - 1, visibleEnd = true) else 0
        visibleEnd = minOf(visibleEnd, shown)
        val boxes = if (visibleEnd <= start) emptyList() else {
            val first = l.getLineForOffset(start)
            val last = l.getLineForOffset(visibleEnd - 1)
            (first..last).mapNotNull { row ->
                val from = maxOf(start, l.getLineStart(row))
                val to = minOf(visibleEnd, l.getLineEnd(row, visibleEnd = true))
                if (to <= from) return@mapNotNull null
                val box = l.getPathForRange(from, to).getBounds()
                // Glyphs reach past their row: the dots of i and j above the first
                // row (the line height is set tight), tails below the last, and a
                // j's hook left of a row's first word. The box takes them in where
                // no other word can be, so no part of a letter stays lit early.
                val pad = box.height * GLYPH_OVERHANG
                val before = previousEdge[row]
                previousEdge[row] = if (rtl) box.left else box.right
                Rect(
                    left = if (rtl) {
                        if (to == l.getLineEnd(row, visibleEnd = true)) box.left - pad else box.left
                    } else if (from == l.getLineStart(row)) box.left - pad else minOf(box.left, before ?: box.left),
                    top = if (row == 0) box.top - pad else box.top,
                    right = if (rtl) {
                        if (from == l.getLineStart(row)) box.right + pad else maxOf(box.right, before ?: box.right)
                    } else if (to == l.getLineEnd(row, visibleEnd = true)) box.right + pad else box.right,
                    bottom = if (row == l.lineCount - 1) box.bottom + pad else box.bottom,
                )
            }
        }
        start = end
        boxes
    }
}

/**
 * One line lit as it's sung, for the player's one-line preview: word by word
 * where the source timed the words, the whole line at once where it only timed
 * lines, and dimmed through an instrumental break after it.
 */
@Composable
internal fun SungLine(line: LyricLine, position: () -> Long, style: androidx.compose.ui.text.TextStyle, modifier: Modifier = Modifier) {
    val bright = MaterialTheme.colorScheme.onSurface
    val text = remember(line) { if (line.words.isEmpty()) line.text else line.words.joinToString("") { it.text } }
    val layout = remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    val rtl = remember(line) { com.opentune.data.lyrics.readsRightToLeft(line) }
    Text(
        text,
        style = style,
        color = bright,
        maxLines = 1,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        onTextLayout = { layout.value = it },
        modifier = modifier
            .graphicsLayer { compositingStrategy = if (line.wordSynced) CompositingStrategy.Offscreen else CompositingStrategy.Auto }
            .drawWithCache {
                val boxes = wordBoxesOf(layout.value, line, text)
                onDrawWithContent {
                    drawContent()
                    if (line.wordSynced) sweepDim(line, boxes, position(), 0.55f, rtl)
                }
            }
            // The words in a layer of their own, so the sweep's per-frame redraw doesn't lay them down again.
            .graphicsLayer(),
    )
}

/**
 * Sweeps word by word along the line as it's sung, cutting the alpha of the
 * part not reached yet by [removal] (a fraction of 0..1, fully removed at 1),
 * so the whole active line stays readable and lifts a little as each word
 * lands. A word split over two rows fills its first piece, then its second.
 * Done at draw time, so the line isn't measured again every frame.
 */
private fun DrawScope.sweepDim(line: LyricLine, boxes: List<List<Rect>>, positionMs: Long, removal: Float, rtl: Boolean = false) {
    // A wide soft edge, as BitChord's: the light eases across each word rather than wiping it.
    val feather = 26.dp.toPx()
    line.words.forEachIndexed { i, word ->
        val pieces = boxes.getOrNull(i) ?: return@forEachIndexed
        if (pieces.isEmpty()) return@forEachIndexed
        val span = (word.endMs - word.startMs).coerceAtLeast(1)
        // Even through the word: an eased fill rushed the start and lagged the end, off the singing.
        val t = ((positionMs - word.startMs).toFloat() / span).coerceIn(0f, 1f)
        if (t >= 1f) return@forEachIndexed
        val total = pieces.sumOf { it.width.toDouble() }.toFloat().coerceAtLeast(1f)
        var before = 0f
        pieces.forEach { box ->
            val pieceT = ((t * total - before) / box.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
            before += box.width
            if (pieceT >= 1f || box.isEmpty) return@forEach
            val travel = (box.width + feather) * pieceT
            val litX = if (rtl) box.right - travel else box.left + travel
            drawRect(
                brush = if (rtl) Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = removal),
                    1f to Color.Transparent,
                    startX = litX,
                    endX = litX + feather,
                ) else Brush.horizontalGradient(
                    0f to Color.Transparent,
                    1f to Color.Black.copy(alpha = removal),
                    startX = litX - feather,
                    endX = litX,
                ),
                topLeft = Offset(box.left, box.top),
                size = Size(box.width, box.height),
                blendMode = BlendMode.DstOut,
            )
        }
    }
}

/** While the sources are asked: a small pill saying the lyrics are on their way, with a turning mark. */
@Composable
internal fun SettingUpBadge(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier
            .clip(CircleShape)
            .background(colors.onSurface.copy(alpha = 0.10f))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.CircularProgressIndicator(
            Modifier.size(12.dp), color = colors.onSurface, strokeWidth = 1.5.dp, trackColor = colors.onSurface.copy(alpha = 0.2f),
        )
        androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
        Text("Setting up the lyrics…", style = MaterialTheme.typography.labelLarge, color = colors.onSurface.copy(alpha = 0.85f))
    }
}

/** Three dots breathing in sequence while an intro plays; like [GapDots], they fade but keep their room. */

// MyTube: from LyricsView.kt and Theme.kt, which are not ported whole.
private const val GLYPH_OVERHANG = 0.35f

/** Large, heavy lyric lines, read at a glance from arm's length. */
internal val LyricsTextStyle = androidx.compose.ui.text.TextStyle(
    fontSize = androidx.compose.ui.unit.TextUnit(34f, androidx.compose.ui.unit.TextUnitType.Sp),
    lineHeight = androidx.compose.ui.unit.TextUnit(41f, androidx.compose.ui.unit.TextUnitType.Sp),
    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
    letterSpacing = androidx.compose.ui.unit.TextUnit(-0.6f, androidx.compose.ui.unit.TextUnitType.Sp),
)

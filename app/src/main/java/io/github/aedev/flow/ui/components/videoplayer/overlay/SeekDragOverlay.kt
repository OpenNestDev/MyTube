package io.github.aedev.flow.ui.components.videoplayer.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import io.github.aedev.flow.R
import io.github.aedev.flow.player.stream.StoryboardLevel
import io.github.aedev.flow.player.stream.StoryboardSpec
import io.github.aedev.flow.ui.components.videoplayer.controls.SeekPreviewCorner
import io.github.aedev.flow.ui.components.videoplayer.controls.SeekPreviewThumbnail
import io.github.aedev.flow.ui.components.videoplayer.controls.SeekPreviewWidth
import io.github.aedev.flow.utils.formatDurationMillis
import kotlin.math.abs

private val PreviewMaxWidth = 260.dp
private val PreviewMinWidth = 140.dp
private val PillShape = RoundedCornerShape(percent = 50)
private val CancelRed = Color(0xFFFF5A5F)

/**
 * Target-time preview shown while dragging horizontally to seek.
 *
 * The drag only commits on release, so this is the sole feedback the gesture gives. MyTube: laid out
 * as YouTube and Infuse do it rather than as a panel: the picture dims, the frame it will land on
 * floats over it with a hairline rim, then the time against the length, the jump in a pill, and a
 * line showing where in the video that is, with a tick where playback was.
 */
@Composable
internal fun SeekDragOverlay(
    isVisible: Boolean,
    targetMs: () -> Long,
    deltaMs: () -> Long,
    modifier: Modifier = Modifier,
    cancelArmed: Boolean = false,
    storyboard: List<StoryboardLevel> = emptyList(),
    durationMs: () -> Long = { 0L },
) {
    val frameWidthPx = with(LocalDensity.current) { SeekPreviewWidth.roundToPx() }
    val level = remember(storyboard, frameWidthPx) { StoryboardSpec.levelFor(storyboard, frameWidthPx) }
    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()),
        exit = fadeOut(MaterialTheme.motionScheme.defaultEffectsSpec()),
        modifier = modifier.fillMaxSize(),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            // The picture dims so the preview reads over any frame.
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
            // As wide as fits: under half the width, and short enough to leave room for the read-out.
            val previewWidth =
                min(min(maxWidth * 0.42f, maxHeight * 0.42f * (16f / 9f)), PreviewMaxWidth).coerceAtLeast(PreviewMinWidth)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier =
                    Modifier.animateEnterExit(
                        enter = scaleIn(MaterialTheme.motionScheme.fastSpatialSpec(), initialScale = 0.94f),
                        exit = scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 0.96f),
                    ),
            ) {
                if (level != null) {
                    val shape = RoundedCornerShape(SeekPreviewCorner)
                    SeekPreviewThumbnail(
                        level = level,
                        positionProvider = targetMs,
                        width = previewWidth,
                        modifier =
                            Modifier
                                .shadow(16.dp, shape, clip = false)
                                .border(1.5.dp, Color.White.copy(alpha = 0.35f), shape),
                    )
                    Spacer(Modifier.height(12.dp))
                }
                TimeReadout(target = targetMs(), duration = durationMs(), large = level == null)
                Spacer(Modifier.height(8.dp))
                DeltaPill(delta = deltaMs(), cancelArmed = cancelArmed)
                val duration = durationMs()
                if (duration > 0L) {
                    Spacer(Modifier.height(12.dp))
                    SeekLine(
                        target = targetMs(),
                        start = targetMs() - deltaMs(),
                        duration = duration,
                        modifier = Modifier.width(previewWidth),
                    )
                }
            }
        }
    }
}

/** "03:37 / 05:10": where it lands, bold, against the video's length, quieter. */
@Composable
private fun TimeReadout(
    target: Long,
    duration: Long,
    large: Boolean,
) {
    Text(
        buildAnnotatedString {
            append(formatDurationMillis(target, padMinutes = true))
            if (duration > 0L) {
                withStyle(SpanStyle(color = Color.White.copy(alpha = 0.6f), fontWeight = FontWeight.Medium)) {
                    append("  /  " + formatDurationMillis(duration, padMinutes = true))
                }
            }
        },
        color = Color.White,
        style = if (large) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
    )
}

/** The jump in a glass pill with its direction, or red and "Release to cancel" once the drag would be thrown away. */
@Composable
private fun DeltaPill(
    delta: Long,
    cancelArmed: Boolean,
) {
    val fill by animateColorAsState(if (cancelArmed) CancelRed.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.16f), label = "seekPill")
    Row(
        Modifier
            .background(fill, PillShape)
            .border(1.dp, Color.White.copy(alpha = if (cancelArmed) 0f else 0.12f), PillShape)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            when {
                cancelArmed -> Icons.Rounded.Close
                delta < 0L -> Icons.Rounded.FastRewind
                else -> Icons.Rounded.FastForward
            },
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
        )
        Text(
            if (cancelArmed) {
                stringResource(R.string.player_seek_release_to_cancel)
            } else {
                stringResource(
                    if (delta < 0L) R.string.player_seek_delta_back else R.string.player_seek_delta_forward,
                    formatDurationMillis(abs(delta)),
                )
            },
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Where in the whole video the drag lands, with a tick where playback was when it began. */
@Composable
private fun SeekLine(
    target: Long,
    start: Long,
    duration: Long,
    modifier: Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    Canvas(modifier.height(10.dp)) {
        val track = 4.dp.toPx()
        val y = (size.height - track) / 2f
        val radius = CornerRadius(track / 2f)
        val to = (target.toFloat() / duration).coerceIn(0f, 1f) * size.width
        val from = (start.toFloat() / duration).coerceIn(0f, 1f) * size.width
        drawRoundRect(Color.White.copy(alpha = 0.25f), Offset(0f, y), Size(size.width, track), radius)
        drawRoundRect(accent, Offset(0f, y), Size(to, track), radius)
        // Where playback was.
        drawRoundRect(Color.White.copy(alpha = 0.85f), Offset(from - 1.dp.toPx(), 0f), Size(2.dp.toPx(), size.height), CornerRadius(1.dp.toPx()))
        // Where it lands.
        drawCircle(Color.White, radius = 5.dp.toPx(), center = Offset(to, size.height / 2f))
    }
}

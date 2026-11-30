package io.github.aedev.flow.ui.components.videoplayer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.aedev.flow.R
import io.github.aedev.flow.player.EnhancedPlayerManager
import io.github.aedev.flow.player.GlobalPlayerState
import io.github.aedev.flow.player.state.EnhancedPlayerState
import io.github.aedev.flow.ui.components.videoplayer.motion.lerpClamped
import io.github.aedev.flow.ui.theme.PlayerScrimContent
import io.github.aedev.flow.ui.theme.PlayerScrimGestureHud
import io.github.aedev.flow.ui.theme.PlayerScrimMiniButton
import io.github.aedev.flow.ui.theme.PlayerScrimMiniTopButton
import io.github.aedev.flow.ui.utils.LocalWindowSizeClass
import io.github.aedev.flow.ui.utils.isMediumWidth

/**
 * Mini Player Controls - Dynamically arranges Play/Pause, Rewind/FastForward, and Next/Previous.
 */
@Composable
internal fun MiniPlayerControls(
    playerState: EnhancedPlayerState,
    showSkipControls: Boolean,
    showNextPrevControls: Boolean,
    sizeScale: Float = 1f,
    onPlayPause: () -> Unit,
    onSkipForward: () -> Unit,
    onSkipBack: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onClose: () -> Unit,
) {
    // MyTube: YouTube's floating player. A small close in the video's top corner, and back, play or pause
    // and forward in the dark bar docked under the video ([MiniPlayerChrome] draws the bar).
    Box(modifier = Modifier.fillMaxSize()) {
        IconButton(
            onClick = {
                EnhancedPlayerManager.getInstance().stop()
                GlobalPlayerState.hideMiniPlayer()
                onClose()
            },
            modifier = Modifier.align(Alignment.TopEnd).size(36.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.close),
                tint = PlayerScrimContent,
                modifier = Modifier.size(20.dp),
            )
        }
        Row(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(MiniControlBarHeight),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showNextPrevControls && !showSkipControls) {
                MiniBarButton(Icons.Rounded.SkipPrevious, stringResource(R.string.previous), onPrevious)
            } else {
                MiniBarButton(Icons.Rounded.Replay10, stringResource(R.string.ui_skip_back_10_seconds), onSkipBack)
            }
            IconButton(onClick = onPlayPause, modifier = Modifier.size(44.dp)) {
                if (playerState.isBuffering) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = PlayerScrimContent)
                } else {
                    Icon(
                        imageVector =
                            when {
                                playerState.hasEnded -> Icons.Rounded.Replay
                                playerState.playWhenReady -> Icons.Rounded.Pause
                                else -> Icons.Rounded.PlayArrow
                            },
                        contentDescription =
                            when {
                                playerState.hasEnded -> stringResource(R.string.ui_replay)
                                playerState.playWhenReady -> stringResource(R.string.pause)
                                else -> stringResource(R.string.play)
                            },
                        tint = PlayerScrimContent,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            if (showNextPrevControls && !showSkipControls) {
                MiniBarButton(Icons.Rounded.SkipNext, stringResource(R.string.next), onNext)
            } else {
                MiniBarButton(Icons.Rounded.Forward10, stringResource(R.string.ui_skip_forward_10_seconds), onSkipForward)
            }
        }
    }
}

@Composable
private fun MiniBarButton(
    imageVector: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(44.dp)) {
        Icon(imageVector, contentDescription = contentDescription, tint = PlayerScrimContent, modifier = Modifier.size(24.dp))
    }
}

/** The dark bar under the floating video that holds its controls. */
internal val MiniControlBarHeight = 48.dp

/**
 * The floating player's chrome, beside the video rather than inside its scaled box: the dark control
 * bar docked under the video, the progress line where they meet, and [controls] over both. It follows
 * the mini window and shows once the player has settled into it.
 */
@Composable
internal fun MiniPlayerChrome(
    state: PlayerDraggableState,
    miniWidth: Float,
    miniHeight: Float,
    restingY: () -> Float,
    progress: () -> Float,
    controls: @Composable (() -> Float) -> Unit,
) {
    val settled by remember(state) {
        derivedStateOf { state.expandFraction.value > 0.97f && state.openOrigin == null }
    }
    if (!settled) return
    val density = LocalDensity.current
    val videoHeight = with(density) { miniHeight.toDp() }
    val corner = MINI_PLAYER_CORNER_RADIUS_DP.dp
    Box(
        Modifier
            .graphicsLayer {
                translationX = state.offsetX.value
                translationY = restingY()
            }.size(with(density) { miniWidth.toDp() }, videoHeight + MiniControlBarHeight),
    ) {
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(MiniControlBarHeight)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(bottomStart = corner, bottomEnd = corner)),
        )
        LinearProgressIndicator(
            progress = progress,
            modifier = Modifier.padding(top = videoHeight - 2.dp).fillMaxWidth().height(2.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = Color.White.copy(alpha = 0.2f),
        )
        controls { state.expandFraction.value }
    }
}

@Composable
internal fun MiniPlayerButtonBackground(
    backgroundSize: Dp,
    backgroundColor: Color = PlayerScrimMiniButton,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(backgroundSize)
                .background(backgroundColor, CircleShape),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

package io.github.aedev.flow.ui.components.shared

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * MyTube's frosted chrome: the navigation bars and the mini player blur what scrolls behind them.
 * [state] is the page content's Haze source, or null while the viewer has turned blur off.
 */
@Immutable
data class GlassBlur(
    val state: HazeState? = null,
    /** 0 is a light frost that is mostly tint, 1 the strongest blur and the clearest glass. */
    val strength: Float = DEFAULT_STRENGTH,
) {
    val enabled: Boolean get() = state != null

    companion object {
        const val DEFAULT_STRENGTH = 0.6f
    }
}

val LocalGlassBlur = compositionLocalOf { GlassBlur() }

/**
 * Blurs what lies behind this element and lays [tint] over it, clipped to [shape]. The tint is the
 * surface the element would otherwise be filled with, so on the AMOLED palette the glass is black.
 * Without blur (turned off, or Android 11 and older, where Haze falls back) the tint goes nearly
 * opaque so text stays readable.
 */
@Composable
fun Modifier.glassBlur(
    tint: Color,
    shape: Shape? = null,
    /** What to blur; the window's page content when null. */
    source: HazeState? = null,
): Modifier {
    val glass = LocalGlassBlur.current
    if (glass.state == null) return this
    val state = source ?: glass.state
    val strength = glass.strength.coerceIn(0f, 1f)
    val style =
        remember(tint, strength) {
            HazeBlurStyle {
                blurRadius((12 + 28 * strength).dp)
                noiseFactor(0.06f)
                colorEffects(listOf(HazeColorEffect.tint(tint.copy(alpha = 0.82f - 0.34f * strength))))
                fallbackColorEffect(HazeColorEffect.tint(tint.copy(alpha = 0.94f)))
            }
        }
    // Performance mode blurs a downscaled copy: under this much blur it looks the same, at a fraction
    // of the cost of every frame a page scrolls beneath the dock.
    return (if (shape != null) clip(shape) else this).hazeBlur(HazeInput.Backdrop(state), style, performanceMode = HazePerformanceMode.Performance)
}

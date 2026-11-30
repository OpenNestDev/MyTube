package io.github.aedev.flow.ui.components.layout.navigation

import io.github.aedev.flow.data.account.YouTubeAccount
import coil3.compose.AsyncImage
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aedev.flow.R
import io.github.aedev.flow.ui.components.shared.LocalGlassBlur
import io.github.aedev.flow.ui.components.shared.glassBlur

/** The dock's full height, and its height shrunk to icons while a page scrolls down. */
private val DockHeight = 68.dp
private val DockCompactHeight = 54.dp

/** Space around the dock, and how much further in from each side it draws when shrunk. */
private val DockGap = 12.dp
private val DockShrinkSides = 36.dp
private val DockInset = 6.dp
private val DockIconSize = 23.dp
private val LensShape = RoundedCornerShape(percent = 50)
private val Pill = RoundedCornerShape(percent = 50)

/**
 * MyTube's dock, ported from Watchly: a floating glass pill over the page with each tab's icon above its
 * name. A tinted lens travels to the open tab, its leading edge on the stiff spring and its trailing edge
 * on the soft one, so it stretches on the way. While a page scrolls down ([compact]) the dock shrinks to
 * its icons; scrolling up brings it back. Tabs past five sit behind "More", as in the standard bar.
 */
@Composable
internal fun MyTubeDock(
    tabs: List<FlowTab>,
    selectedTab: FlowTab?,
    onTabSelected: (FlowTab) -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val (barTabs, overflowTabs) = splitTabsForOverflow(tabs, MAX_BAR_TABS)
    val slots = barTabs.size + if (overflowTabs.isEmpty()) 0 else 1
    val shown =
        when (selectedTab) {
            null -> -1
            in barTabs -> barTabs.indexOf(selectedTab)
            in overflowTabs -> slots - 1
            else -> -1
        }
    val colors = MaterialTheme.colorScheme
    val accent = colors.primary
    val haptics = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    // The You tab wears the account's own picture, as on YouTube.
    val avatar = YouTubeAccount.info.collectAsStateWithLifecycle().value?.thumbnailUrl
    // 0 the full dock, 1 shrunk to its icons: one spring every piece reads, so a scroll that changes its
    // mind half way just turns it around.
    val fold by animateFloatAsState(if (compact) 1f else 0f, spring(dampingRatio = 0.9f, stiffness = 380f), label = "dockFold")

    // The outer box never changes size: the app reads the bar's height to pad every page, and a dock
    // that shrank in place made each page lay itself out again on every frame of the fold, which is
    // what lagged scrolling Home and switching tabs. Only the pill inside animates.
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(vertical = DockGap)
            .height(DockHeight),
        contentAlignment = Alignment.BottomCenter,
    ) {
    BoxWithConstraints(
        Modifier
            .padding(horizontal = DockGap + 4.dp + DockShrinkSides * fold)
            .height(DockHeight - (DockHeight - DockCompactHeight) * fold),
    ) {
        val slot = (maxWidth - DockInset * 2) / slots.coerceAtLeast(1)
        // Which way the last move went, so the leading edge gets the stiff spring. Counted in slots, not
        // dp, so the dock shrinking under it does not knock the lens off its tab.
        var from by remember { mutableIntStateOf(shown) }
        val right = shown >= from
        SideEffect { from = shown }
        val lead = spring<Float>(dampingRatio = 1f, stiffness = 520f)
        val follow = spring<Float>(dampingRatio = 1f, stiffness = 170f)
        val startSlot = animateFloatAsState(shown.toFloat(), if (right) follow else lead, label = "lensStart")
        val endSlot = animateFloatAsState(shown + 1f, if (right) lead else follow, label = "lensEnd")
        val glass = LocalGlassBlur.current.enabled
        val highlight = Color.White.copy(alpha = 0.18f)

        Box(
            Modifier
                .fillMaxSize()
                // A soft drop shadow so the dock floats over the page.
                .shadow(18.dp, Pill, clip = false, ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.45f))
                .then(if (glass) Modifier.glassBlur(colors.surfaceContainer, Pill) else Modifier.background(colors.surfaceContainer, Pill))
                // A hairline of light along the top edge, fading down: the glass reads as lit from above.
                .border(1.dp, Brush.verticalGradient(listOf(highlight, Color.Transparent, Color.Transparent)), Pill)
                .padding(DockInset),
        ) {
            if (shown >= 0) {
                Box(
                    Modifier
                        .layout { measurable, constraints ->
                            val start = (slot * startSlot.value).roundToPx()
                            val width = (slot * (endSlot.value - startSlot.value)).roundToPx().coerceAtLeast(0)
                            val placeable = measurable.measure(Constraints.fixed(width, constraints.maxHeight))
                            layout(constraints.maxWidth, constraints.maxHeight) { placeable.placeRelative(start, 0) }
                        }.clip(LensShape)
                        .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.24f), accent.copy(alpha = 0.14f))))
                        .border(1.dp, Brush.verticalGradient(listOf(accent.copy(alpha = 0.45f), accent.copy(alpha = 0.08f))), LensShape),
                )
            }
            Row(Modifier.fillMaxSize()) {
                barTabs.forEachIndexed { index, tab ->
                    val selected = index == shown
                    DockItem(
                        icon = tab.icon(selected),
                        label = stringResource(tab.labelRes),
                        selected = selected,
                        modifier = Modifier.width(slot).fillMaxHeight(),
                        collapse = { fold },
                        avatarUrl = avatar.takeIf { tab == FlowTab.Library },
                    ) {
                        if (!selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onTabSelected(tab)
                    }
                }
                if (overflowTabs.isNotEmpty()) {
                    Box(Modifier.width(slot).fillMaxHeight()) {
                        DockItem(
                            icon = Icons.Filled.MoreHoriz,
                            label = stringResource(R.string.nav_more),
                            selected = shown == slots - 1,
                            modifier = Modifier.fillMaxSize(),
                            collapse = { fold },
                        ) { menuOpen = true }
                        FlowTabOverflowMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                            tabs = overflowTabs,
                            selectedTab = selectedTab,
                            onTabSelected = onTabSelected,
                        )
                    }
                }
            }
        }
    }
    }
}

/** One tab: its icon over its name, in the accent while open and lifted a little; pressed, it gives a little. */
@Composable
private fun DockItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier,
    collapse: () -> Float,
    avatarUrl: String? = null,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        when {
            pressed -> 0.9f
            selected -> 1.06f
            else -> 1f
        },
        spring(dampingRatio = 0.85f, stiffness = 320f),
        label = "dockScale",
    )
    val tint by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        tween(320, easing = FastOutSlowInEasing),
        label = "dockTint",
    )
    Column(
        modifier
            .clip(LensShape)
            .clickable(interaction, indication = null, onClick = onClick)
            .semantics {
                role = Role.Tab
                this.selected = selected
                contentDescription = label
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // Shrinking, the icon drops to the middle as the name fades and sinks away.
        val iconMotion =
            Modifier.size(DockIconSize).graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = 8.dp.toPx() * collapse()
            }
        if (avatarUrl != null) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = null,
                modifier =
                    iconMotion
                        .clip(CircleShape)
                        .then(if (selected) Modifier.border(1.5.dp, tint, CircleShape) else Modifier),
            )
        } else {
            Icon(icon, contentDescription = null, tint = tint, modifier = iconMotion)
        }
        Text(
            label,
            modifier =
                Modifier.padding(top = 2.dp).graphicsLayer {
                    val c = collapse()
                    alpha = (1f - c * 2.5f).coerceIn(0f, 1f)
                    translationY = 6.dp.toPx() * c
                },
            color = tint,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

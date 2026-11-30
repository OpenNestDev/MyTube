@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.aedev.flow.ui.screens.onboarding

import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Surface
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.aedev.flow.R
import io.github.aedev.flow.ui.components.layout.LocalFlowBottomInsets
import io.github.aedev.flow.ui.components.shared.FlowActionButton
import io.github.aedev.flow.ui.components.shared.drawSegmentedProgress

/** Draws the current step's hero at the given size; the screen builds it so it can be shared between steps. */
internal typealias HeroSlot = @Composable (size: Dp) -> Unit

private val TopBarHeight = 64.dp
private val TopBarStartPadding = 24.dp
private val TopBarEndPadding = 8.dp
private val ProgressHeight = 6.dp
private val BarSpacing = 12.dp
private val BottomBarPadding = 20.dp
private val HeaderSpacing = 12.dp
private val HeaderBottomPadding = 20.dp
private val SidePanePadding = 40.dp
private val SidePaneSpacing = 18.dp
private const val CURRENT_SEGMENT_WEIGHT = 2.4f

/**
 * MyTube's onboarding top, after OpenTune's welcome: a round back button, the steps as dots with the
 * current one drawn out into a short bar, and a round Skip.
 */
@Composable
internal fun OnboardingTopBar(
    step: OnboardingStep,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(TopBarHeight)
                .padding(horizontal = 16.dp),
    ) {
        if (!step.showsProgress) return@Box
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.align(Alignment.CenterStart).size(48.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.onboarding_btn_back))
            }
        }
        StepDots(step, Modifier.align(Alignment.Center))
        Surface(
            onClick = onSkip,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.align(Alignment.CenterEnd).height(44.dp),
        ) {
            Box(Modifier.padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.onboarding_btn_skip), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** The steps as dots, the current one drawn out into a short bar, those done in the accent. */
@Composable
private fun StepDots(
    step: OnboardingStep,
    modifier: Modifier,
) {
    val steps = OnboardingStep.progressSteps
    val current = steps.indexOf(step)
    val label = stringResource(R.string.onboarding_progress, current + 1, steps.size)
    Row(
        modifier.semantics(mergeDescendants = true) { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        steps.forEachIndexed { index, _ ->
            val width by animateDpAsState(if (index == current) 22.dp else 7.dp, spring(dampingRatio = 0.7f, stiffness = 500f), label = "dot")
            val colour by animateColorAsState(
                if (index <= current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
                label = "dotColour",
            )
            Box(Modifier.size(width = width, height = 7.dp).clip(CircleShape).background(colour))
        }
    }
}

@Composable
internal fun OnboardingBottomBar(
    state: OnboardingUiState,
    onBack: () -> Unit,
    onNext: () -> Unit,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // MyTube: OpenTune's bottom, one full-width button over a fade the step's content dissolves into.
    // Back is the round button at the top.
    val page = MaterialTheme.colorScheme.background
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(0f to page.copy(alpha = 0f), 0.35f to page.copy(alpha = 0.88f), 1f to page))
                .padding(bottom = LocalFlowBottomInsets.current.contentBottom)
                .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val wide = Modifier.fillMaxWidth().height(56.dp)
        if (state.step == OnboardingStep.WELCOME) {
            FlowActionButton(
                stringResource(R.string.onboarding_get_started),
                onNext,
                wide,
                trailing = Icons.AutoMirrored.Outlined.ArrowForward,
            )
            TextButton(onClick = onRestore, modifier = Modifier.padding(top = 4.dp).height(48.dp)) {
                Text(stringResource(R.string.onboarding_restore_backup), style = MaterialTheme.typography.titleMedium)
            }
            return@Column
        }
        when {
            state.step == OnboardingStep.READY -> {
                FlowActionButton(
                    stringResource(R.string.onboarding_start_watching),
                    onNext,
                    wide,
                    leading = Icons.Rounded.PlayArrow,
                )
            }

            !state.canAdvance -> {
                FlowActionButton(
                    text = pluralStringResource(R.plurals.onboarding_pick_more, state.topicsLeft, state.topicsLeft),
                    onClick = onNext,
                    modifier = wide,
                    enabled = false,
                )
            }

            else -> {
                FlowActionButton(
                    stringResource(R.string.onboarding_btn_continue),
                    onNext,
                    wide,
                    trailing = Icons.AutoMirrored.Outlined.ArrowForward,
                )
            }
        }
    }
}

/** The hero, title and subtitle at the top of a step's list. */
internal fun LazyListScope.stepHeader(
    hero: HeroSlot,
    title: String,
    subtitle: String,
) {
    item(key = "header") {
        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = HeaderBottomPadding),
            verticalArrangement = Arrangement.spacedBy(HeaderSpacing),
        ) {
            hero(HeroSmall)
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMediumEmphasized,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal data class StepCopy(
    val title: String,
    val subtitle: String,
)

/** The title and subtitle a step shows, in its list header or beside it in the start pane. */
@Composable
internal fun stepCopy(
    state: OnboardingUiState,
    step: OnboardingStep,
): StepCopy =
    when (step) {
        OnboardingStep.INTERESTS -> {
            StepCopy(
                stringResource(R.string.onboarding_interests_title),
                if (state.topicsLeft > 0) {
                    stringResource(R.string.onboarding_interests_hint, MIN_TOPICS, state.topicsLeft)
                } else {
                    stringResource(R.string.onboarding_interests_ready)
                },
            )
        }

        OnboardingStep.LOOK -> {
            StepCopy(stringResource(R.string.onboarding_look_title), stringResource(R.string.onboarding_look_subtitle))
        }

        OnboardingStep.CHANNELS -> {
            StepCopy(stringResource(R.string.onboarding_channels_title), stringResource(R.string.onboarding_channels_subtitle))
        }

        OnboardingStep.ARTISTS -> {
            StepCopy(stringResource(R.string.onboarding_artists_title), stringResource(R.string.onboarding_artists_subtitle))
        }

        OnboardingStep.ALERTS -> {
            StepCopy(stringResource(R.string.onboarding_alerts_title), stringResource(R.string.onboarding_alerts_subtitle))
        }

        OnboardingStep.IMPORT -> {
            StepCopy(
                stringResource(R.string.onboarding_import_title),
                state.importProfileName?.let { stringResource(R.string.onboarding_import_subtitle_profile, it) }
                    ?: stringResource(R.string.onboarding_import_subtitle),
            )
        }

        OnboardingStep.WELCOME, OnboardingStep.READY -> {
            StepCopy("", "")
        }
    }

/** The start pane of the two-pane layout: the hero, a large title and the subtitle. */
@Composable
internal fun StepSidePane(
    hero: HeroSlot,
    copy: StepCopy,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(SidePanePadding),
        verticalArrangement = Arrangement.spacedBy(SidePaneSpacing),
    ) {
        hero(HeroSide)
        Text(
            text = copy.title,
            style = MaterialTheme.typography.displaySmallEmphasized,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = copy.subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

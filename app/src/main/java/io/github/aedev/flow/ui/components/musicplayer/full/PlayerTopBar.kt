package io.github.aedev.flow.ui.components.musicplayer.full

import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.aedev.flow.R
import io.github.aedev.flow.ui.components.shared.FlowConnectedToggleGroup
import io.github.aedev.flow.ui.components.shared.FlowToggleOption
import io.github.aedev.flow.ui.screens.music.MusicCastViewModel
import io.github.aedev.flow.ui.screens.playon.LocalPlayOn
import io.github.aedev.flow.ui.screens.playon.PlayOnButton
import io.github.aedev.flow.ui.components.videoplayer.controls.PlayerPillIconButton
import io.github.aedev.flow.ui.theme.PlayerScrimAffordance
import io.github.aedev.flow.ui.theme.PlayerScrimContent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerTopBar(
    playingFrom: String,
    modifier: Modifier = Modifier,
    contentColor: Color = Color.White,
    modeSwitch: (@Composable () -> Unit)? = null,
    cast: MusicCastViewModel = hiltViewModel(),
) {
    val elsewhere =
        LocalPlayOn.current
            ?.elsewhere
            ?.collectAsStateWithLifecycle()
            ?.value
            ?.name
    val castTo =
        cast.device
            .collectAsStateWithLifecycle()
            .value
            ?.friendlyName
    CenterAlignedTopAppBar(
        title = {
            if (modeSwitch != null) {
                modeSwitch()
            } else {
                // MyTube: OpenTune's top: a grab handle over one quiet line of where it plays from.
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    androidx.compose.foundation.layout.Box(
                        Modifier
                            .padding(bottom = 6.dp)
                            .size(width = 36.dp, height = 5.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(contentColor.copy(alpha = 0.35f)),
                    )
                    // On a scrim pill: the cover runs up under this line, and bright art swallowed it bare.
                    androidx.compose.material3.Surface(
                        color = PlayerScrimAffordance,
                        contentColor = PlayerScrimContent,
                        shape = androidx.compose.foundation.shape.CircleShape,
                    ) {
                        Text(
                            text =
                                (elsewhere ?: castTo)?.let { stringResource(R.string.play_on_playing_on, it) }
                                    ?: playingFrom.takeIf { it.isNotBlank() }?.let { stringResource(R.string.playing_from) + " " + it }
                                    ?: stringResource(R.string.now_playing),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        },
        navigationIcon = { MusicSettingsMenu() },
        actions = {
            MusicCastButton(cast)
            PlayOnButton(tint = contentColor)
        },
        colors =
            TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = Color.Transparent,
            ),
        modifier = modifier,
        windowInsets =
            androidx.compose.foundation.layout
                .WindowInsets(0, 0, 0, 0),
    )
}

/** The Song/Video switch that takes the title's place when it is turned on in Settings. */
@Composable
internal fun PlayerModeSwitch(
    showsVideo: Boolean,
    onSelect: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowConnectedToggleGroup(
        options =
            listOf(
                FlowToggleOption(false, stringResource(R.string.music_player_mode_song)),
                FlowToggleOption(true, stringResource(R.string.music_player_mode_video)),
            ),
        selected = showsVideo,
        onSelected = onSelect,
        modifier = modifier.width(ModeSwitchWidth),
    )
}

private val ModeSwitchWidth = 208.dp
private val MenuButtonSize = 40.dp
private val MenuIconSize = 24.dp

/** MyTube: the music settings from the player's top: its look, lyrics, language, playback and sound. */
@Composable
private fun MusicSettingsMenu() {
    val navigator = io.github.aedev.flow.ui.components.layout.navigation.LocalMediaNavigator.current
    var open by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.foundation.layout.Box {
        PlayerPillIconButton(
            onClick = { open = true },
            icon = androidx.compose.material.icons.Icons.Rounded.MoreHoriz,
            contentDescription = stringResource(R.string.more_options),
            buttonSize = MenuButtonSize,
            iconSize = MenuIconSize,
        )
        androidx.compose.material3.DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            fun go(target: io.github.aedev.flow.ui.components.settings.SettingsTarget) {
                open = false
                navigator.openSettings(target)
            }
            val target = { d: io.github.aedev.flow.ui.components.settings.SettingsDestination, highlight: String? ->
                io.github.aedev.flow.ui.components.settings.SettingsTarget(d, highlight = highlight)
            }
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(stringResource(R.string.player_appearance_title)) },
                onClick = { go(target(io.github.aedev.flow.ui.components.settings.SettingsDestination.PLAYER_APPEARANCE, null)) },
            )
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(stringResource(R.string.music_settings_lyrics)) },
                onClick = { go(target(io.github.aedev.flow.ui.components.settings.SettingsDestination.PLAYBACK, "playback.lyrics_on_demand")) },
            )
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(stringResource(R.string.settings_language_region_title)) },
                onClick = { go(target(io.github.aedev.flow.ui.components.settings.SettingsDestination.LANGUAGE_REGION, null)) },
            )
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(stringResource(R.string.settings_playback_title)) },
                onClick = { go(target(io.github.aedev.flow.ui.components.settings.SettingsDestination.PLAYBACK, null)) },
            )
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(stringResource(R.string.equalizer)) },
                onClick = {
                    open = false
                    navigator.openEqualizer()
                },
            )
            androidx.compose.material3.DropdownMenuItem(
                text = { Text(stringResource(R.string.settings_music_home_title)) },
                onClick = { go(target(io.github.aedev.flow.ui.components.settings.SettingsDestination.MUSIC_HOME, null)) },
            )
        }
    }
}

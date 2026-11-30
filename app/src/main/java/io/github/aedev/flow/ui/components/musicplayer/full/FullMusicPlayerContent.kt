package io.github.aedev.flow.ui.components.musicplayer.full

import com.opentune.ui.player.icon
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import io.github.aedev.flow.ui.components.layout.navigation.LocalMediaNavigator
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import io.github.aedev.flow.player.RepeatMode
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import io.github.aedev.flow.data.local.MusicPlayerBackgroundStyle
import io.github.aedev.flow.data.music.model.MusicTrack
import io.github.aedev.flow.player.EnhancedMusicPlayerManager
import io.github.aedev.flow.player.SleepTimerManager
import io.github.aedev.flow.ui.components.musicplayer.common.PlayerBackdropColors
import io.github.aedev.flow.ui.components.musicplayer.controls.PlayerProgressSlider
import io.github.aedev.flow.ui.components.musicplayer.lyrics.DEFAULT_LYRICS_TEXT_SIZE
import io.github.aedev.flow.ui.components.musicplayer.lyrics.LARGE_LYRICS_TEXT_SIZE
import io.github.aedev.flow.ui.components.musicplayer.lyrics.lyricsBackdrop
import io.github.aedev.flow.ui.components.musicplayer.motion.MusicSideSwipeHud
import io.github.aedev.flow.ui.components.musicplayer.motion.musicSideSwipes
import io.github.aedev.flow.ui.components.musicplayer.motion.rememberMusicSideSwipes
import io.github.aedev.flow.ui.components.musicplayer.queue.queuePullUpGesture
import io.github.aedev.flow.ui.components.musicplayer.queue.rememberQueuePullUpState
import io.github.aedev.flow.ui.components.musicplayer.sheet.PlayerPanel
import io.github.aedev.flow.ui.components.musicplayer.sheet.PlayerPanelRequestEffect
import io.github.aedev.flow.ui.components.shared.MediaPalette
import io.github.aedev.flow.ui.components.shared.MediaPlaybackControls
import io.github.aedev.flow.ui.components.shared.MediaSleepTimerSheet
import io.github.aedev.flow.ui.components.shared.SkipDirection
import io.github.aedev.flow.ui.screens.music.MusicPlayerViewModel
import io.github.aedev.flow.ui.screens.music.MusicVideoSwitchViewModel
import io.github.aedev.flow.ui.screens.music.sharedMusicPlayerViewModel
import io.github.aedev.flow.ui.utils.LocalWindowIsLandscape
import io.github.aedev.flow.ui.utils.LocalWindowSizeClass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FullMusicPlayerContent(
    track: MusicTrack,
    isPlayerSheetExpanded: Boolean,
    palette: MediaPalette,
    backdrop: PlayerBackdropColors,
    backgroundStyle: MusicPlayerBackgroundStyle,
    hideArtwork: Boolean,
    sleepTimerButton: Boolean,
    splitTransport: Boolean = false,
    lyricsOnCover: Boolean = false,
    // The transport, seek bar, like and download and the action row draw with this scheme.
    controlScheme: ColorScheme = MaterialTheme.colorScheme,
    onLyricsShownChange: (Boolean) -> Unit = {},
    panelRequest: PlayerPanel? = null,
    onPanelRequestHandled: () -> Unit = {},
    viewModel: MusicPlayerViewModel = sharedMusicPlayerViewModel(),
    videoSwitch: MusicVideoSwitchViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val artistScope = rememberCoroutineScope()
    val positionState = viewModel.currentPositionMs.collectAsState()
    val density = LocalDensity.current
    val colorScheme = MaterialTheme.colorScheme

    val thumbnailUrl = uiState.currentTrack?.highResThumbnailUrl ?: track.highResThumbnailUrl
    val sheets = remember { FullPlayerSheetState() }
    var previewDirection by remember { mutableStateOf<SkipDirection?>(null) }
    val musicPlayer by EnhancedMusicPlayerManager.playerInstance.collectAsState()
    val videoSwitchEnabled by videoSwitch.isEnabled.collectAsState()
    val videoMode by videoSwitch.videoMode.collectAsState()
    val videoLoading by videoSwitch.isLoading.collectAsState()
    var videoShowing by remember { mutableStateOf(false) }
    // The surface mounts only on the open player: mounting it is what makes the service decode video.
    val videoPlayer = musicPlayer?.takeIf { videoSwitchEnabled && videoMode && isPlayerSheetExpanded }

    val previousTrack = uiState.queue.getOrNull(uiState.currentQueueIndex - 1)
    val nextTrack = uiState.queue.getOrNull(uiState.currentQueueIndex + 1)
    val previewTrack =
        when (previewDirection) {
            SkipDirection.NEXT -> nextTrack
            SkipDirection.PREVIOUS -> previousTrack
            null -> null
        }

    // Both the hold-press preview and the artwork drag carousel swap the background art too,
    // so the immersive/blur backdrops track whatever cover the user is currently peeking at.
    var artworkDragPreview by remember { mutableStateOf<SkipDirection?>(null) }
    LaunchedEffect(thumbnailUrl) { artworkDragPreview = null }
    val backgroundPreviewTrack =
        when (artworkDragPreview ?: previewDirection) {
            SkipDirection.NEXT -> nextTrack
            SkipDirection.PREVIOUS -> previousTrack
            null -> null
        }
    val backgroundThumbnailUrl = backgroundPreviewTrack?.highResThumbnailUrl ?: thumbnailUrl

    LaunchedEffect(musicPlayer) {
        SleepTimerManager.attachToPlayer(
            player = musicPlayer,
        ) {
            EnhancedMusicPlayerManager.player?.pause()
        }
    }

    var showLyricsSheet by remember { mutableStateOf(false) }
    DisposableEffect(showLyricsSheet) {
        onLyricsShownChange(showLyricsSheet)
        onDispose { onLyricsShownChange(false) }
    }

    FullPlayerSheets(sheets, uiState.currentTrack, isPlayerSheetExpanded)

    LaunchedEffect(track.videoId) {
        // A song swapped for its video keeps the song's related list rather than fetching another.
        viewModel.fetchRelatedContent(videoSwitch.listenId(track.videoId))
        // [track] comes from the manager a frame late, so a different song here only means a newer one was chosen.
        if (EnhancedMusicPlayerManager.currentTrack.value?.videoId == track.videoId) viewModel.warmLyrics(track)
    }

    DisposableEffect(isPlayerSheetExpanded) {
        viewModel.setPlayerOpen(isPlayerSheetExpanded)
        onDispose { viewModel.setPlayerOpen(false) }
    }

    if (isPlayerSheetExpanded) {
        DisposableEffect(Unit) {
            EnhancedMusicPlayerManager.acquirePreciseProgress()
            onDispose { EnhancedMusicPlayerManager.releasePreciseProgress() }
        }
    }

    val queueSwipes by viewModel.queueSwipes.collectAsState()
    val queueActions = rememberPlayerQueueActions(viewModel, sheets)

    val immersiveBackground = backgroundStyle == MusicPlayerBackgroundStyle.IMMERSIVE
    var lyricsInPlace by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(immersiveBackground) { if (!immersiveBackground) lyricsInPlace = false }
    val displayTitle = previewTrack?.title ?: uiState.currentTrack?.title ?: track.title
    val displayArtist = previewTrack?.artist ?: uiState.currentTrack?.artist ?: track.artist

    val panes = rememberPlayerPanes()
    val layout =
        musicPlayerLayoutFor(LocalWindowSizeClass.current, LocalWindowIsLandscape.current).let {
            // The side pane needs two partitions; a window the scaffold keeps to one splits instead.
            if (it == MusicPlayerLayout.WIDE && !panes.showsSidePane) MusicPlayerLayout.SPLIT else it
        }
    val isWide = layout == MusicPlayerLayout.WIDE
    val inPlaceAvailable = lyricsShowInPlace(lyricsOnCover, backgroundStyle, layout)
    val lyricsInPlaceShown = lyricsInPlace && inPlaceAvailable
    var sidePaneTab by rememberSaveable { mutableStateOf(PlayerSidePaneTab.UP_NEXT) }
    val selectSidePaneTab: (PlayerSidePaneTab) -> Unit = { tab ->
        if (tab == PlayerSidePaneTab.LYRICS) uiState.currentTrack?.let { viewModel.ensureLyricsLoaded(it) }
        sidePaneTab = tab
    }
    val openLyricsSheet = {
        uiState.currentTrack?.let { viewModel.ensureLyricsLoaded(it) }
        showLyricsSheet = true
    }
    val showLyricsInPlace = {
        uiState.currentTrack?.let { viewModel.ensureLyricsLoaded(it) }
        lyricsInPlace = true
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().musicPlayerKeyboardShortcuts(isPlayerSheetExpanded && !sheets.sleepTimer, viewModel),
    ) {
        val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBarPx = with(density) { navBarPadding.toPx() }

        val reservedHeight = statusBarPadding + 56.dp + 32.dp + 32.dp + 20.dp + 72.dp + 64.dp + navBarPadding
        val availableForArtwork = maxHeight - reservedHeight
        val columnWidth = if (layout == MusicPlayerLayout.PORTRAIT_LARGE) min(maxWidth, PortraitLargeMaxWidth) else maxWidth
        val artworkMaxWidth = columnWidth - (PlayerHorizontalPadding * 2)
        val artworkSize = min(availableForArtwork, artworkMaxWidth).coerceAtLeast(160.dp)

        val queueState =
            rememberQueuePullUpState(
                enabled = isPlayerSheetExpanded && !isWide,
                hiddenY = constraints.maxHeight.toFloat() + navBarPx,
            )
        LaunchedEffect(isPlayerSheetExpanded) {
            if (!isPlayerSheetExpanded) showLyricsSheet = false
        }
        PlayerPanelRequestEffect(panelRequest, isPlayerSheetExpanded, onPanelRequestHandled) { panel ->
            val queue = panel == PlayerPanel.QUEUE
            val tab = if (queue) PlayerSidePaneTab.UP_NEXT else PlayerSidePaneTab.LYRICS
            if (isWide) {
                selectSidePaneTab(tab)
            } else if (queue) {
                queueState.open()
            } else if (inPlaceAvailable) {
                showLyricsInPlace()
            } else {
                openLyricsSheet()
            }
        }
        val queueCoversArtwork by remember(queueState) { derivedStateOf { queueState.fraction() > QUEUE_COVERS_ARTWORK } }
        val animatedArtwork =
            rememberAnimatedArtwork(
                track = uiState.currentTrack,
                // Immersive mode plays it as the background, so hiding the artwork box does not hide it there.
                allowed = videoPlayer == null && (immersiveBackground || !hideArtwork),
                running = isPlayerSheetExpanded && !showLyricsSheet && !queueCoversArtwork,
                tallSpace = immersiveBackground && layout != MusicPlayerLayout.WIDE && layout != MusicPlayerLayout.SPLIT,
                shown = artworkDragPreview == null && previewDirection == null,
            )

        val slots =
            NowPlayingSlots(
                topBar = { modifier ->
                    PlayerTopBar(
                        playingFrom = uiState.playingFrom,
                        modifier = modifier,
                        contentColor = colorScheme.onSurface,
                        modeSwitch =
                            if (videoSwitchEnabled) {
                                { PlayerModeSwitch(showsVideo = videoMode, onSelect = videoSwitch::select) }
                            } else {
                                null
                            },
                    )
                },
                artwork = { modifier ->
                    NowPlayingArtwork(
                        immersive = immersiveBackground,
                        isPlaying = uiState.isPlaybackActive,
                        thumbnailUrl = thumbnailUrl,
                        previousTrack = previousTrack,
                        nextTrack = nextTrack,
                        previewDirection = previewDirection,
                        // Spinners in the warm, collapsed tree animate at alpha 0 otherwise.
                        isLoading = (uiState.isLoading || videoLoading) && isPlayerSheetExpanded,
                        hideArtwork = hideArtwork,
                        videoShowing = videoShowing,
                        videoPlayer = videoPlayer,
                        animatedArtwork = animatedArtwork,
                        viewModel = viewModel,
                        onDragPreviewChange = { artworkDragPreview = it },
                        onVideoShowingChange = { videoShowing = it },
                        modifier = modifier,
                    )
                },
                header = { modifier ->
                    // MyTube: OpenTune's title row: the title, its artists, a heart and "…".
                    val navigator = LocalMediaNavigator.current
                    val headerTrack = previewTrack ?: uiState.currentTrack
                    // The line being sung, under the title; lyrics load as the player opens.
                    LaunchedEffect(uiState.currentTrack?.videoId, isPlayerSheetExpanded) {
                        if (isPlayerSheetExpanded) uiState.currentTrack?.let { viewModel.ensureLyricsLoaded(it) }
                    }
                    val previewLyrics =
                        remember(uiState.syncedLyrics, uiState.isLyricsLoading, uiState.lyricsAutoRomanize) {
                            openTuneLyrics(uiState.syncedLyrics, uiState.isLyricsLoading, uiState.lyricsAutoRomanize)
                        }
                    OpenTuneInk(controlScheme) {
                      Column(modifier) {
                        com.opentune.ui.player.TitleRow(
                            title = displayTitle,
                            artist = displayArtist,
                            liked = uiState.isLiked,
                            onLike = { viewModel.toggleLike() },
                            onMore = { sheets.moreOptions = true },
                            onArtist = { name ->
                                if (headerTrack != null) {
                                    artistScope.launch {
                                        val artists = viewModel.resolveArtists(headerTrack)
                                        val named = artists.firstOrNull { it.name.equals(name, ignoreCase = true) }
                                        when {
                                            named != null -> navigator.openArtist(named.id.orEmpty())
                                            artists.size == 1 -> navigator.openArtist(artists.first().id.orEmpty())
                                            artists.size > 1 -> sheets.artists = artists
                                        }
                                    }
                                }
                            },
                        )
                        if (previewLyrics !is com.opentune.ui.LyricsState.NotFound) {
                            com.opentune.ui.player.LyricPreview(
                                previewLyrics,
                                position = { positionState.value + uiState.lyricsSyncOffsetMs },
                                onOpen = { if (inPlaceAvailable) showLyricsInPlace() else openLyricsSheet() },
                                modifier = Modifier.padding(top = 4.dp),
                                plain = true,
                            )
                        }
                      }
                    }
                },
                progress = { modifier ->
                    // MyTube: OpenTune's seek bar.
                    OpenTuneInk(controlScheme) {
                        com.opentune.ui.player.SeekBar(
                            position = { positionState.value },
                            buffered = { positionState.value },
                            durationMs = uiState.duration,
                            onSeek = { viewModel.seekTo(it) },
                            modifier = modifier,
                            playing = uiState.isPlaying && isPlayerSheetExpanded && !showLyricsSheet && !queueCoversArtwork,
                        )
                    }
                },
                controls = { modifier ->
                    // MyTube: OpenTune's transport: large bare glyphs with a bloom behind each press.
                    OpenTuneInk(controlScheme) {
                      Column(modifier) {
                        com.opentune.ui.player.PlayerControls(
                            isPlaying = uiState.isPlaying,
                            isBuffering = uiState.isBuffering && isPlayerSheetExpanded,
                            hasNext = nextTrack != null,
                            onTogglePlay = { viewModel.togglePlayPause() },
                            onNext = { viewModel.skipToNext() },
                            onPrevious = { viewModel.skipToPrevious() },
                            animate = isPlayerSheetExpanded,
                            progress = { if (uiState.duration > 0) positionState.value / uiState.duration.toFloat() else 0f },
                        )
                        com.opentune.ui.player.VolumeBar(Modifier.padding(vertical = 4.dp))
                      }
                    }
                },
                actions = { modifier ->
                    // MyTube: OpenTune's bottom row: lyrics, a glass pill of sleep, shuffle and repeat, and the queue.
                    val lyricsActive = if (isWide) sidePaneTab == PlayerSidePaneTab.LYRICS else showLyricsSheet || lyricsInPlaceShown
                    val outputRoute = com.opentune.ui.player.rememberOutputRoute()
                    val device = com.opentune.ui.player.rememberOutputDeviceName()
                    val outputContext = LocalContext.current
                    OpenTuneInk(controlScheme) {
                      Column(modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            com.opentune.ui.player.GlassToggle(com.opentune.ui.player.PlayerIcons.Lyrics, "Lyrics", lyricsActive, {
                                when {
                                    isWide -> selectSidePaneTab(PlayerSidePaneTab.LYRICS)
                                    lyricsInPlaceShown -> lyricsInPlace = false
                                    inPlaceAvailable -> showLyricsInPlace()
                                    else -> openLyricsSheet()
                                }
                            })
                            com.opentune.ui.player.MorphPill(
                                second = false,
                                animate = false,
                                firstFill = Color.White.copy(alpha = 0.14f),
                                secondFill = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f),
                                first = { enabled ->
                                    Row(Modifier.height(52.dp), verticalAlignment = Alignment.CenterVertically) {
                                        com.opentune.ui.player.PillButton(
                                            outputRoute.icon,
                                            "Audio output",
                                            false,
                                            { showOutputSwitcher(outputContext) },
                                            enabled = enabled,
                                        )
                                        PillDivider()
                                        com.opentune.ui.player.PillButton(Icons.Rounded.Bedtime, "Sleep timer", SleepTimerManager.isActive, { sheets.sleepTimer = true }, enabled = enabled)
                                    }
                                },
                                secondContent = { },
                            )
                            com.opentune.ui.player.GlassToggle(
                                Icons.AutoMirrored.Rounded.FormatListBulleted,
                                "Queue",
                                isWide && sidePaneTab == PlayerSidePaneTab.UP_NEXT,
                                { if (isWide) selectSidePaneTab(PlayerSidePaneTab.UP_NEXT) else queueState.open() },
                            )
                        }
                        // Where the sound is going, under the pill, as OpenTune shows it.
                        Text(
                            device,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 6.dp),
                        )
                      }
                    }
                },
            )

        val lyricsDim =
            animateFloatAsState(
                targetValue = if (lyricsInPlaceShown) IN_PLACE_LYRICS_DIM else 0f,
                animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
                label = "inPlaceLyricsDim",
            )
        PlayerBackground(
            thumbnailUrl = backgroundThumbnailUrl,
            style = backgroundStyle,
            backdrop = backdrop,
            artworkAtStart = layout == MusicPlayerLayout.WIDE || layout == MusicPlayerLayout.SPLIT,
            animatedArtwork = animatedArtwork.takeIf { immersiveBackground },
            preloadCovers =
                listOfNotNull(nextTrack?.highResThumbnailUrl, previousTrack?.highResThumbnailUrl)
                    .takeIf { immersiveBackground && isPlayerSheetExpanded }
                    .orEmpty(),
            trackId = track.videoId,
            motionRunning = isPlayerSheetExpanded && uiState.isPlaybackActive && !showLyricsSheet && !queueCoversArtwork,
            dim = { lyricsDim.value },
        )

        val sideSwipes =
            rememberMusicSideSwipes(layout, isPlayerSheetExpanded) {
                queueState.fraction() > 0f || showLyricsSheet || lyricsInPlaceShown
            }
        val pullUpQueue = Modifier.musicSideSwipes(sideSwipes).queuePullUpGesture(queueState, enabled = isPlayerSheetExpanded && !isWide)
        val paneLyricsBackdrop = remember(palette.base) { lyricsBackdrop(palette.base) }
        when (layout) {
            MusicPlayerLayout.COMPACT -> {
                val inPlaceLyrics: @Composable (Modifier) -> Unit = { modifier ->
                    NowPlayingLyricsInPlace(
                        uiState = uiState,
                        viewModel = viewModel,
                        accentColor = colorScheme.primary,
                        backdropColor = paneLyricsBackdrop,
                        contentColor = colorScheme.onSurface,
                        positionState = positionState,
                        active = inPlaceLyricsActive(isPlayerSheetExpanded, lyricsInPlaceShown, showLyricsSheet, queueCoversArtwork),
                        onOpenFullScreen = openLyricsSheet,
                        modifier = modifier,
                    )
                }
                CompactPlayerLayout(
                    slots = slots,
                    artworkSize = artworkSize,
                    queueFraction = queueState::fraction,
                    bottomInset = navBarPadding,
                    modifier = pullUpQueue,
                    lyrics = inPlaceLyrics.takeIf { lyricsInPlaceShown },
                )
            }

            MusicPlayerLayout.PORTRAIT_LARGE -> {
                CompactPlayerLayout(
                    slots = slots,
                    artworkSize = artworkSize,
                    queueFraction = queueState::fraction,
                    bottomInset = navBarPadding,
                    modifier = Modifier.align(Alignment.TopCenter).widthIn(max = PortraitLargeMaxWidth).then(pullUpQueue),
                )
            }

            MusicPlayerLayout.SPLIT -> {
                SplitPlayerLayout(slots, queueState::fraction, pullUpQueue)
            }

            MusicPlayerLayout.WIDE -> {
                WidePlayerLayout(slots, panes, immersive = immersiveBackground) { modifier ->
                    NowPlayingSidePane(
                        tab = sidePaneTab,
                        onTabChange = selectSidePaneTab,
                        onOpenFullLyrics = openLyricsSheet,
                        lyricsBackdrop = paneLyricsBackdrop,
                        uiState = uiState,
                        viewModel = viewModel,
                        positionState = positionState,
                        isPlayerSheetExpanded = isPlayerSheetExpanded,
                        showLyricsSheet = showLyricsSheet,
                        queueSwipes = queueSwipes,
                        queueActions = queueActions,
                        modifier = modifier,
                    )
                }
            }
        }

        MusicSideSwipeHud(sideSwipes)
        val queueSheetModifier =
            if (layout == MusicPlayerLayout.PORTRAIT_LARGE) {
                Modifier.align(Alignment.TopCenter).widthIn(max = PortraitLargeQueueMaxWidth)
            } else {
                Modifier
            }
        NowPlayingQueueSheet(queueState, uiState, queueSwipes, queueActions, queueSheetModifier)

        val largeLyrics = layout == MusicPlayerLayout.WIDE || layout == MusicPlayerLayout.PORTRAIT_LARGE
        NowPlayingLyricsSheet(
            uiState = uiState,
            viewModel = viewModel,
            visible = showLyricsSheet,
            retainContent = isPlayerSheetExpanded,
            backdropBaseColor = palette.base,
            accentColor = colorScheme.primary,
            fallbackTitle = track.title,
            fallbackArtist = track.artist,
            artworkUrl = thumbnailUrl,
            positionState = positionState,
            baseTextSize = if (largeLyrics) LARGE_LYRICS_TEXT_SIZE else DEFAULT_LYRICS_TEXT_SIZE,
            onDismiss = { showLyricsSheet = false },
        )

        // Hosted here rather than at app level so it picks up the palette-derived scheme.
        if (sheets.sleepTimer) {
            MediaSleepTimerSheet(onDismiss = { sheets.sleepTimer = false })
        }
    }
}

// Past this the queue sheet hides the artwork, so nothing behind it needs to move.
private const val QUEUE_COVERS_ARTWORK = 0.95f

/** Upright tablets keep the phone column, centred at this width. */
private val PortraitLargeMaxWidth = 600.dp
private val PortraitLargeQueueMaxWidth = 640.dp

/** The hairline between two halves of OpenTune's player pill. */
@Composable
private fun PillDivider() {
    Box(Modifier.width(1.dp).fillMaxHeight().background(Color.White.copy(alpha = 0.16f)))
}

/** The player's scheme, with its ink as the content colour: OpenTune's parts draw in it, and outside a Surface it was black. */
@Composable
private fun OpenTuneInk(
    scheme: androidx.compose.material3.ColorScheme,
    content: @Composable () -> Unit,
) = MaterialTheme(colorScheme = scheme) {
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.material3.LocalContentColor provides scheme.onSurface,
        content = content,
    )
}

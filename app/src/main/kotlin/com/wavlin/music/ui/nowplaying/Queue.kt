/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.nowplaying

import com.wavlin.music.ui.kit.pinkGlassPanel
import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.wavlin.music.ui.kit.ItemThumbnail
import com.wavlin.music.ui.kit.LocalPinkLilyTheme
import com.wavlin.music.ui.kit.artworkShape
import com.wavlin.music.ui.kit.pinkLilyHazeStyle
import com.wavlin.music.ui.kit.pureBlackHazeStyle
import com.wavlin.music.core.util.joinByBullet
import com.wavlin.music.core.util.joinToArtistString
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import com.wavlin.music.ui.kit.LocalInterfaceAppleMusic
import com.wavlin.music.ui.kit.lilyGlassAuto
import com.wavlin.music.ui.kit.lilyNinePatch
import com.wavlin.music.LocalNavController
import com.wavlin.music.LocalListenTogetherManager
import com.wavlin.music.LocalPlayerConnection
import com.wavlin.music.R
import com.wavlin.music.core.config.ListItemHeight
import com.wavlin.music.core.config.PlayerBackgroundStyle
import com.wavlin.music.core.config.QueueEditLockKey
import com.wavlin.music.core.config.UseNewPlayerDesignKey
import com.wavlin.music.core.ext.metadata
import com.wavlin.music.core.ext.move
import com.wavlin.music.core.ext.toggleRepeatMode
import com.wavlin.music.integration.together.RoomRole
import com.wavlin.music.models.MediaMetadata
import com.wavlin.music.ui.kit.ActionPromptDialog
import com.wavlin.music.ui.kit.BottomSheet
import com.wavlin.music.ui.kit.BottomSheetState
import com.wavlin.music.ui.kit.LocalBottomSheetPageState
import com.wavlin.music.ui.kit.LocalMenuState
import com.wavlin.music.ui.sheets.PlayerMenu
import com.wavlin.music.ui.sheets.QueueMenu
import com.wavlin.music.ui.sheets.SelectionMediaMetadataMenu
import com.wavlin.music.ui.support.ShowMediaInfo
import com.wavlin.music.core.util.dataStore
import com.wavlin.music.core.util.makeTimeString
import com.wavlin.music.core.util.rememberPreference
import com.wavlin.music.core.util.safeDataStoreEdit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.math.roundToInt
import com.wavlin.music.core.config.SleepTimerDefaultKey
import android.widget.Toast
import androidx.compose.runtime.derivedStateOf
import com.wavlin.music.core.config.SleepTimerFadeOutKey
import com.wavlin.music.core.config.SleepTimerStopAfterCurrentSongKey
import androidx.compose.material3.Button
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.produceState
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity


@SuppressLint("UnrememberedMutableState")
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Queue(
    state: BottomSheetState,
    playerBottomSheetState: BottomSheetState,
    modifier: Modifier = Modifier,
    background: Color,
    onBackgroundColor: Color,
    TextBackgroundColor: Color,
    textButtonColor: Color,
    iconButtonColor: Color,
    pureBlack: Boolean,
    showInlineLyrics: Boolean,
    playerBackground: PlayerBackgroundStyle = PlayerBackgroundStyle.DEFAULT,
    onToggleLyrics: () -> Unit = {},
) {
    val navController = LocalNavController.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val clipboardManager = LocalClipboard.current
    val menuState = LocalMenuState.current
    val bottomSheetPageState = LocalBottomSheetPageState.current

    // Listen Together state (reactive)
    val listenTogetherManager = LocalListenTogetherManager.current
    val listenTogetherRoleState = listenTogetherManager?.role?.collectAsStateWithLifecycle(initialValue = com.wavlin.music.integration.together.RoomRole.NONE)
    val isListenTogetherGuest = listenTogetherRoleState?.value == RoomRole.GUEST

    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isEffectivelyPlaying.collectAsStateWithLifecycle()
    val repeatMode by playerConnection.repeatMode.collectAsStateWithLifecycle()
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsStateWithLifecycle()
    val currentSong by playerConnection.currentSong.collectAsStateWithLifecycle(initialValue = null)
    val isFavorite =
        if (currentSong?.song?.isEpisode == true) currentSong?.song?.inLibrary != null else currentSong?.song?.liked == true

    val currentWindowIndex by playerConnection.currentWindowIndex.collectAsStateWithLifecycle()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()

    val currentFormat by playerConnection.currentFormat.collectAsStateWithLifecycle(initialValue = null)

    val selectedSongs = remember { mutableStateListOf<MediaMetadata>() }
    val selectedItems = remember { mutableStateListOf<Timeline.Window>() }

    // Cast state - safely access castConnectionHandler to prevent crashes during service lifecycle changes
    val castHandler =
        remember(playerConnection) {
            try {
                playerConnection.service.castConnectionHandler
            } catch (e: Exception) {
                null
            }
        }
    val isCasting by castHandler?.isCasting?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }
    val castIsPlaying by castHandler?.castIsPlaying?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) }

    var inSelectMode by rememberSaveable { mutableStateOf(false) }
    val selection =
        rememberSaveable(
            saver =
                listSaver<MutableList<String>, String>(
                    save = { it.toList() },
                    restore = { it.toMutableStateList() },
                ),
        ) { mutableStateListOf() }
    val onExitSelectionMode = {
        inSelectMode = false
        selection.clear()
    }
    if (inSelectMode) {
        BackHandler(onBack = onExitSelectionMode)
    }

    var locked by rememberPreference(QueueEditLockKey, defaultValue = true)

    val (useNewPlayerDesign, onUseNewPlayerDesignChange) =
        rememberPreference(
            UseNewPlayerDesignKey,
            defaultValue = true,
        )

    val snackbarHostState = remember { SnackbarHostState() }
    var dismissJob: Job? by remember { mutableStateOf(null) }

    val coroutineScope = rememberCoroutineScope()
    val sleepTimerEnabled = remember(
        playerConnection.service.sleepTimer?.triggerTime,
        playerConnection.service.sleepTimer?.pauseWhenSongEnd
    ) {
        playerConnection.service.sleepTimer?.isActive ?: false
    }
    var sleepTimerTimeLeft by remember { mutableLongStateOf(0L) }

    LaunchedEffect(sleepTimerEnabled) {
        if (sleepTimerEnabled) {
            while (isActive) {
                sleepTimerTimeLeft =
                    if (playerConnection.service.sleepTimer?.pauseWhenSongEnd == true) {
                        playerConnection.player.duration - playerConnection.player.currentPosition
                    } else {
                        (playerConnection.service.sleepTimer?.triggerTime ?: 0L) - System.currentTimeMillis()
                    }
                delay(1000L)
            }
        }
    }

    BottomSheet(
        state = state,
        modifier = modifier,
        background = {
            Box(Modifier.fillMaxSize().background(Color.Unspecified))
        },
        collapsedContent = {
            if (useNewPlayerDesign) {
                // New design: the button row now lives above the slider in Player.kt
                Spacer(Modifier.fillMaxWidth())
            } else {
                // Old design
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 30.dp, vertical = 12.dp)
                            .windowInsetsPadding(
                                WindowInsets.systemBars
                                    .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                            ),
                ) {
                    TextButton(
                        onClick = { state.expandSoft() },
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.queue_music),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = TextBackgroundColor,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(id = R.string.queue),
                                color = TextBackgroundColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.basicMarquee(),
                            )
                        }
                    }

                    TextButton(
                        enabled = !isListenTogetherGuest,
                        onClick = {
                            if (!isListenTogetherGuest) {
                                com.wavlin.music.ui.kit.SleepTimerOverlayRequest.requested = true
                            }
                        },
                        modifier = Modifier.weight(1.2f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.bedtime),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = TextBackgroundColor,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            AnimatedContent(
                                label = "sleepTimer",
                                targetState = sleepTimerEnabled,
                            ) { enabled ->
                                if (enabled) {
                                    Text(
                                        text = makeTimeString(sleepTimerTimeLeft),
                                        color = TextBackgroundColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.basicMarquee(),
                                    )
                                } else {
                                    Text(
                                        text = stringResource(id = R.string.sleep_timer),
                                        color = TextBackgroundColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.basicMarquee(),
                                    )
                                }
                            }
                        }
                    }

                    TextButton(
                        onClick = {
                            onToggleLyrics()
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.lyrics),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = TextBackgroundColor,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.lyrics),
                                color = TextBackgroundColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.basicMarquee(),
                            )
                        }
                    }
                }
            }

        },
    ) {
        val queueTitle by playerConnection.queueTitle.collectAsStateWithLifecycle()
        val queueWindows by playerConnection.queueWindows.collectAsStateWithLifecycle()
        val automix by playerConnection.service.automixItems.collectAsStateWithLifecycle()
        val mutableQueueWindows = remember { mutableStateListOf<Timeline.Window>() }
        val queueLength =
            remember(queueWindows) {
                queueWindows.sumOf { it.mediaItem.metadata!!.duration }
            }

        val coroutineScope = rememberCoroutineScope()

        val headerItems = 1
        val queueHaze = remember { HazeState() }
        val lazyListState = rememberLazyListState()
        var dragInfo by remember { mutableStateOf<Pair<Int, Int>?>(null) }

        val density = LocalDensity.current
        val apple = LocalInterfaceAppleMusic.current
        val accent = rememberQueueAccent(mediaMetadata?.thumbnailUrl, MaterialTheme.colorScheme.primary)
        var headerHeightPx by remember { mutableIntStateOf(0) }
        val headerHeight =
            if (headerHeightPx > 0) {
                with(density) { headerHeightPx.toDp() }
            } else {
                WindowInsets.systemBars.asPaddingValues().calculateTopPadding() + QueueHeaderEstimate
            }
        val bottomInset = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()
        var controlsHeightPx by remember { mutableIntStateOf(0) }
        val controlsHeight =
            if (controlsHeightPx > 0) {
                with(density) { controlsHeightPx.toDp() }
            } else {
                bottomInset + QueueControlsEstimate
            }
        var position by remember { mutableLongStateOf(0L) }
        var duration by remember { mutableLongStateOf(0L) }
        LaunchedEffect(apple, state.isCollapsed) {
            if (!apple || state.isCollapsed) return@LaunchedEffect
            while (isActive) {
                val player = playerConnection.player
                position = player.currentPosition.coerceAtLeast(0L)
                duration = player.duration.takeIf { it > 0L } ?: ((mediaMetadata?.duration ?: 0) * 1000L)
                delay(500L)
            }
        }

        var entranceTrigger by remember { mutableIntStateOf(0) }
        var entranceActive by remember { mutableStateOf(false) }
        LaunchedEffect(state.isCollapsed) {
            if (!state.isCollapsed) {
                entranceTrigger++
                entranceActive = true
                delay(QueueEntranceWindowMs)
                entranceActive = false
            }
        }

        val currentPlayingUid =
            remember(currentWindowIndex, queueWindows) {
                if (currentWindowIndex in queueWindows.indices) {
                    queueWindows[currentWindowIndex].uid
                } else {
                    null
                }
            }

        val reorderableState =
            rememberReorderableLazyListState(
                lazyListState = lazyListState,
                scrollThresholdPadding =
                    WindowInsets.systemBars
                        .add(
                            WindowInsets(
                                top = ListItemHeight,
                                bottom = ListItemHeight,
                            ),
                        ).asPaddingValues(),
            ) { from, to ->
                val currentDragInfo = dragInfo
                dragInfo =
                    if (currentDragInfo == null) {
                        from.index to to.index
                    } else {
                        currentDragInfo.first to to.index
                    }

                val safeFrom = (from.index - headerItems).coerceIn(0, mutableQueueWindows.lastIndex)
                val safeTo = (to.index - headerItems).coerceIn(0, mutableQueueWindows.lastIndex)

                mutableQueueWindows.move(safeFrom, safeTo)
            }

        LaunchedEffect(reorderableState.isAnyItemDragging) {
            if (!reorderableState.isAnyItemDragging) {
                dragInfo?.let { (from, to) ->
                    val safeFrom = (from - headerItems).coerceIn(0, queueWindows.lastIndex)
                    val safeTo = (to - headerItems).coerceIn(0, queueWindows.lastIndex)

                    if (!playerConnection.player.shuffleModeEnabled) {
                        playerConnection.player.moveMediaItem(safeFrom, safeTo)
                    } else {
                        playerConnection.player.setShuffleOrder(
                            DefaultShuffleOrder(
                                queueWindows
                                    .map { it.firstPeriodIndex }
                                    .toMutableList()
                                    .move(safeFrom, safeTo)
                                    .toIntArray(),
                                System.currentTimeMillis(),
                            ),
                        )
                    }
                    dragInfo = null
                }
            }
        }

        LaunchedEffect(queueWindows) {
            mutableQueueWindows.apply {
                clear()
                addAll(queueWindows)
            }
        }

        var initialScrollDone by remember { mutableStateOf(false) }
        LaunchedEffect(mutableQueueWindows, currentWindowIndex) {
            if (currentWindowIndex != -1) {
                if (initialScrollDone && !state.isCollapsed) {
                    lazyListState.animateScrollToItem(currentWindowIndex)
                } else {
                    lazyListState.scrollToItem(currentWindowIndex)
                }
                initialScrollDone = true
            }
        }

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .hazeSource(queueHaze)
                    .then(
                        if (apple && !pureBlack) {
                            Modifier.background(
                                Brush.verticalGradient(
                                    0f to lerp(background, accent, 0.55f),
                                    0.75f to background,
                                    1f to background,
                                ),
                            )
                        } else {
                            Modifier.background(background)
                        },
                    ),
        ) {
            LazyColumn(
                state = lazyListState,
                contentPadding =
                    PaddingValues(
                        top = headerHeight + 4.dp,
                        bottom = if (apple) controlsHeight + 8.dp else bottomInset + QueueFooterHeight + QueueFloatingGap + 16.dp,
                    ),
                modifier =
                    Modifier
                        .nestedScroll(state.preUpPostDownNestedScrollConnection)
                        .then(if (apple) Modifier.background(Color.Black.copy(alpha = 0.12f)) else Modifier),
            ) {
                item(key = "queue_top_spacer") {
                    Spacer(modifier = Modifier.height(0.dp))
                }

                itemsIndexed(
                    items = mutableQueueWindows,
                    key = { _, item -> item.uid.hashCode() },
                ) { index, window ->
                    ReorderableItem(
                        state = reorderableState,
                        key = window.uid.hashCode(),
                    ) { isDragging ->
                        val currentItem by rememberUpdatedState(window)
                        val isActive = window.uid == currentPlayingUid
                        val rowShape = queueRowShape()
                        val rowInteraction = remember { MutableInteractionSource() }
                        val rowPressed by rowInteraction.collectIsPressedAsState()
                        val pressScale =
                            animateFloatAsState(
                                targetValue = if (rowPressed && !isDragging) 0.97f else 1f,
                                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                label = "queueRowPress",
                            )
                        val dragScale =
                            animateFloatAsState(
                                targetValue = if (isDragging) 1.03f else 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                                label = "queueRowDrag",
                            )
                        LaunchedEffect(isDragging) {
                            if (isDragging) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        val dismissBoxState =
                            rememberSwipeToDismissBoxState(
                                positionalThreshold = { totalDistance -> totalDistance },
                            )

                        var processedDismiss by remember { mutableStateOf(false) }
                        val removedSongMsg =
                            stringResource(R.string.removed_song_from_playlist, currentItem.mediaItem.metadata?.title ?: "")
                        val undoStr = stringResource(R.string.undo)
                        LaunchedEffect(dismissBoxState.currentValue) {
                            val dv = dismissBoxState.currentValue
                            if (!processedDismiss && !isListenTogetherGuest && (
                                    dv == SwipeToDismissBoxValue.StartToEnd ||
                                        dv == SwipeToDismissBoxValue.EndToStart
                                )
                            ) {
                                processedDismiss = true
                                playerConnection.player.removeMediaItem(currentItem.firstPeriodIndex)
                                dismissJob?.cancel()
                                dismissJob =
                                    coroutineScope.launch {
                                        val snackbarResult =
                                            snackbarHostState.showSnackbar(
                                                message = removedSongMsg,
                                                actionLabel = undoStr,
                                                duration = SnackbarDuration.Short,
                                            )
                                        if (snackbarResult == SnackbarResult.ActionPerformed) {
                                            playerConnection.player.addMediaItem(currentItem.mediaItem)
                                            playerConnection.player.moveMediaItem(
                                                mutableQueueWindows.size,
                                                currentItem.firstPeriodIndex,
                                            )
                                        }
                                    }
                            }
                            if (dv == SwipeToDismissBoxValue.Settled) {
                                processedDismiss = false
                            }
                        }

                        val onCheckedChange: (Boolean) -> Unit = {
                            if (it) {
                                selection.add(window.mediaItem.mediaId)
                            } else {
                                selection.remove(window.mediaItem.mediaId)
                            }
                        }

                        val content: @Composable () -> Unit = {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                modifier =
                                    Modifier
                                        .animateItem()
                                        .queueEnter(
                                            trigger = entranceTrigger,
                                            active = entranceActive,
                                            order = { index - lazyListState.firstVisibleItemIndex },
                                        ).graphicsLayer {
                                            val scale = pressScale.value * dragScale.value
                                            scaleX = scale
                                            scaleY = scale
                                        },
                            ) {
                                QueueSongRow(
                                    mediaMetadata = window.mediaItem.metadata!!,
                                    isSelected = false,
                                    isActive = isActive,
                                    isPlaying = isPlaying && isActive,
                                    isDragging = isDragging,
                                    trailingContent = {
                                        if (inSelectMode) {
                                            Checkbox(
                                                checked = window.mediaItem.mediaId in selection,
                                                onCheckedChange = onCheckedChange,
                                            )
                                        } else {
                                            if (!isListenTogetherGuest) {
                                                IconButton(
                                                    onClick = {
                                                        menuState.show {
                                                            QueueMenu(
                                                                mediaMetadata = window.mediaItem.metadata!!,
                                                                playerBottomSheetState = playerBottomSheetState,
                                                                onShowDetailsDialog = {
                                                                    window.mediaItem.mediaId.let {
                                                                        bottomSheetPageState.show {
                                                                            ShowMediaInfo(it)
                                                                        }
                                                                    }
                                                                },
                                                                onDismiss = menuState::dismiss,
                                                            )
                                                        }
                                                    },
                                                ) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.more_vert),
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                            if (!locked && !isListenTogetherGuest) {
                                                IconButton(
                                                    onClick = { },
                                                    modifier = Modifier.draggableHandle(),
                                                ) {
                                                    Icon(
                                                        painter = painterResource(R.drawable.drag_handle),
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .combinedClickable(
                                                interactionSource = rowInteraction,
                                                indication = LocalIndication.current,
                                                onClick = {
                                                    if (inSelectMode) {
                                                        onCheckedChange(window.mediaItem.mediaId !in selection)
                                                    } else if (!isListenTogetherGuest) {
                                                        if (index == currentWindowIndex) {
                                                            if (isCasting) {
                                                                if (castIsPlaying) {
                                                                    castHandler?.pause()
                                                                } else {
                                                                    castHandler?.play()
                                                                }
                                                            } else {
                                                                playerConnection.togglePlayPause()
                                                            }
                                                        } else {
                                                            if (isCasting) {
                                                                val mediaId = window.mediaItem.mediaId
                                                                val navigated = castHandler?.navigateToMediaIfInQueue(mediaId) ?: false
                                                                if (!navigated) {
                                                                    playerConnection.player.seekToDefaultPosition(window.firstPeriodIndex)
                                                                }
                                                            } else {
                                                                playerConnection.player.seekToDefaultPosition(
                                                                    window.firstPeriodIndex,
                                                                )
                                                                playerConnection.player.playWhenReady = true
                                                            }
                                                        }
                                                    }
                                                },
                                                onLongClick = {
                                                    if (!inSelectMode) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        inSelectMode = true
                                                        onCheckedChange(true)
                                                    }
                                                },
                                            ),
                                )
                            }
                        }

                        if (locked) {
                            content()
                        } else {
                            SwipeToDismissBox(
                                state = dismissBoxState,
                                backgroundContent = {
                                    val direction = dismissBoxState.dismissDirection
                                    val fade by animateFloatAsState(
                                        targetValue = if (direction != SwipeToDismissBoxValue.Settled) 1f else 0f,
                                        animationSpec = tween(150),
                                        label = "queueSwipeFade",
                                    )
                                    Box(
                                        contentAlignment =
                                            if (direction == SwipeToDismissBoxValue.StartToEnd) {
                                                Alignment.CenterStart
                                            } else {
                                                Alignment.CenterEnd
                                            },
                                        modifier =
                                            Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 12.dp, vertical = 2.dp)
                                                .clip(rowShape)
                                                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = fade))
                                                .padding(horizontal = 24.dp),
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.delete),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = fade),
                                        )
                                    }
                                },
                            ) {
                                content()
                            }
                        }
                    }
                }

                if (automix.isNotEmpty()) {
                    item(key = "automix_divider") {
                        Text(
                            text = stringResource(R.string.similar_content),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier =
                                Modifier
                                    .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 8.dp)
                                    .animateItem(),
                        )
                    }

                    itemsIndexed(
                        items = automix,
                        key = { _, it -> it.mediaId },
                    ) { index, item ->
                        Row(
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            QueueSongRow(
                                mediaMetadata = item.metadata!!,
                                trailingContent = {
                                    if (!isListenTogetherGuest) {
                                        IconButton(
                                            onClick = {
                                                playerConnection.service.playNextAutomix(
                                                    item,
                                                    index,
                                                )
                                            },
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.playlist_play),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                playerConnection.service.addToQueueAutomix(
                                                    item,
                                                    index,
                                                )
                                            },
                                        ) {
                                            Icon(
                                                painter = painterResource(R.drawable.queue_music),
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                },
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(
                                            onClick = {},
                                            onLongClick = {
                                                menuState.show {
                                                    QueueMenu(
                                                        mediaMetadata = item.metadata!!,
                                                        playerBottomSheetState = playerBottomSheetState,
                                                        onShowDetailsDialog = {
                                                            item.mediaId.let {
                                                                bottomSheetPageState.show {
                                                                    ShowMediaInfo(it)
                                                                }
                                                            }
                                                        },
                                                        onDismiss = menuState::dismiss,
                                                    )
                                                }
                                            },
                                        ).animateItem(),
                            )
                        }
                    }
                }
            }
        }

        val floatingShape = RoundedCornerShape(if (com.wavlin.music.ui.style.LocalWavlinLayout.current) 22.dp else if (LocalInterfaceAppleMusic.current) 24.dp else 28.dp)
        val queueLabel = stringResource(R.string.queue)
        val queueSummary =
            pluralStringResource(R.plurals.n_song, queueWindows.size, queueWindows.size) +
                " \u2022 " + makeTimeString(queueLength * 1000L)

        val headerModifier =
            if (apple) {
                Modifier
                    .onSizeChanged { headerHeightPx = it.height }
                    .fillMaxWidth()
                    .queueFlatGlass(queueHaze, pureBlack)
                    .windowInsetsPadding(
                        WindowInsets.systemBars
                            .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    ).padding(bottom = 4.dp)
            } else {
                Modifier
                    .onSizeChanged { headerHeightPx = it.height }
                    .windowInsetsPadding(
                        WindowInsets.systemBars
                            .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    ).padding(horizontal = QueueSideMargin, vertical = 8.dp)
                    .fillMaxWidth()
                    .queueGlass(queueHaze, floatingShape, pureBlack)
            }

        Column(
            modifier =
                headerModifier.clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                ) { },
        ) {
            if (apple) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .clip(CircleShape)
                            .clickable { state.collapseSoft() }
                            .padding(horizontal = 28.dp, vertical = 8.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(width = 36.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)),
                    )
                }
            }
            QueueNowPlayingRow(
                mediaMetadata = mediaMetadata,
                accent = accent,
                isFavorite = isFavorite,
                onToggleLike = playerConnection::toggleLike,
                showMenu = !isListenTogetherGuest,
                onClick = {
                    if (currentWindowIndex != -1) {
                        coroutineScope.launch { lazyListState.animateScrollToItem(currentWindowIndex) }
                    }
                },
                onMenu = { current ->
                    menuState.show {
                        QueueMenu(
                            mediaMetadata = current,
                            playerBottomSheetState = playerBottomSheetState,
                            onShowDetailsDialog = {
                                bottomSheetPageState.show {
                                    ShowMediaInfo(current.id)
                                }
                            },
                            onDismiss = menuState::dismiss,
                        )
                    }
                },
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(if (apple) 10.dp else 8.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = if (apple) 12.dp else 10.dp),
            ) {
                QueueActionButton(
                    accent = accent,
                    active = shuffleModeEnabled,
                    enabled = !isListenTogetherGuest,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        coroutineScope
                            .launch {
                                lazyListState.animateScrollToItem(
                                    if (playerConnection.player.shuffleModeEnabled) playerConnection.player.currentMediaItemIndex else 0,
                                )
                            }.invokeOnCompletion {
                                playerConnection.player.shuffleModeEnabled =
                                    !playerConnection.player.shuffleModeEnabled
                            }
                    },
                ) { tint ->
                    Icon(
                        painter = painterResource(R.drawable.shuffle),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                }

                QueueActionButton(
                    accent = accent,
                    active = repeatMode != Player.REPEAT_MODE_OFF,
                    enabled = !isListenTogetherGuest,
                    modifier = Modifier.weight(1f),
                    onClick = playerConnection.player::toggleRepeatMode,
                ) { tint ->
                    AnimatedContent(
                        targetState = repeatMode,
                        transitionSpec = {
                            (scaleIn(initialScale = 0.6f) + fadeIn()) togetherWith (scaleOut(targetScale = 0.6f) + fadeOut())
                        },
                        label = "queueRepeatIcon",
                    ) { mode ->
                        Icon(
                            painter =
                                painterResource(
                                    if (mode == Player.REPEAT_MODE_ONE) R.drawable.repeat_one else R.drawable.repeat,
                                ),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                QueueActionButton(
                    accent = accent,
                    active = !locked,
                    enabled = true,
                    modifier = Modifier.weight(1f),
                    onClick = { locked = !locked },
                ) { tint ->
                    AnimatedContent(
                        targetState = locked,
                        transitionSpec = {
                            (scaleIn(initialScale = 0.6f) + fadeIn()) togetherWith (scaleOut(targetScale = 0.6f) + fadeOut())
                        },
                        label = "queueLockIcon",
                    ) { isLocked ->
                        Icon(
                            painter = painterResource(if (isLocked) R.drawable.lock else R.drawable.lock_open),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                QueueActionButton(
                    accent = accent,
                    active = sleepTimerEnabled,
                    enabled = !isListenTogetherGuest,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (!isListenTogetherGuest) {
                            com.wavlin.music.ui.kit.SleepTimerOverlayRequest.requested = true
                        }
                    },
                ) { tint ->
                    AnimatedContent(
                        targetState = sleepTimerEnabled,
                        transitionSpec = {
                            (scaleIn(initialScale = 0.6f) + fadeIn()) togetherWith (scaleOut(targetScale = 0.6f) + fadeOut())
                        },
                        label = "queueSleepTimer",
                    ) { timerOn ->
                        if (timerOn) {
                            Text(
                                text = makeTimeString(sleepTimerTimeLeft),
                                color = tint,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.bedtime),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
            ) {
                Text(
                    text = queueTitle?.takeIf { it.isNotBlank() } ?: queueLabel,
                    style = if (apple) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                    fontWeight = if (apple) FontWeight.Normal else FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(12.dp))
                AnimatedContent(
                    targetState = queueSummary,
                    transitionSpec = {
                        (slideInVertically { it / 2 } + fadeIn()) togetherWith (slideOutVertically { -it / 2 } + fadeOut())
                    },
                    label = "queueSummary",
                ) { summary ->
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            AnimatedVisibility(
                visible = inSelectMode,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                val selectedSongs =
                    remember(selection.toList(), mutableQueueWindows) {
                        mutableQueueWindows
                            .filter { it.mediaItem.mediaId in selection }
                            .mapNotNull { it.mediaItem.metadata }
                    }
                val selectedItems =
                    remember(selection.toList(), mutableQueueWindows) {
                        mutableQueueWindows.filter { it.mediaItem.mediaId in selection }
                    }
                val count = selection.size
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onExitSelectionMode,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.close),
                            contentDescription = null,
                        )
                    }
                    Text(
                        text = pluralStringResource(R.plurals.n_selected, count, count),
                        modifier = Modifier.weight(1f),
                    )
                    Checkbox(
                        checked = count == mutableQueueWindows.size && count > 0,
                        onCheckedChange = {
                            if (count == mutableQueueWindows.size) {
                                selection.clear()
                            } else {
                                selection.clear()
                                mutableQueueWindows.forEach {
                                    selection.add(it.mediaItem.mediaId)
                                }
                            }
                        },
                    )
                    IconButton(
                        enabled = count > 0,
                        onClick = {
                            menuState.show {
                                SelectionMediaMetadataMenu(
                                    songSelection = selectedSongs,
                                    onDismiss = menuState::dismiss,
                                    clearAction = onExitSelectionMode,
                                    currentItems = selectedItems,
                                )
                            }
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.more_vert),
                            contentDescription = null,
                            tint = LocalContentColor.current,
                        )
                    }
                }
            }
        }

        if (apple) {
            QueueControlsPanel(
                hazeState = queueHaze,
                pureBlack = pureBlack,
                accent = accent,
                position = position,
                duration = duration,
                isPlaying = isPlaying,
                enabled = !isListenTogetherGuest,
                onSeek = { target ->
                    playerConnection.player.seekTo(target)
                    position = target
                },
                onPrevious = playerConnection.player::seekToPrevious,
                onPlayPause = playerConnection::togglePlayPause,
                onNext = playerConnection.player::seekToNext,
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .onSizeChanged { controlsHeightPx = it.height },
            )
        }

        if (!apple) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(
                            WindowInsets.systemBars
                                .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                        ).padding(vertical = QueueFloatingGap),
            ) {
                val collapseInteraction = remember { MutableInteractionSource() }
                val collapsePressed by collapseInteraction.collectIsPressedAsState()
                val collapseScale =
                    animateFloatAsState(
                        targetValue = if (collapsePressed) 0.92f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "queueCollapsePress",
                    )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .size(width = 96.dp, height = QueueFooterHeight)
                            .graphicsLayer {
                                scaleX = collapseScale.value
                                scaleY = collapseScale.value
                            }.queueGlass(queueHaze, CircleShape, pureBlack)
                            .clickable(
                                interactionSource = collapseInteraction,
                                indication = LocalIndication.current,
                            ) { state.collapseSoft() },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.expand_more),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier
                    .padding(
                        bottom =
                            if (apple) {
                                controlsHeight + 8.dp
                            } else {
                                QueueFooterHeight + 24.dp +
                                    WindowInsets.systemBars
                                        .asPaddingValues()
                                        .calculateBottomPadding()
                            },
                    ).align(Alignment.BottomCenter),
        )
    }
}

@Composable
fun PlayerQueueButton(
    icon: Int,
    onClick: () -> Unit,
    isActive: Boolean,
    enabled: Boolean = true,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    text: String? = null,
    textButtonColor: Color,
    iconButtonColor: Color,
    iconSize: androidx.compose.ui.unit.Dp,
    textBackgroundColor: Color,
    playerBackground: PlayerBackgroundStyle,
) {
    val buttonModifier =
        Modifier
            .clip(shape)
            .clickable(enabled = enabled, onClick = onClick)

    val alphaFactor = if (enabled) 1f else 0.35f

    val appliedModifier =
        if (isActive) {
            modifier.then(buttonModifier.background(textButtonColor)).alpha(alphaFactor)
        } else {
            modifier
                .then(
                    buttonModifier.border(
                        width = 1.dp,
                        color = textButtonColor.copy(alpha = 0.3f),
                        shape = shape,
                    ),
                ).alpha(alphaFactor)
        }

    Box(
        modifier = appliedModifier,
        contentAlignment = Alignment.Center,
    ) {
        if (text != null) {
            Text(
                text = text,
                color = iconButtonColor.copy(alpha = if (enabled) 1f else 0.6f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .basicMarquee(),
            )
        } else {
            val baseTint =
                if (isActive) {
                    iconButtonColor
                } else {
                    when (playerBackground) {
                        PlayerBackgroundStyle.BLUR, PlayerBackgroundStyle.GRADIENT -> {
                            Color.White
                        }

                        PlayerBackgroundStyle.DEFAULT -> {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        }
                    }
                }
            val finalTint = if (enabled) baseTint else baseTint.copy(alpha = 0.5f)
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                modifier = Modifier.size(iconSize),
                tint = finalTint,
            )
        }
    }
}

private val QueueHeaderEstimate = 188.dp
private val QueueFooterHeight = 48.dp
private val QueueControlsEstimate = 190.dp
private val QueueFloatingGap = 12.dp
private val QueueSideMargin = 12.dp
private const val QueueEntranceWindowMs = 900L

/**
 * Frosted glass surface for the queue's floating header and controls. It blurs the scrolling list underneath
 * ([hazeState] is the list's source): Apple Music style uses a thin neutral glass, Material 3 a tonal glass.
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
internal fun Modifier.queueGlass(
    hazeState: HazeState,
    shape: Shape,
    pureBlack: Boolean,
): Modifier {
    val colors = MaterialTheme.colorScheme
    val apple = LocalInterfaceAppleMusic.current
    val pink = LocalPinkLilyTheme.current
    val isDark = colors.surface.luminance() < 0.5f
    val style =
        when {
            pureBlack -> pureBlackHazeStyle()
            pink -> pinkLilyHazeStyle()
            apple -> HazeMaterials.ultraThin()
            else -> HazeMaterials.thin()
        }
    val tint =
        when {
            pureBlack || pink -> Color.Transparent
            apple -> if (isDark) Color.Black.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.28f)
            else -> colors.secondaryContainer.copy(alpha = 0.45f)
        }
    val stroke =
        if (apple || pink || pureBlack) {
            Color.White.copy(alpha = if (isDark) 0.14f else 0.55f)
        } else {
            colors.outlineVariant.copy(alpha = 0.5f)
        }
    return this
        .clip(shape)
        .hazeEffect(state = hazeState, style = style)
        .background(tint)
        .border(1.dp, stroke, shape)
}

/**
 * Apple Music style playback strip under the list: progress bar with elapsed and remaining time, then
 * previous, play or pause, and next. Casting position is not read here, it follows the local player.
 */
@Composable
private fun QueueControlsPanel(
    hazeState: HazeState,
    pureBlack: Boolean,
    accent: Color,
    position: Long,
    duration: Long,
    isPlaying: Boolean,
    enabled: Boolean,
    onSeek: (Long) -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var sliding by remember { mutableStateOf<Float?>(null) }
    val fraction = if (duration > 0L) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val shownPosition = sliding?.let { (it * duration).toLong() } ?: position
    val bar = lerp(accent, colors.onSurface, 0.4f)
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .queueFlatGlass(hazeState, pureBlack, hairlineAtTop = true)
                .windowInsetsPadding(
                    WindowInsets.systemBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                ).padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 12.dp)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                ) { },
    ) {
        Slider(
            value = sliding ?: fraction,
            onValueChange = { if (enabled) sliding = it },
            onValueChangeFinished = {
                sliding?.let { onSeek((it * duration).toLong()) }
                sliding = null
            },
            enabled = enabled && duration > 0L,
            colors =
                SliderDefaults.colors(
                    thumbColor = bar,
                    activeTrackColor = bar,
                    inactiveTrackColor = colors.onSurface.copy(alpha = 0.2f),
                ),
            modifier = Modifier.fillMaxWidth().height(28.dp),
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = makeTimeString(shownPosition),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurface.copy(alpha = 0.6f),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "-" + makeTimeString((duration - shownPosition).coerceAtLeast(0L)),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurface.copy(alpha = 0.6f),
            )
        }
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            QueueTransportButton(R.drawable.skip_previous, 40.dp, enabled, onPrevious)
            QueueTransportButton(if (isPlaying) R.drawable.pause else R.drawable.play, 56.dp, enabled, onPlayPause)
            QueueTransportButton(R.drawable.skip_next, 40.dp, enabled, onNext)
        }
    }
}

@Composable
private fun QueueTransportButton(
    iconRes: Int,
    size: androidx.compose.ui.unit.Dp,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale =
        animateFloatAsState(
            targetValue = if (pressed) 0.88f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "queueTransportPress",
        )
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(size + 16.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }.clip(CircleShape)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.35f),
            modifier = Modifier.size(size),
        )
    }
}

/** Edge-to-edge frosted header for Apple Music style: blurs the list under it and ends in a hairline. */
@OptIn(ExperimentalHazeMaterialsApi::class)
@Composable
private fun Modifier.queueFlatGlass(
    hazeState: HazeState,
    pureBlack: Boolean,
    hairlineAtTop: Boolean = false,
): Modifier {
    val colors = MaterialTheme.colorScheme
    val pink = LocalPinkLilyTheme.current
    val isDark = colors.surface.luminance() < 0.5f
    val style =
        when {
            pureBlack -> pureBlackHazeStyle()
            pink -> pinkLilyHazeStyle()
            else -> HazeMaterials.ultraThin()
        }
    val tint =
        when {
            pureBlack || pink -> Color.Transparent
            isDark -> Color.Black.copy(alpha = 0.18f)
            else -> Color.White.copy(alpha = 0.28f)
        }
    val hairline = colors.onSurface.copy(alpha = 0.08f)
    return this
        .hazeEffect(state = hazeState, style = style)
        .background(tint)
        .drawBehind {
            val y = if (hairlineAtTop) 0f else size.height
            drawLine(hairline, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }
}

/** Staggered fade and rise for rows when the queue sheet opens; rows composed later by scrolling stay still. */
@Composable
private fun Modifier.queueEnter(
    trigger: Int,
    active: Boolean,
    order: () -> Int,
): Modifier {
    val progress = remember { Animatable(if (active) 0f else 1f) }
    LaunchedEffect(trigger) {
        if (!active) return@LaunchedEffect
        progress.snapTo(0f)
        delay(order().coerceIn(0, 9) * 30L)
        progress.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow))
    }
    return graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 36.dp.toPx()
    }
}

@Composable
private fun queueRowShape(): RoundedCornerShape {
    val apple = LocalInterfaceAppleMusic.current
    val wavlin = com.wavlin.music.ui.style.LocalWavlinLayout.current
    return RoundedCornerShape(if (apple || wavlin) 14.dp else 20.dp)
}

/**
 * Currently playing song at the top of the queue header; tapping it scrolls the list to that song.
 * The artist uses the accent color in Apple Music style and the muted variant in Material 3.
 */
@Composable
private fun QueueNowPlayingRow(
    mediaMetadata: MediaMetadata?,
    accent: Color,
    isFavorite: Boolean,
    onToggleLike: () -> Unit,
    showMenu: Boolean,
    onClick: () -> Unit,
    onMenu: (MediaMetadata) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val apple = LocalInterfaceAppleMusic.current
    val andText = stringResource(R.string.and)
    val coverShape = artworkShape()
    AnimatedContent(
        targetState = mediaMetadata,
        contentKey = { it?.id },
        transitionSpec = {
            (slideInVertically(tween(260)) { it / 4 } + fadeIn(tween(220))) togetherWith
                (slideOutVertically(tween(200)) { -it / 4 } + fadeOut(tween(160)))
        },
        label = "queueNowPlaying",
        modifier = Modifier.fillMaxWidth(),
    ) { metadata ->
        if (metadata == null) {
            Spacer(Modifier.height(12.dp))
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            start = if (apple) 16.dp else 8.dp,
                            end = if (apple) 12.dp else 4.dp,
                            top = if (apple) 4.dp else 12.dp,
                        ).clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onClick)
                        .padding(start = if (apple) 0.dp else 8.dp, top = 4.dp, bottom = 4.dp),
            ) {
                ItemThumbnail(
                    thumbnailUrl = metadata.thumbnailUrl,
                    albumIndex = null,
                    isSelected = false,
                    isActive = false,
                    isPlaying = false,
                    shape = coverShape,
                    modifier = Modifier.size(if (apple) 44.dp else 48.dp),
                )
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                ) {
                    Text(
                        text = metadata.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (apple) FontWeight.Normal else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (metadata.explicit) com.wavlin.music.ui.kit.Icon.Explicit()
                        Text(
                            text = metadata.artists.joinToArtistString(" $andText ") { it.name },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (apple) lerp(accent, colors.onSurface, 0.35f) else colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                QueueNowPlayingAction(
                    iconRes = if (isFavorite) R.drawable.favorite else R.drawable.favorite_border,
                    tint = if (isFavorite) colors.error else if (apple) colors.onSurface else colors.onSurfaceVariant,
                    accent = accent,
                    onClick = onToggleLike,
                )
                if (showMenu) {
                    QueueNowPlayingAction(
                        iconRes = R.drawable.more_vert,
                        tint = if (apple) colors.onSurface else colors.onSurfaceVariant,
                        accent = accent,
                        onClick = { onMenu(metadata) },
                    )
                }
            }
        }
    }
}

/** Round action next to the now-playing title: an accent-tinted chip in Apple Music style, a plain icon button in Material 3. */
@Composable
private fun QueueNowPlayingAction(
    iconRes: Int,
    tint: Color,
    accent: Color,
    onClick: () -> Unit,
) {
    if (LocalInterfaceAppleMusic.current) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .padding(start = 8.dp)
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.3f))
                    .clickable(onClick = onClick),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
    } else {
        IconButton(onClick = onClick) {
            Icon(painter = painterResource(iconRes), contentDescription = null, tint = tint)
        }
    }
}

/** Dominant artwork colour of the current song for the Apple Music style tint; [fallback] until it loads. */
@Composable
private fun rememberQueueAccent(
    thumbnailUrl: String?,
    fallback: Color,
): Color {
    val context = LocalContext.current
    val extracted by produceState<Color?>(initialValue = null, thumbnailUrl) {
        value =
            if (thumbnailUrl == null) {
                null
            } else {
                withContext(Dispatchers.IO) {
                    val request =
                        ImageRequest
                            .Builder(context)
                            .data(thumbnailUrl)
                            .size(100, 100)
                            .allowHardware(false)
                            .build()
                    val bitmap = runCatching { context.imageLoader.execute(request) }.getOrNull()?.image?.toBitmap()
                    bitmap?.let {
                        val palette =
                            Palette
                                .from(it)
                                .maximumColorCount(8)
                                .resizeBitmapArea(100 * 100)
                                .generate()
                        val argb = palette.getVibrantColor(palette.getDominantColor(0))
                        if (argb == 0) null else Color(argb)
                    }
                }
            }
    }
    val animated by animateColorAsState(
        targetValue = extracted ?: fallback,
        animationSpec = tween(500),
        label = "queueAccent",
    )
    return animated
}

/**
 * Square-ish toggle in the queue header. Apple Music style uses a neutral translucent plate with rounded
 * corners, Material 3 a pill that turns primary container when active. [content] receives the tint to use.
 */
@Composable
private fun QueueActionButton(
    accent: Color,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.(tint: Color) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val apple = LocalInterfaceAppleMusic.current
    val shape = if (apple) RoundedCornerShape(12.dp) else CircleShape
    val container by animateColorAsState(
        targetValue =
            when {
                !active -> if (apple) accent.copy(alpha = 0.24f) else colors.surfaceContainerHighest.copy(alpha = 0.7f)
                apple -> accent.copy(alpha = 0.5f)
                else -> colors.primaryContainer
            },
        label = "queueActionContainer",
    )
    val tint by animateColorAsState(
        targetValue =
            when {
                !enabled -> colors.onSurface.copy(alpha = 0.3f)
                active -> if (apple) colors.onSurface else colors.onPrimaryContainer
                else -> if (apple) colors.onSurface.copy(alpha = 0.9f) else colors.onSurfaceVariant
            },
        label = "queueActionTint",
    )
    val pop = remember { Animatable(1f) }
    var firstComposition by remember { mutableStateOf(true) }
    LaunchedEffect(active) {
        if (firstComposition) {
            firstComposition = false
        } else {
            pop.snapTo(0.82f)
            pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press =
        animateFloatAsState(
            targetValue = if (pressed) 0.94f else 1f,
            animationSpec = spring(stiffness = Spring.StiffnessMedium),
            label = "queueActionPress",
        )
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .height(44.dp)
                .graphicsLayer {
                    val scale = press.value * pop.value
                    scaleX = scale
                    scaleY = scale
                }.clip(shape)
                .background(container)
                .clickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    enabled = enabled,
                    onClick = onClick,
                ),
    ) {
        content(tint)
    }
}

/**
 * Rounded queue row. The playing song gets a soft highlight (neutral for Apple Music style, tonal for
 * Material 3); [modifier] is applied after the clip so clicks ripple inside the rounded shape.
 * While [isDragging] the row lifts onto an elevated surface.
 */
@Composable
private fun QueueSongRow(
    mediaMetadata: MediaMetadata,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isActive: Boolean = false,
    isPlaying: Boolean = false,
    isDragging: Boolean = false,
    trailingContent: @Composable RowScope.() -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val apple = LocalInterfaceAppleMusic.current
    val wavlin = com.wavlin.music.ui.style.LocalWavlinLayout.current
    val shape = queueRowShape()
    val background by animateColorAsState(
        targetValue =
            when {
                isDragging -> colors.surfaceContainerHigh
                isSelected -> colors.primary.copy(alpha = 0.18f)
                isActive -> if (wavlin) colors.primary.copy(alpha = 0.10f) else if (apple) colors.onSurface.copy(alpha = 0.10f) else colors.secondaryContainer.copy(alpha = 0.85f)
                else -> colors.onSurface.copy(alpha = 0f)
            },
        label = "queueRowBackground",
    )
    val titleColor by animateColorAsState(
        targetValue = if (isActive) colors.primary else colors.onSurface,
        label = "queueRowTitle",
    )
    val elevation by animateDpAsState(
        targetValue = if (isDragging) 10.dp else 0.dp,
        label = "queueRowElevation",
    )
    val andText = stringResource(R.string.and)
    val subtitle =
        buildAnnotatedString {
            val artists = mediaMetadata.artists.joinToArtistString(" $andText ") { it.name }
            val base =
                if (apple) {
                    artists
                } else {
                    joinByBullet(artists, makeTimeString(mediaMetadata.duration * 1000L))
                }
            append(base)
            if (mediaMetadata.suggestedBy != null && base.isNotEmpty()) {
                append(" \u2022 ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(mediaMetadata.suggestedBy) }
            }
        }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (apple) 1.dp else 2.dp)
                .shadow(elevation, shape)
                .clip(shape)
                .background(background)
                .then(modifier)
                .padding(horizontal = 10.dp, vertical = if (apple) 5.dp else 8.dp),
    ) {
        ItemThumbnail(
            thumbnailUrl = mediaMetadata.thumbnailUrl,
            albumIndex = null,
            isSelected = isSelected,
            isActive = isActive,
            isPlaying = isPlaying,
            shape = artworkShape(),
            modifier = Modifier.size(if (apple) 46.dp else 52.dp),
        )
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
        ) {
            Text(
                text = mediaMetadata.title,
                style = if (apple) MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp) else MaterialTheme.typography.bodyLarge,
                color = titleColor,
                fontWeight = if (apple) (if (isActive) FontWeight.Medium else FontWeight.Normal) else if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (mediaMetadata.explicit) com.wavlin.music.ui.kit.Icon.Explicit()
                Text(
                    text = subtitle,
                    style = if (apple) MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp) else MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailingContent()
    }
}

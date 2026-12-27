package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.width
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ActiveSheet
import com.example.R
import com.example.KovaHomeUiState
import com.example.data.DockItem
import com.example.data.DockSlotType
import com.example.data.GestureStrokeRecognizer
import com.example.data.IconPackStyle
import com.example.data.InstalledApp
import com.example.data.KovaThemeCatalog
import com.example.data.KovaThemeSpec
import com.example.system.LauncherIntents
import com.example.system.KovaWidgetHostManager
import com.example.ui.components.HomeCanvasWidgetsArea
import com.example.ui.components.KovaDockItemIcon
import com.example.ui.components.KovaMoonIcon
import com.example.ui.components.KovaThemeBackdrop
import com.example.ui.components.TopWidgetCarousel
import com.example.ui.theme.KovaTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun KovaHomeScreen(
    uiState: KovaHomeUiState,
    snackbarHostState: SnackbarHostState,
    onWeatherClick: () -> Unit,
    widgetHostManager: KovaWidgetHostManager?,
    resizingHomeWidgetId: String?,
    onStartResizingHomeWidget: (String) -> Unit,
    onFinishResizingHomeWidget: () -> Unit,
    onMoveHomeWidgetCommit: (id: String, xDp: Float, yDp: Float) -> Unit,
    onResizeHomeWidgetCommit: (id: String, widthDp: Int, heightDp: Int, xDp: Float, yDp: Float) -> Unit,
    onResetHomeWidgetDefaultSize: (String) -> Unit,
    onRemoveHomeWidget: (String) -> Unit,
    onOpenWidgetManager: () -> Unit,
    onAddWidgetToContainer: (String) -> Unit,
    onDoubleTapEmpty: () -> Unit,
    onWakeFromSleep: () -> Unit,
    onEnableHardwareLock: () -> Unit,
    onSwipeDownAnywhere: () -> Unit,
    onSwipeDownTopRight: () -> Unit,
    onSwipeUpDock: () -> Unit,
    onDrawCircleOrM: () -> Unit,
    onTwoFingerSwipeUp: () -> Unit,
    onSwipeLeftHome: () -> Unit,
    onSwipeRightHome: () -> Unit,
    onLongPressEmpty: () -> Unit,
    onDockItemClick: (DockItem) -> Unit,
    onDockItemLongClick: (DockItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val triggerThresholdPx = with(density) { 68.dp.toPx() }
    val horizontalThresholdPx = with(density) { 54.dp.toPx() }
    val topSwipeThresholdPx = with(density) { 60.dp.toPx() }
    val dockSwipeThresholdPx = with(density) { 48.dp.toPx() }
    val twoFingerTriggerPx = with(density) { 56.dp.toPx() }
    val maxVisualPullPx = with(density) { 120.dp.toPx() }
    val edgeGuardPx = with(density) { 16.dp.toPx() }
    val shapeBendPx = with(density) { 34.dp.toPx() }
    val doubleTapSlopPx = with(density) { 48.dp.toPx() }

    val dragOffsetPx = remember { Animatable(0f) }
    var activeDragVisualPx by remember { mutableFloatStateOf(0f) }
    var isDraggingVertically by remember { mutableStateOf(false) }
    val drawTrailPoints = remember { mutableStateListOf<Offset>() }
    val drawTrailAlpha = remember { Animatable(0f) }
    val hapticsEnabled by rememberUpdatedState(uiState.settings.hapticFeedbackOnGesture)
    val conflictDetection by rememberUpdatedState(uiState.settings.gestureConflictDetection)

    val latestDoubleTap by rememberUpdatedState(onDoubleTapEmpty)
    val latestLongPress by rememberUpdatedState(onLongPressEmpty)
    val latestSwipeDownAnywhere by rememberUpdatedState(onSwipeDownAnywhere)
    val latestSwipeDownCorner by rememberUpdatedState(onSwipeDownTopRight)
    val latestSwipeUpDock by rememberUpdatedState(onSwipeUpDock)
    val latestDrawShape by rememberUpdatedState(onDrawCircleOrM)
    val latestTwoFingerUp by rememberUpdatedState(onTwoFingerSwipeUp)
    val latestSwipeLeft by rememberUpdatedState(onSwipeLeftHome)
    val latestSwipeRight by rememberUpdatedState(onSwipeRightHome)
    val latestResizingId by rememberUpdatedState(resizingHomeWidgetId)
    val latestFinishResize by rememberUpdatedState(onFinishResizingHomeWidget)

    fun pulse(type: HapticFeedbackType = HapticFeedbackType.TextHandleMove) {
        if (hapticsEnabled) haptics.performHapticFeedback(type)
    }

    val currentVisualOffset = if (isDraggingVertically) activeDragVisualPx else dragOffsetPx.value
    val pullDownFraction = (currentVisualOffset / triggerThresholdPx).coerceIn(0f, 1f)
    val pullUpFraction = (-currentVisualOffset / triggerThresholdPx).coerceIn(0f, 1f)
    val activeTheme: KovaThemeSpec = remember(uiState.settings.activeThemeId) {
        KovaThemeCatalog.findById(uiState.settings.activeThemeId)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("kova_home_root"),
    ) {
        // Live Kova Theme Backdrop (Color Palette, Wallpaper, GIF Waves, or Animated Aurora)
        KovaThemeBackdrop(
            theme = activeTheme,
            darkMode = uiState.settings.darkTheme,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle invisible-gesture pull indicators (only appear during drag)
        if (pullDownFraction > 0.08f) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 12.dp)
                    .offset { IntOffset(0, (dragOffsetPx.value * 0.25f).roundToInt()) }
                    .alpha(pullDownFraction)
                    .clip(CircleShape)
                    .background(palette.sheetSurface.copy(alpha = 0.92f))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = stringResource(R.string.cd_search_icon),
                    tint = palette.ink,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.search_pull_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.ink,
                )
            }
        }

        if (pullUpFraction > 0.08f) {
            Icon(
                imageVector = Icons.Outlined.ArrowUpward,
                contentDescription = null,
                tint = palette.inkMuted,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 104.dp)
                    .offset { IntOffset(0, (dragOffsetPx.value * 0.22f).roundToInt()) }
                    .alpha(pullUpFraction)
                    .size(20.dp),
            )
        }

        // Main Home Layout: Top Widget Strip · Zero-Widget Open Canvas · Minimal Outlined Dock
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top breathing room + Looping Widget Strip (supports split swipe-down anywhere in top area!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial,
                            )
                            val startPos = down.position
                            val viewWidth = size.width.toFloat()
                            var triggered = false
                            var cancelledAsHorizontal = false

                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) break
                                if (pressed.size >= 2) {
                                    cancelledAsHorizontal = true
                                    continue
                                }
                                if (triggered || cancelledAsHorizontal) continue
                                val change = pressed.first()
                                val dx = change.position.x - startPos.x
                                val dy = change.position.y - startPos.y
                                if (abs(dx) > 28f && abs(dx) > abs(dy) * 1.15f) {
                                    cancelledAsHorizontal = true
                                } else if (dy > topSwipeThresholdPx && abs(dy) > abs(dx) * 1.25f) {
                                    triggered = true
                                    change.consume()
                                    pulse()
                                    if (startPos.x > viewWidth * 0.58f) {
                                        latestSwipeDownCorner()
                                    } else {
                                        latestSwipeDownAnywhere()
                                    }
                                }
                            }
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(52.dp))
                TopWidgetCarousel(
                    nowMillis = uiState.nowMillis,
                    use24HourClock = uiState.settings.use24HourClock,
                    weather = uiState.weather,
                    onWeatherClick = onWeatherClick,
                    containers = uiState.settings.widgetContainers,
                    widgetHostManager = widgetHostManager,
                    onOpenWidgetManager = onOpenWidgetManager,
                    onAddWidgetToContainer = onAddWidgetToContainer,
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .offset { IntOffset(0, (currentVisualOffset * 0.14f).roundToInt()) },
                )
            }

            // Unified Home Canvas (empty-space gesture engine behind resizable Home widgets)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                        var lastTapUpTimeMs = 0L
                        var lastTapUpPos = Offset.Zero

                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startPos = down.position
                            val downTimeMs = System.currentTimeMillis()
                            val viewWidth = size.width.toFloat()

                            // Built-in Conflict Detection: ignore edge touches reserved for Android back swipe
                            if (conflictDetection && (startPos.x < edgeGuardPx || startPos.x > viewWidth - edgeGuardPx)) {
                                return@awaitEachGesture
                            }

                            val strokePoints = mutableListOf(startPos)
                            var isMultiTouch = false
                            var twoFingerFired = false
                            var twoFingerStartY = 0f
                            var twoFingerMinY = 0f
                            var isDrawingShape = false
                            var maxPerpDev = 0f
                            var lastPos = startPos
                            var passedSlop = false
                            var longPressFired = false
                            var trailFadeJob: Job? = null

                            val slop = viewConfiguration.touchSlop
                            val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                            val doubleTapTimeout = maxOf(viewConfiguration.doubleTapTimeoutMillis, 380L)

                            val longPressJob = scope.launch {
                                delay(longPressTimeout)
                                if (!passedSlop && !isMultiTouch) {
                                    longPressFired = true
                                    lastTapUpTimeMs = 0L
                                    pulse(HapticFeedbackType.LongPress)
                                    latestLongPress()
                                }
                            }

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) {
                                    // Capture the final release position so fast left/right flicks stay accurate
                                    val upChange = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                    if (upChange != null && !isMultiTouch) {
                                        lastPos = upChange.position
                                        if (!passedSlop && hypot(lastPos.x - startPos.x, lastPos.y - startPos.y) > slop) {
                                            passedSlop = true
                                        }
                                    }
                                    break
                                }

                                if (pressed.size >= 2) {
                                    val avgY = pressed.map { it.position.y }.average().toFloat()
                                    if (!isMultiTouch) {
                                        isMultiTouch = true
                                        longPressJob.cancel()
                                        lastTapUpTimeMs = 0L
                                        twoFingerStartY = avgY
                                        twoFingerMinY = avgY
                                        isDrawingShape = false
                                        isDraggingVertically = false
                                        activeDragVisualPx = 0f
                                        drawTrailPoints.clear()
                                    } else if (avgY < twoFingerMinY) {
                                        twoFingerMinY = avgY
                                    }
                                    if (!twoFingerFired && (twoFingerStartY - twoFingerMinY >= twoFingerTriggerPx)) {
                                        twoFingerFired = true
                                        pulse()
                                        latestTwoFingerUp()
                                    }
                                    pressed.forEach { it.consume() }
                                } else if (!isMultiTouch && !longPressFired) {
                                    val change = pressed.first()
                                    val p = change.position
                                    lastPos = p
                                    val distFromStart = hypot(p.x - startPos.x, p.y - startPos.y)
                                    if (!passedSlop && distFromStart > slop) {
                                        passedSlop = true
                                        longPressJob.cancel()
                                        lastTapUpTimeMs = 0L
                                    }
                                    if (passedSlop) {
                                        val prev = strokePoints.last()
                                        if (hypot(p.x - prev.x, p.y - prev.y) >= 4f) {
                                            strokePoints.add(p)
                                            // Detect curved stroke (Circle / 'M') without duplicating points
                                            if (!isDrawingShape && strokePoints.size >= 6) {
                                                val lineLen = hypot(p.x - startPos.x, p.y - startPos.y)
                                                if (lineLen > 12f) {
                                                    val mid = strokePoints[strokePoints.size / 2]
                                                    val num = abs(
                                                        (p.y - startPos.y) * mid.x -
                                                            (p.x - startPos.x) * mid.y +
                                                            p.x * startPos.y - p.y * startPos.x
                                                    )
                                                    val dev = num / lineLen
                                                    if (dev > maxPerpDev) maxPerpDev = dev
                                                    if (maxPerpDev > shapeBendPx) {
                                                        isDrawingShape = true
                                                        isDraggingVertically = false
                                                        activeDragVisualPx = 0f
                                                        trailFadeJob?.cancel()
                                                        drawTrailPoints.clear()
                                                        drawTrailPoints.addAll(strokePoints)
                                                        scope.launch { drawTrailAlpha.snapTo(0.8f) }
                                                    }
                                                }
                                            }
                                            if (isDrawingShape) {
                                                drawTrailPoints.add(p)
                                            } else {
                                                val dy = p.y - startPos.y
                                                val dx = p.x - startPos.x
                                                if (abs(dy) > abs(dx) * 1.15f) {
                                                    isDraggingVertically = true
                                                    activeDragVisualPx = (dy * 0.55f).coerceIn(-maxVisualPullPx, maxVisualPullPx)
                                                } else if (abs(dx) > abs(dy) * 1.15f) {
                                                    isDraggingVertically = false
                                                    activeDragVisualPx = 0f
                                                }
                                            }
                                        }
                                        change.consume()
                                    }
                                }
                            }

                            longPressJob.cancel()

                            // Smoothly spring pull indicator back to neutral
                            val releaseVisual = activeDragVisualPx
                            isDraggingVertically = false
                            activeDragVisualPx = 0f
                            if (abs(releaseVisual) > 1f) {
                                scope.launch {
                                    dragOffsetPx.snapTo(releaseVisual)
                                    dragOffsetPx.animateTo(
                                        0f,
                                        spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.82f),
                                    )
                                }
                            }

                            if (isMultiTouch || longPressFired) return@awaitEachGesture

                            // Clean tap / double-tap detection
                            if (!passedSlop) {
                                if (latestResizingId != null) {
                                    latestFinishResize()
                                    lastTapUpTimeMs = 0L
                                    return@awaitEachGesture
                                }
                                val elapsedSinceLastTap = downTimeMs - lastTapUpTimeMs
                                val distFromLastTap = hypot(startPos.x - lastTapUpPos.x, startPos.y - lastTapUpPos.y)
                                if (lastTapUpTimeMs > 0L &&
                                    elapsedSinceLastTap in 0L..doubleTapTimeout &&
                                    distFromLastTap <= doubleTapSlopPx
                                ) {
                                    lastTapUpTimeMs = 0L
                                    pulse()
                                    latestDoubleTap()
                                } else {
                                    lastTapUpTimeMs = System.currentTimeMillis()
                                    lastTapUpPos = startPos
                                }
                                return@awaitEachGesture
                            }

                            // 1. Check Circle or 'M' drawn shape (density-aware)
                            val recognized = GestureStrokeRecognizer.classify(strokePoints, density.density)
                            if (recognized != null) {
                                pulse()
                                trailFadeJob = scope.launch {
                                    delay(140L)
                                    drawTrailAlpha.animateTo(0f, tween(220))
                                    drawTrailPoints.clear()
                                }
                                latestDrawShape()
                                return@awaitEachGesture
                            }

                            if (drawTrailPoints.isNotEmpty()) {
                                trailFadeJob = scope.launch {
                                    drawTrailAlpha.animateTo(0f, tween(180))
                                    drawTrailPoints.clear()
                                }
                            }

                            // 2. Evaluate directional swipes on empty Home canvas (vertical & horizontal left/right)
                            val dx = lastPos.x - startPos.x
                            val dy = lastPos.y - startPos.y
                            if (abs(dy) >= abs(dx) * 1.1f) {
                                if (dy > triggerThresholdPx) {
                                    pulse()
                                    latestSwipeDownAnywhere()
                                } else if (dy < -triggerThresholdPx) {
                                    pulse()
                                    latestSwipeUpDock()
                                }
                            } else if (abs(dx) > abs(dy) * 1.1f) {
                                if (dx < -horizontalThresholdPx) {
                                    pulse()
                                    latestSwipeLeft()
                                } else if (dx > horizontalThresholdPx) {
                                    pulse()
                                    latestSwipeRight()
                                }
                            }
                        }
                    }
                    .testTag("home_empty_canvas"),
                contentAlignment = Alignment.Center,
            ) {
                // Subtle ink trail shown only when user curves a stroke (Circle / 'M')
                if (drawTrailPoints.size > 1 && drawTrailAlpha.value > 0.01f) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .alpha(drawTrailAlpha.value),
                    ) {
                        val path = Path().apply {
                            moveTo(drawTrailPoints.first().x, drawTrailPoints.first().y)
                            for (i in 1 until drawTrailPoints.size) {
                                lineTo(drawTrailPoints[i].x, drawTrailPoints[i].y)
                            }
                        }
                        drawPath(
                            path = path,
                            color = palette.ink.copy(alpha = 0.72f),
                            style = Stroke(
                                width = 4.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                }

                // Optional subtle gesture hints (disabled by default for zero visual clutter)
                if (
                    uiState.settings.showGestureHints &&
                    uiState.activeSheet == ActiveSheet.NONE &&
                    uiState.settings.homeCanvasWidgets.isEmpty()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(26.dp),
                        modifier = Modifier
                            .padding(horizontal = 36.dp)
                            .alpha(0.55f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            KovaMoonIcon(
                                color = palette.inkMuted,
                                modifier = Modifier.size(18.dp),
                                strokeDp = 1.4.dp,
                            )
                            Text(
                                text = stringResource(R.string.hint_double_tap),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkMuted,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ArrowDownward,
                                contentDescription = null,
                                tint = palette.inkMuted,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.hint_swipe_down),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkMuted,
                            )
                        }
                    }
                }
                }

                // User-placed resizable widgets on the open Home canvas
                if (uiState.settings.homeCanvasWidgets.isNotEmpty()) {
                    HomeCanvasWidgetsArea(
                        widgets = uiState.settings.homeCanvasWidgets,
                        widgetHostManager = widgetHostManager,
                        resizingWidgetId = resizingHomeWidgetId,
                        onStartResizing = onStartResizingHomeWidget,
                        onFinishResizing = onFinishResizingHomeWidget,
                        onMoveCommit = onMoveHomeWidgetCommit,
                        onResizeCommit = onResizeHomeWidgetCommit,
                        onResetDefaultSize = onResetHomeWidgetDefaultSize,
                        onRemoveWidget = onRemoveHomeWidget,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Minimalist Outlined Bottom Dock (Initial-pass swipe-up works over icons & empty gaps)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial,
                            )
                            val startPos = down.position
                            var triggered = false
                            var cancelledAsHorizontal = false

                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) break
                                if (triggered || cancelledAsHorizontal) continue
                                val change = pressed.first()
                                val dx = change.position.x - startPos.x
                                val dy = change.position.y - startPos.y
                                if (abs(dx) > 28f && abs(dx) > abs(dy) * 1.15f) {
                                    cancelledAsHorizontal = true
                                } else if (dy < -dockSwipeThresholdPx && abs(dy) > abs(dx) * 1.2f) {
                                    triggered = true
                                    change.consume()
                                    pulse()
                                    latestSwipeUpDock()
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                KovaDock(
                    dockItems = uiState.settings.homeDockItems,
                    hiddenAppPackages = uiState.settings.hiddenAppPackages,
                    installedApps = uiState.installedApps,
                    iconPackStyle = activeTheme.iconPack,
                    onDockItemClick = onDockItemClick,
                    onDockItemLongClick = { item ->
                        pulse(HapticFeedbackType.LongPress)
                        onDockItemLongClick(item)
                    },
                    modifier = Modifier
                        .widthIn(max = 460.dp)
                        .padding(bottom = 18.dp),
                )
            }
        }

        // Calm snackbar host resting softly above dock
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp, start = 24.dp, end = 24.dp),
        )

        // Calm Sleep / Lock Screen overlay (fallback when hardware Accessibility Lock isn't enabled)
        AnimatedVisibility(
            visible = uiState.isSleeping,
            enter = fadeIn(animationSpec = tween(260)),
            exit = fadeOut(animationSpec = tween(200)),
        ) {
            BackHandler(enabled = uiState.isSleeping) { /* Double-tap required to wake */ }
            KovaSleepOverlay(
                uiState = uiState,
                onWake = onWakeFromSleep,
                onEnableHardwareLock = onEnableHardwareLock,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KovaDock(
    dockItems: List<DockItem>,
    hiddenAppPackages: Set<String>,
    installedApps: List<InstalledApp>,
    iconPackStyle: IconPackStyle,
    onDockItemClick: (DockItem) -> Unit,
    onDockItemLongClick: (DockItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val appByPkg = remember(installedApps) { installedApps.associateBy { it.packageName } }
    val phoneCd = stringResource(R.string.cd_dock_phone)
    val messagesCd = stringResource(R.string.cd_dock_messages)
    val notesCd = stringResource(R.string.cd_dock_notes)
    val cameraCd = stringResource(R.string.cd_dock_camera)

    fun labelFor(item: DockItem): String = when (item.builtInType) {
        DockSlotType.PHONE -> phoneCd
        DockSlotType.MESSAGES -> messagesCd
        DockSlotType.NOTES -> notesCd
        DockSlotType.CAMERA -> cameraCd
        null -> appByPkg[item.packageName]?.label ?: item.packageName.orEmpty()
    }

    val context = LocalContext.current
    val visibleDockItems = remember(dockItems, hiddenAppPackages, context) {
        dockItems.filter { item ->
            val pkg = item.packageName ?: item.builtInType?.let {
                LauncherIntents.resolveBuiltInPackage(context, it)
            }
            pkg == null || pkg !in hiddenAppPackages
        }
    }

    if (visibleDockItems.isEmpty()) {
        Spacer(modifier = modifier.height(64.dp))
        return
    }

    val pages = remember(visibleDockItems) { visibleDockItems.chunked(4) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("kova_dock"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (pages.size <= 1) {
            DockPageRow(
                items = pages.first(),
                appByPkg = appByPkg,
                iconPackStyle = iconPackStyle,
                labelFor = ::labelFor,
                onDockItemClick = onDockItemClick,
                onDockItemLongClick = onDockItemLongClick,
            )
        } else {
            val realPageCount = pages.size
            val virtualPageCount = Int.MAX_VALUE
            val startPage = remember(realPageCount) {
                val mid = virtualPageCount / 2
                mid - (mid % realPageCount)
            }
            val pagerState = rememberPagerState(
                initialPage = startPage,
                pageCount = { virtualPageCount },
            )

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("kova_dock_pager"),
            ) { pageIndex ->
                val realIdx = ((pageIndex % realPageCount) + realPageCount) % realPageCount
                DockPageRow(
                    items = pages[realIdx],
                    appByPkg = appByPkg,
                    iconPackStyle = iconPackStyle,
                    labelFor = ::labelFor,
                    onDockItemClick = onDockItemClick,
                    onDockItemLongClick = onDockItemLongClick,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockPageRow(
    items: List<DockItem>,
    appByPkg: Map<String, InstalledApp>,
    iconPackStyle: IconPackStyle,
    labelFor: (DockItem) -> String,
    onDockItemClick: (DockItem) -> Unit,
    onDockItemLongClick: (DockItem) -> Unit,
) {
    val palette = KovaTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = if (items.size < 4) Arrangement.SpaceEvenly else Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEach { item ->
            val cd = labelFor(item)
            val app = item.packageName?.let { appByPkg[it] }
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true, color = palette.ink.copy(alpha = 0.14f)),
                        onClick = { onDockItemClick(item) },
                        onLongClick = { onDockItemLongClick(item) },
                    )
                    .semantics { contentDescription = cd }
                    .testTag("dock_item_${item.id}"),
                contentAlignment = Alignment.Center,
            ) {
                KovaDockItemIcon(
                    item = item,
                    installedApp = app,
                    style = iconPackStyle,
                    palette = palette,
                    containerSize = if (iconPackStyle == IconPackStyle.FILLED || iconPackStyle == IconPackStyle.CERAMIC) 48.dp else 40.dp,
                    iconSize = 36.dp,
                    strokeDp = 2.1.dp,
                )
            }
        }
    }
}

@Composable
private fun KovaSleepOverlay(
    uiState: KovaHomeUiState,
    onWake: () -> Unit,
    onEnableHardwareLock: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val hapticsEnabled by rememberUpdatedState(uiState.settings.hapticFeedbackOnGesture)
    val latestOnWake by rememberUpdatedState(onWake)
    var hintPulseKey by remember { mutableIntStateOf(0) }
    var lastTapFeedbackPos by remember { mutableStateOf<Offset?>(null) }
    val hintAlpha = remember { Animatable(0.75f) }
    val rippleAlpha = remember { Animatable(0f) }
    val rippleRadiusFraction = remember { Animatable(0f) }

    LaunchedEffect(hintPulseKey) {
        if (hintPulseKey > 0) {
            launch {
                hintAlpha.snapTo(1f)
                hintAlpha.animateTo(0.75f, animationSpec = tween(520))
            }
            launch {
                rippleRadiusFraction.snapTo(0.2f)
                rippleAlpha.snapTo(0.22f)
                launch {
                    rippleRadiusFraction.animateTo(1f, animationSpec = tween(360))
                }
                rippleAlpha.animateTo(0f, animationSpec = tween(360))
            }
        }
    }

    val timeText = remember(uiState.nowMillis, uiState.settings.use24HourClock) {
        val pattern = if (uiState.settings.use24HourClock) "HH:mm" else "h:mm"
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(uiState.nowMillis))
    }

    val density = LocalDensity.current
    val perTapSlopPx = with(density) { 40.dp.toPx() }
    val doubleTapDistancePx = with(density) { 160.dp.toPx() }
    val rippleMaxRadiusPx = with(density) { 54.dp.toPx() }
    val doubleTapWindowMs = 750L

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060605))
            .pointerInput(Unit) {
                var lastTapUpTimeMs = 0L
                var lastTapPos = Offset.Zero

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    down.consume()
                    val startPos = down.position
                    val downTimeMs = System.currentTimeMillis()
                    var movedTooFar = false
                    var isMultiTouch = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) {
                            event.changes.forEach { it.consume() }
                            break
                        }
                        if (pressed.size > 1) {
                            isMultiTouch = true
                            lastTapUpTimeMs = 0L
                        } else if (!isMultiTouch) {
                            val change = pressed.first()
                            change.consume()
                            val pos = change.position
                            if (hypot(pos.x - startPos.x, pos.y - startPos.y) > perTapSlopPx) {
                                movedTooFar = true
                            }
                        }
                    }

                    if (isMultiTouch || movedTooFar) {
                        lastTapUpTimeMs = 0L
                        return@awaitEachGesture
                    }

                    val elapsed = downTimeMs - lastTapUpTimeMs
                    val dist = hypot(startPos.x - lastTapPos.x, startPos.y - lastTapPos.y)
                    if (lastTapUpTimeMs > 0L && elapsed in 0L..doubleTapWindowMs && dist <= doubleTapDistancePx) {
                        lastTapUpTimeMs = 0L
                        if (hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        latestOnWake()
                    } else {
                        lastTapUpTimeMs = System.currentTimeMillis()
                        lastTapPos = startPos
                        lastTapFeedbackPos = startPos
                        hintPulseKey++
                    }
                }
            }
            .testTag("sleep_overlay"),
    ) {
        val tapPos = lastTapFeedbackPos
        if (tapPos != null && rippleAlpha.value > 0.005f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color(0xFFCFCBC0).copy(alpha = rippleAlpha.value),
                    radius = rippleMaxRadiusPx * rippleRadiusFraction.value,
                    center = tapPos,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            KovaMoonIcon(
                color = Color(0xFF9C988E),
                modifier = Modifier.size(34.dp),
                strokeDp = 1.4.dp,
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontWeight = FontWeight.Light,
                    fontSize = 44.sp,
                    fontFeatureSettings = "tnum",
                ),
                color = Color(0xFFCFCBC0),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.sleep_tap_to_wake),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF8C887F),
                modifier = Modifier.alpha(hintAlpha.value),
            )
            if (!uiState.accessibilityEnabled) {
                Spacer(modifier = Modifier.height(28.dp))
                TextButton(
                    onClick = onEnableHardwareLock,
                    modifier = Modifier.testTag("enable_hardware_lock_button"),
                ) {
                    Text(
                        text = stringResource(R.string.sleep_enable_lock),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF9C988E),
                    )
                }
            }
        }
    }
}

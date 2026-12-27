package com.example.ui.components

import android.appwidget.AppWidgetHostView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.example.R
import com.example.data.HomeCanvasWidget
import com.example.system.KovaWidgetHostManager
import com.example.ui.theme.KovaTokens
import kotlin.math.abs
import kotlin.math.roundToInt

private val HOME_WIDGET_CORNER = 22.dp
private const val MIN_WIDGET_WIDTH_DP = 96
private const val MIN_WIDGET_HEIGHT_DP = 64
private const val STACK_GAP_DP = 12f
private const val LONG_PRESS_DRAG_MS = 380L
private const val LONG_PRESS_SLOP_DP = 10f

/**
 * Renders user-added real Android app widgets inside the open middle area of the Home screen.
 * Each widget sits in its own elevated card and supports:
 *  - Free drag-and-drop repositioning (long-press anywhere on a widget OR drag in edit mode)
 *  - Live edge/corner resizing (Left, Right, Bottom, Bottom-Right)
 *  - One-tap reset to its real Android provider's default size
 *
 * The container itself does not intercept touches, so empty space around widgets
 * keeps Kova's Home gestures working seamlessly.
 */
@Composable
fun HomeCanvasWidgetsArea(
    widgets: List<HomeCanvasWidget>,
    widgetHostManager: KovaWidgetHostManager?,
    resizingWidgetId: String?,
    onStartResizing: (String) -> Unit,
    onFinishResizing: () -> Unit,
    onMoveCommit: (id: String, xDp: Float, yDp: Float) -> Unit,
    onResizeCommit: (id: String, widthDp: Int, heightDp: Int, xDp: Float, yDp: Float) -> Unit,
    onResetDefaultSize: (String) -> Unit,
    onRemoveWidget: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (widgets.isEmpty() || widgetHostManager == null) return

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        val maxAvailWidthDp = maxWidth.value.coerceAtLeast(MIN_WIDGET_WIDTH_DP.toFloat())
        val maxAvailHeightDp = maxHeight.value.coerceAtLeast(MIN_WIDGET_HEIGHT_DP.toFloat())

        // Compute clean default vertical stack positions for any widget without saved coordinates
        val resolvedPositions = remember(widgets, maxAvailWidthDp, maxAvailHeightDp) {
            var nextAutoY = 0f
            widgets.associate { w ->
                val clampedW = w.widthDp.coerceIn(MIN_WIDGET_WIDTH_DP, maxAvailWidthDp.toInt()).toFloat()
                val clampedH = w.heightDp.coerceIn(MIN_WIDGET_HEIGHT_DP, maxAvailHeightDp.toInt()).toFloat()
                val maxX = (maxAvailWidthDp - clampedW).coerceAtLeast(0f)
                val maxY = (maxAvailHeightDp - clampedH).coerceAtLeast(0f)
                val resolvedX = (w.xDp ?: (maxX / 2f)).coerceIn(0f, maxX)
                val resolvedY = (w.yDp ?: nextAutoY).coerceIn(0f, maxY)
                nextAutoY = (resolvedY + clampedH + STACK_GAP_DP).coerceAtMost(maxAvailHeightDp)
                w.id to (resolvedX to resolvedY)
            }
        }

        widgets.forEach { widget ->
            key(widget.id) {
                val (baseX, baseY) = resolvedPositions[widget.id] ?: (0f to 0f)
                DraggableResizableHomeWidgetCard(
                    widget = widget,
                    widgetHostManager = widgetHostManager,
                    isEditing = resizingWidgetId == widget.id,
                    baseXDp = baseX,
                    baseYDp = baseY,
                    maxAvailWidthDp = maxAvailWidthDp,
                    maxAvailHeightDp = maxAvailHeightDp,
                    onStartEditing = { onStartResizing(widget.id) },
                    onFinishEditing = onFinishResizing,
                    onMoveCommit = { x, y -> onMoveCommit(widget.id, x, y) },
                    onResizeCommit = { w, h, x, y -> onResizeCommit(widget.id, w, h, x, y) },
                    onResetDefaultSize = { onResetDefaultSize(widget.id) },
                    onRemoveWidget = { onRemoveWidget(widget.id) },
                )
            }
        }
    }
}

@Composable
private fun DraggableResizableHomeWidgetCard(
    widget: HomeCanvasWidget,
    widgetHostManager: KovaWidgetHostManager,
    isEditing: Boolean,
    baseXDp: Float,
    baseYDp: Float,
    maxAvailWidthDp: Float,
    maxAvailHeightDp: Float,
    onStartEditing: () -> Unit,
    onFinishEditing: () -> Unit,
    onMoveCommit: (xDp: Float, yDp: Float) -> Unit,
    onResizeCommit: (widthDp: Int, heightDp: Int, xDp: Float, yDp: Float) -> Unit,
    onResetDefaultSize: () -> Unit,
    onRemoveWidget: () -> Unit,
) {
    val palette = KovaTokens.palette
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val pxPerDp = density.density.coerceAtLeast(1f)
    val longPressSlopPx = LONG_PRESS_SLOP_DP * pxPerDp

    val maxWInt = maxAvailWidthDp.toInt().coerceAtLeast(MIN_WIDGET_WIDTH_DP)
    val maxHInt = maxAvailHeightDp.toInt().coerceAtLeast(MIN_WIDGET_HEIGHT_DP)
    val clampedBaseW = widget.widthDp.coerceIn(MIN_WIDGET_WIDTH_DP, maxWInt).toFloat()
    val clampedBaseH = widget.heightDp.coerceIn(MIN_WIDGET_HEIGHT_DP, maxHInt).toFloat()

    var isActivelyDragging by remember { mutableStateOf(false) }

    var draftXDp by remember(widget.id, baseXDp, isEditing) {
        mutableFloatStateOf(baseXDp)
    }
    var draftYDp by remember(widget.id, baseYDp, isEditing) {
        mutableFloatStateOf(baseYDp)
    }
    var draftWidthDp by remember(widget.id, clampedBaseW, isEditing) {
        mutableFloatStateOf(clampedBaseW)
    }
    var draftHeightDp by remember(widget.id, clampedBaseH, isEditing) {
        mutableFloatStateOf(clampedBaseH)
    }

    val useDraft = isEditing || isActivelyDragging
    val liveWidthDp = (if (useDraft) draftWidthDp else clampedBaseW)
        .roundToInt()
        .coerceIn(MIN_WIDGET_WIDTH_DP, maxWInt)
    val liveHeightDp = (if (useDraft) draftHeightDp else clampedBaseH)
        .roundToInt()
        .coerceIn(MIN_WIDGET_HEIGHT_DP, maxHInt)
    val maxX = (maxAvailWidthDp - liveWidthDp.toFloat()).coerceAtLeast(0f)
    val maxY = (maxAvailHeightDp - liveHeightDp.toFloat()).coerceAtLeast(0f)
    val liveXDp = (if (useDraft) draftXDp else baseXDp).coerceIn(0f, maxX)
    val liveYDp = (if (useDraft) draftYDp else baseYDp).coerceIn(0f, maxY)

    val providerInfo = remember(widget.appWidgetId, widget.providerPackage, widget.providerClass) {
        widgetHostManager.getAppWidgetInfo(widget.appWidgetId)
            ?: widgetHostManager.findProviderInfo(widget.providerPackage, widget.providerClass)
    }

    // Main Card Wrapper positioned freely in the Home canvas
    Box(
        modifier = Modifier
            .zIndex(if (isEditing || isActivelyDragging) 10f else 1f)
            .offset {
                IntOffset(
                    x = (liveXDp * pxPerDp).roundToInt(),
                    y = (liveYDp * pxPerDp).roundToInt(),
                )
            }
            .width(liveWidthDp.dp)
            .height(liveHeightDp.dp),
    ) {
        // Distinct Elevated Widget Card
        Surface(
            shape = RoundedCornerShape(HOME_WIDGET_CORNER),
            color = palette.sheetSurface,
            shadowElevation = if (isEditing || isActivelyDragging) 8.dp else 2.dp,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(HOME_WIDGET_CORNER))
                .border(
                    width = if (isEditing || isActivelyDragging) 2.dp else 1.dp,
                    color = if (isEditing || isActivelyDragging) palette.accent else palette.hairline,
                    shape = RoundedCornerShape(HOME_WIDGET_CORNER),
                )
                // Long-press anywhere on the widget card to pick up & drag without breaking normal clicks
                .pointerInput(widget.id, maxAvailWidthDp, maxAvailHeightDp) {
                    awaitEachGesture {
                        val down = awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial,
                        )
                        if (isEditing) return@awaitEachGesture
                        val startTime = System.currentTimeMillis()
                        val startPos = down.position
                        var movedPastSlop = false
                        var enteredDrag = false

                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                if (enteredDrag) {
                                    isActivelyDragging = false
                                    val finalMaxX = (maxAvailWidthDp - draftWidthDp).coerceAtLeast(0f)
                                    val finalMaxY = (maxAvailHeightDp - draftHeightDp).coerceAtLeast(0f)
                                    onMoveCommit(
                                        draftXDp.coerceIn(0f, finalMaxX),
                                        draftYDp.coerceIn(0f, finalMaxY),
                                    )
                                }
                                break
                            }
                            if (!enteredDrag) {
                                val dx = change.position.x - startPos.x
                                val dy = change.position.y - startPos.y
                                if (abs(dx) > longPressSlopPx || abs(dy) > longPressSlopPx) {
                                    movedPastSlop = true
                                    break
                                }
                                if (System.currentTimeMillis() - startTime >= LONG_PRESS_DRAG_MS && !movedPastSlop) {
                                    enteredDrag = true
                                    isActivelyDragging = true
                                    draftXDp = baseXDp
                                    draftYDp = baseYDp
                                    draftWidthDp = clampedBaseW
                                    draftHeightDp = clampedBaseH
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onStartEditing()
                                    change.consume()
                                }
                            } else {
                                val delta = change.positionChange()
                                change.consume()
                                val finalMaxX = (maxAvailWidthDp - draftWidthDp).coerceAtLeast(0f)
                                val finalMaxY = (maxAvailHeightDp - draftHeightDp).coerceAtLeast(0f)
                                draftXDp = (draftXDp + delta.x / pxPerDp).coerceIn(0f, finalMaxX)
                                draftYDp = (draftYDp + delta.y / pxPerDp).coerceIn(0f, finalMaxY)
                            }
                        }
                    }
                }
                .testTag("home_canvas_widget_${widget.id}"),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                if (providerInfo == null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Widgets,
                            contentDescription = null,
                            tint = palette.inkMuted,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = widget.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.inkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(R.string.widgets_unavailable),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                            color = palette.inkMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                    ) {
                        key(widget.appWidgetId) {
                            AndroidView(
                                factory = { viewCtx ->
                                    widgetHostManager.createHostView(
                                        viewContext = viewCtx,
                                        appWidgetId = widget.appWidgetId,
                                        info = providerInfo,
                                        widthDp = (liveWidthDp - 12).coerceAtLeast(56),
                                        heightDp = (liveHeightDp - 12).coerceAtLeast(56),
                                    ) ?: android.widget.FrameLayout(viewCtx)
                                },
                                update = { view ->
                                    if (view is AppWidgetHostView) {
                                        widgetHostManager.updateHostViewSize(
                                            view,
                                            (liveWidthDp - 12).coerceAtLeast(56),
                                            (liveHeightDp - 12).coerceAtLeast(56),
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                // In edit mode, dragging anywhere on the card body moves the widget freely
                if (isEditing) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.accent.copy(alpha = 0.06f))
                            .pointerInput(widget.id, maxAvailWidthDp, maxAvailHeightDp) {
                                detectDragGestures(
                                    onDragStart = {
                                        isActivelyDragging = true
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    },
                                    onDragEnd = {
                                        isActivelyDragging = false
                                        val finalMaxX = (maxAvailWidthDp - draftWidthDp).coerceAtLeast(0f)
                                        val finalMaxY = (maxAvailHeightDp - draftHeightDp).coerceAtLeast(0f)
                                        onMoveCommit(
                                            draftXDp.coerceIn(0f, finalMaxX),
                                            draftYDp.coerceIn(0f, finalMaxY),
                                        )
                                    },
                                    onDragCancel = {
                                        isActivelyDragging = false
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        val finalMaxX = (maxAvailWidthDp - draftWidthDp).coerceAtLeast(0f)
                                        val finalMaxY = (maxAvailHeightDp - draftHeightDp).coerceAtLeast(0f)
                                        draftXDp = (draftXDp + dragAmount.x / pxPerDp).coerceIn(0f, finalMaxX)
                                        draftYDp = (draftYDp + dragAmount.y / pxPerDp).coerceIn(0f, finalMaxY)
                                    },
                                )
                            }
                            .testTag("home_widget_drag_surface_${widget.id}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = palette.sheetSurface.copy(alpha = 0.88f),
                            shadowElevation = 2.dp,
                            tonalElevation = 0.dp,
                            modifier = Modifier.border(1.dp, palette.hairline, CircleShape),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenWith,
                                contentDescription = stringResource(R.string.cd_move_widget, widget.label),
                                tint = palette.accent,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(18.dp),
                            )
                        }
                    }
                } else {
                    // Quiet bottom-right handle to enter Move/Resize Mode without breaking widget clicks
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(48.dp)
                            .clip(RoundedCornerShape(topStart = 16.dp, bottomEnd = HOME_WIDGET_CORNER))
                            .clickable(onClick = onStartEditing)
                            .testTag("home_widget_resize_toggle_${widget.id}"),
                        contentAlignment = Alignment.BottomEnd,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(6.dp)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(palette.canvas.copy(alpha = 0.88f))
                                .border(1.dp, palette.hairline, CircleShape)
                                .alpha(0.78f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInFull,
                                contentDescription = stringResource(R.string.cd_resize_widget, widget.label),
                                tint = palette.inkSecondary,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                }
            }
        }

        // Edge & Corner Resize Handles around the card when editing
        if (isEditing) {
            // Left Edge Handle (resizes width from left edge)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (-16).dp)
                    .size(width = 32.dp, height = 56.dp)
                    .pointerInput(widget.id, maxAvailWidthDp) {
                        detectDragGestures(
                            onDragEnd = {
                                val finalW = draftWidthDp.roundToInt().coerceIn(MIN_WIDGET_WIDTH_DP, maxWInt)
                                val finalH = draftHeightDp.roundToInt().coerceIn(MIN_WIDGET_HEIGHT_DP, maxHInt)
                                val finalX = draftXDp.coerceIn(0f, (maxAvailWidthDp - finalW).coerceAtLeast(0f))
                                val finalY = draftYDp.coerceIn(0f, (maxAvailHeightDp - finalH).coerceAtLeast(0f))
                                onResizeCommit(finalW, finalH, finalX, finalY)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val dxDp = dragAmount.x / pxPerDp
                                val rightEdge = draftXDp + draftWidthDp
                                val newX = (draftXDp + dxDp)
                                    .coerceIn(0f, (rightEdge - MIN_WIDGET_WIDTH_DP).coerceAtLeast(0f))
                                draftXDp = newX
                                draftWidthDp = (rightEdge - newX)
                                    .coerceIn(MIN_WIDGET_WIDTH_DP.toFloat(), maxAvailWidthDp)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 6.dp, height = 28.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                )
            }

            // Right Edge Handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 16.dp)
                    .size(width = 32.dp, height = 56.dp)
                    .pointerInput(widget.id, maxAvailWidthDp) {
                        detectDragGestures(
                            onDragEnd = {
                                val finalW = draftWidthDp.roundToInt().coerceIn(MIN_WIDGET_WIDTH_DP, maxWInt)
                                val finalH = draftHeightDp.roundToInt().coerceIn(MIN_WIDGET_HEIGHT_DP, maxHInt)
                                val finalX = draftXDp.coerceIn(0f, (maxAvailWidthDp - finalW).coerceAtLeast(0f))
                                val finalY = draftYDp.coerceIn(0f, (maxAvailHeightDp - finalH).coerceAtLeast(0f))
                                onResizeCommit(finalW, finalH, finalX, finalY)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val dxDp = dragAmount.x / pxPerDp
                                val maxAllowedW = (maxAvailWidthDp - draftXDp).coerceAtLeast(MIN_WIDGET_WIDTH_DP.toFloat())
                                draftWidthDp = (draftWidthDp + dxDp)
                                    .coerceIn(MIN_WIDGET_WIDTH_DP.toFloat(), maxAllowedW)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 6.dp, height = 28.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                )
            }

            // Bottom Edge Handle
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 14.dp)
                    .size(width = 64.dp, height = 28.dp)
                    .pointerInput(widget.id, maxAvailHeightDp) {
                        detectDragGestures(
                            onDragEnd = {
                                val finalW = draftWidthDp.roundToInt().coerceIn(MIN_WIDGET_WIDTH_DP, maxWInt)
                                val finalH = draftHeightDp.roundToInt().coerceIn(MIN_WIDGET_HEIGHT_DP, maxHInt)
                                val finalX = draftXDp.coerceIn(0f, (maxAvailWidthDp - finalW).coerceAtLeast(0f))
                                val finalY = draftYDp.coerceIn(0f, (maxAvailHeightDp - finalH).coerceAtLeast(0f))
                                onResizeCommit(finalW, finalH, finalX, finalY)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val dyDp = dragAmount.y / pxPerDp
                                val maxAllowedH = (maxAvailHeightDp - draftYDp).coerceAtLeast(MIN_WIDGET_HEIGHT_DP.toFloat())
                                draftHeightDp = (draftHeightDp + dyDp)
                                    .coerceIn(MIN_WIDGET_HEIGHT_DP.toFloat(), maxAllowedH)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 32.dp, height = 6.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                )
            }

            // Bottom-Right Corner Handle (width + height together)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 16.dp, y = 16.dp)
                    .size(48.dp)
                    .pointerInput(widget.id, maxAvailWidthDp, maxAvailHeightDp) {
                        detectDragGestures(
                            onDragEnd = {
                                val finalW = draftWidthDp.roundToInt().coerceIn(MIN_WIDGET_WIDTH_DP, maxWInt)
                                val finalH = draftHeightDp.roundToInt().coerceIn(MIN_WIDGET_HEIGHT_DP, maxHInt)
                                val finalX = draftXDp.coerceIn(0f, (maxAvailWidthDp - finalW).coerceAtLeast(0f))
                                val finalY = draftYDp.coerceIn(0f, (maxAvailHeightDp - finalH).coerceAtLeast(0f))
                                onResizeCommit(finalW, finalH, finalX, finalY)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val dxDp = dragAmount.x / pxPerDp
                                val dyDp = dragAmount.y / pxPerDp
                                val maxAllowedW = (maxAvailWidthDp - draftXDp).coerceAtLeast(MIN_WIDGET_WIDTH_DP.toFloat())
                                val maxAllowedH = (maxAvailHeightDp - draftYDp).coerceAtLeast(MIN_WIDGET_HEIGHT_DP.toFloat())
                                draftWidthDp = (draftWidthDp + dxDp)
                                    .coerceIn(MIN_WIDGET_WIDTH_DP.toFloat(), maxAllowedW)
                                draftHeightDp = (draftHeightDp + dyDp)
                                    .coerceIn(MIN_WIDGET_HEIGHT_DP.toFloat(), maxAllowedH)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                        .border(2.dp, palette.sheetSurface, CircleShape),
                )
            }
        }
    }

    // Floating Move/Resize Toolbar (snaps below card, or above card when near bottom edge)
    val placeAbove = liveYDp + liveHeightDp + 64f > maxAvailHeightDp && liveYDp > 64f
    val toolbarY = if (placeAbove) liveYDp - 58f else liveYDp + liveHeightDp + 14f

    AnimatedVisibility(
        visible = isEditing,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .zIndex(20f)
            .fillMaxWidth()
            .offset { IntOffset(0, (toolbarY.coerceIn(0f, (maxAvailHeightDp - 52f).coerceAtLeast(0f)) * pxPerDp).roundToInt()) },
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = CircleShape,
                color = palette.sheetSurface,
                shadowElevation = 6.dp,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .border(1.dp, palette.hairline, CircleShape)
                    .testTag("home_widget_resize_toolbar_${widget.id}"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.widgets_size_badge, liveWidthDp, liveHeightDp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                        ),
                        color = palette.inkSecondary,
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Surface(
                        shape = CircleShape,
                        color = palette.canvas,
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .border(1.dp, palette.hairline, CircleShape)
                            .clickable {
                                val nextW = widget.defaultWidthDp
                                    .coerceIn(MIN_WIDGET_WIDTH_DP, maxWInt)
                                val nextH = widget.defaultHeightDp
                                    .coerceIn(MIN_WIDGET_HEIGHT_DP, maxHInt)
                                draftWidthDp = nextW.toFloat()
                                draftHeightDp = nextH.toFloat()
                                draftXDp = draftXDp.coerceIn(0f, (maxAvailWidthDp - nextW).coerceAtLeast(0f))
                                draftYDp = draftYDp.coerceIn(0f, (maxAvailHeightDp - nextH).coerceAtLeast(0f))
                                onResetDefaultSize()
                            }
                            .testTag("home_widget_default_size_${widget.id}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RestartAlt,
                                contentDescription = stringResource(R.string.cd_reset_widget_size, widget.label),
                                tint = palette.ink,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = stringResource(R.string.widgets_default_size_action),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.ink,
                            )
                        }
                    }

                    IconButton(
                        onClick = onRemoveWidget,
                        modifier = Modifier.testTag("home_widget_remove_${widget.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_remove_widget, widget.label),
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            val finalW = draftWidthDp.roundToInt().coerceIn(MIN_WIDGET_WIDTH_DP, maxWInt)
                            val finalH = draftHeightDp.roundToInt().coerceIn(MIN_WIDGET_HEIGHT_DP, maxHInt)
                            val finalX = draftXDp.coerceIn(0f, (maxAvailWidthDp - finalW).coerceAtLeast(0f))
                            val finalY = draftYDp.coerceIn(0f, (maxAvailHeightDp - finalH).coerceAtLeast(0f))
                            onResizeCommit(finalW, finalH, finalX, finalY)
                            onFinishEditing()
                        },
                        modifier = Modifier.testTag("home_widget_resize_done_${widget.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = stringResource(R.string.gestures_done),
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

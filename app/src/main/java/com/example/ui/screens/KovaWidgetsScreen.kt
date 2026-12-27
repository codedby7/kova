package com.example.ui.screens

import android.app.Activity
import android.appwidget.AppWidgetManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.KovaHomeUiState
import com.example.data.AppWidgetCatalogEntry
import com.example.data.HomeCanvasWidget
import com.example.data.WidgetContainerLayout
import com.example.data.WidgetContainerSlot
import com.example.data.WidgetPlacementTarget
import com.example.data.WidgetSlotItem
import com.example.system.KovaWidgetHostManager
import com.example.system.WidgetBindResult
import com.example.ui.theme.KovaTokens

private data class PendingWidgetBind(
    val entry: AppWidgetCatalogEntry,
    val appWidgetId: Int,
)

/**
 * Full-screen Widget Manager & Installed App Widget Picker.
 * Supports infinite top-loop ordering (drag-and-drop), visibility toggles,
 * and Single Hero / Dual Split / Triple Cluster multi-widget containers with 8dp gutters.
 */
@Composable
fun KovaWidgetsScreen(
    uiState: KovaHomeUiState,
    widgetHostManager: KovaWidgetHostManager,
    initialTargetContainerId: String? = null,
    openPickerInitially: Boolean = false,
    onBack: () -> Unit,
    onAddWidgets: (items: List<WidgetSlotItem>, targetContainerId: String?, layout: WidgetContainerLayout?) -> Unit,
    onAddHomeWidgets: (items: List<WidgetSlotItem>) -> Unit,
    onResizeHomeWidgetOnHome: (id: String) -> Unit,
    onResetHomeWidgetSize: (id: String) -> Unit,
    onRemoveHomeWidget: (id: String) -> Unit,
    onReorderContainers: (List<String>) -> Unit,
    onToggleVisibility: (String) -> Unit,
    onChangeLayout: (String, WidgetContainerLayout) -> Unit,
    onRemoveContainer: (String) -> Unit,
    onRemoveWidgetItem: (containerId: String, itemId: String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette
    val haptics = LocalHapticFeedback.current
    val bindFailedMsg = stringResource(R.string.widgets_bind_failed)
    val containers = uiState.settings.widgetContainers
    val homeCanvasWidgets = uiState.settings.homeCanvasWidgets

    var showPicker by remember(openPickerInitially) { mutableStateOf(openPickerInitially) }
    var targetContainerId by remember(initialTargetContainerId) { mutableStateOf(initialTargetContainerId) }
    var pendingNewLayout by remember { mutableStateOf<WidgetContainerLayout?>(null) }
    var pendingTarget by remember { mutableStateOf(WidgetPlacementTarget.TOP_LOOP) }
    var layoutDialogContainerId by remember { mutableStateOf<String?>(null) }

    // Sequential binding/configuration queue for selected Android app widgets
    val bindQueue = remember { mutableStateListOf<AppWidgetCatalogEntry>() }
    val readyToSave = remember { mutableStateListOf<WidgetSlotItem>() }
    var activePendingBind by remember { mutableStateOf<PendingWidgetBind?>(null) }
    var activeTargetForBatch by remember { mutableStateOf<String?>(null) }
    var activeLayoutForBatch by remember { mutableStateOf<WidgetContainerLayout?>(null) }
    var activePlacementForBatch by remember { mutableStateOf(WidgetPlacementTarget.TOP_LOOP) }

    val stepHolder = remember { arrayOf<() -> Unit>({}) }

    val configureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val pending = activePendingBind
        activePendingBind = null
        if (pending != null) {
            if (result.resultCode == Activity.RESULT_OK) {
                readyToSave.add(
                    WidgetSlotItem(
                        appWidgetId = pending.appWidgetId,
                        providerPackage = pending.entry.providerPackage,
                        providerClass = pending.entry.providerClass,
                        label = pending.entry.widgetLabel,
                        minWidthDp = pending.entry.minWidthDp,
                        minHeightDp = pending.entry.minHeightDp,
                    )
                )
            } else {
                widgetHostManager.deleteWidgetId(pending.appWidgetId)
            }
        }
        stepHolder[0]()
    }

    val bindPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val pending = activePendingBind
        if (pending != null) {
            if (result.resultCode == Activity.RESULT_OK) {
                val configIntent = widgetHostManager.createConfigureIntent(
                    pending.entry.providerInfo,
                    pending.appWidgetId,
                )
                if (configIntent != null) {
                    runCatching { configureLauncher.launch(configIntent) }.onFailure {
                        activePendingBind = null
                        readyToSave.add(
                            WidgetSlotItem(
                                appWidgetId = pending.appWidgetId,
                                providerPackage = pending.entry.providerPackage,
                                providerClass = pending.entry.providerClass,
                                label = pending.entry.widgetLabel,
                                minWidthDp = pending.entry.minWidthDp,
                                minHeightDp = pending.entry.minHeightDp,
                            )
                        )
                        stepHolder[0]()
                    }
                    return@rememberLauncherForActivityResult
                } else {
                    readyToSave.add(
                        WidgetSlotItem(
                            appWidgetId = pending.appWidgetId,
                            providerPackage = pending.entry.providerPackage,
                            providerClass = pending.entry.providerClass,
                            label = pending.entry.widgetLabel,
                            minWidthDp = pending.entry.minWidthDp,
                            minHeightDp = pending.entry.minHeightDp,
                        )
                    )
                }
            } else {
                widgetHostManager.deleteWidgetId(pending.appWidgetId)
            }
        }
        activePendingBind = null
        stepHolder[0]()
    }

    stepHolder[0] = {
        if (bindQueue.isEmpty()) {
            if (readyToSave.isNotEmpty()) {
                if (activePlacementForBatch == WidgetPlacementTarget.HOME_CANVAS) {
                    onAddHomeWidgets(readyToSave.toList())
                } else {
                    onAddWidgets(readyToSave.toList(), activeTargetForBatch, activeLayoutForBatch)
                }
                readyToSave.clear()
            }
            activeTargetForBatch = null
            activeLayoutForBatch = null
            activePlacementForBatch = WidgetPlacementTarget.TOP_LOOP
            targetContainerId = null
            pendingNewLayout = null
            pendingTarget = WidgetPlacementTarget.TOP_LOOP
            showPicker = false
        } else {
            val next = bindQueue.removeAt(0)
            when (val res = widgetHostManager.tryAllocateAndBind(next.providerInfo)) {
                is WidgetBindResult.Bound -> {
                    val configIntent = widgetHostManager.createConfigureIntent(
                        next.providerInfo,
                        res.appWidgetId,
                    )
                    if (configIntent != null) {
                        activePendingBind = PendingWidgetBind(next, res.appWidgetId)
                        runCatching { configureLauncher.launch(configIntent) }.onFailure {
                            activePendingBind = null
                            readyToSave.add(
                                WidgetSlotItem(
                                    appWidgetId = res.appWidgetId,
                                    providerPackage = next.providerPackage,
                                    providerClass = next.providerClass,
                                    label = next.widgetLabel,
                                    minWidthDp = next.minWidthDp,
                                    minHeightDp = next.minHeightDp,
                                )
                            )
                            stepHolder[0]()
                        }
                    } else {
                        readyToSave.add(
                            WidgetSlotItem(
                                appWidgetId = res.appWidgetId,
                                providerPackage = next.providerPackage,
                                providerClass = next.providerClass,
                                label = next.widgetLabel,
                                minWidthDp = next.minWidthDp,
                                minHeightDp = next.minHeightDp,
                            )
                        )
                        stepHolder[0]()
                    }
                }
                is WidgetBindResult.NeedsPermission -> {
                    activePendingBind = PendingWidgetBind(next, res.appWidgetId)
                    runCatching { bindPermissionLauncher.launch(res.intent) }.onFailure {
                        widgetHostManager.deleteWidgetId(res.appWidgetId)
                        activePendingBind = null
                        onShowMessage(bindFailedMsg)
                        stepHolder[0]()
                    }
                }
                WidgetBindResult.Failed -> {
                    onShowMessage(bindFailedMsg)
                    stepHolder[0]()
                }
            }
        }
    }

    if (showPicker) {
        val targetSlot = targetContainerId?.let { id -> containers.firstOrNull { it.id == id } }
        val newLayout = if (targetSlot == null && pendingTarget == WidgetPlacementTarget.TOP_LOOP) pendingNewLayout else null
        val targetLabel = when {
            pendingTarget == WidgetPlacementTarget.HOME_CANVAS -> stringResource(R.string.widgets_picker_home_canvas_sub)
            targetSlot != null -> layoutName(targetSlot.layout)
            newLayout != null -> stringResource(
                R.string.widgets_picker_new_container_sub,
                layoutName(newLayout),
                newLayout.maxItems,
            )
            else -> null
        }
        val maxSelectable = when {
            pendingTarget == WidgetPlacementTarget.HOME_CANVAS -> null
            targetSlot != null -> targetSlot.remainingCapacity.takeIf { it > 0 }
            newLayout != null -> newLayout.maxItems
            else -> null
        }
        val recentPkgs = remember(uiState.settings.recentPackages, containers, homeCanvasWidgets) {
            (
                containers.flatMap { c -> c.items.map { it.providerPackage } } +
                    homeCanvasWidgets.map { it.providerPackage } +
                    uiState.settings.recentPackages
                ).distinct()
        }

        KovaWidgetPickerPage(
            widgetHostManager = widgetHostManager,
            recentPackages = recentPkgs,
            targetContainerLabel = targetLabel,
            maxSelectable = maxSelectable,
            onBack = {
                targetContainerId = null
                pendingNewLayout = null
                pendingTarget = WidgetPlacementTarget.TOP_LOOP
                if (openPickerInitially && containers.isEmpty()) onBack() else showPicker = false
            },
            onConfirmSelection = { chosen ->
                bindQueue.clear()
                readyToSave.clear()
                activeTargetForBatch = targetContainerId
                activeLayoutForBatch = newLayout
                activePlacementForBatch = pendingTarget
                bindQueue.addAll(chosen)
                stepHolder[0]()
            },
            modifier = modifier,
        )
        return
    }

    // Drag-to-reorder state for top loop containers
    var localOrderIds by remember(containers.map { it.id }) {
        mutableStateOf(containers.map { it.id })
    }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragAccumPx by remember { mutableFloatStateOf(0f) }
    val swapThresholdPx = with(LocalDensity.current) { 78.dp.toPx() }

    val orderedContainers = remember(localOrderIds, containers) {
        val byId = containers.associateBy { it.id }
        localOrderIds.mapNotNull { byId[it] } + containers.filter { it.id !in localOrderIds.toSet() }
    }

    BackHandler { onBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("kova_widgets_manager_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp),
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("widgets_manager_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.widgets_manager_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.ink,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Section 1: Top Loop Order + compact top-right Add button
                item {
                    WidgetSectionHeader(
                        title = stringResource(R.string.widgets_section_loop),
                        addTestTag = "widgets_add_app_widget_button",
                        addContentDescription = stringResource(R.string.widgets_add_cta),
                        onAdd = {
                            targetContainerId = null
                            pendingNewLayout = null
                            pendingTarget = WidgetPlacementTarget.TOP_LOOP
                            showPicker = true
                        },
                    )
                }

                item {
                    FixedHeroWidgetCard()
                }

                if (orderedContainers.isNotEmpty()) {
                    itemsIndexed(orderedContainers, key = { _, item -> item.id }) { index, slot ->
                        val isDragging = draggingId == slot.id
                        WidgetContainerManagerCard(
                            slot = slot,
                            isDragging = isDragging,
                            dragTranslationY = if (isDragging) dragAccumPx else 0f,
                            onDragStart = {
                                draggingId = slot.id
                                dragAccumPx = 0f
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onDragDelta = { deltaY ->
                                dragAccumPx += deltaY
                                val currentIdx = localOrderIds.indexOf(slot.id)
                                if (currentIdx >= 0) {
                                    if (dragAccumPx > swapThresholdPx && currentIdx < localOrderIds.lastIndex) {
                                        val mutable = localOrderIds.toMutableList()
                                        val temp = mutable[currentIdx]
                                        mutable[currentIdx] = mutable[currentIdx + 1]
                                        mutable[currentIdx + 1] = temp
                                        localOrderIds = mutable
                                        dragAccumPx -= swapThresholdPx
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    } else if (dragAccumPx < -swapThresholdPx && currentIdx > 0) {
                                        val mutable = localOrderIds.toMutableList()
                                        val temp = mutable[currentIdx]
                                        mutable[currentIdx] = mutable[currentIdx - 1]
                                        mutable[currentIdx - 1] = temp
                                        localOrderIds = mutable
                                        dragAccumPx += swapThresholdPx
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            },
                            onDragEnd = {
                                draggingId = null
                                dragAccumPx = 0f
                                onReorderContainers(localOrderIds)
                            },
                            onToggleVisibility = { onToggleVisibility(slot.id) },
                            onOpenLayoutPicker = { layoutDialogContainerId = slot.id },
                            onDeleteContainer = { onRemoveContainer(slot.id) },
                            onRemoveItem = { itemId -> onRemoveWidgetItem(slot.id, itemId) },
                            onAddSubWidget = {
                                targetContainerId = slot.id
                                pendingTarget = WidgetPlacementTarget.TOP_LOOP
                                showPicker = true
                            },
                            orderNumber = index + 2,
                        )
                    }
                }

                // Section 2: Home Screen Widgets + compact top-right Add button
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    WidgetSectionHeader(
                        title = stringResource(R.string.widgets_section_home_canvas),
                        addTestTag = "widgets_add_home_canvas_button",
                        addContentDescription = stringResource(R.string.widgets_add_home_canvas_cta),
                        onAdd = {
                            targetContainerId = null
                            pendingNewLayout = null
                            pendingTarget = WidgetPlacementTarget.HOME_CANVAS
                            showPicker = true
                        },
                    )
                }

                homeCanvasWidgets.forEach { hw ->
                    item(key = "home_widget_${hw.id}") {
                        HomeCanvasWidgetManagerCard(
                            widget = hw,
                            onResizeOnHome = { onResizeHomeWidgetOnHome(hw.id) },
                            onResetDefaultSize = { onResetHomeWidgetSize(hw.id) },
                            onDelete = { onRemoveHomeWidget(hw.id) },
                        )
                    }
                }
            }
        }
    }

    // Container Layout Picker Dialog
    val layoutTarget = layoutDialogContainerId?.let { id -> containers.firstOrNull { it.id == id } }
    if (layoutTarget != null) {
        ContainerLayoutDialog(
            currentLayout = layoutTarget.layout,
            itemCount = layoutTarget.items.size,
            onSelect = { chosen ->
                onChangeLayout(layoutTarget.id, chosen)
                layoutDialogContainerId = null
            },
            onDismiss = { layoutDialogContainerId = null },
        )
    }
}

@Composable
private fun WidgetSectionHeader(
    title: String,
    addTestTag: String,
    addContentDescription: String,
    onAdd: () -> Unit,
) {
    val palette = KovaTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(
                letterSpacing = 0.6.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = palette.inkMuted,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onAdd)
                .padding(vertical = 8.dp)
                .testTag(addTestTag),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Surface(
                shape = CircleShape,
                color = palette.ink,
                contentColor = palette.canvas,
                tonalElevation = 0.dp,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = addContentDescription,
                        tint = palette.canvas,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(R.string.widgets_add_chip),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = palette.canvas,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyWidgetsManagerCard() {
    val palette = KovaTokens.palette
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.sheetSurface,
        shadowElevation = 2.dp,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.hairline, RoundedCornerShape(22.dp)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(palette.canvas)
                    .border(1.dp, palette.hairline.copy(alpha = 0.7f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Widgets,
                    contentDescription = null,
                    tint = palette.inkMuted,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.widgets_empty_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                color = palette.ink,
            )
            Text(
                text = stringResource(R.string.widgets_empty_body),
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun WidgetContainerManagerCard(
    slot: WidgetContainerSlot,
    orderNumber: Int,
    isDragging: Boolean,
    dragTranslationY: Float,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onToggleVisibility: () -> Unit,
    onOpenLayoutPicker: () -> Unit,
    onDeleteContainer: () -> Unit,
    onRemoveItem: (String) -> Unit,
    onAddSubWidget: () -> Unit,
) {
    val palette = KovaTokens.palette
    val cardColor by animateColorAsState(
        targetValue = palette.sheetSurface,
        label = "widgetCardBg",
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardColor,
        shadowElevation = if (isDragging) 8.dp else 2.dp,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer {
                translationY = dragTranslationY
                scaleX = if (isDragging) 1.02f else 1f
                scaleY = if (isDragging) 1.02f else 1f
            }
            .alpha(if (slot.isVisible) 1f else 0.62f)
            .border(
                width = if (isDragging) 1.5.dp else 1.dp,
                color = if (isDragging) palette.ink.copy(alpha = 0.6f) else palette.hairline,
                shape = RoundedCornerShape(22.dp),
            )
            .testTag("widget_container_card_${slot.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top bar: Drag Handle + Order/Layout Pill + Visibility Switch + Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .pointerInput(slot.id) {
                            detectDragGestures(
                                onDragStart = { onDragStart() },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragEnd() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onDragDelta(dragAmount.y)
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DragHandle,
                        contentDescription = stringResource(R.string.cd_reorder_widget),
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }

                // Editable Layout pill with clear chevron affordance
                Surface(
                    shape = CircleShape,
                    color = palette.canvas,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .border(1.dp, palette.hairline, CircleShape)
                        .clickable(onClick = onOpenLayoutPicker)
                        .testTag("widget_layout_button_${slot.id}"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GridView,
                            contentDescription = null,
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "#$orderNumber · ${layoutName(slot.layout)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = palette.ink,
                        )
                        Icon(
                            imageVector = Icons.Outlined.KeyboardArrowDown,
                            contentDescription = null,
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Switch(
                    checked = slot.isVisible,
                    onCheckedChange = { onToggleVisibility() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.canvas,
                        checkedTrackColor = palette.ink,
                        uncheckedThumbColor = palette.inkMuted,
                        uncheckedTrackColor = palette.canvas,
                        uncheckedBorderColor = palette.hairline,
                    ),
                    modifier = Modifier.testTag("widget_visibility_switch_${slot.id}"),
                )

                IconButton(
                    onClick = onDeleteContainer,
                    modifier = Modifier.testTag("widget_delete_container_${slot.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_widget_container),
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Inner 8dp gutter slot preview strip (each widget in its own distinct card)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (i in 0 until slot.layout.maxItems) {
                    val item = slot.items.getOrNull(i)
                    if (item != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.canvas,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, palette.hairline, RoundedCornerShape(14.dp)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onRemoveItem(item.id) },
                                    modifier = Modifier.testTag("widget_remove_item_${item.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.cd_remove_widget, item.label),
                                        tint = palette.inkMuted,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.canvas.copy(alpha = 0.55f),
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, palette.hairline.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                                .clickable(onClick = onAddSubWidget)
                                .testTag("widget_add_sub_${slot.id}_$i"),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = null,
                                    tint = palette.inkMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(R.string.widgets_slot_empty_add),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.inkMuted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContainerArchitectureCard(
    onCreateWithLayout: (WidgetContainerLayout) -> Unit,
) {
    val palette = KovaTokens.palette
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.sheetSurface,
        shadowElevation = 2.dp,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.hairline, RoundedCornerShape(22.dp)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LayoutWireframeTile(
                    layout = WidgetContainerLayout.SINGLE_HERO,
                    title = stringResource(R.string.widgets_layout_single),
                    ratio = stringResource(R.string.widgets_layout_single_ratio),
                    selected = false,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onCreateWithLayout(WidgetContainerLayout.SINGLE_HERO) }
                        .testTag("create_layout_single_hero"),
                )
                LayoutWireframeTile(
                    layout = WidgetContainerLayout.DUAL_SPLIT,
                    title = stringResource(R.string.widgets_layout_dual),
                    ratio = stringResource(R.string.widgets_layout_dual_ratio),
                    selected = false,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onCreateWithLayout(WidgetContainerLayout.DUAL_SPLIT) }
                        .testTag("create_layout_dual_split"),
                )
                LayoutWireframeTile(
                    layout = WidgetContainerLayout.TRIPLE_CLUSTER,
                    title = stringResource(R.string.widgets_layout_triple),
                    ratio = stringResource(R.string.widgets_layout_triple_ratio),
                    selected = false,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onCreateWithLayout(WidgetContainerLayout.TRIPLE_CLUSTER) }
                        .testTag("create_layout_triple_cluster"),
                )
            }
        }
    }
}

@Composable
private fun LayoutWireframeTile(
    layout: WidgetContainerLayout,
    title: String,
    ratio: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(palette.canvas)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) palette.ink else palette.hairline,
                shape = RoundedCornerShape(14.dp),
            )
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            repeat(layout.maxItems) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (selected) palette.ink.copy(alpha = 0.16f)
                            else palette.sheetSurface
                        )
                        .border(
                            1.dp,
                            if (selected) palette.ink.copy(alpha = 0.65f) else palette.hairline,
                            RoundedCornerShape(6.dp),
                        ),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = ratio,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = palette.inkMuted,
        )
    }
}

@Composable
private fun ContainerLayoutDialog(
    currentLayout: WidgetContainerLayout,
    itemCount: Int,
    onSelect: (WidgetContainerLayout) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = KovaTokens.palette
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.sheetSurface,
        title = {
            Text(
                text = stringResource(R.string.widgets_layout_dialog_title),
                color = palette.ink,
            )
        },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val options = listOf(
                    Triple(WidgetContainerLayout.SINGLE_HERO, R.string.widgets_layout_single, R.string.widgets_layout_single_ratio),
                    Triple(WidgetContainerLayout.DUAL_SPLIT, R.string.widgets_layout_dual, R.string.widgets_layout_dual_ratio),
                    Triple(WidgetContainerLayout.TRIPLE_CLUSTER, R.string.widgets_layout_triple, R.string.widgets_layout_triple_ratio),
                )
                options.forEach { (layout, titleRes, ratioRes) ->
                    LayoutWireframeTile(
                        layout = layout,
                        title = stringResource(titleRes),
                        ratio = stringResource(ratioRes),
                        selected = layout == currentLayout,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelect(layout) }
                            .testTag("layout_option_${layout.name.lowercase()}"),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.gestures_done),
                    color = palette.ink,
                )
            }
        },
    )
}

@Composable
private fun layoutName(layout: WidgetContainerLayout): String = when (layout) {
    WidgetContainerLayout.SINGLE_HERO -> stringResource(R.string.widgets_layout_single)
    WidgetContainerLayout.DUAL_SPLIT -> stringResource(R.string.widgets_layout_dual)
    WidgetContainerLayout.TRIPLE_CLUSTER -> stringResource(R.string.widgets_layout_triple)
}

@Composable
private fun FixedHeroWidgetCard() {
    val palette = KovaTokens.palette
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.sheetSurface,
        shadowElevation = 2.dp,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.hairline, RoundedCornerShape(22.dp))
            .testTag("widget_fixed_hero_card"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.canvas)
                    .border(1.dp, palette.hairline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = palette.ink,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "#1 · ${stringResource(R.string.widgets_fixed_hero_title)}",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = palette.ink,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = CircleShape,
                color = palette.canvas,
                tonalElevation = 0.dp,
                modifier = Modifier.border(1.dp, palette.hairline, CircleShape),
            ) {
                Text(
                    text = stringResource(R.string.widgets_fixed_hero_badge),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = palette.inkSecondary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeCanvasWidgetManagerCard(
    widget: HomeCanvasWidget,
    onResizeOnHome: () -> Unit,
    onResetDefaultSize: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = KovaTokens.palette
    val isDefaultSize = widget.widthDp == widget.defaultWidthDp && widget.heightDp == widget.defaultHeightDp

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.sheetSurface,
        shadowElevation = 2.dp,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.hairline, RoundedCornerShape(22.dp))
            .testTag("manager_home_widget_${widget.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = widget.label,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        if (isDefaultSize) R.string.widgets_size_default_badge else R.string.widgets_size_badge,
                        widget.widthDp,
                        widget.heightDp,
                    ),
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = palette.inkMuted,
                )
            }

            if (!isDefaultSize) {
                IconButton(
                    onClick = onResetDefaultSize,
                    modifier = Modifier.testTag("manager_home_widget_default_${widget.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = stringResource(R.string.cd_reset_widget_size, widget.label),
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            IconButton(
                onClick = onResizeOnHome,
                modifier = Modifier.testTag("manager_home_widget_resize_${widget.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.OpenInFull,
                    contentDescription = stringResource(R.string.cd_resize_widget, widget.label),
                    tint = palette.ink,
                    modifier = Modifier.size(18.dp),
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("manager_home_widget_delete_${widget.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_widget_container),
                    tint = palette.inkSecondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

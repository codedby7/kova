package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.KovaHomeUiState
import com.example.data.AppCategorizer
import com.example.data.CategoryNavStyle
import com.example.data.ContainerIconCatalog
import com.example.data.DockItem
import com.example.data.DockSlotType
import com.example.data.DrawerContainer
import com.example.data.DrawerViewMode
import com.example.data.InstalledApp
import com.example.data.KovaThemeCatalog
import com.example.ui.components.KovaAppGlyph
import com.example.ui.components.KovaDockItemIcon
import com.example.ui.theme.KovaTokens

private enum class DrawerManagerSubPage {
    MAIN,
    HIDDEN_APPS,
    CONTAINER_APPS,
    DOCK_PICKER,
}

@Composable
fun KovaAppDrawerSettingsScreen(
    uiState: KovaHomeUiState,
    onBack: () -> Unit,
    onSetDefaultViewMode: (DrawerViewMode) -> Unit,
    onSetCategoryNavStyle: (CategoryNavStyle) -> Unit,
    onReorderDockItems: (List<DockItem>) -> Unit,
    onToggleDockItem: (DockItem) -> Unit,
    onRemoveDockItem: (String) -> Unit,
    onResetHomeDock: () -> Unit,
    onReorderContainers: (List<String>) -> Unit,
    onUpdateContainerMeta: (containerId: String, newName: String, iconKey: String) -> Unit,
    onToggleContainerVisibility: (containerId: String) -> Unit,
    onCreateCustomContainer: (name: String, iconKey: String) -> Unit,
    onDeleteContainer: (containerId: String, isCustom: Boolean) -> Unit,
    onRestoreDefaultContainers: () -> Unit,
    onSetAppInContainer: (containerId: String, packageName: String, include: Boolean) -> Unit,
    onToggleHiddenApp: (packageName: String) -> Unit,
    onShowCategoryLabelsChange: (Boolean) -> Unit,
    onAutoGroupAppsChange: (Boolean) -> Unit,
    onShowFrequentRowChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette
    val haptics = LocalHapticFeedback.current
    val settings = uiState.settings

    var subPage by remember { mutableStateOf(DrawerManagerSubPage.MAIN) }
    var activeContainerForApps by remember { mutableStateOf<DrawerContainer?>(null) }
    var editingMetaContainer by remember { mutableStateOf<DrawerContainer?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showDefaultViewDialog by remember { mutableStateOf(false) }

    val managedContainers = remember(uiState.installedApps, settings) {
        AppCategorizer.buildManagedContainers(uiState.installedApps, settings)
    }

    // Drag-to-reorder state for Containers
    var localOrderIds by remember(managedContainers.map { it.id }) {
        mutableStateOf(managedContainers.map { it.id })
    }
    var draggingContainerId by remember { mutableStateOf<String?>(null) }
    var containerDragAccumPx by remember { mutableFloatStateOf(0f) }

    // Drag-to-reorder state for Home Dock
    var localDockItems by remember(settings.homeDockItems) {
        mutableStateOf(settings.homeDockItems)
    }
    var draggingDockId by remember { mutableStateOf<String?>(null) }
    var dockDragAccumPx by remember { mutableFloatStateOf(0f) }

    val rowSwapThresholdPx = with(LocalDensity.current) { 58.dp.toPx() }

    val orderedContainers = remember(localOrderIds, managedContainers) {
        val byId = managedContainers.associateBy { it.id }
        val sorted = localOrderIds.mapNotNull { byId[it] }
        val missing = managedContainers.filter { it.id !in localOrderIds.toSet() }
        sorted + missing
    }

    val activeTheme = remember(settings.activeThemeId) {
        KovaThemeCatalog.findById(settings.activeThemeId)
    }
    val appByPkg = remember(uiState.installedApps) {
        uiState.installedApps.associateBy { it.packageName }
    }

    val phoneCd = stringResource(R.string.cd_dock_phone)
    val messagesCd = stringResource(R.string.cd_dock_messages)
    val notesCd = stringResource(R.string.cd_dock_notes)
    val cameraCd = stringResource(R.string.cd_dock_camera)

    fun labelForDock(item: DockItem): String = when (item.builtInType) {
        DockSlotType.PHONE -> phoneCd
        DockSlotType.MESSAGES -> messagesCd
        DockSlotType.NOTES -> notesCd
        DockSlotType.CAMERA -> cameraCd
        null -> appByPkg[item.packageName]?.label ?: item.packageName.orEmpty()
    }

    BackHandler {
        if (subPage != DrawerManagerSubPage.MAIN) {
            subPage = DrawerManagerSubPage.MAIN
            activeContainerForApps = null
        } else {
            onBack()
        }
    }

    when (subPage) {
        DrawerManagerSubPage.HIDDEN_APPS -> {
            AppChecklistSubPage(
                title = stringResource(R.string.drawer_settings_hidden_page_title),
                subtitle = stringResource(R.string.drawer_settings_hidden_page_sub),
                apps = uiState.installedApps,
                checkedPackages = settings.hiddenAppPackages,
                onBack = { subPage = DrawerManagerSubPage.MAIN },
                onToggle = { pkg, _ -> onToggleHiddenApp(pkg) },
                modifier = modifier,
            )
            return
        }

        DrawerManagerSubPage.CONTAINER_APPS -> {
            val target = activeContainerForApps?.let { cur ->
                managedContainers.firstOrNull { it.id == cur.id } ?: cur
            }
            if (target != null) {
                val includedPkgs = remember(target.apps) {
                    target.apps.map { it.packageName }.toSet()
                }
                AppChecklistSubPage(
                    title = stringResource(R.string.drawer_settings_manage_apps_title, target.title),
                    subtitle = stringResource(R.string.drawer_settings_manage_apps_sub),
                    apps = uiState.installedApps,
                    checkedPackages = includedPkgs,
                    onBack = {
                        subPage = DrawerManagerSubPage.MAIN
                        activeContainerForApps = null
                    },
                    onToggle = { pkg, nowChecked ->
                        onSetAppInContainer(target.id, pkg, nowChecked)
                    },
                    modifier = modifier,
                )
                return
            } else {
                subPage = DrawerManagerSubPage.MAIN
            }
        }

        DrawerManagerSubPage.DOCK_PICKER -> {
            DockItemsChecklistSubPage(
                apps = uiState.installedApps,
                selectedItems = settings.homeDockItems,
                onBack = { subPage = DrawerManagerSubPage.MAIN },
                onToggleItem = onToggleDockItem,
                modifier = modifier,
            )
            return
        }

        DrawerManagerSubPage.MAIN -> Unit
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("kova_drawer_settings_screen"),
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
                    modifier = Modifier.testTag("drawer_settings_back_button"),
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
                    text = stringResource(R.string.drawer_settings_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.ink,
                    modifier = Modifier.padding(end = 16.dp),
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp),
            ) {
                // 1. Navigation View Mode
                item {
                    SectionBlock(title = stringResource(R.string.drawer_settings_section_view)) {
                        SegmentedOptionBar(
                            options = DrawerViewMode.entries.map { it to it.label },
                            selected = settings.defaultDrawerViewMode,
                            onSelect = { mode ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetDefaultViewMode(mode)
                            },
                            testTagPrefix = "view_mode_option",
                        )
                    }
                }

                // 2. Category Bar Style (Labeled vs Icon)
                item {
                    SectionBlock(
                        title = stringResource(R.string.drawer_settings_section_nav_style),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(palette.canvasHighlight)
                                .border(1.dp, palette.hairline.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            StyleTogglePill(
                                label = stringResource(R.string.drawer_settings_nav_labeled),
                                icon = Icons.Outlined.TextFields,
                                selected = settings.categoryNavStyle == CategoryNavStyle.LABELED,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSetCategoryNavStyle(CategoryNavStyle.LABELED)
                                },
                                testTag = "category_style_labeled",
                                modifier = Modifier.weight(1f),
                            )
                            StyleTogglePill(
                                label = stringResource(R.string.drawer_settings_nav_icon),
                                icon = Icons.Outlined.GridView,
                                selected = settings.categoryNavStyle == CategoryNavStyle.ICON,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSetCategoryNavStyle(CategoryNavStyle.ICON)
                                },
                                testTag = "category_style_icon",
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // 3. Unlimited Looping Home Dock Manager (no rigid slots!)
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DrawerSectionHeader(
                            title = stringResource(R.string.drawer_settings_section_dock).uppercase(),
                            showReset = settings.homeDockItems != DockItem.defaults,
                            resetTestTag = "restore_default_dock_button",
                            onReset = onResetHomeDock,
                            addTestTag = "add_dock_apps_button",
                            addContentDescription = stringResource(R.string.drawer_settings_dock_add_apps),
                            onAdd = { subPage = DrawerManagerSubPage.DOCK_PICKER },
                        )

                        if (localDockItems.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = palette.canvasHighlight,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, palette.hairline.copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
                            ) {
                                Text(
                                    text = stringResource(R.string.drawer_settings_dock_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.inkMuted,
                                    modifier = Modifier.padding(18.dp),
                                )
                            }
                        } else {
                            localDockItems.forEach { item ->
                                val isDragging = draggingDockId == item.id
                                val itemLabel = labelForDock(item)
                                val installedApp = item.packageName?.let { appByPkg[it] }
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = palette.canvasHighlight,
                                    tonalElevation = if (isDragging) 4.dp else 0.dp,
                                    shadowElevation = if (isDragging && !palette.isDark) 6.dp else 0.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .zIndex(if (isDragging) 10f else 0f)
                                        .graphicsLayer {
                                            if (isDragging) {
                                                translationY = dockDragAccumPx
                                                scaleX = 1.015f
                                                scaleY = 1.015f
                                            }
                                        }
                                        .border(
                                            width = if (isDragging) 1.4.dp else 1.dp,
                                            color = if (isDragging) palette.ink.copy(alpha = 0.5f) else palette.hairline.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(18.dp),
                                        )
                                        .pointerInput(item.id, localDockItems) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    draggingDockId = item.id
                                                    dockDragAccumPx = 0f
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    dockDragAccumPx += dragAmount.y
                                                    val curIdx = localDockItems.indexOfFirst { it.id == item.id }
                                                    if (curIdx >= 0) {
                                                        if (dockDragAccumPx > rowSwapThresholdPx && curIdx < localDockItems.lastIndex) {
                                                            val mut = localDockItems.toMutableList()
                                                            val moved = mut.removeAt(curIdx)
                                                            mut.add(curIdx + 1, moved)
                                                            localDockItems = mut
                                                            dockDragAccumPx -= rowSwapThresholdPx
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        } else if (dockDragAccumPx < -rowSwapThresholdPx && curIdx > 0) {
                                                            val mut = localDockItems.toMutableList()
                                                            val moved = mut.removeAt(curIdx)
                                                            mut.add(curIdx - 1, moved)
                                                            localDockItems = mut
                                                            dockDragAccumPx += rowSwapThresholdPx
                                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    }
                                                },
                                                onDragEnd = {
                                                    draggingDockId = null
                                                    dockDragAccumPx = 0f
                                                    onReorderDockItems(localDockItems)
                                                },
                                                onDragCancel = {
                                                    draggingDockId = null
                                                    dockDragAccumPx = 0f
                                                },
                                            )
                                        }
                                        .testTag("manage_dock_item_${item.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        KovaDockItemIcon(
                                            item = item,
                                            installedApp = installedApp,
                                            style = activeTheme.iconPack,
                                            palette = palette,
                                            containerSize = 34.dp,
                                            iconSize = 22.dp,
                                            strokeDp = 1.7.dp,
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = itemLabel,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                            color = palette.ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(
                                            onClick = { onRemoveDockItem(item.id) },
                                            modifier = Modifier.testTag("remove_dock_item_${item.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = stringResource(R.string.cd_remove_dock_item, itemLabel),
                                                tint = palette.inkMuted,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Full CRUD Containers (default AND custom!)
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DrawerSectionHeader(
                            title = stringResource(R.string.drawer_settings_section_containers).uppercase(),
                            showReset = settings.deletedCategories.isNotEmpty(),
                            resetTestTag = "restore_default_containers_button",
                            onReset = onRestoreDefaultContainers,
                            addTestTag = "create_custom_container_button",
                            addContentDescription = stringResource(R.string.drawer_settings_add_container),
                            onAdd = { showCreateDialog = true },
                        )

                        orderedContainers.forEach { container ->
                            val isDragging = draggingContainerId == container.id
                            val countText = when (container.apps.size) {
                                1 -> stringResource(R.string.drawer_settings_app_count_one)
                                else -> stringResource(R.string.drawer_settings_app_count_many, container.apps.size)
                            }
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = palette.canvasHighlight,
                                tonalElevation = if (isDragging) 4.dp else 0.dp,
                                shadowElevation = if (isDragging && !palette.isDark) 6.dp else 0.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isDragging) 10f else 0f)
                                    .graphicsLayer {
                                        if (isDragging) {
                                            translationY = containerDragAccumPx
                                            scaleX = 1.015f
                                            scaleY = 1.015f
                                        }
                                    }
                                    .alpha(if (container.isHidden) 0.56f else 1f)
                                    .border(
                                        width = if (isDragging) 1.4.dp else 1.dp,
                                        color = if (isDragging) palette.ink.copy(alpha = 0.5f) else palette.hairline.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(18.dp),
                                    )
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        activeContainerForApps = container
                                        subPage = DrawerManagerSubPage.CONTAINER_APPS
                                    }
                                    .pointerInput(container.id, localOrderIds) {
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                draggingContainerId = container.id
                                                containerDragAccumPx = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                containerDragAccumPx += dragAmount.y
                                                val curIdx = localOrderIds.indexOf(container.id)
                                                if (curIdx >= 0) {
                                                    if (containerDragAccumPx > rowSwapThresholdPx && curIdx < localOrderIds.lastIndex) {
                                                        val mut = localOrderIds.toMutableList()
                                                        val moved = mut.removeAt(curIdx)
                                                        mut.add(curIdx + 1, moved)
                                                        localOrderIds = mut
                                                        containerDragAccumPx -= rowSwapThresholdPx
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    } else if (containerDragAccumPx < -rowSwapThresholdPx && curIdx > 0) {
                                                        val mut = localOrderIds.toMutableList()
                                                        val moved = mut.removeAt(curIdx)
                                                        mut.add(curIdx - 1, moved)
                                                        localOrderIds = mut
                                                        containerDragAccumPx += rowSwapThresholdPx
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                draggingContainerId = null
                                                containerDragAccumPx = 0f
                                                onReorderContainers(localOrderIds)
                                            },
                                            onDragCancel = {
                                                draggingContainerId = null
                                                containerDragAccumPx = 0f
                                            },
                                        )
                                    }
                                    .testTag("container_row_${container.id}"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(CircleShape)
                                            .background(palette.canvas)
                                            .border(1.dp, palette.hairline.copy(alpha = 0.5f), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = ContainerIconCatalog.iconForKey(container.iconKey),
                                            contentDescription = null,
                                            tint = palette.ink,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = container.title,
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                                color = palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (container.isCustom) {
                                                Text(
                                                    text = stringResource(R.string.drawer_settings_custom_badge),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.inkMuted,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(palette.canvas)
                                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = countText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.inkMuted,
                                        )
                                    }

                                    IconButton(
                                        onClick = { editingMetaContainer = container },
                                        modifier = Modifier.testTag("edit_container_${container.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = stringResource(R.string.cd_edit_container, container.title),
                                            tint = palette.inkSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }

                                    IconButton(
                                        onClick = { onToggleContainerVisibility(container.id) },
                                        modifier = Modifier.testTag("toggle_container_${container.id}"),
                                    ) {
                                        Icon(
                                            imageVector = if (container.isHidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                            contentDescription = stringResource(R.string.cd_toggle_container_visibility, container.title),
                                            tint = if (container.isHidden) palette.inkMuted else palette.inkSecondary,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. App Visibility & Privacy
                item {
                    val hiddenCount = settings.hiddenAppPackages.size
                    val hiddenSub = when (hiddenCount) {
                        0 -> stringResource(R.string.drawer_settings_hidden_apps_sub_zero)
                        1 -> stringResource(R.string.drawer_settings_hidden_apps_sub_one)
                        else -> stringResource(R.string.drawer_settings_hidden_apps_sub_many, hiddenCount)
                    }
                    SectionBlock(title = stringResource(R.string.drawer_settings_section_privacy)) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = palette.canvasHighlight,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, palette.hairline.copy(alpha = 0.6f), RoundedCornerShape(22.dp)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { subPage = DrawerManagerSubPage.HIDDEN_APPS }
                                        .padding(vertical = 10.dp)
                                        .testTag("manage_hidden_apps_row"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(R.string.drawer_settings_hidden_apps_title),
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = palette.ink,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (hiddenCount == 0) {
                                                stringResource(R.string.drawer_settings_manage)
                                            } else {
                                                hiddenCount.toString()
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.inkSecondary,
                                        )
                                        Icon(
                                            imageVector = Icons.Outlined.ChevronRight,
                                            contentDescription = null,
                                            tint = palette.inkMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                HorizontalDivider(color = palette.hairline.copy(alpha = 0.45f))
                                DrawerSettingsSwitchRow(
                                    title = stringResource(R.string.settings_show_category_labels),
                                    checked = settings.showCategoryLabels,
                                    onCheckedChange = onShowCategoryLabelsChange,
                                )
                                HorizontalDivider(color = palette.hairline.copy(alpha = 0.45f))
                                DrawerSettingsSwitchRow(
                                    title = stringResource(R.string.drawer_settings_auto_group_new),
                                    checked = settings.autoGroupApps,
                                    onCheckedChange = onAutoGroupAppsChange,
                                )
                            }
                        }
                    }
                }

                // 6. Drawer Behavior
                item {
                    SectionBlock(title = stringResource(R.string.drawer_settings_section_behavior)) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = palette.canvasHighlight,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, palette.hairline.copy(alpha = 0.6f), RoundedCornerShape(22.dp)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showDefaultViewDialog = true }
                                        .padding(vertical = 12.dp)
                                        .testTag("default_swipe_view_row"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(R.string.drawer_settings_default_view),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.ink,
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = settings.defaultDrawerViewMode.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.inkSecondary,
                                        )
                                        Icon(
                                            imageVector = Icons.Outlined.ChevronRight,
                                            contentDescription = null,
                                            tint = palette.inkMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                HorizontalDivider(color = palette.hairline.copy(alpha = 0.45f))
                                DrawerSettingsSwitchRow(
                                    title = stringResource(R.string.drawer_settings_show_frequent),
                                    checked = settings.showFrequentRow,
                                    onCheckedChange = onShowFrequentRowChange,
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    // Edit Container Dialog (works for BOTH default AND custom containers: rename + icon + delete)
    editingMetaContainer?.let { target ->
        ContainerEditorDialog(
            title = stringResource(R.string.drawer_settings_edit_container_title),
            initialName = target.title,
            initialIconKey = target.iconKey,
            confirmLabel = stringResource(R.string.drawer_settings_save),
            showDelete = true,
            onDismiss = { editingMetaContainer = null },
            onDelete = {
                onDeleteContainer(target.id, target.isCustom)
                editingMetaContainer = null
            },
            onConfirm = { newName, iconKey ->
                onUpdateContainerMeta(target.id, newName, iconKey)
                editingMetaContainer = null
            },
        )
    }

    // Create Custom Container Dialog (name + icon)
    if (showCreateDialog) {
        ContainerEditorDialog(
            title = stringResource(R.string.drawer_settings_new_container_title),
            initialName = "",
            initialIconKey = "folder",
            confirmLabel = stringResource(R.string.drawer_settings_create),
            showDelete = false,
            onDismiss = { showCreateDialog = false },
            onDelete = {},
            onConfirm = { newName, iconKey ->
                if (newName.trim().isNotEmpty()) {
                    onCreateCustomContainer(newName.trim(), iconKey)
                    showCreateDialog = false
                }
            },
        )
    }

    // Default View Picker Dialog
    if (showDefaultViewDialog) {
        AlertDialog(
            onDismissRequest = { showDefaultViewDialog = false },
            title = { Text(stringResource(R.string.drawer_settings_default_view)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DrawerViewMode.entries.forEach { mode ->
                        val isSelected = mode == settings.defaultDrawerViewMode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) palette.canvas else palette.canvasHighlight.copy(alpha = 0f))
                                .clickable {
                                    onSetDefaultViewMode(mode)
                                    showDefaultViewDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                                color = palette.ink,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDefaultViewDialog = false }) {
                    Text(stringResource(R.string.drawer_settings_cancel))
                }
            },
        )
    }
}

@Composable
private fun DrawerSectionHeader(
    title: String,
    showReset: Boolean,
    resetTestTag: String,
    onReset: () -> Unit,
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
        if (showReset) {
            TextButton(
                onClick = onReset,
                modifier = Modifier.testTag(resetTestTag),
            ) {
                Icon(
                    imageVector = Icons.Outlined.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.drawer_settings_reset),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContainerEditorDialog(
    title: String,
    initialName: String,
    initialIconKey: String,
    confirmLabel: String,
    showDelete: Boolean,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onConfirm: (name: String, iconKey: String) -> Unit,
) {
    val palette = KovaTokens.palette
    var name by remember(initialName) { mutableStateOf(initialName) }
    var selectedIconKey by remember(initialIconKey) { mutableStateOf(initialIconKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.drawer_settings_container_name_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.drawer_settings_choose_icon).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.inkMuted,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ContainerIconCatalog.all.forEach { option ->
                            val isSelected = option.key == selectedIconKey
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) palette.ink else palette.canvas)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) palette.ink else palette.hairline.copy(alpha = 0.65f),
                                        shape = CircleShape,
                                    )
                                    .clickable { selectedIconKey = option.key }
                                    .testTag("icon_pick_${option.key}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = option.label,
                                    tint = if (isSelected) palette.canvasHighlight else palette.ink,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            Row {
                if (showDelete) {
                    TextButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(stringResource(R.string.drawer_settings_delete))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.drawer_settings_cancel))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name, selectedIconKey) }) {
                Text(confirmLabel)
            }
        },
    )
}

@Composable
private fun SectionBlock(
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit,
) {
    val palette = KovaTokens.palette
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = palette.inkMuted,
            modifier = Modifier.padding(start = 4.dp, bottom = if (subtitle != null) 2.dp else 8.dp),
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
            )
        }
        content()
    }
}

@Composable
private fun <T> SegmentedOptionBar(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    testTagPrefix: String,
) {
    val palette = KovaTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.canvasHighlight)
            .border(1.dp, palette.hairline.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) palette.canvas else palette.canvas.copy(alpha = 0f),
                label = "segBg",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .then(
                        if (isSelected) {
                            Modifier.border(1.dp, palette.hairline.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        } else Modifier
                    )
                    .clickable { onSelect(value) }
                    .testTag("${testTagPrefix}_${value.toString().lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 13.sp,
                    ),
                    color = if (isSelected) palette.ink else palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StyleTogglePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette
    val bg by animateColorAsState(
        targetValue = if (selected) palette.canvas else palette.canvas.copy(alpha = 0f),
        label = "stylePillBg",
    )
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .then(
                if (selected) {
                    Modifier.border(1.dp, palette.hairline.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                } else Modifier
            )
            .clickable(onClick = onClick)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) palette.ink else palette.inkMuted,
            modifier = Modifier.size(17.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 13.sp,
            ),
            color = if (selected) palette.ink else palette.inkMuted,
        )
    }
}

@Composable
private fun DashedActionButton(
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = KovaTokens.palette
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRoundRect(
                color = palette.inkMuted.copy(alpha = 0.45f),
                cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                style = Stroke(
                    width = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                ),
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = palette.inkSecondary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = palette.inkSecondary,
            )
        }
    }
}

@Composable
private fun DrawerSettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = KovaTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.ink,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.canvasHighlight,
                checkedTrackColor = palette.ink,
            ),
        )
    }
}

@Composable
private fun DockItemsChecklistSubPage(
    apps: List<InstalledApp>,
    selectedItems: List<DockItem>,
    onBack: () -> Unit,
    onToggleItem: (DockItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette
    var filter by remember { mutableStateOf("") }
    val selectedIds = remember(selectedItems) { selectedItems.map { it.id }.toSet() }

    val builtInOptions = listOf(
        DockItem.builtIn(DockSlotType.PHONE) to stringResource(R.string.cd_dock_phone),
        DockItem.builtIn(DockSlotType.MESSAGES) to stringResource(R.string.cd_dock_messages),
        DockItem.builtIn(DockSlotType.NOTES) to stringResource(R.string.cd_dock_notes),
        DockItem.builtIn(DockSlotType.CAMERA) to stringResource(R.string.cd_dock_camera),
    )

    val filteredApps = remember(apps, filter) {
        val q = filter.trim().lowercase()
        val sorted = apps.sortedBy { it.label.lowercase() }
        if (q.isEmpty()) sorted
        else sorted.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp),
        ) {
            SubPageHeader(
                title = stringResource(R.string.drawer_settings_dock_picker_page_title),
                subtitle = stringResource(R.string.drawer_settings_dock_picker_page_sub),
                onBack = onBack,
            )

            SubPageSearchField(
                value = filter,
                placeholder = stringResource(R.string.drawer_settings_filter_apps),
                onValueChange = { filter = it },
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (filter.isBlank()) {
                    item {
                        Text(
                            text = stringResource(R.string.drawer_settings_dock_builtin_label).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkMuted,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 2.dp),
                        )
                    }
                    itemsIndexed(builtInOptions, key = { _, pair -> pair.first.id }) { _, (item, label) ->
                        val checked = item.id in selectedIds
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.canvasHighlight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, palette.hairline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                .clickable { onToggleItem(item) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                KovaDockItemIcon(
                                    item = item,
                                    installedApp = null,
                                    style = com.example.data.IconPackStyle.OUTLINE,
                                    palette = palette,
                                    containerSize = 30.dp,
                                    iconSize = 22.dp,
                                    strokeDp = 1.7.dp,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.ink,
                                    modifier = Modifier.weight(1f),
                                )
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { onToggleItem(item) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = palette.ink,
                                        checkmarkColor = palette.canvasHighlight,
                                    ),
                                )
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(6.dp)) }
                }

                itemsIndexed(filteredApps, key = { _, app -> app.packageName }) { _, app ->
                    val dockItem = DockItem.app(app.packageName)
                    val checked = dockItem.id in selectedIds
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.canvasHighlight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, palette.hairline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .clickable { onToggleItem(dockItem) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KovaAppGlyph(
                                app = app,
                                tint = palette.ink.copy(alpha = 0.86f),
                                hairline = palette.hairline,
                                size = 26.dp,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = app.category.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted,
                                )
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleItem(dockItem) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = palette.ink,
                                    checkmarkColor = palette.canvasHighlight,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppChecklistSubPage(
    title: String,
    subtitle: String,
    apps: List<InstalledApp>,
    checkedPackages: Set<String>,
    onBack: () -> Unit,
    onToggle: (packageName: String, include: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette
    var filter by remember { mutableStateOf("") }

    val filteredApps = remember(apps, filter) {
        val q = filter.trim().lowercase()
        val sorted = apps.sortedBy { it.label.lowercase() }
        if (q.isEmpty()) sorted
        else sorted.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp),
        ) {
            SubPageHeader(
                title = title,
                subtitle = subtitle,
                onBack = onBack,
            )

            SubPageSearchField(
                value = filter,
                placeholder = stringResource(R.string.drawer_settings_filter_apps),
                onValueChange = { filter = it },
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(filteredApps, key = { _, app -> app.packageName }) { _, app ->
                    val checked = app.packageName in checkedPackages
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.canvasHighlight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.dp, palette.hairline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .clickable { onToggle(app.packageName, !checked) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KovaAppGlyph(
                                app = app,
                                tint = palette.ink.copy(alpha = 0.86f),
                                hairline = palette.hairline,
                                size = 26.dp,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = app.category.displayName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted,
                                )
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { nowChecked -> onToggle(app.packageName, nowChecked) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = palette.ink,
                                    checkmarkColor = palette.canvasHighlight,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubPageHeader(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
) {
    val palette = KovaTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = palette.ink,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(modifier = Modifier.padding(top = 8.dp, end = 16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = palette.ink,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted,
            )
        }
    }
}

@Composable
private fun SubPageSearchField(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit,
) {
    val palette = KovaTokens.palette
    Surface(
        shape = CircleShape,
        color = palette.sheetSurface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .height(48.dp)
            .border(1.dp, palette.hairline.copy(alpha = 0.55f), CircleShape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = palette.inkSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.ink),
                    cursorBrush = SolidColor(palette.ink),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_clear),
                        tint = palette.inkSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

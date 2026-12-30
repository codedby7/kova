package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.KovaHomeUiState
import com.example.data.DrawTemplateMatcher
import com.example.data.GestureStrokeRecognizer
import com.example.data.InstalledApp
import com.example.data.RecognizedDrawGesture
import com.example.data.KovaGestureAction
import com.example.data.KovaGestureCatalog
import com.example.data.KovaGestureSlot
import com.example.ui.components.KovaAppGlyph
import com.example.ui.theme.KovaTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KovaGesturesScreen(
    uiState: KovaHomeUiState,
    onBack: () -> Unit,
    onAssignAction: (KovaGestureSlot, KovaGestureAction) -> Unit,
    onSelectDrawShortcutApp: (String) -> Unit,
    onAddDrawShortcut: (String, List<Offset>) -> Unit,
    onRemoveDrawShortcut: (String) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onConflictDetectionChange: (Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette
    val settings = uiState.settings
    val appByPkg = remember(uiState.installedApps) { uiState.installedApps.associateBy { it.packageName } }
    val shortcutApp = appByPkg[settings.drawGestureAppPackage]

    var editingSlot by remember { mutableStateOf<KovaGestureSlot?>(null) }
    var showAppPicker by remember { mutableStateOf(false) }
    var showDrawPractice by remember { mutableStateOf(false) }
    var showDrawAppPicker by remember { mutableStateOf(false) }
    val recordedPoints = remember { mutableStateListOf<Offset>() }

    BackHandler { onBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("kova_gestures_screen"),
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
                    modifier = Modifier.testTag("gestures_back_button"),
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
                    text = stringResource(R.string.gestures_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.ink,
                    modifier = Modifier.weight(1f),
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Section: Home Screen Gestures
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GestureSectionHeader(stringResource(R.string.gestures_section_home))
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = palette.canvasHighlight,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, palette.hairline.copy(alpha = 0.6f), RoundedCornerShape(22.dp)),
                        ) {
                            Column {
                                KovaGestureSlot.entries.forEachIndexed { index, slot ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            color = palette.hairline.copy(alpha = 0.5f),
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                        )
                                    }
                                    val assigned = KovaGestureCatalog.resolveAction(
                                        settings.gestureAssignments,
                                        slot,
                                    )
                                    val pillText = if (
                                        slot == KovaGestureSlot.DRAW_CIRCLE_M &&
                                        assigned == KovaGestureAction.QUICK_SHORTCUT &&
                                        shortcutApp != null
                                    ) {
                                        shortcutApp.label
                                    } else {
                                        actionShortLabel(assigned)
                                    }
                                    GestureAssignmentRow(
                                        slot = slot,
                                        pillLabel = pillText,
                                        onClick = { editingSlot = slot },
                                    )
                                }
                            }
                        }
                    }
                }

                // Draw Circle / 'M' Quick Shortcut & Practice Pad card
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = palette.canvasHighlight,
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, palette.hairline.copy(alpha = 0.6f), RoundedCornerShape(20.dp)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.gestures_pick_shortcut_app),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = palette.ink,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = shortcutApp?.label ?: stringResource(R.string.gestures_pick_app_none),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkMuted,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { showAppPicker = true },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("gestures_pick_app_button"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.gestures_pick_app_cta),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.ink,
                                    )
                                }
                            }
                            HorizontalDivider(color = palette.hairline.copy(alpha = 0.45f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { showDrawPractice = true }
                                    .padding(vertical = 6.dp)
                                    .testTag("gestures_try_draw_row"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(palette.canvas)
                                            .border(1.dp, palette.hairline.copy(alpha = 0.6f), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Gesture,
                                            contentDescription = null,
                                            tint = palette.ink,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(R.string.gestures_try_draw_title),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = palette.ink,
                                    )
                                }
                            }
                        }
                    }
                }

                // Section: Draw a shape to open an app (custom templates)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GestureSectionHeader(stringResource(R.string.gestures_draw_section))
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
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.gestures_draw_sub),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary,
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(palette.canvas)
                                        .border(1.dp, palette.hairline.copy(alpha = 0.75f), RoundedCornerShape(16.dp))
                                        .pointerInput(Unit) {
                                            detectDragGestures(
                                                onDragStart = { start ->
                                                    recordedPoints.clear()
                                                    recordedPoints.add(start)
                                                },
                                                onDrag = { change, _ ->
                                                    change.consume()
                                                    recordedPoints.add(change.position)
                                                },
                                                onDragCancel = { recordedPoints.clear() },
                                            )
                                        }
                                        .testTag("draw_shortcut_pad"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (recordedPoints.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.gestures_draw_hint),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = palette.inkMuted.copy(alpha = 0.7f),
                                        )
                                    }
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        if (recordedPoints.size > 1) {
                                            val path = Path().apply {
                                                moveTo(recordedPoints.first().x, recordedPoints.first().y)
                                                for (i in 1 until recordedPoints.size) {
                                                    lineTo(recordedPoints[i].x, recordedPoints[i].y)
                                                }
                                            }
                                            drawPath(
                                                path = path,
                                                color = palette.ink,
                                                style = Stroke(
                                                    width = 6.dp.toPx(),
                                                    cap = StrokeCap.Round,
                                                    join = StrokeJoin.Round,
                                                ),
                                            )
                                        }
                                    }
                                }
                                val canSaveDrawing =
                                    DrawTemplateMatcher.normalizeToTemplate(recordedPoints.toList()) != null
                                Button(
                                    onClick = { showDrawAppPicker = true },
                                    enabled = canSaveDrawing,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.ink,
                                        contentColor = palette.canvasHighlight,
                                    ),
                                    modifier = Modifier
                                        .align(Alignment.CenterHorizontally)
                                        .testTag("draw_shortcut_choose_app_button"),
                                ) {
                                    Text(stringResource(R.string.gestures_draw_choose_app))
                                }
                                if (settings.drawShortcuts.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.gestures_draw_empty),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkMuted,
                                    )
                                } else {
                                    settings.drawShortcuts.forEach { shortcut ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("draw_shortcut_${shortcut.id}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            DrawTemplatePreview(
                                                template = shortcut.template,
                                                color = palette.ink,
                                                modifier = Modifier.size(36.dp),
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = appByPkg[shortcut.packageName]?.label
                                                    ?: shortcut.packageName,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.Medium,
                                                ),
                                                color = palette.ink,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            IconButton(
                                                onClick = { onRemoveDrawShortcut(shortcut.id) },
                                                modifier = Modifier.testTag("draw_shortcut_delete_${shortcut.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = stringResource(R.string.cd_delete_draw_shortcut),
                                                    tint = palette.inkMuted,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Section: Gesture Settings & Feedback
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GestureSectionHeader(stringResource(R.string.gestures_section_settings))
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = palette.canvasHighlight,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, palette.hairline.copy(alpha = 0.6f), RoundedCornerShape(22.dp)),
                        ) {
                            Column {
                                GestureToggleRow(
                                    title = stringResource(R.string.gestures_haptics_title),
                                    checked = settings.hapticFeedbackOnGesture,
                                    onCheckedChange = onHapticsChange,
                                    testTag = "gestures_haptics_switch",
                                )
                                HorizontalDivider(
                                    color = palette.hairline.copy(alpha = 0.5f),
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                                GestureToggleRow(
                                    title = stringResource(R.string.gestures_conflict_title),
                                    checked = settings.gestureConflictDetection,
                                    onCheckedChange = onConflictDetectionChange,
                                    testTag = "gestures_conflict_switch",
                                )
                                HorizontalDivider(
                                    color = palette.hairline.copy(alpha = 0.5f),
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = onOpenAccessibilitySettings)
                                        .padding(horizontal = 16.dp, vertical = 14.dp)
                                        .testTag("gestures_accessibility_row"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Shield,
                                            contentDescription = null,
                                            tint = if (uiState.accessibilityEnabled) palette.ink else palette.inkMuted,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = stringResource(R.string.gestures_accessibility_title),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = palette.ink,
                                        )
                                    }
                                    if (!uiState.accessibilityEnabled) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = CircleShape,
                                            color = palette.ink,
                                        ) {
                                            Text(
                                                text = stringResource(R.string.gestures_accessibility_enable),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.canvasHighlight,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = stringResource(R.string.gestures_accessibility_active),
                                            tint = palette.ink,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }

    val activeSlot = editingSlot
    if (activeSlot != null) {
        val currentAction = KovaGestureCatalog.resolveAction(settings.gestureAssignments, activeSlot)
        GestureActionPickerDialog(
            slot = activeSlot,
            currentAction = currentAction,
            accessibilityEnabled = uiState.accessibilityEnabled,
            onSelectAction = { action ->
                onAssignAction(activeSlot, action)
                editingSlot = null
                if (activeSlot == KovaGestureSlot.DRAW_CIRCLE_M &&
                    action == KovaGestureAction.QUICK_SHORTCUT &&
                    settings.drawGestureAppPackage.isBlank()
                ) {
                    showAppPicker = true
                }
            },
            onDismiss = { editingSlot = null },
        )
    }

    if (showAppPicker) {
        GestureShortcutAppPickerDialog(
            apps = uiState.installedApps,
            selectedPackage = settings.drawGestureAppPackage,
            onSelect = { pkg ->
                onSelectDrawShortcutApp(pkg)
                showAppPicker = false
            },
            onDismiss = { showAppPicker = false },
        )
    }

    if (showDrawPractice) {
        DrawGesturePracticeDialog(
            onDismiss = { showDrawPractice = false },
        )
    }

    if (showDrawAppPicker) {
        GestureShortcutAppPickerDialog(
            apps = uiState.installedApps,
            selectedPackage = "",
            onSelect = { pkg ->
                onAddDrawShortcut(pkg, recordedPoints.toList())
                recordedPoints.clear()
                showDrawAppPicker = false
            },
            onDismiss = { showDrawAppPicker = false },
        )
    }
}

@Composable
private fun DrawTemplatePreview(
    template: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val points = remember(template) { DrawTemplateMatcher.parse(template) }
    Canvas(modifier = modifier) {
        if (points.size > 1) {
            val path = Path().apply {
                moveTo(size.width * (0.1f + 0.8f * points.first().x), size.height * (0.1f + 0.8f * points.first().y))
                for (i in 1 until points.size) {
                    lineTo(
                        size.width * (0.1f + 0.8f * points[i].x),
                        size.height * (0.1f + 0.8f * points[i].y),
                    )
                }
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

@Composable
private fun GestureSectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.1.sp,
        ),
        color = KovaTokens.palette.inkMuted,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun GestureAssignmentRow(
    slot: KovaGestureSlot,
    pillLabel: String,
    onClick: () -> Unit,
) {
    val palette = KovaTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .testTag("gesture_row_${slot.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = slotIcon(slot),
            contentDescription = null,
            tint = palette.inkSecondary,
            modifier = Modifier.size(21.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = slotTitle(slot),
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = CircleShape,
            color = palette.canvas,
            modifier = Modifier.border(1.dp, palette.hairline.copy(alpha = 0.7f), CircleShape),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            ) {
                Text(
                    text = pillLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 98.dp),
                )
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = palette.inkMuted,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@Composable
private fun GestureToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val palette = KovaTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            ),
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
                uncheckedThumbColor = palette.inkMuted,
                uncheckedTrackColor = palette.canvas,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun GestureActionPickerDialog(
    slot: KovaGestureSlot,
    currentAction: KovaGestureAction,
    accessibilityEnabled: Boolean,
    onSelectAction: (KovaGestureAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = KovaTokens.palette
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = palette.sheetSurface,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(horizontal = 20.dp)
                .border(1.dp, palette.hairline.copy(alpha = 0.7f), RoundedCornerShape(26.dp))
                .testTag("gesture_action_picker_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 20.dp),
            ) {
                Text(
                    text = slotTitle(slot),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = palette.ink,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.gestures_picker_title),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    KovaGestureAction.entries.forEach { action ->
                        val isSelected = action == currentAction
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) palette.canvas else palette.sheetSurface)
                                .clickable { onSelectAction(action) }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                .testTag("gesture_action_option_${action.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = actionIcon(action),
                                contentDescription = null,
                                tint = if (isSelected) palette.ink else palette.inkSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = actionPoolLabel(action),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = palette.ink,
                                )
                                if (action.requiresAccessibility && !accessibilityEnabled) {
                                    Text(
                                        text = stringResource(R.string.gestures_accessibility_needed),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.inkMuted,
                                    )
                                }
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = palette.ink,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.gestures_done), color = palette.ink)
                    }
                }
            }
        }
    }
}

@Composable
private fun GestureShortcutAppPickerDialog(
    apps: List<InstalledApp>,
    selectedPackage: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = KovaTokens.palette
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps else apps.filter { it.label.lowercase().contains(q) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = palette.sheetSurface,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp)
                .heightIn(max = 560.dp)
                .padding(horizontal = 20.dp)
                .border(1.dp, palette.hairline.copy(alpha = 0.7f), RoundedCornerShape(26.dp))
                .testTag("gesture_app_picker_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.gestures_pick_shortcut_app),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.ink,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = palette.ink,
                        )
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.wellbeing_all_apps_search)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.cd_search_icon),
                            tint = palette.inkMuted,
                        )
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.ink,
                        unfocusedBorderColor = palette.hairline,
                        focusedContainerColor = palette.canvasHighlight,
                        unfocusedContainerColor = palette.canvasHighlight,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val isSelected = app.packageName == selectedPackage
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) palette.canvas else palette.sheetSurface)
                                .clickable { onSelect(app.packageName) }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            KovaAppGlyph(
                                app = app,
                                tint = palette.ink,
                                hairline = palette.hairline,
                                size = 34.dp,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.ink,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = palette.ink,
                                    modifier = Modifier.size(18.dp),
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
private fun DrawGesturePracticeDialog(
    onDismiss: () -> Unit,
) {
    val palette = KovaTokens.palette
    val density = LocalDensity.current.density
    val points = remember { mutableStateListOf<Offset>() }
    var lastResult by remember { mutableStateOf<RecognizedDrawGesture?>(null) }
    var attempted by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.sheetSurface,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(horizontal = 20.dp)
                .border(1.dp, palette.hairline.copy(alpha = 0.7f), RoundedCornerShape(28.dp))
                .testTag("gesture_draw_practice_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
            ) {
                Text(
                    text = stringResource(R.string.gestures_try_draw_title),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.ink,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.gestures_try_draw_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(palette.canvas)
                        .border(1.dp, palette.hairline.copy(alpha = 0.75f), RoundedCornerShape(20.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    points.clear()
                                    points.add(start)
                                    attempted = false
                                    lastResult = null
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    points.add(change.position)
                                },
                                onDragEnd = {
                                    lastResult = GestureStrokeRecognizer.classify(points.toList(), density)
                                    attempted = true
                                },
                                onDragCancel = {
                                    points.clear()
                                },
                            )
                        }
                        .testTag("gesture_practice_canvas"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (points.isEmpty()) {
                        Text(
                            text = stringResource(R.string.gestures_try_draw_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted.copy(alpha = 0.7f),
                        )
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (points.size > 1) {
                            val path = Path().apply {
                                moveTo(points.first().x, points.first().y)
                                for (i in 1 until points.size) {
                                    lineTo(points[i].x, points[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = palette.ink,
                                style = Stroke(
                                    width = 6.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                ),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                val feedback = when {
                    !attempted -> ""
                    lastResult == RecognizedDrawGesture.CIRCLE -> stringResource(R.string.gestures_try_draw_circle)
                    lastResult == RecognizedDrawGesture.LETTER_M -> stringResource(R.string.gestures_try_draw_m)
                    lastResult == RecognizedDrawGesture.LETTER_V -> stringResource(R.string.gestures_try_draw_v)
                    else -> stringResource(R.string.gestures_try_draw_retry)
                }
                Text(
                    text = feedback,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = if (lastResult != null) palette.ink else palette.inkMuted,
                    modifier = Modifier.height(20.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Button(
                        onClick = onDismiss,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.ink,
                            contentColor = palette.canvasHighlight,
                        ),
                    ) {
                        Text(stringResource(R.string.gestures_done))
                    }
                }
            }
        }
    }
}

private val ACTION_POOL_ORDER = listOf(
    KovaGestureAction.SLEEP_SCREEN,
    KovaGestureAction.GOOGLE_SEARCH,
    KovaGestureAction.NOTIFICATION_WINDOW,
    KovaGestureAction.CONTROL_CENTER,
    KovaGestureAction.QUICK_SHORTCUT,
    KovaGestureAction.HIDDEN_VAULT,
    KovaGestureAction.DIGITAL_WELLBEING,
    KovaGestureAction.LAUNCHER_SETTINGS,
    KovaGestureAction.FOCUS_MODE,
)

private fun slotIcon(slot: KovaGestureSlot): ImageVector = when (slot) {
    KovaGestureSlot.DOUBLE_TAP_EMPTY -> Icons.Outlined.TouchApp
    KovaGestureSlot.SWIPE_DOWN_ANYWHERE -> Icons.Outlined.ArrowDownward
    KovaGestureSlot.SWIPE_DOWN_TOP_RIGHT -> Icons.Outlined.ArrowDownward
    KovaGestureSlot.SWIPE_UP_DOCK -> Icons.Outlined.ArrowUpward
    KovaGestureSlot.DRAW_CIRCLE_M -> Icons.Outlined.Gesture
    KovaGestureSlot.TWO_FINGER_SWIPE_UP -> Icons.Outlined.PanTool
    KovaGestureSlot.SWIPE_LEFT_HOME -> Icons.AutoMirrored.Outlined.ArrowBack
    KovaGestureSlot.SWIPE_RIGHT_HOME -> Icons.AutoMirrored.Outlined.ArrowForward
    KovaGestureSlot.LONG_PRESS_EMPTY -> Icons.Outlined.Settings
}

@Composable
private fun slotTitle(slot: KovaGestureSlot): String = stringResource(
    when (slot) {
        KovaGestureSlot.DOUBLE_TAP_EMPTY -> R.string.gesture_double_tap_title
        KovaGestureSlot.SWIPE_DOWN_ANYWHERE -> R.string.gesture_swipe_down_title
        KovaGestureSlot.SWIPE_DOWN_TOP_RIGHT -> R.string.gesture_swipe_down_corner_title
        KovaGestureSlot.SWIPE_UP_DOCK -> R.string.gesture_swipe_up_dock_title
        KovaGestureSlot.DRAW_CIRCLE_M -> R.string.gesture_draw_circle_m_title
        KovaGestureSlot.TWO_FINGER_SWIPE_UP -> R.string.gesture_two_finger_up_title
        KovaGestureSlot.SWIPE_LEFT_HOME -> R.string.gesture_swipe_left_title
        KovaGestureSlot.SWIPE_RIGHT_HOME -> R.string.gesture_swipe_right_title
        KovaGestureSlot.LONG_PRESS_EMPTY -> R.string.gesture_long_press_title
    }
)

@Composable
private fun slotSubtitle(slot: KovaGestureSlot): String = stringResource(
    when (slot) {
        KovaGestureSlot.DOUBLE_TAP_EMPTY -> R.string.gesture_double_tap_sub
        KovaGestureSlot.SWIPE_DOWN_ANYWHERE -> R.string.gesture_swipe_down_sub
        KovaGestureSlot.SWIPE_DOWN_TOP_RIGHT -> R.string.gesture_swipe_down_corner_sub
        KovaGestureSlot.SWIPE_UP_DOCK -> R.string.gesture_swipe_up_dock_sub
        KovaGestureSlot.DRAW_CIRCLE_M -> R.string.gesture_draw_circle_m_sub
        KovaGestureSlot.TWO_FINGER_SWIPE_UP -> R.string.gesture_two_finger_up_sub
        KovaGestureSlot.SWIPE_LEFT_HOME -> R.string.gesture_swipe_left_sub
        KovaGestureSlot.SWIPE_RIGHT_HOME -> R.string.gesture_swipe_right_sub
        KovaGestureSlot.LONG_PRESS_EMPTY -> R.string.gesture_long_press_sub
    }
)

private fun actionIcon(action: KovaGestureAction): ImageVector = when (action) {
    KovaGestureAction.SLEEP_SCREEN -> Icons.Outlined.DarkMode
    KovaGestureAction.GOOGLE_SEARCH -> Icons.Outlined.Search
    KovaGestureAction.NOTIFICATION_WINDOW -> Icons.Outlined.Notifications
    KovaGestureAction.CONTROL_CENTER -> Icons.Outlined.Wifi
    KovaGestureAction.APP_DRAWER -> Icons.Outlined.Apps
    KovaGestureAction.QUICK_SHORTCUT -> Icons.Outlined.Gesture
    KovaGestureAction.HIDDEN_VAULT -> Icons.Outlined.Lock
    KovaGestureAction.DIGITAL_WELLBEING -> Icons.Outlined.HourglassBottom
    KovaGestureAction.LAUNCHER_SETTINGS -> Icons.Outlined.Settings
    KovaGestureAction.FOCUS_MODE -> Icons.Outlined.Tune
    KovaGestureAction.NONE -> Icons.Outlined.Close
}

@Composable
private fun actionShortLabel(action: KovaGestureAction): String = stringResource(
    when (action) {
        KovaGestureAction.SLEEP_SCREEN -> R.string.gesture_action_sleep
        KovaGestureAction.GOOGLE_SEARCH -> R.string.gesture_action_google_search
        KovaGestureAction.NOTIFICATION_WINDOW -> R.string.gesture_action_notifications
        KovaGestureAction.CONTROL_CENTER -> R.string.gesture_action_control_center
        KovaGestureAction.APP_DRAWER -> R.string.gesture_action_app_drawer
        KovaGestureAction.QUICK_SHORTCUT -> R.string.gesture_action_quick_shortcut
        KovaGestureAction.HIDDEN_VAULT -> R.string.gesture_action_hidden_vault
        KovaGestureAction.DIGITAL_WELLBEING -> R.string.gesture_action_digital_wellbeing
        KovaGestureAction.LAUNCHER_SETTINGS -> R.string.gesture_action_launcher_settings
        KovaGestureAction.FOCUS_MODE -> R.string.gesture_action_focus_mode
        KovaGestureAction.NONE -> R.string.gesture_action_none
    }
)

@Composable
private fun actionPoolLabel(action: KovaGestureAction): String = stringResource(
    when (action) {
        KovaGestureAction.SLEEP_SCREEN -> R.string.gesture_action_sleep_pool
        KovaGestureAction.GOOGLE_SEARCH -> R.string.gesture_action_google_search
        KovaGestureAction.NOTIFICATION_WINDOW -> R.string.gesture_action_notifications
        KovaGestureAction.CONTROL_CENTER -> R.string.gesture_action_control_center_pool
        KovaGestureAction.APP_DRAWER -> R.string.gesture_action_app_drawer
        KovaGestureAction.QUICK_SHORTCUT -> R.string.gesture_action_quick_shortcut_pool
        KovaGestureAction.HIDDEN_VAULT -> R.string.gesture_action_hidden_vault_pool
        KovaGestureAction.DIGITAL_WELLBEING -> R.string.gesture_action_digital_wellbeing
        KovaGestureAction.LAUNCHER_SETTINGS -> R.string.gesture_action_launcher_settings
        KovaGestureAction.FOCUS_MODE -> R.string.gesture_action_focus_mode
        KovaGestureAction.NONE -> R.string.gesture_action_none
    }
)

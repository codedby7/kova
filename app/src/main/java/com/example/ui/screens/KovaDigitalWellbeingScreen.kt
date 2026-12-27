package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.KovaHomeUiState
import com.example.data.InstalledApp
import com.example.system.AppUsageEntry
import com.example.system.CategoryUsageEntry
import com.example.system.DailyUsagePoint
import com.example.system.DigitalWellbeingManager
import com.example.system.WellbeingCategory
import com.example.ui.components.KovaAppGlyph
import com.example.ui.theme.KovaTokens
import kotlinx.coroutines.delay

// Quiet semantic category colors matching the Digital Wellbeing design specification
private fun categoryAccentColor(category: WellbeingCategory, isDark: Boolean): Color = when (category) {
    WellbeingCategory.PRODUCTIVITY -> if (isDark) Color(0xFF5D93F5) else Color(0xFF2F6EE5)
    WellbeingCategory.SOCIAL -> if (isDark) Color(0xFFF06A8E) else Color(0xFFDF416B)
    WellbeingCategory.MEDIA -> if (isDark) Color(0xFFA782F5) else Color(0xFF835AE0)
    WellbeingCategory.UTILITIES -> if (isDark) Color(0xFF4CC4A2) else Color(0xFF2EA98A)
}

private val LIMIT_PRESETS = listOf(0, 15, 30, 45, 60, 90, 120, 180)

private enum class WellbeingUsageTab {
    CATEGORIES,
    APPS,
}

@Composable
fun KovaDigitalWellbeingScreen(
    uiState: KovaHomeUiState,
    onBack: () -> Unit,
    onRequestUsageAccess: () -> Unit,
    onMindfulPauseToggle: (Boolean) -> Unit,
    onMindfulPauseMessageSave: (String) -> Unit,
    onTogglePausedCategory: (String) -> Unit,
    onSetCategoryLimit: (String, Int) -> Unit,
    onSetAppLimit: (String, Int) -> Unit,
    onTogglePausedApp: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette
    val snapshot = uiState.wellbeing
    var selectedCategory by remember { mutableStateOf<WellbeingCategory?>(null) }
    var showAllAppsDialog by remember { mutableStateOf(false) }
    var selectedAppEntry by remember { mutableStateOf<AppUsageEntry?>(null) }
    var activeUsageTab by remember { mutableStateOf(WellbeingUsageTab.CATEGORIES) }
    var showPauseMessageDialog by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    val previewApps = remember(snapshot.apps) { snapshot.apps.take(6) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("kova_wellbeing_screen"),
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
                    modifier = Modifier.testTag("wellbeing_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.wellbeing_title),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = palette.ink,
                    )
                    Text(
                        text = stringResource(R.string.wellbeing_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Hero Summary Card: Today total + delta pill + segmented progress ring
                item {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.canvasHighlight,
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, palette.hairline.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                            .testTag("wellbeing_summary_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.wellbeing_today),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = palette.inkSecondary,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (snapshot.hasPermission) {
                                        DigitalWellbeingManager.formatDuration(snapshot.todayTotalMillis)
                                    } else {
                                        "—"
                                    },
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 36.sp,
                                        lineHeight = 40.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFeatureSettings = "tnum",
                                    ),
                                    color = palette.ink,
                                    modifier = Modifier.testTag("wellbeing_today_total"),
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                DeltaPill(
                                    hasPermission = snapshot.hasPermission,
                                    todayMillis = snapshot.todayTotalMillis,
                                    yesterdayMillis = snapshot.yesterdayTotalMillis,
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            CategoryProgressRing(
                                categories = snapshot.categories,
                                totalMillis = snapshot.todayTotalMillis,
                                hasPermission = snapshot.hasPermission,
                                modifier = Modifier.size(96.dp),
                            )
                        }
                    }
                }

                // Real Usage Access Permission Banner when not granted
                if (!snapshot.hasPermission) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = palette.canvasHighlight,
                            tonalElevation = 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(22.dp))
                                .testTag("wellbeing_permission_card"),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(palette.accent.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PrivacyTip,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = stringResource(R.string.wellbeing_permission_title),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = palette.ink,
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.wellbeing_permission_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted,
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = onRequestUsageAccess,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.ink,
                                        contentColor = palette.canvasHighlight,
                                    ),
                                    modifier = Modifier.testTag("wellbeing_grant_access_button"),
                                ) {
                                    Text(text = stringResource(R.string.wellbeing_permission_action))
                                }
                            }
                        }
                    }
                }

                // 7-Day Focus Trend Sparkline (when real data is available)
                if (snapshot.hasPermission && snapshot.weeklyTrend.isNotEmpty()) {
                    item {
                        WellbeingSectionHeader(stringResource(R.string.wellbeing_section_trend))
                        Spacer(modifier = Modifier.height(8.dp))
                        WeeklyTrendSparklineCard(points = snapshot.weeklyTrend)
                    }
                }

                // Segmented Tab Switcher: Categories vs Apps (one preview visible at a time)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        WellbeingUsageTabBar(
                            activeTab = activeUsageTab,
                            onSelectTab = { activeUsageTab = it },
                        )

                        AnimatedContent(
                            targetState = activeUsageTab,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(140))
                            },
                            label = "wellbeingUsageTabPreview",
                        ) { tab ->
                            when (tab) {
                                WellbeingUsageTab.CATEGORIES -> {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.testTag("wellbeing_categories_panel"),
                                    ) {
                                        snapshot.categories.forEach { entry ->
                                            CategoryBreakdownCard(
                                                entry = entry,
                                                totalMillis = snapshot.todayTotalMillis,
                                                hasPermission = snapshot.hasPermission,
                                                onClick = { selectedCategory = entry.category },
                                            )
                                        }
                                    }
                                }

                                WellbeingUsageTab.APPS -> {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.testTag("wellbeing_apps_panel"),
                                    ) {
                                        if (previewApps.isEmpty()) {
                                            Surface(
                                                shape = RoundedCornerShape(20.dp),
                                                color = palette.canvasHighlight,
                                                tonalElevation = 0.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .border(1.dp, palette.hairline.copy(alpha = 0.6f), RoundedCornerShape(20.dp)),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.wellbeing_apps_empty),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.inkMuted,
                                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                                                )
                                            }
                                        } else {
                                            previewApps.forEach { entry ->
                                                AppUsageCard(
                                                    entry = entry,
                                                    totalMillis = snapshot.todayTotalMillis,
                                                    hasPermission = snapshot.hasPermission,
                                                    onClick = { selectedAppEntry = entry },
                                                )
                                            }
                                            if (snapshot.apps.size > previewApps.size) {
                                                OutlinedButton(
                                                    onClick = { showAllAppsDialog = true },
                                                    shape = CircleShape,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("wellbeing_show_all_apps_button"),
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.wellbeing_show_all_apps, snapshot.apps.size),
                                                        color = palette.ink,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Mindful Pause & Limits Section (NO bottom migration banner)
                item {
                    WellbeingSectionHeader(stringResource(R.string.wellbeing_section_limits))
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = palette.canvasHighlight,
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, palette.hairline.copy(alpha = 0.65f), RoundedCornerShape(24.dp)),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onMindfulPauseToggle(!uiState.settings.mindfulPauseEnabled) }
                                    .padding(horizontal = 18.dp, vertical = 14.dp)
                                    .testTag("wellbeing_mindful_pause_row"),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.wellbeing_pause_prompt_title),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = palette.ink,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = stringResource(R.string.wellbeing_pause_prompt_sub),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkMuted,
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Switch(
                                    checked = uiState.settings.mindfulPauseEnabled,
                                    onCheckedChange = onMindfulPauseToggle,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = palette.canvasHighlight,
                                        checkedTrackColor = if (palette.isDark) Color(0xFF6A8678) else Color(0xFF3E5248),
                                    ),
                                    modifier = Modifier.testTag("wellbeing_mindful_pause_switch"),
                                )
                            }
                            HorizontalDivider(
                                color = palette.hairline.copy(alpha = 0.55f),
                                modifier = Modifier.padding(horizontal = 18.dp),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showPauseMessageDialog = true }
                                    .padding(horizontal = 18.dp, vertical = 14.dp)
                                    .testTag("wellbeing_pause_message_row"),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.wellbeing_pause_msg_label),
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        color = palette.ink,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = uiState.settings.mindfulPauseMessage.ifBlank {
                                            stringResource(R.string.wellbeing_pause_default_msg)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.inkMuted,
                                        maxLines = 1,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.ChevronRight,
                                    contentDescription = null,
                                    tint = palette.inkMuted,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    val editingCategory = selectedCategory
    if (editingCategory != null) {
        SingleCategoryLimitDialog(
            category = editingCategory,
            currentLimitMinutes = uiState.settings.categoryLimitsMinutes[editingCategory.id] ?: 0,
            isPaused = editingCategory.id in uiState.settings.pausedCategories,
            onSetLimit = { mins -> onSetCategoryLimit(editingCategory.id, mins) },
            onTogglePause = { onTogglePausedCategory(editingCategory.id) },
            onDismiss = { selectedCategory = null },
        )
    }

    if (showAllAppsDialog) {
        AllAppsWellbeingDialog(
            apps = snapshot.apps,
            totalMillis = snapshot.todayTotalMillis,
            hasPermission = snapshot.hasPermission,
            onSelectApp = { entry -> selectedAppEntry = entry },
            onDismiss = { showAllAppsDialog = false },
        )
    }

    val editingApp = selectedAppEntry
    if (editingApp != null) {
        val freshEntry = snapshot.apps.firstOrNull { it.app.packageName == editingApp.app.packageName } ?: editingApp
        AppLimitDialog(
            entry = freshEntry,
            currentLimitMinutes = uiState.settings.appLimitsMinutes[editingApp.app.packageName] ?: 0,
            isPaused = editingApp.app.packageName in uiState.settings.pausedApps,
            onSetLimit = { mins -> onSetAppLimit(editingApp.app.packageName, mins) },
            onTogglePause = { onTogglePausedApp(editingApp.app.packageName) },
            onDismiss = { selectedAppEntry = null },
        )
    }
    if (showPauseMessageDialog) {
        CustomPauseMessageDialog(
            initialMessage = uiState.settings.mindfulPauseMessage,
            onSave = { msg ->
                onMindfulPauseMessageSave(msg)
                showPauseMessageDialog = false
            },
            onDismiss = { showPauseMessageDialog = false },
        )
    }
}

@Composable
private fun CustomPauseMessageDialog(
    initialMessage: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = KovaTokens.palette
    var draft by remember(initialMessage) { mutableStateOf(initialMessage) }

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
                .widthIn(max = 400.dp)
                .padding(horizontal = 24.dp)
                .border(1.dp, palette.hairline.copy(alpha = 0.7f), RoundedCornerShape(28.dp))
                .testTag("wellbeing_pause_message_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 22.dp),
            ) {
                Text(
                    text = stringResource(R.string.wellbeing_pause_msg_label),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.ink,
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(80) },
                    placeholder = { Text(stringResource(R.string.wellbeing_pause_msg_placeholder)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.ink,
                        unfocusedBorderColor = palette.hairline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wellbeing_pause_message_input"),
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { onSave("") },
                        modifier = Modifier.testTag("wellbeing_pause_message_reset"),
                    ) {
                        Text(
                            text = stringResource(R.string.drawer_settings_reset),
                            color = palette.inkMuted,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("wellbeing_pause_message_cancel"),
                        ) {
                            Text(
                                text = stringResource(R.string.drawer_settings_cancel),
                                color = palette.inkSecondary,
                            )
                        }
                        Button(
                            onClick = { onSave(draft) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.ink,
                                contentColor = palette.canvasHighlight,
                            ),
                            modifier = Modifier.testTag("wellbeing_pause_message_save"),
                        ) {
                            Text(stringResource(R.string.drawer_settings_save))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WellbeingSectionHeader(text: String) {
    val palette = KovaTokens.palette
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
        color = palette.inkMuted,
        modifier = Modifier.padding(start = 6.dp),
    )
}

@Composable
private fun WellbeingUsageTabBar(
    activeTab: WellbeingUsageTab,
    onSelectTab: (WellbeingUsageTab) -> Unit,
) {
    val palette = KovaTokens.palette
    Surface(
        shape = CircleShape,
        color = palette.hairline.copy(alpha = 0.4f),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.hairline.copy(alpha = 0.55f), CircleShape)
            .testTag("wellbeing_usage_tab_bar"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(
                WellbeingUsageTab.CATEGORIES to stringResource(R.string.wellbeing_tab_categories),
                WellbeingUsageTab.APPS to stringResource(R.string.wellbeing_tab_apps),
            ).forEach { (tab, label) ->
                val selected = activeTab == tab
                val bg by animateColorAsState(
                    targetValue = if (selected) palette.canvasHighlight else Color.Transparent,
                    animationSpec = tween(180),
                    label = "wbTabBg",
                )
                val textColor by animateColorAsState(
                    targetValue = if (selected) palette.ink else palette.inkMuted,
                    animationSpec = tween(180),
                    label = "wbTabText",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(bg)
                        .clickable { onSelectTab(tab) }
                        .testTag(
                            if (tab == WellbeingUsageTab.CATEGORIES) "wellbeing_tab_categories"
                            else "wellbeing_tab_apps",
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = textColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun DeltaPill(
    hasPermission: Boolean,
    todayMillis: Long,
    yesterdayMillis: Long,
) {
    val palette = KovaTokens.palette
    val diffMillis = todayMillis - yesterdayMillis
    val label = when {
        !hasPermission -> stringResource(R.string.wellbeing_no_data_yet)
        diffMillis < -60_000L -> stringResource(
            R.string.wellbeing_less_than_yesterday,
            DigitalWellbeingManager.formatDuration(-diffMillis),
        )
        diffMillis > 60_000L -> stringResource(
            R.string.wellbeing_more_than_yesterday,
            DigitalWellbeingManager.formatDuration(diffMillis),
        )
        else -> stringResource(R.string.wellbeing_same_as_yesterday)
    }
    val icon = when {
        !hasPermission -> Icons.Outlined.Schedule
        diffMillis > 60_000L -> Icons.AutoMirrored.Rounded.TrendingUp
        else -> Icons.AutoMirrored.Rounded.TrendingDown
    }
    val tint = when {
        !hasPermission -> palette.inkMuted
        diffMillis < -60_000L -> if (palette.isDark) Color(0xFF6AD1B2) else Color(0xFF237A63)
        diffMillis > 60_000L -> if (palette.isDark) Color(0xFFF08BA5) else Color(0xFFB83358)
        else -> palette.inkSecondary
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(palette.canvas)
            .border(1.dp, palette.hairline.copy(alpha = 0.6f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
            color = palette.inkSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun CategoryProgressRing(
    categories: List<CategoryUsageEntry>,
    totalMillis: Long,
    hasPermission: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette
    val ringCd = stringResource(R.string.cd_wellbeing_ring)
    val trackColor = palette.hairline.copy(alpha = 0.55f)
    val segmentColors = categories.map { categoryAccentColor(it.category, palette.isDark) }

    Canvas(
        modifier = modifier.semantics { contentDescription = ringCd },
    ) {
        val strokePx = 11.dp.toPx()
        val diameter = size.minDimension - strokePx
        val topLeft = Offset(strokePx / 2f, strokePx / 2f)
        val arcSize = Size(diameter, diameter)

        if (!hasPermission || totalMillis <= 0L) {
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            return@Canvas
        }

        val nonZero = categories.zip(segmentColors).filter { it.first.durationMillis > 0L }
        val gapDegrees = if (nonZero.size > 1) 4.5f else 0f
        val availableDegrees = 360f - (gapDegrees * nonZero.size)
        var startAngle = -90f

        nonZero.forEach { (entry, color) ->
            val fraction = entry.durationMillis.toFloat() / totalMillis.toFloat()
            val sweep = (fraction * availableDegrees).coerceAtLeast(3f)
            drawArc(
                color = color,
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Butt),
            )
            startAngle += sweep + gapDegrees
        }
    }
}

@Composable
private fun WeeklyTrendSparklineCard(
    points: List<DailyUsagePoint>,
) {
    val palette = KovaTokens.palette
    val chartCd = stringResource(R.string.cd_wellbeing_trend)
    val maxMillis = remember(points) { (points.maxOfOrNull { it.durationMillis } ?: 1L).coerceAtLeast(60_000L) }
    val lineColor = palette.ink.copy(alpha = 0.72f)
    val fillTop = palette.ink.copy(alpha = 0.12f)
    val fillBottom = Color.Transparent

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
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .semantics { contentDescription = chartCd },
            ) {
                if (points.size < 2) return@Canvas
                val stepX = size.width / (points.size - 1).toFloat()
                val usableHeight = size.height - 10.dp.toPx()
                val topPad = 5.dp.toPx()

                val coords = points.mapIndexed { idx, pt ->
                    val ratio = (pt.durationMillis.toFloat() / maxMillis.toFloat()).coerceIn(0f, 1f)
                    Offset(
                        x = idx * stepX,
                        y = topPad + (1f - ratio) * usableHeight,
                    )
                }

                val strokePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 0 until coords.lastIndex) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(strokePath)
                    lineTo(coords.last().x, size.height)
                    lineTo(coords.first().x, size.height)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(listOf(fillTop, fillBottom)),
                )
                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                )
                val last = coords.last()
                drawCircle(color = palette.ink, radius = 3.5.dp.toPx(), center = last)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                points.forEachIndexed { idx, pt ->
                    Text(
                        text = pt.dayLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (idx == points.lastIndex) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = if (idx == points.lastIndex) palette.ink else palette.inkMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryBreakdownCard(
    entry: CategoryUsageEntry,
    totalMillis: Long,
    hasPermission: Boolean,
    onClick: () -> Unit,
) {
    val palette = KovaTokens.palette
    val accent = categoryAccentColor(entry.category, palette.isDark)
    val rawFraction = when {
        !hasPermission -> 0f
        entry.limitMinutes > 0 -> (entry.durationMillis.toFloat() / (entry.limitMinutes * 60_000f)).coerceIn(0f, 1f)
        totalMillis > 0L -> (entry.durationMillis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
    val animatedFraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = spring(stiffness = 280f, dampingRatio = 0.85f),
        label = "catProgress",
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.canvasHighlight,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, palette.hairline.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("wellbeing_category_${entry.category.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = entry.category.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.ink,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (entry.pauseActive) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.14f))
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.wellbeing_pause_active),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = accent,
                            )
                        }
                    }
                    Text(
                        text = if (hasPermission) {
                            DigitalWellbeingManager.formatDuration(entry.durationMillis)
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = palette.ink,
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(palette.hairline.copy(alpha = 0.5f)),
            ) {
                if (animatedFraction > 0.005f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedFraction.coerceAtLeast(0.03f))
                            .clip(CircleShape)
                            .background(accent),
                    )
                }
            }
            if (entry.limitMinutes > 0 && hasPermission) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        R.string.wellbeing_limit_of,
                        DigitalWellbeingManager.formatMinutes(entry.limitMinutes),
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = palette.inkMuted,
                )
            }
        }
    }
}

@Composable
private fun SingleCategoryLimitDialog(
    category: WellbeingCategory,
    currentLimitMinutes: Int,
    isPaused: Boolean,
    onSetLimit: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = KovaTokens.palette
    val accent = categoryAccentColor(category, palette.isDark)
    var hoursText by remember(category.id, currentLimitMinutes) {
        mutableStateOf(
            if (currentLimitMinutes >= 60) (currentLimitMinutes / 60).toString() else ""
        )
    }
    var minsText by remember(category.id, currentLimitMinutes) {
        mutableStateOf(
            if (currentLimitMinutes > 0 && currentLimitMinutes % 60 != 0) (currentLimitMinutes % 60).toString() else ""
        )
    }
    var showError by remember(category.id, currentLimitMinutes) { mutableStateOf(false) }
    var draftPaused by remember(category.id, isPaused) { mutableStateOf(isPaused) }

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
                .testTag("wellbeing_category_limit_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = category.displayName,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.ink,
                        maxLines = 1,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.wellbeing_limits_dialog_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.wellbeing_limits_pause_toggle),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.ink,
                    )
                    Switch(
                        checked = draftPaused,
                        onCheckedChange = { draftPaused = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.canvasHighlight,
                            checkedTrackColor = accent,
                        ),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                LimitControlSection(
                    key = category.id,
                    hoursText = hoursText,
                    minsText = minsText,
                    showError = showError,
                    onHoursChange = { raw ->
                        hoursText = raw.filter { it.isDigit() }.take(2)
                        showError = false
                    },
                    onMinsChange = { raw ->
                        minsText = raw.filter { it.isDigit() }.take(3)
                        showError = false
                    },
                    onSelectPreset = { preset ->
                        hoursText = if (preset >= 60) (preset / 60).toString() else ""
                        minsText = if (preset % 60 != 0) (preset % 60).toString() else ""
                        showError = false
                    },
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Button(
                        onClick = {
                            val parsed = parseLimitMinutes(hoursText, minsText)
                            if (parsed == null) {
                                showError = true
                            } else {
                                if (parsed != currentLimitMinutes) onSetLimit(parsed)
                                if (draftPaused != isPaused) onTogglePause()
                                onDismiss()
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.ink,
                            contentColor = palette.canvasHighlight,
                        ),
                        modifier = Modifier.testTag("wellbeing_limits_done_button"),
                    ) {
                        Text(stringResource(R.string.wellbeing_limits_done))
                    }
                }
            }
        }
    }
}

private fun parseLimitMinutes(hoursText: String, minsText: String): Int? {
    if (hoursText.isBlank() && minsText.isBlank()) return 0
    val h = hoursText.toIntOrNull() ?: 0
    val m = minsText.toIntOrNull() ?: 0
    val total = h * 60 + m
    return if (total in 1..1440) total else null
}

@Composable
private fun LimitControlSection(
    key: String,
    hoursText: String,
    minsText: String,
    showError: Boolean,
    onHoursChange: (String) -> Unit,
    onMinsChange: (String) -> Unit,
    onSelectPreset: (Int) -> Unit,
) {
    val palette = KovaTokens.palette
    val parsedMinutes = (hoursText.toIntOrNull() ?: 0) * 60 + (minsText.toIntOrNull() ?: 0)
    val isBlank = hoursText.isBlank() && minsText.isBlank()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LIMIT_PRESETS.forEach { preset ->
                val isSelected = if (preset == 0) isBlank else parsedMinutes == preset
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectPreset(preset) },
                    label = { Text(DigitalWellbeingManager.formatMinutes(preset)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.ink,
                        selectedLabelColor = palette.canvasHighlight,
                    ),
                )
            }
        }

        // Always-visible custom duration input row (saved via Done)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = hoursText,
                onValueChange = onHoursChange,
                label = { Text(stringResource(R.string.wellbeing_custom_hours)) },
                placeholder = { Text("0") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.ink,
                    unfocusedBorderColor = palette.hairline,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("wellbeing_custom_hours_$key"),
            )
            OutlinedTextField(
                value = minsText,
                onValueChange = onMinsChange,
                label = { Text(stringResource(R.string.wellbeing_custom_minutes)) },
                placeholder = { Text("30") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.ink,
                    unfocusedBorderColor = palette.hairline,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("wellbeing_custom_minutes_$key"),
            )
        }

        if (showError) {
            Text(
                text = stringResource(R.string.wellbeing_custom_limit_error),
                style = MaterialTheme.typography.labelSmall,
                color = if (palette.isDark) Color(0xFFF06A8E) else Color(0xFFDF416B),
            )
        }
    }
}

@Composable
private fun AppUsageCard(
    entry: AppUsageEntry,
    totalMillis: Long,
    hasPermission: Boolean,
    onClick: () -> Unit,
) {
    val palette = KovaTokens.palette
    val accent = categoryAccentColor(entry.wellbeingCategory, palette.isDark)
    val rawFraction = when {
        !hasPermission -> 0f
        entry.limitMinutes > 0 -> (entry.durationMillis.toFloat() / (entry.limitMinutes * 60_000f)).coerceIn(0f, 1f)
        totalMillis > 0L -> (entry.durationMillis.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
    val animatedFraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = spring(stiffness = 280f, dampingRatio = 0.85f),
        label = "appProgress",
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.canvasHighlight,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, palette.hairline.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("wellbeing_app_${entry.app.packageName}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KovaAppGlyph(
                    app = entry.app,
                    tint = palette.ink,
                    hairline = palette.hairline,
                    size = 34.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.app.label,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = palette.ink,
                        maxLines = 1,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        val meta = if (entry.limitMinutes > 0) {
                            "${entry.wellbeingCategory.shortName} · ${stringResource(R.string.wellbeing_app_limit_label, DigitalWellbeingManager.formatMinutes(entry.limitMinutes))}"
                        } else {
                            entry.wellbeingCategory.shortName
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = palette.inkMuted,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (entry.isOverLimit || entry.pauseActive) {
                        val badgeColor = if (entry.isOverLimit) {
                            if (palette.isDark) Color(0xFFF06A8E) else Color(0xFFDF416B)
                        } else {
                            accent
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(badgeColor.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    if (entry.isOverLimit) R.string.wellbeing_app_limit_reached
                                    else R.string.wellbeing_pause_active,
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = badgeColor,
                            )
                        }
                    }
                    Text(
                        text = if (hasPermission) {
                            DigitalWellbeingManager.formatDuration(entry.durationMillis)
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = palette.ink,
                    )
                }
            }
            if (animatedFraction > 0.005f || entry.limitMinutes > 0) {
                Spacer(modifier = Modifier.height(9.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(palette.hairline.copy(alpha = 0.5f)),
                ) {
                    if (animatedFraction > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedFraction.coerceAtLeast(0.03f))
                                .clip(CircleShape)
                                .background(accent),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AllAppsWellbeingDialog(
    apps: List<AppUsageEntry>,
    totalMillis: Long,
    hasPermission: Boolean,
    onSelectApp: (AppUsageEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = KovaTokens.palette
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps
        else apps.filter {
            it.app.label.lowercase().contains(q) ||
                it.wellbeingCategory.displayName.lowercase().contains(q)
        }
    }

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
                .widthIn(max = 480.dp)
                .fillMaxHeight(0.84f)
                .padding(horizontal = 18.dp)
                .border(1.dp, palette.hairline.copy(alpha = 0.7f), RoundedCornerShape(28.dp))
                .testTag("wellbeing_all_apps_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.wellbeing_all_apps_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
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
                Spacer(modifier = Modifier.height(6.dp))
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
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.cd_clear),
                                    tint = palette.inkMuted,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.ink,
                        unfocusedBorderColor = palette.hairline,
                        focusedContainerColor = palette.canvasHighlight,
                        unfocusedContainerColor = palette.canvasHighlight,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wellbeing_all_apps_search_input"),
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.wellbeing_all_apps_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filtered, key = { it.app.packageName }) { entry ->
                            AppUsageCard(
                                entry = entry,
                                totalMillis = totalMillis,
                                hasPermission = hasPermission,
                                onClick = { onSelectApp(entry) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLimitDialog(
    entry: AppUsageEntry,
    currentLimitMinutes: Int,
    isPaused: Boolean,
    onSetLimit: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = KovaTokens.palette
    val accent = categoryAccentColor(entry.wellbeingCategory, palette.isDark)
    val pkg = entry.app.packageName
    var hoursText by remember(pkg, currentLimitMinutes) {
        mutableStateOf(
            if (currentLimitMinutes >= 60) (currentLimitMinutes / 60).toString() else ""
        )
    }
    var minsText by remember(pkg, currentLimitMinutes) {
        mutableStateOf(
            if (currentLimitMinutes > 0 && currentLimitMinutes % 60 != 0) (currentLimitMinutes % 60).toString() else ""
        )
    }
    var showError by remember(pkg, currentLimitMinutes) { mutableStateOf(false) }
    var draftPaused by remember(pkg, isPaused) { mutableStateOf(isPaused) }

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
                .testTag("wellbeing_app_limit_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    KovaAppGlyph(
                        app = entry.app,
                        tint = palette.ink,
                        hairline = palette.hairline,
                        size = 40.dp,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.app.label,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.ink,
                            maxLines = 1,
                        )
                        Text(
                            text = entry.wellbeingCategory.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.wellbeing_app_dialog_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.wellbeing_pause_prompt_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.ink,
                    )
                    Switch(
                        checked = draftPaused,
                        onCheckedChange = { draftPaused = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.canvasHighlight,
                            checkedTrackColor = accent,
                        ),
                        modifier = Modifier.testTag("wellbeing_app_pause_switch"),
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = stringResource(R.string.wellbeing_daily_limit_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.inkSecondary,
                )
                Spacer(modifier = Modifier.height(8.dp))
                LimitControlSection(
                    key = pkg,
                    hoursText = hoursText,
                    minsText = minsText,
                    showError = showError,
                    onHoursChange = { raw ->
                        hoursText = raw.filter { it.isDigit() }.take(2)
                        showError = false
                    },
                    onMinsChange = { raw ->
                        minsText = raw.filter { it.isDigit() }.take(3)
                        showError = false
                    },
                    onSelectPreset = { preset ->
                        hoursText = if (preset >= 60) (preset / 60).toString() else ""
                        minsText = if (preset % 60 != 0) (preset % 60).toString() else ""
                        showError = false
                    },
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Button(
                        onClick = {
                            val parsed = parseLimitMinutes(hoursText, minsText)
                            if (parsed == null) {
                                showError = true
                            } else {
                                if (parsed != currentLimitMinutes) onSetLimit(parsed)
                                if (draftPaused != isPaused) onTogglePause()
                                onDismiss()
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.ink,
                            contentColor = palette.canvasHighlight,
                        ),
                        modifier = Modifier.testTag("wellbeing_app_limit_done"),
                    ) {
                        Text(stringResource(R.string.wellbeing_limits_done))
                    }
                }
            }
        }
    }
}

/**
 * Ultra-minimal full-screen 5-second pause prompt before opening distracting apps.
 */
@Composable
fun MindfulPauseDialog(
    app: InstalledApp,
    customMessage: String,
    onGoBack: () -> Unit,
    onContinue: () -> Unit,
) {
    val palette = KovaTokens.palette
    var secondsLeft by remember(app.packageName) { mutableIntStateOf(5) }
    val ready = secondsLeft <= 0
    val displayMessage = customMessage.trim().ifEmpty {
        stringResource(R.string.wellbeing_pause_default_msg)
    }

    LaunchedEffect(app.packageName) {
        secondsLeft = 5
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
    }

    Dialog(
        onDismissRequest = onGoBack,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.canvas)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 28.dp)
                .testTag("mindful_pause_dialog"),
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = if (ready) "·" else secondsLeft.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 56.sp,
                        fontWeight = FontWeight.Light,
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (ready) palette.inkMuted else palette.ink,
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = displayMessage,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = palette.ink,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                    textAlign = TextAlign.Center,
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(32.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onGoBack,
                    modifier = Modifier.testTag("mindful_pause_go_back"),
                ) {
                    Text(
                        text = stringResource(R.string.wellbeing_pause_go_back),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.ink,
                    )
                }
                TextButton(
                    onClick = onContinue,
                    enabled = ready,
                    modifier = Modifier.testTag("mindful_pause_continue"),
                ) {
                    Text(
                        text = stringResource(R.string.wellbeing_pause_minimal_open),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                        color = if (ready) palette.inkSecondary else palette.inkMuted.copy(alpha = 0.4f),
                    )
                }
            }
        }
    }
}

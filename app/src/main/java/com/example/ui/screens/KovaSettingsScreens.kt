package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.KovaHomeUiState
import com.example.ui.theme.KovaTokens

/**
 * Dedicated full-screen System Pages Menu where each row directs straight to its page
 * (Home, App Drawer, Theme Studio, General Settings) — keeping the App Drawer uncluttered.
 */
@Composable
fun KovaSystemNavScreen(
    onBack: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenDrawerSettings: () -> Unit,
    onOpenWellbeing: () -> Unit,
    onOpenGestures: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenGeneralSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette

    BackHandler { onBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("kova_system_nav_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("system_nav_back_button"),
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
                    text = stringResource(R.string.system_nav_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.ink,
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    SystemNavCardRow(
                        icon = Icons.Outlined.Widgets,
                        title = stringResource(R.string.system_nav_widgets_title),
                        subtitle = stringResource(R.string.system_nav_widgets_sub),
                        onClick = onOpenWidgets,
                        testTag = "system_nav_widgets",
                    )
                }
                item {
                    SystemNavCardRow(
                        icon = Icons.Outlined.DashboardCustomize,
                        title = stringResource(R.string.system_nav_drawer_settings_title),
                        subtitle = stringResource(R.string.system_nav_drawer_settings_sub),
                        onClick = onOpenDrawerSettings,
                        testTag = "system_nav_drawer_settings",
                    )
                }
                item {
                    SystemNavCardRow(
                        icon = Icons.Outlined.HourglassBottom,
                        title = stringResource(R.string.system_nav_wellbeing_title),
                        subtitle = stringResource(R.string.system_nav_wellbeing_sub),
                        onClick = onOpenWellbeing,
                        testTag = "system_nav_wellbeing",
                    )
                }
                item {
                    SystemNavCardRow(
                        icon = Icons.Outlined.Gesture,
                        title = stringResource(R.string.system_nav_gestures_title),
                        subtitle = stringResource(R.string.system_nav_gestures_sub),
                        onClick = onOpenGestures,
                        testTag = "system_nav_gestures",
                    )
                }
                item {
                    SystemNavCardRow(
                        icon = Icons.Outlined.Palette,
                        title = stringResource(R.string.themes_title),
                        subtitle = stringResource(R.string.system_nav_themes_sub),
                        onClick = onOpenThemes,
                        testTag = "system_nav_themes",
                    )
                }
                item {
                    SystemNavCardRow(
                        icon = Icons.Outlined.Tune,
                        title = stringResource(R.string.kova_nav_general_title),
                        subtitle = stringResource(R.string.system_nav_settings_sub),
                        onClick = onOpenGeneralSettings,
                        testTag = "system_nav_settings",
                    )
                }
            }
        }
    }
}

@Composable
private fun SystemNavCardRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = KovaTokens.palette
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.canvasHighlight,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, palette.hairline.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(palette.canvas)
                    .border(1.dp, palette.hairline.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.ink,
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.ink,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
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

/**
 * Dedicated full-screen General Settings page accessible from the System Pages Menu
 * or bottom menu bar — zero popup sheets.
 */
@Composable
fun KovaGeneralSettingsScreen(
    uiState: KovaHomeUiState,
    onBack: () -> Unit,
    onUse24hChange: (Boolean) -> Unit,
    onShowHintsChange: (Boolean) -> Unit,
    onOpenWeatherPicker: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenMediaListenerSettings: () -> Unit,
    onExportEncryptedBackup: suspend (String) -> String,
    onImportEncryptedBackup: suspend (String, String) -> Boolean,
    onBackupMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var backupBusy by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var exportPassword by remember { mutableStateOf("") }
    var exportConfirmPassword by remember { mutableStateOf("") }
    var importPassword by remember { mutableStateOf("") }
    var pendingExportPassword by remember { mutableStateOf("") }
    var pendingImportPassword by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null && pendingExportPassword.isNotEmpty()) {
            backupBusy = true
            scope.launch {
                try {
                    val envelope = onExportEncryptedBackup(pendingExportPassword)
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(envelope.toByteArray(Charsets.UTF_8))
                    }
                    onBackupMessage(context.getString(R.string.backup_export_done))
                } catch (e: Exception) {
                    onBackupMessage(context.getString(R.string.backup_failed))
                } finally {
                    pendingExportPassword = ""
                    backupBusy = false
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null && pendingImportPassword.isNotEmpty()) {
            backupBusy = true
            scope.launch {
                try {
                    val text = context.contentResolver.openInputStream(uri)
                        ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        .orEmpty()
                    val restored = onImportEncryptedBackup(text, pendingImportPassword)
                    onBackupMessage(
                        context.getString(
                            if (restored) R.string.backup_import_done else R.string.backup_failed,
                        ),
                    )
                } catch (e: Exception) {
                    onBackupMessage(context.getString(R.string.backup_failed))
                } finally {
                    pendingImportPassword = ""
                    backupBusy = false
                }
            }
        }
    }

    BackHandler { onBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("kova_general_settings_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 560.dp),
        ) {
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("general_settings_back_button"),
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
                    text = stringResource(R.string.kova_nav_general_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.ink,
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Home & Clock Section
                item {
                    SettingsSectionCard(title = stringResource(R.string.kova_section_home)) {
                        FullSettingsSwitchRow(
                            title = stringResource(R.string.settings_clock_24h),
                            checked = uiState.settings.use24HourClock,
                            onCheckedChange = onUse24hChange,
                        )
                        HorizontalDivider(color = palette.hairline.copy(alpha = 0.55f))
                        FullSettingsSwitchRow(
                            title = stringResource(R.string.settings_gesture_hints),
                            checked = uiState.settings.showGestureHints,
                            onCheckedChange = onShowHintsChange,
                        )
                        HorizontalDivider(color = palette.hairline.copy(alpha = 0.55f))
                        FullSettingsActionRow(
                            title = stringResource(R.string.settings_weather_city),
                            subtitle = uiState.settings.cityName,
                            onClick = onOpenWeatherPicker,
                        )
                    }
                }

                // System Section
                item {
                    SettingsSectionCard(title = stringResource(R.string.kova_section_system)) {
                        FullSettingsActionRow(
                            title = stringResource(R.string.settings_default_home),
                            subtitle = null,
                            onClick = onOpenHomeSettings,
                        )
                        HorizontalDivider(color = palette.hairline.copy(alpha = 0.55f))
                        FullSettingsActionRow(
                            title = stringResource(R.string.settings_sleep_access),
                            subtitle = if (uiState.accessibilityEnabled) {
                                stringResource(R.string.settings_sleep_enabled)
                            } else {
                                stringResource(R.string.settings_sleep_disabled)
                            },
                            onClick = onOpenAccessibilitySettings,
                        )
                        HorizontalDivider(color = palette.hairline.copy(alpha = 0.55f))
                        FullSettingsActionRow(
                            title = stringResource(R.string.settings_media_access),
                            subtitle = if (uiState.media.listenerEnabled) {
                                stringResource(R.string.settings_media_enabled)
                            } else {
                                stringResource(R.string.settings_media_disabled)
                            },
                            onClick = onOpenMediaListenerSettings,
                        )
                    }
                }

                // Backup Section (local encrypted file, no cloud)
                item {
                    SettingsSectionCard(title = stringResource(R.string.backup_section)) {
                        FullSettingsActionRow(
                            title = stringResource(R.string.backup_export_title),
                            subtitle = if (backupBusy) {
                                stringResource(R.string.backup_working)
                            } else {
                                stringResource(R.string.backup_export_subtitle)
                            },
                            onClick = { if (!backupBusy) showExportDialog = true },
                        )
                        HorizontalDivider(color = palette.hairline.copy(alpha = 0.55f))
                        FullSettingsActionRow(
                            title = stringResource(R.string.backup_import_title),
                            subtitle = stringResource(R.string.backup_import_subtitle),
                            onClick = { if (!backupBusy) showImportDialog = true },
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }
        }
    }

    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = {
                showExportDialog = false
                exportPassword = ""
                exportConfirmPassword = ""
            },
            title = { Text(stringResource(R.string.backup_export_title)) },
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.backup_password_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = exportPassword,
                        onValueChange = { exportPassword = it },
                        label = { Text(stringResource(R.string.backup_password_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("backup_export_password"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = exportConfirmPassword,
                        onValueChange = { exportConfirmPassword = it },
                        label = { Text(stringResource(R.string.backup_password_confirm_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("backup_export_confirm_password"),
                    )
                    if (exportConfirmPassword.isNotEmpty() && exportPassword != exportConfirmPassword) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.backup_password_mismatch),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else if (exportPassword.isNotEmpty() && exportPassword.length < 8) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.backup_password_short),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = exportPassword.length >= 8 && exportPassword == exportConfirmPassword,
                    onClick = {
                        pendingExportPassword = exportPassword
                        exportPassword = ""
                        exportConfirmPassword = ""
                        showExportDialog = false
                        exportLauncher.launch("kova-backup.json")
                    },
                ) {
                    Text(stringResource(R.string.backup_export_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showExportDialog = false
                        exportPassword = ""
                        exportConfirmPassword = ""
                    },
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = {
                showImportDialog = false
                importPassword = ""
            },
            title = { Text(stringResource(R.string.backup_import_title)) },
            text = {
                Column {
                    Text(
                        text = stringResource(R.string.backup_password_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = importPassword,
                        onValueChange = { importPassword = it },
                        label = { Text(stringResource(R.string.backup_password_label)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("backup_import_password"),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = importPassword.isNotEmpty(),
                    onClick = {
                        pendingImportPassword = importPassword
                        importPassword = ""
                        showImportDialog = false
                        importLauncher.launch(arrayOf("application/json", "text/plain"))
                    },
                ) {
                    Text(stringResource(R.string.backup_import_confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showImportDialog = false
                        importPassword = ""
                    },
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val palette = KovaTokens.palette
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = palette.inkMuted,
            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
        )
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.canvasHighlight,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, palette.hairline.copy(alpha = 0.6f), RoundedCornerShape(24.dp)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                content()
            }
        }
    }
}

@Composable
private fun FullSettingsSwitchRow(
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
private fun FullSettingsActionRow(
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
) {
    val palette = KovaTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = palette.ink,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
            contentDescription = null,
            tint = palette.inkMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

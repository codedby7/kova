package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.data.InstalledApp
import com.example.system.DigitalWellbeingManager
import com.example.ui.components.KovaAppGlyph
import com.example.ui.theme.KovaTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Calm modal container for hidden apps triggered via Two-Finger Swipe Up (or assigned gesture).
 */
@Composable
fun KovaHiddenVaultDialog(
    uiState: KovaHomeUiState,
    onLaunchApp: (InstalledApp) -> Unit,
    onUnhideApp: (String) -> Unit,
    onManageHidden: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = KovaTokens.palette
    val hiddenApps = remember(uiState.installedApps, uiState.settings.hiddenAppPackages) {
        uiState.installedApps.filter { it.packageName in uiState.settings.hiddenAppPackages }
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
                .widthIn(max = 440.dp)
                .heightIn(max = 560.dp)
                .padding(horizontal = 20.dp)
                .border(1.dp, palette.hairline.copy(alpha = 0.7f), RoundedCornerShape(28.dp))
                .testTag("hidden_vault_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.canvas)
                            .border(1.dp, palette.hairline.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = palette.ink,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.vault_title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = palette.ink,
                        )
                        Text(
                            text = stringResource(R.string.vault_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = palette.ink,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                if (hiddenApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.vault_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(hiddenApps, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.canvasHighlight)
                                    .border(1.dp, palette.hairline.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                    .clickable {
                                        onLaunchApp(app)
                                        onDismiss()
                                    }
                                    .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                KovaAppGlyph(
                                    app = app,
                                    tint = palette.ink,
                                    hairline = palette.hairline,
                                    size = 36.dp,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onUnhideApp(app.packageName) },
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Visibility,
                                        contentDescription = stringResource(R.string.vault_unhide),
                                        tint = palette.inkMuted,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = {
                            onDismiss()
                            onManageHidden()
                        },
                    ) {
                        Text(stringResource(R.string.vault_manage), color = palette.ink)
                    }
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

/**
 * Minimal Smart Briefing overview triggered via Swipe Left on Home (or assigned gesture).
 */
@Composable
fun KovaSmartBriefingDialog(
    uiState: KovaHomeUiState,
    onOpenWellbeing: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenNotes: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = KovaTokens.palette
    val dateLabel = remember(uiState.nowMillis) {
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date(uiState.nowMillis))
    }
    val openNotes = remember(uiState.notes) { uiState.notes.filterNot { it.isDone }.take(3) }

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
                .widthIn(max = 440.dp)
                .padding(horizontal = 20.dp)
                .border(1.dp, palette.hairline.copy(alpha = 0.7f), RoundedCornerShape(28.dp))
                .testTag("smart_briefing_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.briefing_title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = palette.ink,
                        )
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = palette.ink,
                        )
                    }
                }

                // Screen Time summary
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.canvasHighlight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.hairline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .clickable {
                            onDismiss()
                            onOpenWellbeing()
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.HourglassBottom,
                            contentDescription = null,
                            tint = palette.ink,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.briefing_screen_time),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkMuted,
                            )
                            Text(
                                text = if (uiState.wellbeing.hasPermission) {
                                    DigitalWellbeingManager.formatDuration(uiState.wellbeing.todayTotalMillis)
                                } else {
                                    stringResource(R.string.briefing_screen_time_grant)
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.ink,
                            )
                        }
                        if (uiState.weather.hasData) {
                            Text(
                                text = "${uiState.weather.temperatureC}°",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Light),
                                color = palette.inkSecondary,
                            )
                        }
                    }
                }

                // Focus summary
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.canvasHighlight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.hairline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .clickable {
                            onDismiss()
                            onOpenFocus()
                        },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Timer,
                                contentDescription = null,
                                tint = palette.ink,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.briefing_focus),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.inkMuted,
                                )
                                Text(
                                    text = if (uiState.focus.isRunning) {
                                        stringResource(R.string.briefing_focus_running, uiState.focus.title)
                                    } else {
                                        stringResource(R.string.briefing_focus_ready, uiState.focus.totalMinutes)
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = palette.ink,
                                )
                            }
                        }
                        if (uiState.focus.isRunning) {
                            LinearProgressIndicator(
                                progress = { uiState.focus.progress },
                                color = palette.ink,
                                trackColor = palette.hairline.copy(alpha = 0.4f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape),
                            )
                        }
                    }
                }

                // Quick Notes summary
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.canvasHighlight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.hairline.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .clickable {
                            onDismiss()
                            onOpenNotes()
                        },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Notes,
                                contentDescription = null,
                                tint = palette.ink,
                                modifier = Modifier.size(19.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.briefing_notes),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.inkMuted,
                            )
                        }
                        if (openNotes.isEmpty()) {
                            Text(
                                text = stringResource(R.string.briefing_notes_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkMuted,
                            )
                        } else {
                            openNotes.forEachIndexed { idx, note ->
                                if (idx > 0) HorizontalDivider(color = palette.hairline.copy(alpha = 0.4f))
                                Text(
                                    text = note.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenWellbeing()
                        },
                        shape = CircleShape,
                    ) {
                        Text(stringResource(R.string.briefing_open_wellbeing), color = palette.ink)
                    }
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

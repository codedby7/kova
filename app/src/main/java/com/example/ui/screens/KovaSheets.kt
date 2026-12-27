package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.ActiveSheet
import com.example.R
import com.example.KovaHomeUiState
import com.example.data.CityLocation
import com.example.data.DockItem
import com.example.data.InstalledApp
import com.example.data.NoteItem
import com.example.ui.components.KovaAppGlyph
import com.example.ui.theme.KovaTokens

/**
 * Lightweight utility pickers only (Notes, Focus Timer, Weather City, App Actions, Dock Slot).
 * Kova Settings and Theme Studio live as dedicated full-screen pages inside the app navigation stack.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KovaModalSheets(
    uiState: KovaHomeUiState,
    onDismiss: () -> Unit,
    onAddNote: (String) -> Unit,
    onToggleNote: (NoteItem) -> Unit,
    onDeleteNote: (NoteItem) -> Unit,
    onStartFocus: (String, Int) -> Unit,
    onToggleFocusRunning: () -> Unit,
    onResetFocus: () -> Unit,
    onSearchCities: (String) -> Unit,
    onSelectCity: (CityLocation) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenAppInfo: (InstalledApp) -> Unit,
    onToggleAppInDock: (InstalledApp) -> Unit,
) {
    if (uiState.activeSheet == ActiveSheet.NONE) return

    val palette = KovaTokens.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.sheetSurface,
        contentColor = palette.ink,
        shape = MaterialTheme.shapes.extraLarge,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 14.dp, bottom = 10.dp)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(palette.hairline),
            )
        },
    ) {
        when (uiState.activeSheet) {
            ActiveSheet.NOTES -> NotesSheetContent(
                notes = uiState.notes,
                onAddNote = onAddNote,
                onToggleNote = onToggleNote,
                onDeleteNote = onDeleteNote,
            )

            ActiveSheet.FOCUS -> FocusSheetContent(
                uiState = uiState,
                onStartFocus = { title, mins ->
                    onStartFocus(title, mins)
                    onDismiss()
                },
                onToggleRunning = onToggleFocusRunning,
                onReset = onResetFocus,
            )

            ActiveSheet.WEATHER -> WeatherCitySheetContent(
                uiState = uiState,
                onQueryChange = onSearchCities,
                onSelectCity = onSelectCity,
            )

            ActiveSheet.APP_ACTIONS -> {
                val app = uiState.selectedAppForAction
                if (app != null) {
                    val isInDock = uiState.settings.homeDockItems.any { it.packageName == app.packageName }
                    AppActionsSheetContent(
                        app = app,
                        isInDock = isInDock,
                        onOpen = {
                            onDismiss()
                            onLaunchApp(app)
                        },
                        onToggleDock = {
                            onToggleAppInDock(app)
                            onDismiss()
                        },
                        onAppInfo = {
                            onDismiss()
                            onOpenAppInfo(app)
                        },
                    )
                }
            }

            ActiveSheet.NONE -> Unit
        }
    }
}

@Composable
private fun NotesSheetContent(
    notes: List<NoteItem>,
    onAddNote: (String) -> Unit,
    onToggleNote: (NoteItem) -> Unit,
    onDeleteNote: (NoteItem) -> Unit,
) {
    val palette = KovaTokens.palette
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp)
            .testTag("notes_sheet"),
    ) {
        Text(
            text = stringResource(R.string.notes_sheet_title),
            style = MaterialTheme.typography.headlineSmall,
            color = palette.ink,
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(stringResource(R.string.notes_input_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (draft.isNotBlank()) {
                            onAddNote(draft)
                            draft = ""
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.ink,
                    unfocusedBorderColor = palette.hairline,
                    cursorColor = palette.ink,
                ),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .weight(1f)
                    .testTag("notes_input_field"),
            )
            Button(
                onClick = {
                    if (draft.isNotBlank()) {
                        onAddNote(draft)
                        draft = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ink,
                    contentColor = palette.canvasHighlight,
                ),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .height(52.dp)
                    .testTag("notes_add_button"),
            ) {
                Text(stringResource(R.string.notes_add_action))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (notes.isEmpty()) {
            Text(
                text = stringResource(R.string.notes_empty_message),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
                modifier = Modifier.padding(vertical = 24.dp),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(notes, key = { it.id }) { note ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onToggleNote(note) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { onToggleNote(note) }) {
                            Icon(
                                imageVector = if (note.isDone) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (note.isDone) palette.inkMuted else palette.ink,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = note.text,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                textDecoration = if (note.isDone) TextDecoration.LineThrough else TextDecoration.None,
                            ),
                            color = if (note.isDone) palette.inkMuted else palette.ink,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { onDeleteNote(note) }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_note),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FocusSheetContent(
    uiState: KovaHomeUiState,
    onStartFocus: (String, Int) -> Unit,
    onToggleRunning: () -> Unit,
    onReset: () -> Unit,
) {
    val palette = KovaTokens.palette
    var title by remember(uiState.focus.title) { mutableStateOf(uiState.focus.title) }
    var duration by remember(uiState.focus.totalMinutes) { mutableIntStateOf(uiState.focus.totalMinutes) }

    val presets = listOf(
        stringResource(R.string.focus_preset_writing),
        stringResource(R.string.focus_preset_reading),
        stringResource(R.string.focus_preset_planning),
        stringResource(R.string.focus_preset_walk),
    )
    val durations = listOf(15, 25, 45, 60, 90)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp)
            .testTag("focus_sheet"),
    ) {
        Text(
            text = stringResource(R.string.focus_sheet_title),
            style = MaterialTheme.typography.headlineSmall,
            color = palette.ink,
        )
        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.focus_title_label)) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.ink,
                unfocusedBorderColor = palette.hairline,
                cursorColor = palette.ink,
            ),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("focus_title_input"),
        )

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            presets.forEach { preset ->
                FilterChip(
                    selected = title == preset,
                    onClick = { title = preset },
                    label = { Text(preset) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.ink,
                        selectedLabelColor = palette.canvasHighlight,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.focus_duration_label),
            style = MaterialTheme.typography.labelLarge,
            color = palette.inkSecondary,
        )
        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            durations.forEach { mins ->
                FilterChip(
                    selected = duration == mins,
                    onClick = { duration = mins },
                    label = { Text("${mins}m") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.ink,
                        selectedLabelColor = palette.canvasHighlight,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedButton(
                onClick = onReset,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("focus_reset_button"),
            ) {
                Text(stringResource(R.string.focus_reset), color = palette.ink)
            }
            if (uiState.focus.isRunning) {
                OutlinedButton(
                    onClick = onToggleRunning,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("focus_pause_button"),
                ) {
                    Text(stringResource(R.string.focus_pause), color = palette.ink)
                }
            }
            Button(
                onClick = { onStartFocus(title, duration) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ink,
                    contentColor = palette.canvasHighlight,
                ),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .weight(1.2f)
                    .height(48.dp)
                    .testTag("focus_start_button"),
            ) {
                Text(stringResource(R.string.focus_start))
            }
        }
    }
}

@Composable
private fun WeatherCitySheetContent(
    uiState: KovaHomeUiState,
    onQueryChange: (String) -> Unit,
    onSelectCity: (CityLocation) -> Unit,
) {
    val palette = KovaTokens.palette
    var query by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        onQueryChange("")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp)
            .testTag("weather_sheet"),
    ) {
        Text(
            text = stringResource(R.string.weather_sheet_title),
            style = MaterialTheme.typography.headlineSmall,
            color = palette.ink,
        )
        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                onQueryChange(it)
            },
            placeholder = { Text(stringResource(R.string.weather_city_placeholder)) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = {
                        query = ""
                        onQueryChange("")
                    }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_clear),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.ink,
                unfocusedBorderColor = palette.hairline,
                cursorColor = palette.ink,
            ),
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("weather_city_input"),
        )

        Spacer(modifier = Modifier.height(14.dp))

        when {
            uiState.citySearching -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = palette.ink,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            uiState.citySearchError != null -> {
                Text(
                    text = uiState.citySearchError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            }

            uiState.citySearchResults.isNotEmpty() -> {
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(uiState.citySearchResults) { city ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .clickable { onSelectCity(city) }
                                .padding(horizontal = 4.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = city.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.ink,
                            )
                            if (city.region.isNotBlank()) {
                                Text(
                                    text = city.region,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted,
                                )
                            }
                        }
                        HorizontalDivider(color = palette.hairline.copy(alpha = 0.55f))
                    }
                }
            }

            query.trim().length >= 2 -> {
                Text(
                    text = stringResource(R.string.weather_no_results),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun AppActionsSheetContent(
    app: InstalledApp,
    isInDock: Boolean,
    onOpen: () -> Unit,
    onToggleDock: () -> Unit,
    onAppInfo: () -> Unit,
) {
    val palette = KovaTokens.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp)
            .testTag("app_actions_sheet"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            KovaAppGlyph(
                app = app,
                tint = palette.ink,
                hairline = palette.hairline,
                size = 34.dp,
            )
            Column {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.ink,
                )
                Text(
                    text = app.category.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        HorizontalDivider(color = palette.hairline.copy(alpha = 0.6f))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable(onClick = onOpen)
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = palette.ink, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(stringResource(R.string.app_action_open), style = MaterialTheme.typography.bodyLarge, color = palette.ink)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable(onClick = onAppInfo)
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Info, contentDescription = null, tint = palette.ink, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(stringResource(R.string.app_action_info), style = MaterialTheme.typography.bodyLarge, color = palette.ink)
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onToggleDock,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_action_toggle_dock"),
        ) {
            Text(
                text = if (isInDock) {
                    stringResource(R.string.app_action_remove_from_dock)
                } else {
                    stringResource(R.string.app_action_add_to_dock)
                },
                color = palette.ink,
            )
        }
    }
}

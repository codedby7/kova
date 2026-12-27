package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppWidgetCatalogEntry
import com.example.data.AppWidgetGroup
import com.example.data.WidgetFilterTab
import com.example.system.KovaWidgetHostManager
import com.example.ui.theme.KovaTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun KovaWidgetPickerPage(
    widgetHostManager: KovaWidgetHostManager,
    recentPackages: List<String>,
    targetContainerLabel: String?,
    maxSelectable: Int?,
    onBack: () -> Unit,
    onConfirmSelection: (List<AppWidgetCatalogEntry>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette
    var isLoading by remember { mutableStateOf(true) }
    var groups by remember { mutableStateOf<List<AppWidgetGroup>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(WidgetFilterTab.ALL) }
    val selectedEntries = remember { mutableStateListOf<AppWidgetCatalogEntry>() }

    BackHandler { onBack() }

    LaunchedEffect(widgetHostManager) {
        isLoading = true
        groups = widgetHostManager.loadWidgetGroups()
        isLoading = false
    }

    val recentSet = remember(recentPackages) { recentPackages.toSet() }

    val filteredGroups = remember(groups, query, activeFilter, recentSet) {
        val needle = query.trim().lowercase()
        groups.mapNotNull { group ->
            val passesTab = when (activeFilter) {
                WidgetFilterTab.ALL -> true
                WidgetFilterTab.INSTALLED -> !group.isSystemApp
                WidgetFilterTab.SYSTEM -> group.isSystemApp
                WidgetFilterTab.RECENT -> group.packageName in recentSet
            }
            if (!passesTab) return@mapNotNull null

            val matchingWidgets = if (needle.isEmpty()) {
                group.widgets
            } else if (group.appLabel.lowercase().contains(needle)) {
                group.widgets
            } else {
                group.widgets.filter { it.widgetLabel.lowercase().contains(needle) }
            }
            if (matchingWidgets.isEmpty()) null else group.copy(widgets = matchingWidgets)
        }
    }

    val selectedKeys = selectedEntries.map { it.providerKey }.toSet()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("kova_widget_picker_page"),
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
                    modifier = Modifier.testTag("widget_picker_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = palette.ink,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.widgets_picker_title),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        color = palette.ink,
                    )
                    if (targetContainerLabel != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = targetContainerLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted,
                        )
                    }
                }
            }

            // Search bar
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.canvasHighlight,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .border(1.dp, palette.hairline.copy(alpha = 0.7f), RoundedCornerShape(16.dp)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = palette.inkMuted,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.widgets_picker_search),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.ink),
                            cursorBrush = SolidColor(palette.ink),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("widget_picker_search_input"),
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { query = "" },
                            modifier = Modifier.testTag("widget_picker_search_clear"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cd_clear),
                                tint = palette.inkMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val tabs = listOf(
                    WidgetFilterTab.ALL to R.string.widgets_filter_all,
                    WidgetFilterTab.INSTALLED to R.string.widgets_filter_installed,
                    WidgetFilterTab.SYSTEM to R.string.widgets_filter_system,
                    WidgetFilterTab.RECENT to R.string.widgets_filter_recent,
                )
                tabs.forEach { (tab, labelRes) ->
                    val selected = activeFilter == tab
                    FilterChip(
                        selected = selected,
                        onClick = { activeFilter = tab },
                        label = {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            )
                        },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.ink,
                            selectedLabelColor = palette.canvas,
                            containerColor = palette.canvasHighlight,
                            labelColor = palette.inkSecondary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = palette.hairline.copy(alpha = 0.7f),
                            selectedBorderColor = palette.ink,
                        ),
                        modifier = Modifier.testTag("widget_filter_${tab.name.lowercase()}"),
                    )
                }
            }

            // List Content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when {
                    isLoading -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(
                                color = palette.ink,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = stringResource(R.string.widgets_loading),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkMuted,
                            )
                        }
                    }

                    filteredGroups.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Widgets,
                                contentDescription = null,
                                tint = palette.inkMuted,
                                modifier = Modifier.size(32.dp),
                            )
                            Text(
                                text = stringResource(
                                    if (activeFilter == WidgetFilterTab.RECENT && query.isBlank()) {
                                        R.string.widgets_picker_empty_recent
                                    } else {
                                        R.string.widgets_picker_empty
                                    }
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkMuted,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            item {
                                Text(
                                    text = stringResource(R.string.widgets_picker_section),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        letterSpacing = 0.8.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = palette.inkMuted,
                                    modifier = Modifier.padding(start = 2.dp, top = 2.dp),
                                )
                            }

                            items(filteredGroups, key = { it.packageName }) { group ->
                                AppWidgetGroupCard(
                                    group = group,
                                    selectedKeys = selectedKeys,
                                    onToggleWidget = { entry ->
                                        val existingIdx = selectedEntries.indexOfFirst {
                                            it.providerKey == entry.providerKey
                                        }
                                        if (existingIdx >= 0) {
                                            selectedEntries.removeAt(existingIdx)
                                        } else if (maxSelectable == null || selectedEntries.size < maxSelectable) {
                                            selectedEntries.add(entry)
                                        }
                                    },
                                )
                            }

                            item { Spacer(modifier = Modifier.height(12.dp)) }
                        }
                    }
                }
            }

            // Bottom Sticky Confirm Bar
            if (selectedEntries.isNotEmpty()) {
                val accentGreen = Color(0xFF2E6F52)
                Surface(
                    color = palette.sheetSurface,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.hairline.copy(alpha = 0.5f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Button(
                            onClick = { onConfirmSelection(selectedEntries.toList()) },
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (palette.isDark) palette.ink else accentGreen,
                                contentColor = if (palette.isDark) palette.canvas else Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("widget_picker_confirm_button"),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = stringResource(
                                        if (selectedEntries.size == 1) {
                                            R.string.widgets_add_selected_cta
                                        } else {
                                            R.string.widgets_add_selected_cta_plural
                                        },
                                        selectedEntries.size,
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                )
                                Text(
                                    text = stringResource(
                                        if (targetContainerLabel != null) {
                                            R.string.widgets_add_to_container_sub
                                        } else {
                                            R.string.widgets_add_to_loop_sub
                                        }
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = (if (palette.isDark) palette.canvas else Color.White).copy(alpha = 0.8f),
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
private fun AppWidgetGroupCard(
    group: AppWidgetGroup,
    selectedKeys: Set<String>,
    onToggleWidget: (AppWidgetCatalogEntry) -> Unit,
) {
    val palette = KovaTokens.palette
    val accentGreen = Color(0xFF2E6F52)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = palette.sheetSurface,
        shadowElevation = 1.5.dp,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.hairline, RoundedCornerShape(22.dp)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // App Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DrawableThumbnail(
                    drawable = group.appIconDrawable,
                    contentDescription = group.appLabel,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = group.appLabel,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "·  " + stringResource(
                        if (group.widgets.size == 1) R.string.widgets_count_one else R.string.widgets_count_many,
                        group.widgets.size,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
            }

            // Widget Rows
            group.widgets.forEachIndexed { idx, entry ->
                val isSelected = entry.providerKey in selectedKeys
                val rowBg by animateColorAsState(
                    targetValue = if (isSelected) {
                        accentGreen.copy(alpha = if (palette.isDark) 0.22f else 0.10f)
                    } else {
                        Color.Transparent
                    },
                    label = "widgetRowBg",
                )
                if (idx > 0) {
                    HorizontalDivider(
                        color = palette.hairline.copy(alpha = 0.4f),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(rowBg)
                        .clickable { onToggleWidget(entry) }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("widget_entry_${entry.providerPackage}_${idx}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.canvas)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) accentGreen else palette.hairline.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                            )
                            .padding(6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        DrawableThumbnail(
                            drawable = entry.previewDrawable ?: entry.appIconDrawable,
                            contentDescription = entry.widgetLabel,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = entry.widgetLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                            ),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = entry.cellSpanLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.inkMuted,
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) accentGreen else palette.canvas,
                        tonalElevation = 0.dp,
                        modifier = Modifier
                            .border(
                                width = 1.dp,
                                color = if (isSelected) accentGreen else palette.hairline.copy(alpha = 0.85f),
                                shape = CircleShape,
                            ),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Outlined.Check else Icons.Outlined.Add,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else palette.ink,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = stringResource(
                                    if (isSelected) R.string.widgets_added_chip else R.string.widgets_add_chip
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                color = if (isSelected) Color.White else palette.ink,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DrawableThumbnail(
    drawable: Drawable?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val palette = KovaTokens.palette
    var bitmap by remember(drawable) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(drawable) {
        bitmap = if (drawable != null) {
            withContext(Dispatchers.Default) {
                runCatching {
                    val w = drawable.intrinsicWidth.coerceIn(48, 256)
                    val h = drawable.intrinsicHeight.coerceIn(48, 256)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                    bmp
                }.getOrNull()
            }
        } else null
    }

    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(palette.hairline.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.Widgets,
                contentDescription = contentDescription,
                tint = palette.inkMuted,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

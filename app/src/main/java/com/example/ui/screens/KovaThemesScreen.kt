package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DockSlotType
import com.example.data.KovaThemeCatalog
import com.example.data.KovaThemeSpec
import com.example.data.SystemWallpaperTarget
import com.example.data.ThemeType
import com.example.ui.components.KovaPackDockIcon
import com.example.ui.components.KovaThemeBackdrop
import com.example.ui.theme.KovaTokens
import com.example.ui.theme.fontFamilyFor

private enum class ThemeFilter {
    ALL,
    COLOR,
    WALLPAPER,
    GIF,
    ANIMATED,
}

@Composable
fun KovaThemesScreen(
    activeThemeId: String,
    activeDarkMode: Boolean,
    customWallpaperPath: String,
    onBack: () -> Unit,
    onApplyTheme: (themeId: String, darkMode: Boolean) -> Unit,
    onCustomWallpaperPicked: (Uri) -> Unit,
    onClearCustomWallpaper: () -> Unit,
    onApplySystemWallpaper: (SystemWallpaperTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette
    val haptics = LocalHapticFeedback.current

    BackHandler { onBack() }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) onCustomWallpaperPicked(uri)
    }

    var selectedFilter by remember { mutableStateOf(ThemeFilter.ALL) }
    var stagedThemeId by remember(activeThemeId) { mutableStateOf(activeThemeId) }

    // Per-card calibrated Light / Dark pairing toggles (defaults active theme to current mode)
    val cardDarkStates = remember(activeThemeId, activeDarkMode) {
        mutableStateMapOf<String, Boolean>().apply {
            KovaThemeCatalog.all.forEach { spec ->
                put(spec.id, if (spec.id == activeThemeId) activeDarkMode else false)
            }
        }
    }

    val filteredThemes = remember(selectedFilter) {
        when (selectedFilter) {
            ThemeFilter.ALL -> KovaThemeCatalog.all
            ThemeFilter.COLOR -> KovaThemeCatalog.all.filter { it.type == ThemeType.COLOR }
            ThemeFilter.WALLPAPER -> KovaThemeCatalog.all.filter { it.type == ThemeType.WALLPAPER }
            ThemeFilter.GIF -> KovaThemeCatalog.all.filter { it.type == ThemeType.GIF }
            ThemeFilter.ANIMATED -> KovaThemeCatalog.all.filter { it.type == ThemeType.ANIMATED }
        }
    }

    val filterLabels = mapOf(
        ThemeFilter.ALL to stringResource(R.string.themes_filter_all),
        ThemeFilter.COLOR to stringResource(R.string.themes_filter_color),
        ThemeFilter.WALLPAPER to stringResource(R.string.themes_filter_wallpaper),
        ThemeFilter.GIF to stringResource(R.string.themes_filter_gif),
        ThemeFilter.ANIMATED to stringResource(R.string.themes_filter_animated),
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("kova_themes_screen"),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .align(Alignment.TopCenter),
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
                    modifier = Modifier.testTag("themes_back_button"),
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
                    text = stringResource(R.string.themes_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.ink,
                )
            }

            // Filter Pills Strip: All · Color · Wallpaper · GIF · Animated
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 10.dp)
                    .testTag("themes_filter_row"),
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(ThemeFilter.entries) { filter ->
                    val selected = filter == selectedFilter
                    val bg by animateColorAsState(
                        targetValue = if (selected) palette.canvasHighlight else Color.Transparent,
                        label = "filterBg",
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (selected) palette.ink.copy(alpha = 0.35f) else palette.hairline.copy(alpha = 0.8f),
                        label = "filterBorder",
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(bg)
                            .border(1.dp, borderColor, CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(bounded = true, color = palette.ink.copy(alpha = 0.08f)),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedFilter = filter
                                },
                            )
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                            .testTag("themes_filter_${filter.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = filterLabels[filter].orEmpty(),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                fontSize = 14.sp,
                            ),
                            color = if (selected) palette.ink else palette.inkSecondary,
                        )
                    }
                }
            }

            // Theme Studio Cards List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                item(key = "your_wallpaper") {
                    CustomWallpaperCard(
                        customWallpaperPath = customWallpaperPath,
                        activeThemeId = activeThemeId,
                        activeDarkMode = activeDarkMode,
                        onChoose = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onRemove = onClearCustomWallpaper,
                        onApplySystem = onApplySystemWallpaper,
                    )
                }
                items(filteredThemes, key = { it.id }) { spec ->
                    val isSelected = spec.id == stagedThemeId
                    val isCardDark = cardDarkStates[spec.id] ?: false

                    ThemeStudioCard(
                        spec = spec,
                        isSelected = isSelected,
                        isDarkMode = isCardDark,
                        onSelect = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            stagedThemeId = spec.id
                        },
                        onToggleDarkMode = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val next = !(cardDarkStates[spec.id] ?: false)
                            cardDarkStates[spec.id] = next
                            stagedThemeId = spec.id
                        },
                    )
                }
            }
        }

            // Floating "Apply Theme" Pill Button anchored cleanly above the bottom menu bar
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
            ) {
                Button(
                    onClick = {
                        val dark = cardDarkStates[stagedThemeId] ?: activeDarkMode
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onApplyTheme(stagedThemeId, dark)
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.sheetSurface,
                        contentColor = palette.ink,
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 4.dp,
                        pressedElevation = 1.dp,
                    ),
                    modifier = Modifier
                        .height(52.dp)
                        .border(
                            width = 1.dp,
                            color = palette.hairline.copy(alpha = 0.85f),
                            shape = CircleShape,
                        )
                        .testTag("apply_theme_button"),
                    contentPadding = PaddingValues(horizontal = 36.dp),
                ) {
                    Text(
                        text = stringResource(R.string.themes_apply_button),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomWallpaperCard(
    customWallpaperPath: String,
    activeThemeId: String,
    activeDarkMode: Boolean,
    onChoose: () -> Unit,
    onRemove: () -> Unit,
    onApplySystem: (SystemWallpaperTarget) -> Unit,
) {
    val palette = KovaTokens.palette
    val hasCustom = customWallpaperPath.isNotBlank()
    val activeTheme = remember(activeThemeId) { KovaThemeCatalog.findById(activeThemeId) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.canvasHighlight,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.hairline.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
            .padding(14.dp)
            .testTag("custom_wallpaper_card"),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(96.dp)
                        .height(128.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            width = 1.dp,
                            color = palette.hairline.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(16.dp),
                        )
                        .testTag("custom_wallpaper_preview"),
                    contentAlignment = Alignment.Center,
                ) {
                    if (hasCustom) {
                        KovaThemeBackdrop(
                            theme = activeTheme,
                            darkMode = activeDarkMode,
                            isThumbnail = true,
                            customWallpaperPath = customWallpaperPath,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = null,
                            tint = palette.inkMuted,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.themes_wallpaper_yours_title),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                        ),
                        color = palette.ink,
                    )
                    Text(
                        text = stringResource(
                            if (hasCustom) R.string.themes_wallpaper_yours_sub
                            else R.string.themes_wallpaper_none_set
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Button(
                            onClick = onChoose,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.ink,
                                contentColor = palette.canvasHighlight,
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("custom_wallpaper_choose_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.themes_wallpaper_choose),
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        if (hasCustom) {
                            androidx.compose.material3.TextButton(
                                onClick = onRemove,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("custom_wallpaper_remove_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.themes_wallpaper_remove),
                                    color = palette.ink,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            if (hasCustom) {
                Text(
                    text = stringResource(R.string.themes_wallpaper_system_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        SystemWallpaperTarget.HOME to stringResource(R.string.themes_wallpaper_home),
                        SystemWallpaperTarget.LOCK to stringResource(R.string.themes_wallpaper_lock),
                        SystemWallpaperTarget.BOTH to stringResource(R.string.themes_wallpaper_both),
                    ).forEach { (target, label) ->
                        OutlinedButton(
                            onClick = { onApplySystem(target) },
                            shape = CircleShape,
                            modifier = Modifier.testTag("custom_wallpaper_system_${target.name.lowercase()}"),
                        ) {
                            Text(label, color = palette.ink)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeStudioCard(
    spec: KovaThemeSpec,
    isSelected: Boolean,
    isDarkMode: Boolean,
    onSelect: () -> Unit,
    onToggleDarkMode: () -> Unit,
) {
    val palette = KovaTokens.palette
    val cardPalette = spec.palette(isDarkMode)
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) palette.ink.copy(alpha = 0.65f) else palette.hairline.copy(alpha = 0.65f),
        label = "cardBorder",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 1.5.dp else 1.dp,
        animationSpec = spring(stiffness = 500f),
        label = "cardBorderWidth",
    )

    val typeLabel = when (spec.type) {
        ThemeType.COLOR -> stringResource(R.string.themes_type_color)
        ThemeType.WALLPAPER -> stringResource(R.string.themes_type_wallpaper)
        ThemeType.GIF -> stringResource(R.string.themes_type_gif)
        ThemeType.ANIMATED -> stringResource(R.string.themes_type_animated)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.canvasHighlight,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (isSelected && !palette.isDark) 4.dp else 0.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = palette.ink.copy(alpha = 0.14f),
                spotColor = palette.ink.copy(alpha = 0.14f),
            )
            .clip(RoundedCornerShape(24.dp))
            .border(borderWidth, borderColor, RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = palette.ink.copy(alpha = 0.06f)),
                onClick = onSelect,
            )
            .padding(14.dp)
            .testTag("theme_card_${spec.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left Live Preview Thumbnail
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .border(
                        width = 1.dp,
                        color = palette.hairline.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(16.dp),
                    ),
            ) {
                KovaThemeBackdrop(
                    theme = spec,
                    darkMode = isDarkMode,
                    isThumbnail = true,
                )

                // Subtle "GIF" corner chip matching mockup
                if (spec.type == ThemeType.GIF) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(7.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.canvasHighlight.copy(alpha = 0.88f))
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.themes_badge_gif),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                letterSpacing = 0.6.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = palette.ink,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            // Right Details: Name + Light/Dark Toggle + Icon Pack + Aa Typography sample
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = spec.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = typeLabel,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = palette.inkMuted,
                            maxLines = 1,
                        )
                    }

                    // Compact calibrated Light/Dark pairing toggle (min 48dp touch target)
                    val toggleCd = stringResource(R.string.cd_theme_mode_toggle, spec.name)
                    val thumbOffset by animateDpAsState(
                        targetValue = if (isDarkMode) 16.dp else 0.dp,
                        animationSpec = spring(stiffness = 500f, dampingRatio = 0.78f),
                        label = "toggleThumb",
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(width = 40.dp, height = 24.dp)
                            .clip(CircleShape)
                            .background(palette.canvas)
                            .border(1.dp, palette.hairline.copy(alpha = 0.9f), CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onToggleDarkMode,
                            )
                            .padding(3.dp)
                            .semantics { contentDescription = toggleCd }
                            .testTag("theme_mode_toggle_${spec.id}"),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(x = thumbOffset)
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(palette.ink),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.themes_icon_pack_label),
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                        color = palette.inkSecondary,
                    )

                    // Icon pack row (mini dock icons) + divider + Aa Typography sample
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        for (slotType in DockSlotType.entries) {
                            KovaPackDockIcon(
                                slot = slotType.index,
                                style = spec.iconPack,
                                palette = cardPalette,
                                containerSize = 30.dp,
                                iconSize = 20.dp,
                                strokeDp = 1.6.dp,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .width(1.dp)
                                .height(22.dp)
                                .background(palette.hairline.copy(alpha = 0.8f)),
                        )

                        Text(
                            text = "Aa",
                            fontFamily = fontFamilyFor(spec.fontStyle),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.ink,
                        )
                    }
                }
            }
        }
    }
}

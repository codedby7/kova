package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.DockSlotType
import com.example.data.IconPackStyle
import com.example.system.LauncherIntents
import com.example.ui.theme.KovaPalette

/**
 * Renders one of the 4 dock glyphs styled with the theme's bundled icon pack:
 * Outline, Filled, Ceramic, or Monochrome.
 */
@Composable
fun KovaPackDockIcon(
    slot: Int,
    style: IconPackStyle,
    palette: KovaPalette,
    containerSize: Dp,
    iconSize: Dp,
    strokeDp: Dp = 2.0.dp,
    modifier: Modifier = Modifier,
) {
    val corner = containerSize * 0.28f
    val shape = RoundedCornerShape(corner)

    when (style) {
        IconPackStyle.DEFAULT -> {
            val context = LocalContext.current
            val slotType = DockSlotType.entries.firstOrNull { it.index == slot }
            val resolvedPkg = remember(slotType, context) {
                slotType?.let { LauncherIntents.resolveBuiltInPackage(context, it) }
            }
            if (resolvedPkg != null) {
                DefaultPackageIcon(
                    packageName = resolvedPkg,
                    size = iconSize * 1.05f,
                    tint = palette.ink,
                    modifier = modifier,
                )
            } else {
                val fallbackIcon = when (slotType) {
                    DockSlotType.PHONE -> Icons.Rounded.Call
                    DockSlotType.MESSAGES -> Icons.Rounded.ChatBubble
                    DockSlotType.NOTES -> Icons.Rounded.StickyNote2
                    DockSlotType.CAMERA, null -> Icons.Rounded.PhotoCamera
                }
                Box(
                    modifier = modifier
                        .size(containerSize)
                        .clip(shape)
                        .background(palette.accent.copy(alpha = if (palette.isDark) 0.22f else 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(iconSize * 0.65f),
                    )
                }
            }
        }

        IconPackStyle.OUTLINE -> {
            Box(
                modifier = modifier.size(containerSize),
                contentAlignment = Alignment.Center,
            ) {
                DockGlyphBySlot(
                    slot = slot,
                    color = palette.ink.copy(alpha = 0.90f),
                    iconSize = iconSize,
                    strokeDp = strokeDp,
                )
            }
        }

        IconPackStyle.FILLED -> {
            val badgeBg = if (palette.isDark) palette.ink.copy(alpha = 0.92f) else palette.accent
            val glyphColor = if (palette.isDark) palette.canvas else palette.canvasHighlight
            Box(
                modifier = modifier
                    .size(containerSize)
                    .clip(shape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                DockGlyphBySlot(
                    slot = slot,
                    color = glyphColor,
                    iconSize = iconSize * 0.72f,
                    strokeDp = strokeDp,
                )
            }
        }

        IconPackStyle.CERAMIC -> {
            val tileBg = palette.canvasHighlight.copy(alpha = if (palette.isDark) 0.90f else 0.96f)
            Box(
                modifier = modifier
                    .size(containerSize)
                    .shadow(elevation = if (palette.isDark) 0.dp else 1.5.dp, shape = shape, clip = false)
                    .clip(shape)
                    .background(tileBg)
                    .border(1.dp, palette.hairline.copy(alpha = 0.65f), shape),
                contentAlignment = Alignment.Center,
            ) {
                DockGlyphBySlot(
                    slot = slot,
                    color = palette.ink.copy(alpha = 0.88f),
                    iconSize = iconSize * 0.72f,
                    strokeDp = strokeDp,
                )
            }
        }

        IconPackStyle.MONOCHROME -> {
            Box(
                modifier = modifier.size(containerSize),
                contentAlignment = Alignment.Center,
            ) {
                DockGlyphBySlot(
                    slot = slot,
                    color = palette.inkSecondary.copy(alpha = 0.78f),
                    iconSize = iconSize * 0.94f,
                    strokeDp = strokeDp * 0.9f,
                )
            }
        }
    }
}

@Composable
fun KovaDockItemIcon(
    item: com.example.data.DockItem,
    installedApp: com.example.data.InstalledApp?,
    style: IconPackStyle,
    palette: KovaPalette,
    containerSize: Dp,
    iconSize: Dp,
    strokeDp: Dp = 2.0.dp,
    modifier: Modifier = Modifier,
) {
    val builtIn = item.builtInType
    if (builtIn != null) {
        KovaPackDockIcon(
            slot = builtIn.index,
            style = style,
            palette = palette,
            containerSize = containerSize,
            iconSize = iconSize,
            strokeDp = strokeDp,
            modifier = modifier,
        )
        return
    }

    val corner = containerSize * 0.28f
    val shape = RoundedCornerShape(corner)
    val fallbackApp = installedApp ?: com.example.data.InstalledApp(
        label = item.packageName?.substringAfterLast('.')?.replaceFirstChar { it.uppercase() } ?: "App",
        packageName = item.packageName.orEmpty(),
        activityName = "",
    )

    when (style) {
        IconPackStyle.DEFAULT -> {
            Box(
                modifier = modifier.size(containerSize),
                contentAlignment = Alignment.Center,
            ) {
                DefaultPackageIcon(
                    packageName = fallbackApp.packageName,
                    size = iconSize * 1.05f,
                    tint = palette.ink,
                )
            }
        }

        IconPackStyle.OUTLINE -> {
            Box(
                modifier = modifier.size(containerSize),
                contentAlignment = Alignment.Center,
            ) {
                KovaAppGlyph(
                    app = fallbackApp,
                    tint = palette.ink.copy(alpha = 0.90f),
                    hairline = palette.hairline,
                    size = iconSize * 0.92f,
                )
            }
        }

        IconPackStyle.FILLED -> {
            val badgeBg = if (palette.isDark) palette.ink.copy(alpha = 0.92f) else palette.accent
            val glyphColor = if (palette.isDark) palette.canvas else palette.canvasHighlight
            Box(
                modifier = modifier
                    .size(containerSize)
                    .clip(shape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                KovaAppGlyph(
                    app = fallbackApp,
                    tint = glyphColor,
                    hairline = glyphColor.copy(alpha = 0.45f),
                    size = iconSize * 0.68f,
                )
            }
        }

        IconPackStyle.CERAMIC -> {
            val tileBg = palette.canvasHighlight.copy(alpha = if (palette.isDark) 0.90f else 0.96f)
            Box(
                modifier = modifier
                    .size(containerSize)
                    .shadow(elevation = if (palette.isDark) 0.dp else 1.5.dp, shape = shape, clip = false)
                    .clip(shape)
                    .background(tileBg)
                    .border(1.dp, palette.hairline.copy(alpha = 0.65f), shape),
                contentAlignment = Alignment.Center,
            ) {
                KovaAppGlyph(
                    app = fallbackApp,
                    tint = palette.ink.copy(alpha = 0.88f),
                    hairline = palette.hairline,
                    size = iconSize * 0.68f,
                )
            }
        }

        IconPackStyle.MONOCHROME -> {
            Box(
                modifier = modifier.size(containerSize),
                contentAlignment = Alignment.Center,
            ) {
                KovaAppGlyph(
                    app = fallbackApp,
                    tint = palette.inkSecondary.copy(alpha = 0.78f),
                    hairline = palette.hairline,
                    size = iconSize * 0.88f,
                )
            }
        }
    }
}

@Composable
private fun DockGlyphBySlot(
    slot: Int,
    color: androidx.compose.ui.graphics.Color,
    iconSize: Dp,
    strokeDp: Dp,
) {
    when (slot) {
        0 -> KovaPhoneIcon(color = color, modifier = Modifier.size(iconSize), strokeDp = strokeDp)
        1 -> KovaMessagesIcon(color = color, modifier = Modifier.size(iconSize), strokeDp = strokeDp)
        2 -> KovaNotesIcon(color = color, modifier = Modifier.size(iconSize), strokeDp = strokeDp)
        else -> KovaCameraIcon(color = color, modifier = Modifier.size(iconSize), strokeDp = strokeDp)
    }
}

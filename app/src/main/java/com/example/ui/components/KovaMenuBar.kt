package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.KovaTokens

enum class KovaMenuTab {
    HOME,
    APPS,
    THEMES,
    SETTINGS,
}

/**
 * Clean Kova bottom dock menu bar providing direct one-tap navigation
 * between Home, Apps Drawer, Theme Studio, and General Settings without any hub app.
 */
@Composable
fun KovaMenuBar(
    activeTab: KovaMenuTab,
    onSelectTab: (KovaMenuTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette

    Surface(
        color = palette.sheetSurface,
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("kova_menu_bar"),
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = palette.hairline.copy(alpha = 0.65f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MenuBarItem(
                    label = stringResource(R.string.nav_home),
                    selected = activeTab == KovaMenuTab.HOME,
                    activeIcon = Icons.Rounded.Home,
                    inactiveIcon = Icons.Outlined.Home,
                    onClick = { onSelectTab(KovaMenuTab.HOME) },
                    testTag = "menu_tab_home",
                )
                MenuBarItem(
                    label = stringResource(R.string.nav_apps),
                    selected = activeTab == KovaMenuTab.APPS,
                    activeIcon = Icons.Rounded.Apps,
                    inactiveIcon = Icons.Outlined.Apps,
                    onClick = { onSelectTab(KovaMenuTab.APPS) },
                    testTag = "menu_tab_apps",
                )
                MenuBarItem(
                    label = stringResource(R.string.nav_themes),
                    selected = activeTab == KovaMenuTab.THEMES,
                    activeIcon = Icons.Rounded.Palette,
                    inactiveIcon = Icons.Outlined.Palette,
                    onClick = { onSelectTab(KovaMenuTab.THEMES) },
                    testTag = "menu_tab_themes",
                )
                MenuBarItem(
                    label = stringResource(R.string.nav_settings),
                    selected = activeTab == KovaMenuTab.SETTINGS,
                    activeIcon = Icons.Rounded.Tune,
                    inactiveIcon = Icons.Outlined.Tune,
                    onClick = { onSelectTab(KovaMenuTab.SETTINGS) },
                    testTag = "menu_tab_settings",
                )
            }
        }
    }
}

@Composable
private fun MenuBarItem(
    label: String,
    selected: Boolean,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
) {
    val palette = KovaTokens.palette
    val pillBg by animateColorAsState(
        targetValue = if (selected) palette.ink.copy(alpha = 0.10f) else Color.Transparent,
        label = "menuPillBg",
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) palette.ink else palette.inkMuted,
        label = "menuTint",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = palette.ink.copy(alpha = 0.1f)),
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(pillBg)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (selected) activeIcon else inactiveIcon,
                contentDescription = label,
                tint = contentTint,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                letterSpacing = 0.2.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = contentTint,
            maxLines = 1,
        )
    }
}

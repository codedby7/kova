package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.WeatherInfo
import com.example.data.WidgetContainerLayout
import com.example.data.WidgetContainerSlot
import com.example.data.WidgetSlotItem
import com.example.system.KovaWidgetHostManager
import com.example.ui.theme.KovaTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val CAROUSEL_HEIGHT = 176.dp
private val CONTAINER_GUTTER = 8.dp
private val CONTAINER_CORNER = 22.dp

/**
 * Infinite looping top carousel where slide 0 is ALWAYS the fixed Kova
 * Time, Date & Weather hero widget, followed only by user-added real Android
 * app widget containers (Single Hero, Dual Split, Triple Cluster with 8.dp gutters).
 */
@Composable
fun TopWidgetCarousel(
    nowMillis: Long,
    use24HourClock: Boolean,
    weather: WeatherInfo,
    onWeatherClick: () -> Unit,
    containers: List<WidgetContainerSlot>,
    widgetHostManager: KovaWidgetHostManager?,
    onOpenWidgetManager: () -> Unit,
    onAddWidgetToContainer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val visibleContainers = remember(containers, widgetHostManager) {
        if (widgetHostManager == null) emptyList()
        else containers.filter { it.isVisible && it.items.isNotEmpty() }
    }

    if (visibleContainers.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(CAROUSEL_HEIGHT)
                .testTag("top_widget_carousel"),
            contentAlignment = Alignment.Center,
        ) {
            TimeDateWeatherWidget(
                nowMillis = nowMillis,
                use24HourClock = use24HourClock,
                weather = weather,
                onWeatherClick = onWeatherClick,
            )
        }
        return
    }

    val realCount = 1 + visibleContainers.size
    val startPage = remember(realCount) {
        val mid = Int.MAX_VALUE / 2
        mid - (mid % realCount)
    }
    val pagerState = rememberPagerState(
        initialPage = startPage,
        pageCount = { Int.MAX_VALUE },
    )

    HorizontalPager(
        state = pagerState,
        modifier = modifier
            .fillMaxWidth()
            .height(CAROUSEL_HEIGHT)
            .testTag("top_widget_carousel"),
        verticalAlignment = Alignment.CenterVertically,
    ) { page ->
        val slotIndex = ((page % realCount) + realCount) % realCount
        if (slotIndex == 0) {
            TimeDateWeatherWidget(
                nowMillis = nowMillis,
                use24HourClock = use24HourClock,
                weather = weather,
                onWeatherClick = onWeatherClick,
            )
        } else {
            val slot = visibleContainers[slotIndex - 1]
            WidgetContainerPage(
                container = slot,
                widgetHostManager = widgetHostManager!!,
                onOpenWidgetManager = onOpenWidgetManager,
                onAddWidgetToContainer = onAddWidgetToContainer,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
            )
        }
    }
}

@Composable
private fun TimeDateWeatherWidget(
    nowMillis: Long,
    use24HourClock: Boolean,
    weather: WeatherInfo,
    onWeatherClick: () -> Unit,
) {
    val palette = KovaTokens.palette
    val timeText = remember(nowMillis, use24HourClock) {
        val pattern = if (use24HourClock) "HH:mm" else "h:mm"
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis) {
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date(nowMillis))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = timeText,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 68.sp,
                lineHeight = 72.sp,
                fontWeight = FontWeight.Normal,
                fontFeatureSettings = "tnum",
            ),
            color = palette.ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("widget_clock_time"),
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = dateText,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 20.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = (-0.2).sp,
            ),
            color = palette.ink.copy(alpha = 0.88f),
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("widget_clock_date"),
        )

        Spacer(modifier = Modifier.height(4.dp))

        val weatherCd = stringResource(R.string.cd_weather_icon)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true, color = palette.ink.copy(alpha = 0.12f)),
                    onClick = onWeatherClick,
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("widget_weather_row"),
        ) {
            KovaWeatherIcon(
                condition = weather.condition,
                color = palette.inkSecondary,
                modifier = Modifier
                    .size(21.dp)
                    .semantics { contentDescription = weatherCd },
            )
            Spacer(modifier = Modifier.width(6.dp))
            val baseWeatherLabel = when {
                weather.hasData -> "${weather.temperatureC}° ${weather.cityName}"
                weather.isLoading -> weather.cityName
                else -> stringResource(R.string.widget_weather_unavailable)
            }
            val weatherLabel = if (weather.hasData && weather.isFromCache) {
                "$baseWeatherLabel · ${stringResource(R.string.widget_weather_cached)}"
            } else {
                baseWeatherLabel
            }
            Text(
                text = weatherLabel,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = palette.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WidgetContainerPage(
    container: WidgetContainerSlot,
    widgetHostManager: KovaWidgetHostManager,
    onOpenWidgetManager: () -> Unit,
    onAddWidgetToContainer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val slotCount = container.layout.maxItems
    if (container.layout == WidgetContainerLayout.SINGLE_HERO) {
        val item = container.items.firstOrNull()
        Box(modifier = modifier.fillMaxSize()) {
            if (item != null) {
                AndroidAppWidgetHostTile(
                    item = item,
                    widgetHostManager = widgetHostManager,
                    onUnavailableClick = onOpenWidgetManager,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                EmptySubWidgetSlot(
                    onClick = { onAddWidgetToContainer(container.id) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        return
    }

    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(CONTAINER_GUTTER),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (index in 0 until slotCount) {
            val item = container.items.getOrNull(index)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            ) {
                if (item != null) {
                    AndroidAppWidgetHostTile(
                        item = item,
                        widgetHostManager = widgetHostManager,
                        onUnavailableClick = onOpenWidgetManager,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    EmptySubWidgetSlot(
                        onClick = { onAddWidgetToContainer(container.id) },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun AndroidAppWidgetHostTile(
    item: WidgetSlotItem,
    widgetHostManager: KovaWidgetHostManager,
    onUnavailableClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette
    val providerInfo = remember(item.appWidgetId, item.providerPackage, item.providerClass) {
        widgetHostManager.getAppWidgetInfo(item.appWidgetId)
            ?: widgetHostManager.findProviderInfo(item.providerPackage, item.providerClass)
    }

    if (providerInfo == null) {
        Surface(
            shape = RoundedCornerShape(CONTAINER_CORNER),
            color = palette.sheetSurface,
            shadowElevation = 2.dp,
            tonalElevation = 0.dp,
            modifier = modifier
                .clip(RoundedCornerShape(CONTAINER_CORNER))
                .border(1.dp, palette.hairline, RoundedCornerShape(CONTAINER_CORNER))
                .clickable(onClick = onUnavailableClick)
                .testTag("widget_unavailable_${item.id}"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Widgets,
                    contentDescription = null,
                    tint = palette.inkMuted,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = item.label.ifBlank { stringResource(R.string.widgets_unavailable) },
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.widgets_unavailable),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = palette.inkMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }

    Surface(
        shape = RoundedCornerShape(CONTAINER_CORNER),
        color = palette.sheetSurface,
        shadowElevation = 2.dp,
        tonalElevation = 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(CONTAINER_CORNER))
            .border(1.dp, palette.hairline, RoundedCornerShape(CONTAINER_CORNER))
            .testTag("hosted_widget_${item.appWidgetId}"),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
        ) {
            val widthDp = maxWidth.value.toInt().coerceAtLeast(56)
            val heightDp = maxHeight.value.toInt().coerceAtLeast(56)

            key(item.appWidgetId) {
                AndroidView(
                    factory = { viewCtx ->
                        widgetHostManager.createHostView(
                            viewContext = viewCtx,
                            appWidgetId = item.appWidgetId,
                            info = providerInfo,
                            widthDp = widthDp,
                            heightDp = heightDp,
                        ) ?: android.widget.FrameLayout(viewCtx)
                    },
                    update = { view ->
                        if (view is android.appwidget.AppWidgetHostView) {
                            widgetHostManager.updateHostViewSize(view, widthDp, heightDp)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun EmptySubWidgetSlot(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette
    val borderColor = palette.hairline.copy(alpha = 0.9f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(CONTAINER_CORNER))
            .background(palette.canvasHighlight.copy(alpha = 0.4f))
            .clickable(onClick = onClick)
            .testTag("empty_sub_widget_slot"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRoundRect(
                color = borderColor,
                cornerRadius = CornerRadius(CONTAINER_CORNER.toPx(), CONTAINER_CORNER.toPx()),
                style = Stroke(
                    width = 1.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                ),
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.widgets_slot_empty_add),
                tint = palette.inkMuted,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(R.string.widgets_slot_empty_add),
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkMuted,
            )
        }
    }
}

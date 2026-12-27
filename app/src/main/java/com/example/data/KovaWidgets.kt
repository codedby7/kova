package com.example.data

import android.appwidget.AppWidgetProviderInfo
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Immutable
import java.util.UUID

enum class WidgetContainerLayout(val maxItems: Int) {
    SINGLE_HERO(1),
    DUAL_SPLIT(2),
    TRIPLE_CLUSTER(3);

    companion object {
        fun fromName(name: String?): WidgetContainerLayout =
            entries.firstOrNull { it.name == name } ?: SINGLE_HERO
    }
}

enum class WidgetFilterTab {
    ALL,
    INSTALLED,
    SYSTEM,
    RECENT,
}

@Immutable
data class WidgetSlotItem(
    val id: String = UUID.randomUUID().toString(),
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val label: String,
    val minWidthDp: Int = 110,
    val minHeightDp: Int = 110,
) {
    val providerKey: String
        get() = "$providerPackage/$providerClass"
}

@Immutable
data class WidgetContainerSlot(
    val id: String = UUID.randomUUID().toString(),
    val layout: WidgetContainerLayout = WidgetContainerLayout.SINGLE_HERO,
    val items: List<WidgetSlotItem> = emptyList(),
    val isVisible: Boolean = true,
) {
    val remainingCapacity: Int
        get() = (layout.maxItems - items.size).coerceAtLeast(0)
}

@Immutable
data class AppWidgetCatalogEntry(
    val providerInfo: AppWidgetProviderInfo,
    val providerPackage: String,
    val providerClass: String,
    val appLabel: String,
    val widgetLabel: String,
    val cellSpanLabel: String,
    val minWidthDp: Int,
    val minHeightDp: Int,
    val isSystemApp: Boolean,
    val previewDrawable: Drawable?,
    val appIconDrawable: Drawable?,
) {
    val providerKey: String
        get() = "$providerPackage/$providerClass"
}

@Immutable
data class AppWidgetGroup(
    val packageName: String,
    val appLabel: String,
    val appIconDrawable: Drawable?,
    val isSystemApp: Boolean,
    val widgets: List<AppWidgetCatalogEntry>,
)

enum class WidgetPlacementTarget {
    TOP_LOOP,
    HOME_CANVAS,
}

@Immutable
data class HomeCanvasWidget(
    val id: String = UUID.randomUUID().toString(),
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val label: String,
    val defaultWidthDp: Int = 220,
    val defaultHeightDp: Int = 110,
    val widthDp: Int = defaultWidthDp,
    val heightDp: Int = defaultHeightDp,
    val xDp: Float? = null,
    val yDp: Float? = null,
)


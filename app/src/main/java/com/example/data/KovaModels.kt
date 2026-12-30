package com.example.data

import androidx.compose.runtime.Immutable

enum class WeatherCondition {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    SNOW,
    STORM,
}

@Immutable
data class WeatherInfo(
    val cityName: String,
    val temperatureC: Int,
    val condition: WeatherCondition,
    val isLoading: Boolean = false,
    val hasData: Boolean = false,
    val errorMessage: String? = null,
    val fetchedAtMillis: Long = 0L,
    val isFromCache: Boolean = false,
)

/** Hourly forecast fetched while online, persisted locally for offline use. */
@Immutable
data class CachedWeatherForecast(
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val fetchedAtMillis: Long,
    val utcOffsetSeconds: Int,
    val timesMillis: List<Long>,
    val temperaturesC: List<Double>,
    val weatherCodes: List<Int>,
    val isDay: List<Boolean>,
    val currentTemperatureC: Int? = null,
    val currentWeatherCode: Int? = null,
    val currentIsDay: Boolean = true,
) {
    fun isExpiredAt(epochMillis: Long): Boolean =
        timesMillis.isNotEmpty() && epochMillis > timesMillis.last() + 60L * 60L * 1000L

    fun weatherInfoAt(epochMillis: Long, isFromCache: Boolean = true): WeatherInfo? {
        val curTemp = currentTemperatureC
        val curCode = currentWeatherCode
        val useCurrent = curTemp != null &&
            curCode != null &&
            epochMillis - fetchedAtMillis in 0 until 15L * 60L * 1000L
        if (useCurrent) {
            return WeatherInfo(
                cityName = cityName,
                temperatureC = curTemp,
                condition = mapWmoCodeToCondition(curCode, currentIsDay),
                isLoading = false,
                hasData = true,
                errorMessage = null,
                fetchedAtMillis = fetchedAtMillis,
                isFromCache = isFromCache,
            )
        }
        if (timesMillis.isEmpty() || temperaturesC.isEmpty()) return null
        val lastIndex = timesMillis.indexOfLast { it <= epochMillis }
        val index = if (lastIndex < 0) 0 else lastIndex
        val temp = temperaturesC.getOrNull(index) ?: return null
        val code = weatherCodes.getOrNull(index) ?: 0
        val day = isDay.getOrNull(index) ?: true
        return WeatherInfo(
            cityName = cityName,
            temperatureC = temp.toInt(),
            condition = mapWmoCodeToCondition(code, day),
            isLoading = false,
            hasData = true,
            errorMessage = null,
            fetchedAtMillis = fetchedAtMillis,
            isFromCache = isFromCache,
        )
    }
}

@Immutable
data class CityLocation(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
)

@Immutable
data class FocusRoutine(
    val title: String = "Deep Writing",
    val totalMinutes: Int = 45,
    val remainingSeconds: Long = 45L * 60L,
    val isRunning: Boolean = false,
    val endTimestampMs: Long = 0L,
) {
    val progress: Float
        get() {
            val total = (totalMinutes * 60L).coerceAtLeast(1L)
            return ((total - remainingSeconds).toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }
}

@Immutable
data class MediaPlaybackState(
    val title: String = "",
    val artist: String = "",
    val isPlaying: Boolean = false,
    val hasActiveSession: Boolean = false,
    val listenerEnabled: Boolean = false,
)

enum class DockSlotType(val index: Int) {
    PHONE(0),
    MESSAGES(1),
    CAMERA(3),
}

@Immutable
data class InstalledApp(
    val label: String,
    val packageName: String,
    val activityName: String,
    val osCategory: Int = -1,
    val category: AppCategory = AppCategory.MORE,
)

@Immutable
data class LauncherSettings(
    val darkTheme: Boolean = false,
    val use24HourClock: Boolean = true,
    val showGestureHints: Boolean = false,
    val cityName: String = "Jaipur",
    val latitude: Double = 26.9124,
    val longitude: Double = 75.7873,
    val homeDockItems: List<DockItem> = DockItem.defaults,
    val autoGroupApps: Boolean = true,
    val showCategoryLabels: Boolean = true,
    val showFrequentRow: Boolean = true,
    val defaultDrawerViewMode: DrawerViewMode = DrawerViewMode.CATEGORIES,
    val categoryNavStyle: CategoryNavStyle = CategoryNavStyle.LABELED,
    val hiddenCategories: Set<String> = emptySet(),
    val deletedCategories: Set<String> = emptySet(),
    val hiddenAppPackages: Set<String> = emptySet(),
    val categoryOrder: List<String> = emptyList(),
    val categoryRenames: Map<String, String> = emptyMap(),
    val categoryIcons: Map<String, String> = emptyMap(),
    val containerAddedApps: Map<String, Set<String>> = emptyMap(),
    val containerRemovedApps: Map<String, Set<String>> = emptyMap(),
    val customContainers: List<CustomContainer> = emptyList(),
    val recentPackages: List<String> = emptyList(),
    val launchCounts: Map<String, Int> = emptyMap(),
    val activeThemeId: String = KovaThemeCatalog.DEFAULT_THEME_ID,
    val customWallpaperPath: String = "",
    val mindfulPauseEnabled: Boolean = true,
    val mindfulPauseMessage: String = "",
    val pausedCategories: Set<String> = emptySet(),
    val categoryLimitsMinutes: Map<String, Int> = emptyMap(),
    val appLimitsMinutes: Map<String, Int> = emptyMap(),
    val pausedApps: Set<String> = emptySet(),
    val gestureAssignments: Map<String, String> = KovaGestureCatalog.defaultAssignments,
    val drawGestureAppPackage: String = "",
    val drawShortcuts: List<DrawShortcut> = emptyList(),
    val hapticFeedbackOnGesture: Boolean = true,
    val gestureConflictDetection: Boolean = true,
    val hasSeenDefaultLauncherPrompt: Boolean = false,
    val widgetContainers: List<WidgetContainerSlot> = emptyList(),
    val homeCanvasWidgets: List<HomeCanvasWidget> = emptyList(),
) {
    companion object {
        /**
         * Preset limits shipped by older versions. Kept ONLY so installs
         * that still store exactly these values (i.e. never customised
         * them) can be migrated to "no limits"; never applied as a
         * default for new installs.
         */
        val legacyDefaultCategoryLimits: Map<String, Int> = mapOf(
            "productivity" to 120,
            "communication" to 45,
            "media" to 60,
            "utilities" to 60,
        )
    }
}

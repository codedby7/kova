package com.example.system

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import androidx.compose.runtime.Immutable
import com.example.data.AppCategory
import com.example.data.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class WellbeingCategory(
    val id: String,
    val displayName: String,
    val shortName: String,
) {
    PRODUCTIVITY("productivity", "Productivity", "Productivity"),
    SOCIAL("communication", "Social & Chat", "Social"),
    MEDIA("media", "Media & Audio", "Media"),
    UTILITIES("utilities", "Tools & Utilities", "Tools");

    companion object {
        fun fromAppCategory(category: AppCategory): WellbeingCategory = when (category) {
            AppCategory.PRODUCTIVITY -> PRODUCTIVITY
            AppCategory.COMMUNICATION -> SOCIAL
            AppCategory.MEDIA, AppCategory.GAMES -> MEDIA
            AppCategory.UTILITIES, AppCategory.FINANCE, AppCategory.MORE, AppCategory.FREQUENT -> UTILITIES
        }

        fun fromId(id: String): WellbeingCategory? = entries.firstOrNull { it.id == id }
    }
}

@Immutable
data class CategoryUsageEntry(
    val category: WellbeingCategory,
    val durationMillis: Long,
    val limitMinutes: Int, // 0 means no limit
    val pauseActive: Boolean,
) {
    val durationMinutes: Int get() = (durationMillis / 60_000L).toInt()
    val isOverLimit: Boolean get() = limitMinutes > 0 && durationMillis >= limitMinutes * 60_000L
}

@Immutable
data class AppUsageEntry(
    val app: InstalledApp,
    val wellbeingCategory: WellbeingCategory,
    val durationMillis: Long,
    val limitMinutes: Int, // 0 means no per-app limit
    val pauseActive: Boolean,
) {
    val isOverLimit: Boolean get() = limitMinutes > 0 && durationMillis >= limitMinutes * 60_000L
}

@Immutable
data class DailyUsagePoint(
    val dayLabel: String,
    val durationMillis: Long,
)

@Immutable
data class WellbeingSnapshot(
    val hasPermission: Boolean = false,
    val isLoading: Boolean = false,
    val todayTotalMillis: Long = 0L,
    val yesterdayTotalMillis: Long = 0L,
    val categories: List<CategoryUsageEntry> = WellbeingCategory.entries.map {
        CategoryUsageEntry(category = it, durationMillis = 0L, limitMinutes = 0, pauseActive = false)
    },
    val apps: List<AppUsageEntry> = emptyList(),
    val weeklyTrend: List<DailyUsagePoint> = emptyList(),
)

object DigitalWellbeingManager {

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun resolveWellbeingCategory(
        app: InstalledApp,
        settingsAddedApps: Map<String, Set<String>>,
    ): WellbeingCategory {
        // Respect manual user overrides in the core containers if present
        for (cat in WellbeingCategory.entries) {
            if (app.packageName in settingsAddedApps[cat.id].orEmpty()) {
                return cat
            }
        }
        return WellbeingCategory.fromAppCategory(app.category)
    }

    suspend fun loadSnapshot(
        context: Context,
        installedApps: List<InstalledApp>,
        pausedCategories: Set<String>,
        categoryLimitsMinutes: Map<String, Int>,
        pausedApps: Set<String>,
        appLimitsMinutes: Map<String, Int>,
        mindfulPauseEnabled: Boolean,
        settingsAddedApps: Map<String, Set<String>>,
    ): WellbeingSnapshot = withContext(Dispatchers.IO) {
        val granted = hasUsageStatsPermission(context)
        if (!granted) {
            val emptyCats = WellbeingCategory.entries.map { cat ->
                CategoryUsageEntry(
                    category = cat,
                    durationMillis = 0L,
                    limitMinutes = categoryLimitsMinutes[cat.id] ?: 0,
                    pauseActive = mindfulPauseEnabled && cat.id in pausedCategories,
                )
            }
            val appEntries = installedApps.map { app ->
                val wbCat = resolveWellbeingCategory(app, settingsAddedApps)
                val limit = appLimitsMinutes[app.packageName] ?: 0
                AppUsageEntry(
                    app = app,
                    wellbeingCategory = wbCat,
                    durationMillis = 0L,
                    limitMinutes = limit,
                    pauseActive = mindfulPauseEnabled && app.packageName in pausedApps,
                )
            }.sortedWith(
                compareByDescending<AppUsageEntry> { it.limitMinutes > 0 }
                    .thenByDescending { it.pauseActive }
                    .thenBy { it.app.label.lowercase() },
            )
            return@withContext WellbeingSnapshot(
                hasPermission = false,
                isLoading = false,
                categories = emptyCats,
                apps = appEntries,
            )
        }

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext WellbeingSnapshot(hasPermission = false)

        val selfPkg = context.packageName
        val appByPkg = installedApps.associateBy { it.packageName }

        val now = System.currentTimeMillis()
        val startOfToday = startOfDayMillis(now, offsetDays = 0)
        val startOfYesterday = startOfDayMillis(now, offsetDays = -1)

        val todayByPkg = queryForegroundDurations(usm, startOfToday, now, selfPkg, appByPkg.keys)
        val yesterdayByPkg = queryForegroundDurations(usm, startOfYesterday, startOfToday, selfPkg, appByPkg.keys)

        val categoryTotals = mutableMapOf<WellbeingCategory, Long>()
        WellbeingCategory.entries.forEach { categoryTotals[it] = 0L }

        for ((pkg, ms) in todayByPkg) {
            val app = appByPkg[pkg] ?: continue
            val wbCat = resolveWellbeingCategory(app, settingsAddedApps)
            categoryTotals[wbCat] = (categoryTotals[wbCat] ?: 0L) + ms
        }

        val todayTotal = categoryTotals.values.sum()
        var yesterdayTotal = 0L
        for ((pkg, ms) in yesterdayByPkg) {
            if (pkg in appByPkg) yesterdayTotal += ms
        }

        val categoryEntries = WellbeingCategory.entries.map { cat ->
            val duration = categoryTotals[cat] ?: 0L
            val limitMins = categoryLimitsMinutes[cat.id] ?: 0
            val overLimit = limitMins > 0 && duration >= limitMins * 60_000L
            CategoryUsageEntry(
                category = cat,
                durationMillis = duration,
                limitMinutes = limitMins,
                pauseActive = mindfulPauseEnabled && (cat.id in pausedCategories || overLimit),
            )
        }

        // Last 7 days daily trend (oldest -> today)
        val dayFmt = SimpleDateFormat("EEEEE", Locale.getDefault())
        val weeklyTrend = (-6..0).map { dayOffset ->
            val dayStart = startOfDayMillis(now, offsetDays = dayOffset)
            val dayEnd = if (dayOffset == 0) now else startOfDayMillis(now, offsetDays = dayOffset + 1)
            val totalForDay = if (dayOffset == 0) {
                todayTotal
            } else if (dayOffset == -1) {
                yesterdayTotal
            } else {
                queryForegroundDurations(usm, dayStart, dayEnd, selfPkg, appByPkg.keys)
                    .filterKeys { it in appByPkg }
                    .values
                    .sum()
            }
            DailyUsagePoint(
                dayLabel = dayFmt.format(Date(dayStart)),
                durationMillis = totalForDay,
            )
        }

        val appEntries = installedApps.map { app ->
            val duration = todayByPkg[app.packageName] ?: 0L
            val wbCat = resolveWellbeingCategory(app, settingsAddedApps)
            val limit = appLimitsMinutes[app.packageName] ?: 0
            val overLimit = limit > 0 && duration >= limit * 60_000L
            AppUsageEntry(
                app = app,
                wellbeingCategory = wbCat,
                durationMillis = duration,
                limitMinutes = limit,
                pauseActive = mindfulPauseEnabled && (app.packageName in pausedApps || overLimit),
            )
        }.sortedWith(
            compareByDescending<AppUsageEntry> { it.durationMillis }
                .thenByDescending { it.limitMinutes > 0 }
                .thenByDescending { it.pauseActive }
                .thenBy { it.app.label.lowercase() },
        )

        WellbeingSnapshot(
            hasPermission = true,
            isLoading = false,
            todayTotalMillis = todayTotal,
            yesterdayTotalMillis = yesterdayTotal,
            categories = categoryEntries,
            apps = appEntries,
            weeklyTrend = weeklyTrend,
        )
    }

    private fun queryForegroundDurations(
        usm: UsageStatsManager,
        startMillis: Long,
        endMillis: Long,
        selfPkg: String,
        trackedPackages: Set<String>,
    ): Map<String, Long> {
        if (endMillis <= startMillis) return emptyMap()
        val totals = mutableMapOf<String, Long>()
        val activeStarts = mutableMapOf<String, Long>()

        val events = runCatching { usm.queryEvents(startMillis, endMillis) }.getOrNull()
        val event = UsageEvents.Event()
        if (events != null) {
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                if (pkg == selfPkg || pkg !in trackedPackages) continue
                val type = event.eventType
                val isResume = type == UsageEvents.Event.ACTIVITY_RESUMED ||
                    @Suppress("DEPRECATION") (type == UsageEvents.Event.MOVE_TO_FOREGROUND)
                val isPause = type == UsageEvents.Event.ACTIVITY_PAUSED ||
                    @Suppress("DEPRECATION") (type == UsageEvents.Event.MOVE_TO_BACKGROUND)
                if (isResume) {
                    activeStarts[pkg] = event.timeStamp
                } else if (isPause) {
                    val started = activeStarts.remove(pkg) ?: continue
                    val delta = (event.timeStamp - started).coerceAtLeast(0L)
                    if (delta in 1L..14_400_000L) {
                        totals[pkg] = (totals[pkg] ?: 0L) + delta
                    }
                }
            }
            // Close still-resumed sessions at endMillis (cap to 2h to avoid stuck events)
            for ((pkg, started) in activeStarts) {
                val delta = (endMillis - started).coerceIn(0L, 7_200_000L)
                if (delta > 0L) {
                    totals[pkg] = (totals[pkg] ?: 0L) + delta
                }
            }
        }

        if (totals.isEmpty()) {
            val aggregated = runCatching {
                usm.queryAndAggregateUsageStats(startMillis, endMillis)
            }.getOrNull().orEmpty()
            for ((pkg, stats) in aggregated) {
                if (pkg == selfPkg || pkg !in trackedPackages) continue
                val fg = stats.totalTimeInForeground
                if (fg > 0L) {
                    totals[pkg] = fg
                }
            }
        }

        return totals
    }

    private fun startOfDayMillis(nowMillis: Long, offsetDays: Int): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, offsetDays)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun formatDuration(millis: Long): String {
        val totalMinutes = (millis / 60_000L).toInt()
        if (millis in 1L..59_999L) return "< 1m"
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            else -> "${mins}m"
        }
    }

    fun formatMinutes(minutes: Int): String = when {
        minutes <= 0 -> "Off"
        minutes % 60 == 0 -> "${minutes / 60}h"
        minutes > 60 -> "${minutes / 60}h ${minutes % 60}m"
        else -> "${minutes}m"
    }
}

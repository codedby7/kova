package com.example.system

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.DisplayMetrics
import com.example.data.AppWidgetCatalogEntry
import com.example.data.AppWidgetGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil

sealed interface WidgetBindResult {
    data class Bound(val appWidgetId: Int) : WidgetBindResult
    data class NeedsPermission(val appWidgetId: Int, val intent: Intent) : WidgetBindResult
    data object Failed : WidgetBindResult
}

/**
 * Manages Kova's real Android AppWidgetHost lifecycle, provider discovery from installed
 * applications, binding permission intents, configuration intents, and host view sizing.
 */
class KovaWidgetHostManager(private val appContext: Context) {

    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(appContext)
    val appWidgetHost: AppWidgetHost = AppWidgetHost(appContext, HOST_ID)

    @Volatile
    private var isListening = false

    fun startListening() {
        if (isListening) return
        runCatching {
            appWidgetHost.startListening()
            isListening = true
        }
    }

    fun stopListening() {
        if (!isListening) return
        runCatching {
            appWidgetHost.stopListening()
        }
        isListening = false
    }

    fun tryAllocateAndBind(info: AppWidgetProviderInfo): WidgetBindResult {
        val widgetId = runCatching { appWidgetHost.allocateAppWidgetId() }.getOrElse {
            return WidgetBindResult.Failed
        }
        val provider = info.provider ?: run {
            deleteWidgetId(widgetId)
            return WidgetBindResult.Failed
        }
        val bound = runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(widgetId, provider)
        }.getOrDefault(false)

        if (bound) {
            return WidgetBindResult.Bound(widgetId)
        }

        val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider)
        }
        return WidgetBindResult.NeedsPermission(widgetId, bindIntent)
    }

    fun createConfigureIntent(info: AppWidgetProviderInfo, appWidgetId: Int): Intent? {
        val configComponent = info.configure ?: return null
        return Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            component = configComponent
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
    }

    fun deleteWidgetId(appWidgetId: Int) {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
        runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
    }

    fun findProviderInfo(packageName: String, className: String): AppWidgetProviderInfo? {
        if (packageName.isBlank() || className.isBlank()) return null
        val target = ComponentName(packageName, className)
        return runCatching {
            appWidgetManager.installedProviders.firstOrNull { it.provider == target }
        }.getOrNull()
    }

    fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
        return runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()
    }

    fun createHostView(
        viewContext: Context,
        appWidgetId: Int,
        info: AppWidgetProviderInfo,
        widthDp: Int,
        heightDp: Int,
    ): AppWidgetHostView? {
        return runCatching {
            val hostView = appWidgetHost.createView(viewContext, appWidgetId, info)
            hostView.setAppWidget(appWidgetId, info)
            updateHostViewSize(hostView, widthDp, heightDp)
            hostView
        }.getOrNull()
    }

    fun updateHostViewSize(hostView: AppWidgetHostView, widthDp: Int, heightDp: Int) {
        val safeW = widthDp.coerceAtLeast(56)
        val safeH = heightDp.coerceAtLeast(56)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                hostView.updateAppWidgetOptions(
                    Bundle().apply {
                        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, safeW)
                        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, safeW)
                        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, safeH)
                        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, safeH)
                    }
                )
            } else {
                @Suppress("DEPRECATION")
                hostView.updateAppWidgetSize(null, safeW, safeH, safeW, safeH)
            }
        }
    }

    suspend fun loadWidgetGroups(): List<AppWidgetGroup> = withContext(Dispatchers.IO) {
        val pm = appContext.packageManager
        val densityDpi = appContext.resources.displayMetrics.densityDpi
            .coerceAtLeast(DisplayMetrics.DENSITY_MEDIUM)
        val density = appContext.resources.displayMetrics.density.coerceAtLeast(1f)

        val providers = runCatching { appWidgetManager.installedProviders }.getOrDefault(emptyList())
        val entries = providers.mapNotNull { info ->
            val component = info.provider ?: return@mapNotNull null
            val pkg = component.packageName
            if (pkg == appContext.packageName) return@mapNotNull null

            val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
            val appLabel = appInfo?.let {
                runCatching { pm.getApplicationLabel(it).toString() }.getOrNull()
            }?.takeIf { it.isNotBlank() } ?: pkg

            val widgetLabel = runCatching { info.loadLabel(pm) }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: appLabel

            val isSystem = appInfo != null && (
                (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                )

            val preview = runCatching { info.loadPreviewImage(appContext, densityDpi) }.getOrNull()
                ?: runCatching { info.loadIcon(appContext, densityDpi) }.getOrNull()

            val appIcon = appInfo?.let {
                runCatching { pm.getApplicationIcon(it) }.getOrNull()
            } ?: runCatching { pm.getApplicationIcon(pkg) }.getOrNull()

            val rawMinWDp = (info.minWidth / density).toInt().coerceAtLeast(64)
            val rawMinHDp = (info.minHeight / density).toInt().coerceAtLeast(56)
            val minWDp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0) {
                (info.targetCellWidth * 74 - 8).coerceAtLeast(rawMinWDp).coerceAtLeast(64)
            } else {
                rawMinWDp
            }
            val minHDp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellHeight > 0) {
                (info.targetCellHeight * 74 - 8).coerceAtLeast(rawMinHDp).coerceAtLeast(56)
            } else {
                rawMinHDp
            }
            val cols = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellWidth > 0) {
                info.targetCellWidth.coerceIn(1, 5)
            } else {
                ceil((minWDp + 30.0) / 70.0).toInt().coerceIn(1, 5)
            }
            val rows = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && info.targetCellHeight > 0) {
                info.targetCellHeight.coerceIn(1, 5)
            } else {
                ceil((minHDp + 30.0) / 70.0).toInt().coerceIn(1, 5)
            }

            AppWidgetCatalogEntry(
                providerInfo = info,
                providerPackage = pkg,
                providerClass = component.className,
                appLabel = appLabel,
                widgetLabel = widgetLabel,
                cellSpanLabel = "$cols×$rows",
                minWidthDp = minWDp,
                minHeightDp = minHDp,
                isSystemApp = isSystem,
                previewDrawable = preview,
                appIconDrawable = appIcon,
            )
        }

        entries
            .groupBy { it.providerPackage }
            .map { (pkg, list) ->
                val sortedWidgets = list.sortedBy { it.widgetLabel.lowercase() }
                val first = sortedWidgets.first()
                AppWidgetGroup(
                    packageName = pkg,
                    appLabel = first.appLabel,
                    appIconDrawable = first.appIconDrawable,
                    isSystemApp = first.isSystemApp,
                    widgets = sortedWidgets,
                )
            }
            .sortedBy { it.appLabel.lowercase() }
    }

    companion object {
        const val HOST_ID = 1042
    }
}

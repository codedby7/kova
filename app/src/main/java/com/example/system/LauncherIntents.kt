package com.example.system

import android.app.SearchManager
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.speech.RecognizerIntent
import com.example.data.AppCategorizer
import com.example.data.InstalledApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object LauncherIntents {

    suspend fun loadInstalledApps(context: Context): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val selfPackage = context.packageName
        pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .mapNotNull { info ->
                val activity = info.activityInfo ?: return@mapNotNull null
                if (activity.packageName == selfPackage) return@mapNotNull null
                val label = info.loadLabel(pm).toString().trim()
                if (label.isEmpty()) return@mapNotNull null
                val osCat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    activity.applicationInfo?.category ?: -1
                } else {
                    -1
                }
                val base = InstalledApp(
                    label = label,
                    packageName = activity.packageName,
                    activityName = activity.name,
                    osCategory = osCat,
                )
                base.copy(category = AppCategorizer.classify(base))
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun launchApp(context: Context, packageName: String, activityName: String? = null): Boolean =
        runCatching {
            val intent = if (!activityName.isNullOrBlank()) {
                Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_LAUNCHER)
                    component = ComponentName(packageName, activityName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                } ?: return false
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)

    fun launchDialer(context: Context): Boolean = startSafe(
        context,
        Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )

    fun launchMessages(context: Context): Boolean {
        val appIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_MESSAGING)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafe(context, appIntent)) return true
        return startSafe(
            context,
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun launchCamera(context: Context): Boolean {
        val stillIntent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafe(context, stillIntent)) return true
        return startSafe(
            context,
            Intent(MediaStore.ACTION_IMAGE_CAPTURE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun resolveBuiltInPackage(context: Context, type: com.example.data.DockSlotType): String? {
        val intent = when (type) {
            com.example.data.DockSlotType.PHONE -> Intent(Intent.ACTION_DIAL)
            com.example.data.DockSlotType.MESSAGES -> Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_MESSAGING)
            }
            com.example.data.DockSlotType.CAMERA -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            com.example.data.DockSlotType.NOTES -> return null
        }
        return runCatching {
            intent.resolveActivity(context.packageManager)?.packageName
        }.getOrNull()
    }

    fun launchGoogleSearch(context: Context, query: String = ""): Boolean {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            val webSearch = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra(SearchManager.QUERY, trimmed)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (startSafe(context, webSearch)) return true

            val url = "https://www.google.com/search?q=${Uri.encode(trimmed)}"
            return startSafe(
                context,
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        val googleAppIntent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            setPackage("com.google.android.googlequicksearchbox")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafe(context, googleAppIntent)) return true

        val genericSearch = Intent(Intent.ACTION_SEARCH).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startSafe(context, genericSearch)) return true

        return startSafe(
            context,
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun isDefaultLauncher(context: Context): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        resolved?.activityInfo?.packageName == context.packageName
    }.getOrDefault(false)

    fun createDefaultLauncherPromptIntent(context: Context): Intent? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        null
    }.getOrNull()

    fun openHomeSettings(context: Context) {
        if (!startSafe(context, Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
            startSafe(context, Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun openAccessibilitySettings(context: Context) {
        startSafe(context, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openNotificationListenerSettings(context: Context) {
        startSafe(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openUsageAccessSettings(context: Context) {
        if (!startSafe(context, Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))) {
            startSafe(context, Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun tryOpenNotifications(context: Context): Boolean {
        if (KovaAccessibilityService.tryOpenNotifications()) return true
        return tryExpandStatusBar(context, "expandNotificationsPanel")
    }

    fun tryOpenQuickSettings(context: Context): Boolean {
        if (KovaAccessibilityService.tryOpenQuickSettings()) return true
        return tryExpandStatusBar(context, "expandSettingsPanel")
    }

    @Suppress("WrongConstant")
    private fun tryExpandStatusBar(context: Context, methodName: String): Boolean = runCatching {
        val statusBarService = context.getSystemService("statusbar") ?: return false
        val statusBarManager = Class.forName("android.app.StatusBarManager")
        val method = statusBarManager.getMethod(methodName)
        method.invoke(statusBarService)
        true
    }.getOrDefault(false)

    fun openAppInfo(context: Context, packageName: String): Boolean = startSafe(
        context,
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        },
    )

    fun createVoiceSearchIntent(): Intent =
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Search apps or web")
        }

    private fun startSafe(context: Context, intent: Intent): Boolean =
        runCatching {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
}

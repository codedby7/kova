package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class KovaPreferencesRepository(private val context: Context) {

    private val store = SecureSettingsStore(context.applicationContext)

    suspend fun ensureMigrated() = store.ensureMigrated()

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val USE_24H = booleanPreferencesKey("use_24h")
        val SHOW_HINTS = booleanPreferencesKey("show_gesture_hints")
        val CITY_NAME = stringPreferencesKey("city_name")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val FOCUS_TITLE = stringPreferencesKey("focus_title")
        val FOCUS_TOTAL_MINUTES = intPreferencesKey("focus_total_minutes")
        val FOCUS_REMAINING_SECONDS = longPreferencesKey("focus_remaining_seconds")
        val FOCUS_RUNNING = booleanPreferencesKey("focus_running")
        val FOCUS_END_MS = longPreferencesKey("focus_end_ms")
        val HOME_DOCK_ITEMS = stringPreferencesKey("home_dock_items_json")
        val AUTO_GROUP_APPS = booleanPreferencesKey("auto_group_apps")
        val SHOW_CATEGORY_LABELS = booleanPreferencesKey("show_category_labels")
        val SHOW_FREQUENT_ROW = booleanPreferencesKey("show_frequent_row")
        val DEFAULT_DRAWER_VIEW_MODE = stringPreferencesKey("default_drawer_view_mode")
        val CATEGORY_NAV_STYLE = stringPreferencesKey("category_nav_style")
        val HIDDEN_CATEGORIES = stringSetPreferencesKey("hidden_categories")
        val DELETED_CATEGORIES = stringSetPreferencesKey("deleted_categories")
        val HIDDEN_APP_PACKAGES = stringSetPreferencesKey("hidden_app_packages")
        val CATEGORY_ORDER = stringPreferencesKey("category_order_json")
        val CATEGORY_RENAMES = stringPreferencesKey("category_renames_json")
        val CATEGORY_ICONS = stringPreferencesKey("category_icons_json")
        val CONTAINER_ADDED_APPS = stringPreferencesKey("container_added_apps_json")
        val CONTAINER_REMOVED_APPS = stringPreferencesKey("container_removed_apps_json")
        val CUSTOM_CONTAINERS = stringPreferencesKey("custom_containers_json")
        val RECENT_PACKAGES = stringPreferencesKey("recent_packages")
        val LAUNCH_COUNTS = stringPreferencesKey("launch_counts")
        val ACTIVE_THEME_ID = stringPreferencesKey("active_theme_id")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val MINDFUL_PAUSE_ENABLED = booleanPreferencesKey("mindful_pause_enabled")
        val MINDFUL_PAUSE_MESSAGE = stringPreferencesKey("mindful_pause_message")
        val PAUSED_CATEGORIES = stringSetPreferencesKey("paused_categories")
        val CATEGORY_LIMITS_JSON = stringPreferencesKey("category_limits_json")
        val APP_LIMITS_JSON = stringPreferencesKey("app_limits_json")
        val PAUSED_APPS = stringSetPreferencesKey("paused_apps")
        val GESTURE_ASSIGNMENTS_JSON = stringPreferencesKey("gesture_assignments_json")
        val DRAW_GESTURE_APP_PKG = stringPreferencesKey("draw_gesture_app_pkg")
        val DRAW_SHORTCUTS_JSON = stringPreferencesKey("draw_shortcuts_json")
        val HAPTIC_ON_GESTURE = booleanPreferencesKey("haptic_on_gesture")
        val GESTURE_CONFLICT_DETECTION = booleanPreferencesKey("gesture_conflict_detection")
        val HAS_SEEN_DEFAULT_LAUNCHER_PROMPT = booleanPreferencesKey("has_seen_default_launcher_prompt")
        val WIDGET_CONTAINERS_JSON = stringPreferencesKey("widget_containers_json")
        val HOME_CANVAS_WIDGETS_JSON = stringPreferencesKey("home_canvas_widgets_json")
        val WEATHER_CACHE_JSON = stringPreferencesKey("weather_cache_json")
    }

    val settingsFlow: Flow<LauncherSettings> = store.data.map { prefs ->
        val recents = prefs[Keys.RECENT_PACKAGES]
            ?.split("|")
            ?.filter { it.isNotBlank() }
            .orEmpty()
        val counts = prefs[Keys.LAUNCH_COUNTS]
            ?.split("|")
            ?.mapNotNull { entry ->
                val parts = entry.split("=")
                if (parts.size == 2) {
                    val c = parts[1].toIntOrNull()
                    if (c != null && parts[0].isNotBlank()) parts[0] to c else null
                } else null
            }
            ?.toMap()
            .orEmpty()

        val viewMode = runCatching {
            prefs[Keys.DEFAULT_DRAWER_VIEW_MODE]?.let { DrawerViewMode.valueOf(it) }
        }.getOrNull() ?: DrawerViewMode.CATEGORIES

        val navStyle = runCatching {
            prefs[Keys.CATEGORY_NAV_STYLE]?.let { CategoryNavStyle.valueOf(it) }
        }.getOrNull() ?: CategoryNavStyle.LABELED

        val dockItems = decodeDockItems(prefs[Keys.HOME_DOCK_ITEMS]) ?: DockItem.defaults

        LauncherSettings(
            darkTheme = prefs[Keys.DARK_THEME] ?: false,
            use24HourClock = prefs[Keys.USE_24H] ?: true,
            showGestureHints = prefs[Keys.SHOW_HINTS] ?: false,
            cityName = prefs[Keys.CITY_NAME] ?: "Jaipur",
            latitude = prefs[Keys.LATITUDE] ?: 26.9124,
            longitude = prefs[Keys.LONGITUDE] ?: 75.7873,
            homeDockItems = dockItems,
            autoGroupApps = prefs[Keys.AUTO_GROUP_APPS] ?: true,
            showCategoryLabels = prefs[Keys.SHOW_CATEGORY_LABELS] ?: true,
            showFrequentRow = prefs[Keys.SHOW_FREQUENT_ROW] ?: true,
            defaultDrawerViewMode = viewMode,
            categoryNavStyle = navStyle,
            hiddenCategories = prefs[Keys.HIDDEN_CATEGORIES].orEmpty(),
            deletedCategories = prefs[Keys.DELETED_CATEGORIES].orEmpty(),
            hiddenAppPackages = prefs[Keys.HIDDEN_APP_PACKAGES].orEmpty(),
            categoryOrder = decodeStringList(prefs[Keys.CATEGORY_ORDER]),
            categoryRenames = decodeStringMap(prefs[Keys.CATEGORY_RENAMES]),
            categoryIcons = decodeStringMap(prefs[Keys.CATEGORY_ICONS]),
            containerAddedApps = decodeStringSetMap(prefs[Keys.CONTAINER_ADDED_APPS]),
            containerRemovedApps = decodeStringSetMap(prefs[Keys.CONTAINER_REMOVED_APPS]),
            customContainers = decodeCustomContainers(prefs[Keys.CUSTOM_CONTAINERS]),
            recentPackages = recents,
            launchCounts = counts,
            activeThemeId = prefs[Keys.ACTIVE_THEME_ID] ?: KovaThemeCatalog.DEFAULT_THEME_ID,
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH].orEmpty(),
            mindfulPauseEnabled = prefs[Keys.MINDFUL_PAUSE_ENABLED] ?: true,
            mindfulPauseMessage = prefs[Keys.MINDFUL_PAUSE_MESSAGE].orEmpty(),
            pausedCategories = prefs[Keys.PAUSED_CATEGORIES].orEmpty(),
            categoryLimitsMinutes = sanitizeCategoryLimits(
                decodeIntMap(prefs[Keys.CATEGORY_LIMITS_JSON]).orEmpty()
            ),
            appLimitsMinutes = decodeIntMap(prefs[Keys.APP_LIMITS_JSON]).orEmpty(),
            pausedApps = prefs[Keys.PAUSED_APPS].orEmpty(),
            gestureAssignments = decodeStringMap(prefs[Keys.GESTURE_ASSIGNMENTS_JSON])
                .ifEmpty { KovaGestureCatalog.defaultAssignments },
            drawGestureAppPackage = prefs[Keys.DRAW_GESTURE_APP_PKG].orEmpty(),
            drawShortcuts = decodeDrawShortcuts(prefs[Keys.DRAW_SHORTCUTS_JSON]),
            hapticFeedbackOnGesture = prefs[Keys.HAPTIC_ON_GESTURE] ?: true,
            gestureConflictDetection = prefs[Keys.GESTURE_CONFLICT_DETECTION] ?: true,
            hasSeenDefaultLauncherPrompt = prefs[Keys.HAS_SEEN_DEFAULT_LAUNCHER_PROMPT] ?: false,
            widgetContainers = decodeWidgetContainers(prefs[Keys.WIDGET_CONTAINERS_JSON]),
            homeCanvasWidgets = decodeHomeCanvasWidgets(prefs[Keys.HOME_CANVAS_WIDGETS_JSON]),
        )
    }

    val focusFlow: Flow<FocusRoutine> = store.data.map { prefs ->
        val totalMins = prefs[Keys.FOCUS_TOTAL_MINUTES] ?: 45
        val isRunning = prefs[Keys.FOCUS_RUNNING] ?: false
        val endMs = prefs[Keys.FOCUS_END_MS] ?: 0L
        val storedRemaining = prefs[Keys.FOCUS_REMAINING_SECONDS] ?: (totalMins * 60L)
        val remaining = if (isRunning && endMs > 0L) {
            ((endMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
        } else {
            storedRemaining
        }
        FocusRoutine(
            title = prefs[Keys.FOCUS_TITLE] ?: "Deep Writing",
            totalMinutes = totalMins,
            remainingSeconds = remaining,
            isRunning = isRunning && remaining > 0L,
            endTimestampMs = endMs,
        )
    }

    val weatherCacheFlow: Flow<CachedWeatherForecast?> = store.data.map { prefs ->
        decodeWeatherCache(prefs[Keys.WEATHER_CACHE_JSON])
    }

    suspend fun saveWeatherCache(cache: CachedWeatherForecast) {
        store.edit { it[Keys.WEATHER_CACHE_JSON] = encodeWeatherCache(cache) }
    }

    suspend fun exportEncryptedBackup(password: String): String =
        withContext(Dispatchers.Default) {
            ensureMigrated()
            val payload = JSONObject()
            payload.put("format", "kova-backup-payload")
            payload.put("version", 1)
            payload.put("exportedAt", System.currentTimeMillis())
            payload.put("settings", JSONObject(store.exportSettingsPayload()))
            CustomWallpaperStore.encodeStoredAsBase64(context)?.let {
                payload.put("customWallpaperJpegB64", it)
            }
            BackupCrypto.encrypt(payload.toString().toByteArray(Charsets.UTF_8), password)
        }

    suspend fun importEncryptedBackup(envelope: String, password: String): Boolean =
        withContext(Dispatchers.Default) {
            val plain = BackupCrypto.decrypt(envelope, password)
            val payload = JSONObject(String(plain, Charsets.UTF_8))
            require(payload.optString("format") == "kova-backup-payload") { "Not a Kova backup payload" }
            val settingsJson = payload.getJSONObject("settings").toString()
            // Older backups may contain a "notes" array (Quick Notes was
            // removed); it is intentionally ignored here.
            store.importSettingsPayload(settingsJson)
            val wallpaperB64 = payload.optString("customWallpaperJpegB64")
            val restoredPath = if (wallpaperB64.isNotBlank()) {
                CustomWallpaperStore.importFromBase64(context, wallpaperB64)
            } else {
                null
            }
            setCustomWallpaperPath(restoredPath.orEmpty())
            true
        }

    suspend fun setDarkTheme(enabled: Boolean) {
        store.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setCustomWallpaperPath(path: String) {
        store.edit { prefs ->
            if (path.isBlank()) prefs.remove(Keys.CUSTOM_WALLPAPER_PATH)
            else prefs[Keys.CUSTOM_WALLPAPER_PATH] = path
        }
    }

    suspend fun setTheme(themeId: String, darkMode: Boolean) {
        store.edit {
            it[Keys.ACTIVE_THEME_ID] = themeId
            it[Keys.DARK_THEME] = darkMode
        }
    }

    suspend fun setMindfulPauseEnabled(enabled: Boolean) {
        store.edit { it[Keys.MINDFUL_PAUSE_ENABLED] = enabled }
    }

    suspend fun setMindfulPauseMessage(message: String) {
        val cleaned = message.trim()
        store.edit { prefs ->
            if (cleaned.isEmpty()) prefs.remove(Keys.MINDFUL_PAUSE_MESSAGE)
            else prefs[Keys.MINDFUL_PAUSE_MESSAGE] = cleaned
        }
    }

    suspend fun togglePausedCategory(categoryId: String) {
        store.edit { prefs ->
            val current = prefs[Keys.PAUSED_CATEGORIES].orEmpty().toMutableSet()
            if (categoryId in current) current.remove(categoryId) else current.add(categoryId)
            prefs[Keys.PAUSED_CATEGORIES] = current
        }
    }

    suspend fun setCategoryLimitMinutes(categoryId: String, minutes: Int) {
        store.edit { prefs ->
            val current = sanitizeCategoryLimits(
                decodeIntMap(prefs[Keys.CATEGORY_LIMITS_JSON]).orEmpty()
            ).toMutableMap()
            current[categoryId] = minutes.coerceAtLeast(0)
            prefs[Keys.CATEGORY_LIMITS_JSON] = encodeIntMap(current)
        }
    }

    suspend fun setAppLimitMinutes(packageName: String, minutes: Int) {
        if (packageName.isBlank()) return
        store.edit { prefs ->
            val current = decodeIntMap(prefs[Keys.APP_LIMITS_JSON]).orEmpty().toMutableMap()
            if (minutes <= 0) {
                current.remove(packageName)
            } else {
                current[packageName] = minutes
            }
            prefs[Keys.APP_LIMITS_JSON] = encodeIntMap(current)
        }
    }

    suspend fun togglePausedApp(packageName: String) {
        if (packageName.isBlank()) return
        store.edit { prefs ->
            val current = prefs[Keys.PAUSED_APPS].orEmpty().toMutableSet()
            if (packageName in current) current.remove(packageName) else current.add(packageName)
            prefs[Keys.PAUSED_APPS] = current
        }
    }

    suspend fun setGestureAssignment(slotId: String, actionId: String) {
        store.edit { prefs ->
            val current = decodeStringMap(prefs[Keys.GESTURE_ASSIGNMENTS_JSON])
                .ifEmpty { KovaGestureCatalog.defaultAssignments }
                .toMutableMap()
            current[slotId] = actionId
            prefs[Keys.GESTURE_ASSIGNMENTS_JSON] = encodeStringMap(current)
        }
    }

    suspend fun setDrawGestureAppPackage(packageName: String) {
        store.edit { prefs ->
            val cleaned = packageName.trim()
            if (cleaned.isEmpty()) prefs.remove(Keys.DRAW_GESTURE_APP_PKG)
            else prefs[Keys.DRAW_GESTURE_APP_PKG] = cleaned
        }
    }

    suspend fun setDrawShortcuts(shortcuts: List<DrawShortcut>) {
        store.edit { prefs ->
            if (shortcuts.isEmpty()) prefs.remove(Keys.DRAW_SHORTCUTS_JSON)
            else prefs[Keys.DRAW_SHORTCUTS_JSON] = encodeDrawShortcuts(shortcuts)
        }
    }

    suspend fun setHapticFeedbackOnGesture(enabled: Boolean) {
        store.edit { it[Keys.HAPTIC_ON_GESTURE] = enabled }
    }

    suspend fun setGestureConflictDetection(enabled: Boolean) {
        store.edit { it[Keys.GESTURE_CONFLICT_DETECTION] = enabled }
    }

    suspend fun setHasSeenDefaultLauncherPrompt(seen: Boolean) {
        store.edit { it[Keys.HAS_SEEN_DEFAULT_LAUNCHER_PROMPT] = seen }
    }

    suspend fun setWidgetContainers(containers: List<WidgetContainerSlot>) {
        store.edit { prefs ->
            prefs[Keys.WIDGET_CONTAINERS_JSON] = encodeWidgetContainers(containers)
        }
    }

    suspend fun setHomeCanvasWidgets(widgets: List<HomeCanvasWidget>) {
        store.edit { prefs ->
            prefs[Keys.HOME_CANVAS_WIDGETS_JSON] = encodeHomeCanvasWidgets(widgets)
        }
    }

    suspend fun setUse24HourClock(enabled: Boolean) {
        store.edit { it[Keys.USE_24H] = enabled }
    }

    suspend fun setShowGestureHints(enabled: Boolean) {
        store.edit { it[Keys.SHOW_HINTS] = enabled }
    }

    suspend fun setAutoGroupApps(enabled: Boolean) {
        store.edit { it[Keys.AUTO_GROUP_APPS] = enabled }
    }

    suspend fun setShowCategoryLabels(enabled: Boolean) {
        store.edit { it[Keys.SHOW_CATEGORY_LABELS] = enabled }
    }

    suspend fun setShowFrequentRow(enabled: Boolean) {
        store.edit { it[Keys.SHOW_FREQUENT_ROW] = enabled }
    }

    suspend fun setDefaultDrawerViewMode(mode: DrawerViewMode) {
        store.edit { it[Keys.DEFAULT_DRAWER_VIEW_MODE] = mode.name }
    }

    suspend fun setCategoryNavStyle(style: CategoryNavStyle) {
        store.edit { it[Keys.CATEGORY_NAV_STYLE] = style.name }
    }

    suspend fun toggleHiddenCategory(categoryId: String) {
        store.edit { prefs ->
            val current = prefs[Keys.HIDDEN_CATEGORIES].orEmpty().toMutableSet()
            if (categoryId in current) current.remove(categoryId) else current.add(categoryId)
            prefs[Keys.HIDDEN_CATEGORIES] = current
        }
    }

    suspend fun toggleHiddenApp(packageName: String) {
        if (packageName.isBlank()) return
        store.edit { prefs ->
            val current = prefs[Keys.HIDDEN_APP_PACKAGES].orEmpty().toMutableSet()
            if (packageName in current) current.remove(packageName) else current.add(packageName)
            prefs[Keys.HIDDEN_APP_PACKAGES] = current
        }
    }

    suspend fun setCategoryOrder(order: List<String>) {
        store.edit { prefs ->
            prefs[Keys.CATEGORY_ORDER] = encodeStringList(order)
        }
    }

    suspend fun updateContainerMeta(containerId: String, newName: String, iconKey: String) {
        val cleaned = newName.trim()
        store.edit { prefs ->
            val renames = decodeStringMap(prefs[Keys.CATEGORY_RENAMES]).toMutableMap()
            if (cleaned.isEmpty()) renames.remove(containerId) else renames[containerId] = cleaned
            prefs[Keys.CATEGORY_RENAMES] = encodeStringMap(renames)

            val icons = decodeStringMap(prefs[Keys.CATEGORY_ICONS]).toMutableMap()
            if (iconKey.isNotBlank()) icons[containerId] = iconKey
            prefs[Keys.CATEGORY_ICONS] = encodeStringMap(icons)

            val customs = decodeCustomContainers(prefs[Keys.CUSTOM_CONTAINERS]).map { c ->
                if (c.id == containerId) {
                    c.copy(
                        name = if (cleaned.isNotEmpty()) cleaned else c.name,
                        iconKey = if (iconKey.isNotBlank()) iconKey else c.iconKey,
                    )
                } else c
            }
            prefs[Keys.CUSTOM_CONTAINERS] = encodeCustomContainers(customs)
        }
    }

    suspend fun addCustomContainer(name: String, iconKey: String = "folder"): CustomContainer? {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return null
        val created = CustomContainer(
            id = "custom_${System.currentTimeMillis()}",
            name = cleaned,
            packageNames = emptySet(),
            iconKey = iconKey.ifBlank { "folder" },
        )
        store.edit { prefs ->
            val list = decodeCustomContainers(prefs[Keys.CUSTOM_CONTAINERS]).toMutableList()
            list.add(created)
            prefs[Keys.CUSTOM_CONTAINERS] = encodeCustomContainers(list)

            val order = decodeStringList(prefs[Keys.CATEGORY_ORDER]).toMutableList()
            if (order.isEmpty()) order.addAll(AppCategorizer.defaultBuiltInOrder)
            if (created.id !in order) order.add(created.id)
            prefs[Keys.CATEGORY_ORDER] = encodeStringList(order)
        }
        return created
    }

    suspend fun deleteContainer(containerId: String, isCustom: Boolean) {
        store.edit { prefs ->
            if (isCustom) {
                val list = decodeCustomContainers(prefs[Keys.CUSTOM_CONTAINERS])
                    .filterNot { it.id == containerId }
                prefs[Keys.CUSTOM_CONTAINERS] = encodeCustomContainers(list)
            } else {
                val deleted = prefs[Keys.DELETED_CATEGORIES].orEmpty().toMutableSet()
                deleted.add(containerId)
                prefs[Keys.DELETED_CATEGORIES] = deleted
            }

            val order = decodeStringList(prefs[Keys.CATEGORY_ORDER])
                .filterNot { it == containerId }
            prefs[Keys.CATEGORY_ORDER] = encodeStringList(order)

            val renames = decodeStringMap(prefs[Keys.CATEGORY_RENAMES]).toMutableMap()
            renames.remove(containerId)
            prefs[Keys.CATEGORY_RENAMES] = encodeStringMap(renames)

            val icons = decodeStringMap(prefs[Keys.CATEGORY_ICONS]).toMutableMap()
            icons.remove(containerId)
            prefs[Keys.CATEGORY_ICONS] = encodeStringMap(icons)

            val added = decodeStringSetMap(prefs[Keys.CONTAINER_ADDED_APPS]).toMutableMap()
            added.remove(containerId)
            prefs[Keys.CONTAINER_ADDED_APPS] = encodeStringSetMap(added)

            val removed = decodeStringSetMap(prefs[Keys.CONTAINER_REMOVED_APPS]).toMutableMap()
            removed.remove(containerId)
            prefs[Keys.CONTAINER_REMOVED_APPS] = encodeStringSetMap(removed)

            val hidden = prefs[Keys.HIDDEN_CATEGORIES].orEmpty().toMutableSet()
            hidden.remove(containerId)
            prefs[Keys.HIDDEN_CATEGORIES] = hidden
        }
    }

    suspend fun restoreDefaultContainers() {
        store.edit { prefs ->
            prefs.remove(Keys.DELETED_CATEGORIES)
            val builtInIds = AppCategory.entries.map { it.id }.toSet()
            val hidden = prefs[Keys.HIDDEN_CATEGORIES].orEmpty().filterNot { it in builtInIds }.toSet()
            prefs[Keys.HIDDEN_CATEGORIES] = hidden
        }
    }

    /**
     * Adds or removes an app in ANY container (default or custom).
     */
    suspend fun setAppMembershipInContainer(containerId: String, packageName: String, include: Boolean) {
        store.edit { prefs ->
            val addedMap = decodeStringSetMap(prefs[Keys.CONTAINER_ADDED_APPS]).toMutableMap()
            val removedMap = decodeStringSetMap(prefs[Keys.CONTAINER_REMOVED_APPS]).toMutableMap()
            val addedSet = addedMap[containerId].orEmpty().toMutableSet()
            val removedSet = removedMap[containerId].orEmpty().toMutableSet()

            if (include) {
                addedSet.add(packageName)
                removedSet.remove(packageName)
            } else {
                addedSet.remove(packageName)
                removedSet.add(packageName)
            }

            if (addedSet.isEmpty()) addedMap.remove(containerId) else addedMap[containerId] = addedSet
            if (removedSet.isEmpty()) removedMap.remove(containerId) else removedMap[containerId] = removedSet

            prefs[Keys.CONTAINER_ADDED_APPS] = encodeStringSetMap(addedMap)
            prefs[Keys.CONTAINER_REMOVED_APPS] = encodeStringSetMap(removedMap)

            // Keep custom container base set in sync too
            val customs = decodeCustomContainers(prefs[Keys.CUSTOM_CONTAINERS]).map { c ->
                if (c.id == containerId) {
                    val next = c.packageNames.toMutableSet()
                    if (include) next.add(packageName) else next.remove(packageName)
                    c.copy(packageNames = next)
                } else c
            }
            prefs[Keys.CUSTOM_CONTAINERS] = encodeCustomContainers(customs)
        }
    }

    // Unlimited Home Dock items
    suspend fun setHomeDockItems(items: List<DockItem>) {
        store.edit { prefs ->
            prefs[Keys.HOME_DOCK_ITEMS] = encodeDockItems(items)
        }
    }

    suspend fun toggleHomeDockItem(item: DockItem) {
        store.edit { prefs ->
            val current = (decodeDockItems(prefs[Keys.HOME_DOCK_ITEMS]) ?: DockItem.defaults).toMutableList()
            val existingIdx = current.indexOfFirst { it.id == item.id }
            if (existingIdx >= 0) {
                current.removeAt(existingIdx)
            } else {
                current.add(item)
            }
            prefs[Keys.HOME_DOCK_ITEMS] = encodeDockItems(current)
        }
    }

    suspend fun removeHomeDockItem(itemId: String) {
        store.edit { prefs ->
            val current = (decodeDockItems(prefs[Keys.HOME_DOCK_ITEMS]) ?: DockItem.defaults)
                .filterNot { it.id == itemId }
            prefs[Keys.HOME_DOCK_ITEMS] = encodeDockItems(current)
        }
    }

    suspend fun resetHomeDock() {
        store.edit { prefs ->
            prefs.remove(Keys.HOME_DOCK_ITEMS)
        }
    }

    suspend fun recordAppLaunch(packageName: String) {
        if (packageName.isBlank()) return
        store.edit { prefs ->
            val currentRecents = prefs[Keys.RECENT_PACKAGES]
                ?.split("|")
                ?.filter { it.isNotBlank() && it != packageName }
                .orEmpty()
            val updatedRecents = (listOf(packageName) + currentRecents).take(16)
            prefs[Keys.RECENT_PACKAGES] = updatedRecents.joinToString("|")

            val currentCounts = prefs[Keys.LAUNCH_COUNTS]
                ?.split("|")
                ?.mapNotNull { entry ->
                    val parts = entry.split("=")
                    if (parts.size == 2) {
                        val c = parts[1].toIntOrNull()
                        if (c != null && parts[0].isNotBlank()) parts[0] to c else null
                    } else null
                }
                ?.toMap()
                ?.toMutableMap()
                ?: mutableMapOf()
            currentCounts[packageName] = (currentCounts[packageName] ?: 0) + 1
            val serialized = currentCounts.entries
                .sortedByDescending { it.value }
                .take(30)
                .joinToString("|") { "${it.key}=${it.value}" }
            prefs[Keys.LAUNCH_COUNTS] = serialized
        }
    }

    suspend fun setCity(city: CityLocation) {
        store.edit {
            it[Keys.CITY_NAME] = city.name
            it[Keys.LATITUDE] = city.latitude
            it[Keys.LONGITUDE] = city.longitude
        }
    }

    suspend fun saveFocus(routine: FocusRoutine) {
        store.edit {
            it[Keys.FOCUS_TITLE] = routine.title
            it[Keys.FOCUS_TOTAL_MINUTES] = routine.totalMinutes
            it[Keys.FOCUS_REMAINING_SECONDS] = routine.remainingSeconds
            it[Keys.FOCUS_RUNNING] = routine.isRunning
            it[Keys.FOCUS_END_MS] = routine.endTimestampMs
        }
    }

    /**
     * Clears the old preset limits when a stored map still equals them
     * exactly (installs that never customised them); any user-customised
     * map is preserved untouched.
     */
    private fun sanitizeCategoryLimits(map: Map<String, Int>): Map<String, Int> =
        if (map == LauncherSettings.legacyDefaultCategoryLimits) emptyMap() else map

    private fun encodeDrawShortcuts(items: List<DrawShortcut>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("pkg", item.packageName)
            obj.put("tpl", item.template)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeDrawShortcuts(raw: String?): List<DrawShortcut> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    // Package may be blank: a gesture exists before its app is chosen.
                    val pkg = obj.optString("pkg")
                    val tpl = obj.optString("tpl")
                    if (id.isBlank() || tpl.isBlank()) continue
                    add(DrawShortcut(id = id, packageName = pkg, template = tpl))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeDockItems(items: List<DockItem>): String {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            item.builtInType?.let { obj.put("builtin", it.name) }
            item.packageName?.let { obj.put("pkg", it) }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeDockItems(raw: String?): List<DockItem>? {
        if (raw == null) return null
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val builtInName = obj.optString("builtin").takeIf { it.isNotBlank() }
                    val pkg = obj.optString("pkg").takeIf { it.isNotBlank() }
                    if (id.isBlank()) continue
                    val type = builtInName?.let { runCatching { DockSlotType.valueOf(it) }.getOrNull() }
                    if (type != null) {
                        add(DockItem(id = id, builtInType = type))
                    } else if (pkg != null) {
                        add(DockItem(id = id, packageName = pkg))
                    }
                }
            }
        }.getOrNull()
    }

    private fun encodeStringList(items: List<String>): String =
        JSONArray().apply { items.forEach { put(it) } }.toString()

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeStringMap(map: Map<String, String>): String =
        JSONObject().apply { map.forEach { (k, v) -> put(k, v) } }.toString()

    private fun decodeStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k)
                    if (k.isNotBlank() && v.isNotBlank()) put(k, v)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeIntMap(map: Map<String, Int>): String =
        JSONObject().apply { map.forEach { (k, v) -> put(k, v) } }.toString()

    private fun decodeIntMap(raw: String?): Map<String, Int>? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (k.isNotBlank()) put(k, obj.optInt(k, 0).coerceAtLeast(0))
                }
            }
        }.getOrNull()
    }

    private fun encodeStringSetMap(map: Map<String, Set<String>>): String {
        val obj = JSONObject()
        map.forEach { (k, set) ->
            obj.put(k, JSONArray().apply { set.forEach { put(it) } })
        }
        return obj.toString()
    }

    private fun decodeStringSetMap(raw: String?): Map<String, Set<String>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val arr = obj.optJSONArray(k) ?: continue
                    val set = buildSet {
                        for (i in 0 until arr.length()) {
                            arr.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
                        }
                    }
                    if (set.isNotEmpty()) put(k, set)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeCustomContainers(items: List<CustomContainer>): String {
        val arr = JSONArray()
        items.forEach { c ->
            val obj = JSONObject()
            obj.put("id", c.id)
            obj.put("name", c.name)
            obj.put("icon", c.iconKey)
            obj.put("packages", JSONArray().apply { c.packageNames.forEach { put(it) } })
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeCustomContainers(raw: String?): List<CustomContainer> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val name = obj.optString("name")
                    if (id.isBlank() || name.isBlank()) continue
                    val iconKey = obj.optString("icon").ifBlank { "folder" }
                    val pkgArr = obj.optJSONArray("packages")
                    val pkgs = buildSet {
                        if (pkgArr != null) {
                            for (j in 0 until pkgArr.length()) {
                                pkgArr.optString(j).takeIf { it.isNotBlank() }?.let { add(it) }
                            }
                        }
                    }
                    add(CustomContainer(id = id, name = name, packageNames = pkgs, iconKey = iconKey))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeWidgetContainers(containers: List<WidgetContainerSlot>): String {
        val arr = JSONArray()
        containers.forEach { slot ->
            val obj = JSONObject()
            obj.put("id", slot.id)
            obj.put("layout", slot.layout.name)
            obj.put("visible", slot.isVisible)
            val itemsArr = JSONArray()
            slot.items.forEach { item ->
                val itemObj = JSONObject()
                itemObj.put("id", item.id)
                itemObj.put("widgetId", item.appWidgetId)
                itemObj.put("pkg", item.providerPackage)
                itemObj.put("cls", item.providerClass)
                itemObj.put("label", item.label)
                itemObj.put("minW", item.minWidthDp)
                itemObj.put("minH", item.minHeightDp)
                itemsArr.put(itemObj)
            }
            obj.put("items", itemsArr)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeWidgetContainers(raw: String?): List<WidgetContainerSlot> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    if (id.isBlank()) continue
                    val layout = WidgetContainerLayout.fromName(obj.optString("layout"))
                    val visible = obj.optBoolean("visible", true)
                    val itemsArr = obj.optJSONArray("items")
                    val items = buildList {
                        if (itemsArr != null) {
                            for (j in 0 until itemsArr.length()) {
                                val itemObj = itemsArr.optJSONObject(j) ?: continue
                                val itemId = itemObj.optString("id")
                                val widgetId = itemObj.optInt("widgetId", -1)
                                val pkg = itemObj.optString("pkg")
                                val cls = itemObj.optString("cls")
                                val label = itemObj.optString("label")
                                if (itemId.isBlank() || widgetId < 0 || pkg.isBlank() || cls.isBlank()) continue
                                add(
                                    WidgetSlotItem(
                                        id = itemId,
                                        appWidgetId = widgetId,
                                        providerPackage = pkg,
                                        providerClass = cls,
                                        label = label.ifBlank { pkg },
                                        minWidthDp = itemObj.optInt("minW", 110).coerceAtLeast(40),
                                        minHeightDp = itemObj.optInt("minH", 110).coerceAtLeast(40),
                                    )
                                )
                            }
                        }
                    }
                    add(
                        WidgetContainerSlot(
                            id = id,
                            layout = layout,
                            items = items,
                            isVisible = visible,
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeHomeCanvasWidgets(widgets: List<HomeCanvasWidget>): String {
        val arr = JSONArray()
        widgets.forEach { w ->
            val obj = JSONObject()
            obj.put("id", w.id)
            obj.put("widgetId", w.appWidgetId)
            obj.put("pkg", w.providerPackage)
            obj.put("cls", w.providerClass)
            obj.put("label", w.label)
            obj.put("defW", w.defaultWidthDp)
            obj.put("defH", w.defaultHeightDp)
            obj.put("w", w.widthDp)
            obj.put("h", w.heightDp)
            w.xDp?.let { obj.put("x", it.toDouble()) }
            w.yDp?.let { obj.put("y", it.toDouble()) }
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeHomeCanvasWidgets(raw: String?): List<HomeCanvasWidget> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val widgetId = obj.optInt("widgetId", -1)
                    val pkg = obj.optString("pkg")
                    val cls = obj.optString("cls")
                    if (id.isBlank() || widgetId < 0 || pkg.isBlank() || cls.isBlank()) continue
                    val defW = obj.optInt("defW", 220).coerceAtLeast(64)
                    val defH = obj.optInt("defH", 110).coerceAtLeast(56)
                    val xDp = if (obj.has("x") && !obj.isNull("x")) obj.optDouble("x").toFloat() else null
                    val yDp = if (obj.has("y") && !obj.isNull("y")) obj.optDouble("y").toFloat() else null
                    add(
                        HomeCanvasWidget(
                            id = id,
                            appWidgetId = widgetId,
                            providerPackage = pkg,
                            providerClass = cls,
                            label = obj.optString("label").ifBlank { pkg },
                            defaultWidthDp = defW,
                            defaultHeightDp = defH,
                            widthDp = obj.optInt("w", defW).coerceAtLeast(64),
                            heightDp = obj.optInt("h", defH).coerceAtLeast(56),
                            xDp = xDp,
                            yDp = yDp,
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeWeatherCache(cache: CachedWeatherForecast): String {
        val obj = JSONObject()
        obj.put("city", cache.cityName)
        obj.put("lat", cache.latitude)
        obj.put("lng", cache.longitude)
        obj.put("fetchedAt", cache.fetchedAtMillis)
        obj.put("utcOffset", cache.utcOffsetSeconds)
        val times = JSONArray()
        cache.timesMillis.forEach { times.put(it) }
        obj.put("times", times)
        val temps = JSONArray()
        cache.temperaturesC.forEach { temps.put(it) }
        obj.put("temps", temps)
        val codes = JSONArray()
        cache.weatherCodes.forEach { codes.put(it) }
        obj.put("codes", codes)
        val days = JSONArray()
        cache.isDay.forEach { days.put(it) }
        obj.put("days", days)
        cache.currentTemperatureC?.let { obj.put("curTemp", it) }
        cache.currentWeatherCode?.let { obj.put("curCode", it) }
        obj.put("curIsDay", cache.currentIsDay)
        return obj.toString()
    }

    private fun decodeWeatherCache(raw: String?): CachedWeatherForecast? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val obj = JSONObject(raw)
            val timesArr = obj.optJSONArray("times") ?: JSONArray()
            val tempsArr = obj.optJSONArray("temps") ?: JSONArray()
            val codesArr = obj.optJSONArray("codes") ?: JSONArray()
            val daysArr = obj.optJSONArray("days") ?: JSONArray()
            val n = minOf(timesArr.length(), tempsArr.length(), codesArr.length(), daysArr.length())
            CachedWeatherForecast(
                cityName = obj.optString("city").ifBlank { return null },
                latitude = obj.optDouble("lat"),
                longitude = obj.optDouble("lng"),
                fetchedAtMillis = obj.optLong("fetchedAt"),
                utcOffsetSeconds = obj.optInt("utcOffset"),
                timesMillis = List(n) { timesArr.optLong(it) },
                temperaturesC = List(n) { tempsArr.optDouble(it) },
                weatherCodes = List(n) { codesArr.optInt(it) },
                isDay = List(n) { daysArr.optBoolean(it, true) },
                currentTemperatureC = if (obj.has("curTemp") && !obj.isNull("curTemp")) obj.optInt("curTemp") else null,
                currentWeatherCode = if (obj.has("curCode") && !obj.isNull("curCode")) obj.optInt("curCode") else null,
                currentIsDay = obj.optBoolean("curIsDay", true),
            )
        }.getOrNull()
    }
}

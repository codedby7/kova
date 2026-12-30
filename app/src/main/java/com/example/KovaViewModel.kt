package com.example

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CategoryNavStyle
import com.example.data.CityLocation
import com.example.data.CustomWallpaperStore
import com.example.data.SystemWallpaperTarget
import com.example.data.DockItem
import androidx.compose.ui.geometry.Offset
import com.example.data.DrawGestureCreateResult
import com.example.data.DrawShortcut
import com.example.data.DrawTemplateMatcher
import com.example.data.DrawerViewMode
import com.example.data.FocusRoutine
import com.example.data.HomeCanvasWidget
import com.example.data.InstalledApp
import com.example.data.LauncherSettings
import com.example.data.MediaPlaybackState
import com.example.data.KovaGestureAction
import com.example.data.KovaGestureSlot
import com.example.data.KovaPreferencesRepository
import com.example.data.WeatherCondition
import com.example.data.WeatherInfo
import com.example.data.WeatherRepository
import com.example.data.WidgetContainerLayout
import com.example.data.WidgetContainerSlot
import com.example.data.WidgetSlotItem
import com.example.system.DigitalWellbeingManager
import com.example.system.LauncherIntents
import com.example.system.KovaAccessibilityService
import com.example.system.KovaMediaListenerService
import com.example.system.KovaWidgetHostManager
import com.example.system.WellbeingSnapshot
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

private const val MAX_DRAW_SHORTCUTS = 12

enum class KovaAppRoute {
    SYSTEM_NAV,
    WIDGET_MANAGER,
    DRAWER_SETTINGS,
    DIGITAL_WELLBEING,
    GESTURES_SHORTCUTS,
    GENERAL_SETTINGS,
    THEME_STUDIO,
}

enum class ActiveSheet {
    NONE,
    FOCUS,
    WEATHER,
    APP_ACTIONS,
}

data class KovaHomeUiState(
    val settings: LauncherSettings = LauncherSettings(),
    val focus: FocusRoutine = FocusRoutine(),
    val weather: WeatherInfo = WeatherInfo(
        cityName = "Jaipur",
        temperatureC = 22,
        condition = WeatherCondition.PARTLY_CLOUDY,
        isLoading = true,
        hasData = false,
    ),
    val media: MediaPlaybackState = MediaPlaybackState(),
    val installedApps: List<InstalledApp> = emptyList(),
    val nowMillis: Long = System.currentTimeMillis(),
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val selectedAppForAction: InstalledApp? = null,
    val drawerOpen: Boolean = false,
    val activeAppRoute: KovaAppRoute? = null,
    val drawerViewMode: DrawerViewMode = DrawerViewMode.CATEGORIES,
    val isSleeping: Boolean = false,
    val accessibilityEnabled: Boolean = false,
    val citySearchResults: List<CityLocation> = emptyList(),
    val citySearching: Boolean = false,
    val citySearchError: String? = null,
    val drawerQuery: String = "",
    val wellbeing: WellbeingSnapshot = WellbeingSnapshot(),
    val pendingPauseApp: InstalledApp? = null,
)

class KovaViewModel(application: Application) : AndroidViewModel(application) {

    private val prefsRepo = KovaPreferencesRepository(application)
    private val weatherRepo = WeatherRepository()
    val widgetHostManager = KovaWidgetHostManager(application)

    private val _widgetTargetContainerId = MutableStateFlow<String?>(null)
    val widgetTargetContainerId: StateFlow<String?> = _widgetTargetContainerId.asStateFlow()
    private val _openWidgetPickerOnEntry = MutableStateFlow(false)
    val openWidgetPickerOnEntry: StateFlow<Boolean> = _openWidgetPickerOnEntry.asStateFlow()
    private val _resizingHomeWidgetId = MutableStateFlow<String?>(null)
    val resizingHomeWidgetId: StateFlow<String?> = _resizingHomeWidgetId.asStateFlow()

    private val _now = MutableStateFlow(System.currentTimeMillis())
    private val _weather = MutableStateFlow(
        WeatherInfo(
            cityName = "Jaipur",
            temperatureC = 22,
            condition = WeatherCondition.PARTLY_CLOUDY,
            isLoading = true,
            hasData = false,
        )
    )
    private val _focus = MutableStateFlow(FocusRoutine())
    private val _installedApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val _activeSheet = MutableStateFlow(ActiveSheet.NONE)
    private val _selectedAppForAction = MutableStateFlow<InstalledApp?>(null)
    private val _drawerOpen = MutableStateFlow(false)
    private val _activeAppRoute = MutableStateFlow<KovaAppRoute?>(null)
    private val _drawerViewMode = MutableStateFlow(DrawerViewMode.CATEGORIES)
    private val _isSleeping = MutableStateFlow(false)
    private val _accessibilityEnabled = MutableStateFlow(false)
    private val _citySearchResults = MutableStateFlow<List<CityLocation>>(emptyList())
    private val _citySearching = MutableStateFlow(false)
    private val _citySearchError = MutableStateFlow<String?>(null)
    private val _drawerQuery = MutableStateFlow("")
    private val _wellbeing = MutableStateFlow(WellbeingSnapshot())
    private val _pendingPauseApp = MutableStateFlow<InstalledApp?>(null)
    private val _showDefaultLauncherPrompt = MutableStateFlow(false)
    val showDefaultLauncherPrompt: StateFlow<Boolean> = _showDefaultLauncherPrompt.asStateFlow()
    private val timedPassExpiryByPkg = mutableMapOf<String, Long>()

    private val _settings = prefsRepo.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = LauncherSettings(),
    )

    private var lastFetchedCityKey: String? = null
    private var focusTickerJob: Job? = null
    private var citySearchJob: Job? = null
    private var openedSystemNavFromDrawer: Boolean = false
    private var returnToSystemNavOnBack: Boolean = false

    private data class OverlayState(
        val activeSheet: ActiveSheet,
        val selectedAppForAction: InstalledApp?,
        val drawerOpen: Boolean,
        val activeAppRoute: KovaAppRoute?,
        val drawerViewMode: DrawerViewMode,
        val isSleeping: Boolean,
        val accessibilityEnabled: Boolean,
        val citySearchResults: List<CityLocation>,
        val citySearching: Boolean,
        val citySearchError: String?,
        val drawerQuery: String,
        val wellbeing: WellbeingSnapshot,
        val pendingPauseApp: InstalledApp?,
    )

    private val drawerMetaFlow = combine(
        _drawerOpen,
        _activeAppRoute,
        _drawerViewMode,
        _selectedAppForAction,
    ) { open, route, mode, selectedApp -> Quad(open, route, mode, selectedApp) }

    private val wellbeingPairFlow = combine(_wellbeing, _pendingPauseApp) { wb, pauseApp -> wb to pauseApp }

    private val overlayFlow = combine(
        _activeSheet,
        drawerMetaFlow,
        combine(_isSleeping, _accessibilityEnabled) { sleeping, access -> sleeping to access },
        combine(_citySearchResults, _citySearching, _citySearchError, _drawerQuery) { results, searching, err, query ->
            Quad(results, searching, err, query)
        },
        wellbeingPairFlow,
    ) { sheet, drawerMeta, sysPair, cityQuad, wbPair ->
        OverlayState(
            activeSheet = sheet,
            selectedAppForAction = drawerMeta.fourth,
            drawerOpen = drawerMeta.first,
            activeAppRoute = drawerMeta.second,
            drawerViewMode = drawerMeta.third,
            isSleeping = sysPair.first,
            accessibilityEnabled = sysPair.second,
            citySearchResults = cityQuad.first,
            citySearching = cityQuad.second,
            citySearchError = cityQuad.third,
            drawerQuery = cityQuad.fourth,
            wellbeing = wbPair.first,
            pendingPauseApp = wbPair.second,
        )
    }

    private data class CoreState(
        val settings: LauncherSettings,
        val focus: FocusRoutine,
        val weather: WeatherInfo,
        val media: MediaPlaybackState,
    )

    private val coreFlow = combine(
        _settings,
        _focus,
        _weather,
        KovaMediaListenerService.mediaState,
    ) { settings, focus, weather, media ->
        CoreState(settings, focus, weather, media)
    }

    val uiState: StateFlow<KovaHomeUiState> = combine(
        coreFlow,
        _installedApps,
        _now,
        overlayFlow,
    ) { core, apps, now, overlay ->
        KovaHomeUiState(
            settings = core.settings,
            focus = core.focus,
            weather = core.weather,
            media = core.media,
            installedApps = apps,
            nowMillis = now,
            activeSheet = overlay.activeSheet,
            selectedAppForAction = overlay.selectedAppForAction,
            drawerOpen = overlay.drawerOpen,
            activeAppRoute = overlay.activeAppRoute,
            drawerViewMode = overlay.drawerViewMode,
            isSleeping = overlay.isSleeping,
            accessibilityEnabled = overlay.accessibilityEnabled,
            citySearchResults = overlay.citySearchResults,
            citySearching = overlay.citySearching,
            citySearchError = overlay.citySearchError,
            drawerQuery = overlay.drawerQuery,
            wellbeing = overlay.wellbeing,
            pendingPauseApp = overlay.pendingPauseApp,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KovaHomeUiState(),
    )

    init {
        startClockTicker()
        viewModelScope.launch {
            prefsRepo.ensureMigrated()
        }
        viewModelScope.launch {
            val cache = prefsRepo.weatherCacheFlow.first() ?: return@launch
            val settings = prefsRepo.settingsFlow.first()
            val now = System.currentTimeMillis()
            if (cache.isExpiredAt(now)) return@launch
            val sameCity = kotlin.math.abs(cache.latitude - settings.latitude) < 0.0001 &&
                kotlin.math.abs(cache.longitude - settings.longitude) < 0.0001
            if (!sameCity) return@launch
            if (cache.fetchedAtMillis <= _weather.value.fetchedAtMillis) return@launch
            cache.weatherInfoAt(now)?.let { _weather.value = it }
        }
        viewModelScope.launch {
            val savedFocus = prefsRepo.focusFlow.first()
            _focus.value = savedFocus
            if (savedFocus.isRunning) {
                startFocusTicker()
            }
        }
        viewModelScope.launch {
            _settings.collect { settings ->
                val cityKey = "${settings.cityName}|${settings.latitude}|${settings.longitude}"
                if (cityKey != lastFetchedCityKey) {
                    lastFetchedCityKey = cityKey
                    refreshWeather(settings.cityName, settings.latitude, settings.longitude)
                }
            }
        }
        viewModelScope.launch {
            val initialSettings = prefsRepo.settingsFlow.first()
            if (!initialSettings.hasSeenDefaultLauncherPrompt) {
                if (LauncherIntents.isDefaultLauncher(getApplication())) {
                    prefsRepo.setHasSeenDefaultLauncherPrompt(true)
                } else {
                    _showDefaultLauncherPrompt.value = true
                }
            }
        }
        refreshInstalledApps()
        refreshSystemFlags()
    }

    fun dismissDefaultLauncherPrompt() {
        _showDefaultLauncherPrompt.value = false
        viewModelScope.launch {
            prefsRepo.setHasSeenDefaultLauncherPrompt(true)
        }
    }

    fun refreshSystemFlags() {
        _accessibilityEnabled.value = KovaAccessibilityService.isEnabled()
        KovaMediaListenerService.syncListenerStatus(getApplication())
        refreshWellbeing()
    }

    fun refreshWellbeing() {
        viewModelScope.launch {
            val s = _settings.value
            val apps = _installedApps.value
            _wellbeing.value = DigitalWellbeingManager.loadSnapshot(
                context = getApplication(),
                installedApps = apps,
                pausedCategories = s.pausedCategories,
                categoryLimitsMinutes = s.categoryLimitsMinutes,
                pausedApps = s.pausedApps,
                appLimitsMinutes = s.appLimitsMinutes,
                mindfulPauseEnabled = s.mindfulPauseEnabled,
                settingsAddedApps = s.containerAddedApps,
            )
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            _installedApps.value = LauncherIntents.loadInstalledApps(getApplication())
            refreshWellbeing()
        }
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (isActive) {
                val nowMs = System.currentTimeMillis()
                _now.value = nowMs
                val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
                val sec = cal.get(Calendar.SECOND)
                val ms = cal.get(Calendar.MILLISECOND)
                val millisToNextMinute = ((60 - sec) * 1000L - ms).coerceIn(500L, 60_500L)
                delay(millisToNextMinute)
            }
        }
    }

    fun refreshWeather(
        cityName: String = _settings.value.cityName,
        latitude: Double = _settings.value.latitude,
        longitude: Double = _settings.value.longitude,
    ) {
        viewModelScope.launch {
            _weather.value = _weather.value.copy(
                cityName = cityName,
                isLoading = true,
                errorMessage = null,
            )
            weatherRepo.fetchForecast(cityName, latitude, longitude)
                .onSuccess { forecast ->
                    prefsRepo.saveWeatherCache(forecast)
                    _weather.value = forecast.weatherInfoAt(System.currentTimeMillis(), isFromCache = false)
                        ?: _weather.value.copy(
                            cityName = cityName,
                            isLoading = false,
                            errorMessage = getApplication<Application>().getString(R.string.weather_error_network),
                        )
                }
                .onFailure {
                    _weather.value = _weather.value.copy(
                        cityName = cityName,
                        isLoading = false,
                        errorMessage = getApplication<Application>().getString(R.string.weather_error_network),
                    )
                }
        }
    }

    fun searchCities(query: String) {
        citySearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _citySearchResults.value = emptyList()
            _citySearching.value = false
            _citySearchError.value = null
            return
        }
        citySearchJob = viewModelScope.launch {
            _citySearching.value = true
            _citySearchError.value = null
            delay(250L)
            weatherRepo.searchCities(trimmed)
                .onSuccess { results ->
                    _citySearchResults.value = results
                    _citySearching.value = false
                }
                .onFailure {
                    _citySearching.value = false
                    _citySearchError.value = getApplication<Application>().getString(R.string.weather_error_network)
                }
        }
    }

    fun selectCity(city: CityLocation) {
        viewModelScope.launch {
            prefsRepo.setCity(city)
            _citySearchResults.value = emptyList()
            _citySearchError.value = null
            closeSheet()
        }
    }

    suspend fun exportEncryptedBackup(password: String): String =
        prefsRepo.exportEncryptedBackup(password)

    suspend fun importEncryptedBackup(envelope: String, password: String): Boolean {
        val restored = prefsRepo.importEncryptedBackup(envelope, password)
        if (restored) {
            refreshWeather()
            refreshInstalledApps()
        }
        return restored
    }

    // Focus Routine
    fun startOrUpdateFocus(title: String, durationMinutes: Int) {
        val cleanTitle = title.trim().ifEmpty { "Deep Writing" }
        val mins = durationMinutes.coerceIn(5, 180)
        val totalSeconds = mins * 60L
        val endMs = System.currentTimeMillis() + totalSeconds * 1000L
        val updated = FocusRoutine(
            title = cleanTitle,
            totalMinutes = mins,
            remainingSeconds = totalSeconds,
            isRunning = true,
            endTimestampMs = endMs,
        )
        _focus.value = updated
        viewModelScope.launch { prefsRepo.saveFocus(updated) }
        startFocusTicker()
    }

    fun toggleFocusRunning() {
        val current = _focus.value
        if (current.isRunning) {
            focusTickerJob?.cancel()
            val paused = current.copy(isRunning = false, endTimestampMs = 0L)
            _focus.value = paused
            viewModelScope.launch { prefsRepo.saveFocus(paused) }
        } else {
            val remaining = if (current.remainingSeconds > 0L) {
                current.remainingSeconds
            } else {
                current.totalMinutes * 60L
            }
            val resumed = current.copy(
                remainingSeconds = remaining,
                isRunning = true,
                endTimestampMs = System.currentTimeMillis() + remaining * 1000L,
            )
            _focus.value = resumed
            viewModelScope.launch { prefsRepo.saveFocus(resumed) }
            startFocusTicker()
        }
    }

    fun resetFocus() {
        focusTickerJob?.cancel()
        val current = _focus.value
        val reset = current.copy(
            remainingSeconds = current.totalMinutes * 60L,
            isRunning = false,
            endTimestampMs = 0L,
        )
        _focus.value = reset
        viewModelScope.launch { prefsRepo.saveFocus(reset) }
    }

    private fun startFocusTicker() {
        focusTickerJob?.cancel()
        focusTickerJob = viewModelScope.launch {
            while (isActive) {
                val current = _focus.value
                if (!current.isRunning || current.endTimestampMs <= 0L) break
                val remaining = ((current.endTimestampMs - System.currentTimeMillis()) / 1000L)
                    .coerceAtLeast(0L)
                if (remaining == 0L) {
                    val finished = current.copy(
                        remainingSeconds = 0L,
                        isRunning = false,
                        endTimestampMs = 0L,
                    )
                    _focus.value = finished
                    prefsRepo.saveFocus(finished)
                    break
                } else {
                    _focus.value = current.copy(remainingSeconds = remaining)
                }
                delay(1000L)
            }
        }
    }

    // Settings & Theme
    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDarkTheme(enabled) }
    }

    fun setUse24HourClock(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setUse24HourClock(enabled) }
    }

    fun setShowGestureHints(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowGestureHints(enabled) }
    }

    fun setAutoGroupApps(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoGroupApps(enabled) }
    }

    fun setShowCategoryLabels(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowCategoryLabels(enabled) }
    }

    fun setShowFrequentRow(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setShowFrequentRow(enabled) }
    }

    fun setDefaultDrawerViewMode(mode: DrawerViewMode) {
        _drawerViewMode.value = mode
        viewModelScope.launch { prefsRepo.setDefaultDrawerViewMode(mode) }
    }

    fun setCategoryNavStyle(style: CategoryNavStyle) {
        viewModelScope.launch { prefsRepo.setCategoryNavStyle(style) }
    }

    fun toggleHiddenCategory(categoryId: String) {
        viewModelScope.launch { prefsRepo.toggleHiddenCategory(categoryId) }
    }

    fun toggleHiddenApp(packageName: String) {
        viewModelScope.launch { prefsRepo.toggleHiddenApp(packageName) }
    }

    fun reorderContainers(order: List<String>) {
        viewModelScope.launch { prefsRepo.setCategoryOrder(order) }
    }

    fun updateContainerMeta(containerId: String, newName: String, iconKey: String) {
        viewModelScope.launch { prefsRepo.updateContainerMeta(containerId, newName, iconKey) }
    }

    fun createCustomContainer(name: String, iconKey: String) {
        viewModelScope.launch { prefsRepo.addCustomContainer(name, iconKey) }
    }

    fun deleteContainer(containerId: String, isCustom: Boolean) {
        viewModelScope.launch { prefsRepo.deleteContainer(containerId, isCustom) }
    }

    fun restoreDefaultContainers() {
        viewModelScope.launch { prefsRepo.restoreDefaultContainers() }
    }

    fun setAppInContainer(containerId: String, packageName: String, include: Boolean) {
        viewModelScope.launch { prefsRepo.setAppMembershipInContainer(containerId, packageName, include) }
    }

    fun recordAppLaunch(packageName: String) {
        viewModelScope.launch { prefsRepo.recordAppLaunch(packageName) }
    }

    fun reorderDockItems(items: List<DockItem>) {
        viewModelScope.launch { prefsRepo.setHomeDockItems(items) }
    }

    fun toggleDockItem(item: DockItem) {
        viewModelScope.launch { prefsRepo.toggleHomeDockItem(item) }
    }

    fun removeDockItem(itemId: String) {
        viewModelScope.launch { prefsRepo.removeHomeDockItem(itemId) }
    }

    fun resetHomeDock() {
        viewModelScope.launch { prefsRepo.resetHomeDock() }
    }

    // Digital Wellbeing & Mindful Pause
    fun setMindfulPauseEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setMindfulPauseEnabled(enabled)
            refreshWellbeing()
        }
    }

    fun setMindfulPauseMessage(message: String) {
        viewModelScope.launch {
            prefsRepo.setMindfulPauseMessage(message)
        }
    }

    fun togglePausedCategory(categoryId: String) {
        viewModelScope.launch {
            prefsRepo.togglePausedCategory(categoryId)
            refreshWellbeing()
        }
    }

    fun setCategoryLimitMinutes(categoryId: String, minutes: Int) {
        viewModelScope.launch {
            prefsRepo.setCategoryLimitMinutes(categoryId, minutes)
            refreshWellbeing()
        }
    }

    fun setAppLimitMinutes(packageName: String, minutes: Int) {
        viewModelScope.launch {
            prefsRepo.setAppLimitMinutes(packageName, minutes)
            refreshWellbeing()
        }
    }

    fun togglePausedApp(packageName: String) {
        viewModelScope.launch {
            prefsRepo.togglePausedApp(packageName)
            refreshWellbeing()
        }
    }

    fun shouldPauseForApp(app: InstalledApp): Boolean {
        val s = _settings.value
        if (!s.mindfulPauseEnabled) return false
        val expiry = timedPassExpiryByPkg[app.packageName] ?: 0L
        if (System.currentTimeMillis() < expiry) return false
        if (app.packageName in s.pausedApps) return true
        val appEntry = _wellbeing.value.apps.firstOrNull { it.app.packageName == app.packageName }
        if (appEntry?.isOverLimit == true) return true
        val wbCat = DigitalWellbeingManager.resolveWellbeingCategory(app, s.containerAddedApps)
        if (wbCat.id in s.pausedCategories) return true
        val entry = _wellbeing.value.categories.firstOrNull { it.category == wbCat }
        return entry?.isOverLimit == true
    }

    fun requestMindfulPause(app: InstalledApp) {
        _pendingPauseApp.value = app
    }

    fun dismissMindfulPause() {
        _pendingPauseApp.value = null
    }

    fun grantTimedSessionPass(packageName: String, minutes: Int = 15) {
        timedPassExpiryByPkg[packageName] = System.currentTimeMillis() + minutes * 60_000L
        _pendingPauseApp.value = null
    }

    // Media Controls
    fun mediaPrevious() = KovaMediaListenerService.sendPrevious(getApplication())
    fun mediaPlayPause() = KovaMediaListenerService.sendPlayPause(getApplication())
    fun mediaNext() = KovaMediaListenerService.sendNext(getApplication())

    // Sleep gesture: always show the in-app overlay. A hardware lock powers
    // the screen off, where no tap can ever wake the device, so it is not
    // used here; the overlay can be woken by double-tap or power button.
    fun triggerSleep() {
        _isSleeping.value = true
    }

    fun wakeFromSleep() {
        _isSleeping.value = false
    }

    // Direct page navigation (Menu button -> System Pages Nav -> respective pages)
    fun goHome() {
        openedSystemNavFromDrawer = false
        returnToSystemNavOnBack = false
        _activeSheet.value = ActiveSheet.NONE
        _selectedAppForAction.value = null
        _pendingPauseApp.value = null
        _resizingHomeWidgetId.value = null
        _widgetTargetContainerId.value = null
        _openWidgetPickerOnEntry.value = false
        _activeAppRoute.value = null
        _drawerOpen.value = false
        _drawerQuery.value = ""
    }

    fun openSystemNav(fromDrawer: Boolean = false) {
        openedSystemNavFromDrawer = fromDrawer
        returnToSystemNavOnBack = false
        _activeSheet.value = ActiveSheet.NONE
        _drawerOpen.value = false
        _activeAppRoute.value = KovaAppRoute.SYSTEM_NAV
    }

    fun closeSystemNav() {
        _activeAppRoute.value = null
        if (openedSystemNavFromDrawer) {
            openedSystemNavFromDrawer = false
            _drawerOpen.value = true
        }
    }

    fun openWidgetsManager(
        fromSystemNav: Boolean = false,
        targetContainerId: String? = null,
        openPicker: Boolean = false,
    ) {
        _widgetTargetContainerId.value = targetContainerId
        _openWidgetPickerOnEntry.value = openPicker
        returnToSystemNavOnBack = fromSystemNav
        _activeSheet.value = ActiveSheet.NONE
        _drawerOpen.value = false
        _activeAppRoute.value = KovaAppRoute.WIDGET_MANAGER
    }

    fun addWidgetsToTopLoop(
        items: List<WidgetSlotItem>,
        targetContainerId: String? = null,
        layout: WidgetContainerLayout? = null,
    ) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val current = _settings.value.widgetContainers.toMutableList()
            if (targetContainerId != null) {
                val idx = current.indexOfFirst { it.id == targetContainerId }
                if (idx >= 0) {
                    val slot = current[idx]
                    val room = slot.remainingCapacity
                    val accepted = items.take(room)
                    val overflow = items.drop(room)
                    if (accepted.isNotEmpty()) {
                        current[idx] = slot.copy(items = slot.items + accepted)
                    }
                    overflow.forEach { widgetHostManager.deleteWidgetId(it.appWidgetId) }
                    prefsRepo.setWidgetContainers(current)
                    return@launch
                }
            }
            if (layout != null) {
                val accepted = items.take(layout.maxItems)
                val overflow = items.drop(layout.maxItems)
                overflow.forEach { widgetHostManager.deleteWidgetId(it.appWidgetId) }
                current.add(
                    WidgetContainerSlot(
                        layout = layout,
                        items = accepted,
                        isVisible = true,
                    )
                )
            } else {
                items.forEach { item ->
                    current.add(
                        WidgetContainerSlot(
                            layout = WidgetContainerLayout.SINGLE_HERO,
                            items = listOf(item),
                            isVisible = true,
                        )
                    )
                }
            }
            prefsRepo.setWidgetContainers(current)
        }
    }

    fun reorderWidgetContainers(orderedIds: List<String>) {
        viewModelScope.launch {
            val current = _settings.value.widgetContainers
            val byId = current.associateBy { it.id }
            val reordered = orderedIds.mapNotNull { byId[it] } +
                current.filter { it.id !in orderedIds.toSet() }
            prefsRepo.setWidgetContainers(reordered)
        }
    }

    fun toggleWidgetContainerVisibility(containerId: String) {
        viewModelScope.launch {
            val next = _settings.value.widgetContainers.map { slot ->
                if (slot.id == containerId) slot.copy(isVisible = !slot.isVisible) else slot
            }
            prefsRepo.setWidgetContainers(next)
        }
    }

    fun setWidgetContainerLayout(containerId: String, layout: WidgetContainerLayout) {
        viewModelScope.launch {
            val next = _settings.value.widgetContainers.map { slot ->
                if (slot.id == containerId) {
                    val kept = slot.items.take(layout.maxItems)
                    val dropped = slot.items.drop(layout.maxItems)
                    dropped.forEach { widgetHostManager.deleteWidgetId(it.appWidgetId) }
                    slot.copy(layout = layout, items = kept)
                } else slot
            }
            prefsRepo.setWidgetContainers(next)
        }
    }

    fun removeWidgetContainer(containerId: String) {
        viewModelScope.launch {
            val target = _settings.value.widgetContainers.firstOrNull { it.id == containerId }
            target?.items?.forEach { widgetHostManager.deleteWidgetId(it.appWidgetId) }
            val next = _settings.value.widgetContainers.filterNot { it.id == containerId }
            prefsRepo.setWidgetContainers(next)
        }
    }

    fun removeWidgetItemFromContainer(containerId: String, itemId: String) {
        viewModelScope.launch {
            val next = _settings.value.widgetContainers.mapNotNull { slot ->
                if (slot.id != containerId) {
                    slot
                } else {
                    val target = slot.items.firstOrNull { it.id == itemId }
                    if (target != null) widgetHostManager.deleteWidgetId(target.appWidgetId)
                    val remaining = slot.items.filterNot { it.id == itemId }
                    if (remaining.isEmpty()) null else slot.copy(items = remaining)
                }
            }
            prefsRepo.setWidgetContainers(next)
        }
    }

    fun addHomeCanvasWidgets(items: List<WidgetSlotItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val added = items.map { item ->
                val defW = item.minWidthDp.coerceAtLeast(96)
                val defH = item.minHeightDp.coerceAtLeast(64)
                HomeCanvasWidget(
                    appWidgetId = item.appWidgetId,
                    providerPackage = item.providerPackage,
                    providerClass = item.providerClass,
                    label = item.label,
                    defaultWidthDp = defW,
                    defaultHeightDp = defH,
                    widthDp = defW,
                    heightDp = defH,
                )
            }
            prefsRepo.setHomeCanvasWidgets(_settings.value.homeCanvasWidgets + added)
        }
    }

    fun moveHomeCanvasWidget(id: String, xDp: Float, yDp: Float) {
        viewModelScope.launch {
            val next = _settings.value.homeCanvasWidgets.map { w ->
                if (w.id == id) {
                    w.copy(
                        xDp = xDp.coerceAtLeast(0f),
                        yDp = yDp.coerceAtLeast(0f),
                    )
                } else w
            }
            prefsRepo.setHomeCanvasWidgets(next)
        }
    }

    fun resizeHomeCanvasWidget(id: String, widthDp: Int, heightDp: Int, xDp: Float? = null, yDp: Float? = null) {
        viewModelScope.launch {
            val next = _settings.value.homeCanvasWidgets.map { w ->
                if (w.id == id) {
                    w.copy(
                        widthDp = widthDp.coerceAtLeast(96),
                        heightDp = heightDp.coerceAtLeast(64),
                        xDp = xDp?.coerceAtLeast(0f) ?: w.xDp,
                        yDp = yDp?.coerceAtLeast(0f) ?: w.yDp,
                    )
                } else w
            }
            prefsRepo.setHomeCanvasWidgets(next)
        }
    }

    fun resetHomeCanvasWidgetSize(id: String) {
        viewModelScope.launch {
            val next = _settings.value.homeCanvasWidgets.map { w ->
                if (w.id == id) {
                    w.copy(
                        widthDp = w.defaultWidthDp.coerceAtLeast(96),
                        heightDp = w.defaultHeightDp.coerceAtLeast(64),
                    )
                } else w
            }
            prefsRepo.setHomeCanvasWidgets(next)
        }
    }

    fun removeHomeCanvasWidget(id: String) {
        viewModelScope.launch {
            if (_resizingHomeWidgetId.value == id) {
                _resizingHomeWidgetId.value = null
            }
            val target = _settings.value.homeCanvasWidgets.firstOrNull { it.id == id }
            if (target != null) {
                widgetHostManager.deleteWidgetId(target.appWidgetId)
            }
            val next = _settings.value.homeCanvasWidgets.filterNot { it.id == id }
            prefsRepo.setHomeCanvasWidgets(next)
        }
    }

    fun startResizingHomeWidget(id: String) {
        _resizingHomeWidgetId.value = id
        _activeSheet.value = ActiveSheet.NONE
        _drawerOpen.value = false
        _activeAppRoute.value = null
    }

    fun finishResizingHomeWidget() {
        _resizingHomeWidgetId.value = null
    }

    fun openDrawerSettings(fromSystemNav: Boolean = false) {
        refreshInstalledApps()
        returnToSystemNavOnBack = fromSystemNav
        _activeSheet.value = ActiveSheet.NONE
        _drawerOpen.value = false
        _activeAppRoute.value = KovaAppRoute.DRAWER_SETTINGS
    }

    fun openDigitalWellbeing(fromSystemNav: Boolean = false) {
        refreshWellbeing()
        returnToSystemNavOnBack = fromSystemNav
        _activeSheet.value = ActiveSheet.NONE
        _drawerOpen.value = false
        _activeAppRoute.value = KovaAppRoute.DIGITAL_WELLBEING
    }

    fun openGesturesShortcuts(fromSystemNav: Boolean = false) {
        refreshSystemFlags()
        refreshInstalledApps()
        returnToSystemNavOnBack = fromSystemNav
        _activeSheet.value = ActiveSheet.NONE
        _drawerOpen.value = false
        _activeAppRoute.value = KovaAppRoute.GESTURES_SHORTCUTS
    }

    fun setGestureAssignment(slot: KovaGestureSlot, action: KovaGestureAction) {
        viewModelScope.launch { prefsRepo.setGestureAssignment(slot.id, action.id) }
    }

    fun setDrawGestureAppPackage(packageName: String) {
        viewModelScope.launch { prefsRepo.setDrawGestureAppPackage(packageName) }
    }

    /**
     * Creates an unassigned drawn gesture from a raw stroke. The app is
     * chosen afterwards from the gestures list. Rejects strokes that are
     * too similar to an existing gesture so two apps can never race on
     * (nearly) the same drawing.
     */
    fun createDrawGesture(rawPoints: List<Offset>): DrawGestureCreateResult {
        val template = DrawTemplateMatcher.normalizeToTemplate(rawPoints)
            ?: return DrawGestureCreateResult.INVALID
        val existing = _settings.value.drawShortcuts
        if (DrawTemplateMatcher.isTooSimilarToExisting(template, existing)) {
            return DrawGestureCreateResult.TOO_SIMILAR
        }
        val shortcut = DrawShortcut(
            id = "draw_${System.currentTimeMillis()}",
            packageName = "",
            template = template,
        )
        viewModelScope.launch {
            prefsRepo.setDrawShortcuts((_settings.value.drawShortcuts + shortcut).takeLast(MAX_DRAW_SHORTCUTS))
        }
        return DrawGestureCreateResult.SAVED
    }

    fun setDrawShortcutApp(id: String, packageName: String) {
        viewModelScope.launch {
            prefsRepo.setDrawShortcuts(
                _settings.value.drawShortcuts.map {
                    if (it.id == id) it.copy(packageName = packageName) else it
                }
            )
        }
    }

    fun removeDrawShortcut(id: String) {
        viewModelScope.launch {
            prefsRepo.setDrawShortcuts(_settings.value.drawShortcuts.filterNot { it.id == id })
        }
    }

    fun setHapticFeedbackOnGesture(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticFeedbackOnGesture(enabled) }
    }

    fun setGestureConflictDetection(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setGestureConflictDetection(enabled) }
    }

    fun openGeneralSettings(fromSystemNav: Boolean = false) {
        refreshSystemFlags()
        returnToSystemNavOnBack = fromSystemNav
        _activeSheet.value = ActiveSheet.NONE
        _drawerOpen.value = false
        _activeAppRoute.value = KovaAppRoute.GENERAL_SETTINGS
    }

    fun openThemeStudio(fromSystemNav: Boolean = false) {
        returnToSystemNavOnBack = fromSystemNav
        _activeSheet.value = ActiveSheet.NONE
        _drawerOpen.value = false
        _activeAppRoute.value = KovaAppRoute.THEME_STUDIO
    }

    fun closeAppPage() {
        if (returnToSystemNavOnBack) {
            returnToSystemNavOnBack = false
            _activeAppRoute.value = KovaAppRoute.SYSTEM_NAV
        } else {
            _activeAppRoute.value = null
        }
    }

    fun setCustomWallpaper(uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                CustomWallpaperStore.importFromUri(getApplication(), uri)
            }
            if (path != null) {
                prefsRepo.setCustomWallpaperPath(path)
                // Also update the real system wallpaper (home + lock), so
                // surfaces outside Kova - notably Recents, which draws the
                // system wallpaper behind app cards - follow the new image
                // instead of showing whatever was set before Kova.
                withContext(Dispatchers.IO) {
                    CustomWallpaperStore.applyAsSystemWallpaper(
                        getApplication(), path, SystemWallpaperTarget.BOTH,
                    )
                }
            }
            onResult(path != null)
        }
    }

    fun clearCustomWallpaper() {
        viewModelScope.launch {
            prefsRepo.setCustomWallpaperPath("")
            withContext(Dispatchers.IO) {
                CustomWallpaperStore.deleteStored(getApplication())
            }
        }
    }

    fun applySystemWallpaper(target: SystemWallpaperTarget, onResult: (Boolean) -> Unit) {
        val path = _settings.value.customWallpaperPath
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                CustomWallpaperStore.applyAsSystemWallpaper(getApplication(), path, target)
            }
            onResult(ok)
        }
    }

    fun applyTheme(themeId: String, darkMode: Boolean) {
        viewModelScope.launch {
            prefsRepo.setTheme(themeId, darkMode)
            returnToSystemNavOnBack = false
            openedSystemNavFromDrawer = false
            _activeAppRoute.value = null
        }
    }

    fun openDrawer() {
        refreshInstalledApps()
        _drawerViewMode.value = _settings.value.defaultDrawerViewMode
        _activeAppRoute.value = null
        _drawerQuery.value = ""
        _drawerOpen.value = true
    }

    fun closeDrawer() {
        _drawerOpen.value = false
        _drawerQuery.value = ""
    }

    fun setDrawerViewMode(mode: DrawerViewMode) {
        _drawerViewMode.value = mode
    }

    fun openAppActions(app: InstalledApp) {
        _selectedAppForAction.value = app
        _activeSheet.value = ActiveSheet.APP_ACTIONS
    }

    // Utility picker sheets
    fun openSheet(sheet: ActiveSheet) {
        _activeSheet.value = sheet
    }

    fun updateDrawerQuery(query: String) {
        _drawerQuery.value = query
    }

    fun closeSheet() {
        _activeSheet.value = ActiveSheet.NONE
        _selectedAppForAction.value = null
        _citySearchResults.value = emptyList()
        _citySearchError.value = null
    }

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
    )
}

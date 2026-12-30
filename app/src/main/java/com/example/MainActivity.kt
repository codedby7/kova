package com.example

import android.app.Activity
import android.app.KeyguardManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DockItem
import com.example.data.DockSlotType
import com.example.data.IconPackStyle
import com.example.data.InstalledApp
import com.example.data.KovaGestureAction
import com.example.data.KovaGestureCatalog
import com.example.data.KovaGestureSlot
import com.example.data.KovaThemeCatalog
import com.example.system.LauncherIntents
import com.example.ui.components.KovaMenuTab
import com.example.ui.screens.DefaultLauncherPromptDialog
import com.example.ui.screens.MindfulPauseDialog
import com.example.ui.screens.KovaAppDrawer
import com.example.ui.screens.KovaAppDrawerSettingsScreen
import com.example.ui.screens.KovaDigitalWellbeingScreen
import com.example.ui.screens.KovaGeneralSettingsScreen
import com.example.ui.screens.KovaGesturesScreen
import com.example.ui.screens.KovaHiddenVaultDialog
import com.example.ui.screens.KovaHomeScreen
import com.example.ui.screens.KovaModalSheets
import com.example.ui.screens.KovaSystemNavScreen
import com.example.ui.screens.KovaThemesScreen
import com.example.ui.screens.KovaWidgetsScreen
import com.example.ui.theme.KovaTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: KovaViewModel by viewModels()

    private var homePressSignal = androidx.compose.runtime.mutableIntStateOf(0)

    override fun onStart() {
        super.onStart()
        viewModel.widgetHostManager.startListening()
    }

    override fun onStop() {
        super.onStop()
        viewModel.widgetHostManager.stopListening()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (
            intent.action == Intent.ACTION_MAIN &&
            (intent.hasCategory(Intent.CATEGORY_HOME) ||
                intent.hasCategory(Intent.CATEGORY_LAUNCHER) ||
                intent.categories.isNullOrEmpty())
        ) {
            viewModel.goHome()
            homePressSignal.intValue += 1
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val showDefaultLauncherPrompt by viewModel.showDefaultLauncherPrompt.collectAsStateWithLifecycle()
            val widgetTargetContainerId by viewModel.widgetTargetContainerId.collectAsStateWithLifecycle()
            val openWidgetPickerOnEntry by viewModel.openWidgetPickerOnEntry.collectAsStateWithLifecycle()
            val resizingHomeWidgetId by viewModel.resizingHomeWidgetId.collectAsStateWithLifecycle()
            val context = LocalContext.current
            val scope = rememberCoroutineScope()

            // Back at the home root must stay in Kova (as default launcher,
            // finishing the activity would drop to the previous launcher).
            // Overlay screens (drawer, settings pages, sheets, dialogs) have
            // their own BackHandlers registered later, which take precedence.
            val atHomeRoot = !uiState.drawerOpen &&
                uiState.activeAppRoute == null &&
                uiState.activeSheet == ActiveSheet.NONE &&
                uiState.selectedAppForAction == null &&
                uiState.pendingPauseApp == null &&
                !uiState.isSleeping
            BackHandler(enabled = atHomeRoot) { /* consume: stay on home */ }
            val snackbarHostState = remember { SnackbarHostState() }
            val lifecycleOwner = LocalLifecycleOwner.current

            val activeTheme = remember(uiState.settings.activeThemeId) {
                KovaThemeCatalog.findById(uiState.settings.activeThemeId)
            }
            val activePalette = remember(activeTheme, uiState.settings.darkTheme) {
                activeTheme.palette(uiState.settings.darkTheme)
            }

            LaunchedEffect(activePalette.isDark) {
                val style = if (activePalette.isDark) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            // While sleeping the screen must look completely off: hide the
            // system bars, restore them on wake.
            val localView = LocalView.current
            LaunchedEffect(uiState.isSleeping) {
                val window = (localView.context as Activity).window
                val controller = WindowCompat.getInsetsController(window, localView)
                if (uiState.isSleeping) {
                    controller.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.hide(WindowInsetsCompat.Type.systemBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.systemBars())
                }
            }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        viewModel.refreshSystemFlags()
                        viewModel.refreshInstalledApps()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            fun showMessage(msg: String) {
                scope.launch { snackbarHostState.showSnackbar(msg) }
            }

            fun showNotFound() = showMessage(context.getString(R.string.msg_app_not_found))

            fun launchInstalledAppNow(app: InstalledApp) {
                if (LauncherIntents.launchApp(context, app.packageName, app.activityName)) {
                    viewModel.recordAppLaunch(app.packageName)
                    viewModel.closeDrawer()
                } else {
                    showNotFound()
                }
            }

            fun launchInstalledApp(app: InstalledApp) {
                if (viewModel.shouldPauseForApp(app)) {
                    viewModel.requestMindfulPause(app)
                } else {
                    launchInstalledAppNow(app)
                }
            }

            fun handleMenuTab(tab: KovaMenuTab) {
                when (tab) {
                    KovaMenuTab.HOME -> viewModel.goHome()
                    KovaMenuTab.APPS -> viewModel.openDrawer()
                    KovaMenuTab.THEMES -> viewModel.openThemeStudio()
                    KovaMenuTab.SETTINGS -> viewModel.openGeneralSettings()
                }
            }

            var showHiddenVault by remember { mutableStateOf(false) }
            val homePressCount by homePressSignal

            LaunchedEffect(homePressCount) {
                if (homePressCount > 0) {
                    showHiddenVault = false
                }
            }

            val vaultAuthLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult(),
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    showHiddenVault = true
                }
            }

            val defaultLauncherRoleLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult(),
            ) {
                viewModel.refreshSystemFlags()
            }

            fun openHiddenVaultProtected() {
                val km = context.getSystemService(KeyguardManager::class.java)
                if (km != null && km.isDeviceSecure) {
                    @Suppress("DEPRECATION")
                    val intent = km.createConfirmDeviceCredentialIntent(
                        context.getString(R.string.vault_unlock_prompt),
                        null,
                    )
                    if (intent != null) {
                        vaultAuthLauncher.launch(intent)
                        return
                    }
                }
                showHiddenVault = true
            }

            fun executeGestureAction(action: KovaGestureAction) {
                when (action) {
                    KovaGestureAction.SLEEP_SCREEN -> viewModel.triggerSleep()
                    KovaGestureAction.GOOGLE_SEARCH -> {
                        if (!LauncherIntents.launchGoogleSearch(context)) {
                            viewModel.openDrawer()
                        }
                    }
                    KovaGestureAction.NOTIFICATION_WINDOW -> {
                        if (!LauncherIntents.tryOpenNotifications(context)) {
                            scope.launch {
                                val res = snackbarHostState.showSnackbar(
                                    message = context.getString(R.string.gestures_accessibility_required_msg),
                                    actionLabel = context.getString(R.string.gestures_accessibility_enable),
                                    duration = SnackbarDuration.Short,
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    LauncherIntents.openAccessibilitySettings(context)
                                }
                            }
                        }
                    }
                    KovaGestureAction.CONTROL_CENTER -> {
                        if (!LauncherIntents.tryOpenQuickSettings(context)) {
                            scope.launch {
                                val res = snackbarHostState.showSnackbar(
                                    message = context.getString(R.string.gestures_accessibility_required_msg),
                                    actionLabel = context.getString(R.string.gestures_accessibility_enable),
                                    duration = SnackbarDuration.Short,
                                )
                                if (res == SnackbarResult.ActionPerformed) {
                                    LauncherIntents.openAccessibilitySettings(context)
                                }
                            }
                        }
                    }
                    KovaGestureAction.APP_DRAWER -> viewModel.openDrawer()
                    KovaGestureAction.QUICK_SHORTCUT -> {
                        val pkg = uiState.settings.drawGestureAppPackage
                        val target = uiState.installedApps.firstOrNull { it.packageName == pkg }
                        if (target != null) {
                            launchInstalledApp(target)
                        } else if (pkg.isNotBlank() && LauncherIntents.launchApp(context, pkg)) {
                            viewModel.recordAppLaunch(pkg)
                        } else {
                            showMessage(context.getString(R.string.gestures_shortcut_unset))
                            viewModel.openGesturesShortcuts(fromSystemNav = false)
                        }
                    }
                    KovaGestureAction.HIDDEN_VAULT -> openHiddenVaultProtected()
                    KovaGestureAction.DIGITAL_WELLBEING -> {
                        viewModel.refreshWellbeing()
                        viewModel.openDigitalWellbeing(fromSystemNav = false)
                    }
                    KovaGestureAction.LAUNCHER_SETTINGS -> viewModel.openSystemNav(fromDrawer = false)
                    KovaGestureAction.FOCUS_MODE -> viewModel.openSheet(ActiveSheet.FOCUS)
                    KovaGestureAction.NONE -> Unit
                }
            }

            fun dispatchSlot(slot: KovaGestureSlot) {
                val action = KovaGestureCatalog.resolveAction(uiState.settings.gestureAssignments, slot)
                executeGestureAction(action)
            }

            KovaTheme(
                palette = activePalette,
                fontStyle = activeTheme.fontStyle,
                useDefaultIcons = activeTheme.iconPack == IconPackStyle.DEFAULT,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // 1. Clean Kova Minimal Home Screen Canvas
                    KovaHomeScreen(
                        uiState = uiState,
                        snackbarHostState = snackbarHostState,
                        onWeatherClick = { viewModel.openSheet(ActiveSheet.WEATHER) },
                        widgetHostManager = viewModel.widgetHostManager,
                        resizingHomeWidgetId = resizingHomeWidgetId,
                        onStartResizingHomeWidget = { viewModel.startResizingHomeWidget(it) },
                        onFinishResizingHomeWidget = { viewModel.finishResizingHomeWidget() },
                        onMoveHomeWidgetCommit = { id, x, y -> viewModel.moveHomeCanvasWidget(id, x, y) },
                        onResizeHomeWidgetCommit = { id, w, h, x, y ->
                            viewModel.resizeHomeCanvasWidget(id, w, h, x, y)
                        },
                        onResetHomeWidgetDefaultSize = { viewModel.resetHomeCanvasWidgetSize(it) },
                        onRemoveHomeWidget = { viewModel.removeHomeCanvasWidget(it) },
                        onOpenWidgetManager = {
                            viewModel.openWidgetsManager(fromSystemNav = false, openPicker = false)
                        },
                        onAddWidgetToContainer = { containerId ->
                            viewModel.openWidgetsManager(
                                fromSystemNav = false,
                                targetContainerId = containerId,
                                openPicker = true,
                            )
                        },
                        onDoubleTapEmpty = { dispatchSlot(KovaGestureSlot.DOUBLE_TAP_EMPTY) },
                        onWakeFromSleep = { viewModel.wakeFromSleep() },
                        onSwipeDownAnywhere = { dispatchSlot(KovaGestureSlot.SWIPE_DOWN_ANYWHERE) },
                        onSwipeDownTopRight = { dispatchSlot(KovaGestureSlot.SWIPE_DOWN_TOP_RIGHT) },
                        onSwipeUpDock = { dispatchSlot(KovaGestureSlot.SWIPE_UP_DOCK) },
                        onDrawCircleOrM = { dispatchSlot(KovaGestureSlot.DRAW_CIRCLE_M) },
                        onLaunchDrawShortcutApp = { pkg ->
                            val target = uiState.installedApps.firstOrNull { it.packageName == pkg }
                            if (target != null) {
                                launchInstalledApp(target)
                            } else if (pkg.isNotBlank() && LauncherIntents.launchApp(context, pkg)) {
                                viewModel.recordAppLaunch(pkg)
                            } else {
                                showNotFound()
                            }
                        },
                        onTwoFingerSwipeUp = { dispatchSlot(KovaGestureSlot.TWO_FINGER_SWIPE_UP) },
                        onSwipeLeftHome = { dispatchSlot(KovaGestureSlot.SWIPE_LEFT_HOME) },
                        onSwipeRightHome = { dispatchSlot(KovaGestureSlot.SWIPE_RIGHT_HOME) },
                        onLongPressEmpty = { dispatchSlot(KovaGestureSlot.LONG_PRESS_EMPTY) },
                        onDockItemClick = { item ->
                            val builtIn = item.builtInType
                            if (builtIn != null) {
                                val launched = when (builtIn) {
                                    DockSlotType.PHONE -> LauncherIntents.launchDialer(context)
                                    DockSlotType.MESSAGES -> LauncherIntents.launchMessages(context)
                                    DockSlotType.CAMERA -> LauncherIntents.launchCamera(context)
                                }
                                if (!launched) showNotFound()
                            } else {
                                val pkg = item.packageName.orEmpty()
                                val dockApp = uiState.installedApps.firstOrNull { it.packageName == pkg }
                                if (dockApp != null) {
                                    launchInstalledApp(dockApp)
                                } else if (pkg.isNotBlank() && LauncherIntents.launchApp(context, pkg)) {
                                    viewModel.recordAppLaunch(pkg)
                                } else {
                                    showNotFound()
                                }
                            }
                        },
                        onDockItemLongClick = { viewModel.openDrawerSettings(fromSystemNav = false) },
                    )

                    // 2. Full-screen Categorized App Drawer (clean single Menu button beside search bar)
                    AnimatedVisibility(
                        visible = uiState.drawerOpen,
                        enter = slideInVertically(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.88f),
                            initialOffsetY = { (it * 0.35f).toInt() },
                        ) + fadeIn(),
                        exit = slideOutVertically(
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            targetOffsetY = { (it * 0.35f).toInt() },
                        ) + fadeOut(),
                    ) {
                        KovaAppDrawer(
                            uiState = uiState,
                            onClose = { viewModel.closeDrawer() },
                            onQueryChange = { viewModel.updateDrawerQuery(it) },
                            onViewModeChange = { viewModel.setDrawerViewMode(it) },
                            onLaunchApp = { app -> launchInstalledApp(app) },
                            onAppLongClick = { app -> viewModel.openAppActions(app) },
                            onSearchWeb = { query ->
                                if (LauncherIntents.launchGoogleSearch(context, query)) {
                                    viewModel.closeDrawer()
                                } else {
                                    showNotFound()
                                }
                            },
                            onOpenMenu = { viewModel.openSystemNav(fromDrawer = true) },
                            onVoiceUnavailable = {
                                showMessage(context.getString(R.string.msg_voice_unavailable))
                            },
                        )
                    }

                    // 3. Dedicated System Pages Nav, Theme Studio & General Settings
                    val activeRoute = uiState.activeAppRoute
                    AnimatedVisibility(
                        visible = activeRoute != null,
                        enter = slideInHorizontally(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.90f),
                            initialOffsetX = { it / 4 },
                        ) + fadeIn(),
                        exit = slideOutHorizontally(
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            targetOffsetX = { it / 4 },
                        ) + fadeOut(),
                    ) {
                        AnimatedContent(
                            targetState = activeRoute,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "directRouteTransition",
                        ) { route ->
                            when (route) {
                                KovaAppRoute.SYSTEM_NAV -> KovaSystemNavScreen(
                                    onBack = { viewModel.closeSystemNav() },
                                    onOpenWidgets = { viewModel.openWidgetsManager(fromSystemNav = true) },
                                    onOpenDrawerSettings = { viewModel.openDrawerSettings(fromSystemNav = true) },
                                    onOpenWellbeing = { viewModel.openDigitalWellbeing(fromSystemNav = true) },
                                    onOpenGestures = { viewModel.openGesturesShortcuts(fromSystemNav = true) },
                                    onOpenThemes = { viewModel.openThemeStudio(fromSystemNav = true) },
                                    onOpenGeneralSettings = { viewModel.openGeneralSettings(fromSystemNav = true) },
                                )

                                KovaAppRoute.WIDGET_MANAGER -> KovaWidgetsScreen(
                                    uiState = uiState,
                                    widgetHostManager = viewModel.widgetHostManager,
                                    initialTargetContainerId = widgetTargetContainerId,
                                    openPickerInitially = openWidgetPickerOnEntry,
                                    onBack = { viewModel.closeAppPage() },
                                    onAddWidgets = { items, targetId, layout ->
                                        viewModel.addWidgetsToTopLoop(items, targetId, layout)
                                    },
                                    onAddHomeWidgets = { items ->
                                        viewModel.addHomeCanvasWidgets(items)
                                    },
                                    onResizeHomeWidgetOnHome = { id ->
                                        viewModel.startResizingHomeWidget(id)
                                    },
                                    onResetHomeWidgetSize = { id ->
                                        viewModel.resetHomeCanvasWidgetSize(id)
                                    },
                                    onRemoveHomeWidget = { id ->
                                        viewModel.removeHomeCanvasWidget(id)
                                    },
                                    onReorderContainers = { viewModel.reorderWidgetContainers(it) },
                                    onToggleVisibility = { viewModel.toggleWidgetContainerVisibility(it) },
                                    onChangeLayout = { id, layout ->
                                        viewModel.setWidgetContainerLayout(id, layout)
                                    },
                                    onRemoveContainer = { viewModel.removeWidgetContainer(it) },
                                    onRemoveWidgetItem = { cId, iId ->
                                        viewModel.removeWidgetItemFromContainer(cId, iId)
                                    },
                                    onShowMessage = { showMessage(it) },
                                )

                                KovaAppRoute.DRAWER_SETTINGS -> KovaAppDrawerSettingsScreen(
                                    uiState = uiState,
                                    onBack = { viewModel.closeAppPage() },
                                    onSetDefaultViewMode = { viewModel.setDefaultDrawerViewMode(it) },
                                    onSetCategoryNavStyle = { viewModel.setCategoryNavStyle(it) },
                                    onReorderDockItems = { viewModel.reorderDockItems(it) },
                                    onToggleDockItem = { viewModel.toggleDockItem(it) },
                                    onRemoveDockItem = { viewModel.removeDockItem(it) },
                                    onResetHomeDock = { viewModel.resetHomeDock() },
                                    onReorderContainers = { viewModel.reorderContainers(it) },
                                    onUpdateContainerMeta = { id, name, iconKey ->
                                        viewModel.updateContainerMeta(id, name, iconKey)
                                    },
                                    onToggleContainerVisibility = { viewModel.toggleHiddenCategory(it) },
                                    onCreateCustomContainer = { name, iconKey ->
                                        viewModel.createCustomContainer(name, iconKey)
                                    },
                                    onDeleteContainer = { id, isCustom ->
                                        viewModel.deleteContainer(id, isCustom)
                                    },
                                    onRestoreDefaultContainers = { viewModel.restoreDefaultContainers() },
                                    onSetAppInContainer = { id, pkg, include ->
                                        viewModel.setAppInContainer(id, pkg, include)
                                    },
                                    onToggleHiddenApp = { viewModel.toggleHiddenApp(it) },
                                    onShowCategoryLabelsChange = { viewModel.setShowCategoryLabels(it) },
                                    onAutoGroupAppsChange = { viewModel.setAutoGroupApps(it) },
                                    onShowFrequentRowChange = { viewModel.setShowFrequentRow(it) },
                                )

                                KovaAppRoute.DIGITAL_WELLBEING -> KovaDigitalWellbeingScreen(
                                    uiState = uiState,
                                    onBack = { viewModel.closeAppPage() },
                                    onRequestUsageAccess = { LauncherIntents.openUsageAccessSettings(context) },
                                    onMindfulPauseToggle = { viewModel.setMindfulPauseEnabled(it) },
                                    onMindfulPauseMessageSave = { viewModel.setMindfulPauseMessage(it) },
                                    onTogglePausedCategory = { viewModel.togglePausedCategory(it) },
                                    onSetCategoryLimit = { catId, mins -> viewModel.setCategoryLimitMinutes(catId, mins) },
                                    onSetAppLimit = { pkg, mins -> viewModel.setAppLimitMinutes(pkg, mins) },
                                    onTogglePausedApp = { pkg -> viewModel.togglePausedApp(pkg) },
                                )

                                KovaAppRoute.GESTURES_SHORTCUTS -> KovaGesturesScreen(
                                    uiState = uiState,
                                    onBack = { viewModel.closeAppPage() },
                                    onAssignAction = { slot, action -> viewModel.setGestureAssignment(slot, action) },
                                    onSelectDrawShortcutApp = { pkg -> viewModel.setDrawGestureAppPackage(pkg) },
                                    onCreateDrawGesture = { pts -> viewModel.createDrawGesture(pts) },
                                    onSetDrawShortcutApp = { id, pkg -> viewModel.setDrawShortcutApp(id, pkg) },
                                    onRemoveDrawShortcut = { id -> viewModel.removeDrawShortcut(id) },
                                    onHapticsChange = { viewModel.setHapticFeedbackOnGesture(it) },
                                    onConflictDetectionChange = { viewModel.setGestureConflictDetection(it) },
                                    onOpenAccessibilitySettings = { LauncherIntents.openAccessibilitySettings(context) },
                                )

                                KovaAppRoute.GENERAL_SETTINGS -> KovaGeneralSettingsScreen(
                                    uiState = uiState,
                                    onBack = { viewModel.closeAppPage() },
                                    onUse24hChange = { viewModel.setUse24HourClock(it) },
                                    onShowHintsChange = { viewModel.setShowGestureHints(it) },
                                    onOpenWeatherPicker = { viewModel.openSheet(ActiveSheet.WEATHER) },
                                    onOpenHomeSettings = { LauncherIntents.openHomeSettings(context) },
                                    onOpenAccessibilitySettings = { LauncherIntents.openAccessibilitySettings(context) },
                                    onOpenMediaListenerSettings = { LauncherIntents.openNotificationListenerSettings(context) },
                                    onExportEncryptedBackup = { password -> viewModel.exportEncryptedBackup(password) },
                                    onImportEncryptedBackup = { envelope, password ->
                                        viewModel.importEncryptedBackup(envelope, password)
                                    },
                                    onBackupMessage = { showMessage(it) },
                                )

                                KovaAppRoute.THEME_STUDIO -> KovaThemesScreen(
                                    activeThemeId = uiState.settings.activeThemeId,
                                    activeDarkMode = uiState.settings.darkTheme,
                                    customWallpaperPath = uiState.settings.customWallpaperPath,
                                    onBack = { viewModel.closeAppPage() },
                                    onApplyTheme = { themeId, darkMode ->
                                        viewModel.applyTheme(themeId, darkMode)
                                        val applied = KovaThemeCatalog.findById(themeId)
                                        showMessage(context.getString(R.string.themes_applied_toast, applied.name))
                                    },
                                    onCustomWallpaperPicked = { uri ->
                                        viewModel.setCustomWallpaper(uri) { ok ->
                                            showMessage(
                                                context.getString(
                                                    if (ok) R.string.wallpaper_applied_toast
                                                    else R.string.wallpaper_failed_toast
                                                )
                                            )
                                        }
                                    },
                                    onClearCustomWallpaper = {
                                        viewModel.clearCustomWallpaper()
                                        showMessage(context.getString(R.string.wallpaper_applied_toast))
                                    },
                                    onApplySystemWallpaper = { target ->
                                        viewModel.applySystemWallpaper(target) { ok ->
                                            showMessage(
                                                context.getString(
                                                    if (ok) R.string.wallpaper_system_applied_toast
                                                    else R.string.wallpaper_system_failed_toast
                                                )
                                            )
                                        }
                                    },
                                )

                                null -> Unit
                            }
                        }
                    }
                }

                // Utility pickers only (Focus, Weather City, App Actions, Dock Slot)
                KovaModalSheets(
                    uiState = uiState,
                    onDismiss = { viewModel.closeSheet() },
                    onStartFocus = { title, mins -> viewModel.startOrUpdateFocus(title, mins) },
                    onToggleFocusRunning = { viewModel.toggleFocusRunning() },
                    onResetFocus = { viewModel.resetFocus() },
                    onSearchCities = { viewModel.searchCities(it) },
                    onSelectCity = { viewModel.selectCity(it) },
                    onLaunchApp = { app -> launchInstalledApp(app) },
                    onOpenAppInfo = { app ->
                        if (!LauncherIntents.openAppInfo(context, app.packageName)) showNotFound()
                    },
                    onToggleAppInDock = { app ->
                        val wasInDock = uiState.settings.homeDockItems.any { it.packageName == app.packageName }
                        viewModel.toggleDockItem(DockItem.app(app.packageName))
                        showMessage(
                            context.getString(
                                if (wasInDock) R.string.msg_removed_from_dock else R.string.msg_added_to_dock,
                            ),
                        )
                    },
                )

                val pausedApp = uiState.pendingPauseApp
                if (pausedApp != null) {
                    MindfulPauseDialog(
                        app = pausedApp,
                        customMessage = uiState.settings.mindfulPauseMessage,
                        onGoBack = { viewModel.dismissMindfulPause() },
                        onContinue = {
                            viewModel.dismissMindfulPause()
                            launchInstalledAppNow(pausedApp)
                        },
                    )
                }

                if (showHiddenVault) {
                    KovaHiddenVaultDialog(
                        uiState = uiState,
                        onLaunchApp = { app -> launchInstalledApp(app) },
                        onUnhideApp = { pkg -> viewModel.toggleHiddenApp(pkg) },
                        onManageHidden = { viewModel.openDrawerSettings(fromSystemNav = false) },
                        onDismiss = { showHiddenVault = false },
                    )
                }

                if (showDefaultLauncherPrompt) {
                    DefaultLauncherPromptDialog(
                        onSetDefault = {
                            viewModel.dismissDefaultLauncherPrompt()
                            val roleIntent = LauncherIntents.createDefaultLauncherPromptIntent(context)
                            if (roleIntent != null) {
                                defaultLauncherRoleLauncher.launch(roleIntent)
                            } else {
                                LauncherIntents.openHomeSettings(context)
                            }
                        },
                        onDismiss = { viewModel.dismissDefaultLauncherPrompt() },
                    )
                }
            }
        }
    }
}

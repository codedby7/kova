package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.KovaHomeUiState
import com.example.data.AppCategorizer
import com.example.data.AppCategory
import com.example.data.CategoryNavStyle
import com.example.data.ContainerIconCatalog
import com.example.data.DrawerContainer
import com.example.data.DrawerViewMode
import com.example.data.InstalledApp
import com.example.system.LauncherIntents
import com.example.ui.components.KovaAppGlyph
import com.example.ui.theme.KovaTokens
import kotlinx.coroutines.launch

@Composable
fun KovaAppDrawer(
    uiState: KovaHomeUiState,
    onClose: () -> Unit,
    onQueryChange: (String) -> Unit,
    onViewModeChange: (DrawerViewMode) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit,
    onSearchWeb: (String) -> Unit,
    onOpenMenu: () -> Unit,
    onVoiceUnavailable: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    BackHandler { onClose() }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
            val first = matches?.firstOrNull()?.trim().orEmpty()
            if (first.isNotEmpty()) {
                onQueryChange(first)
            }
        }
    }

    val visibleApps = remember(uiState.installedApps, uiState.settings.hiddenAppPackages) {
        uiState.installedApps.filterNot { it.packageName in uiState.settings.hiddenAppPackages }
    }

    val containers = remember(visibleApps, uiState.settings) {
        AppCategorizer.groupIntoContainers(
            apps = uiState.installedApps,
            settings = uiState.settings,
        )
    }

    val searchQuery = uiState.drawerQuery
    val isSearching = searchQuery.isNotBlank()

    val searchResults = remember(visibleApps, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else visibleApps.filter { app ->
            AppCategorizer.buildSearchTags(app).contains(q)
        }
    }

    val recentApps = remember(visibleApps, uiState.settings.recentPackages) {
        val byPkg = visibleApps.associateBy { it.packageName }
        uiState.settings.recentPackages.mapNotNull { byPkg[it] }
    }

    // Start on Productivity if present and no custom order overrides it
    val initialContainerIndex = remember(containers.map { it.id }, uiState.settings.categoryOrder) {
        if (uiState.settings.categoryOrder.isNotEmpty()) {
            0
        } else {
            val prodIdx = containers.indexOfFirst { it.builtInCategory == AppCategory.PRODUCTIVITY }
            if (prodIdx >= 0) prodIdx else 0
        }
    }

    val pagerState = rememberPagerState(
        initialPage = initialContainerIndex.coerceIn(0, (containers.size - 1).coerceAtLeast(0)),
        pageCount = { containers.size.coerceAtLeast(1) },
    )
    val navListState = rememberLazyListState()

    // Keep bottom category slider centered on the active container
    LaunchedEffect(pagerState.currentPage, containers.size) {
        if (containers.isNotEmpty() && pagerState.currentPage < containers.size) {
            navListState.animateScrollToItem(
                index = (pagerState.currentPage - 1).coerceAtLeast(0),
            )
        }
    }

    // Smooth swipe-down anywhere inside the App Drawer (header or top of app list) to go Home
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 78.dp.toPx() }
    val maxPullPx = with(density) { 180.dp.toPx() }
    var headerDrag by remember { mutableFloatStateOf(0f) }
    var pullDownPx by remember { mutableFloatStateOf(0f) }
    val settleAnim = remember { Animatable(0f) }
    var isSettling by remember { mutableStateOf(false) }

    val drawerDismissConnection = remember(dismissThresholdPx, maxPullPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // If user already pulled the drawer down and pushes back up, consume smoothly
                if (pullDownPx > 0f && available.y < 0f && source == NestedScrollSource.UserInput) {
                    val consumedY = maxOf(available.y, -pullDownPx)
                    pullDownPx = (pullDownPx + consumedY).coerceAtLeast(0f)
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f && consumed.y == 0f) {
                    isSettling = false
                    pullDownPx = (pullDownPx + available.y * 0.65f).coerceIn(0f, maxPullPx)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullDownPx > 0f) {
                    val shouldDismiss = pullDownPx >= dismissThresholdPx ||
                        (pullDownPx >= dismissThresholdPx * 0.35f && available.y > 900f)
                    if (shouldDismiss) {
                        pullDownPx = 0f
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClose()
                    } else {
                        val start = pullDownPx
                        isSettling = true
                        settleAnim.snapTo(start)
                        pullDownPx = 0f
                        settleAnim.animateTo(
                            0f,
                            spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
                        )
                        isSettling = false
                    }
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    val drawerOffsetY = if (isSettling) settleAnim.value else pullDownPx
    val drawerAlpha = (1f - (drawerOffsetY / (maxPullPx * 2.1f))).coerceIn(0.62f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas.copy(alpha = drawerAlpha))
            .statusBarsPadding()
            .navigationBarsPadding()
            .nestedScroll(drawerDismissConnection)
            .testTag("kova_app_drawer"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    translationY = drawerOffsetY
                    alpha = drawerAlpha
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Universal Search Bar + quiet swipe-down dismiss handle
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { headerDrag = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                headerDrag += dragAmount
                            },
                            onDragEnd = {
                                if (headerDrag > 90f) {
                                    onClose()
                                }
                                headerDrag = 0f
                            },
                            onDragCancel = { headerDrag = 0f },
                        )
                    }
                    .padding(horizontal = 18.dp)
                    .padding(top = 10.dp, bottom = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                Surface(
                    shape = CircleShape,
                    color = palette.sheetSurface,
                    tonalElevation = 1.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .border(
                            width = 1.dp,
                            color = palette.hairline.copy(alpha = 0.55f),
                            shape = CircleShape,
                        )
                        .testTag("drawer_search_bar"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 18.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.cd_search_icon),
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.drawer_search_placeholder),
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                                    color = palette.inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = palette.ink,
                                    fontSize = 15.sp,
                                ),
                                cursorBrush = SolidColor(palette.ink),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        val first = searchResults.firstOrNull()
                                        if (first != null && searchQuery.isNotBlank()) {
                                            onLaunchApp(first)
                                        } else if (searchQuery.isNotBlank()) {
                                            onSearchWeb(searchQuery)
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("drawer_search_input"),
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.testTag("drawer_search_clear"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.cd_clear),
                                    tint = palette.inkSecondary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    runCatching {
                                        voiceLauncher.launch(LauncherIntents.createVoiceSearchIntent())
                                    }.onFailure {
                                        onVoiceUnavailable()
                                    }
                                },
                                modifier = Modifier.testTag("drawer_voice_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Mic,
                                    contentDescription = stringResource(R.string.cd_voice_search),
                                    tint = palette.inkSecondary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = palette.sheetSurface,
                    tonalElevation = 1.dp,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .size(52.dp)
                        .border(
                            width = 1.dp,
                            color = palette.hairline.copy(alpha = 0.55f),
                            shape = CircleShape,
                        ),
                ) {
                    IconButton(
                        onClick = onOpenMenu,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("drawer_menu_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Menu,
                            contentDescription = stringResource(R.string.cd_system_menu),
                            tint = palette.inkSecondary,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
                }
            }

            // Main Single-Container Card (matches Kova Minimal mockup centerpiece!)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = palette.canvasHighlight,
                tonalElevation = 0.dp,
                shadowElevation = if (palette.isDark) 0.dp else 1.dp,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .border(
                        width = 1.dp,
                        color = palette.hairline.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(28.dp),
                    )
                    .testTag("drawer_single_container"),
            ) {
                when {
                    isSearching -> {
                        SearchResultsContainer(
                            query = searchQuery,
                            results = searchResults,
                            onLaunchApp = onLaunchApp,
                            onAppLongClick = onAppLongClick,
                            onSearchWeb = onSearchWeb,
                        )
                    }

                    uiState.drawerViewMode == DrawerViewMode.ALPHABET -> {
                        AlphabetIndexContainer(
                            apps = visibleApps,
                            showLabel = uiState.settings.showCategoryLabels,
                            onModeCycle = { onViewModeChange(DrawerViewMode.CATEGORIES) },
                            onLaunchApp = onLaunchApp,
                            onAppLongClick = onAppLongClick,
                        )
                    }

                    uiState.drawerViewMode == DrawerViewMode.RECENTS -> {
                        RecentsContainer(
                            apps = recentApps,
                            showLabel = uiState.settings.showCategoryLabels,
                            onModeChange = onViewModeChange,
                            onLaunchApp = onLaunchApp,
                            onAppLongClick = onAppLongClick,
                        )
                    }

                    else -> {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("drawer_category_pager"),
                        ) { page ->
                            val container = containers.getOrElse(page) {
                                DrawerContainer(
                                    id = AppCategory.MORE.id,
                                    title = stringResource(R.string.drawer_all_apps),
                                    apps = visibleApps,
                                    builtInCategory = AppCategory.MORE,
                                )
                            }
                            CategoryGridPage(
                                headerLabel = if (uiState.settings.autoGroupApps) {
                                    container.title.uppercase()
                                } else {
                                    stringResource(R.string.drawer_all_apps).uppercase()
                                },
                                showLabel = uiState.settings.showCategoryLabels,
                                activeMode = uiState.drawerViewMode,
                                apps = container.apps,
                                onModeChange = onViewModeChange,
                                onLaunchApp = onLaunchApp,
                                onAppLongClick = { app ->
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onAppLongClick(app)
                                },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Sliding Category Navigation Bar (or quiet mode switcher in A-Z / Recents)
            if (!isSearching && uiState.drawerViewMode == DrawerViewMode.CATEGORIES && containers.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .padding(bottom = 10.dp)
                        .testTag("drawer_category_nav"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            val target = (pagerState.currentPage - 1).coerceAtLeast(0)
                            scope.launch { pagerState.animateScrollToPage(target) }
                        },
                        enabled = pagerState.currentPage > 0,
                        modifier = Modifier.testTag("drawer_prev_category"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronLeft,
                            contentDescription = stringResource(R.string.cd_prev_category),
                            tint = if (pagerState.currentPage > 0) palette.inkSecondary else palette.inkMuted.copy(alpha = 0.35f),
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    LazyRow(
                        state = navListState,
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                        contentPadding = PaddingValues(horizontal = 4.dp),
                    ) {
                        itemsIndexed(containers, key = { _, c -> c.id }) { index, container ->
                            val selected = index == pagerState.currentPage
                            val useIconMode = uiState.settings.categoryNavStyle == CategoryNavStyle.ICON
                            val bg by animateColorAsState(
                                targetValue = if (selected) palette.canvas else palette.canvas.copy(alpha = 0f),
                                animationSpec = spring(stiffness = 400f),
                                label = "catPillBg",
                            )
                            val fg by animateColorAsState(
                                targetValue = if (selected) palette.ink else palette.inkMuted,
                                label = "catPillFg",
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .background(bg)
                                    .then(
                                        if (selected) {
                                            Modifier.border(
                                                width = 1.dp,
                                                color = palette.hairline.copy(alpha = 0.7f),
                                                shape = CircleShape,
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = ripple(bounded = true, color = palette.ink.copy(alpha = 0.1f)),
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            scope.launch { pagerState.animateScrollToPage(index) }
                                        },
                                    )
                                    .padding(
                                        horizontal = if (useIconMode) 14.dp else 16.dp,
                                        vertical = 10.dp,
                                    )
                                    .testTag("category_pill_${container.id}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (useIconMode) {
                                    Icon(
                                        imageVector = ContainerIconCatalog.iconForKey(container.iconKey),
                                        contentDescription = container.title,
                                        tint = fg,
                                        modifier = Modifier.size(26.dp),
                                    )
                                } else {
                                    Text(
                                        text = container.title,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                            fontSize = 14.sp,
                                        ),
                                        color = fg,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = {
                            val target = (pagerState.currentPage + 1).coerceAtMost(containers.lastIndex)
                            scope.launch { pagerState.animateScrollToPage(target) }
                        },
                        enabled = pagerState.currentPage < containers.lastIndex,
                        modifier = Modifier.testTag("drawer_next_category"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = stringResource(R.string.cd_next_category),
                            tint = if (pagerState.currentPage < containers.lastIndex) palette.inkSecondary else palette.inkMuted.copy(alpha = 0.35f),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            } else {
                // Compact bottom pill switcher in A-Z / Recents / single-container mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 14.dp, top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DrawerModePill(
                        label = stringResource(R.string.drawer_mode_az),
                        selected = uiState.drawerViewMode == DrawerViewMode.ALPHABET,
                        onClick = { onViewModeChange(DrawerViewMode.ALPHABET) },
                    )
                    DrawerModePill(
                        label = stringResource(R.string.drawer_mode_categories),
                        selected = uiState.drawerViewMode == DrawerViewMode.CATEGORIES,
                        onClick = { onViewModeChange(DrawerViewMode.CATEGORIES) },
                    )
                    DrawerModePill(
                        label = stringResource(R.string.drawer_mode_recents),
                        selected = uiState.drawerViewMode == DrawerViewMode.RECENTS,
                        onClick = { onViewModeChange(DrawerViewMode.RECENTS) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = KovaTokens.palette
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(if (selected) palette.canvas else palette.canvas.copy(alpha = 0f))
            .then(
                if (selected) {
                    Modifier.border(1.dp, palette.hairline.copy(alpha = 0.7f), CircleShape)
                } else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                fontSize = 13.sp,
            ),
            color = if (selected) palette.ink else palette.inkMuted,
        )
    }
}

@Composable
private fun CategoryGridPage(
    headerLabel: String,
    showLabel: Boolean,
    activeMode: DrawerViewMode,
    apps: List<InstalledApp>,
    onModeChange: (DrawerViewMode) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit,
) {
    val palette = KovaTokens.palette
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp),
    ) {
        // Clean Container Header (Category label on left, quiet A-Z view switch on right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (showLabel) {
                Text(
                    text = headerLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        letterSpacing = 1.6.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    color = palette.inkSecondary,
                )
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }

            Text(
                text = stringResource(R.string.drawer_mode_az),
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = if (activeMode == DrawerViewMode.ALPHABET) palette.ink else palette.inkMuted,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable { onModeChange(DrawerViewMode.ALPHABET) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(top = 6.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            val rows = remember(apps) { apps.chunked(4) }
            rows.forEach { rowApps ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    for (col in 0 until 4) {
                        val app = rowApps.getOrNull(col)
                        if (app != null) {
                            DrawerAppGridTile(
                                app = app,
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onAppLongClick(app) },
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppGridTile(
    app: InstalledApp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = KovaTokens.palette

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = palette.ink.copy(alpha = 0.08f)),
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 4.dp, vertical = 10.dp)
            .testTag("drawer_app_${app.packageName}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        KovaAppGlyph(
            app = app,
            tint = palette.ink.copy(alpha = 0.88f),
            hairline = palette.hairline,
            size = 34.dp,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun AlphabetIndexContainer(
    apps: List<InstalledApp>,
    showLabel: Boolean,
    onModeCycle: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit,
) {
    val palette = KovaTokens.palette
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val sorted = remember(apps) { apps.sortedBy { it.label.lowercase() } }
    val letters = remember(sorted) {
        sorted.map { it.label.firstOrNull()?.uppercaseChar()?.takeIf { c -> c.isLetter() } ?: '#' }
            .distinct()
    }
    val letterToIndex = remember(sorted) {
        buildMap {
            sorted.forEachIndexed { idx, app ->
                val ch = app.label.firstOrNull()?.uppercaseChar()?.takeIf { c -> c.isLetter() } ?: '#'
                putIfAbsent(ch, idx)
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 20.dp, end = 6.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showLabel) {
                    Text(
                        text = stringResource(R.string.drawer_mode_az).uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.6.sp),
                        color = palette.inkSecondary,
                    )
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = stringResource(R.string.drawer_mode_categories),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                    color = palette.inkMuted,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onModeCycle)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 20.dp),
            ) {
                itemsIndexed(sorted, key = { _, app -> app.packageName }) { _, app ->
                    AlphabetAppRow(
                        app = app,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onAppLongClick(app) },
                    )
                }
            }
        }

        // Quiet vertical A-Z index strip
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(26.dp)
                .padding(vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            letters.forEach { letter ->
                Text(
                    text = letter.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.sp,
                    ),
                    color = palette.inkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            letterToIndex[letter]?.let { idx ->
                                scope.launch { listState.animateScrollToItem(idx) }
                            }
                        }
                        .padding(vertical = 2.dp, horizontal = 4.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlphabetAppRow(
    app: InstalledApp,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val palette = KovaTokens.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KovaAppGlyph(
            app = app,
            tint = palette.ink.copy(alpha = 0.86f),
            hairline = palette.hairline,
            size = 24.dp,
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
            color = palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = app.category.displayName,
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.4.sp),
            color = palette.inkMuted.copy(alpha = 0.7f),
        )
    }
}

@Composable
private fun RecentsContainer(
    apps: List<InstalledApp>,
    showLabel: Boolean,
    onModeChange: (DrawerViewMode) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit,
) {
    val palette = KovaTokens.palette
    if (apps.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.drawer_recents_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
                textAlign = TextAlign.Center,
            )
        }
    } else {
        CategoryGridPage(
            headerLabel = stringResource(R.string.drawer_mode_recents).uppercase(),
            showLabel = showLabel,
            activeMode = DrawerViewMode.RECENTS,
            apps = apps,
            onModeChange = onModeChange,
            onLaunchApp = onLaunchApp,
            onAppLongClick = onAppLongClick,
        )
    }
}

@Composable
private fun SearchResultsContainer(
    query: String,
    results: List<InstalledApp>,
    onLaunchApp: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit,
    onSearchWeb: (String) -> Unit,
) {
    val palette = KovaTokens.palette

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable { onSearchWeb(query) }
                .padding(horizontal = 6.dp, vertical = 12.dp)
                .testTag("drawer_web_search_row"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = palette.inkSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.drawer_search_web_action, query.trim()),
                style = MaterialTheme.typography.bodyLarge,
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        HorizontalDivider(color = palette.hairline.copy(alpha = 0.55f))
        Spacer(modifier = Modifier.height(6.dp))

        if (results.isEmpty()) {
            Text(
                text = stringResource(R.string.drawer_empty_apps),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 20.dp),
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                itemsIndexed(results, key = { _, app -> app.packageName }) { _, app ->
                    AlphabetAppRow(
                        app = app,
                        onClick = { onLaunchApp(app) },
                        onLongClick = { onAppLongClick(app) },
                    )
                }
            }
        }
    }
}

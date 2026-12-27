package com.example

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import com.example.data.KovaThemeCatalog
import com.example.ui.screens.KovaHomeScreen
import com.example.ui.theme.KovaTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KovaSleepWakeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun doubleTapSleepOverlay_wakesUp() {
        var sleeping by mutableStateOf(true)
        var wakeCalls = 0
        val theme = KovaThemeCatalog.findById(KovaThemeCatalog.DEFAULT_THEME_ID)

        composeTestRule.setContent {
            KovaTheme(palette = theme.palette(false), fontStyle = theme.fontStyle) {
                KovaHomeScreen(
                    uiState = KovaHomeUiState(isSleeping = sleeping),
                    snackbarHostState = SnackbarHostState(),
                    onWeatherClick = {},
                    widgetHostManager = null,
                    resizingHomeWidgetId = null,
                    onStartResizingHomeWidget = {},
                    onFinishResizingHomeWidget = {},
                    onMoveHomeWidgetCommit = { _, _, _ -> },
                    onResizeHomeWidgetCommit = { _, _, _, _, _ -> },
                    onResetHomeWidgetDefaultSize = {},
                    onRemoveHomeWidget = {},
                    onOpenWidgetManager = {},
                    onAddWidgetToContainer = {},
                    onDoubleTapEmpty = { sleeping = true },
                    onWakeFromSleep = {
                        wakeCalls++
                        sleeping = false
                    },
                    onEnableHardwareLock = {},
                    onSwipeDownAnywhere = {},
                    onSwipeDownTopRight = {},
                    onSwipeUpDock = {},
                    onDrawCircleOrM = {},
                    onTwoFingerSwipeUp = {},
                    onSwipeLeftHome = {},
                    onSwipeRightHome = {},
                    onLongPressEmpty = {},
                    onDockItemClick = {},
                    onDockItemLongClick = {},
                )
            }
        }

        // Single tap must NOT wake
        composeTestRule.onNodeWithTag("sleep_overlay").performTouchInput {
            click(center)
        }
        composeTestRule.waitForIdle()
        assertTrue("Single tap should stay asleep", sleeping)

        // Wait past double-tap window so next tap starts fresh
        Thread.sleep(820L)

        // Double tap WITH realistic finger timing (120ms gap)
        composeTestRule.onNodeWithTag("sleep_overlay").performTouchInput {
            down(center)
            advanceEventTime(30L)
            up()
            advanceEventTime(120L)
            down(center + Offset(12f, 8f))
            advanceEventTime(30L)
            up()
        }
        composeTestRule.waitForIdle()
        assertFalse("Double tap should wake from sleep (wakeCalls=$wakeCalls)", sleeping)
    }

    @Test
    fun doubleTapSleepThenDoubleTapWake_endToEnd() {
        var sleeping by mutableStateOf(false)
        val theme = KovaThemeCatalog.findById(KovaThemeCatalog.DEFAULT_THEME_ID)

        composeTestRule.setContent {
            KovaTheme(palette = theme.palette(false), fontStyle = theme.fontStyle) {
                KovaHomeScreen(
                    uiState = KovaHomeUiState(isSleeping = sleeping),
                    snackbarHostState = SnackbarHostState(),
                    onWeatherClick = {},
                    widgetHostManager = null,
                    resizingHomeWidgetId = null,
                    onStartResizingHomeWidget = {},
                    onFinishResizingHomeWidget = {},
                    onMoveHomeWidgetCommit = { _, _, _ -> },
                    onResizeHomeWidgetCommit = { _, _, _, _, _ -> },
                    onResetHomeWidgetDefaultSize = {},
                    onRemoveHomeWidget = {},
                    onOpenWidgetManager = {},
                    onAddWidgetToContainer = {},
                    onDoubleTapEmpty = { sleeping = true },
                    onWakeFromSleep = { sleeping = false },
                    onEnableHardwareLock = {},
                    onSwipeDownAnywhere = {},
                    onSwipeDownTopRight = {},
                    onSwipeUpDock = {},
                    onDrawCircleOrM = {},
                    onTwoFingerSwipeUp = {},
                    onSwipeLeftHome = {},
                    onSwipeRightHome = {},
                    onLongPressEmpty = {},
                    onDockItemClick = {},
                    onDockItemLongClick = {},
                )
            }
        }

        // 1. Double-tap empty space on Home to enter sleep
        composeTestRule.onNodeWithTag("home_empty_canvas").performTouchInput {
            down(center)
            advanceEventTime(20L)
            up()
            advanceEventTime(100L)
            down(center)
            advanceEventTime(20L)
            up()
        }
        composeTestRule.waitForIdle()
        assertTrue("Home double-tap should enter sleep", sleeping)

        // 2. Double-tap on sleep overlay to wake
        composeTestRule.onNodeWithTag("sleep_overlay").performTouchInput {
            down(center)
            advanceEventTime(20L)
            up()
            advanceEventTime(120L)
            down(center + Offset(40f, 20f))
            advanceEventTime(20L)
            up()
        }
        composeTestRule.waitForIdle()
        assertFalse("Sleep overlay double-tap should wake back to Home", sleeping)
    }
}

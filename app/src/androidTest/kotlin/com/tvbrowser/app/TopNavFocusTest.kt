package com.tvbrowser.app

import android.view.KeyEvent
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TopNavFocusTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun leavingDownloadsForSettingsRemovesMovingHighlightWhileHomeIsActive() {
        compose.onNodeWithTag("top-nav-focus-highlight").assertExists()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        repeat(4) { instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT) }
        compose.onNodeWithTag("top-nav-focus-highlight").assertExists()

        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT)
        compose.onNodeWithTag("top-nav-focus-highlight").assertDoesNotExist()
    }

    @Test
    fun navigationWrapsAtBothEndsAndBackReturnsToActiveHome() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        compose.onNodeWithTag("top-nav-home").assertIsFocused().assertHasClickAction()

        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_LEFT)
        compose.onNodeWithTag("top-nav-settings").assertIsFocused().assertHasClickAction()

        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT)
        compose.onNodeWithTag("top-nav-home").assertIsFocused()

        repeat(4) { instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT) }
        compose.onNodeWithTag("top-nav-files").assertIsFocused()
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT)
        compose.onNodeWithTag("top-nav-settings").assertIsFocused()

        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.onNodeWithTag("top-nav-home").assertIsFocused()
    }

    @Test
    fun tabsEnterThroughNewTabAndReturnThroughIt() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        repeat(2) { instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT) }
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.waitForIdle()
        compose.onNodeWithTag("top-nav-tabs").assertIsFocused()

        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        compose.onNodeWithTag("tabs-new-tab").assertIsFocused()
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        compose.onNodeWithTag("tabs-list-first").assertIsFocused()

        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_UP)
        compose.onNodeWithTag("tabs-new-tab").assertIsFocused()
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_UP)
        compose.onNodeWithTag("top-nav-tabs").assertIsFocused()
    }

    @Test
    fun returningToTabsWithClosedHistoryKeepsFocusOnTopBarUntilDown() {
        compose.onNodeWithTag("top-nav-tabs").performClick()
        compose.onNodeWithTag("tabs-new-tab").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("browser-address").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("top-nav-tabs").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("tabs-list-first").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("tabs-list-first").performSemanticsAction(SemanticsActions.OnLongClick) { it() }
        compose.onNodeWithText("Close tab").performClick()
        // Window focus returns asynchronously after the platform dismisses the menu.
        compose.waitUntil(5_000) {
            compose.onAllNodes(hasTestTag("tabs-new-tab") and isFocused()).fetchSemanticsNodes().size == 1
        }
        compose.onNodeWithTag("tabs-new-tab").assertIsFocused()
        compose.onNodeWithText("Reopen tab").assertExists()

        compose.onNodeWithTag("top-nav-home").performClick()
        compose.onNodeWithTag("top-nav-tabs").performClick()
        compose.onNodeWithTag("top-nav-tabs").assertIsFocused()

        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT)
        compose.onNodeWithTag("top-nav-saved").assertIsFocused()
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_LEFT)
        compose.onNodeWithTag("top-nav-tabs").assertIsFocused()
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        compose.onNodeWithTag("tabs-new-tab").assertIsFocused()
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_LEFT)
        compose.onNodeWithTag("tabs-Reopen-tab").assertIsFocused()
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_UP)
        compose.onNodeWithTag("top-nav-tabs").assertIsFocused()
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_DOWN)
        compose.onNodeWithTag("tabs-new-tab").assertIsFocused()
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT)
        compose.onNodeWithTag("tabs-Close-all").assertIsFocused()
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_UP)
        compose.onNodeWithTag("top-nav-tabs").assertIsFocused()
    }

    @Test
    fun addressEditorOpensOnlyAfterSelect() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_RIGHT)
        instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_DPAD_CENTER)
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("browser-address").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("browser-address-editor", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag("browser-address").assertHasClickAction().performClick()
        compose.onNodeWithTag("browser-address-editor", useUnmergedTree = true).assertIsFocused()
    }

    @Test
    fun clearAddressStartsAnEmptyFocusedEditorWithoutNavigating() {
        compose.onNodeWithTag("top-nav-browser").performClick()
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("browser-address").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("browser-address").performClick()
        compose.onNodeWithTag("browser-address-editor", useUnmergedTree = true)
            .performTextReplacement("https://example.com/a-long-address?query=pebble")
        compose.onNodeWithContentDescription("Clear address").performClick()
        compose.onNodeWithTag("browser-address-editor", useUnmergedTree = true)
            .assertTextEquals("").assertIsFocused()
        compose.onNodeWithTag("browser-address").assertExists()
    }
}

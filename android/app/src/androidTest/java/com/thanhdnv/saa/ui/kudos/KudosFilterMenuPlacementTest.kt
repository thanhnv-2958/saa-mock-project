package com.thanhdnv.saa.ui.kudos

import androidx.activity.ComponentActivity
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.thanhdnv.saa.ui.kudos.components.KudosFilterDropdown
import com.thanhdnv.saa.ui.kudos.components.KudosFilterOptionUi
import com.thanhdnv.saa.ui.theme.SaaTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * RP6 (F005 filter menu): with ten hashtags, the open menu is at most 252 dp high and scrolls inside that height. The field
 * sits 60% down the window, where a full menu would not fit below it; the pre-fix Material menu grew to its full height.
 * A selected row below the visible part is scrolled into view when the menu opens.
 */
@RunWith(AndroidJUnit4::class)
class KudosFilterMenuPlacementTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun theOpenMenuIsAtMost252dpHighWithTenRowsInALowField() {
        openMenuInLowField(selectedValue = null)
        awaitMenu()

        // Popup semantics report bounds relative to the popup's own window, so the menu's position cannot be compared with the
        // field here (both the bad and the good layout read top 0). Its height can: the menu must stay within 252 dp, and the
        // pre-fix Material menu (ten 48 dp rows) does not.
        val menu = compose.onNode(isPopup()).fetchSemanticsNode().boundsInWindow
        val density = compose.activity.resources.displayMetrics.density
        val maxHeightPx = 252f * density
        assertTrue(
            "menu height ${menu.height}px (${menu.height / density} dp) exceeds 252 dp (${maxHeightPx}px)",
            menu.height <= maxHeightPx + 1f,
        )
    }

    @Test
    fun theSelectedLastOfTenRowsIsScrolledIntoTheMenuWhenItOpens() {
        val last = OPTIONS.last()
        openMenuInLowField(selectedValue = last.value)
        awaitMenu()

        // Displayed means visible after the scroll container clips it. Without the scroll the last row sits ~400 dp down, past
        // the menu's 252 dp viewport, so it is clipped away and this assertion fails.
        compose.onNode(hasText(last.label) and hasAnyAncestor(isPopup())).assertIsDisplayed()
    }

    private fun openMenuInLowField(selectedValue: String?) {
        compose.setContent {
            SaaTheme {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val fieldTop = maxHeight * 0.6f
                    Column(Modifier.fillMaxSize()) {
                        Spacer(Modifier.height(fieldTop))
                        KudosFilterDropdown(
                            placeholder = "Hashtag",
                            options = OPTIONS,
                            selectedValue = selectedValue,
                            onSelected = {},
                            initiallyExpanded = true,
                        )
                    }
                }
            }
        }
    }

    private fun awaitMenu() {
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(isPopup()).fetchSemanticsNodes().isNotEmpty() }
        compose.waitForIdle()
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
        val OPTIONS: List<KudosFilterOptionUi> = listOf(
            "#GIUPDO", "#TEAMWORK", "#KHICHIT", "#SANGTAO", "#CHIASE", "#DONGHANH",
            "#HOCHOI", "#TANTAM", "#CHUCMUNGNAMMOIVUIVEVANHPHUCSUCKHOE", "#WASSHOI",
        ).map { KudosFilterOptionUi(value = it.lowercase(), label = it) }
    }
}

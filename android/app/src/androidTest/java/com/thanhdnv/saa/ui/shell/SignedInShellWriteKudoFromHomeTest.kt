package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_HOME
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_KUDOS
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Write Kudo from Home's FAB pen, in the real shell (F007): the pen opens the empty form under the Kudos tab; Back and
 * Huỷ close it without sending and return to Home; a sent Kudos lands on the Kudos tab.
 */
@RunWith(AndroidJUnit4::class)
class SignedInShellWriteKudoFromHomeTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    private fun openFromHomePen() {
        shell.launch()
        shell.awaitHome()
        compose.onNodeWithContentDescription(shell.text(R.string.a11y_home_fab_pen)).performClick()
        shell.waitForNode(writeKudoForm)
        shell.assertSubScreenChrome()
        val comingSoon = shell.text(R.string.home_coming_soon_snackbar)
        assertEquals("the pen showed the toast", 0, shell.count(hasText(comingSoon)))
    }

    private fun assertBackOnHome() {
        shell.awaitHome()
        compose.onNode(writeKudoForm).assertDoesNotExist()
        shell.tab(TAB_HOME).assertIsSelected()
    }

    @Test
    fun systemBackReturnsToHome() {
        openFromHomePen()

        DialogSystemInput.pressBack()

        assertBackOnHome()
    }

    @Test
    fun theTopBarBackAndHuyReturnToHome() {
        openFromHomePen()
        shell.tapTopBarBack()
        assertBackOnHome()

        compose.onNodeWithContentDescription(shell.text(R.string.a11y_home_fab_pen)).performClick()
        shell.waitForNode(writeKudoForm)
        shell.field("writeKudoCancel").performScrollTo().performClick()
        assertBackOnHome()
    }

    @Test
    fun aSentKudosLandsOnTheKudosTab() {
        openFromHomePen()
        shell.fillValidForm()

        shell.tapSend()

        shell.awaitKudosTab()
        shell.tab(TAB_KUDOS).assertIsSelected()
    }
}

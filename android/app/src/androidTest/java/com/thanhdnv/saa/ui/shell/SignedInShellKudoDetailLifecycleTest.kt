package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.EMAIL
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.LOGIN_TAG
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_HOME
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_KUDOS
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The Kudo detail's lifecycle in the shell (F005 A24, DEC-007, FR-285; F001 session reset): a rotation keeps it open where
 * it was and sends no request; a new session starts with it closed.
 */
@RunWith(AndroidJUnit4::class)
class SignedInShellKudoDetailLifecycleTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    @Test
    fun aRotationKeepsTheDetailWhereItWasWithoutAnyRequest() {
        val restoration = StateRestorationTester(compose)
        shell.restoration = restoration
        shell.launch()
        shell.openDetailFromTheTab(3)
        val reads = shell.kudos.detailCalls.get()
        val position = shell.detailScrollValue()

        restoration.emulateSavedInstanceStateRestore()

        shell.waitForNode(detailText("Lời cảm ơn số 3"))
        shell.tab(TAB_KUDOS).assertIsSelected()
        compose.onNode(shell.shellHeader()).assertDoesNotExist()
        assertEquals(position, shell.detailScrollValue())
        assertEquals(reads, shell.kudos.detailCalls.get())
    }

    @Test
    fun aNewSessionStartsWithTheDetailClosed() {
        shell.launch()
        shell.openDetailFromTheTab(3)

        shell.auth.sessionState.value = AuthSessionState.SignedOut
        shell.waitForNode(hasTestTag(LOGIN_TAG))
        shell.auth.sessionState.value = AuthSessionState.SignedIn(EMAIL)
        shell.awaitHome()
        shell.tab(TAB_HOME).assertIsSelected()
        shell.openKudosTab()

        compose.onNode(viewAllKudos).assertExists()
        compose.onNode(kudoDetailCard).assertDoesNotExist()
        assertEquals(1, shell.kudos.detailCalls.get())
    }
}

package com.thanhdnv.saa.ui.shell

import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.EMAIL
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_AWARDS
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Write Kudo's send, over a fake backend (F007 A6, A7, A9, A12; FR-413, FR-416, FR-419..FR-421; SC-011 UI part): a sent Kudos
 * closes the form, shows the success toast and refreshes Kudos once; a failure keeps the form and a resend is the same Kudos;
 * while it is in flight Gửi đi shows the spinner and Back, Huỷ and the tabs do nothing; a rejected session leaves the F001 dialog
 * alone (no error toast); a rotation and a language switch keep what was typed.
 */
@RunWith(AndroidJUnit4::class)
class SignedInShellWriteKudoSendTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    @Before
    fun showOverTheLockScreen() = compose.showOverTheLockScreen()

    @Test
    fun aSentKudosClosesTheFormShowsTheSuccessToastAndRefreshesKudosOnce() {
        shell.launch()
        shell.openWriteKudo()
        shell.fillValidForm()
        val reads = shell.kudos.calls.get()

        shell.tapSend()

        shell.waitFor { shell.count(hasText(shell.text(R.string.write_kudo_sent))) == 1 }
        shell.awaitKudosTab()
        shell.waitFor { shell.kudos.calls.get() == reads + KUDOS_OPEN_READS }
        compose.waitForIdle()
        assertEquals("Kudos was refreshed more than once", reads + KUDOS_OPEN_READS, shell.kudos.calls.get())
        assertEquals(1, shell.kudosCompose.sentRequests.size)
    }

    @Test
    fun aFailedSendKeepsTheFormAndAResendIsTheSameKudos() {
        shell.kudosCompose.sendResult = LoadResult.Failure
        shell.launch()
        shell.openWriteKudo()
        shell.fillValidForm()

        shell.tapSend()

        shell.waitFor { shell.count(hasText(shell.text(R.string.write_kudo_send_failed))) == 1 }
        compose.onNode(writeKudoForm).assertExists()
        assertEquals("Người truyền động lực", shell.typed(TITLE_FIELD))
        shell.field(SEND_BUTTON).assertIsEnabled()

        shell.kudosCompose.sendResult = null
        shell.tapSend()

        shell.waitFor { shell.count(hasText(shell.text(R.string.write_kudo_sent))) == 1 }
        val ids = shell.kudosCompose.sentRequests.map { it.kudosId }
        assertEquals(2, ids.size)
        assertEquals("a resend must reuse the Kudos id (BR-030)", ids[0], ids[1])
    }

    @Test
    fun aFailedSendLeavesTheKeyboardDownSoTheErrorToastShows() {
        shell.kudosCompose.sendResult = LoadResult.Failure
        shell.launch()
        shell.openWriteKudo()
        shell.fillValidForm() // the content field was typed in last: it holds focus and its keyboard is up
        shell.waitFor { shell.imeVisible() }

        shell.tapSend()

        shell.waitFor { shell.count(hasText(shell.text(R.string.write_kudo_send_failed))) == 1 }
        SystemClock.sleep(KEYBOARD_SETTLE_MS) // a keyboard that reopens does so within this time
        assertFalse("the keyboard covers the error toast", shell.imeVisible())
        shell.field(SEND_BUTTON).assertIsEnabled()
    }

    @Test
    fun whileSendingTheSpinnerShowsAndBackHuyAndTabsDoNothing() {
        val gate = CompletableDeferred<Unit>()
        shell.kudosCompose.sendGate = gate
        shell.launch()
        shell.openWriteKudo()
        shell.fillValidForm()

        shell.tapSend()
        shell.waitForNode(hasTestTag("writeKudoSending"))

        DialogSystemInput.pressBack()
        shell.tapTopBarBack()
        shell.field("writeKudoCancel").performScrollTo().performClick()
        shell.tapTab(TAB_AWARDS)
        compose.waitForIdle()
        compose.onNode(writeKudoForm).assertExists()
        assertEquals("Người truyền động lực", shell.typed(TITLE_FIELD))
        assertEquals(1, shell.kudosCompose.sentRequests.size)

        gate.complete(Unit)

        shell.waitFor { shell.count(hasText(shell.text(R.string.write_kudo_sent))) == 1 }
        shell.awaitKudosTab()
    }

    @Test
    fun aRejectedSessionOpensTheExpiredDialogAndShowsNoErrorToast() {
        val gate = CompletableDeferred<Unit>()
        shell.kudosCompose.sendGate = gate
        shell.kudosCompose.sendResult = LoadResult.Unauthorized
        shell.launch()
        shell.openWriteKudo()
        shell.fillValidForm()
        shell.tapSend()
        shell.waitForNode(hasTestTag("writeKudoSending"))

        shell.auth.sessionState.value = AuthSessionState.Rejected(EMAIL)
        gate.complete(Unit)

        shell.waitForNode(hasText(shell.text(R.string.session_expired_message)))
        compose.waitForIdle()
        assertEquals(0, shell.count(hasText(shell.text(R.string.write_kudo_send_failed))))
        assertEquals(0, shell.count(hasText(shell.text(R.string.write_kudo_sent))))
    }

    @Test
    fun aRotationAndALanguageSwitchKeepWhatWasTyped() {
        val restoration = StateRestorationTester(compose)
        shell.restoration = restoration
        shell.launch()
        shell.openWriteKudo()
        shell.pickRecipient()
        shell.type(TITLE_FIELD, "Người truyền động lực")

        restoration.emulateSavedInstanceStateRestore()

        shell.waitForNode(writeKudoForm)
        assertEquals("Người truyền động lực", shell.typed(TITLE_FIELD))
        compose.onNode(hasText("Dương Huỳnh Xuân Nhật")).assertExists()

        compose.runOnIdle { shell.language = AppLanguage.EN }

        shell.waitForNode(hasText(shell.text(R.string.write_kudo_card_title)))
        assertEquals("Người truyền động lực", shell.typed(TITLE_FIELD))
        compose.onNode(hasText("Dương Huỳnh Xuân Nhật")).assertExists()
    }

    private companion object {
        const val KEYBOARD_SETTLE_MS = 1_500L
    }
}

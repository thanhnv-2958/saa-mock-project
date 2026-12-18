package com.thanhdnv.saa.ui.shell

import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_AWARDS
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_KUDOS
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Write Kudo as a sub-screen of the Kudos tab (F007 A1, A4, A5, A9, A10, A14; FR-116..FR-118, FR-315, FR-320; SC-011 UI part):
 * the send field opens an empty form without the shell header; "Gửi đi" follows validity; a field's error shows once it
 * was left; a toolbar button toggles its format (no "Sắp ra mắt" any more); Huỷ, the top-bar back, system Back and every tab
 * leave it and a reopen is empty, the tab where it was. Sending, failing, rotating and the session are in
 * [SignedInShellWriteKudoSendTest]; formatting, links and "@" mentions in [SignedInShellWriteKudoRichTextTest].
 */
@RunWith(AndroidJUnit4::class)
class SignedInShellWriteKudoTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    @Before
    fun showOverTheLockScreen() = compose.showOverTheLockScreen()

    private companion object {
        const val NUDGE_PX = 300f
        const val SETTLE_MS = 1_500L
    }

    private fun comingSoon() = shell.text(R.string.home_coming_soon_snackbar)

    @Test
    fun theSendFieldOpensAnEmptyFormUnderTheKudosTabWithoutTheHeaderAndGuiDiDisabled() {
        shell.launch()
        shell.openWriteKudo()

        shell.assertSubScreenChrome()
        compose.onNode(hasText("New Kudo")).assertExists()
        shell.field(SEND_BUTTON).assertIsNotEnabled()
        assertEquals("", shell.typed(TITLE_FIELD))
        assertEquals("", shell.typed(CONTENT_FIELD))
        assertEquals(0, shell.count(hasTestTag("writeKudoFieldError:Title")))
        assertEquals("E03 must not show the toast any more", 0, shell.count(hasText(comingSoon())))
    }

    @Test
    fun aValidFormEnablesGuiDi() {
        shell.launch()
        shell.openWriteKudo()

        shell.fillValidForm()

        shell.field(SEND_BUTTON).assertIsEnabled()
        shell.field("writeKudoRecipientField").assertExists()
        assertEquals("Người truyền động lực", shell.typed(TITLE_FIELD))
    }

    @Test
    fun leavingAnEmptyTitleShowsItsErrorAndNothingElse() {
        shell.launch()
        shell.openWriteKudo()

        shell.field(TITLE_FIELD).performScrollTo().performClick()
        shell.field(CONTENT_FIELD).performScrollTo().performClick() // focus moves: the title was left

        shell.waitForNode(hasTestTag("writeKudoFieldError:Title"))
        assertEquals(0, shell.count(hasTestTag("writeKudoFieldError:Content")))
        assertEquals(0, shell.count(hasTestTag("writeKudoFieldError:Recipient")))
        shell.field(SEND_BUTTON).assertIsNotEnabled()
    }

    @Test
    fun anonymousOnWithAnEmptyNicknameShowsItsErrorWhenTheFieldIsLeft() {
        shell.launch()
        shell.openWriteKudo()

        shell.field("writeKudoAnonymous").performScrollTo().performClick()
        shell.field("writeKudoNicknameField").performScrollTo().performClick()
        shell.field(CONTENT_FIELD).performScrollTo().performClick() // focus moves: the empty nickname was left

        shell.waitForNode(hasTestTag("writeKudoFieldError:Nickname"))
        compose.onNode(hasTestTag("writeKudoFieldError:Nickname") and hasText(shell.text(R.string.write_kudo_error_nickname)))
            .assertExists()
        assertEquals(0, shell.count(hasTestTag("writeKudoFieldError:Title")))
        shell.field(SEND_BUTTON).assertIsNotEnabled()
    }

    @Test
    fun aToolbarButtonTogglesItsFormatInsteadOfSayingComingSoon() {
        shell.launch()
        shell.openWriteKudo()
        shell.type(CONTENT_FIELD, "Cảm ơn")

        shell.field("writeKudoFormat:bold").performScrollTo().performClick()

        shell.field("writeKudoFormat:bold").assertIsOn()
        compose.waitForIdle()
        assertEquals("FR-315 no longer says Sắp ra mắt", 0, shell.count(hasText(comingSoon())))
        assertEquals("Cảm ơn", shell.typed(CONTENT_FIELD))
        shell.assertSubScreenChrome()
    }

    @Test
    fun everyWayOutLeavesTheTabAtTheSamePlaceAndTheFormIsEmptyOnReopen() {
        val ways = listOf<Pair<String, () -> Unit>>(
            "Huỷ" to { shell.field("writeKudoCancel").performScrollTo().performClick() },
            "top-bar back" to { shell.tapTopBarBack() },
            "system Back" to { shell.hideKeyboard(); DialogSystemInput.pressBack() }, // Back on an open keyboard only hides it
        )
        shell.launch()
        shell.awaitHome()
        shell.openKudosTab()
        shell.scrollKudosDown()
        compose.onNodeWithSendPrompt(shell).performScrollTo()
        // performScrollTo leaves the field at the very top edge, under the pinned header: bring it clear of it.
        compose.onNode(pageScroll).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, -NUDGE_PX) }
        val scrolled = shell.pageScrollValue()

        for ((way, leave) in ways) {
            compose.onNodeWithSendPrompt(shell).performClick()
            shell.waitForNode(writeKudoForm)
            shell.type(TITLE_FIELD, "Bản nháp")

            leave()

            shell.awaitKudosTab()
            assertEquals("$way lost the tab position", scrolled, shell.pageScrollValue())
            compose.onNodeWithSendPrompt(shell).performClick()
            shell.waitForNode(writeKudoForm)
            assertEquals("$way kept the draft", "", shell.typed(TITLE_FIELD))
            leave()
            shell.awaitKudosTab()
        }
    }

    @Test
    fun aTabTapLeavesTheFormAndItIsEmptyOnReopen() {
        shell.launch()
        shell.openWriteKudo()
        shell.type(TITLE_FIELD, "Bản nháp")

        shell.tapTab(TAB_AWARDS)
        shell.waitForNode(awardHeading("Top Talent"))
        compose.onNode(writeKudoForm).assertDoesNotExist()
        shell.tapTab(TAB_KUDOS)
        shell.awaitKudosTab() // the tab, not the form

        compose.onNodeWithSendPrompt(shell).performScrollTo().performClick()
        shell.waitForNode(writeKudoForm)
        assertEquals("", shell.typed(TITLE_FIELD))
    }

    @Test
    fun backWithTheRecipientKeyboardUpClosesTheKeyboardAndTheDropdownTogetherAndTheNextBackLeaves() {
        shell.launch()
        shell.openWriteKudo()
        shell.openRecipientPickerWithKeyboard()

        DialogSystemInput.pressBack() // the keyboard takes this Back; the dropdown must not stay behind without it

        shell.waitFor { !shell.imeVisible() }
        shell.waitFor { shell.count(hasTestTag("writeKudoRecipientOption:$RECIPIENT_1")) == 0 }
        compose.onNode(writeKudoForm).assertExists()

        DialogSystemInput.pressBack() // the dropdown is visibly closed: this one leaves

        shell.awaitKudosTab()
    }

    @Test
    fun theKeyboardOfAnotherFieldDoesNotCloseTheDropdownThatOpensOverIt() {
        shell.launch()
        shell.openWriteKudo()
        shell.type(TITLE_FIELD, "Bản nháp")
        shell.waitFor { shell.imeVisible() }

        shell.field("writeKudoRecipientField").performScrollTo().performClick()

        shell.waitForNode(hasTestTag("writeKudoRecipientOption:$RECIPIENT_1"))
        SystemClock.sleep(SETTLE_MS) // a keyboard that blinks while focus moves would close the dropdown within this time
        assertEquals(1, shell.count(hasTestTag("writeKudoRecipientOption:$RECIPIENT_1")))
    }
}

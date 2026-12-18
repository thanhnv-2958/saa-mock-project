package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextRange
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.content.LoadResult
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Write Kudo's rich-text content end to end in the shell, over the fake backend (F007 A14-A16; FR-315, FR-320..FR-325; US024,
 * US025): a toolbar format, a link from the dialog and a picked "@" mention reach the send request as Markdown; the dialog keeps
 * "Chèn" off for a wrong address and a rotation closes it; a failed Sunner list after "@" shows its error in the popup and the typing
 * goes on without reloading it; leaving the field closes the list (SM-006).
 */
@RunWith(AndroidJUnit4::class)
class SignedInShellWriteKudoRichTextTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    @Before
    fun showOverTheLockScreen() = compose.showOverTheLockScreen()

    private fun sentContent(): String {
        shell.tapSend()
        shell.waitFor { shell.kudosCompose.sentRequests.size == 1 }
        return shell.kudosCompose.sentRequests.single().content
    }

    @Test
    fun boldOnTheSelectedWordsIsSentAsMarkdown() {
        shell.launch()
        shell.openWriteKudo()
        shell.fillValidForm() // content "Cảm ơn bạn rất nhiều"

        shell.field(CONTENT_FIELD).performTextInputSelection(TextRange(0, 6))
        shell.field("writeKudoFormat:bold").performScrollTo().performClick()

        shell.field("writeKudoFormat:bold").assertIsOn()
        assertEquals("Cảm ơn bạn rất nhiều", shell.typed(CONTENT_FIELD)) // no marker in the field
        assertEquals("**Cảm ơn** bạn rất nhiều", sentContent())
    }

    @Test
    fun theLinkDialogKeepsChenOffForAWrongAddressAndLinksTheSelection() {
        shell.launch()
        shell.openWriteKudo()
        shell.fillValidForm()
        shell.field(CONTENT_FIELD).performTextInputSelection(TextRange(7, 10)) // "bạn"

        shell.field("writeKudoFormat:link").performScrollTo().performClick()
        shell.waitForNode(hasTestTag("writeKudoLinkDialog"))
        shell.field("writeKudoLinkUrl").performTextInput("a.vn")

        shell.waitForNode(hasTestTag("writeKudoLinkError"))
        shell.field("writeKudoLinkInsert").assertIsNotEnabled()
        shell.field("writeKudoLinkUrl").performTextReplacement("https://a.vn")
        shell.field("writeKudoLinkInsert").assertIsEnabled().performClick()

        shell.waitFor { shell.count(hasTestTag("writeKudoLinkDialog")) == 0 }
        assertEquals("Cảm ơn [bạn](https://a.vn) rất nhiều", sentContent())
    }

    @Test
    fun anAtOpensTheSunnerListAndThePickedRowIsSentAsAMention() {
        shell.launch()
        shell.openWriteKudo()
        shell.fillValidForm()

        shell.field(CONTENT_FIELD).performTextInput(" @duc")

        shell.waitForNode(hasTestTag("writeKudoMentionRow:$RECIPIENT_2"))
        compose.onNode(hasTestTag("writeKudoMentionRow:$RECIPIENT_2") and hasText("Nguyễn Văn Đức") and hasText("CEVC2")).assertExists()
        assertEquals("the list is filtered by the query", 0, shell.count(hasTestTag("writeKudoMentionRow:$RECIPIENT_1")))
        shell.field("writeKudoMentionRow:$RECIPIENT_2").performClick()

        shell.waitFor { shell.count(hasTestTag("writeKudoMentionPopup")) == 0 }
        assertEquals("Cảm ơn bạn rất nhiều @Nguyễn Văn Đức ", shell.typed(CONTENT_FIELD))
        assertEquals("Cảm ơn bạn rất nhiều @[Nguyễn Văn Đức]($RECIPIENT_2)", sentContent())
    }

    @Test
    fun theLinkDialogLeftOpenClosesOnARotation() {
        val restoration = StateRestorationTester(compose)
        shell.restoration = restoration
        shell.launch()
        shell.openWriteKudo()
        shell.fillValidForm()
        shell.field(CONTENT_FIELD).performTextInputSelection(TextRange(7, 10)) // "bạn"
        shell.field("writeKudoFormat:link").performScrollTo().performClick()
        shell.waitForNode(hasTestTag("writeKudoLinkDialog"))

        restoration.emulateSavedInstanceStateRestore()

        shell.waitFor { shell.count(hasTestTag("writeKudoLinkDialog")) == 0 } // the selection it would link went with the old editor
        assertEquals("Cảm ơn bạn rất nhiều", shell.typed(CONTENT_FIELD))
    }

    @Test
    fun aFailedSunnerListAfterAnAtShowsTheErrorInThePopupAndTheTypingGoesOn() {
        shell.kudosCompose.recipients = LoadResult.Failure
        shell.launch()
        shell.openWriteKudo()
        val loadError = shell.text(R.string.home_load_error_message)

        shell.type(CONTENT_FIELD, "Cảm ơn @")

        shell.waitFor { shell.count(hasTestTag("writeKudoMentionError")) == 1 }
        assertEquals("the error is in the popup, not a toast", 1, shell.count(hasText(loadError)))
        shell.field(CONTENT_FIELD).assertIsFocused() // the focus, and its keyboard, stay with the typing
        shell.field(CONTENT_FIELD).performTextInput("duc") // the same "@": no reload, the error row stays
        assertEquals("one recipient load", 1, shell.kudosCompose.calls.get())
        assertEquals(1, shell.count(hasTestTag("writeKudoMentionError")))
        assertEquals("Cảm ơn @duc", shell.typed(CONTENT_FIELD))

        shell.field(CONTENT_FIELD).performTextInput(" an") // a space does not end the query (names hold spaces)
        assertEquals(1, shell.count(hasTestTag("writeKudoMentionError")))
        shell.field(CONTENT_FIELD).performTextInput("\n") // a new line ends the query: the error row goes
        shell.waitFor { shell.count(hasTestTag("writeKudoMentionPopup")) == 0 }
    }

    @Test
    fun leavingTheContentClosesTheAtList() {
        shell.launch()
        shell.openWriteKudo()
        shell.type(CONTENT_FIELD, "Cảm ơn @")
        shell.waitForNode(hasTestTag("writeKudoMentionRow:$RECIPIENT_1"))

        shell.field(TITLE_FIELD).performScrollTo().performClick()

        shell.waitFor { shell.count(hasTestTag("writeKudoMentionPopup")) == 0 }
        assertEquals("Cảm ơn @", shell.typed(CONTENT_FIELD))
    }

    @Test
    fun leavingAnEmptyContentShowsItsError() {
        shell.launch()
        shell.openWriteKudo()
        shell.field(CONTENT_FIELD).performScrollTo().performClick()

        shell.field(TITLE_FIELD).performScrollTo().performClick() // focus moves: the empty content was left (FR-320)

        shell.waitForNode(hasTestTag("writeKudoFieldError:Content") and hasText(shell.text(R.string.write_kudo_error_content)))
        assertEquals(0, shell.count(hasTestTag("writeKudoFieldError:Title")))
    }
}

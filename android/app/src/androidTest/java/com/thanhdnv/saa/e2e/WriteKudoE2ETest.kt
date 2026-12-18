package com.thanhdnv.saa.e2e

import androidx.compose.ui.test.hasText
import androidx.compose.ui.text.TextRange
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.e2e.support.AllKudosScreenDriver
import com.thanhdnv.saa.e2e.support.E2EConfig
import com.thanhdnv.saa.e2e.support.KudoDetailScreenDriver
import com.thanhdnv.saa.e2e.support.KudosScreenDriver
import com.thanhdnv.saa.e2e.support.SaaAppDriver
import com.thanhdnv.saa.e2e.support.WriteKudoRichTextDriver
import com.thanhdnv.saa.e2e.support.WriteKudoScreenDriver
import com.thanhdnv.saa.e2e.support.WriteKudoScreenDriver.Companion.CONTENT_FIELD
import com.thanhdnv.saa.e2e.support.WriteKudoScreenDriver.Companion.TITLE_FIELD
import com.thanhdnv.saa.e2e.support.pollUntil
import com.thanhdnv.saa.language.AppLanguage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Write Kudo on the real app with the local Supabase, and a real send (F007 US017, US019, US022, US023; FR-116, FR-117,
 * FR-118, FR-413..FR-415; SC-012 E2E part) and the new card on ALL KUDOS (F005). Writes rows and a Storage object, so it
 * runs last in its own `am instrument` call; `run-e2e-on-device.sh` removes every row it sends (write-kudo-e2e-cleanup.sql)
 * and the object it uploads, from its EXIT trap.
 *
 * Every title carries the run id the script passes as `e2eRunId` (`E2E-<run id>`), so the cleanup finds exactly this run's
 * rows. Test 2 types `E2E-<run id>-cancel` and never sends: the script checks that no row carries that prefix.
 */
@E2E
@RunWith(AndroidJUnit4::class)
class WriteKudoE2ETest {
    @get:Rule
    val app = SaaAppDriver()

    private val screens get() = app.screens
    private val kudos by lazy { KudosScreenDriver(app.compose, screens) }
    private val allKudos by lazy { AllKudosScreenDriver(app.compose, screens) }
    private val detail by lazy { KudoDetailScreenDriver(app.compose, screens) }
    private val write by lazy { WriteKudoScreenDriver(app.compose, screens, app.device) }
    private val rich by lazy { WriteKudoRichTextDriver(app.compose, app.device) }
    private val account = E2EConfig.googleAccount
    private val runId = WriteKudoScreenDriver.runId()

    @Test
    fun sendKudosWithPhoto_fromKudosTab_standardsKeepsTheForm_newCardOnAllKudos_detailShowsThePhoto() {
        startSignedIn()
        kudos.tapKudosTab()
        assertTrue("Highlight page 1/5 not shown", screens.awaitText("1/5"))

        write.tapSendField()
        assertTrue("New Kudo form not shown", write.awaitForm())
        assertFalse("shell header still shown on the form", allKudos.isShellHeaderShown())
        assertTrue("bottom bar Kudos tab not selected on the form", allKudos.isKudosTabSelected())
        assertTrue("form title not shown", screens.isTextShown(screens.text(R.string.write_kudo_title)))

        write.pickRecipient(RECIPIENT_FILTER, RECIPIENT_NAME)
        write.typeTitle(title())
        write.pickFirstHashtag()
        write.typeContent(CONTENT)

        write.tapCommunityStandards()
        assertTrue("Community Standards not shown", write.awaitCommunityStandards())
        write.hideKeyboard()
        app.pressBack()
        assertTrue("Back from Community Standards did not return to the form", write.awaitForm())
        assertTrue("recipient lost on the way back", write.recipientShown(RECIPIENT_NAME))
        assertEquals("title lost on the way back", title(), write.valueOf(TITLE_FIELD))
        assertEquals("content lost on the way back", CONTENT, write.valueOf(CONTENT_FIELD))
        assertTrue("hashtag chip lost on the way back", write.hasHashtagChip())

        write.tapAddImage()
        write.pickNewestPhoto()
        assertTrue("the picked photo is not shown as image 1", write.awaitImage(1))

        write.tapSend()
        assertTrue("form still open after Gửi đi", write.awaitFormGone())
        assertTrue("success toast not shown", screens.awaitText(screens.text(R.string.write_kudo_sent)))
        assertTrue("not back on the Kudos tab after the send", allKudos.isKudosTabSelected())

        assertTrue("sent Kudos title not on the tab after the refresh", screens.awaitText(title()))
        // The toast sits over the bottom of the list, where the card's "Xem chi tiết" is: it must leave before the tap.
        assertTrue("success toast still over the card", write.awaitToastGone())
        detail.revealAllKudosCardDetail(NEWEST)
        detail.tapAllKudosCardDetail(NEWEST)
        assertTrue("Kudo detail of the first card not shown", detail.awaitDetail())
        assertTrue("first ALL KUDOS card does not carry the sent title", detail.isInCard(hasText(title())))
        assertTrue("the sent photo is not shown on the Kudo detail", detail.awaitTile(1))
        detail.tapDetailBack()
        assertTrue("top-bar back did not leave the Kudo detail", detail.awaitDetailGone())
    }

    @Test
    fun cancelDiscardsTheForm_backAndTabLeaveWithoutSending() {
        startSignedIn()
        kudos.tapKudosTab()
        assertTrue("Highlight page 1/5 not shown", screens.awaitText("1/5"))

        write.tapSendField()
        assertTrue("New Kudo form not shown", write.awaitForm())
        write.typeTitle(cancelTitle())
        write.hideKeyboard() // the IME sliding up moves the bottom bar under the tap: settle it first, as before "Gửi đi"
        write.tapCancel()
        assertTrue("Huỷ did not leave the form", write.awaitFormGone())
        assertTrue("not on the Kudos tab after Huỷ", screens.awaitText(screens.text(R.string.kudos_view_all)))

        write.tapSendField()
        assertTrue("form not reopened", write.awaitForm())
        assertEquals("the title came back after Huỷ", "", write.valueOf(TITLE_FIELD))
        write.typeTitle(cancelTitle())
        write.hideKeyboard()
        app.pressBack()
        assertTrue("system Back did not leave the form", write.awaitFormGone())
        assertTrue("not on the Kudos tab after system Back", screens.awaitText(screens.text(R.string.kudos_view_all)))

        write.tapSendField()
        assertTrue("form not reopened after Back", write.awaitForm())
        write.typeTitle(cancelTitle())
        app.awards.tapAwardsTab()
        assertTrue("Awards not shown after the tab tap", app.awards.awaitAwards())
        assertTrue("the form is still shown on Awards", pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { !write.isFormShown() })
    }

    /** Rich text (FR-325, FR-610, FR-353..FR-355): bold, a one-token mention, a link; no raw marker on the card or detail. */
    @Test
    fun sendRichText_boldMentionLink_cardAndDetailShowNoMarkers_linkOpensBrowser() {
        startSignedIn()
        kudos.tapKudosTab()
        assertTrue("Highlight page 1/5 not shown", screens.awaitText("1/5"))

        write.tapSendField()
        assertTrue("New Kudo form not shown", write.awaitForm())
        write.pickRecipient(RECIPIENT_FILTER, RECIPIENT_NAME)
        write.typeTitle(richTitle())
        write.pickFirstHashtag()
        rich.typeInContent(LEAD)
        rich.selectContent(TextRange(0, BOLD.length))
        rich.tapFormat("bold")
        rich.selectContent(TextRange(LEAD.length))
        check(rich.mentionRecipient(QUERY, RECIPIENT_NAME)) { "the \"@\" list does not offer the recipient: ${rich.mentionState()}" }
        rich.backspace() // the auto-inserted trailing space goes first; the name stays whole
        assertTrue("1st Backspace: the space is not gone, or the name changed: '${rich.contentText()}'", rich.contentText().endsWith("@$RECIPIENT_NAME"))
        rich.backspace() // then the whole mention token (atomic, FR-325): no partial name left
        assertEquals("2nd Backspace: the mention token is not removed whole", LEAD.trim(), rich.contentText().trim())
        check(rich.mentionRecipient(QUERY, RECIPIENT_NAME)) { "the \"@\" list does not offer the recipient again: ${rich.mentionState()}" }
        assertTrue("the Link dialog did not insert the address", rich.insertLinkAtCaret(URL))

        write.hideKeyboard() // the link dialog hands the focus back to the editor: an IME up over "Gửi đi" would take the tap
        write.tapSend()
        assertTrue("form still open after Gửi đi", write.awaitFormGone())
        assertTrue("sent Kudos title not on the tab after the refresh", screens.awaitText(richTitle()))
        assertTrue("success toast still over the card", write.awaitToastGone())
        detail.revealAllKudosCardDetail(NEWEST)
        check(rich.awaitMessage(URL, LEAD.trim()) && rich.awaitMessage(URL, "@$RECIPIENT_NAME")) { "compact card: ${rich.messagesWith(URL)}" }
        assertTrue("compact card shows raw Markdown", rich.noRawMarkers(URL))

        rich.tapLink(URL) // DEC-020: a tap on a compact card's link opens the detail
        assertTrue("the link on the compact card did not open the detail", detail.awaitDetail())
        assertTrue("detail shows raw Markdown or lacks the mention", rich.noRawMarkers(URL) && rich.messageShows(URL, "@$RECIPIENT_NAME"))
        rich.tapLink(URL)
        assertTrue("the link did not open the browser, or the detail did not return", rich.linkOpensExternalBrowser() && detail.isDetailShown())
        detail.tapDetailBack()
        assertTrue("top-bar back did not leave the Kudo detail", detail.awaitDetailGone())
    }

    /** Fresh sign-in in Vietnamese: the app keeps its language across tests, so each test sets its own. */
    private fun startSignedIn() {
        runBlocking { app.saveLanguage(AppLanguage.VN) }
        app.launchSignedOut()
        app.signIn(account)
    }

    private fun title() = "E2E-$runId"

    private fun cancelTitle() = "E2E-$runId-cancel"

    private fun richTitle() = "E2E-$runId-rich"

    private companion object {
        /** Filter for the one seeded sunner the E2E account is not linked to (the fixture links the account to another). */
        const val RECIPIENT_FILTER = "Chức"
        const val RECIPIENT_NAME = "Nguyễn Bá Chức"
        const val CONTENT = "Cảm ơn bạn rất nhiều vì đã hỗ trợ nhóm"

        const val LEAD = "Cảm ơn bạn "
        const val BOLD = "Cảm ơn"
        const val QUERY = "Ch"
        const val URL = "https://example.com"

        /** The newest card of the ALL KUDOS section (the sent Kudos, once the list refreshes). */
        const val NEWEST = 0
    }
}

package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_AWARDS
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_KUDOS
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Community Standards over the Write Kudo form (F007 A13; FR-117, FR-352; SC-012 UI part): the toolbar's "Tiêu chuẩn cộng đồng" opens
 * it without the shell header, Kudos selected, in the app language; its back and system Back return to the form with every
 * field kept; a tab leaves both and the form is empty on reopen; it reads and writes nothing while open.
 */
@RunWith(AndroidJUnit4::class)
class SignedInShellWriteKudoStandardsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    @Before
    fun showOverTheLockScreen() = compose.showOverTheLockScreen()

    private fun openStandards() {
        shell.field("writeKudoCommunityStandards").performScrollTo().performClick()
        shell.waitForNode(communityStandards)
    }

    private fun title() = shell.text(R.string.community_standards_title)

    @Test
    fun theToolbarLinkOpensStandardsWithoutTheHeaderInTheAppLanguage() {
        shell.launch()
        shell.openWriteKudo()

        openStandards()

        shell.assertSubScreenChrome()
        compose.onNode(hasText(title())).assertExists()
        compose.onNode(writeKudoForm).assertDoesNotExist()

        compose.runOnIdle { shell.language = AppLanguage.EN }
        shell.waitForNode(hasText(shell.text(R.string.community_standards_title)))
        assertEquals("General Standards", shell.text(R.string.community_standards_title))
    }

    @Test
    fun backReturnsToTheFormWithEveryFieldKept() {
        val ways = listOf<Pair<String, () -> Unit>>(
            "top-bar back" to { shell.tapTopBarBack() },
            "system Back" to { DialogSystemInput.pressBack() },
        )
        shell.launch()
        shell.openWriteKudo()
        shell.fillValidForm()

        for ((way, back) in ways) {
            openStandards()

            back()

            shell.waitForNode(writeKudoForm)
            compose.onNode(communityStandards).assertDoesNotExist()
            assertEquals("$way lost the title", "Người truyền động lực", shell.typed(TITLE_FIELD))
            assertEquals("$way lost the content", "Cảm ơn bạn rất nhiều", shell.typed("writeKudoContentField"))
            compose.onNode(hasText("Dương Huỳnh Xuân Nhật")).assertExists()
            shell.field("writeKudoHashtagChip:h1").assertExists()
        }
    }

    @Test
    fun aTabTapFromStandardsLeavesBothAndTheFormIsEmptyOnReopen() {
        shell.launch()
        shell.openWriteKudo()
        shell.type(TITLE_FIELD, "Bản nháp")
        openStandards()

        shell.tapTab(TAB_AWARDS)
        shell.waitForNode(awardHeading("Top Talent"))
        compose.onNode(communityStandards).assertDoesNotExist()
        shell.tapTab(TAB_KUDOS)
        shell.awaitKudosTab()

        compose.onNodeWithSendPrompt(shell).performScrollTo().performClick()
        shell.waitForNode(writeKudoForm)
        assertEquals("", shell.typed(TITLE_FIELD))
    }

    @Test
    fun standardsTouchesNoRepositoryWhileItIsOpen() {
        shell.launch()
        shell.openWriteKudo()
        shell.pickRecipient()
        val composeCalls = shell.kudosCompose.calls.get()
        val kudosReads = shell.kudos.calls.get()

        openStandards()
        compose.waitForIdle()

        assertEquals(composeCalls, shell.kudosCompose.calls.get())
        assertEquals(kudosReads, shell.kudos.calls.get())
        assertEquals(0, shell.kudosCompose.sentRequests.size)
    }
}

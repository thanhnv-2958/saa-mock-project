package com.thanhdnv.saa.ui.kudos.write.editor

import android.os.SystemClock
import android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.ui.kudos.write.components.PreviewEmptyForm
import com.thanhdnv.saa.ui.kudos.write.components.PreviewNoActions
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoContentBlock
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoFormatUi
import com.thanhdnv.saa.ui.theme.SaaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** F007 A14-A16 on the device: the editor adapter in 04's content block, the value looped back like the route (US024-025, § 5.2). */
@RunWith(AndroidJUnit4::class)
class WriteKudoContentEditorTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val sunner = "3f2b8c1e-9a4d-4e6b-8c2f-1a2b3c4d5e6f"
    private var markdown by mutableStateOf("")
    private var enabled by mutableStateOf(true)
    private val emitted = mutableListOf<String>()
    private val queries = mutableListOf<String?>()
    private var accent = Color.Unspecified
    private lateinit var controller: WriteKudoEditorController
    private val field get() = compose.onNodeWithTag("writeKudoContentField")
    private fun tool(tag: String) = compose.onNodeWithTag("writeKudoFormat:$tag")
    // The A22 locks itself (PIN, 30 s timeout) and its settings stay untouched: the window shows over the lock screen, screen kept on.
    @Before
    fun showOverTheLockScreen() {
        compose.runOnUiThread {
            compose.activity.run { setShowWhenLocked(true); setTurnScreenOn(true); window.addFlags(FLAG_KEEP_SCREEN_ON) }
        }
        repeat(100) { if (compose.activityRule.scenario.state == Lifecycle.State.RESUMED) return else SystemClock.sleep(100) }
    }

    private fun show(initial: String = "") {
        markdown = initial
        compose.setContent {
            SaaTheme {
                accent = MaterialTheme.colorScheme.tertiary
                controller = rememberWriteKudoEditorController(markdown, { emitted += it; markdown = it }, { queries += it }, {})
                Column {
                    WriteKudoContentBlock(
                        ui = PreviewEmptyForm.copy(activeFormats = controller.activeFormats, locked = !enabled),
                        actions = PreviewNoActions.copy(onFormatToggle = controller::toggle),
                    ) { modifier -> WriteKudoContentEditor(controller, enabled, "Nhập nội dung", modifier) }
                    BasicTextField(rememberTextFieldState(), Modifier.testTag("otherField")) // the Link dialog's field: takes the focus
                }
            }
        }
    }

    // The last Markdown written to the form or mention query reported, once it settles (3 s at most).
    private fun <T> assertLast(values: List<T>, expected: T) {
        runCatching { compose.waitUntil(3_000) { values.lastOrNull() == expected } }
        compose.runOnIdle { assertEquals(expected, values.lastOrNull()) }
    }

    @Test
    fun boldOnTheSelectedWordWritesBoldMarkdownAndLightsTheBoldTile() {
        show()
        field.performTextInput("chữ đẹp")
        field.performTextInputSelection(TextRange(0, 3))
        tool("bold").performClick()
        assertLast(emitted, "**chữ** đẹp")
        tool("bold").assertIsOn()
    }

    @Test
    fun quoteAndNumberedListReplaceEachOtherOnAParagraph() {
        show()
        field.performTextInput("một")
        tool("numbered").performClick()
        assertLast(emitted, "1. một")
        tool("quote").performClick()
        assertLast(emitted, "> một")
        compose.runOnIdle { assertEquals(setOf(WriteKudoFormatUi.Quote), controller.activeFormats) }
        tool("numbered").performClick()
        assertLast(emitted, "1. một")
        compose.runOnIdle { assertEquals(setOf(WriteKudoFormatUi.NumberedList), controller.activeFormats) }
    }

    @Test
    fun linkWrapsTheSelectionKeptWhileTheDialogHoldsTheFocus() {
        show()
        field.performTextInput("chữ")
        field.performTextInputSelection(TextRange(0, 3))
        compose.onNodeWithTag("otherField").performClick()
        compose.runOnIdle { controller.insertLink(" https://a.vn ") }
        assertLast(emitted, "[chữ](https://a.vn)")
    }

    @Test
    fun linkWithoutSelectionInsertsTheAddressAndABadAddressInsertsNothing() {
        show()
        compose.runOnIdle { controller.insertLink("javascript:alert(1)"); controller.insertLink("https://a.vn") }
        assertLast(emitted, "[https://a.vn](https://a.vn)")
        compose.runOnIdle { assertEquals(1, emitted.size) }
    }

    @Test
    fun pickedMentionReplacesTheQueryWithATokenAndASpace() {
        show()
        field.performTextInput("Cảm ơn @ng")
        assertLast(queries, "ng")
        compose.runOnIdle { controller.insertMention(sunner, "Nguyễn An") }
        assertLast(emitted, "Cảm ơn @[Nguyễn An]($sunner) ")
        assertLast(queries, null)
        // The library re-reads "@Nguyễn An nhé" as a query (names hold spaces); a query on a token is never reported.
        field.performTextInput("nhé")
        assertLast(emitted, "Cảm ơn @[Nguyễn An]($sunner) nhé")
        compose.runOnIdle { assertEquals(listOf(null, "ng", null), queries) }
    }

    @Test
    fun atInsideAWordOrInAnEarlierParagraphOpensNoSuggestions() {
        show()
        field.performTextInput("a@b")
        compose.runOnIdle { controller.insertMention(sunner, "Nguyễn An") } // no query: nothing happens
        field.performTextInput(" @")
        assertLast(queries, "")
        compose.runOnIdle { assertEquals(listOf(null, ""), queries) }
        assertLast(emitted, "a@b @")
        field.performTextInput("An")
        assertLast(queries, "An")
        field.performTextInput("\nx")
        assertLast(queries, null)
    }

    @Test
    fun echoOfTheEmittedValueKeepsTheCaretAndANewFormValueReseeds() {
        show()
        field.performTextInput("abc")
        field.performTextInputSelection(TextRange(1))
        field.performTextInput("X")
        assertLast(emitted, "aXbc")
        field.performTextInput("Y") // a re-seed on the echo would have moved the caret to the end
        assertLast(emitted, "aXYbc")
        compose.runOnIdle { markdown = "**mới**" }
        field.performTextInput("!") // the caret is at the end of the new content, inside its bold run
        assertLast(emitted, "**mới!**")
        compose.runOnIdle { assertEquals(listOf("abc", "aXbc", "aXYbc", "**mới!**"), emitted) }
    }

    @Test
    fun seededMentionIsDrawnInTheMentionStyleAndTheSeedIsNotEchoed() {
        show("Cảm ơn @[An]($sunner) nhé")
        compose.runOnIdle {
            val text = controller.state.annotatedString
            val at = text.text.indexOf("@An")
            val styles = text.spanStyles.filter { at >= 0 && it.start <= at && it.end >= at + 3 }.map { it.item.color }
            assertTrue("mention colour $accent not in $styles of ${text.text}", accent in styles)
            assertTrue("seed echoed: $emitted", emitted.isEmpty())
        }
    }

    @Test
    fun enterOnAnEmptyQuoteLineLeavesTheQuote() {
        show()
        field.performTextInput("a")
        tool("quote").performClick()
        field.performTextInput("\n")
        field.performTextInput("\n")
        field.performTextInput("b")
        assertLast(emitted, "> a\n> \nb") // quote, empty quote, then a plain paragraph
    }

    @Test
    fun editorIsDisabledWhileTheFormIsLocked() {
        show("đã gửi")
        compose.runOnIdle { enabled = false }
        field.assertIsNotEnabled()
    }
}

package com.thanhdnv.saa.ui.shell

import android.os.SystemClock
import android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.shell.SignedInShellTestHarness.Companion.TAB_KUDOS

/** The Write Kudo and Community Standards test hooks (integration contract § 1): the form, the standards, and a field by tag. */
internal val writeKudoForm = hasTestTag("writeKudoScroll")
internal val communityStandards = hasTestTag("communityStandardsScroll")

internal const val TITLE_FIELD = "writeKudoTitleField"
internal const val CONTENT_FIELD = "writeKudoContentField"
internal const val SEND_BUTTON = "writeKudoSend"

/**
 * The A22 locks itself (PIN, 30 s screen timeout) and its settings stay untouched: the test window (never the device) shows over
 * the lock screen, turns the screen on and keeps it on; then the test waits until the window is resumed. Call it from `@Before`.
 */
internal fun ActivityComposeRule.showOverTheLockScreen() {
    runOnUiThread { activity.run { setShowWhenLocked(true); setTurnScreenOn(true); window.addFlags(FLAG_KEEP_SCREEN_ON) } }
    repeat(RESUME_POLLS) { if (activityRule.scenario.state == Lifecycle.State.RESUMED) return else SystemClock.sleep(RESUME_POLL_MS) }
}

private const val RESUME_POLLS = 100
private const val RESUME_POLL_MS = 100L

internal fun SignedInShellTestHarness.field(tag: String): SemanticsNodeInteraction = compose.onNodeWithTag(tag)

/** What the text field with [tag] holds (its placeholder is not part of it); U+200B is the rich editor's empty-line anchor, not text. */
internal fun SignedInShellTestHarness.typed(tag: String): String =
    field(tag).fetchSemanticsNode().config[SemanticsProperties.EditableText].text.replace("\u200B", "")

internal fun SignedInShellTestHarness.type(tag: String, text: String) {
    field(tag).performScrollTo().performClick()
    field(tag).performTextInput(text)
}

/** Kudos tab -> the send field -> the empty form. */
internal fun SignedInShellTestHarness.openWriteKudo() {
    awaitHome()
    openKudosTab()
    compose.onNodeWithText(text(R.string.kudos_send_prompt)).performScrollTo().performClick()
    waitForNode(writeKudoForm)
}

internal fun SignedInShellTestHarness.pickRecipient(id: String = RECIPIENT_1) {
    field("writeKudoRecipientField").performScrollTo().performClick()
    waitForNode(hasTestTag("writeKudoRecipientOption:$id"))
    field("writeKudoRecipientOption:$id").performClick()
    waitFor { count(hasTestTag("writeKudoRecipientOption:$id")) == 0 }
}

internal fun SignedInShellTestHarness.pickHashtag(id: String = "h1") {
    field("writeKudoHashtagAdd").performScrollTo().performClick()
    waitForNode(hasTestTag("writeKudoHashtagOption:$id"))
    field("writeKudoHashtagOption:$id").performClick()
    waitForNode(hasTestTag("writeKudoHashtagChip:$id"))
}

/** A form the validator accepts: recipient, title, one hashtag, content (BR-019). */
internal fun SignedInShellTestHarness.fillValidForm(title: String = "Người truyền động lực") {
    pickRecipient()
    type(TITLE_FIELD, title)
    pickHashtag()
    type(CONTENT_FIELD, "Cảm ơn bạn rất nhiều")
}

internal fun SignedInShellTestHarness.tapSend() = field(SEND_BUTTON).performScrollTo().performClick()

/** The form's top-bar back (the same button as every Kudos sub-screen), by its spoken label. */
internal fun SignedInShellTestHarness.tapTopBarBack() =
    compose.onNode(hasContentDescription(text(R.string.a11y_all_kudos_back)) and hasClickAction()).performClick()

/** Kudos stays selected, the shell header is gone: how every Kudos sub-screen shows. */
internal fun SignedInShellTestHarness.assertSubScreenChrome() {
    tab(TAB_KUDOS).assertIsSelected()
    compose.onNode(shellHeader()).assertDoesNotExist()
}

/** The Kudos tab itself shows again (its "View all Kudos" button), the form and the standards gone. */
internal fun SignedInShellTestHarness.awaitKudosTab() {
    waitForNode(viewAllKudos)
    compose.onNode(writeKudoForm).assertDoesNotExist()
    compose.onNode(communityStandards).assertDoesNotExist()
}

/** The Kudos tab's send field, by its prompt. */
internal fun ActivityComposeRule.onNodeWithSendPrompt(shell: SignedInShellTestHarness): SemanticsNodeInteraction =
    onNodeWithText(shell.text(R.string.kudos_send_prompt))

/** Hides the soft keyboard a typed field opened: system Back would only close it, not leave the screen. */
internal fun SignedInShellTestHarness.hideKeyboard() {
    compose.runOnUiThread {
        val window = compose.activity.window
        WindowCompat.getInsetsController(window, window.decorView).hide(WindowInsetsCompat.Type.ime())
    }
    compose.waitForIdle()
}

/** Whether the soft keyboard is on screen, as the window reports it. */
internal fun SignedInShellTestHarness.imeVisible(): Boolean {
    var visible = false
    compose.runOnUiThread {
        visible = ViewCompat.getRootWindowInsets(compose.activity.window.decorView)?.isVisible(WindowInsetsCompat.Type.ime()) == true
    }
    return visible
}

/** Opens the recipient dropdown and types [filter] into its search field: the keyboard is up and the list filtered. */
internal fun SignedInShellTestHarness.openRecipientPickerWithKeyboard(filter: String = "Dương") {
    field("writeKudoRecipientField").performScrollTo().performClick()
    waitForNode(hasTestTag("writeKudoRecipientOption:$RECIPIENT_1"))
    field("writeKudoRecipientField").performTextInput(filter)
    waitFor { imeVisible() }
}

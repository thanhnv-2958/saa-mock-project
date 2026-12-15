package com.thanhdnv.saa.e2e.support

import android.app.Activity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import com.thanhdnv.saa.R

/**
 * The Write Kudo form (F007 A1..A10, E21/E22) and its Community Standards round trip, from the Kudos tab. Fields are found by
 * the integration contract § 1 test tags; the Photo Picker is another app's window, so it goes through UI Automator.
 */
class WriteKudoScreenDriver(
    private val compose: ComposeTestRule,
    private val screens: SaaScreens,
    private val device: UiDevice,
) {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    /** The Kudos tab's send field (E03): the prompt row, a whole-row tap. */
    fun tapSendField() {
        compose.onNode(hasText(screens.text(R.string.kudos_send_prompt)) and hasClickAction()).performScrollTo().performClick()
    }

    fun awaitForm(): Boolean = pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { isFormShown() }

    fun awaitFormGone(): Boolean = pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { !isFormShown() }

    fun isFormShown(): Boolean = count(hasTestTag(FORM)) > 0

    /** Opens the recipient dropdown, types [filter] into it and picks the row that reads [name]. */
    fun pickRecipient(filter: String, name: String) {
        compose.onNode(hasTestTag(RECIPIENT_FIELD)).performScrollTo().performClick()
        compose.onNode(hasTestTag(RECIPIENT_FIELD)).performTextInput(filter)
        val option = tagStartsWith(RECIPIENT_OPTION) and hasText(name, substring = true)
        check(pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { count(option) > 0 }) { "recipient row not offered for the filter" }
        compose.onNode(option).performClick()
        check(pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { count(tagStartsWith(RECIPIENT_OPTION)) == 0 }) {
            "recipient dropdown still open after the pick"
        }
    }

    fun recipientShown(name: String): Boolean = valueOf(RECIPIENT_FIELD).contains(name)

    /** Types [text] into the title field (tap, then input: the keyboard comes up with it). */
    fun typeTitle(text: String) {
        compose.onNode(hasTestTag(TITLE_FIELD)).performScrollTo().performClick()
        compose.onNode(hasTestTag(TITLE_FIELD)).performTextInput(text)
    }

    /** Types into the content editor from its first line: a tap lower in the box does not focus it on the device. */
    fun typeContent(text: String) {
        compose.onNode(hasTestTag(CONTENT_FIELD)).performScrollTo()
            .performTouchInput { click(Offset(width / 2f, 16.dp.toPx())) }
        compose.onNode(hasTestTag(CONTENT_FIELD)).performTextInput(text)
    }

    /** The text a field holds: its editable text, or the text of its merged node (the recipient's chosen name). */
    fun valueOf(tag: String): String {
        val config = compose.onNode(hasTestTag(tag)).fetchSemanticsNode().config
        return config.getOrNull(SemanticsProperties.EditableText)?.text
            ?: config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }.orEmpty()
    }

    /** "+ Hashtag": the first hashtag the list offers (ordered by name), so the choice is the seed's, not a guess. */
    fun pickFirstHashtag() {
        compose.onNode(hasTestTag(HASHTAG_ADD)).performScrollTo().performClick()
        check(pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { count(tagStartsWith(HASHTAG_OPTION)) > 0 }) { "no hashtag offered" }
        compose.onAllNodes(tagStartsWith(HASHTAG_OPTION)).onFirst().performClick()
        check(pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { count(tagStartsWith(HASHTAG_CHIP)) == 1 }) { "hashtag chip not shown" }
    }

    fun hasHashtagChip(): Boolean = count(tagStartsWith(HASHTAG_CHIP)) == 1

    fun tapCommunityStandards() = compose.onNode(hasTestTag(COMMUNITY_STANDARDS)).performScrollTo().performClick()

    fun awaitCommunityStandards(): Boolean =
        pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { count(hasTestTag(STANDARDS_SCROLL)) > 0 }

    /** "+ Image": opens the system Photo Picker for the free slots. */
    fun tapAddImage() = compose.onNode(hasTestTag(IMAGE_ADD)).performScrollTo().performClick()

    /** The newest photo (the script's pushed one, first grid cell); the multi-select picker then needs "Done" as well. */
    fun pickNewestPhoto() {
        check(pollUntil(E2EConfig.PICKER_TIMEOUT_MS) { photoCells().isNotEmpty() }) { "the Photo Picker shows no photo" }
        val cell = photoCells().minWith(compareBy({ it.visibleBounds.top }, { it.visibleBounds.left }))
        device.click(cell.visibleCenter.x, cell.visibleCenter.y)
        val done = awaitConfirmControl() ?: throw AssertionError("the Photo Picker has no Done control after the selection")
        device.click(done.visibleCenter.x, done.visibleCenter.y)
        check(pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { device.currentPackageName == APP }) {
            "the Photo Picker did not return to the app"
        }
    }

    fun awaitImage(position: Int): Boolean =
        pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { count(hasTestTag("$IMAGE_PREFIX$position")) > 0 }

    /** "Huỷ": leaves the form without sending (E21). */
    fun tapCancel() = compose.onNode(hasTestTag(CANCEL)).performScrollTo().performClick()

    /** "Gửi đi" (E22). */
    fun tapSend() = compose.onNode(hasTestTag(SEND)).performScrollTo().performClick()

    /**
     * Hides the keyboard typing opened (with it up, Back only closes it). The IME shows ~250 ms after a tap and a hide sent
     * into that show is overridden, so wait for the IME to appear, then re-send the hide every [HIDE_RETRY_MS] until it is gone.
     */
    fun hideKeyboard() {
        val activity = resumedActivity() ?: return
        waitFor(HIDE_RETRY_MS) { isImeVisible(activity) }
        val deadline = System.currentTimeMillis() + E2EConfig.SCREEN_TIMEOUT_MS
        while (isImeVisible(activity) && System.currentTimeMillis() < deadline) {
            sendImeHide(activity)
            waitFor(HIDE_RETRY_MS) { !isImeVisible(activity) }
        }
        check(!isImeVisible(activity)) { "the keyboard did not hide" }
    }

    /** The success toast leaves on its own (a Snackbar timer): the wait advances the test clock, a poll does not. */
    fun awaitToastGone(): Boolean = waitFor { !screens.isTextShown(screens.text(R.string.write_kudo_sent)) }

    private fun waitFor(timeoutMs: Long = E2EConfig.SCREEN_TIMEOUT_MS, condition: () -> Boolean): Boolean =
        runCatching { compose.waitUntil(timeoutMs) { condition() } }.isSuccess

    private fun photoCells(): List<UiObject2> = device.findObjects(By.pkg(PHOTO_PICKER).clickable(true))
        .filter { it.visibleBounds.width() >= CELL_MIN_PX && it.visibleBounds.height() >= CELL_MIN_PX }

    /** The picker's bottom-bar "Done" (confirms the selection) by its label: the label node is not the clickable one. */
    private fun awaitConfirmControl(): UiObject2? {
        var found: UiObject2? = null
        pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) {
            found = pickerLabels().firstOrNull { CONFIRM_LABEL.matches(it.text.orEmpty()) }
            found != null
        }
        return found
    }

    private fun pickerLabels(): List<UiObject2> =
        runCatching { device.findObjects(By.pkg(PHOTO_PICKER)).filter { !it.text.isNullOrEmpty() } }.getOrDefault(emptyList())

    private fun resumedActivity(): Activity? {
        var activity: Activity? = null
        instrumentation.runOnMainSync { activity = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED).firstOrNull() }
        return activity
    }

    private fun count(matcher: SemanticsMatcher): Int =
        compose.onAllNodes(matcher).fetchSemanticsNodes(atLeastOneRootRequired = false).size

    private fun tagStartsWith(prefix: String) = SemanticsMatcher("test tag starts with $prefix") { node ->
        node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
    }

    companion object {
        const val APP = "com.thanhdnv.saa"
        const val PHOTO_PICKER = "com.google.android.photopicker"

        /** A grid cell is about 240 px square; the picker's tabs and chips are far smaller. */
        const val CELL_MIN_PX = 200 // grid cells: ~240 px; tabs and chips are smaller
        /** How long one hide gets to land before it is re-issued (the IME shows about 250 ms after a tap). */
        const val HIDE_RETRY_MS = 500L
        val CONFIRM_LABEL = Regex("(?i)(done|xong)")
        const val FORM = "writeKudoScroll"
        const val RECIPIENT_FIELD = "writeKudoRecipientField"
        const val RECIPIENT_OPTION = "writeKudoRecipientOption:"
        const val TITLE_FIELD = "writeKudoTitleField"
        const val CONTENT_FIELD = "writeKudoContentField"
        const val HASHTAG_ADD = "writeKudoHashtagAdd"
        const val HASHTAG_OPTION = "writeKudoHashtagOption:"
        const val HASHTAG_CHIP = "writeKudoHashtagChip:"
        const val IMAGE_ADD = "writeKudoImageAdd"
        const val IMAGE_PREFIX = "writeKudoImage:"
        const val COMMUNITY_STANDARDS = "writeKudoCommunityStandards"
        const val STANDARDS_SCROLL = "communityStandardsScroll"
        const val CANCEL = "writeKudoCancel"
        const val SEND = "writeKudoSend"

        /** The script's `e2eRunId`: every title of the run carries it, so the cleanup finds the rows. */
        fun runId(): String = InstrumentationRegistry.getArguments().getString("e2eRunId")?.trim()?.takeIf { it.isNotEmpty() }
            ?: throw AssertionError("Runner argument 'e2eRunId' is missing: run scripts/e2e/run-e2e-on-device.sh")
    }
}

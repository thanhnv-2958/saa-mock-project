package com.thanhdnv.saa.e2e.support

import android.graphics.Rect
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import java.util.regex.Pattern

/**
 * Drives the Credential Manager account picker, which Google Play services draws in its own window (another app,
 * so UI Automator, not Compose). Accounts are picked by their email, compared in code: UI Automator logs every
 * selector to logcat, so the email never goes into one, nor into a message.
 */
class GoogleAccountPickerDriver(private val device: UiDevice) {

    fun isOpen(): Boolean = device.hasObject(By.pkg(GMS))

    fun awaitOpen(): Boolean = pollUntil(E2EConfig.PICKER_TIMEOUT_MS) { isOpen() }

    fun awaitClosed(): Boolean = pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { !isOpen() }

    /** Taps the row once the sheet has stopped sliding in: same visible bounds on two polls 250 ms apart. No retry. */
    fun chooseAccount(account: String) {
        var previous: Rect? = null
        var settled: Rect? = null
        pollUntil(E2EConfig.PICKER_TIMEOUT_MS) {
            val now = runCatching { accountRow(account)?.visibleBounds }.getOrNull()
            settled = now?.takeIf { it == previous }
            previous = now
            settled != null
        }
        // A tap on the row by position: UiObject2.click() on the (non-clickable) email text logs the node and its text.
        val row = settled ?: throw AssertionError("The picker does not offer <account>, or its sheet never settled")
        device.click(row.centerX(), row.centerY())
    }

    /** The first sign-in of an account to an app may ask for consent; a returning account skips the page. */
    fun acceptConsentIfShown() {
        device.findObject(CONSENT_BUTTON)?.click()
    }

    /** Back on the picker: the user cancels without choosing. */
    fun cancel() {
        device.pressBack()
    }

    /** The row's text, read while the picker may still be changing: a node that went stale is "not there yet". */
    private fun accountRow(account: String): UiObject2? = device.findObjects(EMAIL_TEXTS)
        .firstOrNull { node -> runCatching { node.text == account }.getOrDefault(false) }

    private companion object {
        const val GMS = "com.google.android.gms"
        val EMAIL_TEXTS = By.pkg(GMS).textContains("@")
        val CONSENT_BUTTON = By.pkg(GMS).clickable(true)
            .text(Pattern.compile("(?is)(continue|tiếp tục|agree|đồng ý|allow|cho phép)(\\s.*)?")) // whole text, starting with the word: never "Don't allow"
    }
}

package com.thanhdnv.saa.ui.shell

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until

/**
 * Real system input for dialog tests: only a key event or touch delivered by the system to the dialog's own window
 * proves how that window handles Back and outside taps.
 */
internal object DialogSystemInput {
    private const val FIND_TIMEOUT_MS = 5_000L

    private val device: UiDevice get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    fun pressBack() {
        device.pressBack()
        device.waitForIdle()
    }

    /**
     * Taps the dimmed area below the dialog: halfway between [lowestDialogText] (a button on the dialog's bottom row)
     * and the bottom of the display. A screen corner would hit the status bar window instead and prove nothing.
     */
    fun tapOutsideBelow(lowestDialogText: String) {
        val node = device.wait(Until.findObject(By.text(lowestDialogText)), FIND_TIMEOUT_MS)
            ?: error("\"$lowestDialogText\" is not on screen")
        val dialogBottom = node.visibleBounds.bottom
        val y = (dialogBottom + device.displayHeight) / 2
        check(y > dialogBottom) { "No room below the dialog to tap outside it" }
        device.click(device.displayWidth / 2, y)
        device.waitForIdle()
    }
}

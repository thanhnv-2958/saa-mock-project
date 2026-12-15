package com.thanhdnv.saa.ui.shell

import android.os.SystemClock
import android.util.Log
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Regression: with the soft keyboard up, the Write Kudo form ends at the top of the keyboard, not a bottom-bar height
 * above it. The shell hands the Scaffold padding to the tab body; unless it is consumed, the form's `imePadding()` adds
 * the whole keyboard height on top of it. Real keyboard, real window insets, edge-to-edge as MainActivity sets it up.
 */
@RunWith(AndroidJUnit4::class)
class SignedInShellWriteKudoKeyboardGapTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    @Suppress("DEPRECATION") // the manifest's adjustResize, which the window flag mirrors
    @Test
    fun theFormEndsAtTheTopOfTheKeyboardWithoutAGap() {
        compose.runOnUiThread {
            compose.activity.enableEdgeToEdge() // as MainActivity: the window does not resize, imePadding does the work
            compose.activity.window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE) // as the manifest
        }
        shell.launch()
        shell.openWriteKudo()

        shell.type(TITLE_FIELD, "Người truyền động lực")
        shell.waitFor { shell.imeVisible() }
        val (formBottom, keyboardTop) = settledFormBottomAndKeyboardTop()

        val gapDp = (keyboardTop - formBottom) / compose.activity.resources.displayMetrics.density
        Log.i(TAG, "form bottom=$formBottom keyboard top=$keyboardTop gap=${gapDp}dp")
        assertTrue("a gap of ${gapDp}dp (> $TOLERANCE_DP) between the keyboard top and the form", gapDp <= TOLERANCE_DP && gapDp >= -TOLERANCE_DP)
    }

    /** The form's bottom edge and the keyboard's top edge in window pixels, once neither moves any more (the keyboard animates in). */
    private fun settledFormBottomAndKeyboardTop(): Pair<Float, Float> {
        val deadline = SystemClock.uptimeMillis() + SETTLE_TIMEOUT_MS
        var last = measure()
        var stableFor = 0
        while (stableFor < STABLE_POLLS) {
            check(SystemClock.uptimeMillis() < deadline) { "the form or the keyboard kept moving: $last" }
            SystemClock.sleep(POLL_MS)
            compose.waitForIdle()
            val now = measure()
            stableFor = if (now == last) stableFor + 1 else 0
            last = now
        }
        return last
    }

    private fun measure(): Pair<Float, Float> {
        val formBottom = shell.field("writeKudoScroll").fetchSemanticsNode().boundsInWindow.bottom
        var keyboardTop = 0f
        compose.runOnUiThread {
            val decor = compose.activity.window.decorView
            val imeBottom = ViewCompat.getRootWindowInsets(decor)?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
            keyboardTop = (decor.height - imeBottom).toFloat()
        }
        return formBottom to keyboardTop
    }

    private companion object {
        const val TAG = "KeyboardGap"
        val TOLERANCE_DP = 2.dp.value
        const val POLL_MS = 100L
        const val STABLE_POLLS = 5
        const val SETTLE_TIMEOUT_MS = 8_000L
    }
}

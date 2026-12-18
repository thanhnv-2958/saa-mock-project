package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import com.thanhdnv.saa.content.LoadResult
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Inspection W2 (the whole Content box is the touch target) and W3 (the option-load error toast is not left under the keyboard). */
@RunWith(AndroidJUnit4::class)
class SignedInShellWriteKudoFocusAndToastTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val shell = SignedInShellTestHarness(compose)

    @Before
    fun showOverTheLockScreen() = compose.showOverTheLockScreen()

    @Test
    fun aTapNearTheBottomOfTheContentBoxFocusesTheField() {
        shell.launch()
        shell.openWriteKudo()
        shell.field(TITLE_FIELD).performScrollTo().performClick() // focus elsewhere first
        val content = shell.field("writeKudoContentField").performScrollTo()
        val density = compose.activity.resources.displayMetrics.density

        // The box is 89 dp high with 8 dp padding; an empty field is one text line high unless the input fills the box.
        content.performTouchInput { click(Offset(width / 2f, 60 * density)) }

        compose.waitForIdle()
        content.assertIsFocused()
    }

    @Test
    fun aFailedOptionLoadHidesTheKeyboardBeforeItsToast() {
        shell.kudosCompose.hashtags = LoadResult.Failure
        shell.launch()
        shell.openWriteKudo()
        shell.type(TITLE_FIELD, "Người truyền động lực") // the title keeps the focus, and its keyboard stays up, when Thêm hashtag is tapped
        shell.waitFor { shell.imeVisible() }

        shell.field("writeKudoHashtagAdd").performScrollTo().performClick()

        shell.waitFor { shell.count(hasText(shell.text(R.string.home_load_error_message))) == 1 }
        // Checked the moment the toast shows: a keyboard still up then covers it (the toast sits under the system bars).
        assertFalse("the keyboard covers the option-load toast", shell.imeVisible())
    }
}

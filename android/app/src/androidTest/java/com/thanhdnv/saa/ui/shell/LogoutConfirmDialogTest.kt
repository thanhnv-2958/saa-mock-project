package com.thanhdnv.saa.ui.shell

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.language.ProvideAppLocale
import com.thanhdnv.saa.ui.theme.SaaTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Cancel, Back and a tap outside all dismiss without logging out; Confirm logs out. The outside-tap case is also the
 * control for SessionExpiredDialogTest: the same system tap does reach and dismiss a dismissible dialog.
 */
@RunWith(AndroidJUnit4::class)
class LogoutConfirmDialogTest {
    @get:Rule
    val compose = createComposeRule()

    private var confirms = 0
    private var dismisses = 0
    private var shown by mutableStateOf(true)

    @Before
    fun showDialog() {
        compose.setContent {
            ProvideAppLocale(AppLanguage.VN) {
                SaaTheme {
                    if (shown) {
                        LogoutConfirmDialog(
                            onConfirm = { confirms++ },
                            onDismiss = {
                                dismisses++
                                shown = false
                            },
                        )
                    }
                }
            }
        }
        compose.onNodeWithText(MESSAGE).assertIsDisplayed()
    }

    @Test
    fun cancelDismissesWithoutLoggingOut() {
        compose.onNodeWithText(CANCEL).performClick()

        assertDismissedWithoutConfirm()
    }

    @Test
    fun backDismissesWithoutLoggingOut() {
        DialogSystemInput.pressBack()

        assertDismissedWithoutConfirm()
    }

    @Test
    fun tapOutsideDismissesWithoutLoggingOut() {
        DialogSystemInput.tapOutsideBelow(CANCEL)

        assertDismissedWithoutConfirm()
    }

    @Test
    fun confirmLogsOutOnce() {
        compose.onNodeWithText(CONFIRM).performClick()
        compose.waitForIdle()

        assertEquals(1, confirms)
        assertEquals(0, dismisses)
    }

    private fun assertDismissedWithoutConfirm() {
        compose.waitForIdle()
        compose.onNodeWithText(MESSAGE).assertDoesNotExist()
        assertEquals(1, dismisses)
        assertEquals(0, confirms)
    }

    private companion object {
        const val MESSAGE = "Bạn có muốn đăng xuất không?"
        const val CONFIRM = "Đăng xuất"
        const val CANCEL = "Huỷ" // "Huỷ" with the precomposed ỷ used in strings.xml
    }
}

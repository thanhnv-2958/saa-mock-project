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

/** Confirmed rule: only OK closes the session-expired dialog; Back and a tap outside leave it open. */
@RunWith(AndroidJUnit4::class)
class SessionExpiredDialogTest {
    @get:Rule
    val compose = createComposeRule()

    private var okClicks = 0
    private var shown by mutableStateOf(true)

    @Before
    fun showDialog() {
        compose.setContent {
            ProvideAppLocale(AppLanguage.EN) {
                SaaTheme {
                    if (shown) {
                        SessionExpiredDialog(onOk = {
                            okClicks++
                            shown = false
                        })
                    }
                }
            }
        }
        compose.onNodeWithText(MESSAGE).assertIsDisplayed()
    }

    @Test
    fun backLeavesTheDialogOpen() {
        DialogSystemInput.pressBack()
        compose.waitForIdle()

        compose.onNodeWithText(MESSAGE).assertIsDisplayed()
        assertEquals(0, okClicks)
    }

    @Test
    fun tapOutsideLeavesTheDialogOpen() {
        DialogSystemInput.tapOutsideBelow(OK)
        compose.waitForIdle()

        compose.onNodeWithText(MESSAGE).assertIsDisplayed()
        assertEquals(0, okClicks)
    }

    @Test
    fun okClosesTheDialogOnce() {
        compose.onNodeWithText(OK).performClick()

        compose.onNodeWithText(MESSAGE).assertDoesNotExist()
        assertEquals(1, okClicks)
    }

    private companion object {
        const val MESSAGE = "Your session has expired. Please sign in again."
        const val OK = "OK"
    }
}

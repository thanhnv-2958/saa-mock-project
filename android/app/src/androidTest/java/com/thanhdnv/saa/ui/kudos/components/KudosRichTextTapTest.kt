package com.thanhdnv.saa.ui.kudos.components

import android.content.ActivityNotFoundException
import android.os.SystemClock
import android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.ui.theme.SaaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** F007 phase 07 (FR-354, FR-355, FR-610, SC-017): who gets a tap on a link in a Kudos message, and how formatted lines lay out. */
@RunWith(AndroidJUnit4::class)
class KudosRichTextTapTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    // The A22 locks itself (PIN, 30 s timeout) and its settings stay untouched: the window shows over the lock screen, screen kept on.
    @Before
    fun showOverTheLockScreen() {
        compose.runOnUiThread {
            compose.activity.run { setShowWhenLocked(true); setTurnScreenOn(true); window.addFlags(FLAG_KEEP_SCREEN_ON) }
        }
        repeat(100) { if (compose.activityRule.scenario.state == Lifecycle.State.RESUMED) return else SystemClock.sleep(100) }
    }

    private val opened = mutableListOf<String>()
    private val details = mutableListOf<String>()
    private var failOpen: Throwable? = null

    private val uriHandler = object : UriHandler {
        override fun openUri(uri: String) {
            failOpen?.let { throw it }
            opened += uri
        }
    }

    private fun show(content: String, expanded: Boolean) = compose.setContent {
        SaaTheme {
            CompositionLocalProvider(LocalUriHandler provides uriHandler) {
                val card = PreviewCard.copy(content = content)
                if (expanded) KudosCardContent(card, onHashtagTap = {}, expanded = true)
                else KudosCard(card, {}, {}, {}, {}, onOpenDetail = { details += it })
            }
        }
    }

    @Test
    fun tapOnALinkOfACompactCardOpensTheDetailNotTheBrowser() {
        show("[trang](https://a.vn)", expanded = false)

        compose.onNodeWithText("trang").performClick()

        assertEquals(listOf(PreviewCard.id), details)
        assertTrue(opened.isEmpty())
    }

    @Test
    fun tapOnALinkOfTheDetailMessageOpensTheBrowser() {
        show("[trang](https://a.vn)", expanded = true)

        compose.onNodeWithText("trang").performClick()

        assertEquals(listOf("https://a.vn"), opened)
    }

    @Test
    fun noBrowserOrABadAddressDoesNotCrashTheDetail() {
        show("[trang](https://a.vn)", expanded = true)

        failOpen = ActivityNotFoundException()
        compose.onNodeWithText("trang").performClick()
        failOpen = IllegalArgumentException("bad")
        compose.onNodeWithText("trang").performClick()

        compose.onNodeWithText("trang").assertExists()
        assertTrue(opened.isEmpty())
    }

    @Test
    fun aTapOnAMentionDoesNothing() {
        show("cảm ơn @[Nguyễn An](11111111-2222-3333-4444-555555555555)", expanded = true)

        compose.onNode(hasText("@Nguyễn An", substring = true)).performClick()

        assertTrue(opened.isEmpty())
    }
}

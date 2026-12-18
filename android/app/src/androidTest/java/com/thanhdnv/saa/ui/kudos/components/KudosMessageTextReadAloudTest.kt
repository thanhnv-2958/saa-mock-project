package com.thanhdnv.saa.ui.kudos.components

import android.os.SystemClock
import android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.ui.theme.SaaTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** F007 phase 08: TalkBack reads a formatted Kudos message one line per drawn line, on a compact card and on the detail. */
@RunWith(AndroidJUnit4::class)
class KudosMessageTextReadAloudTest {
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

    @Test
    fun listItemsAndQuoteLinesAreReadOnTheirOwnLines() {
        compose.setContent {
            SaaTheme {
                Column {
                    KudosMessageText("1. một\n2. [hai](https://a.vn)", linksClickable = true, maxLines = Int.MAX_VALUE)
                    KudosMessageText("> trích\nthường", linksClickable = false, maxLines = 3)
                    KudosMessageText("Dòng một\nDòng hai", linksClickable = false, maxLines = 3)
                }
            }
        }

        compose.onNode(hasText("1. một\n2. hai")).assertExists()
        compose.onNode(hasText("trích\nthường")).assertExists()
        compose.onNode(hasText("Dòng một\nDòng hai")).assertExists() // plain text: read as drawn
    }
}

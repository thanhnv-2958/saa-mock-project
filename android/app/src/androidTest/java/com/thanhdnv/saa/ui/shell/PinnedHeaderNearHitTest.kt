package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.ui.home.components.PinnedHeaderScreen
import com.thanhdnv.saa.ui.theme.SaaTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A small header icon keeps its 48 touch area while the page is scrolled under the header (F003 FR-217): a tap in the
 * 8 around a 32 icon is the icon's, not the page's behind it.
 */
@RunWith(AndroidJUnit4::class)
class PinnedHeaderNearHitTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var scroll: ScrollState
    private var iconClicks = 0
    private var pageClicks = 0

    @Test
    fun aTapJustOutsideA32IconInsideItsTouchAreaHitsTheIconNotThePageUnderTheHeader() {
        compose.setContent {
            SaaTheme {
                scroll = rememberScrollState()
                PinnedHeaderScreen(
                    scrollState = scroll,
                    isRefreshing = false,
                    onRefresh = {},
                    header = {
                        Box(Modifier.fillMaxWidth().height(160.dp)) {
                            Box(Modifier.align(Alignment.Center).size(32.dp).testTag(ICON).clickable { iconClicks++ })
                        }
                    },
                    background = {},
                ) {
                    Box(Modifier.fillMaxWidth().height(3_000.dp).clickable { pageClicks++ })
                }
            }
        }
        compose.runOnUiThread { runBlocking { scroll.scrollTo(600) } }
        compose.waitForIdle()
        assertTrue("the page did not scroll", scroll.value > 0)

        // 16 is the icon's half width: 22 from its centre is 6 outside it, 2 inside the 48 touch area.
        compose.onNodeWithTag(ICON).performTouchInput { click(Offset(centerX + 22.dp.toPx(), centerY)) }

        compose.runOnIdle {
            assertEquals("icon taps", 1, iconClicks)
            assertEquals("page taps behind the header", 0, pageClicks)
        }
    }

    private companion object {
        const val ICON = "header-icon"
    }
}

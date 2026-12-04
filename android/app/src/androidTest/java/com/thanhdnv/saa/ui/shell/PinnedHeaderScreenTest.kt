package com.thanhdnv.saa.ui.shell

import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.ui.home.components.PinnedHeaderScreen
import com.thanhdnv.saa.ui.home.components.StatusBarScrim
import com.thanhdnv.saa.ui.theme.SaaTheme
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The header pinned above a scrolling page (F003 FR-217, Home and Awards): it never moves, the page starts right under
 * it, a semi-transparent backdrop appears behind it only once the page scrolled (continuous with the status-bar scrim),
 * and the pull-to-refresh indicator comes out below it. White page art makes the backdrop visible in pixels.
 */
@RunWith(AndroidJUnit4::class)
class PinnedHeaderScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var scroll: ScrollState
    private var statusBarPx = 0
    private var pageClicks = 0

    private fun launch(isRefreshing: Boolean = false) {
        compose.runOnUiThread { compose.activity.enableEdgeToEdge() } // as MainActivity: the page runs under the status bar
        compose.setContent { page(isRefreshing) }
    }

    @Composable
    private fun page(isRefreshing: Boolean) {
        statusBarPx = WindowInsets.statusBars.getTop(LocalDensity.current)
        SaaTheme {
            scroll = rememberScrollState()
            Box {
                PinnedHeaderScreen(
                    scrollState = scroll,
                    isRefreshing = isRefreshing,
                    onRefresh = {},
                    header = { Box(Modifier.fillMaxWidth().height(HEADER_HEIGHT).testTag(HEADER)) },
                    background = { Box(Modifier.fillMaxWidth().height(4_000.dp).background(Color.White)) },
                ) {
                    Box(Modifier.fillMaxWidth().height(200.dp).background(Color.White).testTag(FIRST_BLOCK))
                    Box(Modifier.fillMaxWidth().height(3_000.dp).background(Color.White).clickable { pageClicks++ })
                }
                StatusBarScrim() // drawn over the page as the shell does
            }
        }
    }

    private fun bounds(tag: String): DpRect = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    private fun scrollTo(px: Int) {
        compose.runOnUiThread { runBlocking { scroll.scrollTo(px) } }
        compose.waitForIdle()
    }

    /** Red channel (0..1) of the window pixel in the middle of the header's area, at row [y] (given its height) from its top. */
    private fun headerRed(y: (heightPx: Int) -> Int): Float {
        val pixels = compose.onNodeWithTag(HEADER).captureToImage().toPixelMap()
        return pixels[pixels.width / 2, y(pixels.height)].red
    }

    @Test
    fun theHeaderStaysPutWhileThePageScrollsUnderIt() {
        launch()
        val atTop = bounds(HEADER)

        scrollTo(600)

        assertTrue("the page did not scroll", scroll.value > 0)
        assertEquals(atTop, bounds(HEADER))
        assertTrue("the page did not go under the header", bounds(FIRST_BLOCK).top < atTop.bottom)
    }

    @Test
    fun atTheTopThePageStartsRightBelowTheHeader() {
        launch()

        assertClose(bounds(HEADER).bottom, bounds(FIRST_BLOCK).top)
    }

    @Test
    fun theBackdropAppearsOnlyOnceThePageScrolledAndHasNoSeamWithTheStatusBarScrim() {
        launch()
        assertEquals("backdrop at the top of the page", 1f, headerRed { it - 4 }, 0.02f)

        scrollTo(600)

        val belowStatusBar = headerRed { it - 4 }
        assertTrue("no backdrop after scrolling: red $belowStatusBar", belowStatusBar < 0.5f)
        assumeTrue("no status-bar band to compare", statusBarPx > 4)
        assertEquals("seam at the status-bar edge", headerRed { statusBarPx - 3 }, headerRed { statusBarPx + 3 }, 0.02f)
    }

    @Test
    fun aTapOnTheHeaderNeverReachesThePageScrolledUnderIt() {
        launch()
        scrollTo(600)

        compose.onNodeWithTag(HEADER).performTouchInput {
            click(center) // the page is under it here
            click(Offset(centerX, height + 20.dp.toPx())) // and here, below the header
        }

        compose.runOnIdle { assertEquals("only the tap below the header reaches the page", 1, pageClicks) }
    }

    @Test
    fun theRefreshIndicatorComesOutBelowTheHeader() {
        launch(isRefreshing = true)
        val spinner = SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo.Indeterminate)
        compose.waitUntil(5_000) { compose.onAllNodes(spinner).fetchSemanticsNodes().isNotEmpty() }

        val top = compose.onNode(spinner).getUnclippedBoundsInRoot().top
        val headerBottom = bounds(HEADER).bottom
        assertTrue("indicator top $top above the header bottom $headerBottom", top >= headerBottom)
    }

    private fun assertClose(expected: Dp, actual: Dp) =
        assertTrue("expected $expected, was $actual", abs((expected - actual).value) < 1f)

    private companion object {
        const val HEADER = "pinned-header"
        const val FIRST_BLOCK = "first-block"
        val HEADER_HEIGHT = 160.dp
    }
}

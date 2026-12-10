package com.thanhdnv.saa.ui.kudos

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * V6, gestures inside the scrolling Kudos page (F005 A6, A9, A10): at 1x a drag over the Spotlight board scrolls the page
 * (the board pans only when zoomed), a horizontal swipe on the Highlight carousel turns its page, a pinch zooms the board
 * and a double tap brings it back to 1x.
 */
@RunWith(AndroidJUnit4::class)
class KudosRouteGestureTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val route = KudosRouteTestHost(compose)

    private val pageScroll = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
    private val carousel = SemanticsMatcher.keyIsDefined(SemanticsProperties.HorizontalScrollAxisRange)

    private fun board() = compose.onNode(hasContentDescription(route.text(R.string.a11y_kudos_spotlight_board, 5)))

    /** The ALL KUDOS title brought up from below: the board, just above it, is then fully on screen. */
    private fun scrollBoardIntoView() {
        compose.onNode(pageScroll).performScrollToNode(hasText(route.text(R.string.kudos_title_all)))
        compose.waitForIdle()
    }

    private fun boardImage(): Bitmap = board().captureToImage().asAndroidBitmap()

    @Test
    fun aVerticalDragOverTheSpotlightBoardAt1xScrollsThePage() {
        route.launch()
        scrollBoardIntoView()
        val before = route.scroll.value

        board().performTouchInput { swipeUp() }
        compose.waitForIdle()

        assertTrue("the page did not scroll (${route.scroll.value} <= $before)", route.scroll.value > before)
    }

    @Test
    fun aHorizontalSwipeOnTheCarouselTurnsTheHighlightPage() {
        route.launch()

        // Across the centred card: the chevrons drawn over the pager's edges keep their own 48 touch boxes.
        compose.onNode(carousel).performTouchInput { swipeLeft(startX = centerX + width / 4f, endX = centerX - width / 4f) }

        route.waitForText("2/5")
        compose.waitUntil(TIMEOUT_MS) { route.viewModel.state.value.highlightPage == 1 }
        assertEquals(0, route.scroll.value) // the swipe did not move the page
    }

    @Test
    fun aPinchZoomsTheBoardAndADoubleTapBringsItBackTo1x() {
        route.launch()
        scrollBoardIntoView()
        val atOneX = boardImage()

        board().performTouchInput {
            val spread = Offset(width / 3f, 0f)
            pinch(center - Offset(20f, 0f), center - spread, center + Offset(20f, 0f), center + spread)
        }
        compose.waitForIdle()
        assertFalse("the pinch did not zoom the board", atOneX.sameAs(boardImage()))

        board().performTouchInput { doubleClick() }
        compose.waitForIdle()
        assertTrue("the double tap did not bring the board back to 1x", atOneX.sameAs(boardImage()))
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}

package com.thanhdnv.saa.ui.kudos

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.thanhdnv.saa.R
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.language.ProvideAppLocale
import com.thanhdnv.saa.ui.kudos.components.KudoDetailActions
import com.thanhdnv.saa.ui.kudos.components.KudoDetailCardUi
import com.thanhdnv.saa.ui.kudos.components.KudoDetailScreen
import com.thanhdnv.saa.ui.kudos.components.KudoDetailScreenUi
import com.thanhdnv.saa.ui.kudos.components.KudoImageUi
import com.thanhdnv.saa.ui.kudos.components.KudosBlockUi
import com.thanhdnv.saa.ui.kudos.components.KudosCardUi
import com.thanhdnv.saa.ui.kudos.components.KudosHashtagUi
import com.thanhdnv.saa.ui.kudos.components.KudosHeartUi
import com.thanhdnv.saa.ui.kudos.components.KudosPersonUi
import com.thanhdnv.saa.ui.shell.DialogSystemInput
import com.thanhdnv.saa.ui.theme.SaaTheme
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The full-screen image viewer of the Kudo detail (F005 A25, FR-283, FR-284, BR-017; D042), in its own Dialog window, which
 * the shell tests' root never sees: a tile opens it on that image, a swipe moves to the next, and the close button, a tap
 * outside the image and system Back each close it with the detail left where it was; an image that drew nothing (the
 * slot here never draws: the grey tile of a failed load) still opens it.
 */
@RunWith(AndroidJUnit4::class)
class KudoDetailImageViewerTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var scroll: ScrollState

    private fun person(name: String) = KudosPersonUi("", name, "CECV10", 0, null)

    /** A card taller than the screen (so the detail scrolls) with [images] images, none of which ever draws. */
    private fun launch(images: Int = 5) {
        val card = KudosCardUi(
            id = "kudos-1",
            sender = person("Người gửi"),
            receiver = person("Người nhận"),
            time = "08:30 - 12/09/2026",
            title = null,
            content = List(40) { "Dòng thứ ${it + 1} của lời cảm ơn." }.joinToString("\n"),
            hashtags = listOf(KudosHashtagUi("hashtag-1", "Dedicated")),
            heart = KudosHeartUi(count = 3, hearted = false, pending = false, enabled = true),
        )
        val ui = KudoDetailScreenUi(
            content = KudosBlockUi.Content(KudoDetailCardUi(card, List(images) { KudoImageUi("kudos-1/${it + 1}.jpg") })),
            isRefreshing = false,
        )
        compose.setContent {
            ProvideAppLocale(AppLanguage.VN) {
                SaaTheme {
                    scroll = rememberScrollState()
                    KudoDetailScreen(
                        ui = ui,
                        scrollState = scroll,
                        actions = KudoDetailActions({}, {}, {}, {}, {}),
                        imageContent = { _, _, _ -> },
                    )
                }
            }
        }
    }

    /** The page's spoken label in VN, the language the host composes in (the device's own may differ). */
    private fun viewerPage(n: Int, of: Int = 5): String {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val configuration = Configuration(context.resources.configuration)
            .apply { setLocale(Locale.forLanguageTag(AppLanguage.VN.localeTag)) }
        return context.createConfigurationContext(configuration).getString(R.string.a11y_kudo_image_viewer, n, of)
    }

    private val viewer = hasTestTag("kudoImageViewer")

    private fun openTile(position: Int) {
        compose.onNode(hasTestTag("kudoDetailImage:$position")).performScrollTo().performClick()
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(viewer).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun assertClosedAt(scrolled: Int) {
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(viewer).fetchSemanticsNodes().isEmpty() }
        compose.onNode(hasTestTag("kudoDetailCard")).assertExists()
        assertEquals("closing the viewer moved the detail", scrolled, scroll.value)
    }

    @Test
    fun aTileOpensTheViewerOnThatImageAndASwipeShowsTheNext() {
        launch()

        openTile(3)

        compose.onNode(hasContentDescription(viewerPage(3))).assertExists()
        compose.onNode(hasContentDescription(viewerPage(4))).assertDoesNotExist()
        compose.onNode(viewer).performTouchInput { swipeLeft() }
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodes(hasContentDescription(viewerPage(4))).fetchSemanticsNodes().isNotEmpty() }
        compose.onNode(hasContentDescription(viewerPage(3))).assertDoesNotExist()
    }

    @Test
    fun theCloseButtonATapOutsideTheImageAndSystemBackEachCloseItAndTheDetailStaysWhereItWas() {
        val closers = listOf<Pair<String, () -> Unit>>(
            "close button" to { compose.onNode(hasTestTag("kudoImageViewerClose")).performClick() },
            "tap outside" to { compose.onNode(viewer).performTouchInput { click(Offset(centerX, height * 0.08f)) } },
            "system Back" to { DialogSystemInput.pressBack() },
        )
        launch()
        compose.onNode(hasTestTag("kudoDetailImage:2")).performScrollTo()
        val scrolled = scroll.value
        assertTrue("the detail did not scroll", scrolled > 0)

        for ((closer, close) in closers) {
            openTile(2)
            compose.onNode(hasContentDescription(viewerPage(2))).assertExists()

            close()

            assertClosedAt(scrolled)
            compose.onNode(hasTestTag("kudoDetailImage:2")).assertExists()
            assertEquals("$closer: a tile of the detail did not stay", scrolled, scroll.value)
        }
    }

    @Test
    fun aTapOnTheImageItselfKeepsTheViewerOpen() {
        launch(images = 2)
        openTile(1)

        compose.onNode(hasContentDescription(viewerPage(1, of = 2))).performTouchInput { click(center) }

        compose.waitForIdle()
        compose.onNode(viewer).assertExists()
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}

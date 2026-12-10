package com.thanhdnv.saa.e2e.support

import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.platform.app.InstrumentationRegistry
import com.thanhdnv.saa.R
import java.util.Locale

/**
 * The Kudos tab as a user reaches it: the bottom tab, Home's FAB "S", the page's hashtag menu (a popup root), the
 * Highlight pager, the hearts, the stats card and the first card's "Copy Link". Copy comes from the app's resources in
 * the language [SaaScreens] expects. Taps go to nodes brought on screen first: a node below the fold has no bounds.
 */
class KudosScreenDriver(private val compose: ComposeTestRule, private val screens: SaaScreens) {

    fun tapKudosTab() {
        compose.onNode(screens.bottomTab(screens.text(R.string.tab_kudos)), useUnmergedTree = true).performClick()
    }

    fun tapHomeTab() {
        compose.onNode(screens.bottomTab(HOME_TAB), useUnmergedTree = true).performClick()
    }

    /** Home's FAB "S": the Kudos half of the pill. */
    fun tapFabKudos() {
        compose.onNode(hasContentDescription(screens.text(R.string.a11y_home_fab_kudos)) and hasClickAction()).performClick()
    }

    fun awaitBanner(): Boolean = screens.awaitText(screens.text(R.string.kudos_banner_title))

    fun tapNextHighlightPage() {
        compose.onNode(hasContentDescription(screens.text(R.string.a11y_kudos_next_page)) and hasClickAction()).performClick()
    }

    /** The filter field that reads [placeholder] and shows [shown] (its spoken text, as the app builds it). */
    fun isFilterShowing(@StringRes placeholder: Int, shown: String): Boolean = inActivity(filterField(placeholder, shown))

    fun awaitFilter(@StringRes placeholder: Int, shown: String): Boolean =
        pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { isFilterShowing(placeholder, shown) }

    /** Opens the filter that shows [shown] and picks [option] from its popup menu, a user's two taps. */
    fun chooseFilter(@StringRes placeholder: Int, shown: String, option: String) {
        compose.onNode(filterField(placeholder, shown)).performClick()
        compose.onNode(hasText(option) and hasClickAction() and hasAnyAncestor(isPopup())).performClick()
    }

    /**
     * Every card on the page shows [tag]: each card has one "Copy Link" and one hashtag line, so the two counts must
     * match and be above zero. Unmerged, so a card's text and its button are counted apart; the filter field itself
     * shows the same tag and is left out (it is inside a field whose description reads "Đang chọn").
     */
    fun everyCardShows(tag: String): Boolean {
        val copyLinks = compose.onAllNodes(copyLinkButton(), useUnmergedTree = true).fetchSemanticsNodes().size
        val tagged = compose.onAllNodes(
            hasText(tag, substring = true) and !hasAnyAncestor(hasContentDescription(FILTER_SELECTED, substring = true)),
            useUnmergedTree = true,
        ).fetchSemanticsNodes().size
        return copyLinks > 0 && copyLinks == tagged
    }

    /** Heart on the first node with [description]: its state is read from the card, so the tap lands on that card. */
    fun tapHeart(description: String) {
        compose.onAllNodes(hasContentDescription(description) and hasClickAction()).onFirst().performScrollTo().performClick()
    }

    /** A heart the user may not change (their own Kudos): a real touch, which must do nothing. */
    fun tapDisabledHeart(description: String) {
        compose.onAllNodes(hasContentDescription(description)).onFirst().performScrollTo().performTouchInput { click() }
    }

    fun awaitHeart(description: String): Boolean = pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { isShown(description) }

    fun isHeartShown(description: String): Boolean = isShown(description)

    /** A heart's spoken text in VN: the plural count, then the state. Built from the same resources as the app. */
    fun heartDescription(count: Int, @StringRes state: Int): String =
        "${plural(R.plurals.kudos_heart_count, count)}. ${localized().getString(state)}"

    fun plural(@PluralsRes id: Int, count: Int): String = localized().getQuantityString(id, count, count)

    /** The first "Copy Link" on the page, brought on screen and tapped. */
    fun tapFirstCopyLink() {
        compose.onAllNodes(copyLinkButton(), useUnmergedTree = true).onFirst().performScrollTo().performClick()
    }

    /** The "x2" badge sits on the same row as "Số tim bạn nhận được:", to its right. */
    fun awaitDoubleBadgeBesideHearts(): Boolean = pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) {
        runCatching {
            val label = boundsOf(hasText(screens.text(R.string.kudos_stat_hearts)))
            val badge = boundsOf(hasContentDescription(screens.text(R.string.kudos_double_badge)))
            badge.left > label.left && badge.top < label.bottom && label.top < badge.bottom
        }.getOrDefault(false)
    }

    private fun boundsOf(matcher: SemanticsMatcher): Rect {
        compose.onNode(matcher, useUnmergedTree = true).performScrollTo()
        return compose.onNode(matcher, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    }

    private fun filterField(@StringRes placeholder: Int, shown: String): SemanticsMatcher =
        hasContentDescription(screens.text(R.string.a11y_kudos_filter, screens.language, screens.text(placeholder), shown)) and
            hasClickAction()

    private fun copyLinkButton(): SemanticsMatcher =
        hasContentDescription(screens.text(R.string.a11y_kudos_copy_link, screens.language, ""), substring = true) and hasClickAction()

    private fun isShown(description: String): Boolean = inActivity(hasContentDescription(description))

    private fun inActivity(matcher: SemanticsMatcher): Boolean =
        compose.onAllNodes(matcher and !hasAnyAncestor(isPopup())).fetchSemanticsNodes().isNotEmpty()

    private fun localized(): Resources {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val configuration = Configuration(context.resources.configuration)
            .apply { setLocale(Locale.forLanguageTag(screens.language.localeTag)) }
        return context.createConfigurationContext(configuration).resources
    }

    companion object {
        /** The Home tab's brand label, the same in every language (as the harness's TAB_HOME). */
        const val HOME_TAB = "SAA 2025"

        /** Part of a filter field's spoken text when an option is chosen (a11y_kudos_filter, VN). */
        private const val FILTER_SELECTED = "Đang chọn"
    }
}

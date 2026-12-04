package com.thanhdnv.saa.e2e.support

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.swipeDown
import com.thanhdnv.saa.R
import com.thanhdnv.saa.language.AppLanguage
import java.util.Locale

/**
 * The app's screens read through Compose semantics, in process: the activity root and each dialog root are told apart
 * by [isDialog], so "Profile under the dialog" is checkable even where the dialog card covers it. Copy comes from the
 * app's own resources in the language under test; only the brand labels are literals.
 *
 * Compose test only sees screens whose activity is RESUMED: while the account picker is up (it pauses the app) every
 * check here answers false, so callers poll across the picker; [CoveredLoginScreen] reads the Login underneath it.
 */
class SaaScreens(private val compose: ComposeTestRule, private val context: Context) {
    /** The language the copy is expected in when a check names none. */
    var language: AppLanguage = AppLanguage.VN

    fun text(@StringRes id: Int, language: AppLanguage = this.language, vararg args: Any): String {
        val configuration = Configuration(context.resources.configuration)
            .apply { setLocale(Locale.forLanguageTag(language.localeTag)) }
        return context.createConfigurationContext(configuration).getString(id, *args)
    }

    // Login (SCR001)

    fun isLoginShown(language: AppLanguage = this.language): Boolean =
        inActivity(hasText(text(R.string.login_description, language))) && inActivity(loginButton)

    fun awaitLogin(language: AppLanguage = this.language): Boolean =
        pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { isLoginShown(language) }

    fun tapLogin() {
        compose.onNode(loginButton).performClick()
    }

    fun isSpinnerShown(): Boolean = inActivity(hasContentDescription(text(R.string.a11y_login_in_progress)))

    fun isNetworkErrorShown(): Boolean = inActivity(hasText(text(R.string.login_error_network)))

    fun isGenericErrorShown(): Boolean = inActivity(hasText(text(R.string.login_error_generic)))

    /** Opens the language dropdown and picks [target], as a user does; later checks expect [target]'s copy. */
    fun selectLanguage(target: AppLanguage) {
        val current = language
        val selector = text(R.string.a11y_language_selector, current, languageName(current, current))
        compose.onNode(hasContentDescription(selector) and hasClickAction()).performClick()
        compose.onNode(hasContentDescription(languageName(target, current)) and hasClickAction()).performClick()
        language = target
    }

    // Home (SCR002): the signed-in shell opens here; the awards title is the marker only Home carries.

    fun isHomeShown(language: AppLanguage = this.language): Boolean =
        inActivity(hasText(text(R.string.home_awards_title, language)))

    fun awaitHome(language: AppLanguage = this.language): Boolean =
        pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { isHomeShown(language) }

    /** Any copy on the activity root (not a dialog), exact or as a substring. */
    fun isTextShown(text: String, substring: Boolean = false): Boolean =
        inActivity(hasText(text, substring = substring))

    fun awaitText(text: String, substring: Boolean = false): Boolean =
        pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { isTextShown(text, substring) }

    /** A DAYS tile with a number, not the blank "--" the countdown shows before the event data arrives. */
    fun isCountdownShown(): Boolean = inActivity(SemanticsMatcher("countdown DAYS tile holds a number") { node ->
        node.config.getOrNull(SemanticsProperties.ContentDescription)
            ?.any { COUNTDOWN_DAYS.matches(it) } == true
    })

    fun isHomeLoadingShown(): Boolean = inActivity(hasContentDescription(text(R.string.a11y_home_loading)))

    /** The load-error popup over Home (SCR002 E05). */
    fun isLoadErrorShown(language: AppLanguage = this.language): Boolean =
        inDialog(hasText(text(R.string.home_load_error_message, language)))

    fun awaitLoadErrorShown(language: AppLanguage = this.language): Boolean =
        pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { isLoadErrorShown(language) }

    /** Scrolls the awards row to card [index] with the row's own scroll action (the row is Home's only lazy list). */
    fun scrollAwardsTo(index: Int) {
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(index)
    }

    /** A pull from the top of Home, far past the refresh threshold. */
    fun pullHomeDown() {
        compose.onRoot().performTouchInput { swipeDown(startY = height * 0.2f, endY = height * 0.9f, durationMillis = 800) }
    }

    /** A drag up over the middle of Home, moving the vertical scroll down. */
    fun scrollHomeDown() {
        compose.onRoot().performTouchInput { swipeUp(startY = height * 0.75f, endY = height * 0.3f, durationMillis = 400) }
    }

    /** Vertical scroll position of Home's page (0 at the top); null when no vertical scroll container is composed. */
    fun homeScrollPosition(): Float? = compose.onAllNodes(
        SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange),
    ).fetchSemanticsNodes(atLeastOneRootRequired = false)
        .firstOrNull()
        ?.config?.getOrNull(SemanticsProperties.VerticalScrollAxisRange)?.value?.invoke()

    // Bottom tabs and Profile (SCR003). The tab label is a brand literal, the same in every language.

    fun tapProfileTab() {
        // Unmerged: the tab's Role sits on a node whose label is a child, which the merged tree hides.
        compose.onNode(bottomTab(text(R.string.tab_profile)), useUnmergedTree = true).performClick()
    }

    /** Exact email on the Profile tab; the description says `<account>` so no failure message ever prints it. */
    fun isProfileEmailInActivityRoot(account: String): Boolean = inActivity(homeEmail(account))

    fun isProfileLogoutInActivityRoot(language: AppLanguage = this.language): Boolean =
        inActivity(profileLogoutButton(language))

    fun isProfileShown(account: String, language: AppLanguage = this.language): Boolean =
        isProfileEmailInActivityRoot(account) && isProfileLogoutInActivityRoot(language)

    fun awaitProfile(account: String, language: AppLanguage = this.language): Boolean =
        pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { isProfileShown(account, language) }

    /** Names of the known screens on top right now, for a failure message: never account text. */
    fun describeScreen(): String = listOf(
        "session-expired dialog" to isExpiredDialogShown(),
        "logout dialog" to isLogoutConfirmShown(),
        "load-error popup" to isLoadErrorShown(),
        "Login" to isLoginShown(),
    ).filter { it.second }.joinToString { it.first }.ifEmpty { "none of the known screens" }

    fun tapLogout(language: AppLanguage = this.language) {
        compose.onNode(profileLogoutButton(language)).performClick()
    }

    // Logout confirmation (SCR002 E03)

    fun isLogoutConfirmShown(language: AppLanguage = this.language): Boolean =
        inDialog(hasText(text(R.string.logout_confirm_message, language)))

    fun awaitLogoutConfirm(language: AppLanguage = this.language): Boolean =
        pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { isLogoutConfirmShown(language) }

    fun tapLogoutConfirm(language: AppLanguage = this.language) {
        compose.onNode(dialogButton(R.string.logout_confirm_ok, language)).performClick()
    }

    fun tapLogoutCancel(language: AppLanguage = this.language) {
        compose.onNode(dialogButton(R.string.logout_confirm_cancel, language)).performClick()
    }

    // Session expired (SCR002 E04)

    fun isExpiredDialogShown(language: AppLanguage = this.language): Boolean =
        inDialog(hasText(text(R.string.session_expired_message, language)))

    fun awaitExpiredDialog(language: AppLanguage = this.language): Boolean =
        pollUntil(E2EConfig.DIALOG_AFTER_FOREGROUND_TIMEOUT_MS) { isExpiredDialogShown(language) }

    fun tapExpiredOk(language: AppLanguage = this.language) {
        compose.onNode(dialogButton(R.string.session_expired_ok, language)).performClick()
    }

    private val loginButton = hasText(LOGIN_LABEL) and hasClickAction()

    internal fun bottomTab(label: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab) and hasAnyDescendant(hasText(label))

    private fun profileLogoutButton(language: AppLanguage) =
        hasText(text(R.string.home_logout, language)) and hasClickAction() and !hasAnyAncestor(isDialog())

    private fun dialogButton(@StringRes id: Int, language: AppLanguage) =
        hasText(text(id, language)) and hasClickAction() and hasAnyAncestor(isDialog())

    private fun homeEmail(account: String) = SemanticsMatcher("Profile email == <account>") { node ->
        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == account } == true
    }

    private fun languageName(of: AppLanguage, spokenIn: AppLanguage): String = text(
        when (of) {
            AppLanguage.VN -> R.string.a11y_language_option_vn
            AppLanguage.EN -> R.string.a11y_language_option_en
            AppLanguage.JA -> R.string.a11y_language_option_ja
        },
        spokenIn,
    )

    private fun inActivity(matcher: SemanticsMatcher): Boolean = count(matcher and !hasAnyAncestor(isDialog())) > 0

    private fun inDialog(matcher: SemanticsMatcher): Boolean = count(matcher and hasAnyAncestor(isDialog())) > 0

    private fun count(matcher: SemanticsMatcher): Int =
        compose.onAllNodes(matcher).fetchSemanticsNodes(atLeastOneRootRequired = false).size

    companion object {
        /** Fixed brand label, identical in every language (clarifications). */
        const val LOGIN_LABEL = "LOGIN With Google"

        private val COUNTDOWN_DAYS = Regex("""\d+ DAYS""")
    }
}

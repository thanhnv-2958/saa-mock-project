package com.thanhdnv.saa.e2e.support

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick
import com.thanhdnv.saa.R
import com.thanhdnv.saa.language.AppLanguage
import java.util.Locale

/**
 * The app's screens read through Compose semantics, in process: the activity root and each dialog root are told apart
 * by [isDialog], so "Home under the dialog" is checkable even where the dialog card covers it. Copy comes from the
 * app's own resources in the language under test; only the brand label is a literal.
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

    // Home (SCR002)

    fun isHomeEmailInActivityRoot(account: String): Boolean = inActivity(homeEmail(account))

    fun isHomeLogoutInActivityRoot(language: AppLanguage = this.language): Boolean =
        inActivity(homeLogoutButton(language))

    fun isHomeShown(account: String, language: AppLanguage = this.language): Boolean =
        isHomeEmailInActivityRoot(account) && isHomeLogoutInActivityRoot(language)

    fun awaitHome(account: String, language: AppLanguage = this.language): Boolean =
        pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { isHomeShown(account, language) }

    fun tapLogout(language: AppLanguage = this.language) {
        compose.onNode(homeLogoutButton(language)).performClick()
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

    private fun homeLogoutButton(language: AppLanguage) =
        hasText(text(R.string.home_logout, language)) and hasClickAction() and !hasAnyAncestor(isDialog())

    private fun dialogButton(@StringRes id: Int, language: AppLanguage) =
        hasText(text(id, language)) and hasClickAction() and hasAnyAncestor(isDialog())

    /** Exact email; the description says `<account>` so no failure message ever prints it. */
    private fun homeEmail(account: String) = SemanticsMatcher("Home email == <account>") { node ->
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
    }
}

package com.thanhdnv.saa.language

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.thanhdnv.saa.R
import org.junit.Rule
import org.junit.Test

/** Proves the in-Compose locale override reaches plain text, dialogs and a11y labels, and re-renders on change. */
class ProvideAppLocaleTest {
    @get:Rule
    val compose = createComposeRule()

    private var language by mutableStateOf(AppLanguage.JA)

    private fun setContent() = compose.setContent {
        ProvideAppLocale(language) {
            val logoLabel = stringResource(R.string.a11y_app_logo)
            Box(Modifier.semantics { contentDescription = logoLabel }) {
                Text(stringResource(R.string.login_description))
            }
            AlertDialog(
                onDismissRequest = {},
                confirmButton = { Text(stringResource(R.string.session_expired_ok)) },
                text = { Text(stringResource(R.string.session_expired_message)) },
            )
        }
    }

    @Test
    fun jaOverridesTextDialogAndContentDescriptionThenSwitchesToEn() {
        setContent()

        compose.onNodeWithText("SAA 2025 であなたの旅を始めましょう。\nログインして探索しましょう！").assertExists()
        compose.onNodeWithText("セッションの有効期限が切れました。もう一度ログインしてください。").assertExists()
        compose.onNodeWithContentDescription("Sun* Annual Awards のロゴ").assertExists()

        compose.runOnIdle { language = AppLanguage.EN }

        compose.onNodeWithText("Start your journey with SAA 2025.\nLog in to explore!").assertExists()
        compose.onNodeWithText("Your session has expired. Please sign in again.").assertExists()
        compose.onNodeWithContentDescription("Sun* Annual Awards logo").assertExists()
    }

    @Test
    fun vnIsTheDefaultResourceSet() {
        language = AppLanguage.VN
        setContent()

        compose.onNodeWithText("Bắt đầu hành trình của bạn cùng SAA 2025.\nĐăng nhập để khám phá!").assertExists()
        compose.onNodeWithText("Phiên đăng nhập của bạn đã hết hạn. Vui lòng đăng nhập lại.").assertExists()
    }
}

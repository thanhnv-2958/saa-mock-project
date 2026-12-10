package com.thanhdnv.saa.ui.kudos

import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.thanhdnv.saa.R
import com.thanhdnv.saa.language.AppLanguage
import com.thanhdnv.saa.language.ProvideAppLocale
import org.junit.Rule
import org.junit.Test

/**
 * V5: proves `pluralStringResource` follows the in-app language set by [ProvideAppLocale] (not the device locale),
 * picks one/other per locale (EN has both, VN/JA only "other"), and re-renders when the language changes.
 */
class KudosPluralsLocaleTest {
    @get:Rule
    val compose = createComposeRule()

    private var language by mutableStateOf(AppLanguage.EN)
    private var count by mutableStateOf(1)

    private fun setContent() = compose.setContent {
        ProvideAppLocale(language) {
            Text(pluralStringResource(R.plurals.kudos_spotlight_total, count, count))
            Text(pluralStringResource(R.plurals.kudos_heart_count, count, count))
        }
    }

    @Test
    fun enPicksOneVersusOtherForBothKeys() {
        setContent()
        compose.onNodeWithText("1 KUDO").assertExists()
        compose.onNodeWithText("1 heart").assertExists()

        compose.runOnIdle { count = 2 }
        compose.onNodeWithText("2 KUDOS").assertExists()
        compose.onNodeWithText("2 hearts").assertExists()
    }

    @Test
    fun vnAndJaUseOtherForEveryCount() {
        language = AppLanguage.VN
        setContent()
        compose.onNodeWithText("1 KUDOS").assertExists()
        compose.onNodeWithText("1 tim").assertExists()

        compose.runOnIdle { language = AppLanguage.JA }
        compose.onNodeWithText("1 KUDOS").assertExists()
        compose.onNodeWithText("ハート 1 件").assertExists()
    }

    @Test
    fun switchingLanguageRecomposesPluralText() {
        setContent()
        compose.onNodeWithText("1 heart").assertExists()

        compose.runOnIdle { language = AppLanguage.VN }
        compose.onNodeWithText("1 tim").assertExists()
    }
}

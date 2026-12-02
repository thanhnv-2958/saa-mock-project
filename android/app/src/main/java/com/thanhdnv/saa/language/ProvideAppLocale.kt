package com.thanhdnv.saa.language

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import java.util.Locale

/**
 * Renders [content] in [language] without recreating the Activity: overrides the locale Compose resolves
 * resources with. Dialogs and popups inherit it. The provided [LocalContext] is NOT an Activity, and
 * `LocalActivity` is not available inside this either: by default it is looked up through [LocalContext], so it
 * resolves to null here. The host must provide `LocalActivity` outside (above) this call, as MainActivity does;
 * code that needs the Activity (e.g. Credential Manager) relies on that.
 */
@Composable
fun ProvideAppLocale(language: AppLanguage, content: @Composable () -> Unit) {
    val baseContext = LocalContext.current
    val baseConfiguration = LocalConfiguration.current

    val configuration = remember(baseConfiguration, language) {
        Configuration(baseConfiguration).apply { setLocale(Locale.forLanguageTag(language.localeTag)) }
    }
    val localizedContext = remember(baseContext, configuration) {
        baseContext.createConfigurationContext(configuration)
    }

    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalConfiguration provides configuration,
        LocalResources provides localizedContext.resources,
        content = content,
    )
}

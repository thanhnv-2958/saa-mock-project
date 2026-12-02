package com.thanhdnv.saa.ui.login

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.thanhdnv.saa.R
import com.thanhdnv.saa.language.AppLanguage

/** Flag shown next to the language code. EN/JA are temporary standard vectors until the designer supplies assets. */
@DrawableRes
internal fun AppLanguage.flagRes(): Int = when (this) {
    AppLanguage.VN -> R.drawable.ic_flag_vn
    AppLanguage.EN -> R.drawable.ic_flag_gb
    AppLanguage.JA -> R.drawable.ic_flag_jp
}

/** Spoken name of the language, following the currently selected UI language. */
@Composable
internal fun AppLanguage.accessibleName(): String = stringResource(
    when (this) {
        AppLanguage.VN -> R.string.a11y_language_option_vn
        AppLanguage.EN -> R.string.a11y_language_option_en
        AppLanguage.JA -> R.string.a11y_language_option_ja
    },
)

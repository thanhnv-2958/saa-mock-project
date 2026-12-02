package com.thanhdnv.saa.ui.login

import com.thanhdnv.saa.language.AppLanguage

/** Everything the stateless [LoginScreen] needs to render. [errorText] is already localized by the caller. */
data class LoginUiState(
    val language: AppLanguage,
    val isLoading: Boolean,
    val errorText: String?,
)

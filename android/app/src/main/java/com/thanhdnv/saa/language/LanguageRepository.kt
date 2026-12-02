package com.thanhdnv.saa.language

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Source of truth for the display language, stored on the device only. */
interface LanguageRepository {
    /** Current language; a missing, corrupt or unknown stored value yields [AppLanguage.VN]. */
    val language: Flow<AppLanguage>

    /** Persists [language]. Throws [IOException] when the write fails; callers decide how to degrade. */
    suspend fun setLanguage(language: AppLanguage)
}

class DataStoreLanguageRepository(private val dataStore: DataStore<Preferences>) : LanguageRepository {

    override val language: Flow<AppLanguage> = dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { AppLanguage.fromLocaleTag(it[LANGUAGE_KEY]) }
        .distinctUntilChanged()

    override suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[LANGUAGE_KEY] = language.localeTag }
    }

    private companion object {
        val LANGUAGE_KEY = stringPreferencesKey("app_language")
    }
}

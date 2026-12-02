package com.thanhdnv.saa.language

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.thanhdnv.saa.SaaApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Holds the selected language. The in-memory state is authoritative for the session: a failed write never
 * reverts it. Writes go through one queue so rapid selections persist in call order (last one wins).
 */
class LanguageViewModel(private val repository: LanguageRepository) : ViewModel() {
    private val _language = MutableStateFlow<AppLanguage?>(null)

    /** Null until the stored language has loaded; the UI must not draw localized content before that. */
    val language: StateFlow<AppLanguage?> = _language.asStateFlow()

    private val pendingWrites = Channel<AppLanguage>(Channel.UNLIMITED)

    init {
        viewModelScope.launch {
            val stored = try {
                repository.language.first()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Could not read stored language, using default", e)
                AppLanguage.VN
            }
            _language.update { it ?: stored } // keep a selection made before the load finished
        }
        viewModelScope.launch {
            for (selected in pendingWrites) {
                try {
                    repository.setLanguage(selected)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Could not persist language $selected; keeping it for this session", e)
                }
            }
        }
    }

    fun onLanguageSelected(language: AppLanguage) {
        if (_language.value == language) return
        _language.value = language
        pendingWrites.trySend(language)
    }

    companion object {
        private const val TAG = "LanguageViewModel"

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as SaaApplication
                LanguageViewModel(app.container.languageRepository)
            }
        }
    }
}

package com.thanhdnv.saa.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import com.thanhdnv.saa.BuildConfig
import com.thanhdnv.saa.auth.AndroidConnectivityChecker
import com.thanhdnv.saa.auth.AuthRepository
import com.thanhdnv.saa.auth.ConnectivityChecker
import com.thanhdnv.saa.auth.CredentialManagerGoogleIdTokenProvider
import com.thanhdnv.saa.auth.DeferredDeleteSessionManager
import com.thanhdnv.saa.auth.EncryptedSessionManager
import com.thanhdnv.saa.auth.GoogleIdTokenProvider
import com.thanhdnv.saa.auth.KeystoreSessionCipher
import com.thanhdnv.saa.auth.SharedPreferencesSessionBlobStore
import com.thanhdnv.saa.auth.SupabaseAuthRepository
import com.thanhdnv.saa.auth.SupabaseClientFactory
import com.thanhdnv.saa.awards.AwardRepository
import com.thanhdnv.saa.awards.SupabaseAwardRepository
import com.thanhdnv.saa.event.EventRepository
import com.thanhdnv.saa.event.SupabaseEventRepository
import com.thanhdnv.saa.kudos.KudosHeartRepository
import com.thanhdnv.saa.kudos.KudosRepository
import com.thanhdnv.saa.kudos.SupabaseKudosHeartRepository
import com.thanhdnv.saa.kudos.SupabaseKudosRepository
import com.thanhdnv.saa.language.DataStoreLanguageRepository
import com.thanhdnv.saa.language.LanguageRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Manual dependency container, created once by `SaaApplication`. Later phases add their dependencies here. */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val languageRepository: LanguageRepository by lazy {
        DataStoreLanguageRepository(appContext.settingsDataStore)
    }

    /** Lives as long as the process; hosts app-wide state such as the auth session flow. */
    private val applicationScope: CoroutineScope by lazy { CoroutineScope(SupervisorJob() + Dispatchers.Default) }

    /** Encrypted at rest (Keystore AES-GCM); only the app, never the SDK alone, may delete the stored session. */
    private val sessionManager: DeferredDeleteSessionManager by lazy {
        DeferredDeleteSessionManager(
            EncryptedSessionManager(KeystoreSessionCipher(), SharedPreferencesSessionBlobStore(appContext)),
        )
    }

    private val supabaseClient: SupabaseClient by lazy {
        SupabaseClientFactory.create(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_PUBLISHABLE_KEY, sessionManager)
    }

    val googleIdTokenProvider: GoogleIdTokenProvider by lazy {
        CredentialManagerGoogleIdTokenProvider(appContext, BuildConfig.GOOGLE_WEB_CLIENT_ID)
    }

    val connectivityChecker: ConnectivityChecker by lazy { AndroidConnectivityChecker(appContext) }

    val authRepository: AuthRepository by lazy {
        SupabaseAuthRepository(supabaseClient.auth, sessionManager, googleIdTokenProvider, applicationScope)
    }

    val eventRepository: EventRepository by lazy { SupabaseEventRepository(supabaseClient.postgrest) }

    val awardRepository: AwardRepository by lazy { SupabaseAwardRepository(supabaseClient.postgrest) }

    val kudosRepository: KudosRepository by lazy { SupabaseKudosRepository(supabaseClient.postgrest) }

    /** The app's only write path (own `kudos_hearts` rows), on the same signed-in client as every read. */
    val kudosHeartRepository: KudosHeartRepository by lazy { SupabaseKudosHeartRepository(supabaseClient.postgrest) }
}

/** App-wide settings store; must be a single top-level instance per file. A corrupt file resets to defaults. */
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

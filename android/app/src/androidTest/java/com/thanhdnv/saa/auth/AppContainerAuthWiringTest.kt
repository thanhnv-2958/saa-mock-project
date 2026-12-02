package com.thanhdnv.saa.auth

import androidx.activity.ComponentActivity
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.thanhdnv.saa.SaaApplication
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The production wiring on a device (real supabase-kt with lifecycle callbacks, OkHttp, Keystore storage): the SDK must
 * be installed with the app's encrypted session storage. A session written by that storage (as sign-in leaves it) is
 * what the started app reports; an SDK left on its default (plaintext) storage would find nothing and say signed out.
 * With lifecycle callbacks the SDK loads only once the app is started, hence the launched activity: a plain one, so no
 * Home and no server call.
 */
@RunWith(AndroidJUnit4::class)
class AppContainerAuthWiringTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as SaaApplication

    @After
    fun removeStoredSession() = SharedPreferencesSessionBlobStore(app).remove()

    @Test
    fun productionStack_loadsTheSessionTheEncryptedStorageHolds() = runBlocking<Unit> {
        EncryptedSessionManager(KeystoreSessionCipher(), SharedPreferencesSessionBlobStore(app)).saveSession(session)

        ActivityScenario.launch(ComponentActivity::class.java).use {
            val repository = app.container.authRepository
            withTimeout(10.seconds) { repository.sessionState.first { it == AuthSessionState.SignedIn(EMAIL) } }
        }
    }

    private companion object {
        const val EMAIL = "sunner@sun-asterisk.com"

        val session = UserSession(
            accessToken = "wiring-access-token",
            refreshToken = "wiring-refresh-token",
            expiresIn = 3600,
            tokenType = "bearer",
            user = UserInfo(aud = "authenticated", id = "user-1", email = EMAIL),
        )
    }
}

package com.thanhdnv.saa.e2e.support

import android.app.Activity
import android.content.Intent
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.test.uiautomator.UiDevice
import com.thanhdnv.saa.SaaApplication
import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.language.AppLanguage
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertTrue
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

/**
 * The real app, driven the way a user drives it: launcher intent, Home key, Back, taps. In-app UI goes through
 * [screens] (Compose, in process); the account picker, keys and shell commands go through UI Automator.
 *
 * As a rule it cleans up after every test: closes a picker left open, brings the network back, ends any session
 * (unless a journey step hands it to the next step), and on failure saves a screenshot and a window dump
 * ([E2EFailureArtifacts]), which the script pulls into build/.
 */
class SaaAppDriver : TestRule {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val app = instrumentation.targetContext.applicationContext as SaaApplication
    internal val compose = createEmptyComposeRule()

    val device: UiDevice = UiDevice.getInstance(instrumentation)
    val screens = SaaScreens(compose, app)
    val awards = AwardsScreenDriver(compose, screens)
    val coveredLogin = CoveredLoginScreen(compose, screens)
    val picker = GoogleAccountPickerDriver(device)
    val goTrue = GoTrueTestClient(app)

    private var sessionHandedOver = false
    private var airplaneModeEnabled = false

    override fun apply(base: Statement, description: Description): Statement {
        val withCompose = compose.apply(base, description)
        return object : Statement() {
            override fun evaluate() {
                val failure = runCatching { withCompose.evaluate() }.exceptionOrNull()
                val cleanupFailure = runCatching { cleanUp(description, failed = failure != null) }.exceptionOrNull()
                if (failure != null) {
                    cleanupFailure?.let(failure::addSuppressed)
                    throw failure
                }
                cleanupFailure?.let { throw it }
            }
        }
    }

    /** A fresh activity in a new task, so this test's Compose rule sees it from its first frame. */
    fun launch() {
        screens.language = storedLanguage()
        startLauncherIntent(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    }

    /** Every test that signs in starts here; the script guarantees a signed-out app, this checks it. */
    fun launchSignedOut() {
        launch()
        assertTrue("Login not shown at start (signed in already?)", screens.awaitLogin())
    }

    /** Like the launcher icon while the app is in the background: brings the existing task back. */
    fun foreground() {
        startLauncherIntent(Intent.FLAG_ACTIVITY_NEW_TASK)
        check(pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { isInFront() }) { "The app did not come to the front" }
    }

    /** Home key; returns once the activity is stopped. No Compose query may run until [foreground]. */
    fun background() {
        device.pressHome()
        check(pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { !isInFront() && activitiesIn(Stage.STOPPED).isNotEmpty() }) {
            "The app did not go to the background"
        }
    }

    fun pressBack() {
        device.pressBack()
    }

    /** True once no activity of the app is resumed: Back or Home took the user out of it. */
    fun awaitLeft(): Boolean = pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { !isInFront() }

    /** Login -> picker -> the account (-> consent, first time only) -> the signed-in shell on Home. */
    fun signIn(account: String) {
        screens.tapLogin()
        assertTrue("picker not opened", picker.awaitOpen())
        picker.chooseAccount(account)
        // Diagnostics are built only after the wait: a string argument would be evaluated before it.
        if (!awaitHomeAfterAccountTap()) {
            val screen = screens.describeScreen()
            throw AssertionError("Home not shown after sign-in; picker open=${picker.isOpen()}; on screen: $screen")
        }
    }

    fun awaitHomeAfterAccountTap(): Boolean =
        pollUntil(E2EConfig.HOME_AFTER_ACCOUNT_TAP_TIMEOUT_MS) {
            picker.acceptConsentIfShown()
            screens.isHomeShown()
        }

    /** Home -> the Profile tab, as a user taps it: returns once Profile shows the signed-in [account]. */
    fun openProfile(account: String) {
        screens.tapProfileTab()
        check(screens.awaitProfile(account)) { "Profile not shown; on screen: ${screens.describeScreen()}" }
    }

    /** Back from Profile lands on Home, the tab the shell opens on, with Home's copy back on screen. */
    fun backFromProfileToHome() {
        pressBack()
        check(screens.awaitHome()) { "Home not shown after Back from Profile" }
    }

    /** The app's own pre-check (validated internet on the active network), the one the Login button uses. */
    fun isOnline(): Boolean = app.container.connectivityChecker.isOnline()

    fun enableAirplaneMode() {
        airplaneModeEnabled = true
        device.executeShellCommand("cmd connectivity airplane-mode enable")
    }

    fun restoreNetwork() {
        device.executeShellCommand("cmd connectivity airplane-mode disable")
        airplaneModeEnabled = false
        check(pollUntil(E2EConfig.NETWORK_TIMEOUT_MS) { isOnline() }) { "The device did not come back online" }
    }

    fun storedLanguage(): AppLanguage = runBlocking { app.container.languageRepository.language.first() }

    suspend fun saveLanguage(language: AppLanguage) = app.container.languageRepository.setLanguage(language)

    /**
     * Scratch files for a journey, kept across its process deaths. In the app's no_backup dir, which the app never
     * reads: the instrumentation runs under the app's uid, which cannot create the test APK's own data dir.
     */
    val journeyFilesDir: File get() = app.noBackupFilesDir

    /** A journey step ends here on purpose: its session survives the process death for the next step. */
    fun handOverSession() {
        sessionHandedOver = true
    }

    private fun startLauncherIntent(flags: Int) {
        val intent = checkNotNull(app.packageManager.getLaunchIntentForPackage(app.packageName)).addFlags(flags)
        app.startActivity(intent)
    }

    private fun isInFront(): Boolean = activitiesIn(Stage.RESUMED).isNotEmpty()

    private fun activitiesIn(stage: Stage): List<Activity> {
        var activities = emptyList<Activity>()
        instrumentation.runOnMainSync {
            activities = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(stage).toList()
        }
        return activities
    }

    private fun cleanUp(description: Description, failed: Boolean) {
        if (failed) saveFailureArtifacts("${description.testClass.simpleName}-${description.methodName}")
        if (picker.isOpen()) {
            picker.cancel()
            picker.awaitClosed()
        }
        if (airplaneModeEnabled) restoreNetwork()
        if (failed || !sessionHandedOver) {
            endSession()
            // A handed-over step keeps its activity: the host kills the process, as a user's phone would.
            instrumentation.runOnMainSync { LIVE_STAGES.flatMap(::activitiesInStageOnMain).forEach(Activity::finish) }
        }
    }

    /**
     * Signed out at the end of every test (Q2), whatever state the test left: expired dialog, Home, or Login. The
     * server session is ended too, even when the app's own sign-out did not get there (a failed test), so no run
     * leaves a session behind in auth.sessions.
     */
    private fun endSession() = runBlocking {
        val repository = app.container.authRepository
        val leftover = runCatching { goTrue.storedSession()?.accessToken }.getOrNull()
        val state = withTimeoutOrNull(E2EConfig.SCREEN_TIMEOUT_MS) {
            repository.sessionState.first { it != AuthSessionState.Loading }
        }
        when (state) {
            is AuthSessionState.Rejected -> repository.acknowledgeSessionRejection()
            is AuthSessionState.SignedIn -> repository.signOut()
            else -> Unit
        }
        leftover?.let(goTrue::endSessionOnServer)
    }

    private fun activitiesInStageOnMain(stage: Stage): Collection<Activity> =
        ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(stage)

    private fun saveFailureArtifacts(name: String) = E2EFailureArtifacts.save(instrumentation, device, name)

    private companion object {
        val LIVE_STAGES = listOf(Stage.CREATED, Stage.STARTED, Stage.RESUMED, Stage.PAUSED, Stage.STOPPED, Stage.RESTARTED)
    }
}

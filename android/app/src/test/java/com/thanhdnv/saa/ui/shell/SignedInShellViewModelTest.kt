package com.thanhdnv.saa.ui.shell

import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.ui.home.FakeSessionAuthRepository
import com.thanhdnv.saa.ui.navigation.AppRootViewModel
import com.thanhdnv.saa.ui.navigation.RootUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SignedInShellViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeSessionAuthRepository(AuthSessionState.SignedIn(EMAIL))
    private lateinit var viewModel: SignedInShellViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        viewModel = SignedInShellViewModel(repository)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `logout click asks for confirmation without signing out`() = runTest(dispatcher) {
        viewModel.onLogoutClick()
        advanceUntilIdle()

        assertEquals(SignedInShellUiState(showLogoutConfirm = true), viewModel.uiState.value)
        assertEquals(0, repository.signOutCalls)
    }

    @Test
    fun `cancel closes the confirmation and keeps the session`() = runTest(dispatcher) {
        viewModel.onLogoutClick()
        viewModel.onLogoutCancel()
        advanceUntilIdle()

        assertEquals(SignedInShellUiState(), viewModel.uiState.value)
        assertEquals(0, repository.signOutCalls)
        assertEquals(AuthSessionState.SignedIn(EMAIL), repository.sessionState.value)
    }

    @Test
    fun `confirm signs out exactly once even when tapped twice`() = runTest(dispatcher) {
        val inFlight = CompletableDeferred<Unit>().also { repository.inFlight = it }
        viewModel.onLogoutClick()

        viewModel.onLogoutConfirm()
        viewModel.onLogoutConfirm()
        advanceUntilIdle()

        assertEquals(SignedInShellUiState(isLoggingOut = true), viewModel.uiState.value)
        viewModel.onLogoutConfirm()
        viewModel.onLogoutClick() // the Logout button is ignored while signing out
        inFlight.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, repository.signOutCalls)
        assertEquals(AuthSessionState.SignedOut, repository.sessionState.value)
        // Clean for the next session: this ViewModel outlives the shell (Activity scope).
        assertEquals(SignedInShellUiState(), viewModel.uiState.value)
    }

    @Test
    fun `a failure while signing out does not crash and the shell is usable again`() = runTest(dispatcher) {
        repository.signOutFailure = IllegalStateException("storage unavailable")
        viewModel.onLogoutClick()

        viewModel.onLogoutConfirm()
        advanceUntilIdle()

        assertEquals(1, repository.signOutCalls)
        assertEquals(SignedInShellUiState(), viewModel.uiState.value) // isLoggingOut is back to false
        assertEquals(AuthSessionState.SignedIn(EMAIL), repository.sessionState.value)

        repository.signOutFailure = null
        viewModel.onLogoutConfirm() // the user can try again
        advanceUntilIdle()
        assertEquals(AuthSessionState.SignedOut, repository.sessionState.value)
    }

    @Test
    fun `OK on the expired dialog acknowledges once and drops a pending logout confirmation`() = runTest(dispatcher) {
        repository.sessionState.value = AuthSessionState.Rejected(EMAIL)
        val inFlight = CompletableDeferred<Unit>().also { repository.inFlight = it }
        viewModel.onLogoutClick()

        viewModel.onSessionExpiredOk()
        viewModel.onSessionExpiredOk()
        advanceUntilIdle()
        viewModel.onSessionExpiredOk()
        inFlight.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, repository.acknowledgeCalls)
        assertEquals(0, repository.signOutCalls)
        assertEquals(AuthSessionState.SignedOut, repository.sessionState.value)
        assertEquals(SignedInShellUiState(), viewModel.uiState.value)
    }

    @Test
    fun `every foreground validates the session`() = runTest(dispatcher) {
        repeat(3) {
            viewModel.onStarted()
            advanceUntilIdle()
        }

        assertEquals(3, repository.validateCalls)
    }

    @Test
    fun `offline foreground stays in the shell silently`() = runTest(dispatcher) {
        val root = AppRootViewModel(repository)
        repository.validationOutcome = null // offline: the repository swallows the network error

        viewModel.onStarted()
        advanceUntilIdle()

        assertEquals(1, repository.validateCalls)
        assertEquals(RootUiState.SignedIn(EMAIL, showSessionExpired = false), root.uiState.value)
        assertEquals(SignedInShellUiState(), viewModel.uiState.value)
    }

    @Test
    fun `foreground that finds the session rejected raises the expired dialog over the shell`() = runTest(dispatcher) {
        val root = AppRootViewModel(repository)
        repository.validationOutcome = AuthSessionState.Rejected(EMAIL)

        viewModel.onStarted()
        advanceUntilIdle()

        assertEquals(RootUiState.SignedIn(EMAIL, showSessionExpired = true), root.uiState.value)
        assertEquals(0, repository.acknowledgeCalls) // nothing is cleared until the user taps OK
    }

    private companion object {
        const val EMAIL = "sunner@sun-asterisk.com"
    }
}

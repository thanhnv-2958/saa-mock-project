package com.thanhdnv.saa.ui.shell

import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.ui.home.FakeSessionAuthRepository
import com.thanhdnv.saa.ui.navigation.AppRootViewModel
import com.thanhdnv.saa.ui.navigation.RootUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/** Selected tab of the signed-in shell (F001 SM-002, DEC-008..010): in memory only, Home on every session entry and exit. */
@OptIn(ExperimentalCoroutinesApi::class)
class SignedInShellTabStateTest {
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

    private val selectedTab get() = viewModel.uiState.value.selectedTab

    @Test
    fun `the shell starts on home`() = runTest(dispatcher) {
        advanceUntilIdle()

        assertEquals(SelectedTab.Home, selectedTab)
    }

    @Test
    fun `profile tab opens profile and the home tab returns to home`() = runTest(dispatcher) {
        viewModel.onTabSelected(SelectedTab.Profile)
        advanceUntilIdle()
        assertEquals(SelectedTab.Profile, selectedTab)

        viewModel.onTabSelected(SelectedTab.Home)
        advanceUntilIdle()
        assertEquals(SelectedTab.Home, selectedTab)
    }

    @Test
    fun `the awards tab opens awards and the home tab returns to home`() = runTest(dispatcher) {
        viewModel.onTabSelected(SelectedTab.Awards)
        advanceUntilIdle()
        assertEquals(SelectedTab.Awards, selectedTab)

        viewModel.onTabSelected(SelectedTab.Home)
        advanceUntilIdle()
        assertEquals(SelectedTab.Home, selectedTab)
    }

    @Test
    fun `the kudos tab opens kudos, selecting it again changes nothing, and the home tab returns to home`() =
        runTest(dispatcher) {
            viewModel.onTabSelected(SelectedTab.Kudos)
            advanceUntilIdle()
            assertEquals(SelectedTab.Kudos, selectedTab)
            val onKudos = viewModel.uiState.value

            viewModel.onTabSelected(SelectedTab.Kudos)
            advanceUntilIdle()
            assertEquals(onKudos, viewModel.uiState.value)

            viewModel.onTabSelected(SelectedTab.Home)
            advanceUntilIdle()
            assertEquals(SelectedTab.Home, selectedTab)
        }

    @Test
    fun `back from profile, awards or kudos returns to home`() = runTest(dispatcher) {
        for (tab in listOf(SelectedTab.Profile, SelectedTab.Awards, SelectedTab.Kudos)) {
            viewModel.onTabSelected(tab)

            viewModel.onBack()
            advanceUntilIdle()

            assertEquals("Back from $tab", SelectedTab.Home, selectedTab)
        }
    }

    @Test
    fun `the selected tab survives a re-collect, as after a rotation`() = runTest(dispatcher) {
        viewModel.onTabSelected(SelectedTab.Profile)
        advanceUntilIdle()

        assertEquals(SelectedTab.Profile, viewModel.uiState.first().selectedTab)
        assertEquals(SelectedTab.Profile, selectedTab)
    }

    @Test
    fun `a new sign-in after the session ended starts on home`() = runTest(dispatcher) {
        for (tab in listOf(SelectedTab.Profile, SelectedTab.Awards, SelectedTab.Kudos)) {
            viewModel.onTabSelected(tab)
            advanceUntilIdle()

            repository.sessionState.value = AuthSessionState.SignedOut
            advanceUntilIdle()
            assertEquals("Signed out from $tab", SelectedTab.Home, selectedTab) // ready before the shell shows again
            repository.sessionState.value = AuthSessionState.SignedIn(EMAIL)
            advanceUntilIdle()

            assertEquals("Signed in after $tab", SelectedTab.Home, selectedTab)
        }
    }

    @Test
    fun `a rejected session keeps the current tab under the expired dialog`() = runTest(dispatcher) {
        val root = AppRootViewModel(repository)
        viewModel.onTabSelected(SelectedTab.Kudos)
        advanceUntilIdle()

        // A data load got 401 (or the foreground check ran) and the server confirmed the rejection.
        repository.validationOutcome = AuthSessionState.Rejected(EMAIL)
        repository.validateSession()
        advanceUntilIdle()

        assertEquals(RootUiState.SignedIn(EMAIL, showSessionExpired = true), root.uiState.value)
        assertEquals(SelectedTab.Kudos, selectedTab)
        assertEquals(0, repository.acknowledgeCalls) // nothing is cleared until the user taps OK
    }

    @Test
    fun `switching tabs never checks the session, while each foreground checks it once`() = runTest(dispatcher) {
        viewModel.onTabSelected(SelectedTab.Profile)
        viewModel.onTabSelected(SelectedTab.Home)
        viewModel.onTabSelected(SelectedTab.Awards)
        viewModel.onTabSelected(SelectedTab.Kudos)
        viewModel.onBack()
        viewModel.onTabSelected(SelectedTab.Profile)
        advanceUntilIdle()
        assertEquals(0, repository.validateCalls)

        viewModel.onStarted()
        advanceUntilIdle()

        assertEquals(1, repository.validateCalls)
        assertEquals(SelectedTab.Profile, selectedTab) // still valid (or offline): stays on Profile
    }

    @Test
    fun `logout from profile stays on profile until the session ends, then resets to home`() = runTest(dispatcher) {
        val inFlight = CompletableDeferred<Unit>().also { repository.inFlight = it }
        viewModel.onTabSelected(SelectedTab.Profile)
        viewModel.onLogoutClick()

        viewModel.onLogoutConfirm()
        advanceUntilIdle()
        // No flash of Home while the server sign-out is still running.
        assertEquals(
            SignedInShellUiState(selectedTab = SelectedTab.Profile, isLoggingOut = true),
            viewModel.uiState.value,
        )

        inFlight.complete(Unit)
        advanceUntilIdle()

        assertEquals(AuthSessionState.SignedOut, repository.sessionState.value)
        assertEquals(SignedInShellUiState(), viewModel.uiState.value)
    }

    private companion object {
        const val EMAIL = "sunner@sun-asterisk.com"
    }
}

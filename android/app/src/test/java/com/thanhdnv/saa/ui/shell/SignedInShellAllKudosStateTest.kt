package com.thanhdnv.saa.ui.shell

import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.ui.home.FakeSessionAuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The All Kudos sub-screen flag of the signed-in shell (F001 FR-103/FR-104, F005 A22, DEC-005): the tab stays Kudos
 * while it is open; Back, re-tapping Kudos and any other tab close it; the session ending resets it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SignedInShellAllKudosStateTest {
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
    private val allKudosOpen get() = viewModel.uiState.value.allKudosOpen

    private fun openFromKudosTab() {
        viewModel.onTabSelected(SelectedTab.Kudos)
        viewModel.onOpenAllKudos()
    }

    @Test
    fun `all kudos is closed by default`() = runTest(dispatcher) {
        advanceUntilIdle()

        assertFalse(allKudosOpen)
    }

    @Test
    fun `opening from the kudos tab keeps the kudos tab selected`() = runTest(dispatcher) {
        openFromKudosTab()
        advanceUntilIdle()

        assertTrue(allKudosOpen)
        assertEquals(SelectedTab.Kudos, selectedTab)
    }

    @Test
    fun `opening from another tab still lands on kudos with all kudos open`() = runTest(dispatcher) {
        viewModel.onTabSelected(SelectedTab.Awards)

        viewModel.onOpenAllKudos()
        advanceUntilIdle()

        assertTrue(allKudosOpen)
        assertEquals(SelectedTab.Kudos, selectedTab)
    }

    @Test
    fun `back closes all kudos and stays on kudos, a second back goes home`() = runTest(dispatcher) {
        openFromKudosTab()

        viewModel.onBack()
        advanceUntilIdle()
        assertFalse(allKudosOpen)
        assertEquals(SelectedTab.Kudos, selectedTab)

        viewModel.onBack()
        advanceUntilIdle()
        assertFalse(allKudosOpen)
        assertEquals(SelectedTab.Home, selectedTab)
    }

    @Test
    fun `selecting the kudos tab again closes all kudos`() = runTest(dispatcher) {
        openFromKudosTab()

        viewModel.onTabSelected(SelectedTab.Kudos)
        advanceUntilIdle()

        assertFalse(allKudosOpen)
        assertEquals(SelectedTab.Kudos, selectedTab)
    }

    @Test
    fun `another tab leaves all kudos closed, and the kudos tab afterwards shows the tab`() = runTest(dispatcher) {
        openFromKudosTab()

        viewModel.onTabSelected(SelectedTab.Awards)
        advanceUntilIdle()
        assertFalse(allKudosOpen)
        assertEquals(SelectedTab.Awards, selectedTab)

        viewModel.onTabSelected(SelectedTab.Kudos)
        advanceUntilIdle()
        assertFalse(allKudosOpen)
        assertEquals(SelectedTab.Kudos, selectedTab)
    }

    @Test
    fun `signing out resets all kudos and the tab`() = runTest(dispatcher) {
        openFromKudosTab()
        advanceUntilIdle()

        repository.sessionState.value = AuthSessionState.SignedOut
        advanceUntilIdle()
        assertFalse(allKudosOpen)
        assertEquals(SelectedTab.Home, selectedTab)

        repository.sessionState.value = AuthSessionState.SignedIn(EMAIL)
        advanceUntilIdle()
        assertFalse(allKudosOpen)
        assertEquals(SelectedTab.Home, selectedTab)
    }

    @Test
    fun `confirming the expired dialog resets all kudos and the tab`() = runTest(dispatcher) {
        openFromKudosTab()
        repository.validationOutcome = AuthSessionState.Rejected(EMAIL)
        repository.validateSession()
        advanceUntilIdle()
        assertTrue(allKudosOpen) // the dialog shows over All Kudos

        viewModel.onSessionExpiredOk()
        advanceUntilIdle()

        assertEquals(AuthSessionState.SignedOut, repository.sessionState.value)
        assertFalse(allKudosOpen)
        assertEquals(SelectedTab.Home, selectedTab)
    }

    private companion object {
        const val EMAIL = "sunner@sun-asterisk.com"
    }
}

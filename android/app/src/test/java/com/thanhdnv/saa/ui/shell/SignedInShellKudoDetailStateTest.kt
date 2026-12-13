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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The Kudo detail sub-screen flag of the signed-in shell (F001 FR-105/FR-106, F005 A27, DEC-007): the tab stays Kudos
 * while it is open; the opener (the tab or All Kudos) is kept underneath, so Back unwinds detail > All Kudos > tab >
 * Home; any tab selection clears both sub-screens; the session ending resets it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SignedInShellKudoDetailStateTest {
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
    private val detailId get() = viewModel.uiState.value.kudoDetailId

    private fun openDetailFromAllKudos() {
        viewModel.onTabSelected(SelectedTab.Kudos)
        viewModel.onOpenAllKudos()
        viewModel.onOpenKudoDetail(ID)
    }

    @Test
    fun `no detail is open by default`() = runTest(dispatcher) {
        advanceUntilIdle()

        assertNull(detailId)
    }

    @Test
    fun `opening from the kudos tab shows the detail over the kudos tab, and back returns to the tab`() =
        runTest(dispatcher) {
            viewModel.onTabSelected(SelectedTab.Kudos)

            viewModel.onOpenKudoDetail(ID)
            advanceUntilIdle()
            assertEquals(ID, detailId)
            assertEquals(SelectedTab.Kudos, selectedTab)
            assertFalse(allKudosOpen)

            viewModel.onBack()
            advanceUntilIdle()
            assertNull(detailId)
            assertFalse(allKudosOpen)
            assertEquals(SelectedTab.Kudos, selectedTab)
        }

    @Test
    fun `opening from all kudos keeps it open underneath, and back unwinds detail then all kudos then home`() =
        runTest(dispatcher) {
            openDetailFromAllKudos()
            advanceUntilIdle()
            assertEquals(ID, detailId)
            assertTrue(allKudosOpen)

            viewModel.onBack()
            advanceUntilIdle()
            assertNull(detailId)
            assertTrue(allKudosOpen)
            assertEquals(SelectedTab.Kudos, selectedTab)

            viewModel.onBack()
            advanceUntilIdle()
            assertFalse(allKudosOpen)
            assertEquals(SelectedTab.Kudos, selectedTab)

            viewModel.onBack()
            advanceUntilIdle()
            assertEquals(SelectedTab.Home, selectedTab)
        }

    @Test
    fun `selecting the kudos tab again with a detail over all kudos shows the tab`() = runTest(dispatcher) {
        openDetailFromAllKudos()

        viewModel.onTabSelected(SelectedTab.Kudos)
        advanceUntilIdle()

        assertNull(detailId)
        assertFalse(allKudosOpen)
        assertEquals(SelectedTab.Kudos, selectedTab)
    }

    @Test
    fun `another tab with a detail open leaves both, and kudos afterwards shows the tab`() = runTest(dispatcher) {
        openDetailFromAllKudos()

        viewModel.onTabSelected(SelectedTab.Awards)
        advanceUntilIdle()
        assertNull(detailId)
        assertFalse(allKudosOpen)
        assertEquals(SelectedTab.Awards, selectedTab)

        viewModel.onTabSelected(SelectedTab.Kudos)
        advanceUntilIdle()
        assertNull(detailId)
        assertFalse(allKudosOpen)
        assertEquals(SelectedTab.Kudos, selectedTab)
    }

    @Test
    fun `opening from another tab still lands on kudos with the detail open`() = runTest(dispatcher) {
        viewModel.onTabSelected(SelectedTab.Awards)

        viewModel.onOpenKudoDetail(ID)
        advanceUntilIdle()

        assertEquals(ID, detailId)
        assertEquals(SelectedTab.Kudos, selectedTab)
    }

    @Test
    fun `signing out resets the detail, all kudos and the tab`() = runTest(dispatcher) {
        openDetailFromAllKudos()
        advanceUntilIdle()

        repository.sessionState.value = AuthSessionState.SignedOut
        advanceUntilIdle()
        assertNull(detailId)
        assertFalse(allKudosOpen)
        assertEquals(SelectedTab.Home, selectedTab)

        repository.sessionState.value = AuthSessionState.SignedIn(EMAIL)
        advanceUntilIdle()
        assertNull(detailId)
        assertEquals(SelectedTab.Home, selectedTab)
    }

    @Test
    fun `confirming the expired dialog resets the detail`() = runTest(dispatcher) {
        openDetailFromAllKudos()
        repository.validationOutcome = AuthSessionState.Rejected(EMAIL)
        repository.validateSession()
        advanceUntilIdle()
        assertEquals(ID, detailId) // the dialog shows over the detail

        viewModel.onSessionExpiredOk()
        advanceUntilIdle()

        assertEquals(AuthSessionState.SignedOut, repository.sessionState.value)
        assertNull(detailId)
        assertFalse(allKudosOpen)
        assertEquals(SelectedTab.Home, selectedTab)
    }

    private companion object {
        const val EMAIL = "sunner@sun-asterisk.com"
        const val ID = "kudos-1"
    }
}

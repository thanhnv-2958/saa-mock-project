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
 * The Write Kudo and Community Standards flags of the signed-in shell (F001, F007 A1, FR-117, FR-118, SC-011): the tab
 * stays Kudos while either is open; Back unwinds standards > Write Kudo > Kudos tab > Home (and, with Write Kudo
 * closed, detail > All Kudos as before); any tab selection, closing after a send and the session ending clear both.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SignedInShellWriteKudoStateTest {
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

    private val state get() = viewModel.uiState.value

    private fun openWriteKudo() {
        viewModel.onTabSelected(SelectedTab.Kudos)
        viewModel.onOpenWriteKudo()
    }

    @Test
    fun `nothing is open by default`() = runTest(dispatcher) {
        advanceUntilIdle()

        assertFalse(state.writeKudoOpen)
        assertFalse(state.communityStandardsOpen)
    }

    @Test
    fun `opening write kudo selects the kudos tab and shows the form`() = runTest(dispatcher) {
        viewModel.onOpenWriteKudo()

        assertEquals(SelectedTab.Kudos, state.selectedTab)
        assertTrue(state.writeKudoOpen)
        assertFalse(state.communityStandardsOpen)
    }

    @Test
    fun `community standards opens over write kudo and back returns to the form`() = runTest(dispatcher) {
        openWriteKudo()

        viewModel.onOpenCommunityStandards()
        assertTrue(state.communityStandardsOpen)
        assertTrue(state.writeKudoOpen)

        viewModel.onBack()
        assertFalse(state.communityStandardsOpen)
        assertTrue(state.writeKudoOpen)
        assertEquals(SelectedTab.Kudos, state.selectedTab)
    }

    @Test
    fun `community standards without write kudo is a no-op`() = runTest(dispatcher) {
        viewModel.onTabSelected(SelectedTab.Kudos)

        viewModel.onOpenCommunityStandards()

        assertFalse(state.communityStandardsOpen)
    }

    @Test
    fun `back from write kudo returns to the kudos tab, and back again goes home`() = runTest(dispatcher) {
        openWriteKudo()

        viewModel.onBack()
        assertFalse(state.writeKudoOpen)
        assertEquals(SelectedTab.Kudos, state.selectedTab)

        viewModel.onBack()
        assertEquals(SelectedTab.Home, state.selectedTab)
    }

    @Test
    fun `with write kudo closed back unwinds detail then all kudos then home as before`() = runTest(dispatcher) {
        viewModel.onTabSelected(SelectedTab.Kudos)
        viewModel.onOpenAllKudos()
        viewModel.onOpenKudoDetail("k1")

        viewModel.onBack()
        assertEquals(null, state.kudoDetailId)
        assertTrue(state.allKudosOpen)

        viewModel.onBack()
        assertFalse(state.allKudosOpen)
        assertEquals(SelectedTab.Kudos, state.selectedTab)

        viewModel.onBack()
        assertEquals(SelectedTab.Home, state.selectedTab)
    }

    @Test
    fun `selecting any tab clears both flags`() = runTest(dispatcher) {
        for (tab in listOf(SelectedTab.Kudos, SelectedTab.Home, SelectedTab.Awards, SelectedTab.Profile)) {
            openWriteKudo()
            viewModel.onOpenCommunityStandards()

            viewModel.onTabSelected(tab)

            assertFalse("$tab", state.writeKudoOpen)
            assertFalse("$tab", state.communityStandardsOpen)
            assertEquals(tab, state.selectedTab)
        }
    }

    @Test
    fun `closing after a send clears both flags and stays on the kudos tab`() = runTest(dispatcher) {
        openWriteKudo()
        viewModel.onOpenCommunityStandards()

        viewModel.onCloseWriteKudo()

        assertFalse(state.writeKudoOpen)
        assertFalse(state.communityStandardsOpen)
        assertEquals(SelectedTab.Kudos, state.selectedTab)
    }

    @Test
    fun `signing out and back in clears both flags`() = runTest(dispatcher) {
        openWriteKudo()
        viewModel.onOpenCommunityStandards()
        advanceUntilIdle()

        repository.sessionState.value = AuthSessionState.SignedOut
        advanceUntilIdle()
        assertFalse(state.writeKudoOpen)
        assertFalse(state.communityStandardsOpen)
        assertEquals(SelectedTab.Home, state.selectedTab)

        repository.sessionState.value = AuthSessionState.SignedIn(EMAIL)
        advanceUntilIdle()
        assertFalse(state.writeKudoOpen)
        assertFalse(state.communityStandardsOpen)
    }

    @Test
    fun `confirming the expired dialog clears both flags`() = runTest(dispatcher) {
        openWriteKudo()
        repository.validationOutcome = AuthSessionState.Rejected(EMAIL)
        repository.validateSession()
        advanceUntilIdle()
        assertTrue("the dialog shows over the form", state.writeKudoOpen)

        viewModel.onSessionExpiredOk()
        advanceUntilIdle()

        assertFalse(state.writeKudoOpen)
        assertEquals(SelectedTab.Home, state.selectedTab)
    }

    private companion object {
        const val EMAIL = "sunner@example.invalid"
    }
}

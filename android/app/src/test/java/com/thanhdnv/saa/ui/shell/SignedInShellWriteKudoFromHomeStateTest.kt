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
 * Write Kudo opened from Home's FAB pen (F007): Back and Huỷ close the form without sending and return to Home; a send
 * lands on the Kudos tab; the form opened from the Kudos tab keeps returning to the Kudos tab.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SignedInShellWriteKudoFromHomeStateTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeSessionAuthRepository(AuthSessionState.SignedIn("sunner@example.invalid"))
    private lateinit var viewModel: SignedInShellViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        viewModel = SignedInShellViewModel(repository)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val state get() = viewModel.uiState.value

    @Test
    fun `opened from home, back closes the form and returns to home`() = runTest(dispatcher) {
        viewModel.onOpenWriteKudo()
        assertEquals(SelectedTab.Kudos, state.selectedTab)
        assertTrue(state.writeKudoOpen)

        viewModel.onBack()

        assertEquals(SelectedTab.Home, state.selectedTab)
        assertFalse(state.writeKudoOpen)
    }

    @Test
    fun `opened from home, community standards back shows the form and the next back returns to home`() = runTest(dispatcher) {
        viewModel.onOpenWriteKudo()
        viewModel.onOpenCommunityStandards()

        viewModel.onBack()
        assertTrue(state.writeKudoOpen)
        assertEquals(SelectedTab.Kudos, state.selectedTab)

        viewModel.onBack()
        assertEquals(SelectedTab.Home, state.selectedTab)
        assertFalse(state.writeKudoOpen)
    }

    @Test
    fun `opened from home, a send closes the form on the kudos tab and a later open from the tab returns to the tab`() =
        runTest(dispatcher) {
            viewModel.onOpenWriteKudo()

            viewModel.onCloseWriteKudo()
            assertEquals(SelectedTab.Kudos, state.selectedTab)
            assertFalse(state.writeKudoOpen)

            viewModel.onOpenWriteKudo() // now from the Kudos tab
            viewModel.onBack()
            assertEquals(SelectedTab.Kudos, state.selectedTab)
            assertFalse(state.writeKudoOpen)
        }

    @Test
    fun `opened from the kudos tab, back stays on the kudos tab`() = runTest(dispatcher) {
        viewModel.onTabSelected(SelectedTab.Kudos)
        viewModel.onOpenWriteKudo()

        viewModel.onBack()

        assertEquals(SelectedTab.Kudos, state.selectedTab)
        assertFalse(state.writeKudoOpen)
    }

    @Test
    fun `leaving the form from home through a tab does not make the next form from kudos return home`() = runTest(dispatcher) {
        viewModel.onOpenWriteKudo()
        viewModel.onTabSelected(SelectedTab.Kudos) // the form closes, the tab shows

        viewModel.onOpenWriteKudo()
        viewModel.onBack()

        assertEquals(SelectedTab.Kudos, state.selectedTab)
    }

    @Test
    fun `signing out with the form open from home does not leak into the next session`() = runTest(dispatcher) {
        advanceUntilIdle()
        viewModel.onOpenWriteKudo()

        repository.sessionState.value = AuthSessionState.SignedOut
        advanceUntilIdle()
        repository.sessionState.value = AuthSessionState.SignedIn("sunner@example.invalid")
        advanceUntilIdle()
        viewModel.onTabSelected(SelectedTab.Kudos)
        viewModel.onOpenWriteKudo()
        viewModel.onBack()

        assertEquals(SelectedTab.Kudos, state.selectedTab)
    }
}

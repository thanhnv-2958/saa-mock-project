package com.thanhdnv.saa.ui.shell

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.kudos.FakeKudosHeartRepository
import com.thanhdnv.saa.kudos.FakeKudosRepository
import com.thanhdnv.saa.kudos.KudosViewModel
import com.thanhdnv.saa.kudos.sampleFilterOptions
import com.thanhdnv.saa.kudos.sampleKudosStats
import com.thanhdnv.saa.kudos.sampleSpotlight
import com.thanhdnv.saa.kudos.write.WriteKudoPhase
import com.thanhdnv.saa.kudos.write.WriteKudoViewModel
import com.thanhdnv.saa.kudos.write.WriteKudoViewModelTestBase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The Write Kudo side of the shell's Kudos navigation (F007 FR-116 to FR-119, FR-421, SC-011): the form opens empty,
 * Back closes an open picker before anything else, leaving resets the form except Back from Community Standards,
 * nothing leaves while a Kudos is being sent, and a send closes the form, toasts and refreshes Kudos.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ShellKudosNavigationTest : WriteKudoViewModelTestBase() {
    private val kudosRepo = FakeKudosRepository()
    private val toasts = mutableListOf<String>()

    private class Rig(val shell: SignedInShellViewModel, val write: WriteKudoViewModel, val kudos: KudosViewModel, val nav: ShellKudosNavigation)

    private fun TestScope.rig(): Rig {
        val shell = SignedInShellViewModel(auth)
        val write = newViewModel()
        val kudos = KudosViewModel(auth, kudosRepo, FakeKudosHeartRepository())
        val scrolls = ShellScrollStates(ScrollState(0), ScrollState(0), ScrollState(0), LazyListState())
        val nav = ShellKudosNavigation(shell, kudos, write, scrolls, toasts::add) { failed -> "sent:$failed" }
        shell.onTabSelected(SelectedTab.Kudos)
        settle()
        return Rig(shell, write, kudos, nav)
    }

    private val Rig.open get() = shell.uiState.value.writeKudoOpen

    @Test
    fun `opening starts an empty form`() = runTest(dispatcher) {
        val r = rig()
        r.write.onTitleChange("old")
        val oldId = r.write.state.value.kudosId

        r.nav.openWriteKudo()

        assertTrue(r.open)
        assertEquals("", r.write.state.value.title)
        assertNotEquals(oldId, r.write.state.value.kudosId)
    }

    @Test
    fun `back closes an open recipient picker first, and the next back resets and leaves`() = runTest(dispatcher) {
        val r = rig()
        r.nav.openWriteKudo()
        openRecipients(r.write)
        r.write.onTitleChange("Cảm ơn")

        r.nav.back()
        assertFalse(r.write.state.value.recipientPickerOpen)
        assertTrue(r.open)
        assertEquals("Cảm ơn", r.write.state.value.title)

        r.nav.back()
        assertFalse(r.open)
        assertEquals("", r.write.state.value.title)
        assertEquals(SelectedTab.Kudos, r.shell.uiState.value.selectedTab)
    }

    @Test
    fun `back closes an open hashtag picker first`() = runTest(dispatcher) {
        val r = rig()
        r.nav.openWriteKudo()
        openHashtags(r.write)

        r.nav.back()

        assertFalse(r.write.state.value.hashtagPickerOpen)
        assertTrue(r.open)
    }

    @Test
    fun `back from community standards keeps the form and its data`() = runTest(dispatcher) {
        val r = rig()
        r.nav.openWriteKudo()
        r.write.onTitleChange("Cảm ơn")
        r.shell.onOpenCommunityStandards()

        r.nav.back()

        assertTrue(r.open)
        assertFalse(r.shell.uiState.value.communityStandardsOpen)
        assertEquals("Cảm ơn", r.write.state.value.title)
    }

    @Test
    fun `selecting a tab leaves the form and resets it`() = runTest(dispatcher) {
        val r = rig()
        r.nav.openWriteKudo()
        r.write.onTitleChange("Cảm ơn")

        r.nav.selectTab(SelectedTab.Awards)

        assertFalse(r.open)
        assertEquals(SelectedTab.Awards, r.shell.uiState.value.selectedTab)
        assertEquals("", r.write.state.value.title)
    }

    @Test
    fun `while sending, back and every tab are ignored`() = runTest(dispatcher) {
        val r = rig()
        r.nav.openWriteKudo()
        fillValidForm(r.write)
        r.write.onSend()
        settle()
        assertEquals(WriteKudoPhase.SendingKudo, r.write.state.value.phase)

        r.nav.back()
        r.nav.selectTab(SelectedTab.Home)
        r.nav.selectTab(SelectedTab.Kudos)

        assertTrue(r.open)
        assertEquals(SelectedTab.Kudos, r.shell.uiState.value.selectedTab)
        assertEquals("  Cảm ơn  ", r.write.state.value.title)
    }

    @Test
    fun `a sent Kudos closes the form, shows the toast and refreshes the opened blocks`() = runTest(dispatcher) {
        val r = rig()
        r.kudos.onOpened()
        settle()
        kudosRepo.highlight.complete(LoadResult.Success(emptyList()))
        kudosRepo.allKudos.complete(LoadResult.Success(emptyList()))
        kudosRepo.spotlight.complete(LoadResult.Success(sampleSpotlight))
        kudosRepo.stats.complete(LoadResult.Success(sampleKudosStats))
        kudosRepo.filterOptions.complete(LoadResult.Success(sampleFilterOptions))
        settle()
        r.nav.openWriteKudo()

        r.nav.onWriteKudoSent(0)
        settle()

        assertFalse(r.open)
        assertEquals(SelectedTab.Kudos, r.shell.uiState.value.selectedTab)
        assertEquals(listOf("sent:0"), toasts)
        assertEquals(2, kudosRepo.highlight.calls)
    }

    @Test
    fun `a send with failed images toasts the count`() = runTest(dispatcher) {
        val r = rig()
        r.nav.openWriteKudo()

        r.nav.onWriteKudoSent(2)

        assertEquals(listOf("sent:2"), toasts)
    }
}

package com.thanhdnv.saa.ui.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalResources
import com.thanhdnv.saa.R
import com.thanhdnv.saa.kudos.KudosViewModel
import com.thanhdnv.saa.kudos.write.WriteKudoViewModel

/**
 * The shell's Kudos navigation, moved out of `SignedInShellRoute`: every way into and out of the Kudos tab and its
 * sub-screens, each a tap handler (never an effect, so a rotation re-opens or reloads nothing). It reads the shell
 * state at call time, so it stays valid across recompositions.
 *
 * Write Kudo (F007): while a Kudos is being sent, Back and every tab are ignored (FR-421); leaving the form any way but
 * Community Standards' Back resets it (FR-117, FR-118); a send closes it, shows [sentMessage] and refreshes Kudos.
 *
 * @param showToast the shell's one toast.
 * @param sentMessage the toast text for a sent Kudos, resolved when it shows, in the language of that moment: the
 *   number of images that failed to upload (0: none).
 */
@Stable
internal class ShellKudosNavigation(
    private val shell: SignedInShellViewModel,
    private val kudos: KudosViewModel,
    private val writeKudo: WriteKudoViewModel,
    private val scrolls: ShellScrollStates,
    private val showToast: (String) -> Unit,
    private val sentMessage: (failedImages: Int) -> String,
) {
    /**
     * Every selection and Back leave All Kudos closed, so the Kudos side drops a page still loading with it: no
     * load-error toast follows the user out (clarification 2026-12-11).
     */
    fun selectTab(tab: SelectedTab) {
        if (writeKudo.isSending) return
        if (shell.uiState.value.writeKudoOpen) writeKudo.reset()
        kudos.onAllKudosClosed()
        shell.onTabSelected(tab)
    }

    /**
     * Back from the detail returns to its opener, so only a Back that leaves All Kudos drops its page in flight. On the
     * form it closes an open picker first (its popup does not take Back itself), then resets the form and leaves; on
     * Community Standards it keeps the form.
     */
    fun back() {
        if (writeKudo.isSending) return
        val state = shell.uiState.value
        if (state.writeKudoOpen && !state.communityStandardsOpen) {
            if (closeOpenPicker()) return
            writeKudo.reset()
        } else if (!state.writeKudoOpen && state.kudoDetailId == null) {
            kudos.onAllKudosClosed()
        }
        shell.onBack()
    }

    private fun closeOpenPicker(): Boolean {
        val form = writeKudo.state.value
        when {
            form.recipientPickerOpen -> writeKudo.onRecipientPickerDismiss()
            form.hashtagPickerOpen -> writeKudo.onHashtagPickerDismiss()
            else -> return false
        }
        return true
    }

    /**
     * The FAB "S", ABOUT KUDOS and the Kudos "Chi tiết" on Home and Awards: Kudos at the top, its filters and carousel
     * page kept (the bottom-bar tab keeps the position instead). None of them shows while Kudos does, so its scroll is
     * idle here; the jump is synchronous, so the tab's first frame is already at the top.
     */
    fun openKudos() {
        scrolls.kudos.dispatchRawDelta(-scrolls.kudos.value.toFloat())
        selectTab(SelectedTab.Kudos)
    }

    /** "View all Kudos" (F005 A22): page 1 again, then All Kudos over the tab. */
    fun openAllKudos() {
        scrolls.allKudos.requestScrollToItem(0) // the hoisted list outlives the screen: every open starts at the top
        kudos.onAllKudosOpened()
        shell.onOpenAllKudos()
    }

    /**
     * A Kudos card's body or "Xem chi tiết" (F005 A27, BR-014), on the tab, Highlight or All Kudos: a page of All Kudos
     * in flight is dropped, the Kudos is asked for, then the detail shows over its opener, but only when the Kudos side
     * accepted the open (not signed out, no rejected session): else the detail would hold another Kudos or spin forever.
     */
    fun openKudoDetail(kudosId: String) {
        kudos.onAllKudosClosed()
        if (kudos.onKudoDetailOpened(kudosId)) shell.onOpenKudoDetail(kudosId)
    }

    /** The Kudos tab's send field (F007 A1, FR-116): an empty form every time, over the tab. */
    fun openWriteKudo() {
        writeKudo.reset()
        shell.onOpenWriteKudo()
    }

    /** A Kudos was sent (FR-419): the form is already empty; close it, say so, and refresh Kudos behind the toast. */
    fun onWriteKudoSent(failedImages: Int) {
        shell.onCloseWriteKudo()
        showToast(sentMessage(failedImages))
        kudos.onPullToRefresh() // no-op when rejected; the tab keeps its scroll, so the user is where they were
    }
}

@Composable
internal fun rememberShellKudosNavigation(
    shell: SignedInShellViewModel,
    kudos: KudosViewModel,
    writeKudo: WriteKudoViewModel,
    scrolls: ShellScrollStates,
    toast: ShellToast,
): ShellKudosNavigation {
    val resources by rememberUpdatedState(LocalResources.current) // the app locale of the moment the toast shows
    return remember(shell, kudos, writeKudo, scrolls, toast) {
        ShellKudosNavigation(shell, kudos, writeKudo, scrolls, toast::show) { failedImages ->
            if (failedImages == 0) {
                resources.getString(R.string.write_kudo_sent)
            } else {
                resources.getQuantityString(R.plurals.write_kudo_images_failed, failedImages, failedImages)
            }
        }
    }
}

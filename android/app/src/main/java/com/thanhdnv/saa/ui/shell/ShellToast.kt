package com.thanhdnv.saa.ui.shell

import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * The signed-in shell's one toast (F001 A8, FR-401, BR-007, SM-003): "Sắp ra mắt" for every destination not built yet,
 * and any other short message a tab raises. A different text replaces the one showing at once; the same text while it
 * shows is ignored, so its time is not restarted; nothing queues. The caller resolves the text at request time, so a
 * language change leaves the toast already on screen as it is. The shell owns the only instance: a toast stays across
 * tab switches and goes with the shell at sign-out.
 */
@Stable
class ShellToast internal constructor(private val hostState: SnackbarHostState, private val scope: CoroutineScope) {
    /** Text requested last and not yet gone. Set synchronously, so requests landing in one frame cannot both pass. */
    private var showing: String? = null
    private var current: Job? = null
    private var requests = 0

    /** Main thread only, like every click handler. */
    fun show(message: String) {
        if (message == showing) return
        showing = message
        // Cancelling takes the shown toast off at once, or drops one requested earlier in this frame before it shows.
        current?.cancel()
        val request = ++requests
        current = scope.launch {
            try {
                hostState.showSnackbar(message)
            } finally {
                // Timed out or cancelled. A replaced request finishes after its successor started: leave that one be.
                if (request == requests) showing = null
            }
        }
    }

    @Composable
    fun Host(modifier: Modifier = Modifier) = SnackbarHost(hostState, modifier)
}

@Composable
fun rememberShellToast(): ShellToast {
    val scope = rememberCoroutineScope()
    return remember(scope) { ShellToast(SnackbarHostState(), scope) }
}

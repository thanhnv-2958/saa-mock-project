package com.thanhdnv.saa.ui.shell

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * The "Sắp ra mắt" snackbar shown for every destination that does not exist yet (F003 DEC-003). One at a time and
 * never queued: a tap while it is up is ignored. The flag is set synchronously on the tap, so taps landing in the same
 * frame, before the snackbar coroutine has run, cannot queue a second one. The caller resolves the text at tap time;
 * a language change afterwards leaves the snackbar already on screen as it is.
 */
@Stable
class ComingSoonSnackbar internal constructor(val hostState: SnackbarHostState, private val scope: CoroutineScope) {
    private var showing = false

    /** Main thread only, like every click handler. */
    fun show(message: String) {
        if (showing) return
        showing = true
        scope.launch {
            try {
                hostState.showSnackbar(message)
            } finally {
                showing = false // timed out, or the shell left the screen
            }
        }
    }
}

@Composable
fun rememberComingSoonSnackbar(): ComingSoonSnackbar {
    val scope = rememberCoroutineScope()
    return remember(scope) { ComingSoonSnackbar(SnackbarHostState(), scope) }
}

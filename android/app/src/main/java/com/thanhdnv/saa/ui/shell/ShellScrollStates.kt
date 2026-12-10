package com.thanhdnv.saa.ui.shell

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember

/**
 * The page scroll of each signed-in tab, hoisted out of the tabs so a position survives a visit to another tab (F001
 * A6). The shell remembers one holder for the session: it goes with the shell at sign-out and at the session-expired OK,
 * and a cold start begins at the top. Like any saved scroll, a position survives the Activity being recreated.
 */
@Stable
class ShellScrollStates(val home: ScrollState, val awards: ScrollState, val kudos: ScrollState)

@Composable
fun rememberShellScrollStates(): ShellScrollStates {
    val home = rememberScrollState()
    val awards = rememberScrollState()
    val kudos = rememberScrollState()
    return remember(home, awards, kudos) { ShellScrollStates(home, awards, kudos) }
}

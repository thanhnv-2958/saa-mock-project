package com.thanhdnv.saa.ui.shell

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember

/**
 * The page scroll of each signed-in tab, hoisted out of the tabs so a position survives a visit to another tab (F001
 * A6). The shell remembers one holder for the session: it goes with the shell at sign-out and at the session-expired OK,
 * and a cold start begins at the top. Like any saved scroll, a position survives the Activity being recreated.
 * [allKudos] is the All Kudos list, hoisted so it outlives the screen and a Kudo detail visit keeps the position (F005
 * RISK-13); the shell scrolls it back to the top on every open (FR-271).
 */
@Stable
class ShellScrollStates(
    val home: ScrollState,
    val awards: ScrollState,
    val kudos: ScrollState,
    val allKudos: LazyListState,
)

@Composable
fun rememberShellScrollStates(): ShellScrollStates {
    val home = rememberScrollState()
    val awards = rememberScrollState()
    val kudos = rememberScrollState()
    val allKudos = rememberLazyListState()
    return remember(home, awards, kudos, allKudos) { ShellScrollStates(home, awards, kudos, allKudos) }
}

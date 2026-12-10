package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.home.BlockState
import com.thanhdnv.saa.home.dataOrNull
import com.thanhdnv.saa.home.isRefreshing
import com.thanhdnv.saa.home.isRunning

/**
 * The heart button source of one Kudos (F006 BR-009): Highlight and All Kudos both read it by id. [count] and
 * [hearted] always come from the server (a list load or the re-read after a write); [pending] while a write runs.
 * Whether the Kudos is mine (button disabled) stays on [KudosRecord.sentByMe].
 */
data class HeartEntry(val count: Int, val hearted: Boolean, val pending: Boolean)

/**
 * Everything the Kudos tab shows (F005 SM-001 per block), kept for the session: blocks, [filter] (applied to
 * [highlight] and [allKudos] only), the carousel [highlightPage] (0-based) and [hearts] by Kudos id.
 * `KudosState()` is the state of a session that has not opened the tab yet.
 */
data class KudosState(
    val highlight: BlockState<List<KudosRecord>> = BlockState.Idle,
    val allKudos: BlockState<List<KudosRecord>> = BlockState.Idle,
    val spotlight: BlockState<SpotlightData> = BlockState.Idle,
    val stats: BlockState<KudosStatsData> = BlockState.Idle,
    val filterOptions: BlockState<FilterOptions> = BlockState.Idle,
    val filter: KudosFilter = KudosFilter(),
    val highlightPage: Int = 0,
    val hearts: Map<String, HeartEntry> = emptyMap(),
) {
    internal val blocks: List<BlockState<*>>
        get() = listOf(highlight, allKudos, spotlight, stats, filterOptions)

    /** A read was refused and the session check confirmed it: the F001 dialog owns the screen. */
    internal val isSessionRejected: Boolean
        get() = blocks.any { it is BlockState.SessionRejected }

    /**
     * One Close / Retry popup for the whole tab: a block failed and none is still loading or refreshing, so a fast
     * failure waits for the slower blocks. Never on top of the F001 session-expired dialog.
     */
    val showErrorPopup: Boolean
        get() = blocks.any { it is BlockState.Failed } && blocks.none { it.isRunning } && !isSessionRejected

    /** The pull-to-refresh indicator: some block reloads behind data already on screen. */
    val isRefreshing: Boolean
        get() = blocks.any { it.isRefreshing }
}

/** One-shot events for the shell toast; never replayed (a rotation does not show them again). */
sealed interface KudosEvent {
    /** A heart write or its re-read failed, a refused token included (F006 FR-604): the heart is back as it was. */
    data object HeartFailed : KudosEvent
}

/** The Kudos as shown in either list, or null when neither list holds it. */
internal fun KudosState.recordOrNull(kudosId: String): KudosRecord? =
    highlight.dataOrNull()?.firstOrNull { it.id == kudosId } ?: allKudos.dataOrNull()?.firstOrNull { it.id == kudosId }

/** The server's heart values of this Kudos, nothing pending. */
internal fun KudosRecord.heartEntry(): HeartEntry = HeartEntry(heartsCount, heartedByMe, pending = false)

/** Fresh server [records] replace their entries, except those with a write in flight: the spinner and the write's
 *  own outcome stay. */
internal fun Map<String, HeartEntry>.withServerValues(records: List<KudosRecord>): Map<String, HeartEntry> =
    this + records.filterNot { this[it.id]?.pending == true }.associate { it.id to it.heartEntry() }

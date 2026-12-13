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

/** What the detail read found (F005 SM-004): the Kudos, or none (deleted): `BlockState<T : Any>` cannot hold a null. */
sealed interface KudoDetailLookup {
    data class Found(val detail: KudoDetailData) : KudoDetailLookup

    data object NotFound : KudoDetailLookup
}

/**
 * Everything the Kudos tab and All Kudos show (F005 SM-001 per block), kept for the session: the tab's blocks,
 * [filter] (applied to [highlight] and [allKudos] only), the carousel [highlightPage] (0-based) and [hearts] by Kudos
 * id. [allKudosList] is the paged list of the All Kudos screen (A19) with its own [allKudosTail] (SM-003); it is not
 * one of the tab's blocks and the filter never applies to it (BR-012). [kudoDetail] is the Kudo detail screen (A24,
 * SM-004), another block of its own: `Loaded(NotFound)` is the not-found state. `KudosState()` is the state of a session that
 * has not opened either yet.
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
    val allKudosList: BlockState<List<KudosRecord>> = BlockState.Idle,
    val allKudosTail: AllKudosTail = AllKudosTail.Idle,
    val kudoDetail: BlockState<KudoDetailLookup> = BlockState.Idle,
) {
    internal val blocks: List<BlockState<*>>
        get() = listOf(highlight, allKudos, spotlight, stats, filterOptions)

    /** A read was refused and the session check confirmed it (tab block, All Kudos or the detail): the F001 dialog owns the screen. */
    internal val isSessionRejected: Boolean
        get() = blocks.any { it is BlockState.SessionRejected } || allKudosList is BlockState.SessionRejected ||
            kudoDetail is BlockState.SessionRejected

    /**
     * One Close / Retry popup for the whole tab: a block failed and none is still loading or refreshing, so a fast
     * failure waits for the slower blocks. Never on top of the F001 session-expired dialog.
     */
    val showErrorPopup: Boolean
        get() = blocks.any { it is BlockState.Failed } && blocks.none { it.isRunning } && !isSessionRejected

    /** The All Kudos popup: its first page failed. Its own, so the tab's popup never opens for it; never over the F001 dialog. */
    val showAllKudosErrorPopup: Boolean
        get() = allKudosList is BlockState.Failed && !isSessionRejected

    /** The detail's popup: its read failed. Its own, so neither the tab's nor All Kudos' popup opens for it; never over the F001 dialog. */
    val showKudoDetailErrorPopup: Boolean
        get() = kudoDetail is BlockState.Failed && !isSessionRejected

    /** The pull-to-refresh indicator: some block reloads behind data already on screen. */
    val isRefreshing: Boolean
        get() = blocks.any { it.isRefreshing }
}

/** One-shot events for the shell toast; never replayed (a rotation does not show them again). */
sealed interface KudosEvent {
    /** A heart write or its re-read failed, a refused token included (F006 FR-604): the heart is back as it was. */
    data object HeartFailed : KudosEvent

    /** A later All Kudos page failed (F005 A20): `AllKudosRoute` shows the load error toast; the Kudos tab ignores it. */
    data object AllKudosPageFailed : KudosEvent
}

/** The Kudos as shown in Highlight, the 3 newest, the All Kudos list or the detail, or null when none holds it. */
internal fun KudosState.recordOrNull(kudosId: String): KudosRecord? =
    listOf(highlight, allKudos, allKudosList).firstNotNullOfOrNull { block ->
        block.dataOrNull()?.firstOrNull { it.id == kudosId }
    } ?: (kudoDetail.dataOrNull() as? KudoDetailLookup.Found)?.detail?.record?.takeIf { it.id == kudosId }

/** The server's heart values of this Kudos, nothing pending. */
internal fun KudosRecord.heartEntry(): HeartEntry = HeartEntry(heartsCount, heartedByMe, pending = false)

/** Fresh server [records] replace their entries, except those with a write in flight: the spinner and the write's
 *  own outcome stay. */
internal fun Map<String, HeartEntry>.withServerValues(records: List<KudosRecord>): Map<String, HeartEntry> =
    this + records.filterNot { this[it.id]?.pending == true }.associate { it.id to it.heartEntry() }

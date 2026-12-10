package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.content.LoadResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Heart taps of the Kudos tab (F006 A1, A4; SM-001), on the screen's own [state]: [KudosState.hearts] is the one entry
 * per Kudos id that both lists read (BR-009). A tap waits for the server, with no optimistic flip: the entry turns
 * pending, the write runs, then the Kudos is re-read and its count and colour come from that answer. At most one write
 * per Kudos is in flight (BR-008), from any thread; my own Kudos sends nothing. Any failure (the write, a refused token
 * included, the session not ready, or the re-read) puts the entry back as it was and calls [onFailed] once; no session
 * check, no session dialog (FR-604). List rows never undo a write that settled after their request left
 * ([listRequestStamp]). A plain class owned by the ViewModel, so it lives and resets with the screen state.
 */
internal class KudosHeartStore(
    scope: CoroutineScope,
    private val state: MutableStateFlow<KudosState>,
    private val sessionReady: suspend () -> Boolean,
    private val kudosRepository: KudosRepository,
    private val heartRepository: KudosHeartRepository,
    private val onFailed: () -> Unit,
) {
    /** A child of [scope] that holds every write, so [cancel] stops them all and the store keeps working after. */
    private val writes = CoroutineScope(scope.coroutineContext + SupervisorJob(scope.coroutineContext[Job]))

    /** Guards [settles] and [settledAt]: a settle and its stamp land together, so list rows see both or neither. */
    private val lock = Any()

    /** Writes settled so far; a list request carries the value of when it left. */
    private var settles = 0L

    /** Per Kudos, the value of [settles] its last write settled at. */
    private val settledAt = HashMap<String, Long>()

    /** The heart button of a card. Ignored for a Kudos on neither list, my own Kudos, or one already pending. */
    fun onHeartTap(kudosId: String) {
        // Check and mark pending in one compare-and-set: of two taps racing on any threads, only the one whose update
        // marked the entry sends a write; the other's retried check sees it pending and stops.
        var before: HeartEntry? = null
        state.update { current ->
            before = current.tappableEntry(kudosId)
            before?.let { current.withHeart(kudosId, it.copy(pending = true)) } ?: current
        }
        val marked = before ?: return
        writes.launch {
            var after: HeartEntry? = null
            try {
                after = written(kudosId, marked.hearted)
            } finally {
                // Also on cancellation: the spinner never sticks. Skipped when a reset already dropped the entry.
                settle(kudosId, after ?: marked)
            }
            if (after == null) onFailed()
        }
    }

    /** A list request is leaving now: its rows come back to [onServerRecords] with this stamp. */
    fun listRequestStamp(): Long = synchronized(lock) { settles }

    /**
     * A list block got fresh rows from the request stamped [sentAt]. They replace every entry except one with a write
     * in flight, or one whose write settled after the request left: those rows may predate that write.
     */
    fun onServerRecords(records: List<KudosRecord>, sentAt: Long) = synchronized(lock) {
        val fresh = records.filterNot { (settledAt[it.id] ?: 0L) > sentAt }
        state.update { it.copy(hearts = it.hearts.withServerValues(fresh)) }
    }

    /** Sign-out: stops every write in flight without an error event; each clears its own spinner. */
    fun cancel() = writes.coroutineContext.cancelChildren()

    /** Adds or removes my heart, then re-reads the Kudos. Null when anything failed (the caller restores). */
    private suspend fun written(kudosId: String, hearted: Boolean): HeartEntry? {
        if (!sessionReady()) return null
        val write = if (hearted) heartRepository.remove(kudosId) else heartRepository.add(kudosId)
        when (write) {
            HeartWriteResult.Failure -> return null
            // AlreadyHearted is not an error (BR-001): the re-read reconciles the count and colour.
            HeartWriteResult.Done, HeartWriteResult.AlreadyHearted -> Unit
        }
        // A re-read that fails, is refused or finds the Kudos gone leaves nothing trustworthy to show: restore.
        val reread = kudosRepository.loadKudos(kudosId) as? LoadResult.Success ?: return null
        return reread.value?.heartEntry()
    }

    /** The write ended: its entry replaces the pending one and is stamped, unless a reset already dropped it. */
    private fun settle(kudosId: String, entry: HeartEntry) = synchronized(lock) {
        var settled = false
        state.update { current ->
            settled = current.hearts[kudosId]?.pending == true
            if (settled) current.withHeart(kudosId, entry) else current
        }
        if (settled) settledAt[kudosId] = ++settles
    }
}

/** The entry a tap starts a write from: null for a Kudos on neither list, my own Kudos, or one already pending. */
private fun KudosState.tappableEntry(kudosId: String): HeartEntry? {
    val record = recordOrNull(kudosId) ?: return null
    val entry = hearts[kudosId] ?: record.heartEntry()
    return entry.takeUnless { record.sentByMe || it.pending }
}

private fun KudosState.withHeart(kudosId: String, entry: HeartEntry) = copy(hearts = hearts + (kudosId to entry))

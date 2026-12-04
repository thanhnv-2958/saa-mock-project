package com.thanhdnv.saa.home

import com.thanhdnv.saa.content.LoadResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Loads one block into a screen state [S]: [select] reads its state and [write] puts it back, so every block shares
 * this code (Home: event and awards in [HomeState]; Awards: its own award list). [sessionReady] runs before every
 * [fetch] (`AuthRepository.awaitSessionReady`): the request leaves only on true. On false it is never sent, since it
 * would go out as anon and read nothing, and the load fails like a network failure (popup, then the reload hint).
 * [isSessionRejected] is asked on a 401 and answers whether the session check confirmed the rejection.
 */
internal class BlockLoader<S, T : Any>(
    private val scope: CoroutineScope,
    private val state: MutableStateFlow<S>,
    private val select: (S) -> BlockState<T>,
    private val write: (S, BlockState<T>) -> S,
    private val sessionReady: suspend () -> Boolean,
    private val fetch: suspend () -> LoadResult<T>,
    private val isSessionRejected: suspend () -> Boolean,
) {
    private var job: Job? = null

    val current: BlockState<T> get() = select(state.value)

    /** Starts a request (replacing any in flight) and applies its result to the latest state of the block. */
    fun load() {
        job?.cancel()
        change { it.started() }
        job = scope.launch {
            val result = if (sessionReady()) fetch() else LoadResult.Failure
            val rejected = result is LoadResult.Unauthorized && isSessionRejected()
            change { block ->
                when (result) {
                    is LoadResult.Success -> BlockState.Loaded(result.value)
                    LoadResult.Failure, LoadResult.Unauthorized -> if (rejected) block.sessionRejected() else block.failed()
                }
            }
        }
    }

    fun loadIfFailed() {
        if (current is BlockState.Failed) load()
    }

    fun close() = change { it.closed() }

    fun cancel() {
        job?.cancel()
        job = null
    }

    private fun change(transition: (BlockState<T>) -> BlockState<T>) =
        state.update { write(it, transition(select(it))) }
}

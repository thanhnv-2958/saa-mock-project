package com.thanhdnv.saa.home

/** Load state of one Home data block (the event, or the award list). */
sealed interface BlockState<out T> {
    /** Before the first signed-in entry. */
    data object Idle : BlockState<Nothing>

    /** No data yet and a request is running. */
    data object Loading : BlockState<Nothing>

    /** [data] is shown; [refreshing] while a reload runs behind it. */
    data class Loaded<T>(val data: T, val refreshing: Boolean = false) : BlockState<T>

    /** The load failed; the popup is open. [stale] (the previous data) stays visible. */
    data class Failed<T>(val stale: T?) : BlockState<T>

    /** Failed, popup closed, and there is no data: shown blank with the reload hint. */
    data object Dismissed : BlockState<Nothing>

    /** The server refused the token and the session check confirmed it: no popup, the F001 dialog takes over. */
    data class SessionRejected<T>(val stale: T?) : BlockState<T>
}

// Pure transitions of one block. The ViewModel applies them to the latest state, so none of them reads anything else.

/** The data on screen, if any: what a failure or a reload must not throw away. */
internal fun <T : Any> BlockState<T>.dataOrNull(): T? = when (this) {
    is BlockState.Loaded -> data
    is BlockState.Failed -> stale
    is BlockState.SessionRejected -> stale
    BlockState.Idle, BlockState.Loading, BlockState.Dismissed -> null
}

/** A reload runs behind data already on screen. */
internal val BlockState<*>.isRefreshing: Boolean
    get() = this is BlockState.Loaded && refreshing

/** Any request runs: the first load or a reload. */
internal val BlockState<*>.isRunning: Boolean
    get() = this is BlockState.Loading || isRefreshing

/** A request starts: keep any data and show only the refresh indicator, otherwise show the spinner. */
internal fun <T : Any> BlockState<T>.started(): BlockState<T> =
    dataOrNull()?.let { BlockState.Loaded(it, refreshing = true) } ?: BlockState.Loading

/** The request failed (other than 401): the popup opens and the old data, if any, stays. */
internal fun <T : Any> BlockState<T>.failed(): BlockState<T> = BlockState.Failed(dataOrNull())

/** The 401 was confirmed by the session check. */
internal fun <T : Any> BlockState<T>.sessionRejected(): BlockState<T> = BlockState.SessionRejected(dataOrNull())

/** Close on the popup: keep old data with no hint, or fall back to blank with the hint. */
internal fun <T : Any> BlockState<T>.closed(): BlockState<T> = when (this) {
    is BlockState.Failed -> stale?.let { BlockState.Loaded(it) } ?: BlockState.Dismissed
    else -> this
}

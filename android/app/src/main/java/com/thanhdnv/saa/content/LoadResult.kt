package com.thanhdnv.saa.content

import io.github.jan.supabase.exceptions.RestException
import kotlin.coroutines.cancellation.CancellationException

/** Outcome of reading content from the backend. [Unauthorized] is kept apart: the caller must check the session. */
sealed interface LoadResult<out T> {
    data class Success<T>(val value: T) : LoadResult<T>

    /** The server answered 401: the access token was refused. */
    data object Unauthorized : LoadResult<Nothing>

    /** Anything else: offline, timeout, server error, undecodable or invalid data. */
    data object Failure : LoadResult<Nothing>
}

/**
 * Runs [block] and classifies what it throws: 401 -> [LoadResult.Unauthorized], any other error -> [LoadResult.Failure].
 * Cancellation is rethrown so a cancelled load never reports a result.
 */
internal suspend fun <T> loadCatching(block: suspend () -> T): LoadResult<T> =
    try {
        LoadResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: RestException) {
        if (e.statusCode == HTTP_UNAUTHORIZED) LoadResult.Unauthorized else LoadResult.Failure
    } catch (e: Exception) {
        LoadResult.Failure
    }

private const val HTTP_UNAUTHORIZED = 401

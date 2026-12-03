package com.thanhdnv.saa.content

import android.util.Log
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
 * Cancellation is rethrown so a cancelled load never reports a result. Failures are logged with their cause
 * (exception class and HTTP status only: an exception message can carry the response body or the host) so a field report can be diagnosed.
 */
internal suspend fun <T> loadCatching(block: suspend () -> T): LoadResult<T> =
    try {
        LoadResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: RestException) {
        if (e.statusCode == HTTP_UNAUTHORIZED) {
            Log.d(TAG, "Content request refused with 401")
            LoadResult.Unauthorized
        } else {
            Log.w(TAG, "Content request failed: ${e.javaClass.simpleName}(HTTP ${e.statusCode})")
            LoadResult.Failure
        }
    } catch (e: Exception) {
        Log.w(TAG, "Content load failed: ${e.javaClass.simpleName}")
        LoadResult.Failure
    }

private const val HTTP_UNAUTHORIZED = 401
private const val TAG = "LoadResult"

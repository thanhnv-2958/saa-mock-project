package com.thanhdnv.saa.kudos.image

import android.util.Log
import com.thanhdnv.saa.auth.AuthSessionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

private const val TAG = "KudosImageCacheReset"

/**
 * Clears [cache] on every [AuthSessionState.SignedOut] of [sessionState] (F005 BR-018, FR-288). Sign-out and OK on the
 * session-expired dialog both end there; F001 owns those paths and this only listens, like `KudosViewModel.reset`.
 * It clears again on the next [AuthSessionState.SignedIn]: an image request already in flight at sign-out finishes after
 * the first clear and could write the previous user's image back, and no image is asked for before that sign-in.
 * `Rejected` keeps the images while the dialog shows. A cold start that is already signed out clears too: harmless, and
 * it also wipes images a killed process left on disk. A failed clear is logged and the next transition tries again.
 */
internal fun CoroutineScope.launchKudosImageCacheSignOutReset(
    sessionState: Flow<AuthSessionState>,
    cache: KudosImageCache,
): Job = launch {
    sessionState
        .filter { it is AuthSessionState.SignedOut || it is AuthSessionState.SignedIn }
        .collect {
            try {
                cache.clear()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Clearing the Kudos image cache failed: ${e.javaClass.simpleName}")
            }
        }
}

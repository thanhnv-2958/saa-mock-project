package com.thanhdnv.saa.kudos

/** Outcome of one heart write. There is no `Unauthorized`: a refused token on a write is a plain [Failure] (FR-604). */
sealed interface HeartWriteResult {
    /** The server applied the write; re-read the Kudos for the new count. */
    data object Done : HeartWriteResult

    /** The heart already existed (duplicate key `23505`): not an error, the Kudos is hearted. */
    data object AlreadyHearted : HeartWriteResult

    /** Anything else, 401 included: the caller keeps the previous state and shows the error toast. */
    data object Failure : HeartWriteResult
}

/**
 * The app's only write path: the caller's own row in `kudos_hearts`. The client sends the Kudos id only; the server
 * sets `user_id` (RLS), the weight (trigger) and refuses a heart on one's own Kudos (P0001 -> [HeartWriteResult.Failure]).
 */
interface KudosHeartRepository {
    suspend fun add(kudosId: String): HeartWriteResult

    /** Deleting a heart that is already gone affects 0 rows and is still [HeartWriteResult.Done]. */
    suspend fun remove(kudosId: String): HeartWriteResult
}

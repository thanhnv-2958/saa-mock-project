package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.loadCatching
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Hearts on `kudos_hearts` through PostgREST (F006 A2, A3). Errors reuse [loadCatching]'s classification and logging
 * (exception class + HTTP status only, never the body); a 401 then folds into [HeartWriteResult.Failure] because a
 * heart write never opens the session-expired dialog (FR-604). Re-reading the Kudos afterwards is the caller's job.
 */
class SupabaseKudosHeartRepository(private val postgrest: Postgrest) : KudosHeartRepository {
    override suspend fun add(kudosId: String): HeartWriteResult = heartWrite {
        try {
            // Body is the Kudos id only: user_id defaults to auth.uid() and the trigger sets the weight. The SDK's
            // default Returning.Minimal sends `Prefer: return=minimal`, so no row comes back.
            postgrest.from(KUDOS_HEARTS).insert(HeartInsertBody(kudosId))
            HeartWriteResult.Done
        } catch (e: PostgrestRestException) {
            // supabase-kt 3.9.0 copies the PostgREST error body's `code` (the SQLSTATE) into PostgrestRestException.code.
            if (e.code == UNIQUE_VIOLATION) HeartWriteResult.AlreadyHearted else throw e
        }
    }

    override suspend fun remove(kudosId: String): HeartWriteResult = heartWrite {
        // RLS limits the delete to the caller's own row; a heart already gone deletes 0 rows and is still a success.
        postgrest.from(KUDOS_HEARTS).delete { filter { eq("kudos_id", kudosId) } }
        HeartWriteResult.Done
    }

    private suspend fun heartWrite(block: suspend () -> HeartWriteResult): HeartWriteResult =
        when (val result = loadCatching(block)) {
            is LoadResult.Success -> result.value
            LoadResult.Unauthorized, LoadResult.Failure -> HeartWriteResult.Failure
        }

    private companion object {
        const val KUDOS_HEARTS = "kudos_hearts"
        const val UNIQUE_VIOLATION = "23505"
    }
}

/** The whole insert body. Never add `user_id` or `weight`: the server owns both. */
@Serializable
private data class HeartInsertBody(@SerialName("kudos_id") val kudosId: String)

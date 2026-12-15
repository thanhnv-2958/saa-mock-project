package com.thanhdnv.saa.kudos.write

import com.thanhdnv.saa.content.LoadResult

data class RecipientOption(val id: String, val fullName: String, val departmentCode: String)

data class HashtagOption(val id: String, val name: String)

/** Already trimmed by the caller; [anonymousName] is null unless [isAnonymous]. */
data class SendKudosRequest(
    val kudosId: String,
    val receiverId: String,
    val title: String,
    val content: String,
    val hashtagIds: List<String>,
    val isAnonymous: Boolean,
    val anonymousName: String?,
)

/** Everything the Write Kudo form reads or writes on the backend (F007 A2, A3, A7, A11). */
interface KudosComposeRepository {
    suspend fun loadRecipientOptions(): LoadResult<List<RecipientOption>>

    suspend fun loadHashtagOptions(): LoadResult<List<HashtagOption>>

    /** The Kudos id; a 401 stays [LoadResult.Unauthorized] so the session dialog can open (D007). */
    suspend fun sendKudos(request: SendKudosRequest): LoadResult<String>

    /**
     * ALG-005: encode and upload each image in order (position = index + 1), then one `record_kudos_images` for the
     * uploaded ones. Returns the failed count (0..n); never throws except for cancellation.
     */
    suspend fun uploadImages(kudosId: String, imageUris: List<String>): Int
}

package com.thanhdnv.saa.kudos.write

import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.loadCatching
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.Storage
import io.ktor.http.ContentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * The Write Kudo backend calls (integration contract § 3). Every call carries only the user session and goes through
 * [loadCatching]: 401 -> Unauthorized, anything else -> Failure, logged as exception class + HTTP status only.
 */
class SupabaseKudosComposeRepository(
    private val postgrest: Postgrest,
    private val storage: Storage,
    private val encoder: KudosImageEncoder,
) : KudosComposeRepository {
    override suspend fun loadRecipientOptions(): LoadResult<List<RecipientOption>> = loadCatching {
        postgrest.from(RECIPIENT_VIEW).select(Columns.list("id", "full_name", "department_code")) {
            order("full_name", Order.ASCENDING)
        }.decodeList<RecipientRow>().map { RecipientOption(it.id, it.fullName, it.departmentCode) }
    }

    override suspend fun loadHashtagOptions(): LoadResult<List<HashtagOption>> = loadCatching {
        postgrest.from("hashtags").select(Columns.list("id", "name")) {
            order("name", Order.ASCENDING)
        }.decodeList<HashtagRow>().map { HashtagOption(it.id, it.name) }
    }

    override suspend fun sendKudos(request: SendKudosRequest): LoadResult<String> = loadCatching {
        // Exactly the seven p_* keys. The sender and the time are the server's (BR-024), never the client's; the
        // anonymous name is an explicit null when not anonymous because PostgREST needs every argument present.
        val params = JsonObject(
            mapOf(
                "p_id" to JsonPrimitive(request.kudosId),
                "p_receiver_id" to JsonPrimitive(request.receiverId),
                "p_title" to JsonPrimitive(request.title),
                "p_content" to JsonPrimitive(request.content),
                "p_hashtag_ids" to JsonArray(request.hashtagIds.map(::JsonPrimitive)),
                "p_is_anonymous" to JsonPrimitive(request.isAnonymous),
                "p_anonymous_name" to (request.anonymousName?.let(::JsonPrimitive) ?: JsonNull),
            ),
        )
        postgrest.rpc("send_kudos", params).decodeAs<String>()
    }

    override suspend fun uploadImages(kudosId: String, imageUris: List<String>): Int {
        val uploaded = mutableListOf<String>()
        imageUris.forEachIndexed { index, uri ->
            val path = "$kudosId/${index + 1}.jpg" // position = pick order (BR-027); a failed image leaves its slot empty
            if (uploadOne(path, uri)) uploaded += path
        }
        if (uploaded.isEmpty()) return imageUris.size
        // Nothing is written to kudos_images until the objects exist; if this fails the objects stay unreferenced (DEC-018).
        val recorded = loadCatching {
            postgrest.rpc(
                "record_kudos_images",
                JsonObject(
                    mapOf(
                        "p_kudos_id" to JsonPrimitive(kudosId),
                        "p_storage_paths" to JsonArray(uploaded.map(::JsonPrimitive)),
                    ),
                ),
            )
        }
        return if (recorded is LoadResult.Success) imageUris.size - uploaded.size else imageUris.size
    }

    private suspend fun uploadOne(path: String, uri: String): Boolean {
        val result = loadCatching {
            val bytes = encoder.encodeJpeg(uri) ?: return@loadCatching false
            // No overwrite: the bucket has no UPDATE policy and a resend keeps the same Kudos id (409 = already there).
            storage.from(IMAGES_BUCKET).upload(path, bytes) {
                upsert = false
                contentType = ContentType.Image.JPEG
            }
            true
        }
        return result is LoadResult.Success && result.value
    }

    private companion object {
        const val RECIPIENT_VIEW = "kudos_recipient_options"
        const val IMAGES_BUCKET = "kudos-images"
    }
}

@Serializable
private data class RecipientRow(
    val id: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("department_code") val departmentCode: String,
)

@Serializable
private data class HashtagRow(val id: String, val name: String)

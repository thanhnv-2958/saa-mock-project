package com.thanhdnv.saa.event

import android.util.Log
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.loadCatching
import com.thanhdnv.saa.content.localizedTextOf
import io.github.jan.supabase.postgrest.Postgrest
import java.time.OffsetDateTime
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

class SupabaseEventRepository(private val postgrest: Postgrest) : EventRepository {
    override suspend fun loadEvent(): LoadResult<EventRecord> = loadCatching {
        // limit(2), not 1: a second row breaks the "exactly one event" rule and must surface as an error.
        val rows = postgrest.from("event").select { limit(2) }.decodeList<EventRow>()
        // The count only, never row data. 0 rows usually means the request ran as anon (RLS), not an empty table.
        if (rows.size != 1) Log.w(TAG, "Event load got ${rows.size} rows, expected exactly one")
        require(rows.size == 1) { "expected exactly one event row, got ${rows.size}" }
        rows.single().toRecord()
    }

    private companion object {
        const val TAG = "SupabaseEventRepository"
    }
}

@Serializable
private data class EventRow(
    @SerialName("start_time") val startTime: String,
    @SerialName("venue_vn") val venueVn: String? = null,
    @SerialName("venue_en") val venueEn: String? = null,
    @SerialName("venue_ja") val venueJa: String? = null,
    @SerialName("livestream_note_vn") val livestreamNoteVn: String? = null,
    @SerialName("livestream_note_en") val livestreamNoteEn: String? = null,
    @SerialName("livestream_note_ja") val livestreamNoteJa: String? = null,
) {
    /** PostgREST sends timestamptz with an offset (`+00:00`); throws on anything unparseable. */
    fun toRecord() = EventRecord(
        startTime = OffsetDateTime.parse(startTime).toInstant(),
        venue = localizedTextOf("venue", venueVn, venueEn, venueJa),
        livestreamNote = localizedTextOf("livestream_note", livestreamNoteVn, livestreamNoteEn, livestreamNoteJa),
    )
}

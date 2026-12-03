package com.thanhdnv.saa.event

import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.LocalizedText
import java.time.Instant

/** The SAA event shown on Home. Texts carry all three languages; the caller picks one. */
data class EventRecord(val startTime: Instant, val venue: LocalizedText, val livestreamNote: LocalizedText)

interface EventRepository {
    /** Reads the single event row with the signed-in user's session. No row, or more than one, is a failure. */
    suspend fun loadEvent(): LoadResult<EventRecord>
}

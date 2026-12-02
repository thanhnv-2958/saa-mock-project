package com.thanhdnv.saa.ui.shell

import com.thanhdnv.saa.awards.AwardRecord
import com.thanhdnv.saa.awards.AwardRepository
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.LocalizedText
import com.thanhdnv.saa.event.EventRecord
import com.thanhdnv.saa.event.EventRepository
import java.time.Duration
import java.time.Instant
import java.util.concurrent.atomic.AtomicInteger

/** Event reads answer [result] at once and are counted; the test thread sets the result, the main thread reads it. */
internal class ScriptedEventRepository : EventRepository {
    @Volatile
    var result: LoadResult<EventRecord> = LoadResult.Success(shellTestEvent)

    val calls = AtomicInteger()

    override suspend fun loadEvent(): LoadResult<EventRecord> {
        calls.incrementAndGet()
        return result
    }
}

/** Award reads answer [result] at once and are counted. */
internal class ScriptedAwardRepository : AwardRepository {
    @Volatile
    var result: LoadResult<List<AwardRecord>> = LoadResult.Success(shellTestAwards)

    val calls = AtomicInteger()

    override suspend fun loadAwards(): LoadResult<List<AwardRecord>> {
        calls.incrementAndGet()
        return result
    }
}

/** Far enough ahead that "Coming soon" shows and the countdown never reaches zero during a run. */
internal val shellTestEvent = EventRecord(
    startTime = Instant.now().plus(Duration.ofDays(30)),
    venue = LocalizedText("Âu Cơ Art Center", "Au Co Art Center", null),
    livestreamNote = LocalizedText("Tường thuật trực tiếp tại Group Facebook Sun* Family", null, null),
)

internal val shellTestAwards = listOf(
    AwardRecord("top_talent", LocalizedText("Top Talent", null, null), LocalizedText("Mô tả Top Talent", null, null)),
    AwardRecord("mvp", LocalizedText("MVP", null, null), LocalizedText("Mô tả MVP", null, null)),
)

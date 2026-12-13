package com.thanhdnv.saa.ui.shell

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.platform.app.InstrumentationRegistry
import com.thanhdnv.saa.R
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.content.LocalizedText
import com.thanhdnv.saa.kudos.FilterOptions
import com.thanhdnv.saa.kudos.Hashtag
import com.thanhdnv.saa.kudos.HeartWriteResult
import com.thanhdnv.saa.kudos.KudoDetailData
import com.thanhdnv.saa.kudos.KudoImage
import com.thanhdnv.saa.kudos.KudosFilter
import com.thanhdnv.saa.kudos.KudosHeartRepository
import com.thanhdnv.saa.kudos.KudosPageCursor
import com.thanhdnv.saa.kudos.KudosPerson
import com.thanhdnv.saa.kudos.KudosRecord
import com.thanhdnv.saa.kudos.KudosRepository
import com.thanhdnv.saa.kudos.KudosStatsData
import com.thanhdnv.saa.kudos.LatestKudos
import com.thanhdnv.saa.kudos.MyKudosStats
import com.thanhdnv.saa.kudos.RecentGift
import com.thanhdnv.saa.kudos.SpotlightData
import com.thanhdnv.saa.kudos.SpotlightReceiver
import java.time.OffsetDateTime
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred

private val kudosTestTime: OffsetDateTime = OffsetDateTime.parse("2026-12-09T08:30:00+07:00")
private val dedicated = Hashtag("hashtag-1", "Dedicated")
private val inspring = Hashtag("hashtag-2", "Inspring")

/** Five Kudos, newest first; odd ones carry #Dedicated and go to CEVC1, even ones #Inspring and CECV10. Hearts 9..5. */
internal val shellTestKudos: List<KudosRecord> = (1..5).map { i ->
    val odd = i % 2 == 1
    KudosRecord(
        id = "kudos-$i",
        sender = KudosPerson("sender-$i", "Người gửi $i", "CECV10", null, 0),
        receiver = KudosPerson("receiver-$i", "Người nhận $i", if (odd) "CEVC1" else "CECV10", null, 0),
        title = null,
        content = "Lời cảm ơn số $i",
        createdAt = kudosTestTime.minusHours(i.toLong()),
        hashtags = listOf(if (odd) dedicated else inspring),
        heartsCount = 10 - i,
        heartedByMe = false,
        sentByMe = false,
    )
}

/**
 * Kudos reads answering at once. The Kudos tab's reads are counted in [calls]; the All Kudos pages go to and are counted
 * in [allKudosPages]. The lists apply the filter as the server does (hashtag and receiver department, AND); the other
 * blocks answer their configurable result. Every Kudos read shows the hearts in [myHearts], as the server would.
 */
internal class ScriptedKudosRepository : KudosRepository {
    @Volatile
    var spotlight: LoadResult<SpotlightData> = LoadResult.Success(
        SpotlightData(5, shellTestKudos.map { SpotlightReceiver(it.receiver.sunnerId, it.receiver.name) },
            LatestKudos(kudosTestTime, "Người nhận 1")),
    )

    @Volatile
    var stats: LoadResult<KudosStatsData> = LoadResult.Success(
        KudosStatsData(MyKudosStats(5, 2, 7, 1, 1, isSpecialDay = false),
            listOf(RecentGift(kudosTestTime, "Lê C", LocalizedText("Nhận được 1 áo phông SAA", null, null)))),
    )

    val calls = AtomicInteger()

    val detailCalls = AtomicInteger()
    val detailIds: MutableList<String> = CopyOnWriteArrayList()
    val goneKudos: MutableSet<String> = ConcurrentHashMap.newKeySet()

    @Volatile var detailImages: Map<String, List<KudoImage>> = emptyMap()

    @Volatile var failDetail = false

    @Volatile var detailGate: CompletableDeferred<Unit>? = null

    val allKudosPages = ScriptedAllKudosPages()

    /** Kudos I hearted through a [ScriptedKudosHeartRepository] that writes here: read with my heart, one more. */
    val myHearts: MutableSet<String> = ConcurrentHashMap.newKeySet()

    private fun KudosRecord.live() = if (id in myHearts) copy(heartsCount = heartsCount + 1, heartedByMe = true) else this

    private fun matching(filter: KudosFilter) = shellTestKudos.filter { kudos ->
        (filter.hashtagId == null || kudos.hashtags.any { it.id == filter.hashtagId }) &&
            (filter.department == null || kudos.receiver.departmentCode == filter.department)
    }

    private fun <T> counted(result: LoadResult<T>): LoadResult<T> = result.also { calls.incrementAndGet() }

    override suspend fun loadHighlight(filter: KudosFilter) =
        counted(LoadResult.Success(matching(filter).sortedByDescending { it.heartsCount }.take(5).map { it.live() }))

    override suspend fun loadAllKudos(filter: KudosFilter) =
        counted(LoadResult.Success(matching(filter).take(3).map { it.live() }))

    override suspend fun loadAllKudosPage(after: KudosPageCursor?) = allKudosPages.load(after) { it.live() }

    override suspend fun loadKudos(id: String) = counted(
        LoadResult.Success((shellTestKudos + allKudosPages.feed).firstOrNull { it.id == id }?.live()),
    )

    /**
     * The detail read: counted in [detailCalls] (never in [calls], which counts the tab's reads) with its id in
     * [detailIds]; images from [detailImages] (none by default); failing while [failDetail], and [goneKudos] answer
     * Success(null) like a deleted row. While [detailGate] is set the read waits for it.
     */
    override suspend fun loadKudoDetail(id: String): LoadResult<KudoDetailData?> {
        detailCalls.incrementAndGet()
        detailIds += id
        detailGate?.await()
        if (failDetail) return LoadResult.Failure
        val record = (shellTestKudos + allKudosPages.feed).firstOrNull { it.id == id && id !in goneKudos }?.live()
        return LoadResult.Success(record?.let { KudoDetailData(it, detailImages[id].orEmpty()) })
    }

    override suspend fun loadSpotlight() = counted(spotlight)

    override suspend fun loadStats() = counted(stats)

    override suspend fun loadFilterOptions() =
        counted(LoadResult.Success(FilterOptions(listOf(dedicated, inspring), listOf("CECV10", "CEVC1"))))
}

/** Heart writes answering [result] at once, counted; a done write lands in [server]'s hearts when one is given. */
internal class ScriptedKudosHeartRepository(private val server: ScriptedKudosRepository? = null) : KudosHeartRepository {
    @Volatile
    var result: HeartWriteResult = HeartWriteResult.Done

    val calls = AtomicInteger()

    override suspend fun add(kudosId: String) =
        result.also { calls.incrementAndGet(); if (it == HeartWriteResult.Done) server?.myHearts?.add(kudosId) }

    override suspend fun remove(kudosId: String) =
        result.also { calls.incrementAndGet(); if (it == HeartWriteResult.Done) server?.myHearts?.remove(kudosId) }
}

/** Reads of one Kudos tab open: Highlight, All Kudos, Spotlight, stats + gifts, filter options. */
internal const val KUDOS_OPEN_READS = 5

/** Highlight's first card: the card with the most hearts, Kudos 1. */
internal val kudosLoaded = hasText("Lời cảm ơn số 1")

internal fun SignedInShellTestHarness.kudosTitle(): SemanticsMatcher = hasText(text(R.string.kudos_title_all))

/** Opens the Kudos tab from another tab and waits for its cards. */
internal fun SignedInShellTestHarness.openKudosTab() {
    tapTab(SignedInShellTestHarness.TAB_KUDOS)
    waitForNode(kudosLoaded)
}

/** The filter button that reads [placeholder] (Hashtag / Phòng ban) and shows [shown]. */
internal fun SignedInShellTestHarness.kudosFilter(placeholder: Int, shown: String): SemanticsMatcher =
    hasContentDescription(text(R.string.a11y_kudos_filter, text(placeholder), shown)) and hasClickAction()

/** Opens the filter that shows [shown] and picks [option] in its menu. */
internal fun SignedInShellTestHarness.pickKudosFilter(placeholder: Int, shown: String, option: String) {
    compose.onNode(kudosFilter(placeholder, shown)).performClick()
    compose.onNode(kudosMenuRow(option)).performClick()
    waitForNode(kudosFilter(placeholder, option))
}

internal fun kudosMenuRow(label: String) = hasText(label) and hasClickAction() and hasAnyAncestor(isPopup())

/** Scrolls the Kudos page down to the ALL KUDOS title. */
internal fun SignedInShellTestHarness.scrollKudosDown() {
    compose.onNode(pageScroll).performScrollToNode(kudosTitle())
    check(pageScrollValue() > 0f) { "the Kudos page did not scroll" }
}

/** A heart button's spoken text in the current language: the plural count, then [state] (on / off / disabled). */
internal fun SignedInShellTestHarness.heartDescription(count: Int, @StringRes state: Int): String {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val configuration = Configuration(context.resources.configuration)
        .apply { setLocale(Locale.forLanguageTag(language.localeTag)) }
    val hearts = context.createConfigurationContext(configuration).resources
        .getQuantityString(R.plurals.kudos_heart_count, count, count)
    return "$hearts. ${text(state)}"
}

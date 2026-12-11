package com.thanhdnv.saa.ui.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import com.thanhdnv.saa.R
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.kudos.ALL_KUDOS_PAGE_SIZE
import com.thanhdnv.saa.kudos.KudosPageCursor
import com.thanhdnv.saa.kudos.KudosRecord
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CompletableDeferred

/** [count] Kudos for All Kudos, newest first, a minute apart, all newer than the tab's five; Kudos n says "Kudos số n". */
internal fun allKudosFeed(count: Int): List<KudosRecord> {
    val newest = shellTestKudos.first().createdAt.plusHours(1)
    return (1..count).map { n ->
        shellTestKudos.first().copy(id = "all-$n", content = "Kudos số $n", createdAt = newest.minusMinutes(n.toLong()))
    }
}

/**
 * The All Kudos pages of [ScriptedKudosRepository]: keyset pages of [ALL_KUDOS_PAGE_SIZE] over [feed], unfiltered,
 * strictly after the cursor in (created_at DESC, id ASC) order, like the server. Every request is counted in [calls]
 * with its cursor in [cursors]; while [gate] is set a request waits for it, and one cancelled meanwhile is counted in
 * [cancelled]. [failFirstPage] / [failNextPages] make those requests fail like the network.
 */
internal class ScriptedAllKudosPages {
    @Volatile var feed: List<KudosRecord> = shellTestKudos

    @Volatile var failFirstPage = false

    @Volatile var failNextPages = false

    @Volatile var gate: CompletableDeferred<Unit>? = null

    val calls = AtomicInteger()
    val cancelled = AtomicInteger()
    val cursors: MutableList<KudosPageCursor?> = CopyOnWriteArrayList()

    suspend fun load(after: KudosPageCursor?, live: (KudosRecord) -> KudosRecord): LoadResult<List<KudosRecord>> {
        calls.incrementAndGet()
        cursors += after
        try {
            gate?.await()
        } catch (e: CancellationException) {
            cancelled.incrementAndGet()
            throw e
        }
        if (if (after == null) failFirstPage else failNextPages) return LoadResult.Failure
        val page = feed.filter { kudos ->
            after == null || kudos.createdAt.isBefore(after.createdAt) ||
                (kudos.createdAt.isEqual(after.createdAt) && kudos.id > after.id)
        }
        return LoadResult.Success(page.take(ALL_KUDOS_PAGE_SIZE).map(live))
    }
}

/** The All Kudos list (frozen test hook) and one card of it by Kudos id. */
internal val allKudosList = hasTestTag("allKudosList")

internal fun allKudosCard(kudosId: String) = hasTestTag("allKudosCard:$kudosId")

/** The tab's "View all Kudos" button: its text is English in every language. */
internal val viewAllKudos = hasText("View all Kudos") and hasClickAction()

/** The shell header is up: its search button (a destination not built yet) is only drawn there. */
internal fun SignedInShellTestHarness.shellHeader(): SemanticsMatcher = hasContentDescription(text(R.string.a11y_home_search))

/** On the Kudos tab: scrolls to "View all Kudos", taps it and waits for the All Kudos list. */
internal fun SignedInShellTestHarness.openAllKudos() {
    compose.onNode(viewAllKudos).performScrollTo().performClick()
    waitForNode(allKudosList)
}

/** The All Kudos top-bar back button, by its spoken label in the current language. */
internal fun SignedInShellTestHarness.tapAllKudosBack() =
    compose.onNode(hasContentDescription(text(R.string.a11y_all_kudos_back)) and hasClickAction()).performClick()

/** Scrolls the All Kudos list until the item at [index] (cards are items 0..n-1) is on screen. */
internal fun SignedInShellTestHarness.scrollAllKudosTo(index: Int) =
    compose.onNode(allKudosList).performScrollToIndex(index)

package com.thanhdnv.saa.kudos

import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.home.BlockState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/**
 * F005 SC-002 / BR-003: Hashtag and Phòng ban combine with AND and apply to Highlight and All Kudos only;
 * reselecting a dropdown row clears it, a card's selected hashtag keeps it; a change drops the old filter's cards and
 * late answers and puts the carousel back on page 1; the page always stays within the cards on screen.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class KudosViewModelFilterTest : KudosViewModelTestBase() {
    @Test
    fun `a hashtag reloads both lists from page 1 and leaves the other blocks alone`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onHighlightPageChanged(2)

        vm.onHashtagSelected(HASHTAG)
        settle()

        val filter = KudosFilter(hashtagId = HASHTAG)
        assertEquals(filter, vm.state.value.filter)
        assertEquals(0, vm.state.value.highlightPage)
        assertEquals(listOf(KudosFilter(), filter), kudos.highlightFilters)
        assertEquals(listOf(KudosFilter(), filter), kudos.allKudosFilters)
        assertEquals(listOf(2, 2, 1, 1, 1), calls())
        // SM-001 Loaded -> Loading: the old filter's cards go, a spinner shows, and the pull indicator stays off.
        assertEquals(BlockState.Loading, vm.state.value.highlight)
        assertEquals(BlockState.Loading, vm.state.value.allKudos)
        assertFalse(vm.state.value.isRefreshing)
        assertEquals(BlockState.Loaded(sampleSpotlight), vm.state.value.spotlight)

        kudos.highlight.complete(LoadResult.Success(emptyList()))
        kudos.allKudos.complete(LoadResult.Success(emptyList()))
        settle()
        assertEquals(BlockState.Loaded(emptyList<KudosRecord>()), vm.state.value.highlight)
        assertFalse(vm.state.value.showErrorPopup)
    }

    @Test
    fun `selecting the selected hashtag again clears it`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onHashtagSelected(HASHTAG)
        settle()

        vm.onHashtagSelected(HASHTAG)
        settle()

        assertEquals(KudosFilter(), vm.state.value.filter)
        assertEquals(KudosFilter(), kudos.highlightFilters.last())
        assertEquals(3, kudos.highlight.calls)
    }

    @Test
    fun `a department combines with the hashtag and reselecting it clears only it`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onHashtagSelected(HASHTAG)
        vm.onDepartmentSelected(DEPARTMENT)
        settle()
        val both = KudosFilter(hashtagId = HASHTAG, department = DEPARTMENT)
        assertEquals(both, vm.state.value.filter)
        assertEquals(both, kudos.highlightFilters.last())
        assertEquals(both, kudos.allKudosFilters.last())

        vm.onDepartmentSelected(DEPARTMENT)
        settle()
        assertEquals(KudosFilter(hashtagId = HASHTAG), vm.state.value.filter)
        assertEquals(KudosFilter(hashtagId = HASHTAG), kudos.allKudosFilters.last())
    }

    @Test
    fun `a card hashtag sets the filter and the selected one keeps it without a reload`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onCardHashtagTap(HASHTAG)
        settle()
        assertEquals(KudosFilter(hashtagId = HASHTAG), vm.state.value.filter)
        assertEquals(2, kudos.highlight.calls)

        vm.onCardHashtagTap(HASHTAG)
        settle()
        assertEquals(KudosFilter(hashtagId = HASHTAG), vm.state.value.filter)
        assertEquals(listOf(2, 2, 1, 1, 1), calls())

        vm.onCardHashtagTap(OTHER_HASHTAG)
        settle()
        assertEquals(KudosFilter(hashtagId = OTHER_HASHTAG), vm.state.value.filter)
        assertEquals(3, kudos.highlight.calls)
    }

    @Test
    fun `a late answer for the old filter is dropped`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onHashtagSelected(HASHTAG)
        settle()
        vm.onDepartmentSelected(DEPARTMENT)
        settle()

        // The hashtag-only requests were cancelled: only the newest filter's request can still answer.
        assertEquals(1, kudos.highlight.inFlight)
        assertEquals(1, kudos.allKudos.inFlight)
        val filtered = highlightCards.take(1)
        kudos.highlight.complete(LoadResult.Success(filtered))
        settle()
        assertEquals(BlockState.Loaded(filtered), vm.state.value.highlight)
    }

    @Test
    fun `a filtered load that fails shows no card of the old filter`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onHashtagSelected(HASHTAG)
        settle()
        kudos.highlight.complete(LoadResult.Failure)
        kudos.allKudos.complete(LoadResult.Success(emptyList()))
        settle()

        assertEquals(BlockState.Failed<List<KudosRecord>>(null), vm.state.value.highlight)
        vm.onErrorClose()
        assertEquals(BlockState.Dismissed, vm.state.value.highlight)
    }

    @Test
    fun `the page stays within the cards on screen, also after a refresh with fewer cards`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onHighlightPageChanged(7)
        assertEquals(2, vm.state.value.highlightPage)
        vm.onHighlightPageChanged(-1)
        assertEquals(0, vm.state.value.highlightPage)
        vm.onHighlightPageChanged(2)

        vm.onPullToRefresh()
        settle()
        assertEquals(2, vm.state.value.highlightPage)
        answerAll(highlight = highlightCards.take(1))
        settle()

        assertEquals(0, vm.state.value.highlightPage)
    }

    @Test
    fun `a filter chosen before the first open is used by that open`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onHashtagSelected(HASHTAG)
        settle()
        assertEquals(listOf(0, 0, 0, 0, 0), calls())

        vm.onOpened()
        settle()

        assertEquals(listOf(KudosFilter(hashtagId = HASHTAG)), kudos.highlightFilters)
        assertEquals(listOf(KudosFilter(hashtagId = HASHTAG)), kudos.allKudosFilters)
    }
}

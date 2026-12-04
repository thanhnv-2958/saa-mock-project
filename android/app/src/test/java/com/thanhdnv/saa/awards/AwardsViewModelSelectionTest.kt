package com.thanhdnv.saa.awards

import com.thanhdnv.saa.awards.AwardsScrollTarget.ImageBlock
import com.thanhdnv.saa.awards.AwardsScrollTarget.Top
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.home.BlockState
import com.thanhdnv.saa.home.refreshedAwards
import com.thanhdnv.saa.home.sampleAwards
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** F004 BR-008 through the ViewModel: entry points, menu, scroll requests and the fallback when data changes. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class AwardsViewModelSelectionTest : AwardsViewModelTestBase() {
    private val sampleIds = sampleAwards.map { it.id }
    private val newId = "award-new"

    @Test
    fun `the first open shows the first award with no scroll request`() = runTest(dispatcher) {
        val vm = loadedViewModel()

        assertEquals(AwardsSelection(), vm.state.value.selection)
        assertEquals(FIRST_ID, vm.state.value.selection.effectiveId(sampleIds))
    }

    @Test
    fun `a Chi tiet id set before the data arrives is selected once the data holds it`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.openAt(SECOND_ID)
        vm.onOpened()
        settle()
        assertEquals(AwardsState(BlockState.Loading, AwardsSelection(SECOND_ID, Top)), vm.state.value)

        awards.loads.complete(LoadResult.Success(sampleAwards))
        settle()

        assertEquals(AwardsSelection(SECOND_ID, Top), vm.state.value.selection)
    }

    @Test
    fun `a Chi tiet id missing from the data that arrives falls back to the first award from the top`() =
        runTest(dispatcher) {
            val vm = newViewModel()
            vm.openAt("award-deleted")
            vm.onOpened()
            settle()

            awards.loads.complete(LoadResult.Success(sampleAwards))
            settle()

            assertEquals(AwardsSelection(null, Top), vm.state.value.selection)
            assertEquals(FIRST_ID, vm.state.value.selection.effectiveId(sampleIds))
        }

    @Test
    fun `entry points on loaded data set the award and scroll to the top`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onAwardSelected(SECOND_ID)
        vm.onScrollHandled()

        vm.openAt(null)
        assertEquals(AwardsSelection(null, Top), vm.state.value.selection)

        vm.onScrollHandled()
        vm.openAt(SECOND_ID)
        assertEquals(AwardsSelection(SECOND_ID, Top), vm.state.value.selection)
        assertEquals(1, awards.loads.calls)
    }

    @Test
    fun `a Chi tiet id missing from the data on screen falls back to the first award at once, and stays there`() =
        runTest(dispatcher) {
            val vm = loadedViewModel()
            vm.onAwardSelected(SECOND_ID)
            vm.onScrollHandled()

            vm.openAt(newId) // Home's newer list holds an award this screen has not loaded yet
            assertEquals(AwardsSelection(null, Top), vm.state.value.selection)

            vm.onScrollHandled()
            vm.onPullToRefresh()
            settle()
            awards.loads.complete(LoadResult.Success(sampleAwards + sampleAwards.first().copy(id = newId)))
            settle()
            assertEquals("no jump to it without a scroll request", AwardsSelection(), vm.state.value.selection)
        }

    @Test
    fun `a menu choice scrolls to the image block, and a handled scroll clears the request`() = runTest(dispatcher) {
        val vm = loadedViewModel()

        vm.onAwardSelected(SECOND_ID)
        assertEquals(AwardsSelection(SECOND_ID, ImageBlock), vm.state.value.selection)

        vm.onScrollHandled()
        assertEquals(AwardsSelection(SECOND_ID), vm.state.value.selection)

        vm.onAwardSelected(SECOND_ID)
        assertEquals(AwardsSelection(SECOND_ID, ImageBlock), vm.state.value.selection)
        assertEquals(1, awards.loads.calls)
    }

    @Test
    fun `a refresh that keeps the selected award keeps the selection and asks for no scroll`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onAwardSelected(SECOND_ID)
        vm.onScrollHandled()

        vm.onPullToRefresh()
        settle()
        awards.loads.complete(LoadResult.Success(sampleAwards))
        settle()

        assertEquals(AwardsState(BlockState.Loaded(sampleAwards), AwardsSelection(SECOND_ID)), vm.state.value)
    }

    @Test
    fun `a refresh that removes the selected award falls back to the first award from the top`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onAwardSelected(SECOND_ID)
        vm.onScrollHandled()

        vm.onPullToRefresh()
        settle()
        awards.loads.complete(LoadResult.Success(refreshedAwards))
        settle()

        assertEquals(AwardsState(BlockState.Loaded(refreshedAwards), AwardsSelection(null, Top)), vm.state.value)
    }

    @Test
    fun `a failed refresh and Close keep the selection`() = runTest(dispatcher) {
        val vm = loadedViewModel()
        vm.onAwardSelected(SECOND_ID)
        vm.onScrollHandled()

        vm.onPullToRefresh()
        settle()
        awards.loads.complete(LoadResult.Failure)
        settle()
        vm.onErrorClose()

        assertEquals(AwardsState(BlockState.Loaded(sampleAwards), AwardsSelection(SECOND_ID)), vm.state.value)
    }
}

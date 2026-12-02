package com.thanhdnv.saa.language

import app.cash.turbine.test
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LanguageViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `state is null until the stored language loads`() = runTest(dispatcher) {
        val vm = LanguageViewModel(FakeLanguageRepository(initial = AppLanguage.JA))
        vm.language.test {
            assertEquals(null, awaitItem())
            assertEquals(AppLanguage.JA, awaitItem())
        }
    }

    @Test
    fun `selecting a new language updates state and writes once`() = runTest(dispatcher) {
        val repo = FakeLanguageRepository()
        val vm = LanguageViewModel(repo)
        advanceUntilIdle()

        vm.onLanguageSelected(AppLanguage.EN)
        advanceUntilIdle()

        assertEquals(AppLanguage.EN, vm.language.value)
        assertEquals(listOf(AppLanguage.EN), repo.writes)
    }

    @Test
    fun `reselecting the current language does not write`() = runTest(dispatcher) {
        val repo = FakeLanguageRepository(initial = AppLanguage.EN)
        val vm = LanguageViewModel(repo)
        advanceUntilIdle()

        vm.onLanguageSelected(AppLanguage.EN)
        advanceUntilIdle()

        assertEquals(emptyList<AppLanguage>(), repo.writes)
    }

    @Test
    fun `rapid successive selections end on the last one, written in order`() = runTest(dispatcher) {
        val repo = FakeLanguageRepository()
        val vm = LanguageViewModel(repo)
        advanceUntilIdle()

        vm.onLanguageSelected(AppLanguage.EN)
        vm.onLanguageSelected(AppLanguage.JA)
        advanceUntilIdle()

        assertEquals(AppLanguage.JA, vm.language.value)
        assertEquals(listOf(AppLanguage.EN, AppLanguage.JA), repo.writes)
    }

    @Test
    fun `write failure keeps the new language for this session`() = runTest(dispatcher) {
        val repo = FakeLanguageRepository(failWrites = true)
        val vm = LanguageViewModel(repo)
        advanceUntilIdle()

        vm.onLanguageSelected(AppLanguage.JA)
        advanceUntilIdle()

        assertEquals(AppLanguage.JA, vm.language.value)
    }

    @Test
    fun `a selection made before the load finishes is not overwritten by it`() = runTest(dispatcher) {
        val vm = LanguageViewModel(FakeLanguageRepository(initial = AppLanguage.JA))

        vm.onLanguageSelected(AppLanguage.EN)
        advanceUntilIdle()

        assertEquals(AppLanguage.EN, vm.language.value)
    }

    private class FakeLanguageRepository(
        initial: AppLanguage = AppLanguage.VN,
        private val failWrites: Boolean = false,
    ) : LanguageRepository {
        private val stored = MutableStateFlow(initial)
        val writes = mutableListOf<AppLanguage>()

        override val language: Flow<AppLanguage> = stored

        override suspend fun setLanguage(language: AppLanguage) {
            writes += language
            if (failWrites) throw IOException("disk full")
            stored.value = language
        }
    }
}

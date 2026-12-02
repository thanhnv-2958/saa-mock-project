package com.thanhdnv.saa.language

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LanguageRepositoryTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun storeIn(file: File): Pair<DataStore<Preferences>, Job> {
        val job = SupervisorJob()
        val store = PreferenceDataStoreFactory.create(
            scope = CoroutineScope(Dispatchers.IO + job),
            produceFile = { file },
        )
        return store to job
    }

    @Test
    fun `first launch emits VN`() = runTest {
        val (store, job) = storeIn(tmp.newFile("first.preferences_pb"))
        assertEquals(AppLanguage.VN, DataStoreLanguageRepository(store).language.first())
        job.cancelAndJoin()
    }

    @Test
    fun `selected language persists across a new repository on the same file`() = runTest {
        val file = tmp.newFile("persist.preferences_pb")
        val (firstStore, firstJob) = storeIn(file)
        DataStoreLanguageRepository(firstStore).setLanguage(AppLanguage.JA)
        firstJob.cancelAndJoin() // simulates the process ending: DataStore allows one instance per file

        val (secondStore, secondJob) = storeIn(file)
        assertEquals(AppLanguage.JA, DataStoreLanguageRepository(secondStore).language.first())
        secondJob.cancelAndJoin()
    }

    @Test
    fun `corrupt stored value falls back to VN`() = runTest {
        val (store, job) = storeIn(tmp.newFile("corrupt.preferences_pb"))
        store.edit { it[stringPreferencesKey("app_language")] = "xx" }
        assertEquals(AppLanguage.VN, DataStoreLanguageRepository(store).language.first())
        job.cancelAndJoin()
    }

    @Test
    fun `read IOException falls back to VN instead of crashing`() = runTest {
        val repository = DataStoreLanguageRepository(FailingDataStore())
        assertEquals(AppLanguage.VN, repository.language.first())
    }

    @Test
    fun `write failure is surfaced to the caller`() = runTest {
        val repository = DataStoreLanguageRepository(FailingDataStore())
        try {
            repository.setLanguage(AppLanguage.EN)
            fail("expected IOException")
        } catch (expected: IOException) {
            assertEquals("disk write failed", expected.message)
        }
    }

    private class FailingDataStore : DataStore<Preferences> {
        override val data: Flow<Preferences> = flow { throw IOException("disk read failed") }
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            throw IOException("disk write failed")
    }
}

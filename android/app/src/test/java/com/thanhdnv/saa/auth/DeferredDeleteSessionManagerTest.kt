package com.thanhdnv.saa.auth

import io.github.jan.supabase.auth.exception.NoSessionFoundException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeferredDeleteSessionManagerTest {
    private val store = InMemorySessionStore()

    @Test
    fun `save and load pass through and record the stored account`() = runTest {
        val manager = DeferredDeleteSessionManager(store)
        val session = sampleSession()

        manager.saveSession(session)

        assertEquals(session, store.stored)
        assertEquals(session, manager.loadSession())
        assertEquals(StoredAccount(SUNNER_EMAIL), manager.storedAccount.value)
    }

    @Test
    fun `SDK delete outside allowDeletion keeps the session and reports the block`() = runTest {
        val manager = DeferredDeleteSessionManager(store)
        manager.saveSession(sampleSession())

        manager.deleteSession()

        assertEquals(0, store.deleteCalls)
        assertEquals(sampleSession().accessToken, store.stored?.accessToken)
        assertTrue(manager.deletionBlocked.value)
        assertEquals(StoredAccount(SUNNER_EMAIL), manager.storedAccount.value)
    }

    @Test
    fun `after a blocked delete a new manager over the same storage still loads the session (app killed)`() = runTest {
        val beforeKill = DeferredDeleteSessionManager(store)
        beforeKill.saveSession(sampleSession())
        beforeKill.deleteSession()

        val afterRestart = DeferredDeleteSessionManager(store)

        assertEquals(SUNNER_EMAIL, afterRestart.loadSession().user?.email)
        assertEquals(StoredAccount(SUNNER_EMAIL), afterRestart.storedAccount.value)
        assertFalse(afterRestart.deletionBlocked.value)
    }

    @Test
    fun `delete inside allowDeletion removes the session and clears the block`() = runTest {
        val manager = DeferredDeleteSessionManager(store)
        manager.saveSession(sampleSession())
        manager.deleteSession()

        manager.allowDeletion { manager.deleteSession() }

        assertEquals(1, store.deleteCalls)
        assertNull(store.stored)
        assertFalse(manager.deletionBlocked.value)
        assertNull(manager.storedAccount.value)
    }

    @Test
    fun `permission does not leak outside the allowDeletion block`() = runTest {
        val manager = DeferredDeleteSessionManager(store)
        manager.saveSession(sampleSession())
        manager.allowDeletion { }

        manager.deleteSession()

        assertEquals(0, store.deleteCalls)
        assertTrue(manager.deletionBlocked.value)
    }

    @Test
    fun `load with nothing stored throws NoSessionFound and records no account`() = runTest {
        val manager = DeferredDeleteSessionManager(store)

        val error = runCatching { manager.loadSession() }.exceptionOrNull()

        assertTrue(error is NoSessionFoundException)
        assertNull(manager.storedAccount.value)
    }
}

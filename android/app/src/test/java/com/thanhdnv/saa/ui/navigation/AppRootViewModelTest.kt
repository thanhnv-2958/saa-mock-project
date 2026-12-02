package com.thanhdnv.saa.ui.navigation

import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.ui.home.FakeSessionAuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppRootViewModelTest {
    private val repository = FakeSessionAuthRepository(AuthSessionState.Loading)
    private lateinit var viewModel: AppRootViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = AppRootViewModel(repository)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `unread session keeps the root loading and not ready`() {
        assertEquals(RootUiState.Loading, viewModel.uiState.value)
        assertFalse(viewModel.isReady)
    }

    @Test
    fun `signed out shows login`() {
        repository.sessionState.value = AuthSessionState.SignedOut

        assertEquals(RootUiState.Login, viewModel.uiState.value)
        assertTrue(viewModel.isReady)
    }

    @Test
    fun `signed in shows the signed-in shell without the expired dialog`() {
        repository.sessionState.value = AuthSessionState.SignedIn(EMAIL)

        assertEquals(RootUiState.SignedIn(EMAIL, showSessionExpired = false), viewModel.uiState.value)
        assertTrue(viewModel.isReady)
    }

    @Test
    fun `rejected session keeps the signed-in shell underneath the expired dialog`() {
        repository.sessionState.value = AuthSessionState.Rejected(EMAIL)

        assertEquals(RootUiState.SignedIn(EMAIL, showSessionExpired = true), viewModel.uiState.value)
    }

    @Test
    fun `root follows the session from login to the shell to expired and back to login`() {
        val seen = mutableListOf(viewModel.uiState.value)
        listOf(
            AuthSessionState.SignedOut,
            AuthSessionState.SignedIn(EMAIL),
            AuthSessionState.Rejected(EMAIL),
            AuthSessionState.SignedOut,
        ).forEach {
            repository.sessionState.value = it
            seen += viewModel.uiState.value
        }

        assertEquals(
            listOf(
                RootUiState.Loading,
                RootUiState.Login,
                RootUiState.SignedIn(EMAIL, showSessionExpired = false),
                RootUiState.SignedIn(EMAIL, showSessionExpired = true),
                RootUiState.Login,
            ),
            seen,
        )
    }

    @Test
    fun `relaunch with a stored session starts in the signed-in shell, offline included`() {
        // The repository reports a stored session as SignedIn even when the refresh failed offline (phase 05).
        val relaunched = AppRootViewModel(FakeSessionAuthRepository(AuthSessionState.SignedIn(EMAIL)))

        assertEquals(RootUiState.SignedIn(EMAIL, showSessionExpired = false), relaunched.uiState.value)
        assertTrue(relaunched.isReady)
    }

    @Test
    fun `relaunch with a still-unacknowledged rejection shows the expired dialog again`() {
        val relaunched = AppRootViewModel(FakeSessionAuthRepository(AuthSessionState.Rejected(EMAIL)))

        assertEquals(RootUiState.SignedIn(EMAIL, showSessionExpired = true), relaunched.uiState.value)
    }

    private companion object {
        const val EMAIL = "sunner@sun-asterisk.com"
    }
}

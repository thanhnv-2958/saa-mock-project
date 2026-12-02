package com.thanhdnv.saa.auth

import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import app.cash.turbine.test
import java.security.MessageDigest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class LoginViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val activity: Context = ContextWrapper(null)
    private val provider = FakeIdTokenProvider()
    private val repository = FakeAuthRepository()
    private var online = true
    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        viewModel = LoginViewModel(provider, repository) { online }
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `successful sign-in goes idle, loading, success`() = runTest(dispatcher) {
        viewModel.uiState.test {
            assertEquals(SignInUiState.Idle, awaitItem())
            viewModel.onLoginClick(activity)
            assertEquals(SignInUiState.Loading, awaitItem())
            assertEquals(SignInUiState.Success, awaitItem())
        }
        assertEquals(listOf("google-id-token"), repository.idTokens)
    }

    @Test
    fun `cancelling the picker returns to idle without an error`() = runTest(dispatcher) {
        provider.failure = GetCredentialCancellationException()

        viewModel.onLoginClick(activity)
        advanceUntilIdle()

        assertEquals(SignInUiState.Idle, viewModel.uiState.value)
        assertEquals(0, repository.idTokens.size)
    }

    @Test
    fun `offline shows the network error without opening the picker`() = runTest(dispatcher) {
        online = false

        viewModel.onLoginClick(activity)
        advanceUntilIdle()

        assertEquals(SignInUiState.Error(SignInErrorType.Network), viewModel.uiState.value)
        assertEquals(0, provider.calls)
    }

    @Test
    fun `picker failure is a generic error`() = runTest(dispatcher) {
        provider.failure = NoCredentialException()

        viewModel.onLoginClick(activity)
        advanceUntilIdle()

        assertEquals(SignInUiState.Error(SignInErrorType.Generic), viewModel.uiState.value)
    }

    @Test
    fun `repository failure types reach the state unchanged`() = runTest(dispatcher) {
        SignInErrorType.entries.forEach { type ->
            repository.result = SignInResult.Failure(type)

            viewModel.onLoginClick(activity)
            advanceUntilIdle()

            assertEquals(SignInUiState.Error(type), viewModel.uiState.value)
        }
    }

    @Test
    fun `taps while loading are ignored - one picker request only`() = runTest(dispatcher) {
        val pickerOpen = CompletableDeferred<String>()
        provider.pending = pickerOpen

        viewModel.onLoginClick(activity)
        viewModel.onLoginClick(activity)
        advanceUntilIdle()
        viewModel.onLoginClick(activity)
        advanceUntilIdle()
        assertEquals(SignInUiState.Loading, viewModel.uiState.value)

        pickerOpen.complete("google-id-token")
        advanceUntilIdle()

        assertEquals(1, provider.calls)
        assertEquals(1, repository.idTokens.size)
        assertEquals(SignInUiState.Success, viewModel.uiState.value)
    }

    @Test
    fun `retry after an error clears the error and loads again`() = runTest(dispatcher) {
        repository.result = SignInResult.Failure(SignInErrorType.Generic)
        viewModel.onLoginClick(activity)
        advanceUntilIdle()
        repository.result = SignInResult.Success
        val pickerOpen = CompletableDeferred<String>()
        provider.pending = pickerOpen

        viewModel.onLoginClick(activity)
        advanceUntilIdle()
        assertEquals(SignInUiState.Loading, viewModel.uiState.value)

        pickerOpen.complete("google-id-token")
        advanceUntilIdle()
        assertEquals(SignInUiState.Success, viewModel.uiState.value)
        assertEquals(2, provider.calls)
    }

    @Test
    fun `after Success then SignedOut, a tap starts a new sign-in`() = runTest(dispatcher) {
        viewModel.onLoginClick(activity)
        advanceUntilIdle()
        assertEquals(SignInUiState.Success, viewModel.uiState.value)

        repository.sessionState.value = AuthSessionState.SignedOut // logout, or OK on the expired dialog
        advanceUntilIdle()
        assertEquals(SignInUiState.Idle, viewModel.uiState.value)

        viewModel.onLoginClick(activity)
        advanceUntilIdle()
        assertEquals(2, provider.calls)
        assertEquals(SignInUiState.Success, viewModel.uiState.value)
    }

    @Test
    fun `an error from an earlier attempt is gone when Login comes back after the session ends`() = runTest(dispatcher) {
        repository.result = SignInResult.Failure(SignInErrorType.Network)
        viewModel.onLoginClick(activity)
        advanceUntilIdle()

        repository.sessionState.value = AuthSessionState.SignedIn(SUNNER_EMAIL)
        advanceUntilIdle()
        repository.sessionState.value = AuthSessionState.SignedOut
        advanceUntilIdle()

        assertEquals(SignInUiState.Idle, viewModel.uiState.value)
    }

    @Test
    fun `Google gets the hash of the nonce that Supabase gets raw`() = runTest(dispatcher) {
        viewModel.onLoginClick(activity)
        advanceUntilIdle()

        val raw = repository.rawNonces.single()
        val expectedHash = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
            .joinToString("") { "%02x".format(it) }
        assertEquals(expectedHash, provider.hashedNonces.single())
    }
}

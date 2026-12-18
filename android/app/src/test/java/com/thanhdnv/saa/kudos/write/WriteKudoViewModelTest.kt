package com.thanhdnv.saa.kudos.write

import com.thanhdnv.saa.auth.AuthSessionState
import com.thanhdnv.saa.content.LoadResult
import com.thanhdnv.saa.kudos.KUDO_IMAGES_MAX
import com.thanhdnv.saa.ui.home.FakeSessionAuthRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Shared setup: a signed-in session, a fake compose repository the test answers, and a test Main. */
@OptIn(ExperimentalCoroutinesApi::class)
internal abstract class WriteKudoViewModelTestBase {
    protected val dispatcher = StandardTestDispatcher()
    protected val auth = FakeSessionAuthRepository(AuthSessionState.SignedIn(EMAIL))
    protected val repo = FakeKudosComposeRepository()

    @Before
    fun setMain() = Dispatchers.setMain(dispatcher)

    @After
    fun resetMain() = Dispatchers.resetMain()

    protected fun TestScope.newViewModel(): WriteKudoViewModel = WriteKudoViewModel(auth, repo).also { advanceUntilIdle() }

    protected fun TestScope.settle() = advanceUntilIdle()

    /** Every event the ViewModel sends from now on, collected (eagerly) the way the route does. */
    protected fun TestScope.collectEvents(vm: WriteKudoViewModel): List<WriteKudoEvent> =
        mutableListOf<WriteKudoEvent>().also {
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(it) }
        }

    protected fun TestScope.openRecipients(vm: WriteKudoViewModel) {
        vm.onRecipientFieldTap()
        settle()
        repo.recipients.complete(LoadResult.Success(recipients))
        settle()
    }

    protected fun TestScope.openHashtags(vm: WriteKudoViewModel) {
        vm.onAddHashtagTap()
        settle()
        repo.hashtags.complete(LoadResult.Success(hashtags))
        settle()
    }

    /** Recipient r1, title, content and hashtag h1 are filled in; [images] are attached. */
    protected fun TestScope.fillValidForm(vm: WriteKudoViewModel, images: List<String> = emptyList()) {
        openRecipients(vm)
        vm.onRecipientPicked("r1")
        vm.onTitleChange("  Cảm ơn  ")
        vm.onContentChange("  Nội dung  ")
        openHashtags(vm)
        vm.onHashtagPicked("h1")
        vm.onImagesPicked(images)
        settle()
    }

    protected companion object {
        const val EMAIL = "sunner@example.invalid"
        val recipients = listOf(
            RecipientOption("r1", "Dương Huỳnh Xuân Nhật", "CEVC1"),
            RecipientOption("r2", "Nguyễn Văn Đức", "CEVC2"),
        )
        val hashtags = List(6) { HashtagOption("h${it + 1}", "TAG ${it + 1}") }
    }
}

/** F007 A2-A5, A10, SM-005 Editing part: options loading, chips, images, touched fields, session reset. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class WriteKudoViewModelTest : WriteKudoViewModelTestBase() {
    @Test
    fun `a new form is empty, untouched and editing`() = runTest(dispatcher) {
        val form = newViewModel().state.value
        assertEquals(WriteKudoFormState(kudosId = form.kudosId), form)
        assertTrue(form.touched.isEmpty())
        assertEquals(WriteKudoPhase.Editing, form.phase)
    }

    @Test
    fun `the first recipient picker open loads once and a reopen keeps the list`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onRecipientFieldTap()
        settle()
        assertTrue(vm.state.value.recipientPickerOpen)
        assertEquals(OptionsState.Loading, vm.state.value.recipients)
        vm.onRecipientFieldTap()
        settle()
        assertEquals(1, repo.recipients.calls)

        repo.recipients.complete(LoadResult.Success(recipients))
        settle()
        assertEquals(OptionsState.Loaded(recipients), vm.state.value.recipients)
        vm.onRecipientPickerDismiss()
        vm.onRecipientFieldTap()
        settle()
        assertEquals(1, repo.recipients.calls)
    }

    @Test
    fun `a failed load is one event, closes the picker and the next open retries`() = runTest(dispatcher) {
        val vm = newViewModel()
        val events = collectEvents(vm)
        vm.onRecipientFieldTap()
        settle()
        repo.recipients.complete(LoadResult.Failure)
        settle()

        assertEquals(listOf<WriteKudoEvent>(WriteKudoEvent.OptionsLoadFailed), events)
        assertEquals(OptionsState.Idle, vm.state.value.recipients)
        assertFalse(vm.state.value.recipientPickerOpen)

        vm.onRecipientFieldTap()
        settle()
        assertEquals(2, repo.recipients.calls)
        repo.recipients.complete(LoadResult.Success(recipients))
        settle()
        assertEquals(OptionsState.Loaded(recipients), vm.state.value.recipients)
    }

    @Test
    fun `a 401 on the hashtag load with a rejected session is silent`() = runTest(dispatcher) {
        auth.validationOutcome = AuthSessionState.Rejected(EMAIL)
        val vm = newViewModel()
        val events = collectEvents(vm)
        vm.onAddHashtagTap()
        settle()
        repo.hashtags.complete(LoadResult.Unauthorized)
        settle()

        assertEquals(emptyList<WriteKudoEvent>(), events)
        assertEquals(1, auth.validateCalls)
        assertEquals(OptionsState.Idle, vm.state.value.hashtagOptions)
    }

    @Test
    fun `a 401 on the recipient load while the session stays valid is an ordinary failure`() = runTest(dispatcher) {
        auth.validationOutcome = null
        val vm = newViewModel()
        val events = collectEvents(vm)
        vm.onRecipientFieldTap()
        settle()
        repo.recipients.complete(LoadResult.Unauthorized)
        settle()

        assertEquals(listOf<WriteKudoEvent>(WriteKudoEvent.OptionsLoadFailed), events)
        assertEquals(1, auth.validateCalls)
    }

    @Test
    fun `a session that is not ready fails the load without sending it`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Boolean>()
        auth.readyGate = gate
        val vm = newViewModel()
        val events = collectEvents(vm)
        vm.onRecipientFieldTap()
        settle()
        gate.complete(false)
        settle()

        assertEquals(0, repo.recipients.calls)
        assertEquals(listOf<WriteKudoEvent>(WriteKudoEvent.OptionsLoadFailed), events)
    }

    @Test
    fun `picking a recipient sets it, clears the query and closes the picker`() = runTest(dispatcher) {
        val vm = newViewModel()
        openRecipients(vm)
        vm.onRecipientQueryChange("duc")
        assertEquals("duc", vm.state.value.recipientQuery)
        vm.onRecipientPicked("r2")

        val form = vm.state.value
        assertEquals(recipients[1], form.recipient)
        assertEquals("", form.recipientQuery)
        assertFalse(form.recipientPickerOpen)
        vm.onRecipientPicked("unknown")
        assertEquals(recipients[1], vm.state.value.recipient)
    }

    @Test
    fun `dismissing the recipient picker without a pick touches the field`() = runTest(dispatcher) {
        val vm = newViewModel()
        openRecipients(vm)
        assertTrue(vm.state.value.touched.isEmpty())
        vm.onRecipientQueryChange("zz")
        vm.onRecipientPickerDismiss()

        assertEquals(setOf(WriteKudoField.Recipient), vm.state.value.touched)
        assertFalse(vm.state.value.recipientPickerOpen)
        assertEquals("", vm.state.value.recipientQuery)
    }

    @Test
    fun `hashtags add in order, never twice, at most five, and the picked one closes the picker`() = runTest(dispatcher) {
        val vm = newViewModel()
        openHashtags(vm)
        vm.onHashtagPicked("h1")
        assertFalse(vm.state.value.hashtagPickerOpen)
        vm.onHashtagPicked("h1")
        assertEquals(listOf(hashtags[0]), vm.state.value.hashtags)

        for (i in 2..6) {
            vm.onAddHashtagTap()
            vm.onHashtagPicked("h$i")
        }
        assertEquals(hashtags.take(5), vm.state.value.hashtags)
        vm.onAddHashtagTap()
        assertFalse(vm.state.value.hashtagPickerOpen)
        assertEquals(1, repo.hashtags.calls)
    }

    @Test
    fun `removing the last hashtag touches the field, removing another does not`() = runTest(dispatcher) {
        val vm = newViewModel()
        openHashtags(vm)
        vm.onHashtagPicked("h1")
        vm.onAddHashtagTap()
        vm.onHashtagPicked("h2")
        vm.onRemoveHashtag("h1")
        assertEquals(listOf(hashtags[1]), vm.state.value.hashtags)
        assertTrue(vm.state.value.touched.isEmpty())
        vm.onRemoveHashtag("h2")
        assertEquals(setOf(WriteKudoField.Hashtags), vm.state.value.touched)
    }

    @Test
    fun `dismissing the hashtag picker with none chosen touches the field`() = runTest(dispatcher) {
        val vm = newViewModel()
        openHashtags(vm)
        vm.onHashtagPickerDismiss()
        assertEquals(setOf(WriteKudoField.Hashtags), vm.state.value.touched)
        assertFalse(vm.state.value.hashtagPickerOpen)
    }

    @Test
    fun `images append in order, stop at the cap and remove by index`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onImagesPicked(listOf("u1", "u2", "u3"))
        vm.onImagesPicked(listOf("u4", "u5", "u6", "u7"))
        assertEquals(listOf("u1", "u2", "u3", "u4", "u5"), vm.state.value.imageUris)
        assertEquals(KUDO_IMAGES_MAX, vm.state.value.imageUris.size)

        vm.onRemoveImage(1)
        assertEquals(listOf("u1", "u3", "u4", "u5"), vm.state.value.imageUris)
        vm.onRemoveImage(9)
        vm.onRemoveImage(-1)
        assertEquals(listOf("u1", "u3", "u4", "u5"), vm.state.value.imageUris)
    }

    @Test
    fun `text and the anonymous toggle are stored, and the nickname survives switching off`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onTitleChange("T")
        vm.onContentChange("C")
        vm.onAnonymousChange(true)
        vm.onNicknameChange("Doraemon")
        vm.onAnonymousChange(false)
        val form = vm.state.value
        assertEquals("T", form.title)
        assertEquals("C", form.content)
        assertFalse(form.isAnonymous)
        assertEquals("Doraemon", form.nickname)
    }

    @Test
    fun `text and nickname are touched on blur only, over-length text is accepted`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onTitleChange("a".repeat(150))
        assertEquals(150, vm.state.value.title.length)
        assertTrue(vm.state.value.touched.isEmpty())
        vm.onFieldBlur(WriteKudoField.Title)
        vm.onFieldBlur(WriteKudoField.Content)
        vm.onFieldBlur(WriteKudoField.Nickname)
        assertEquals(
            setOf(WriteKudoField.Title, WriteKudoField.Content, WriteKudoField.Nickname),
            vm.state.value.touched,
        )
        assertEquals(WriteKudoFieldError.TooLong, validateWriteKudo(vm.state.value).errors[WriteKudoField.Title])
    }

    @Test
    fun `reset clears an open link dialog and mention query`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onLinkTap()
        vm.onLinkUrlChange("https://a.vn")
        vm.onMentionQueryChange("ng")
        settle()
        vm.reset()
        assertEquals(null, vm.state.value.linkDialog)
        assertEquals(null, vm.state.value.mentionQuery)
    }

    @Test
    fun `reset gives an empty form with a new Kudos id and drops the loaded lists`() = runTest(dispatcher) {
        val vm = newViewModel()
        val firstId = vm.state.value.kudosId
        fillValidForm(vm, listOf("u1"))
        vm.reset()

        assertNotEquals(firstId, vm.state.value.kudosId)
        assertEquals(WriteKudoFormState(kudosId = vm.state.value.kudosId), vm.state.value)
    }

    @Test
    fun `a load in flight at reset does not touch the new form`() = runTest(dispatcher) {
        val vm = newViewModel()
        vm.onRecipientFieldTap()
        settle()
        vm.reset()
        settle()
        assertEquals(OptionsState.Idle, vm.state.value.recipients)
        assertEquals(0, repo.recipients.inFlight)
    }

    @Test
    fun `signing out empties the form with a new Kudos id`() = runTest(dispatcher) {
        val vm = newViewModel()
        val firstId = vm.state.value.kudosId
        fillValidForm(vm, listOf("u1"))
        auth.sessionState.value = AuthSessionState.SignedOut
        settle()

        assertNotEquals(firstId, vm.state.value.kudosId)
        assertEquals(WriteKudoFormState(kudosId = vm.state.value.kudosId), vm.state.value)
    }

    @Test
    fun `a rejected session keeps the form behind the dialog`() = runTest(dispatcher) {
        val vm = newViewModel()
        fillValidForm(vm)
        val before = vm.state.value
        auth.sessionState.value = AuthSessionState.Rejected(EMAIL)
        settle()
        assertEquals(before, vm.state.value)
    }
}

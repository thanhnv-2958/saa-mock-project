package com.thanhdnv.saa.ui.kudos.write

import android.view.View
import android.view.ViewTreeObserver
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.thanhdnv.saa.R
import com.thanhdnv.saa.kudos.KUDO_IMAGES_MAX
import com.thanhdnv.saa.kudos.write.WriteKudoEvent
import com.thanhdnv.saa.kudos.write.WriteKudoField
import com.thanhdnv.saa.kudos.write.WriteKudoViewModel
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoActions
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoFormatUi
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoScreen
import com.thanhdnv.saa.ui.kudos.write.editor.rememberWriteKudoEditorController

/**
 * The Write Kudo form (F007 A1..A16; [iOS] Sun*Kudos_Gửi lời chúc Kudos PV7jBVZU1N), a sub-screen of the Kudos tab that
 * the shell shows instead of the tab while it is open, without the shell header. It maps [WriteKudoViewModel]'s form to
 * [WriteKudoScreen] and routes every input to the ViewModel; the "+ Image" button opens the system Photo Picker and the
 * photos are drawn by Coil from their local URIs. The form lives in the Activity-scoped ViewModel, so a rotation or a
 * language switch keeps every field.
 *
 * The content is the rich editor (A14-A16): its controller writes Markdown to the form and reports the "@" query; the
 * toolbar tiles toggle formats in it (lit from its caret), Link opens the ViewModel's dialog and "Chèn" links the kept
 * selection; a picked "@" row is checked by the ViewModel, then inserted as a mention token. A new form value (reset,
 * rotation, back from Community Standards) re-seeds the editor; its own echo does not. A new editor (rotation, language
 * switch) closes a Link dialog left open: the selection it was opened on is gone with the old one.
 *
 * Gửi đi drops the focus and hides the keyboard first: a field still focused when the form unlocks after a failed send
 * would open the keyboard again over the error toast. The recipient dropdown closes with its keyboard (see
 * [CloseRecipientPickerWithItsKeyboard]).
 *
 * One-shot events, collected while the app is started (one raised in the background waits for the next start): a
 * failed option list or send -> [showToast] (the form stays; a failed "@" list leaves the focus and the keyboard to the
 * typing, any other failed list hides them first); a sent Kudos -> [onSent] with the number of photos that failed to
 * upload (the shell closes the form, says so and refreshes Kudos). A rejected session raises no event: the shell's
 * dialog owns the screen.
 *
 * @param scrollState the form's scroll; the shell keeps it while Community Standards covers the form.
 * @param onBack the top bar's back and Huỷ: the shell ignores them while sending and resets the form on leaving.
 * @param onCommunityStandards the toolbar's "Tiêu chuẩn cộng đồng" link (E10).
 */
@Composable
fun WriteKudoRoute(
    viewModel: WriteKudoViewModel,
    showToast: (String) -> Unit,
    onBack: () -> Unit,
    onCommunityStandards: () -> Unit,
    onSent: (failedImages: Int) -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) },
) {
    val form by viewModel.state.collectAsStateWithLifecycle()
    val editor = rememberWriteKudoEditorController(
        form.content, viewModel::onContentChange, viewModel::onMentionQueryChange, viewModel::onContentUnreadable,
    )
    LaunchedEffect(editor) { viewModel.onLinkDismiss() }
    val activeFormats = editor.activeFormats
    val screen = remember(form, activeFormats) { WriteKudoUiMapper.toUi(form, activeFormats) }
    val currentBack by rememberUpdatedState(onBack)
    val currentCommunityStandards by rememberUpdatedState(onCommunityStandards)
    val openImagePicker = rememberWriteKudoImagePicker(KUDO_IMAGES_MAX - form.imageUris.size, viewModel::onImagesPicked)
    val currentOpenImagePicker by rememberUpdatedState(openImagePicker)
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val currentFocusManager by rememberUpdatedState(focusManager)
    val currentKeyboard by rememberUpdatedState(keyboard)
    val actions = remember(viewModel, editor) {
        WriteKudoActions(
            onBack = { currentBack() },
            onRecipientFieldTap = viewModel::onRecipientFieldTap,
            onRecipientTextChange = viewModel::onRecipientQueryChange,
            onRecipientPicked = viewModel::onRecipientPicked,
            onRecipientPickerDismiss = viewModel::onRecipientPickerDismiss,
            onTitleChange = viewModel::onTitleChange,
            onContentChange = viewModel::onContentChange,
            onNicknameChange = viewModel::onNicknameChange,
            onFieldBlur = { field -> viewModel.onFieldBlur(field.toField()) },
            onCommunityStandards = { currentCommunityStandards() },
            onAddHashtagTap = viewModel::onAddHashtagTap,
            onHashtagPicked = viewModel::onHashtagPicked,
            onHashtagPickerDismiss = viewModel::onHashtagPickerDismiss,
            onRemoveHashtag = viewModel::onRemoveHashtag,
            onAddImageTap = { currentOpenImagePicker() },
            onRemoveImage = viewModel::onRemoveImage,
            onAnonymousChange = viewModel::onAnonymousChange,
            onCancel = { currentBack() }, // Huỷ leaves like Back: the shell resets the form
            onSend = {
                currentFocusManager.clearFocus()
                currentKeyboard?.hide()
                viewModel.onSend()
            },
            onFormatToggle = { if (it == WriteKudoFormatUi.Link) viewModel.onLinkTap() else editor.toggle(it) },
            onLinkUrlChange = viewModel::onLinkUrlChange,
            onLinkConfirm = { viewModel.onLinkConfirm()?.let(editor::insertLink) },
            onLinkDismiss = viewModel::onLinkDismiss,
            onMentionPicked = { id -> viewModel.onMentionPicked(id)?.let { editor.insertMention(it.id, it.fullName) } },
        )
    }
    val onContentLeft = {
        viewModel.onFieldBlur(WriteKudoField.Content)
        viewModel.onMentionQueryChange(null)
    }

    CloseRecipientPickerWithItsKeyboard(form.recipientPickerOpen, viewModel::onRecipientPickerDismiss)
    WriteKudoEffects(viewModel, showToast, onSent)
    WriteKudoScreen(
        ui = screen,
        scrollState = scrollState,
        actions = actions,
        thumbnail = { uri, tile -> WriteKudoLocalThumbnail(uri, tile) },
        contentEditor = { WriteKudoBoundContentEditor(editor, screen.locked, onContentLeft, it) },
        modifier = modifier,
    )
}

/**
 * The first system Back with the recipient search keyboard up goes to the keyboard, which hides: the dropdown (a popup that
 * takes no Back itself) would stay open, and one more Back would be needed to close it. So, while the dropdown is open, it
 * closes when the keyboard goes from shown to hidden, and the next Back leaves the form. The keyboard is read from the
 * window's insets on every draw, not from Compose's inset state, which can miss a show and hide that follow each other.
 */
@Composable
private fun CloseRecipientPickerWithItsKeyboard(pickerOpen: Boolean, onKeyboardHidden: () -> Unit) {
    if (!pickerOpen) return
    val view = LocalView.current
    val currentOnKeyboardHidden by rememberUpdatedState(onKeyboardHidden)
    DisposableEffect(view) {
        var wasShown = view.isKeyboardShown()
        val onPreDraw = ViewTreeObserver.OnPreDrawListener {
            val shown = view.isKeyboardShown()
            if (wasShown && !shown) currentOnKeyboardHidden()
            wasShown = shown
            true
        }
        view.viewTreeObserver.addOnPreDrawListener(onPreDraw)
        onDispose { view.viewTreeObserver.removeOnPreDrawListener(onPreDraw) }
    }
}

private fun View.isKeyboardShown(): Boolean =
    ViewCompat.getRootWindowInsets(this)?.isVisible(WindowInsetsCompat.Type.ime()) == true

/** Shows the form's one-shot events (see [WriteKudoRoute]); the texts are read at that moment, in that moment's language. */
@Composable
private fun WriteKudoEffects(
    viewModel: WriteKudoViewModel,
    showToast: (String) -> Unit,
    onSent: (failedImages: Int) -> Unit,
) {
    val currentShowToast by rememberUpdatedState(showToast)
    val currentSent by rememberUpdatedState(onSent)
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val currentFocusManager by rememberUpdatedState(focusManager)
    val currentKeyboard by rememberUpdatedState(keyboard)
    val sendFailed by rememberUpdatedState(stringResource(R.string.write_kudo_send_failed))
    val optionsFailed by rememberUpdatedState(stringResource(R.string.home_load_error_message))
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.events.collect { event ->
                when (event) {
                    WriteKudoEvent.OptionsLoadFailed -> {
                        // A field still focused keeps its keyboard up over the toast (as for a failed send).
                        currentFocusManager.clearFocus()
                        currentKeyboard?.hide()
                        currentShowToast(optionsFailed)
                    }
                    WriteKudoEvent.SendFailed -> currentShowToast(sendFailed)
                    is WriteKudoEvent.Sent -> currentSent(event.failedImages)
                }
            }
        }
    }
}

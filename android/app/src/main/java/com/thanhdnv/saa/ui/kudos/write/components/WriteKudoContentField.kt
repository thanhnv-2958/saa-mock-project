package com.thanhdnv.saa.ui.kudos.write.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

private val ContentMinHeight = 89.362.dp
private val ContentPadding = 8.dp
private const val ContentFieldTag = "writeKudoContentField"

/** Today's editor and the default of the slot: the plain text field (08 passes the rich editor instead). */
@Composable
private fun WriteKudoPlainContentEditor(ui: WriteKudoScreenUi, actions: WriteKudoActions, modifier: Modifier) {
    WriteKudoTextInput(
        value = ui.content,
        onValueChange = actions.onContentChange,
        placeholder = stringResource(R.string.write_kudo_content_placeholder),
        description = stringResource(R.string.write_kudo_content_placeholder),
        locked = ui.locked,
        singleLine = false,
        onBlur = { actions.onFieldBlur(WriteKudoFieldUi.Content) },
        tag = ContentFieldTag,
        modifier = modifier,
    )
}

/**
 * "Nhập kudo" (6885:9916): toolbar over the multi-line box in one 0.447 bordered, 3.574 rounded frame (the toolbar keeps the card
 * colour, the box is white, min 89.362 high), the error, then the 10 / 16 grey "@" hint 1.787 under it.
 */
@Composable
internal fun WriteKudoContentBlock(
    ui: WriteKudoScreenUi,
    actions: WriteKudoActions,
    editor: @Composable (Modifier) -> Unit = { WriteKudoPlainContentEditor(ui, actions, it) },
) {
    val hasError = WriteKudoFieldUi.Content in ui.errors
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(WriteKudoFieldShape)
                .border(
                    if (hasError) WriteKudoErrorBorderWidth else WriteKudoHairline,
                    if (hasError) WriteKudoErrorRed else colors.outline,
                    WriteKudoFieldShape,
                ),
        ) {
            WriteKudoToolbar(ui.locked, ui.activeFormats, actions.onFormatToggle, actions.onCommunityStandards)
            Box(Modifier.fillMaxWidth().height(WriteKudoHairline).background(colors.outline))
            val density = LocalDensity.current
            var boxWidth by remember { mutableStateOf(0.dp) }
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = ContentMinHeight)
                    .background(Color.White)
                    .padding(ContentPadding)
                    .onSizeChanged { boxWidth = with(density) { it.width.toDp() } },
            ) {
                // The editor fills the box, so a tap anywhere in it (not only on the first text line) focuses the field.
                editor(Modifier.heightIn(min = ContentMinHeight - ContentPadding * 2).testTag(ContentFieldTag))
                ui.mentionPopup?.let { WriteKudoMentionPopup(it, boxWidth, actions.onMentionPicked) }
            }
        }
        WriteKudoFieldError(WriteKudoFieldUi.Content, ui.errors)
        Text(
            text = stringResource(R.string.write_kudo_mention_hint),
            modifier = Modifier.padding(top = 1.787.dp),
            style = writeKudoText(10, 16),
            color = colors.onSurfaceVariant,
        )
    }
    ui.linkDialog?.let { WriteKudoLinkDialog(it, actions.onLinkUrlChange, actions.onLinkConfirm, actions.onLinkDismiss) }
}

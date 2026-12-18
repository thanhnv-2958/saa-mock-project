package com.thanhdnv.saa.ui.kudos.write

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.kudos.write.editor.WriteKudoContentEditor
import com.thanhdnv.saa.ui.kudos.write.editor.WriteKudoEditorController

/**
 * The content box's rich editor (F007 A14-A16) for the content block's slot. Read-only while sending (FR-421). The editor has no
 * blur of its own, so leaving it is read here: [onLeave] fires when it loses the focus it had (Content touched, FR-320; the "@"
 * list closes, SM-006). [modifier] is the slot's: it already holds the box's minimum height and the `writeKudoContentField` tag.
 */
@Composable
internal fun WriteKudoBoundContentEditor(
    controller: WriteKudoEditorController,
    locked: Boolean,
    onLeave: () -> Unit,
    modifier: Modifier,
) {
    val currentOnLeave by rememberUpdatedState(onLeave)
    var hadFocus by remember { mutableStateOf(false) }
    WriteKudoContentEditor(
        controller = controller,
        enabled = !locked,
        placeholder = stringResource(R.string.write_kudo_content_placeholder),
        modifier = modifier.onFocusChanged {
            if (it.isFocused) {
                hadFocus = true
            } else if (hadFocus) {
                hadFocus = false
                currentOnLeave()
            }
        },
    )
}

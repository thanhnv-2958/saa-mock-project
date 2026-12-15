package com.thanhdnv.saa.ui.kudos.write.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R

/**
 * The text of a field inside its box: [placeholder] (grey) while empty, 12 / 16 dark text otherwise. [onBlur] fires when the field
 * loses focus after having had it (the "touched" signal of FR-320). [description] is what a screen reader says (the visible label).
 */
@Composable
internal fun WriteKudoTextInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    description: String,
    locked: Boolean,
    singleLine: Boolean,
    onBlur: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var hadFocus by remember { mutableStateOf(false) }
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .testTag(tag)
            .semantics { contentDescription = description }
            .onFocusChanged {
                if (it.isFocused) {
                    hadFocus = true
                } else if (hadFocus) {
                    hadFocus = false
                    onBlur()
                }
            },
        readOnly = locked,
        singleLine = singleLine,
        textStyle = writeKudoText().copy(color = colors.onPrimary),
        cursorBrush = SolidColor(colors.onPrimary),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(placeholder, style = writeKudoText(), color = colors.onSurfaceVariant)
                inner()
            }
        },
    )
}

/**
 * A labelled row of the card: label left (wraps when long, as "Nickname ẩn danh" does in the design), the 210 wide field right, and
 * under the field the one-line error. [field] is drawn inside the white box of [WriteKudoFieldHeight] min height.
 */
@Composable
internal fun WriteKudoLabeledRow(
    label: String,
    required: Boolean,
    field: WriteKudoFieldUi,
    errors: Map<WriteKudoFieldUi, WriteKudoFieldErrorUi>,
    modifier: Modifier = Modifier,
    box: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            WriteKudoLabel(label, required, Modifier.weight(1f, fill = false))
            Box(Modifier.width(WriteKudoFieldWidth)) { box() }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(Modifier.width(WriteKudoFieldWidth)) { WriteKudoFieldError(field, errors) }
        }
    }
}

/** A single-line white input box (title "Danh hiệu", "Nickname ẩn danh"). */
@Composable
internal fun WriteKudoSingleLineField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    description: String,
    hasError: Boolean,
    locked: Boolean,
    onBlur: () -> Unit,
    tag: String,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = WriteKudoFieldHeight)
            .writeKudoFieldBox(hasError)
            .padding(horizontal = 10.723.dp, vertical = 7.149.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        WriteKudoTextInput(value, onValueChange, placeholder, description, locked, singleLine = true, onBlur = onBlur, tag = tag)
    }
}

/** "Danh hiệu" row (E07, 6885:9910). */
@Composable
internal fun WriteKudoTitleRow(ui: WriteKudoScreenUi, actions: WriteKudoActions) {
    val label = stringResource(R.string.write_kudo_award_label)
    WriteKudoLabeledRow(label, required = true, field = WriteKudoFieldUi.Title, errors = ui.errors) {
        WriteKudoSingleLineField(
            value = ui.title,
            onValueChange = actions.onTitleChange,
            placeholder = stringResource(R.string.write_kudo_award_placeholder),
            description = label,
            hasError = WriteKudoFieldUi.Title in ui.errors,
            locked = ui.locked,
            onBlur = { actions.onFieldBlur(WriteKudoFieldUi.Title) },
            tag = "writeKudoTitleField",
        )
    }
}

/** "Nickname ẩn danh" row (E19, 6885:9997), only drawn by the caller while anonymous is on. */
@Composable
internal fun WriteKudoNicknameRow(ui: WriteKudoScreenUi, actions: WriteKudoActions) {
    val label = stringResource(R.string.write_kudo_nickname_label)
    WriteKudoLabeledRow(label, required = true, field = WriteKudoFieldUi.Nickname, errors = ui.errors) {
        WriteKudoSingleLineField(
            value = ui.nickname,
            onValueChange = actions.onNicknameChange,
            placeholder = "",
            description = label,
            hasError = WriteKudoFieldUi.Nickname in ui.errors,
            locked = ui.locked,
            onBlur = { actions.onFieldBlur(WriteKudoFieldUi.Nickname) },
            tag = "writeKudoNicknameField",
        )
    }
}

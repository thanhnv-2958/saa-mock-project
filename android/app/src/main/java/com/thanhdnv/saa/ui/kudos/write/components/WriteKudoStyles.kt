package com.thanhdnv.saa.ui.kudos.write.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.kudos.components.kudosText

/**
 * Shared look of the Write Kudo form ("[iOS] Sun*Kudos_Gửi lời chúc Kudos", node 6885:9883). Fields are white boxes with a 0.447 border
 * in the design border colour and a 3.574 radius; the form card is [MaterialTheme.colorScheme.surfaceContainerHighest] (#FFF8E1) with
 * dark text (`onPrimary`) and grey hints (`onSurfaceVariant`).
 */
internal val WriteKudoFieldShape = RoundedCornerShape(3.574.dp)
internal val WriteKudoHairline = 0.447.dp
internal val WriteKudoFieldHeight = 40.dp
internal val WriteKudoFieldWidth = 210.106.dp // the right-hand field of every labelled row (6885:9909, 6885:9914, 6885:10001)

/** The design's required-mark red (node `*`, #CF1322). The design has no error colour: the same red draws the error border and text. */
internal val WriteKudoErrorRed = Color(0xFFCF1322)

/** Red of the "Tiêu chuẩn cộng đồng" text button (node 6885:9933, #E46060). */
internal val WriteKudoLinkRed = Color(0xFFE46060)

internal val WriteKudoErrorBorderWidth = 1.dp

/** White input box with the design border, or the red error border. */
@Composable
internal fun Modifier.writeKudoFieldBox(hasError: Boolean): Modifier {
    val border = if (hasError) WriteKudoErrorRed else MaterialTheme.colorScheme.outline
    val width = if (hasError) WriteKudoErrorBorderWidth else WriteKudoHairline
    return this
        .background(Color.White, WriteKudoFieldShape)
        .border(width, border, WriteKudoFieldShape)
}

@Composable
internal fun writeKudoText(
    size: Int = 12,
    lineHeight: Int = 16,
    weight: FontWeight = FontWeight.Normal,
) = kudosText(size.sp, lineHeight.sp, weight)

/** Field label "Người nhận *": 14 Medium dark text, then the red mark (1 apart). [required] false for the optional Image label. */
@Composable
internal fun WriteKudoLabel(
    text: String,
    required: Boolean,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Medium,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(1.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = text,
            modifier = Modifier.weight(1f, fill = false),
            style = writeKudoText(14, 17, weight),
            color = MaterialTheme.colorScheme.onPrimary,
        )
        if (required) {
            Text("*", style = writeKudoText(14, 17, FontWeight.Bold), color = WriteKudoErrorRed)
        }
    }
}

/**
 * One-line error under a field; draws nothing when [field] has no error. Content's RawTooLong (BR-031) has its own line.
 * Tag `writeKudoFieldError:<field>`.
 */
@Composable
internal fun WriteKudoFieldError(
    field: WriteKudoFieldUi,
    errors: Map<WriteKudoFieldUi, WriteKudoFieldErrorUi>,
    modifier: Modifier = Modifier,
) {
    val error = errors[field] ?: return
    val res = when (field) {
        WriteKudoFieldUi.Recipient -> R.string.write_kudo_error_recipient
        WriteKudoFieldUi.Hashtags -> R.string.write_kudo_error_hashtag
        WriteKudoFieldUi.Title ->
            if (error == WriteKudoFieldErrorUi.TooLong) R.string.write_kudo_error_award_too_long else R.string.write_kudo_error_award
        WriteKudoFieldUi.Content -> when (error) {
            WriteKudoFieldErrorUi.Required -> R.string.write_kudo_error_content
            WriteKudoFieldErrorUi.TooLong -> R.string.write_kudo_error_content_too_long
            WriteKudoFieldErrorUi.RawTooLong -> R.string.write_kudo_error_content_raw_too_long
        }
        WriteKudoFieldUi.Nickname ->
            if (error == WriteKudoFieldErrorUi.TooLong) R.string.write_kudo_error_nickname_too_long else R.string.write_kudo_error_nickname
    }
    Text(
        text = stringResource(res),
        modifier = modifier.fillMaxWidth().padding(top = 4.dp).testTag("writeKudoFieldError:${field.name}"),
        style = writeKudoText(),
        color = WriteKudoErrorRed,
    )
}

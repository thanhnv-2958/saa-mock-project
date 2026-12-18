@file:OptIn(ExperimentalRichTextApi::class)

package com.thanhdnv.saa.ui.kudos.write.editor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import com.mohamedrejeb.richeditor.annotation.ExperimentalRichTextApi
import com.mohamedrejeb.richeditor.model.RichSpanStyle
import com.mohamedrejeb.richeditor.model.RichTextState
import com.mohamedrejeb.richeditor.model.trigger.Trigger
import com.mohamedrejeb.richeditor.ui.BasicRichTextEditor
import com.thanhdnv.saa.BuildConfig
import com.thanhdnv.saa.kudos.richtext.KudosMarkdownCodec
import com.thanhdnv.saa.kudos.richtext.KudosRichTextRules
import com.thanhdnv.saa.ui.kudos.components.KudosRichTextStyle
import com.thanhdnv.saa.ui.kudos.components.drawKudosQuoteBars
import com.thanhdnv.saa.ui.kudos.components.rememberKudosRichTextStyle
import com.thanhdnv.saa.ui.kudos.write.components.WriteKudoFormatUi
import com.thanhdnv.saa.ui.kudos.write.components.writeKudoText
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.distinctUntilChanged

/** Write Kudo content editor over compose-rich-editor 1.3.0 (F007 A14-A16, § 5.2-5.3): toolbar state and actions; values are Markdown. */
@Stable
class WriteKudoEditorController internal constructor(internal val state: RichTextState) {
    /** The form's Markdown as this editor wrote and read it (§ 5.2): an echo never re-seeds (W1), a debug build throws a failed read (W6). */
    internal val sync = WriteKudoEditorMarkdownSync(failLoudly = BuildConfig.DEBUG)
    private var lastText = ""
    private var appliedStyle: KudosRichTextStyle? = null
    private var enterPending = false

    /** Formats at the caret or over the selection (DEC-021); Link is never lit, its tile only opens the dialog. */
    val activeFormats: Set<WriteKudoFormatUi>
        get() = buildSet {
            val span = state.currentSpanStyle
            if (span.fontWeight == FontWeight.Bold) add(WriteKudoFormatUi.Bold)
            if (span.fontStyle == FontStyle.Italic) add(WriteKudoFormatUi.Italic)
            if (span.textDecoration?.contains(TextDecoration.LineThrough) == true) add(WriteKudoFormatUi.Strike)
            if (state.isOrderedList) add(WriteKudoFormatUi.NumberedList) else if (isQuote()) add(WriteKudoFormatUi.Quote)
        }

    /** BR-032: a numbered list and a quote replace each other on a paragraph. Link is the route's dialog, not a toggle. */
    fun toggle(format: WriteKudoFormatUi) {
        when (format) {
            WriteKudoFormatUi.Bold -> state.toggleSpanStyle(SpanStyle(fontWeight = FontWeight.Bold))
            WriteKudoFormatUi.Italic -> state.toggleSpanStyle(SpanStyle(fontStyle = FontStyle.Italic))
            WriteKudoFormatUi.Strike -> state.toggleSpanStyle(SpanStyle(textDecoration = TextDecoration.LineThrough))
            WriteKudoFormatUi.NumberedList -> {
                if (isQuote()) state.removeParagraphStyle(KudosQuoteParagraphStyle)
                state.toggleOrderedList()
            }
            WriteKudoFormatUi.Quote -> {
                if (state.isOrderedList) state.removeOrderedList()
                state.toggleParagraphStyle(KudosQuoteParagraphStyle)
            }
            WriteKudoFormatUi.Link -> Unit
        }
    }

    /** FR-610: wraps the selection (kept while the dialog holds the focus), else inserts the address; a bad address does nothing. */
    fun insertLink(url: String) {
        val address = url.trim()
        if (!KudosRichTextRules.isAllowedLinkUrl(address)) return
        if (state.selection.collapsed) state.addLink(text = address, url = address) else state.addLinkToSelection(address)
    }

    /** FR-325: the open "@" query becomes the "@Full Name" token plus a space; without an open query nothing happens. */
    fun insertMention(id: String, fullName: String) {
        val name = fullName.trim()
        if (name.isEmpty() || mentionQuery() == null) return
        state.insertToken(KudosMentionTriggerId, id, "@$name")
    }

    private fun isQuote() = state.currentParagraphStyle.textIndent == KudosQuoteTextIndent && !state.isOrderedList

    /** FR-324: the words after an "@" at the start or after whitespace, in the caret's own paragraph, never over a committed token. */
    internal fun mentionQuery(): String? {
        val query = state.activeTriggerQuery?.takeIf { it.triggerId == KudosMentionTriggerId } ?: return null
        val at = query.range.min
        val text = state.annotatedString
        if (!KudosRichTextRules.isMentionTriggerAt(text.text, at)) return null
        if (state.getRichSpanStyle(TextRange(at, at + 1)) is RichSpanStyle.Token) return null
        return query.query.takeIf { at >= text.paragraphStartAt(state.selection.min) }
    }

    internal fun seed(markdown: String) {
        sync.seeded(markdown)
        state.setRichTextDocument(KudosMarkdownCodec.parse(markdown).toRichTextDocument())
    }

    /** After an edit: its Markdown to [write] when it changed, else nothing; [unreadable] when the mapping fails (a bug). */
    internal fun onEdited(write: (String) -> Unit, unreadable: () -> Unit) =
        sync.onEdited({ KudosMarkdownCodec.serialize(state.toRichTextDocument().toKudosRichDoc()) }, write, unreadable)

    // D032: Enter on an empty quote line under another one leaves the quote, by style only (the IME's text is never edited back).
    // Text and caret arrive in separate snapshots, so a one-character growth waits for the caret after a paragraph separator.
    internal fun exitQuoteOnEmptyEnter(text: String, selection: TextRange) {
        if (text != lastText) {
            enterPending = text.length == lastText.length + 1
            lastText = text
        }
        if (!enterPending || !selection.collapsed || selection.min !in 1..text.length || text[selection.min - 1] != ' ') return
        enterPending = false
        // A collapsed caret: only the new (current) paragraph loses the indent.
        if (state.annotatedString.isSecondEmptyQuoteLineAt(selection.min)) state.removeParagraphStyle(KudosQuoteParagraphStyle)
    }

    /** Spike K1-K3: no autolink, plain-text paste, no Markdown typing shortcuts (A14), the selection survives the link dialog. */
    internal fun applyStyle(style: KudosRichTextStyle) {
        if (style == appliedStyle) return
        appliedStyle = style
        state.config.apply {
            features = KudosEditorFeatures
            autoLinkEnabled = false
            richClipboardEnabled = false
            listTypingShortcutsEnabled = false
            preserveSelectionOnFocusLoss = true
            linkColor = style.linkSpanStyle.color
            orderedListIndent = style.numberedIndent.value.roundToInt()
        }
        state.registerTrigger(Trigger(KudosMentionTriggerId, '@', style = { style.mentionSpanStyle }, stopChars = setOf('\n', '\t')))
    }
}

/**
 * The controller of the content editor; [onMentionQueryChange] gets the words after "@" ("" right after it) or null.
 * [onMarkdownUnreadable]: an edit could not be turned into Markdown (release builds; a debug build throws): the form keeps its last value.
 */
@Composable
fun rememberWriteKudoEditorController(
    markdown: String,
    onMarkdownChange: (String) -> Unit,
    onMentionQueryChange: (String?) -> Unit,
    onMarkdownUnreadable: () -> Unit,
): WriteKudoEditorController {
    val style = rememberKudosRichTextStyle()
    val controller = remember { WriteKudoEditorController(RichTextState()).apply { applyStyle(style); seed(markdown) } }
    SideEffect { controller.applyStyle(style) } // a theme change; the first style is in place before the first frame (spike K3)
    val onMarkdown by rememberUpdatedState(onMarkdownChange)
    val onQuery by rememberUpdatedState(onMentionQueryChange)
    val onUnreadable by rememberUpdatedState(onMarkdownUnreadable)
    // A form value this editor never wrote (reset, rotation, back from Community Standards) re-seeds it; its own echo never does.
    LaunchedEffect(controller, markdown) { if (controller.sync.shouldSeed(markdown)) controller.seed(markdown) }
    LaunchedEffect(controller) {
        snapshotFlow { controller.state.annotatedString to controller.state.selection }.collect { (text, selection) ->
            controller.exitQuoteOnEmptyEnter(text.text, selection)
            controller.onEdited(onMarkdown, onUnreadable)
        }
    }
    LaunchedEffect(controller) { snapshotFlow { controller.mentionQuery() }.distinctUntilChanged().collect { onQuery(it) } }
    return controller
}

/** The content field: [placeholder] (grey) while empty, also what a screen reader says; quote paragraphs get the accent bar. */
@Composable
fun WriteKudoContentEditor(controller: WriteKudoEditorController, enabled: Boolean, placeholder: String, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val text = controller.state.annotatedString
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    BasicRichTextEditor(
        state = controller.state,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = placeholder }
            .drawKudosQuoteBars(layout, text.quoteParagraphRanges()),
        enabled = enabled,
        textStyle = writeKudoText().copy(color = colors.onPrimary),
        cursorBrush = SolidColor(colors.onPrimary),
        onTextLayout = { layout = it },
        decorationBox = { inner ->
            Box {
                if (text.text.withoutZeroWidthSpace().isEmpty()) Text(placeholder, style = writeKudoText(), color = colors.onSurfaceVariant)
                inner()
            }
        },
    )
}

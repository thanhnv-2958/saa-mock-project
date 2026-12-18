package com.thanhdnv.saa.e2e.support

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.test.uiautomator.UiDevice

/**
 * The rich-text part of the Write Kudo form (F007 A14..A16, FR-325, FR-610): bold, the "@" mention token and the link dialog on the
 * content editor, then the formatted card and detail (F005, FR-353..FR-355). Kept apart from [WriteKudoScreenDriver] so that file
 * stays under 200 lines. Finds the editor by its test tag; the editor is compose-rich-editor, so selection goes through semantics.
 */
class WriteKudoRichTextDriver(private val compose: ComposeTestRule, private val device: UiDevice) {

    /** Selects [range] of the content editor (in-process, through its semantics: no handles to drag on the device). */
    fun selectContent(range: TextRange) {
        compose.onNode(hasTestTag(CONTENT_FIELD)).performTextInputSelection(range)
    }

    /** Taps a toolbar tile by its tag ("bold", "link", ...); the toggles and the link tile share this path. */
    fun tapFormat(tag: String) = compose.onNode(hasTestTag("writeKudoFormat:$tag")).performClick()

    fun typeInContent(text: String) = compose.onNode(hasTestTag(CONTENT_FIELD)).performTextInput(text)

    /** Types "@" then [query] as two keystrokes, then taps the "@" list row [name]. False when the row never shows. */
    fun mentionRecipient(query: String, name: String): Boolean {
        typeInContent("@")
        typeInContent(query)
        return pickMention(name)
    }

    /** Waits for the "@" list to offer [name] and taps its row. Returns false when the row never shows. */
    fun pickMention(name: String): Boolean {
        val row = tagStartsWith(MENTION_ROW) and hasText(name, substring = true)
        // The merged tree: the row's name is a child Text, so only the merged row node carries both the tag and the name.
        if (!pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { compose.onAllNodes(row).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty() }) return false
        compose.onNode(row).performClick()
        return pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { count(tagStartsWith(MENTION_ROW)) == 0 }
    }

    /** What the "@" list and the editor hold right now, for a failure message: the Write Kudo tags and the texts that name a sunner. */
    fun mentionState(): String {
        val nodes = compose.onAllNodes(SemanticsMatcher("any node") { true }, useUnmergedTree = true)
            .fetchSemanticsNodes(atLeastOneRootRequired = false)
        val seen = nodes.mapNotNull { node ->
            val tag = node.config.getOrNull(SemanticsProperties.TestTag)
            val text = node.config.getOrNull(SemanticsProperties.Text)?.joinToString("|") { it.text }
            when {
                tag?.startsWith("writeKudoMention") == true -> "tag=$tag"
                text?.contains("Ch") == true -> "text=$text"
                else -> null
            }
        }
        return "editor='${contentText()}' nodes=${seen.distinct()}"
    }

    /** Backspace on the device, through the keyboard that holds the caret (the rich token is one unit: FR-325). */
    fun backspace() {
        device.pressDelete()
    }

    fun contentText(): String = compose.onNode(hasTestTag(CONTENT_FIELD)).fetchSemanticsNode().config
        .getOrNull(SemanticsProperties.EditableText)?.text.orEmpty()

    /** Link tile with no selection: the URL dialog opens, [url] goes in and "Chèn" inserts it as linked text. */
    fun insertLinkAtCaret(url: String): Boolean {
        tapFormat(LINK_TILE)
        if (!pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { count(hasTestTag(LINK_DIALOG)) > 0 }) return false
        compose.onNode(hasTestTag(LINK_URL)).performClick()
        compose.onNode(hasTestTag(LINK_URL)).performTextInput(url)
        compose.onNode(hasTestTag(LINK_INSERT)).performClick()
        return pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { count(hasTestTag(LINK_DIALOG)) == 0 }
    }

    /** The message node: the Text that carries [url], on the compact card and on the detail alike (the link is unique to the run). */
    fun messageShows(url: String, text: String): Boolean = count(messageNode(url) and hasText(text, substring = true)) > 0

    fun awaitMessage(url: String, text: String): Boolean = pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { messageShows(url, text) }

    /** True when the message is there and none of the raw Markdown markers reach the drawn text (`**`, `@[`, `](`). */
    fun noRawMarkers(url: String): Boolean = count(messageNode(url)) > 0 && RAW_MARKERS.all { marker ->
        count(messageNode(url) and hasText(marker, substring = true)) == 0
    }

    /** The texts of the nodes that carry [url], for a failure message. */
    fun messagesWith(url: String): String = compose.onAllNodes(messageNode(url), useUnmergedTree = true)
        .fetchSemanticsNodes(atLeastOneRootRequired = false)
        .map { n -> n.config.getOrNull(SemanticsProperties.Text)?.joinToString("|") { it.text } }.toString()

    /** Taps the characters of [url] inside the message: on a link, that opens it; on a compact card it reaches the card. */
    fun tapLink(url: String) {
        val node = compose.onNode(messageNode(url), useUnmergedTree = true)
        val layout = textLayout(node)
        val start = layout.layoutInput.text.text.indexOf(url)
        check(start >= 0) { "the link is not in the message" }
        node.performScrollTo().performTouchInput { click(layout.getBoundingBox(start + 1).center) }
    }

    /** Taps a link on the detail: the external browser takes the foreground, not the app (FR-355). */
    fun linkOpensExternalBrowser(): Boolean {
        val left = pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { device.currentPackageName != APP }
        if (!left) return false
        device.pressBack()
        return pollUntil(E2EConfig.SCREEN_TIMEOUT_MS) { device.currentPackageName == APP }
    }

    private fun messageNode(url: String) = hasText(url, substring = true)

    private fun textLayout(node: SemanticsNodeInteraction): TextLayoutResult {
        val out = mutableListOf<TextLayoutResult>()
        val action = node.fetchSemanticsNode().config.getOrNull(SemanticsActions.GetTextLayoutResult)
        check(action?.action?.invoke(out) == true && out.isNotEmpty()) { "no text layout for the node" }
        return out.first()
    }

    private fun count(matcher: SemanticsMatcher): Int =
        compose.onAllNodes(matcher, useUnmergedTree = true).fetchSemanticsNodes(atLeastOneRootRequired = false).size

    companion object {
        const val APP = "com.thanhdnv.saa"
        const val CONTENT_FIELD = "writeKudoContentField"
        const val MENTION_ROW = "writeKudoMentionRow:"
        const val LINK_TILE = "link"
        const val LINK_DIALOG = "writeKudoLinkDialog"
        const val LINK_URL = "writeKudoLinkUrl"
        const val LINK_INSERT = "writeKudoLinkInsert"
        private val RAW_MARKERS = listOf("**", "@[", "](")


        private fun tagStartsWith(prefix: String) = SemanticsMatcher("test tag starts with $prefix") { node ->
            node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith(prefix) == true
        }
    }
}

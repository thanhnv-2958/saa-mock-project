package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * "mms_B.4_Nội dung lời cảm ơn" (node I6885:9092;89:2956, 250x121, 8 apart, centred): time (10/11.1 Medium grey), the title
 * (10/11.1 Bold, centred, hidden when null), the message in a 40%-gold box (0.46 gold border, 5.55 radius, 4 padding, 10/14,
 * three lines at most; formatted by [KudosMessageText]), and the hashtags (10/11.1 red, two lines at most). The block keeps its 121 so cards without a title or
 * hashtags are as tall as the others and the carousel does not change height between pages.
 *
 * Each hashtag is a link inside one wrapping text (as the design's single text), so a tap files [onHashtagTap]. At 10 the
 * chips are far below 48 high: making them bigger would change the card, so the touch size follows the design.
 *
 * [expanded] (Kudo detail, node 6885:10157, 311 wide): the full message and every hashtag, no line limit and no 121 minimum.
 * Links in the message are tappable there only (external browser, http/https); on the compact card a tap anywhere opens the detail.
 * Time and title sit in 12 high boxes (nodes 6885:10155 / 6885:10156), the message box border is 0.5. [belowMessage] is the image strip,
 * drawn between the message box and the hashtags; it is a 48 high touch target whose tiles are 8 from its top and bottom edge, so it
 * stands in for both 8 gaps the design has around the strip (null = no images: one plain 8 gap to the hashtags).
 */
@Composable
internal fun KudosCardContent(
    card: KudosCardUi,
    onHashtagTap: (hashtagId: String) -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
    belowMessage: (@Composable () -> Unit)? = null,
) {
    if (!expanded) {
        Column(modifier.fillMaxWidth().heightIn(min = 121.dp), verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
            KudosTime(card)
            KudosTitle(card, maxLines = 1)
            KudosMessageBox(card, maxLines = 3, borderWidth = 0.463.dp, linksClickable = false)
            if (card.hashtags.isNotEmpty()) HashtagLine(card.hashtags, onHashtagTap, maxLines = 2)
        }
        return
    }
    Column(modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KudosTime(card, Modifier.heightIn(min = ExpandedLineBox))
            KudosTitle(card, maxLines = Int.MAX_VALUE, Modifier.heightIn(min = ExpandedLineBox))
            KudosMessageBox(card, maxLines = Int.MAX_VALUE, borderWidth = 0.5.dp, linksClickable = true)
        }
        if (belowMessage != null) belowMessage() else if (card.hashtags.isNotEmpty()) Spacer(Modifier.height(8.dp))
        if (card.hashtags.isNotEmpty()) HashtagLine(card.hashtags, onHashtagTap, maxLines = Int.MAX_VALUE)
    }
}

/** The 12 the design gives the 11.1 line of the time and the title on the Kudo detail. */
private val ExpandedLineBox = 12.dp

@Composable
private fun KudosTime(card: KudosCardUi, modifier: Modifier = Modifier) {
    Text(
        text = card.time,
        modifier = modifier.fillMaxWidth(),
        style = kudosText(10.sp, 11.109.sp, FontWeight.Medium, 0.231.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
}

@Composable
private fun KudosTitle(card: KudosCardUi, maxLines: Int, modifier: Modifier = Modifier) {
    val title = card.title ?: return
    Text(
        text = title,
        modifier = modifier.fillMaxWidth(),
        style = kudosText(10.sp, 11.109.sp, FontWeight.Bold, 0.231.sp),
        color = MaterialTheme.colorScheme.onPrimary,
        textAlign = TextAlign.Center,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun KudosMessageBox(card: KudosCardUi, maxLines: Int, borderWidth: Dp, linksClickable: Boolean) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(5.554.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .background(colors.primary.copy(alpha = 0.4f), shape)
            .border(borderWidth, colors.primary, shape)
            .padding(4.dp),
    ) {
        KudosMessageText(card.content, linksClickable, maxLines)
    }
}

@Composable
private fun HashtagLine(hashtags: List<KudosHashtagUi>, onTap: (String) -> Unit, maxLines: Int) {
    val color = MaterialTheme.colorScheme.tertiary
    val text = remember(hashtags, color) {
        buildAnnotatedString {
            hashtags.forEachIndexed { index, tag ->
                if (index > 0) append("  ")
                val link = LinkAnnotation.Clickable(
                    tag = tag.id,
                    styles = TextLinkStyles(SpanStyle(color = color)),
                    linkInteractionListener = { onTap(tag.id) },
                )
                withLink(link) { append("#${tag.name}") }
            }
        }
    }
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = kudosText(10.sp, 11.109.sp, FontWeight.Normal, 0.231.sp),
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

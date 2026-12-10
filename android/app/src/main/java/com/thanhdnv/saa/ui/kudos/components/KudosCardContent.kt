package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * "mms_B.4_Nội dung lời cảm ơn" (node I6885:9092;89:2956, 250x121, 8 apart, centred): time (10/11.1 Medium grey), the title
 * (10/11.1 Bold, centred, hidden when null), the message in a 40%-gold box (0.46 gold border, 5.55 radius, 4 padding, 10/14,
 * three lines at most), and the hashtags (10/11.1 red, two lines at most). The block keeps its 121 so cards without a title or
 * hashtags are as tall as the others and the carousel does not change height between pages.
 *
 * Each hashtag is a link inside one wrapping text (as the design's single text), so a tap files [onHashtagTap]. At 10 the
 * chips are far below 48 high: making them bigger would change the card, so the touch size follows the design.
 */
@Composable
internal fun KudosCardContent(card: KudosCardUi, onHashtagTap: (hashtagId: String) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.fillMaxWidth().heightIn(min = 121.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = card.time,
            modifier = Modifier.fillMaxWidth(),
            style = kudosText(10.sp, 11.109.sp, FontWeight.Medium, 0.231.sp),
            color = colors.onSurfaceVariant,
            maxLines = 1,
        )
        card.title?.let {
            Text(
                text = it,
                modifier = Modifier.fillMaxWidth(),
                style = kudosText(10.sp, 11.109.sp, FontWeight.Bold, 0.231.sp),
                color = colors.onPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val shape = RoundedCornerShape(5.554.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .background(colors.primary.copy(alpha = 0.4f), shape)
                .border(0.463.dp, colors.primary, shape)
                .padding(4.dp),
        ) {
            Text(
                text = card.content,
                style = kudosText(10.sp, 14.sp),
                color = colors.onPrimary,
                textAlign = TextAlign.Justify,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (card.hashtags.isNotEmpty()) HashtagLine(card.hashtags, onHashtagTap)
    }
}

@Composable
private fun HashtagLine(hashtags: List<KudosHashtagUi>, onTap: (String) -> Unit) {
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
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

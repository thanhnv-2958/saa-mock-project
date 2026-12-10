package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thanhdnv.saa.R

/**
 * "Infor" (nodes I6885:9092;89:2951 / :2954, 109x62, 8 apart, centred): 24 avatar, then the name line (10/16 Regular, one line)
 * and the "Huy hiệu + Sao" line (10 high, 4 apart: department 10/9.3 Medium grey, a 2 dot at 40%, the title chip). The stars
 * (0 hides them) are not in the iOS frame; they sit at the end of the name line (clarification: code + stars + chip).
 * The whole block is a tap target ("Sắp ra mắt").
 */
@Composable
internal fun KudosCardPerson(person: KudosPersonUi, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier.width(109.dp).heightIn(min = 62.dp).clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        KudosAvatar(person.initials, CardAvatarSize, 0.865.dp, CardAvatarTextSize)
        Column(Modifier.width(109.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.heightIn(min = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = person.name,
                    modifier = Modifier.weight(1f, fill = false),
                    style = kudosText(10.sp, 16.sp),
                    color = colors.onPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                KudosStars(person.stars, Modifier.padding(start = 2.dp))
            }
            Row(Modifier.heightIn(min = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = person.departmentCode,
                    style = kudosText(10.sp, 9.257.sp, FontWeight.Medium, 0.046.sp),
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                )
                person.titleBadge?.let { badge ->
                    Spacer(Modifier.size(2.dp).background(colors.onSurfaceVariant.copy(alpha = 0.4f), CircleShape))
                    KudosTitleChip(badge)
                }
            }
        }
    }
}

/** 0..3 small stars; read as "n sao". Tinted with the darker gold, the light gold of the page is invisible on the cream card. */
@Composable
private fun KudosStars(count: Int, modifier: Modifier = Modifier) {
    if (count <= 0) return
    val description = stringResource(R.string.a11y_kudos_stars, count)
    Row(modifier.semantics { contentDescription = description }) {
        repeat(count.coerceAtMost(3)) {
            Image(
                painter = painterResource(R.drawable.kudos_ic_star),
                contentDescription = null,
                modifier = Modifier.size(9.dp),
                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.outline),
            )
        }
    }
}

/**
 * "mm_media_danh hiệu" (45x9, light-gold 0.23 border, pill): dark teal fill (the design lays 50% #092432 over the Root Further
 * artwork; the raster is too small to matter), 6 Bold white text with a thin shadow.
 */
@Composable
private fun KudosTitleChip(text: String) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    Text(
        text = text,
        modifier = Modifier
            .widthIn(min = 45.dp, max = 58.dp)
            .heightIn(min = 9.dp)
            .clip(shape)
            .background(colors.tertiaryContainer)
            .border(0.231.dp, colors.primary, shape)
            .padding(horizontal = 3.dp),
        style = kudosText(6.sp, 9.sp, FontWeight.Bold, 0.038.sp).copy(shadow = Shadow(Color.Black, blurRadius = 1f)),
        color = colors.onBackground,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

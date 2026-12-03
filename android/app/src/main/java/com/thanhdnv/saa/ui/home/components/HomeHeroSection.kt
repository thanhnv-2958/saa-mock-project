package com.thanhdnv.saa.ui.home.components

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.home.HomeUiMapper

/**
 * Hero (node 6885:8983, 32 between blocks): "ROOT FURTHER" logo, the countdown + event info block and the two
 * call-to-action buttons.
 */
@Composable
internal fun HomeHeroSection(
    showComingSoon: Boolean,
    event: EventBlockUi,
    onTap: (HomeTapTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(32.dp)) {
        Image(
            painter = painterResource(R.drawable.home_logo_root_further),
            contentDescription = stringResource(R.string.login_brand_root_further),
            modifier = Modifier.size(width = 247.dp, height = 109.dp),
            contentScale = ContentScale.FillBounds,
        )
        EventBlock(showComingSoon, event)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            HomeActionButton(
                label = stringResource(R.string.home_about_award),
                onClick = { onTap(HomeTapTarget.AboutAward) },
                style = HomeButtonStyle.Filled,
                modifier = Modifier.weight(1f),
            )
            HomeActionButton(
                label = stringResource(R.string.home_about_kudos),
                onClick = { onTap(HomeTapTarget.AboutKudos) },
                style = HomeButtonStyle.Outlined,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** "Coming soon" + countdown tiles (8 apart) above the three info lines (24 apart) — node 6885:8985. */
@Composable
private fun EventBlock(showComingSoon: Boolean, event: EventBlockUi) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showComingSoon) {
            Text(
                text = stringResource(R.string.home_coming_soon),
                style = MaterialTheme.typography.bodyMedium.fullLineBox(),
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        when (event) {
            EventBlockUi.Loading -> HomeLoadingIndicator(height = COUNTDOWN_AND_INFO_HEIGHT)
            is EventBlockUi.Blank -> EventDetails(BlankEvent, showReloadHint = event.showReloadHint)
            is EventBlockUi.Content -> EventDetails(event)
        }
    }
}

/** Tiles "--", info lines empty (no label either: see [HomeUiMapper.infoLine]). */
private val BlankEvent = EventBlockUi.Content(
    days = COUNTDOWN_BLANK,
    hours = COUNTDOWN_BLANK,
    minutes = COUNTDOWN_BLANK,
    dateText = "",
    venueText = "",
    livestreamText = "",
)

/** Countdown tiles over the info lines (24 apart), and the reload hint last when asked for. */
@Composable
private fun EventDetails(event: EventBlockUi.Content, showReloadHint: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        CountdownRow(event.days, event.hours, event.minutes)
        EventInfoLines(event.dateText, event.venueText, event.livestreamText)
        if (showReloadHint) HomeReloadHint()
    }
}

// 84 (tiles + label) + 24 gap + 104 (info lines): the spinner takes the place of both.
private val COUNTDOWN_AND_INFO_HEIGHT = 212.dp

/** "Thời gian:" / "Địa điểm:" lines (14 light label + 18 gold value, 24 high) and the livestream note (14/20, 2 lines). */
@Composable
private fun EventInfoLines(dateText: String, venueText: String, livestreamText: String) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        EventInfoLine(R.string.home_event_time, dateText)
        EventInfoLine(R.string.home_event_venue, venueText)
        Text(
            text = livestreamText,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyLarge.fullLineBox(),
            color = MaterialTheme.colorScheme.onBackground,
            minLines = 2,
        )
    }
}

@Composable
private fun EventInfoLine(@StringRes labelFormat: Int, value: String) {
    val full = HomeUiMapper.infoLine(value) { stringResource(labelFormat, it) }
    val label = MaterialTheme.typography.bodyMedium
    val valueStyle = MaterialTheme.typography.titleMedium
    val text = buildAnnotatedString {
        val start = if (value.isEmpty()) -1 else full.lastIndexOf(value)
        if (start < 0) {
            append(full)
        } else {
            append(full.substring(0, start))
            withStyle(
                SpanStyle(
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = valueStyle.fontSize,
                    fontWeight = valueStyle.fontWeight,
                    letterSpacing = valueStyle.letterSpacing,
                ),
            ) { append(value) }
            append(full.substring(start + value.length))
        }
    }
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = label.copy(lineHeight = valueStyle.lineHeight).fullLineBox(),
        color = MaterialTheme.colorScheme.onBackground,
    )
}

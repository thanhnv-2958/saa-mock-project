package com.thanhdnv.saa.ui.kudos.standards.components

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.kudos.components.AllKudosTopBar
import com.thanhdnv.saa.ui.kudos.components.KudosBackground
import com.thanhdnv.saa.ui.kudos.components.kudosText

/** The ten violation criteria (E08), in reading order; the numbers are drawn, not part of the strings. */
private val RuleTexts = listOf(
    R.string.community_standards_rule_1,
    R.string.community_standards_rule_2,
    R.string.community_standards_rule_3,
    R.string.community_standards_rule_4,
    R.string.community_standards_rule_5,
    R.string.community_standards_rule_6,
    R.string.community_standards_rule_7,
    R.string.community_standards_rule_8,
    R.string.community_standards_rule_9,
    R.string.community_standards_rule_10,
)

/**
 * "[iOS] Sun*Kudos_Tiêu chuẩn cộng đồng" (node 6885:10806, 375 wide, static): the key-visual behind everything, the pinned top bar
 * (back + "Tiêu chuẩn chung", the All Kudos bar) and under it the only part that scrolls: the "ROOT FURTHER" logo (151x64 at x 20),
 * the "Tiêu chuẩn cộng đồng" section (x 20..355), a divider and the "Tiêu chuẩn bảo mật" section (x 30..345). The shell draws the
 * bottom bar; no shell header here. There is no state and no data: [scrollState] is hoisted by the route and [onBack] is the bar's back.
 */
@Composable
fun CommunityStandardsScreen(
    scrollState: ScrollState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    CommunityStandardsContent(scrollState, onBack, statusBarHeight, modifier)
}

/** The screen with the status-bar height as a parameter, so previews can stand in for the system inset. */
@Composable
internal fun CommunityStandardsContent(
    scrollState: ScrollState,
    onBack: () -> Unit,
    statusBarHeight: Dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KudosBackground(Modifier.align(Alignment.TopStart))
        Column(Modifier.fillMaxSize()) {
            AllKudosTopBar(statusBarHeight, onBack, title = stringResource(R.string.community_standards_title))
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scrollState).testTag("communityStandardsScroll")) {
                // Design: the logo box is at y 113 and the title row (47..89) is centred at 68, as on the Kudo detail screen: our bar
                // is 48 high with the title 3 lower, so the logo starts 21 under the bar.
                Spacer(Modifier.height(21.dp))
                Image(
                    painter = painterResource(R.drawable.community_standards_logo),
                    contentDescription = stringResource(R.string.login_brand_root_further),
                    modifier = Modifier.padding(horizontal = 20.dp).size(width = 151.dp, height = 64.dp),
                    contentScale = ContentScale.FillBounds,
                )
                Spacer(Modifier.height(24.dp)) // logo ends 177, the section starts 201
                CommunityStandardsSection(Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(12.dp))
                Spacer(
                    Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
                Spacer(Modifier.height(12.dp))
                SecuritySection(Modifier.padding(horizontal = 30.dp))
                Spacer(Modifier.height(16.dp)) // frame padding-bottom
            }
        }
    }
}

/** "mms_B_Tiêu chuẩn cộng đồng" (node 6885:10848, 335 wide): heading, intro, spam notice, 10 numbered criteria; 16 between parts. */
@Composable
private fun CommunityStandardsSection(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeading(R.string.community_standards_heading)
        Text(
            text = stringResource(R.string.community_standards_intro),
            style = bodyStyle(FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
        )
        Column {
            Text(
                text = stringResource(R.string.community_standards_spam_notice),
                style = bodyStyle(FontWeight.Normal),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(20.dp)) // the blank line of the design's single text block
            RuleTexts.forEachIndexed { index, rule -> RuleRow(number = index + 1, text = stringResource(rule)) }
        }
    }
}

/** One criterion: the number right-aligned in a 26 column ("10." fits), a 4 gap, the text at 30 as in the design's list indent. */
@Composable
private fun RuleRow(number: Int, text: String) {
    val color = MaterialTheme.colorScheme.onBackground
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Text("$number.", Modifier.width(26.dp), style = bodyStyle(FontWeight.Normal), color = color, textAlign = TextAlign.End)
        Spacer(Modifier.width(4.dp))
        Text(text, Modifier.weight(1f), style = bodyStyle(FontWeight.Normal), color = color)
    }
}

/** "mms_C_Tiêu chuẩn bảo mật" (node 6885:10854, 315 wide): heading, bold lead, two bullets (4 apart), then the contact line 16 below. */
@Composable
private fun SecuritySection(modifier: Modifier = Modifier) {
    val white = MaterialTheme.colorScheme.onBackground
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SectionHeading(R.string.community_standards_security_heading)
        Column {
            Text(stringResource(R.string.community_standards_security_lead), style = bodyStyle(FontWeight.Bold), color = white)
            BulletRow(R.string.community_standards_security_info)
            BulletRow(R.string.community_standards_security_scope)
        }
        Text(
            text = stringResource(R.string.community_standards_contact), // plain text: the design has no link or action
            style = bodyStyle(FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** A bullet 10 in from the section edge with its text at 22, the design's list indent. */
@Composable
private fun BulletRow(@StringRes text: Int) {
    val style = bodyStyle(FontWeight.Normal)
    val color = MaterialTheme.colorScheme.onBackground
    Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Spacer(Modifier.width(10.dp))
        Text("•", Modifier.width(12.dp), style = style, color = color)
        Text(stringResource(text), Modifier.weight(1f), style = style, color = color)
    }
}

/** Section title: 18/24 Bold in the accent colour; a screen-reader heading. */
@Composable
private fun SectionHeading(@StringRes text: Int) = Text(
    text = stringResource(text),
    modifier = Modifier.semantics { heading() },
    style = kudosText(18.sp, 24.sp, FontWeight.Bold),
    color = MaterialTheme.colorScheme.primary,
)

/** Every body text of the frame: Montserrat 14/20, +0.25 tracking; only the weight differs. */
@Composable
private fun bodyStyle(weight: FontWeight) = kudosText(14.sp, 20.sp, weight, 0.25.sp)

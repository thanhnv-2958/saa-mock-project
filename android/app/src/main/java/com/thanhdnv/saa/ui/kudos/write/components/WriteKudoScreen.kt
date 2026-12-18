package com.thanhdnv.saa.ui.kudos.write.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.kudos.components.AllKudosTopBar
import com.thanhdnv.saa.ui.kudos.components.KudosBackground

private val CardGap = 16.dp

/**
 * "[iOS] Sun*Kudos_Gửi lời chúc Kudos" (node 6885:9883, 375 wide): the key-visual behind everything, the pinned top bar (back +
 * "New Kudo", the All Kudos bar) and under it the only part that scrolls: the cream form card "Viết KUDO" (21 under the bar, 20 from
 * the sides, 12 / 18 padding, fields 16 apart) and, 24 under the card, Huỷ / Gửi đi. The shell draws the bottom bar; no shell header
 * here. Stateless: the route owns the state, [scrollState] is hoisted, the photos are drawn by [thumbnail], the content editor
 * by [contentEditor] (into the content block's slot, with the modifier it gets).
 */
@Composable
fun WriteKudoScreen(
    ui: WriteKudoScreenUi,
    scrollState: ScrollState,
    actions: WriteKudoActions,
    thumbnail: WriteKudoThumbnail,
    contentEditor: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    WriteKudoScreenContent(ui, scrollState, actions, thumbnail, statusBarHeight, modifier, contentEditor)
}

/** The screen with the status-bar height as a parameter, so previews can stand in for the system inset; no [contentEditor]: plain field. */
@Composable
internal fun WriteKudoScreenContent(
    ui: WriteKudoScreenUi,
    scrollState: ScrollState,
    actions: WriteKudoActions,
    thumbnail: WriteKudoThumbnail,
    statusBarHeight: Dp,
    modifier: Modifier = Modifier,
    contentEditor: (@Composable (Modifier) -> Unit)? = null,
) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KudosBackground(Modifier.align(Alignment.TopStart))
        Column(Modifier.fillMaxSize()) {
            AllKudosTopBar(statusBarHeight, actions.onBack, title = stringResource(R.string.write_kudo_title))
            Column(Modifier.fillMaxSize().imePadding().verticalScroll(scrollState).testTag("writeKudoScroll")) {
                // Design: the card (6885:9903) starts at y 113, the title row ends at 89 and is 48 high here: 21 under the bar.
                Spacer(Modifier.height(21.dp))
                WriteKudoCard(ui, actions, thumbnail, contentEditor, Modifier.padding(horizontal = 20.dp))
                // The card ends 24 above the buttons (6885:9902 gap); the 48 tap target of the buttons takes 4 of it.
                Spacer(Modifier.height(20.dp))
                WriteKudoActionButtons(ui, actions, Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

/**
 * The card "Viết KUDO" (6885:9903), in design order: heading, recipient, title, hint, content, hashtags, images, anonymous, nickname.
 * The anonymous row is a 48 high tap target around the 24 design row, so the gaps next to it are 12 shorter (16 -> 4).
 */
@Composable
private fun WriteKudoCard(
    ui: WriteKudoScreenUi,
    actions: WriteKudoActions,
    thumbnail: WriteKudoThumbnail,
    contentEditor: (@Composable (Modifier) -> Unit)?,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier
            .fillMaxWidth()
            .background(colors.surfaceContainerHighest, RoundedCornerShape(10.723.dp))
            .padding(start = 12.dp, end = 12.dp, top = 18.dp, bottom = if (ui.isAnonymous) 18.dp else 6.dp),
    ) {
        Text(
            text = stringResource(R.string.write_kudo_card_title),
            modifier = Modifier.fillMaxWidth().semantics { heading() },
            style = writeKudoText(14, 20, FontWeight.Bold),
            color = colors.onPrimary,
            textAlign = TextAlign.Center,
        )
        Gap(CardGap)
        WriteKudoRecipientRow(ui, actions)
        Gap(CardGap)
        WriteKudoTitleRow(ui, actions)
        Gap(CardGap)
        Text(stringResource(R.string.write_kudo_award_hint), Modifier.fillMaxWidth(), style = writeKudoText(), color = colors.onSurfaceVariant)
        Gap(CardGap)
        if (contentEditor == null) WriteKudoContentBlock(ui, actions) else WriteKudoContentBlock(ui, actions, contentEditor)
        Gap(CardGap)
        WriteKudoHashtagRow(ui, actions)
        Gap(CardGap)
        WriteKudoImageRow(ui, actions, thumbnail)
        Gap(4.dp)
        WriteKudoAnonymousRow(ui, actions.onAnonymousChange)
        if (ui.isAnonymous) {
            Gap(4.dp)
            WriteKudoNicknameRow(ui, actions)
        }
    }
}

@Composable
private fun Gap(height: Dp) = Spacer(Modifier.height(height))

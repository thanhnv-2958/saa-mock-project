package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.ui.home.components.HomeBackground

/**
 * Kudos body ([iOS] Sun*Kudos, node 6885:9059, content from y 144): KUDOS banner (R2) and send field, Highlight (R3), Spotlight (R4),
 * ALL KUDOS with stats, gifts and the Kudos list (R5-R7), then the gap above the bottom bar. It does not scroll and has no header,
 * status-bar padding or pull-to-refresh: the caller scrolls it under the pinned header and leaves the design's 40 between the header
 * and this body (as Home and Awards do). The design's 40 gaps between blocks are trimmed where a 48 touch box adds slack (see each
 * part): send field 36 + 36, after the slide row 28, after the Kudos list 24.
 */
@Composable
fun KudosBody(
    ui: KudosScreenUi,
    spotlightTransform: SpotlightTransformUi,
    actions: KudosBodyActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        KudosBanner()
        Spacer(Modifier.height(36.dp))
        KudosSendField(actions.onOpenWriteKudo)
        Spacer(Modifier.height(36.dp))
        KudosHighlightBlock(ui.highlight, ui.filters, actions)
        Spacer(Modifier.height(28.dp))
        KudosSpotlightBlock(ui.spotlight, spotlightTransform, actions)
        Spacer(Modifier.height(40.dp))
        KudosAllSection(ui.stats, ui.allKudos, actions)
        Spacer(Modifier.height(24.dp))
    }
}

/**
 * Key-visual art at the top of the page. [iOS] Sun*Kudos "mm_media_bg" (node 6885:9060) is the same artwork and shadows as Home's
 * (375x812 at the top of the page, scrolling with it), so [HomeBackground] is reused as is.
 */
@Composable
fun KudosBackground(modifier: Modifier = Modifier) = HomeBackground(modifier)

package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.home.components.HomeSectionHeader

private val BoardHeight = 159.dp

/** "B.6. Spotlight board" (node 6885:9099): header (53), 24, then the 335x159 board. */
@Composable
internal fun KudosSpotlightBlock(
    spotlight: KudosBlockUi<SpotlightUi>,
    transform: SpotlightTransformUi,
    actions: KudosBodyActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        HomeSectionHeader(
            eyebrow = stringResource(R.string.home_awards_eyebrow),
            title = stringResource(R.string.kudos_title_spotlight),
            modifier = Modifier.padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(24.dp))
        KudosBlock(spotlight, loadingHeight = BoardHeight) { SpotlightBoard(it, transform, actions) }
    }
}

/**
 * "mms_B.7_Spotlight" (node 6885:9101, 335x159, 8 radius, 0.29 border #998C5F): the Root Further artwork (527.7x169.2 starting 18.7
 * left of the frame) under 70% black, the name field (scaled and moved by [transform]) and the fixed overlays: total (10.4 Regular
 * at the top centre), the search pill (63x11 at 7.2 / 7.6, a 48 high tap area), the latest line (4.1 Bold at 30% white, 14 / 29 from
 * the corner) and the 9 pan-zoom mark. Gestures: pinch zooms, a drag moves only when zoomed (so the page still scrolls at 1x), a double
 * tap goes back to 1x; the raw gestures go to [KudosBodyActions.onSpotlightTransform], the caller clamps.
 */
@Composable
private fun SpotlightBoard(spotlight: SpotlightUi, transform: SpotlightTransformUi, actions: KudosBodyActions) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    var size by remember { mutableStateOf(IntSize.Zero) }
    val onTransform by rememberUpdatedState(actions.onSpotlightTransform)
    val onDoubleTap by rememberUpdatedState(actions.onSpotlightDoubleTap)
    val transformState = rememberTransformableState { zoom, pan, _ -> onTransform(zoom, pan.x, pan.y, size.width, size.height) }
    val description = stringResource(R.string.a11y_kudos_spotlight_board, spotlight.total)

    Box(
        Modifier
            .padding(horizontal = 20.dp)
            .fillMaxWidth()
            .height(BoardHeight)
            .clip(shape)
            .border(0.29.dp, colors.outline, shape)
            .onSizeChanged { size = it }
            .transformable(transformState, canPan = { transform.scale > 1f })
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { onDoubleTap() }) }
            .semantics { contentDescription = description },
    ) {
        Image(
            painter = painterResource(R.drawable.kudos_spotlight_bg),
            contentDescription = null,
            modifier = Modifier.align(Alignment.TopStart).requiredSize(527.734.dp, 169.169.dp).offset(x = (-18.7).dp),
            contentScale = ContentScale.FillBounds,
        )
        Box(Modifier.matchParentSize().background(colors.scrim.copy(alpha = 0.7f)))
        SpotlightBoardNames(spotlight.names, transform)
        Text(
            text = pluralStringResource(R.plurals.kudos_spotlight_total, spotlight.total, spotlight.total),
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 3.5.dp),
            style = kudosText(10.445.sp, 12.766.sp),
            color = colors.onBackground,
        )
        SearchPill(actions.onComingSoon, Modifier.align(Alignment.TopStart))
        spotlight.latest?.let {
            Text(
                text = stringResource(R.string.kudos_spotlight_latest, it.time, it.receiverName),
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 29.dp),
                style = kudosText(4.062.sp, 5.803.sp, FontWeight.Bold, 0.029.sp),
                color = colors.onBackground.copy(alpha = 0.3f),
                maxLines = 1,
            )
        }
        Image(
            painter = painterResource(R.drawable.kudos_ic_pan_zoom),
            contentDescription = null,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 11.dp, bottom = 14.dp).size(9.dp),
        )
    }
}

/** "mms_B.7.3_Tìm kiếm sunner" (63.3x11.3, pill, 0.2 border, 10% gold fill): 4.75 search icon, 1.6 apart, Medium 3.2 label. */
@Composable
private fun SearchPill(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    Box(
        modifier.size(width = 78.dp, height = 48.dp).clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            Modifier
                .padding(start = 7.2.dp, top = 7.6.dp)
                .size(width = 63.344.dp, height = 11.316.dp)
                .clip(shape)
                .background(colors.secondaryContainer)
                .border(0.198.dp, colors.outline, shape)
                .padding(horizontal = 3.168.dp),
            horizontalArrangement = Arrangement.spacedBy(1.584.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                modifier = Modifier.size(4.752.dp),
                colorFilter = ColorFilter.tint(colors.onBackground),
            )
            Text(
                text = stringResource(R.string.kudos_spotlight_search),
                style = kudosText(3.168.sp, 4.752.sp, FontWeight.Medium, 0.03.sp),
                color = colors.onBackground,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

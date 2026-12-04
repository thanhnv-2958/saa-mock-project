package com.thanhdnv.saa.ui.awards.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.home.components.HomeLoadingIndicator
import com.thanhdnv.saa.ui.home.components.HomeReloadHint
import com.thanhdnv.saa.ui.home.components.KudosSection
import kotlin.math.roundToInt

/**
 * Awards body ([iOS] Award_MVP, node 6885:10738 "content", 38 between blocks): KUDOS banner, title header, selector +
 * selected award, Kudos block, then the 32 gap above the bottom bar. It does not scroll and has no header or status-bar
 * padding: the caller scrolls it under the pinned header and leaves the design's 40 between the header and this body
 * (as Home does). [onImageBlockPositioned] gets the y of the award picture inside this body, in px, on every placement.
 */
@Composable
fun AwardsBody(
    detail: AwardsDetailUi,
    onAwardSelected: (awardId: String) -> Unit,
    onKudosDetailClick: () -> Unit,
    onImageBlockPositioned: (topInBodyPx: Int) -> Unit,
    modifier: Modifier = Modifier,
) = AwardsBodyLayout(detail, onAwardSelected, onKudosDetailClick, onImageBlockPositioned, modifier, menuInitiallyExpanded = false)

/** [AwardsBody] plus [menuInitiallyExpanded], which only the previews use. */
@Composable
internal fun AwardsBodyLayout(
    detail: AwardsDetailUi,
    onAwardSelected: (awardId: String) -> Unit,
    onKudosDetailClick: () -> Unit,
    onImageBlockPositioned: (topInBodyPx: Int) -> Unit,
    modifier: Modifier,
    menuInitiallyExpanded: Boolean,
) {
    val latestReport by rememberUpdatedState(onImageBlockPositioned)
    val tracker = remember { ImageBlockTracker { latestReport(it) } }
    Column(modifier.fillMaxWidth().onPlaced { tracker.body = it; tracker.report() }) {
        AwardsKudosBanner()
        Spacer(Modifier.height(38.dp))
        AwardsTitleHeader(Modifier.padding(horizontal = 20.dp))
        when (detail) {
            AwardsDetailUi.Loading -> {
                Spacer(Modifier.height(16.dp))
                HomeLoadingIndicator(height = LOADING_HEIGHT)
            }
            is AwardsDetailUi.Blank -> if (detail.showReloadHint) {
                Spacer(Modifier.height(16.dp))
                HomeReloadHint(Modifier.padding(horizontal = 20.dp))
            }
            AwardsDetailUi.NoAwards -> {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.home_awards_empty),
                    modifier = Modifier.padding(horizontal = 20.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            is AwardsDetailUi.Content -> {
                // The field is 40 high in the design and 48 here (touch target): 4 off the gap above and below keep the rest in place.
                Spacer(Modifier.height(12.dp))
                AwardsSelector(
                    options = detail.options,
                    selectedId = detail.selected.id,
                    selectedName = detail.selected.name,
                    onSelected = onAwardSelected,
                    modifier = Modifier.padding(horizontal = 20.dp),
                    initiallyExpanded = menuInitiallyExpanded,
                )
                Spacer(Modifier.height(34.dp))
                AwardDetailContent(
                    award = detail.selected,
                    onImagePlaced = { tracker.image = it; tracker.report() },
                )
            }
        }
        Spacer(Modifier.height(38.dp))
        KudosSection(onDetailClick = onKudosDetailClick)
        Spacer(Modifier.height(32.dp))
    }
}

/** Height reserved for the spinner (the detail area is far taller; Home reserves its 298 card row the same way). */
private val LOADING_HEIGHT = 298.dp

/**
 * Keeps the body's and the picture's [LayoutCoordinates] and reports the picture's top inside the body. `onPlaced` runs on
 * layout, not on scroll, so a scrolling parent does not flood the callback; a stale picture (award list replaced) is skipped.
 */
private class ImageBlockTracker(private val onTop: (Int) -> Unit) {
    var body: LayoutCoordinates? = null
    var image: LayoutCoordinates? = null

    fun report() {
        val b = body?.takeIf { it.isAttached } ?: return
        val i = image?.takeIf { it.isAttached } ?: return
        onTop(b.localPositionOf(i, Offset.Zero).y.roundToInt())
    }
}

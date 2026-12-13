package com.thanhdnv.saa.ui.kudos.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.thanhdnv.saa.R

private const val SCRIM_ALPHA = 0.92f

/**
 * The full-screen image viewer (R6): a [Dialog] as wide as the window, so it covers the shell's bars too. System Back goes to
 * [onClose] through `onDismissRequest`. No design exists (clarification D042): app colours only, no zoom.
 */
@Composable
internal fun KudoImageViewer(
    images: List<KudoImageUi>,
    startIndex: Int,
    imageContent: KudoImageContent,
    onClose: () -> Unit,
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        KudoImageViewerContent(images, startIndex, imageContent, onClose)
    }
}

/**
 * The viewer body: the page colour at [SCRIM_ALPHA] as the dark layer, one image per page (swipe sideways, no zoom), the image
 * Fit inside a square grey frame (the grey stays when the image failed), and a 48 close button at the top end under the status bar.
 * A tap anywhere outside the frame closes; a tap on the frame does nothing. Test tags: `kudoImageViewer`, `kudoImageViewerClose`.
 */
@Composable
internal fun KudoImageViewerContent(
    images: List<KudoImageUi>,
    startIndex: Int,
    imageContent: KudoImageContent,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The page on screen, not the tapped one, survives a rotation: the pager is rebuilt at it.
    var currentPage by rememberSaveable { mutableIntStateOf(startIndex) }
    val pager = rememberPagerState(initialPage = currentPage.coerceIn(0, images.lastIndex)) { images.size }
    LaunchedEffect(pager) { snapshotFlow { pager.currentPage }.collect { currentPage = it } }
    Box(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = SCRIM_ALPHA))
            .testTag("kudoImageViewer"),
    ) {
        // Keyed by the file, so a refresh that reorders or drops images never shows another photo under the same index.
        HorizontalPager(
            state = pager,
            modifier = Modifier.fillMaxSize(),
            key = { images[it].storagePath },
        ) { page ->
            ViewerPage(images[page], page, images.size, imageContent, onClose)
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(4.dp)
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onClose)
                .testTag("kudoImageViewerClose"),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.kudos_ic_close),
                contentDescription = stringResource(R.string.a11y_kudo_image_viewer_close),
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun ViewerPage(image: KudoImageUi, page: Int, count: Int, imageContent: KudoImageContent, onClose: () -> Unit) {
    val description = stringResource(R.string.a11y_kudo_image_viewer, page + 1, count)
    Box(
        Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { onClose() } },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(tileGrey())
                .pointerInput(Unit) { detectTapGestures { } } // a tap on the image keeps the viewer open
                .semantics { contentDescription = description },
        ) {
            imageContent(image.storagePath, ContentScale.Fit, Modifier.fillMaxSize())
        }
    }
}

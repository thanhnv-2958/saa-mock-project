package com.thanhdnv.saa.ui.kudos.write

import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import coil3.compose.AsyncImage

/** `PickMultipleVisualMedia` rejects a limit below 2 ("Max items must be higher than 1": activity 1.13.0). */
private const val MULTI_PICKER_MIN_ITEMS = 2

/**
 * The system Photo Picker for the "+ Image" button (F007 A10, FR-317): images only, no storage permission. Returns the
 * function that opens it for the [remaining] free slots: a multi-select picker limited to them, or the single-select
 * one for the last slot. Nothing opens when none is free. A cancelled picker answers nothing; an answer is handed to
 * [onPicked] as URI strings, in the order picked.
 *
 * The launchers need the Activity's result registry, which Compose normally finds through `LocalContext`; the app's
 * `ProvideAppLocale` replaces that context with a non-Activity one, so the registry owner is taken from the host view's
 * Activity and provided explicitly.
 */
@Composable
internal fun rememberWriteKudoImagePicker(remaining: Int, onPicked: (List<String>) -> Unit): () -> Unit {
    val hostView = LocalView.current
    val registryOwner = remember(hostView) { hostView.context.findRegistryOwner() }
    var open: () -> Unit = {}
    if (registryOwner == null) {
        open = rememberPickerLaunchers(remaining, onPicked) // no Activity found: Compose's own lookup decides
    } else {
        CompositionLocalProvider(LocalActivityResultRegistryOwner provides registryOwner) {
            open = rememberPickerLaunchers(remaining, onPicked)
        }
    }
    return open
}

@Composable
private fun rememberPickerLaunchers(remaining: Int, onPicked: (List<String>) -> Unit): () -> Unit {
    val currentOnPicked by rememberUpdatedState(onPicked)
    val single = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) currentOnPicked(listOf(uri.toString()))
    }
    // Rebuilt for the free slots (the launcher reads the latest contract at launch); built even at 0 or 1, so clamped.
    val multi = rememberLauncherForActivityResult(PickMultipleVisualMedia(remaining.coerceAtLeast(MULTI_PICKER_MIN_ITEMS))) { uris ->
        if (uris.isNotEmpty()) currentOnPicked(uris.map { it.toString() })
    }
    return remember(remaining, single, multi) {
        val request = PickVisualMediaRequest(PickVisualMedia.ImageOnly)
        when {
            remaining >= MULTI_PICKER_MIN_ITEMS -> ({ multi.launch(request) })
            remaining == 1 -> ({ single.launch(request) })
            else -> ({})
        }
    }
}

private tailrec fun Context.findRegistryOwner(): ActivityResultRegistryOwner? = when (this) {
    is ActivityResultRegistryOwner -> this
    is ContextWrapper -> baseContext.findRegistryOwner()
    else -> null
}

/**
 * A picked photo in its 32 x 32 tile: Coil (the app's loader) reads the local content URI, which needs no bearer.
 * Draws nothing while loading or when the photo cannot be read, so the tile's grey shows through.
 */
@Composable
internal fun WriteKudoLocalThumbnail(uri: String, modifier: Modifier) {
    AsyncImage(model = uri, contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
}

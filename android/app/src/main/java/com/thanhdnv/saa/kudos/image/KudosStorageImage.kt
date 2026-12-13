package com.thanhdnv.saa.kudos.image

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.thanhdnv.saa.BuildConfig

/**
 * Draws the Kudos image stored at [storagePath] of the private bucket into [modifier], which the caller has already
 * sized and clipped. Draws nothing while loading or on any failure (no session, 4xx, offline), so the caller's grey
 * tile shows through (F005 BR-017); no placeholder, no error drawable, no popup. The memory and disk cache key is
 * [storagePath], never the URL or the token, so a refreshed token reuses the cached image (BR-018).
 * Matches `KudoImageContent`; phase 07 passes it to `KudoDetailScreen`. The caller's tile carries the a11y label.
 */
@Composable
fun KudosStorageImage(storagePath: String, contentScale: ContentScale, modifier: Modifier) {
    val context = LocalPlatformContext.current
    val request = remember(context, storagePath) {
        ImageRequest.Builder(context)
            .data(kudosImageUrl(BuildConfig.SUPABASE_URL, storagePath))
            .memoryCacheKey(storagePath)
            .diskCacheKey(storagePath)
            .build()
    }
    AsyncImage(model = request, contentDescription = null, modifier = modifier, contentScale = contentScale)
}

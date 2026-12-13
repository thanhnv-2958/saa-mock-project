package com.thanhdnv.saa.kudos.image

import coil3.ImageLoader
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Drops every cached Kudos image, in memory and on disk (F005 BR-018, FR-288); disk work runs off the main thread. */
fun interface KudosImageCache {
    suspend fun clear()
}

/**
 * [KudosImageCache] over the app's Coil [ImageLoader]. [imageLoader] is resolved at clear time, on [ioDispatcher]: the
 * loader may not exist yet in this process while its disk cache still holds images from an earlier one.
 */
internal class CoilKudosImageCache(
    private val imageLoader: () -> ImageLoader,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : KudosImageCache {
    override suspend fun clear() {
        withContext(ioDispatcher) {
            val loader = imageLoader()
            loader.memoryCache?.clear()
            loader.diskCache?.clear()
        }
    }
}

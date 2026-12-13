package com.thanhdnv.saa.kudos.image

import android.content.Context
import coil3.ImageLoader
import coil3.disk.DiskCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import okhttp3.OkHttpClient
import okio.Path.Companion.toOkioPath

/** Disk cache folder under the app's cacheDir; cleared with the memory cache on every SignedOut (BR-018). */
private const val DISK_CACHE_DIRECTORY = "kudos_images"

/**
 * The app's one Coil [ImageLoader] (F005 A26, INT-003), handed to Coil's singleton by `SaaApplication`: OkHttp with
 * [KudosStorageAuthInterceptor] (session Bearer on `kudos-images` URLs only), disk cache in `cacheDir/kudos_images`,
 * Coil defaults otherwise. This fetcher is registered by hand, so it runs before the plain one Coil finds on its own.
 */
internal fun buildKudosImageLoader(context: Context, supabaseUrl: String, accessToken: () -> String?): ImageLoader {
    val client = OkHttpClient.Builder()
        .addInterceptor(KudosStorageAuthInterceptor(supabaseUrl, accessToken))
        .build()
    return ImageLoader.Builder(context)
        .components { add(OkHttpNetworkFetcherFactory(callFactory = { client })) }
        .diskCache {
            DiskCache.Builder().directory(context.cacheDir.resolve(DISK_CACHE_DIRECTORY).toOkioPath()).build()
        }
        .build()
}

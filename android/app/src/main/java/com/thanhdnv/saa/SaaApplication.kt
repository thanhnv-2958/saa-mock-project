package com.thanhdnv.saa

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.thanhdnv.saa.di.AppContainer

/** Application entry point; owns the manual-DI [AppContainer] and gives Coil its singleton [ImageLoader]. */
class SaaApplication : Application(), SingletonImageLoader.Factory {
    val container: AppContainer by lazy { AppContainer(this) }

    /** Every `AsyncImage` uses the container's loader: the one with the session Bearer that sign-out clears. */
    override fun newImageLoader(context: PlatformContext): ImageLoader = container.kudosImageLoader
}

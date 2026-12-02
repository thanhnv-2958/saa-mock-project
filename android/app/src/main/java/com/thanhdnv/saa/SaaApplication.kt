package com.thanhdnv.saa

import android.app.Application
import com.thanhdnv.saa.di.AppContainer

/** Application entry point; owns the manual-DI [AppContainer]. */
class SaaApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}

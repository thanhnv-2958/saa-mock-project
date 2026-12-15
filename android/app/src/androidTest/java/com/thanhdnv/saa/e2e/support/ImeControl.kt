package com.thanhdnv.saa.e2e.support

import android.app.Activity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry

/** Whether the soft keyboard is up on [activity], read on the main thread. */
internal fun isImeVisible(activity: Activity): Boolean {
    var visible = false
    InstrumentationRegistry.getInstrumentation().runOnMainSync {
        visible = ViewCompat.getRootWindowInsets(activity.window.decorView)?.isVisible(WindowInsetsCompat.Type.ime()) == true
    }
    return visible
}

/** Sends one hide for the soft keyboard to [activity], on the main thread. */
internal fun sendImeHide(activity: Activity) {
    InstrumentationRegistry.getInstrumentation().runOnMainSync {
        WindowCompat.getInsetsController(activity.window, activity.window.decorView).hide(WindowInsetsCompat.Type.ime())
    }
}

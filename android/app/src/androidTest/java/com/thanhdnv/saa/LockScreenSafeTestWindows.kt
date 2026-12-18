package com.thanhdnv.saa

import android.app.Activity
import android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
import androidx.test.runner.lifecycle.ActivityLifecycleCallback
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import org.junit.runner.Description
import org.junit.runner.notification.RunListener

/**
 * Opt-in for a whole instrumented run on a device that locks itself (the A22: PIN, 30 s screen timeout, its settings kept as the
 * user wants them): every activity a test opens shows over the lock screen, turns the screen on and keeps it on, set before its
 * onCreate. Only the test windows change, never a device setting. Not wired in build.gradle.kts, so a default run is unchanged;
 * pass `-Pandroid.testInstrumentationRunnerArguments.listener=com.thanhdnv.saa.LockScreenSafeTestWindows` to use it.
 */
class LockScreenSafeTestWindows : RunListener() {
    override fun testRunStarted(description: Description?) {
        ActivityLifecycleMonitorRegistry.getInstance().addLifecycleCallback(ShowOverTheLockScreen)
    }

    private object ShowOverTheLockScreen : ActivityLifecycleCallback {
        override fun onActivityLifecycleChanged(activity: Activity, stage: Stage) {
            if (stage != Stage.PRE_ON_CREATE) return
            activity.setShowWhenLocked(true)
            activity.setTurnScreenOn(true)
            activity.window.addFlags(FLAG_KEEP_SCREEN_ON)
        }
    }
}

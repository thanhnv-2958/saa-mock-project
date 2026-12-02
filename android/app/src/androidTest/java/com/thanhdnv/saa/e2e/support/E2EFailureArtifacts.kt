package com.thanhdnv.saa.e2e.support

import android.app.Instrumentation
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.test.uiautomator.UiDevice
import java.io.ByteArrayOutputStream

/**
 * A failed E2E test leaves a screenshot and a window dump in [DIR]; the script pulls them into
 * `app/build/e2e/<run>/failures/` (gitignored: a dump can show the account). Best effort: a missing artifact must
 * never hide the test's own failure.
 */
internal object E2EFailureArtifacts {
    private const val TAG = "SaaE2E"
    private const val DIR = "/data/local/tmp/saa-e2e"

    fun save(instrumentation: Instrumentation, device: UiDevice, name: String) {
        runCatching {
            device.executeShellCommand("mkdir -p $DIR")
            device.executeShellCommand("screencap -p $DIR/$name.png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val dump = ByteArrayOutputStream().also { device.dumpWindowHierarchy(it) }.toByteArray()
                writeAsShell(instrumentation, "$DIR/$name.xml", dump)
            }
        }.onFailure { Log.w(TAG, "Could not save failure artifacts: ${it.javaClass.simpleName}") }
    }

    /** The app's uid cannot write /data/local/tmp; the shell can, so the dump is piped through `dd`. */
    @RequiresApi(Build.VERSION_CODES.S)
    private fun writeAsShell(instrumentation: Instrumentation, path: String, bytes: ByteArray) {
        val (stdout, stdin) = instrumentation.uiAutomation.executeShellCommandRw("dd of=$path")
        ParcelFileDescriptor.AutoCloseOutputStream(stdin).use { it.write(bytes) }
        ParcelFileDescriptor.AutoCloseInputStream(stdout).use { it.readBytes() }
    }
}

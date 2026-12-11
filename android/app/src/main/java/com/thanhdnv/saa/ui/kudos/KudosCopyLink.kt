package com.thanhdnv.saa.ui.kudos

import android.content.ClipData
import android.util.Log
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import com.thanhdnv.saa.BuildConfig
import com.thanhdnv.saa.kudos.KudosShareLink
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val TAG = "KudosCopyLink"
private const val CLIP_LABEL = "Kudos"

/**
 * Copy Link on a card of the Kudos tab or of All Kudos (F005 A17, BR-010, FR-277): puts "<prefix>/kudos/<id>" on the
 * system clipboard and shows the toast ([onCopied]). Once the link is built the toast always shows (clarified: "toast
 * always shown"), at once and without waiting for the clipboard: also where Android 13+ shows its own clipboard chip
 * (FR-261), and also when the system refuses the clip, which is only logged. The one case without a toast is a link
 * that cannot be built (no prefix configured, no id): nothing is copied, a warning is logged. Built apps never hit it:
 * debug has a default prefix, release needs https.
 */
internal fun copyShareLink(kudosId: String, clipboard: Clipboard, scope: CoroutineScope, onCopied: () -> Unit) {
    val link = try {
        KudosShareLink.of(BuildConfig.KUDOS_SHARE_URL_PREFIX, kudosId)
    } catch (e: IllegalArgumentException) {
        Log.w(TAG, "Copy Link skipped: ${e.message}")
        return
    }
    scope.launch {
        try {
            clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(CLIP_LABEL, link)))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Copy Link failed: ${e.javaClass.simpleName}")
        }
    }
    onCopied()
}

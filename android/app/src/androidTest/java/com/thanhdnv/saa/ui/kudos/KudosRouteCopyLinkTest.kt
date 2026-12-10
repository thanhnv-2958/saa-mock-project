package com.thanhdnv.saa.ui.kudos

import android.content.ClipboardManager
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.BuildConfig
import com.thanhdnv.saa.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Copy Link (F005 A17, BR-010, FR-260/FR-261, SC-007): the card's share link "<prefix>/kudos/<id>" goes to the system
 * clipboard and the localized toast always shows, also where Android 13+ draws its own clipboard chip.
 */
@RunWith(AndroidJUnit4::class)
class KudosRouteCopyLinkTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val route = KudosRouteTestHost(compose)

    private fun clipboardText(): String? = compose.runOnIdle {
        compose.activity.getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text?.toString()
    }

    @Test
    fun copyLinkPutsTheKudosShareLinkOnTheClipboardAndShowsTheToast() {
        route.launch()
        val copyLink = hasContentDescription(route.text(R.string.a11y_kudos_copy_link, "Người nhận 1")) and hasClickAction()

        compose.onAllNodes(copyLink)[0].performClick() // Highlight's first card, Kudos 1

        route.waitForText(route.text(R.string.kudos_link_copied_toast))
        assertEquals("${BuildConfig.KUDOS_SHARE_URL_PREFIX.trimEnd('/')}/kudos/kudos-1", clipboardText())
        assertEquals(1, compose.onAllNodes(hasText(route.text(R.string.kudos_link_copied_toast))).fetchSemanticsNodes().size)
    }
}

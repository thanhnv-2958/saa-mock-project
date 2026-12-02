package com.thanhdnv.saa.e2e.support

import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.thanhdnv.saa.MainActivity
import com.thanhdnv.saa.R

/**
 * The Login screen while the account picker covers it. The picker pauses the app and Compose test reads resumed
 * screens only, so this reads (and clicks in) the paused activity's own semantics tree. The sign-in is in flight for
 * as long as the picker is up, which makes this the deterministic moment to check BR-003.
 */
class CoveredLoginScreen(private val compose: ComposeTestRule, private val screens: SaaScreens) {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    fun isSpinnerShown(): Boolean = nodes().any { it.hasDescription(screens.text(R.string.a11y_login_in_progress)) }

    fun isAnyErrorLineShown(): Boolean {
        val lines = listOf(screens.text(R.string.login_error_network), screens.text(R.string.login_error_generic))
        return nodes().any { node -> lines.any { node.hasText(it) } }
    }

    /** A click on LOGIN as accessibility services send it: the button's own click action, run on the main thread. */
    fun clickLogin() {
        val button = nodes().firstOrNull { it.hasText(SaaScreens.LOGIN_LABEL) && SemanticsActions.OnClick in it.config }
            ?: throw AssertionError("LOGIN not found under the picker")
        instrumentation.runOnMainSync { button.config[SemanticsActions.OnClick].action?.invoke() }
    }

    /** The paused Login's merged semantics, after letting its composition catch up with the latest state. */
    private fun nodes(): List<SemanticsNode> {
        compose.waitForIdle()
        var nodes = emptyList<SemanticsNode>()
        instrumentation.runOnMainSync {
            val monitor = ActivityLifecycleMonitorRegistry.getInstance()
            val activity = listOf(Stage.PAUSED, Stage.STOPPED).flatMap(monitor::getActivitiesInStage)
                .filterIsInstance<MainActivity>().firstOrNull()
            nodes = activity?.window?.decorView?.composeRoot()?.semanticsOwner
                ?.getAllSemanticsNodes(mergingEnabled = true).orEmpty()
        }
        return nodes
    }

    private fun View.composeRoot(): ViewRootForTest? = when {
        this is ViewRootForTest -> this
        this is ViewGroup -> (0 until childCount).firstNotNullOfOrNull { getChildAt(it).composeRoot() }
        else -> null
    }

    private fun SemanticsNode.hasText(value: String) =
        config.getOrNull(SemanticsProperties.Text)?.any { it.text == value } == true

    private fun SemanticsNode.hasDescription(value: String) =
        config.getOrNull(SemanticsProperties.ContentDescription)?.contains(value) == true
}

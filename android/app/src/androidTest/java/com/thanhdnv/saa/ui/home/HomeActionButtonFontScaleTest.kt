package com.thanhdnv.saa.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.ui.home.components.HomeActionButton
import com.thanhdnv.saa.ui.home.components.HomeButtonStyle
import com.thanhdnv.saa.ui.theme.SaaTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The label + arrow button keeps its design width at font scale 1.0 (it must not stretch to the space it is given),
 * and at a large font scale the label ellipsizes instead of pushing the 24 arrow out of the button.
 */
@RunWith(AndroidJUnit4::class)
class HomeActionButtonFontScaleTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun plainButtonWrapsItsContentAtFontScaleOne() {
        show(fontScale = 1f, slotWidth = 343) { HomeActionButton(LABEL_SHORT, {}, HomeButtonStyle.Plain) }

        val button = compose.onNode(hasClickAction()).getUnclippedBoundsInRoot()
        // Design: "Chi tiết" plain button 84 wide; it must not grow to the 343 slot.
        assertTrue("button width ${button.width}", button.width < 120.dp)
    }

    @Test
    fun arrowKeepsItsRoomAtFontScaleTwo() {
        show(fontScale = 2f, slotWidth = 160) { HomeActionButton(LABEL_LONG, {}, HomeButtonStyle.Filled) }

        val button = compose.onNode(hasClickAction()).getUnclippedBoundsInRoot()
        val label = compose.onNodeWithText(LABEL_LONG, useUnmergedTree = true).getUnclippedBoundsInRoot()
        // 8 spacing + 24 arrow + 12 end padding still fit after the label.
        assertTrue("label ends at ${label.right}, button at ${button.right}", label.right + 44.dp <= button.right + 0.5.dp)
    }

    private fun show(fontScale: Float, slotWidth: Int, content: @Composable () -> Unit) {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                SaaTheme { Box(Modifier.width(slotWidth.dp)) { content() } }
            }
        }
    }

    private companion object {
        const val LABEL_SHORT = "Chi tiết"
        const val LABEL_LONG = "ABOUT AWARD"
    }
}

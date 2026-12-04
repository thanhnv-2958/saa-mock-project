package com.thanhdnv.saa.ui.awards

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.awards.components.AwardOptionUi
import com.thanhdnv.saa.ui.awards.components.AwardsSelector
import com.thanhdnv.saa.ui.shell.menuRow
import com.thanhdnv.saa.ui.theme.SaaTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The award selector's touch contract (F004 AC2): the 40 high design field sits in a 48 high touch box (what
 * accessibility services read), so a tap just above or below the drawn field still opens the menu; and the menu says which
 * award is selected. The tap alone would also land with a 40 box, Compose widening any touch target to 48: the box height
 * assertion is what guards the box.
 */
@RunWith(AndroidJUnit4::class)
class AwardsSelectorTouchTest {
    @get:Rule
    val compose = createComposeRule()

    private val options = listOf(AwardOptionUi("a", "Top Talent"), AwardOptionUi("b", "MVP"), AwardOptionUi("c", "Best Manager"))

    private fun show() = compose.setContent {
        SaaTheme {
            Box(Modifier.padding(20.dp)) { AwardsSelector(options, selectedId = "b", selectedName = "MVP", onSelected = {}) }
        }
    }

    private fun field() = compose.onNode(
        hasContentDescription(InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.awards_selector_a11y, "MVP")),
    )

    @Test
    fun theTouchBoxIs48HighAndATapJustAboveTheDrawnFieldOpensTheMenu() {
        show()
        assertEquals("touch box height", 48f, field().getUnclippedBoundsInRoot().height.value, 0.5f)

        // The drawn field is 40 high and centred in the box: 22 above its centre is 2 above the field, 2 inside the box.
        field().performTouchInput { click(Offset(centerX, centerY - 22.dp.toPx())) }

        compose.onNode(menuRow("Top Talent")).assertExists()
    }

    @Test
    fun theMenuMarksOnlyTheSelectedRowSelected() {
        show()

        field().performClick()

        compose.onNode(menuRow("MVP")).assertIsSelected()
        compose.onNode(menuRow("Top Talent")).assertIsNotSelected()
        compose.onNode(menuRow("Best Manager")).assertIsNotSelected()
    }
}

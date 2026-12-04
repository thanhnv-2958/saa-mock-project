package com.thanhdnv.saa.ui.awards

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.thanhdnv.saa.R
import com.thanhdnv.saa.ui.awards.components.AwardsBody
import com.thanhdnv.saa.ui.awards.components.PreviewMvp
import com.thanhdnv.saa.ui.awards.components.previewContent
import com.thanhdnv.saa.ui.theme.SaaTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** At the largest font scale the Awards body still draws its selector and the award name, with the name not cut by its field. */
@RunWith(AndroidJUnit4::class)
class AwardsBodyFontScaleTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun selectorAndAwardNameStayDisplayedAtFontScaleTwo() {
        val name = PreviewMvp.name
        val description = InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.awards_selector_a11y, name)
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                SaaTheme {
                    Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        AwardsBody(previewContent(PreviewMvp), onAwardSelected = {}, onKudosDetailClick = {}, onImageBlockPositioned = {})
                    }
                }
            }
        }

        compose.onNode(hasContentDescription(description)).performScrollTo().assertIsDisplayed()
        compose.onNode(isHeading() and hasText(name)).performScrollTo().assertIsDisplayed()

        // The name in the field is not cut by its box: every line it laid out fits the height it was given.
        val fieldText = compose.onNode(hasText(name) and hasAnyAncestor(hasContentDescription(description)), useUnmergedTree = true)
        val layouts = mutableListOf<TextLayoutResult>()
        fieldText.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val layout = layouts.single()
        val needed = layout.getLineBottom(layout.lineCount - 1)
        assertTrue("field name needs $needed px, has ${layout.size.height}", needed <= layout.size.height + 0.5f)
    }
}

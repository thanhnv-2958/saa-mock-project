package com.thanhdnv.saa.ui.kudos

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.thanhdnv.saa.ui.kudos.components.KudosCardPerson
import com.thanhdnv.saa.ui.kudos.components.KudosPersonUi
import com.thanhdnv.saa.ui.theme.SaaTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Title chip of a Kudos person block (design "mm_media_danh hiệu"): the "Legend Hero" chip is one image read by TalkBack as
 * its title, so the accessible name of the person block carries "Legend Hero".
 */
@RunWith(AndroidJUnit4::class)
class KudosTitleChipTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun legendHeroChipIsReadAsItsTitle() {
        compose.setContent {
            SaaTheme {
                KudosCardPerson(
                    person = KudosPersonUi("NA", "Nguyễn Văn A", "CECV10", stars = 0, titleBadge = "Legend Hero"),
                    onClick = {},
                )
            }
        }

        compose.onNode(hasContentDescription("Legend Hero")).assertIsDisplayed()
    }
}

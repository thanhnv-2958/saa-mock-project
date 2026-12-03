package com.thanhdnv.saa.ui.home

import com.thanhdnv.saa.R
import org.junit.Assert.assertEquals
import org.junit.Test

/** The six seeded `image_key`s map to their own artwork; anything else gets the generic background (F004 BR-002). */
class AwardImageResolverTest {
    @Test
    fun seededKeysResolveToTheirOwnDrawable() {
        val expected = mapOf(
            "top_talent" to R.drawable.award_top_talent,
            "top_project" to R.drawable.award_top_project,
            "top_project_leader" to R.drawable.award_top_project_leader,
            "best_manager" to R.drawable.award_best_manager,
            "signature_2025_creator" to R.drawable.award_signature_2025_creator,
            "mvp" to R.drawable.award_mvp,
        )

        assertEquals(expected, expected.keys.associateWith(AwardImageResolver::resolve))
    }

    @Test
    fun unknownKeyGetsTheGenericImage() {
        assertEquals(R.drawable.award_generic, AwardImageResolver.resolve("top_talent_2024"))
    }

    @Test
    fun nullOrBlankKeyGetsTheGenericImage() {
        for (key in listOf(null, "", "   ")) {
            assertEquals("key <$key>", R.drawable.award_generic, AwardImageResolver.resolve(key))
        }
    }
}

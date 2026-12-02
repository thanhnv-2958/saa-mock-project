package com.thanhdnv.saa.ui.home

import androidx.annotation.DrawableRes
import com.thanhdnv.saa.R

/**
 * Maps an award's `image_key` to its bundled artwork (`award_<key>`). The table is explicit rather than a lookup by
 * resource name, so the resource shrinker keeps every image and a renamed file breaks the build instead of the screen.
 * An unknown, null or blank key gets the generic award background (F004 BR-002).
 */
object AwardImageResolver {
    private val images: Map<String, Int> = mapOf(
        "top_talent" to R.drawable.award_top_talent,
        "top_project" to R.drawable.award_top_project,
        "top_project_leader" to R.drawable.award_top_project_leader,
        "best_manager" to R.drawable.award_best_manager,
        "signature_2025_creator" to R.drawable.award_signature_2025_creator,
        "mvp" to R.drawable.award_mvp,
    )

    @DrawableRes
    fun resolve(imageKey: String?): Int = imageKey?.let(images::get) ?: R.drawable.award_generic
}

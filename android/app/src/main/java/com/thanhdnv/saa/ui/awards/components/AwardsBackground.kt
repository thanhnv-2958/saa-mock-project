package com.thanhdnv.saa.ui.awards.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.thanhdnv.saa.ui.home.components.HomeBackground

/**
 * Key-visual art at the top of the page. The Awards design ([iOS] Award_MVP, node 6885:10733 "mm_media_bg") is the same
 * artwork, crop (-0.1, -310.176, 101.245% x 170.394%) and shadows (Shadow Left 0.07% / 18.61% / 77.2%, Shadow Bottom
 * 25.41%) as Home's, so [HomeBackground] is reused as is (375x812 at the top of the page, scrolling with it).
 */
@Composable
fun AwardsBackground(modifier: Modifier = Modifier) = HomeBackground(modifier)

package com.thanhdnv.saa.ui.shell

import com.thanhdnv.saa.ui.home.components.BottomTab

/** The screen a bottom-bar tab opens, or null when it has none yet (Kudos: "Sắp ra mắt"). */
internal fun BottomTab.destination(): SelectedTab? = when (this) {
    BottomTab.Saa2025 -> SelectedTab.Home
    BottomTab.Awards -> SelectedTab.Awards
    BottomTab.Profile -> SelectedTab.Profile
    BottomTab.Kudos -> null
}

/** The tab highlighted while [this] screen shows. */
internal fun SelectedTab.bottomTab(): BottomTab = when (this) {
    SelectedTab.Home -> BottomTab.Saa2025
    SelectedTab.Awards -> BottomTab.Awards
    SelectedTab.Profile -> BottomTab.Profile
}

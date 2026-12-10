package com.thanhdnv.saa.ui.shell

import com.thanhdnv.saa.ui.home.components.BottomTab

/** The screen a bottom-bar tab opens: every tab has one (F001 A6). */
internal fun BottomTab.destination(): SelectedTab = when (this) {
    BottomTab.Saa2025 -> SelectedTab.Home
    BottomTab.Awards -> SelectedTab.Awards
    BottomTab.Kudos -> SelectedTab.Kudos
    BottomTab.Profile -> SelectedTab.Profile
}

/** The tab highlighted while [this] screen shows. */
internal fun SelectedTab.bottomTab(): BottomTab = when (this) {
    SelectedTab.Home -> BottomTab.Saa2025
    SelectedTab.Awards -> BottomTab.Awards
    SelectedTab.Kudos -> BottomTab.Kudos
    SelectedTab.Profile -> BottomTab.Profile
}

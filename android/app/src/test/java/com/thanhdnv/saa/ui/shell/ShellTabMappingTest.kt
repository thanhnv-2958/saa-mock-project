package com.thanhdnv.saa.ui.shell

import com.thanhdnv.saa.ui.home.components.BottomTab
import org.junit.Assert.assertEquals
import org.junit.Test

/** Bottom bar <-> shell body (F001 SM-002): every tab, Kudos included (F001 A6), opens its own screen. */
class ShellTabMappingTest {
    @Test
    fun everyTabOpensItsScreen() {
        assertEquals(SelectedTab.Home, BottomTab.Saa2025.destination())
        assertEquals(SelectedTab.Awards, BottomTab.Awards.destination())
        assertEquals(SelectedTab.Kudos, BottomTab.Kudos.destination())
        assertEquals(SelectedTab.Profile, BottomTab.Profile.destination())
    }

    @Test
    fun everyScreenHighlightsTheTabThatOpensIt() {
        for (screen in SelectedTab.entries) {
            assertEquals(screen, screen.bottomTab().destination())
        }
        assertEquals(BottomTab.Saa2025, SelectedTab.Home.bottomTab())
        assertEquals(BottomTab.Awards, SelectedTab.Awards.bottomTab())
        assertEquals(BottomTab.Kudos, SelectedTab.Kudos.bottomTab())
        assertEquals(BottomTab.Profile, SelectedTab.Profile.bottomTab())
    }
}

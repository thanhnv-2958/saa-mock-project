package com.thanhdnv.saa.ui.shell

import com.thanhdnv.saa.ui.home.components.BottomTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Bottom bar <-> shell body (F001 SM-002): SAA 2025, Awards and Profile are screens; Kudos is not built yet. */
class ShellTabMappingTest {
    @Test
    fun builtTabsOpenTheirScreen() {
        assertEquals(SelectedTab.Home, BottomTab.Saa2025.destination())
        assertEquals(SelectedTab.Awards, BottomTab.Awards.destination())
        assertEquals(SelectedTab.Profile, BottomTab.Profile.destination())
    }

    @Test
    fun kudosHasNoScreenYet() {
        assertNull(BottomTab.Kudos.destination())
    }

    @Test
    fun everyScreenHighlightsTheTabThatOpensIt() {
        for (screen in SelectedTab.entries) {
            assertEquals(screen, screen.bottomTab().destination())
        }
        assertEquals(BottomTab.Saa2025, SelectedTab.Home.bottomTab())
        assertEquals(BottomTab.Awards, SelectedTab.Awards.bottomTab())
        assertEquals(BottomTab.Profile, SelectedTab.Profile.bottomTab())
    }
}

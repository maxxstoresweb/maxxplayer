package com.mplayer.pro.features.tv

import com.mplayer.pro.features.tv.components.CategoryEnterResult
import com.mplayer.pro.features.tv.components.DashboardBackAction
import com.mplayer.pro.features.tv.components.DashboardPane
import com.mplayer.pro.features.tv.components.SidebarMode
import com.mplayer.pro.features.tv.components.isSidebarExpandedFor
import com.mplayer.pro.features.tv.components.resolveCategoryEnterTransition
import com.mplayer.pro.features.tv.components.resolveCompactCategoryBadge
import com.mplayer.pro.features.tv.components.resolveDashboardBackAction
import com.mplayer.pro.features.tv.components.sidebarModeFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveTvSidebarStateTest {

    @Test
    fun `sidebar is expanded only in CATEGORIES and collapsed in CHANNELS and EPG`() {
        assertEquals(SidebarMode.EXPANDED, sidebarModeFor(DashboardPane.CATEGORIES))
        assertEquals(SidebarMode.COLLAPSED, sidebarModeFor(DashboardPane.CHANNELS))
        assertEquals(SidebarMode.COLLAPSED, sidebarModeFor(DashboardPane.EPG))

        assertTrue(isSidebarExpandedFor(DashboardPane.CATEGORIES))
        assertFalse(isSidebarExpandedFor(DashboardPane.CHANNELS))
        assertFalse(isSidebarExpandedFor(DashboardPane.EPG))
    }

    @Test
    fun `approved BACK hierarchy steps cleanly from col3 to col2 compact to col1 expanded to exit confirmation`() {
        val fromCol3 = resolveDashboardBackAction(DashboardPane.EPG)
        assertEquals(DashboardBackAction.MoveToPane(DashboardPane.CHANNELS), fromCol3)
        assertFalse(isSidebarExpandedFor((fromCol3 as DashboardBackAction.MoveToPane).targetPane))

        val fromCol2 = resolveDashboardBackAction(DashboardPane.CHANNELS)
        assertEquals(DashboardBackAction.MoveToPane(DashboardPane.CATEGORIES), fromCol2)
        assertTrue(isSidebarExpandedFor((fromCol2 as DashboardBackAction.MoveToPane).targetPane))

        val fromCol1 = resolveDashboardBackAction(DashboardPane.CATEGORIES)
        assertEquals(DashboardBackAction.TriggerExitConfirmation, fromCol1)
    }

    @Test
    fun `category enter transition guards locked adult, search and empty categories`() {
        assertEquals(
            CategoryEnterResult.OPEN_ADULT_PIN,
            resolveCategoryEnterTransition("adultos_all", isAdult = true, isAdultUnlocked = false, hasContent = true)
        )
        assertEquals(
            CategoryEnterResult.ENTER_CONTENT,
            resolveCategoryEnterTransition("adultos_all", isAdult = true, isAdultUnlocked = true, hasContent = true)
        )
        assertEquals(
            CategoryEnterResult.OPEN_SEARCH,
            resolveCategoryEnterTransition("search", isAdult = false, isAdultUnlocked = false, hasContent = true)
        )
        assertEquals(
            CategoryEnterResult.STAY_IN_CATEGORIES_EMPTY,
            resolveCategoryEnterTransition("favorites", isAdult = false, isAdultUnlocked = false, hasContent = false)
        )
        assertEquals(
            CategoryEnterResult.ENTER_CONTENT,
            resolveCategoryEnterTransition("eventos_dia", isAdult = false, isAdultUnlocked = false, hasContent = true)
        )
        assertEquals(
            CategoryEnterResult.ENTER_CONTENT,
            resolveCategoryEnterTransition("filmes_series", isAdult = false, isAdultUnlocked = false, hasContent = true)
        )
    }

    @Test
    fun `compact badges disambiguate quality, international and dynamic server categories`() {
        assertEquals("4K", resolveCompactCategoryBadge(SmartCategory("4k_all", "4K ULTRA HD", "4K", 0)))
        assertEquals("FHD", resolveCompactCategoryBadge(SmartCategory("fhd_all", "FULL HD", "FHD", 0)))
        assertEquals("US", resolveCompactCategoryBadge(SmartCategory("int_eua", "EUA", "EUA", 0)))
        assertEquals("PT", resolveCompactCategoryBadge(SmartCategory("int_portugal", "PORTUGAL", "PT", 0)))
        assertEquals("SP", resolveCompactCategoryBadge(SmartCategory("srv_99", "SPORTV PREMIUM", "SPORTV", 0, isServer = true)))
        assertNull(resolveCompactCategoryBadge(SmartCategory("eventos_dia", "JOGOS DO DIA", "Jogos", 0)))
    }
}

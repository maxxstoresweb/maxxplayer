package com.mplayer.pro.features.tv

import androidx.compose.ui.unit.dp
import com.mplayer.pro.features.tv.components.DashboardPane
import com.mplayer.pro.features.tv.components.LiveTvCategoryLayoutPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveTvCategoryLayoutPolicyTest {

    @Test
    fun `expanded state preserves exact 1-3 parity on 1280dp baseline`() {
        val widths = LiveTvCategoryLayoutPolicy.calculateColumnWidths(
            screenWidth = 1280.dp,
            isGamesMode = false,
            activePane = DashboardPane.CATEGORIES,
            sidebarProgress = 1f
        )

        assertEquals(1280f / 3f, widths.sidebarWidth.value, 0.05f)
        assertEquals(1280f / 3f, widths.contentWidth.value, 0.05f)
        assertEquals(1280f / 3f, widths.detailsWidth.value, 0.1f)
        assertEquals(1280f, widths.sidebarWidth.value + widths.contentWidth.value + widths.detailsWidth.value, 0.05f)
    }

    @Test
    fun `collapsed state on 1280dp redistributes space cleanly for games, channels and epg`() {
        val gamesWidths = LiveTvCategoryLayoutPolicy.calculateColumnWidths(
            screenWidth = 1280.dp,
            isGamesMode = true,
            activePane = DashboardPane.CHANNELS,
            sidebarProgress = 0f
        )
        assertEquals(88f, gamesWidths.sidebarWidth.value, 0.01f)
        assertEquals(560.24f, gamesWidths.contentWidth.value, 0.5f)
        assertEquals(631.76f, gamesWidths.detailsWidth.value, 0.5f)

        val channelsWidths = LiveTvCategoryLayoutPolicy.calculateColumnWidths(
            screenWidth = 1280.dp,
            isGamesMode = false,
            activePane = DashboardPane.CHANNELS,
            sidebarProgress = 0f
        )
        assertEquals(88f, channelsWidths.sidebarWidth.value, 0.01f)
        assertEquals(500.64f, channelsWidths.contentWidth.value, 0.5f)
        assertEquals(691.36f, channelsWidths.detailsWidth.value, 0.5f)

        val epgWidths = LiveTvCategoryLayoutPolicy.calculateColumnWidths(
            screenWidth = 1280.dp,
            isGamesMode = false,
            activePane = DashboardPane.EPG,
            sidebarProgress = 0f
        )
        assertEquals(88f, epgWidths.sidebarWidth.value, 0.01f)
        assertEquals(460.11f, epgWidths.contentWidth.value, 0.5f)
        assertEquals(731.89f, epgWidths.detailsWidth.value, 0.5f)
        assertTrue(epgWidths.detailsWidth > channelsWidths.detailsWidth)
    }

    @Test
    fun `width invariant holds across screen sizes, panes and interpolation steps`() {
        val screens = listOf(960.dp, 1280.dp, 1920.dp)
        val steps = listOf(-0.2f, 0f, 0.25f, 0.5f, 0.75f, 1f, 1.3f)
        val panes = DashboardPane.values().toList()

        for (screen in screens) {
            for (isGames in listOf(false, true)) {
                for (pane in panes) {
                    for (step in steps) {
                        val w = LiveTvCategoryLayoutPolicy.calculateColumnWidths(
                            screenWidth = screen,
                            isGamesMode = isGames,
                            activePane = pane,
                            sidebarProgress = step
                        )
                        val total = w.sidebarWidth.value + w.contentWidth.value + w.detailsWidth.value
                        assertEquals(screen.value, total, 0.1f)
                        assertTrue(w.sidebarWidth.value >= 72f)
                        assertTrue(w.contentWidth.value > 0f)
                        assertTrue(w.detailsWidth.value > 0f)
                    }
                }
            }
        }
    }

    @Test
    fun `label and compact emblem alpha curves prevent visual overlap during collapse`() {
        assertEquals(0f, LiveTvCategoryLayoutPolicy.labelAlphaFor(0f), 0.001f)
        assertEquals(0f, LiveTvCategoryLayoutPolicy.labelAlphaFor(0.35f), 0.001f)
        assertEquals(1f, LiveTvCategoryLayoutPolicy.labelAlphaFor(1f), 0.001f)

        assertEquals(1f, LiveTvCategoryLayoutPolicy.compactEmblemAlphaFor(0f), 0.001f)
        assertEquals(1f, LiveTvCategoryLayoutPolicy.compactEmblemAlphaFor(0.20f), 0.001f)
        assertEquals(0f, LiveTvCategoryLayoutPolicy.compactEmblemAlphaFor(0.70f), 0.001f)
        assertEquals(0f, LiveTvCategoryLayoutPolicy.compactEmblemAlphaFor(1f), 0.001f)
    }
}

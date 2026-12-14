package com.mplayer.pro.features.tv

import com.mplayer.pro.features.homer.HomeSoccerGameItem
import com.mplayer.pro.network.api.XtreamStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardGamesBuilderTest {

    private fun channel(
        number: Int,
        name: String,
        categoryId: String = "eventos_dia",
        categoryName: String = "JOGOS DO DIA"
    ): ChannelGroup = ChannelGroup(
        baseName = name,
        logo = "",
        categoryId = categoryId,
        categoryName = categoryName,
        variants = listOf(
            XtreamStream(
                num = number,
                name = "$name HD",
                stream_type = "live",
                stream_id = 1000 + number,
                stream_icon = "",
                category_id = categoryId
            )
        ),
        number = number
    )

    @Test
    fun officialGames_preserveTeamCrests_andExcludeNonSportsChannels() {
        val channels = listOf(
            channel(9, "A Fazenda 18 Mosaico"),
            channel(29, "Apple TV 01"),
            channel(76, "Band Sports"),
            channel(120, "Premiere 1"),
            channel(121, "SporTV")
        )
        val official = listOf(
            HomeSoccerGameItem(
                id = "501",
                homeTeam = "Flamengo",
                awayTeam = "Palmeiras",
                homeLogo = "https://crests.football-data.org/1783.png",
                awayLogo = "https://crests.football-data.org/1769.png",
                score = "2 x 1",
                time = "16:00",
                league = "Brasileirão Série A",
                status = "AO VIVO",
                isLive = true
            ),
            HomeSoccerGameItem(
                id = "502",
                homeTeam = "Real Madrid",
                awayTeam = "Barcelona",
                homeLogo = "https://crests.football-data.org/86.png",
                awayLogo = "https://crests.football-data.org/81.png",
                score = null,
                time = "18:30",
                league = "La Liga",
                status = "HOJE",
                isLive = false
            )
        )

        val logosByName = buildUnifiedTeamLogosByName(official, emptyList(), emptyMap())
        val entries = buildDashboardGameEntries(
            channels = channels,
            officialGames = official,
            legacyMatches = emptyList(),
            teamLogosById = emptyMap(),
            teamLogosByName = logosByName
        )

        assertEquals(2, entries.size)
        // Nenhum jogo vinculado a A Fazenda ou Apple TV
        assertTrue(entries.none { it.channel.baseName.contains("Fazenda", ignoreCase = true) })
        assertTrue(entries.none { it.channel.baseName.contains("Apple TV", ignoreCase = true) })
        // Todos com escudos preenchidos e sem placeholder
        entries.forEach { entry ->
            assertFalse(entry.info.isScheduledPlaceholder)
            assertFalse(entry.info.homeLogoUrl.isNullOrBlank())
            assertFalse(entry.info.awayLogoUrl.isNullOrBlank())
        }
        // Live aparece primeiro com placar e escudos oficiais
        assertEquals("FLAMENGO", entries[0].info.homeTeam)
        assertEquals("PALMEIRAS", entries[0].info.awayTeam)
        assertEquals("https://crests.football-data.org/1783.png", entries[0].info.homeLogoUrl)
        assertEquals("https://crests.football-data.org/1769.png", entries[0].info.awayLogoUrl)
        assertEquals("2 x 1", entries[0].info.time)
        assertEquals("Premiere 1", entries[0].channel.baseName)
    }

    @Test
    fun exactFixtureChannelMatch_takesPriorityAndGuaranteesUniqueLazyKeys() {
        val channels = listOf(
            channel(1, "Premiere 1"),
            channel(2, "ESPN 2 - Arsenal x Chelsea"),
            channel(3, "SporTV"),
            // Duplicado de nome na mesma categoria deve ser deduplicado
            channel(4, "SporTV")
        )
        val official = listOf(
            HomeSoccerGameItem(
                id = "601",
                homeTeam = "Arsenal",
                awayTeam = "Chelsea",
                homeLogo = "https://crests.football-data.org/57.png",
                awayLogo = "https://crests.football-data.org/61.png",
                time = "14:00",
                league = "Premier League",
                status = "HOJE",
                isLive = false
            ),
            HomeSoccerGameItem(
                id = "602",
                homeTeam = "Liverpool",
                awayTeam = "Man City",
                homeLogo = "https://crests.football-data.org/64.png",
                awayLogo = "https://crests.football-data.org/65.png",
                time = "17:00",
                league = "Premier League",
                status = "HOJE",
                isLive = false
            )
        )

        val entries = buildDashboardGameEntries(
            channels = channels,
            officialGames = official,
            legacyMatches = emptyList(),
            teamLogosById = emptyMap(),
            teamLogosByName = buildUnifiedTeamLogosByName(official, emptyList(), emptyMap())
        )

        assertEquals(2, entries.size)
        // Arsenal x Chelsea deve parear exatamente com o canal ESPN 2 - Arsenal x Chelsea
        assertEquals("ESPN 2 - Arsenal x Chelsea", entries[0].channel.baseName)
        assertEquals("https://crests.football-data.org/57.png", entries[0].info.homeLogoUrl)
        assertEquals("https://crests.football-data.org/61.png", entries[0].info.awayLogoUrl)

        // Todas as chaves de LazyColumn e foco devem ser unicas
        val lazyKeys = entries.map { "games-${it.channel.categoryId}-${it.channel.number}-${it.channel.baseName}" }
        val focusKeys = entries.map { "${it.channel.categoryId}::${it.channel.baseName}" }
        assertEquals(lazyKeys.size, lazyKeys.toSet().size)
        assertEquals(focusKeys.size, focusKeys.toSet().size)
    }

    @Test
    fun unifiedTeamLogoLookup_resolvesNormalizedAndCanonicalNames() {
        val official = listOf(
            HomeSoccerGameItem(
                id = "701",
                homeTeam = "São Paulo",
                awayTeam = "Grêmio",
                homeLogo = "https://res.cloudinary.com/demo/spfc.png",
                awayLogo = "https://res.cloudinary.com/demo/gremio.png"
            )
        )
        val map = buildUnifiedTeamLogosByName(official, emptyList(), emptyMap())

        assertEquals(
            "https://res.cloudinary.com/demo/spfc.png",
            resolveSoccerTeamLogo("Sao Paulo", null, emptyMap(), map)
        )
        assertEquals(
            "https://res.cloudinary.com/demo/gremio.png",
            resolveSoccerTeamLogo("Gremio", null, emptyMap(), map)
        )
    }

    @Test
    fun smartCategoryEventosDia_excludesNonSportsNoise() {
        val eventosCat = SmartCategoryProvider.categories.first { it.id == "eventos_dia" }
        assertTrue(eventosCat.excludeKeywords.any { "a fazenda 18 mosaico".contains(it) })
        assertTrue(eventosCat.excludeKeywords.any { "apple tv 01".contains(it) })
        assertFalse(eventosCat.excludeKeywords.any { "band sports".contains(it) })
        assertFalse(eventosCat.excludeKeywords.any { "premiere 1".contains(it) })
        assertTrue(eventosCat.keywords.any { "band sports".contains(it) })
        assertTrue(eventosCat.keywords.any { "premiere 1".contains(it) })
    }
}

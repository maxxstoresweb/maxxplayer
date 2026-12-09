package com.mplayer.pro.preview

import com.mplayer.pro.network.api.*
import com.mplayer.pro.features.profiles.ProfileEntry
import com.mplayer.pro.features.homer.HomeContentItem
import com.mplayer.pro.features.homer.HomePlatform
import com.mplayer.pro.features.homer.HomeUiState

object PreviewData {
    val cast = listOf(
        TmdbCast(1, "Cillian Murphy", "J. Robert Oppenheimer", "/v0V8t6Y39pUscsB8DCHlCioY0R3.jpg"),
        TmdbCast(2, "Emily Blunt", "Kitty Oppenheimer", "/n8t97idL763T9idp6PPrY7T388E.jpg"),
        TmdbCast(3, "Matt Damon", "Leslie Groves", "/h8S6P2G4mS02pZ8DCHlCioY0R3.jpg")
    )

    val episodes = listOf(
        XtreamEpisode(id = "1", episode_num = 1, title = "O Começo", container_extension = "mp4", info = null, custom_sid = null, added = null, season = 1, direct_source = null),
        XtreamEpisode(id = "2", episode_num = 2, title = "O Labirinto", container_extension = "mp4", info = null, custom_sid = null, added = null, season = 1, direct_source = null)
    )

    val seasons = listOf(
        XtreamSeason(air_date = "2024", episode_count = 10, id = 1, name = "Temporada 1", overview = "", season_number = 1, vote_average = 8.5, cover = "", cover_big = "")
    )

    val movies = listOf(
        ContentItem(
            id = "br_1",
            title = "Backrooms",
            posterUrl = "https://image.tmdb.org/t/p/w500/8Gxv8S7eeG0s1Sqv6ccO0XvLZPB.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/original/9yCVXEC4mO1zW4K0YkU0xszSOPY.jpg",
            type = ContentType.MOVIE,
            year = "2024",
            rating = "7.1",
            description = "O Labirinto"
        ),
        ContentItem(
            id = "1",
            title = "Oppenheimer",
            posterUrl = "https://image.tmdb.org/t/p/w500/8Gxv8S7eeG0s1Sqv6ccO0XvLZPB.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/original/rM5YpT967pBy36p89mC2Yp00Xv.jpg",
            type = ContentType.MOVIE,
            year = "2023",
            rating = "8.1"
        ),
        ContentItem(
            id = "2",
            title = "Barbie",
            posterUrl = "https://image.tmdb.org/t/p/w500/iuFNm91HovDCH3YIuP0SslS3a3u.jpg",
            backdropUrl = "https://image.tmdb.org/t/p/original/ctM8G2o4o3fvwsBhS9IwoqQvlg6.jpg",
            type = ContentType.MOVIE,
            year = "2023",
            rating = "7.2"
        )
    )

    val categories = listOf(
        Category("1", "Destaques", movies),
        Category("2", "Tendências", movies.reversed())
    )

    val platforms = listOf(
        StreamingService("nfx", "Netflix", "", null, "#E50914", ""),
        StreamingService("prm", "Prime Video", "", null, "#00A8E1", ""),
        StreamingService("dis", "Disney+", "", null, "#006E99", "")
    )

    val profiles = listOf(
        ProfileEntry(1, "Rangel", "https://i.postimg.cc/XGLDzjq2/1avatarmulher.png", false, null),
        ProfileEntry(2, "Kids", "https://i.postimg.cc/FdpnBr1Q/7avatarmenino.png", false, null)
    )

    // ── HOME (espelho da WEB MAXX PLAYER) ──────────────────────────────
    private fun movie(id: String, title: String, year: String, rating: Double) = HomeContentItem(
        id = id,
        title = title,
        type = "MOVIE",
        streamId = id,
        posterUrl = "https://image.tmdb.org/t/p/w500/8Gxv8S7eeG0s1Sqv6ccO0XvLZPB.jpg",
        backdropUrl = "https://image.tmdb.org/t/p/original/9yCVXEC4mO1zW4K0YkU0xszSOPY.jpg",
        overview = "Um thriller intenso com visual premiado e narrativa envolvente.",
        rating = rating,
        year = year,
        genres = listOf("Ação", "Drama")
    )

    private fun series(id: String, title: String, year: String, rating: Double) = HomeContentItem(
        id = id,
        title = title,
        type = "SERIES",
        seriesId = id,
        posterUrl = "https://image.tmdb.org/t/p/w500/iuFNm91HovDCH3YIuP0SslS3a3u.jpg",
        backdropUrl = "https://image.tmdb.org/t/p/original/ctM8G2o4o3fvwsBhS9IwoqQvlg6.jpg",
        overview = "Série aclamada pela crítica com temporadas repletas de reviravoltas.",
        rating = rating,
        year = year,
        genres = listOf("Suspense", "Ficção")
    )

    val homePlatforms = listOf(
        HomePlatform("nfx", "Netflix", "https://image.tmdb.org/t/p/w500/8Gxv8S7eeG0s1Sqv6ccO0XvLZPB.jpg", null, "#E50914"),
        HomePlatform("prm", "Prime Video", "https://image.tmdb.org/t/p/w500/iuFNm91HovDCH3YIuP0SslS3a3u.jpg", null, "#00A8E1"),
        HomePlatform("dis", "Disney+", "https://image.tmdb.org/t/p/w500/9yCVXEC4mO1zW4K0YkU0xszSOPY.jpg", null, "#006E99"),
        HomePlatform("hbo", "HBO Max", "https://image.tmdb.org/t/p/w500/rM5YpT967pBy36p89mC2Yp00Xv.jpg", null, "#5822B4")
    )

    val home = HomeUiState(
        hero = movie("br_1", "Backrooms", "2024", 7.1),
        platforms = homePlatforms,
        topMovies = listOf(
            movie("1", "Oppenheimer", "2023", 8.1),
            movie("2", "Barbie", "2023", 7.2),
            movie("3", "Duna 2", "2024", 8.4),
            movie("4", "Interestelar", "2014", 8.6),
            movie("5", "Coringa", "2019", 8.3),
            movie("6", "Batman", "2022", 7.8)
        ),
        topSeries = listOf(
            series("s1", "The Crown", "2023", 8.5),
            series("s2", "Mandaloriano", "2023", 8.2),
            series("s3", "Round 6", "2021", 7.8),
            series("s4", "Wandinha", "2022", 8.0),
            series("s5", "Pousada Frura", "2022", 7.6),
            series("s6", "The Last of Us", "2023", 8.7)
        ),
        latestMovies = listOf(
            movie("l1", "Furiosa", "2024", 7.9),
            movie("l2", "Deadpool 3", "2024", 8.0),
            movie("l3", "Rebel Moon", "2023", 6.4),
            movie("l4", "Civil War", "2024", 7.5),
            movie("l5", "Godzilla x Kong", "2024", 7.0)
        ),
        latestSeries = listOf(
            series("ls1", "Shogun", "2024", 8.9),
            series("ls2", "Fallout", "2024", 8.4),
            series("ls3", "3 Corpos", "2024", 7.7),
            series("ls4", "Ripley", "2024", 8.1),
            series("ls5", "True Detective", "2024", 7.9)
        )
    )
}

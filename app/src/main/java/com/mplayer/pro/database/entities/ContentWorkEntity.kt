package com.mplayer.pro.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * B4b (2026-09-04): OBRA CANÔNICA do Smart Catalog Global.
 *
 * Identidade da obra é IMUTÁVEL após criação (`canonical_key`) e sobrevive a
 * troca de servidor, remoção de fonte e qualidade diferente. stream_id pertence
 * à FONTE (content_source), nunca à obra.
 *
 * canonical_key:
 *  - "tmdb:{id}:{type}"          → TMDB_EXACT (merge seguro)
 *  - "ny:{norm}:{ano}:{type}"    → HIGH_TITLE_YEAR (título normalizado + ano + tipo)
 *  - "un:{server}:{stream}:{type}" → UNRESOLVED (sem ano/TMDB: identidade por fonte,
 *    NUNCA mescla automaticamente com outra fonte — anti-false-merge)
 *
 * B5a (2026-09-06): DIMENSÕES MULTIDIMENSIONAIS pertencem AQUI (à obra), nunca
 * duplicadas por source. Uma obra pode ter simultaneamente: platform, audience,
 * genres, ageRating, isKids, isAnime, contentType + confidence/provenance.
 */
@Entity(
    tableName = "content_work",
    indices = [
        Index(value = ["canonical_key"], unique = true),
        Index(value = ["tmdb_id"]),
        Index(value = ["normalized_title", "year", "content_type"]),
        Index(value = ["is_kids"]),
        Index(value = ["is_anime"]),
        Index(value = ["audience"]),
        Index(value = ["age_rating"])
    ]
)
data class ContentWorkEntity(
    @PrimaryKey(autoGenerate = true)
    val work_id: Long = 0,

    @ColumnInfo(name = "canonical_key") val canonical_key: String,

    @ColumnInfo(name = "tmdb_id") val tmdb_id: Int? = null,

    @ColumnInfo(name = "title") val title: String,

    @ColumnInfo(name = "normalized_title") val normalized_title: String,

    @ColumnInfo(name = "original_title") val original_title: String? = null,

    @ColumnInfo(name = "year") val year: String? = null,

    /** "movie" | "series" — filme e série são obras distintas sempre. */
    @ColumnInfo(name = "content_type") val content_type: String,

    @ColumnInfo(name = "poster_url") val poster_url: String? = null,
    @ColumnInfo(name = "backdrop_url") val backdrop_url: String? = null,
    @ColumnInfo(name = "logo_url") val logo_url: String? = null,
    @ColumnInfo(name = "overview") val overview: String? = null,
    @ColumnInfo(name = "rating") val rating: String? = null,

    /** TMDB_EXACT | HIGH_TITLE_YEAR | UNRESOLVED */
    @ColumnInfo(name = "match_state") val match_state: String,

    // ===== B5a: DIMENSÕES MULTIDIMENSIONAIS (2026-09-06) =====

    /** Plataforma identificada (nfx/hbo/maxx/ani/...). Seed por platform_cache (B3). */
    @ColumnInfo(name = "platform_id") val platform_id: String? = null,
    @ColumnInfo(name = "platform_source") val platform_source: String? = null,

    /** KIDS | TEEN | GENERAL | ADULT | UNKNOWN */
    @ColumnInfo(name = "audience") val audience: String? = null,

    /** L | 10 | 12 | 14 | 16 | 18 */
    @ColumnInfo(name = "age_rating") val age_rating: String? = null,
    @ColumnInfo(name = "age_rating_region") val age_rating_region: String? = null,
    @ColumnInfo(name = "age_rating_source") val age_rating_source: String? = null,
    @ColumnInfo(name = "age_rating_confidence") val age_rating_confidence: String? = null,

    /** CSV de gêneros (ex.: "Animation,Family,Comedy"). Multi-gênero sem coluna única exclusiva. */
    @ColumnInfo(name = "genres") val genres: String? = null,

    /** Tri-state: 1=true | 0=false | NULL=indeterminado (não entra na coleção sensível). */
    @ColumnInfo(name = "is_kids") val is_kids: Int? = null,
    @ColumnInfo(name = "kids_source") val kids_source: String? = null,
    @ColumnInfo(name = "kids_confidence") val kids_confidence: String? = null,

    /** Tri-state: 1=true | 0=false | NULL=indeterminado. Tag, NÃO plataforma. */
    @ColumnInfo(name = "is_anime") val is_anime: Int? = null,
    @ColumnInfo(name = "anime_source") val anime_source: String? = null,
    @ColumnInfo(name = "anime_confidence") val anime_confidence: String? = null,

    // ===== ADENDO: DIMENSÃO ADULT (2026-09-07) — MAXXRED priority =====
    // Adult/XXX ≠ 18 (ageRating) — dimensão distinta. Adult explícito → MAXXRED e
    // NÃO entra em plataforma comum (netflix/prime/disney/max/...). Tri-state.
    @ColumnInfo(name = "is_adult") val is_adult: Int? = null,
    @ColumnInfo(name = "adult_source") val adult_source: String? = null,
    @ColumnInfo(name = "adult_confidence") val adult_confidence: String? = null,

    @ColumnInfo(name = "classification_score") val classification_score: Float? = null,
    @ColumnInfo(name = "classified_at") val classified_at: Long? = null,

    @ColumnInfo(name = "created_at") val created_at: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updated_at: Long = System.currentTimeMillis()
)

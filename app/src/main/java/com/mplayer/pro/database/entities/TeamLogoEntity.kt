package com.mplayer.pro.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Cache persistente de escudos de times.
 * Sobrevive a reinicializações do app.
 */
@Entity(tableName = "team_logos")
data class TeamLogoEntity(
    @PrimaryKey
    val normalizedKey: String,        // ex: "flamengo", "gremio"
    
    val canonicalName: String,        // ex: "Flamengo", "Grêmio"
    val teamId: Int? = null,          // SportsData.io team ID quando disponível
    val logoUrl: String? = null,      // URL do escudo (Cloudinary ou fonte externa)
    val provider: String = "unknown", // "sportsdata" | "thesportsdb" | "cloudinary" | "fallback" | "not_found"
    val status: String = "FOUND",     // "FOUND" | "NOT_FOUND"
    val resolvedAt: Long = System.currentTimeMillis(),
    val negativeCacheUntil: Long = 0  // timestamp para negative cache TTL (0 = sem negative cache)
) {
    /** Verifica se o negative cache ainda é válido */
    fun isNegativeCacheValid(): Boolean {
        return status == "NOT_FOUND" && negativeCacheUntil > System.currentTimeMillis()
    }
    
    /** Converte para LogoEntity (sem anotações Room) */
    fun toLogoEntity(): com.mplayer.pro.network.repository.TeamLogoRepository.LogoEntity {
        return com.mplayer.pro.network.repository.TeamLogoRepository.LogoEntity(
            normalizedKey = normalizedKey,
            canonicalName = canonicalName,
            teamId = teamId,
            logoUrl = logoUrl,
            provider = provider,
            status = status,
            resolvedAt = resolvedAt,
            negativeCacheUntil = negativeCacheUntil
        )
    }
    
    /** Cria TeamLogoEntity a partir de LogoEntity */
    companion object {
        fun fromLogoEntity(logoEntity: com.mplayer.pro.network.repository.TeamLogoRepository.LogoEntity): TeamLogoEntity {
            return TeamLogoEntity(
                normalizedKey = logoEntity.normalizedKey,
                canonicalName = logoEntity.canonicalName,
                teamId = logoEntity.teamId,
                logoUrl = logoEntity.logoUrl,
                provider = logoEntity.provider,
                status = logoEntity.status,
                resolvedAt = logoEntity.resolvedAt,
                negativeCacheUntil = logoEntity.negativeCacheUntil
            )
        }
    }
}
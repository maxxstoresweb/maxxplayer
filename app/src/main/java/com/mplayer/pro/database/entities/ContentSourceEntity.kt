package com.mplayer.pro.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index

/**
 * B4b (2026-09-04): FONTE/STREAM de uma obra canônica.
 *
 * PK composta (server_id, stream_id, stream_type) garante unicidade da fonte:
 * reprocessar o mesmo catálogo não duplica (upsert idempotente).
 * work_id → content_work (N sources por obra; 1 work por source).
 *
 * Qualidade só com sinal real do nome:
 *  - quality_label: derivado do nome ("4K","FHD","1080p"...) — NÃO afirma resolução física
 *  - resolution: apenas quando numérica explícita (1080p/2160p...)
 *  - hdr_type: apenas quando explícito (HDR/HDR10/HDR10+/Dolby Vision)
 *  - audio_label: DUB/LEG/DUAL quando sinalizado
 * Sem sinal → campos NULL. Nunca inventar.
 */
@Entity(
    tableName = "content_source",
    primaryKeys = ["server_id", "stream_id", "stream_type"],
    indices = [
        Index(value = ["work_id"]),
        Index(value = ["server_id"])
    ]
)
data class ContentSourceEntity(
    @ColumnInfo(name = "server_id") val server_id: Int,
    @ColumnInfo(name = "stream_id") val stream_id: Int,
    @ColumnInfo(name = "stream_type") val stream_type: String,

    @ColumnInfo(name = "work_id") val work_id: Long,

    @ColumnInfo(name = "raw_name") val raw_name: String,
    @ColumnInfo(name = "category_id") val category_id: String? = null,
    @ColumnInfo(name = "category_name") val category_name: String? = null,

    @ColumnInfo(name = "quality_label") val quality_label: String? = null,
    @ColumnInfo(name = "resolution") val resolution: String? = null,
    @ColumnInfo(name = "hdr_type") val hdr_type: String? = null,
    @ColumnInfo(name = "audio_label") val audio_label: String? = null,
    @ColumnInfo(name = "container_extension") val container_extension: String? = null,

    /** "available" | "unavailable" — disponibilidade da fonte neste servidor. */
    @ColumnInfo(name = "status") val status: String = "available",

    @ColumnInfo(name = "created_at") val created_at: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updated_at: Long = System.currentTimeMillis()
)

package com.mplayer.pro.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * MINHAS LISTAS — lista criada pelo usuário dentro da MINHA MAXX da plataforma.
 * Persistência real (Room). Sem API backend de listas hoje; o app é a fonte.
 */
@Entity(tableName = "user_lists")
data class UserListEntity(
    @PrimaryKey val id: String,
    val name: String,
    val platformId: String,
    val createdAt: Long = System.currentTimeMillis()
)

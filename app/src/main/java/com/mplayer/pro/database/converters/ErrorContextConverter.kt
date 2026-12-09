package com.mplayer.pro.database.converters

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Type converter for ErrorContext to enable Room database storage.
 * Converts ErrorContext to/from JSON string for database persistence.
 */
class ErrorContextConverter {
    
    private val gson = Gson()
    
    @TypeConverter
    fun fromString(value: String?): Map<String, Any?>? {
        if (value == null) return null
        val type = object : TypeToken<Map<String, Any?>>() {}.type
        return gson.fromJson(value, type)
    }
    
    @TypeConverter
    fun toString(map: Map<String, Any?>?): String? {
        return gson.toJson(map)
    }
}

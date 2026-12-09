package com.mplayer.pro.core.performance

import com.google.gson.*
import com.mplayer.pro.core.performance.models.*
import java.lang.reflect.Type

/**
 * Serializes performance reports to JSON for storage and transmission.
 */
class PerformanceReportSerializer {
    
    private val gson = GsonBuilder()
        .registerTypeAdapter(PerformanceEvent::class.java, PerformanceEventAdapter())
        .create()
    
    fun serialize(report: PerformanceReport): String {
        return gson.toJson(report)
    }
    
    fun serializeEvents(events: List<PerformanceEvent>): String {
        return gson.toJson(events)
    }
    
    fun serializeStatistics(stats: SessionStatistics): String {
        return gson.toJson(stats)
    }
}

/**
 * Custom Gson adapter for PerformanceEvent sealed class.
 */
class PerformanceEventAdapter : JsonSerializer<PerformanceEvent>, JsonDeserializer<PerformanceEvent> {
    
    override fun serialize(
        src: PerformanceEvent,
        typeOfSrc: Type,
        context: JsonSerializationContext
    ): JsonElement {
        val jsonObject = JsonObject()
        jsonObject.addProperty("eventType", src.eventType.name)
        jsonObject.add("data", context.serialize(src))
        return jsonObject
    }
    
    override fun deserialize(
        json: JsonElement,
        typeOfT: Type,
        context: JsonDeserializationContext
    ): PerformanceEvent {
        val jsonObject = json.asJsonObject
        val eventType = PerformanceEventType.valueOf(jsonObject.get("eventType").asString)
        val data = jsonObject.get("data")
        
        return when (eventType) {
            PerformanceEventType.IMAGE_LOAD -> 
                context.deserialize(data, PerformanceEvent.ImageLoadEvent::class.java)
            PerformanceEventType.CATEGORY_SYNC -> 
                context.deserialize(data, PerformanceEvent.CategorySyncEvent::class.java)
            PerformanceEventType.PLAYER -> 
                context.deserialize(data, PerformanceEvent.PlayerEvent::class.java)
            PerformanceEventType.SCREEN_LOAD -> 
                context.deserialize(data, PerformanceEvent.ScreenLoadEvent::class.java)
            PerformanceEventType.API_CALL -> 
                context.deserialize(data, PerformanceEvent.ApiCallEvent::class.java)
            PerformanceEventType.MEMORY_WARNING -> 
                context.deserialize(data, PerformanceEvent.MemoryWarningEvent::class.java)
            PerformanceEventType.FRAME_DROP -> 
                context.deserialize(data, PerformanceEvent.FrameDropEvent::class.java)
        }
    }
}

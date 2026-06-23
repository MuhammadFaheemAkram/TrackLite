package bitfuse.tracklite.sdk.internal.mapper

import org.json.JSONObject

internal interface EventPayloadCodec {
    fun encode(properties: Map<String, String>): String

    fun decode(payload: String): Map<String, String>
}

internal object JsonEventPayloadCodec : EventPayloadCodec {
    override fun encode(properties: Map<String, String>): String =
        JSONObject().apply {
            properties.forEach { (key, value) -> put(key, value) }
        }.toString()

    override fun decode(payload: String): Map<String, String> {
        val json = JSONObject(payload)
        return buildMap {
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                put(key, json.getString(key))
            }
        }
    }
}

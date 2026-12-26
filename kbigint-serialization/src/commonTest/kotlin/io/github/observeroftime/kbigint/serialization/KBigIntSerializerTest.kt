package io.github.observeroftime.kbigint.serialization

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class KBigIntSerializerTest {
    companion object {
        private const val N = "9223372036854775808"
        private val json = Json { serializersModule = module }
    }

    @Serializable
    private data class Wrapper(val value: KBigInt)

    @Test
    fun testEncodeExplicit() {
        val element = Json.encodeToJsonElement(KBigIntSerializer, KBigInt(N))
        assertTrue { element.jsonPrimitive.isString }
        assertEquals(N, element.jsonPrimitive.content)
    }

    @Test
    fun testDecodeExplicit() {
        assertEquals(KBigInt(N), Json.decodeFromJsonElement(KBigIntSerializer, JsonPrimitive(N)))
    }

    @Test
    fun testEncodeAlias() {
        val element = Json.encodeToJsonElement(Wrapper(KBigInt(N)))
        val value = element.jsonObject.getValue("value").jsonPrimitive
        assertTrue { value.isString }
        assertEquals(N, value.content)
    }

    @Test
    fun testDecodeAlias() {
        val element = JsonObject(mapOf("value" to JsonPrimitive(N)))
        assertEquals(Wrapper(KBigInt(N)), Json.decodeFromJsonElement<Wrapper>(element))
    }

    @Test
    fun testEncodeModule() {
        val element = json.encodeToJsonElement(KBigInt(N))
        assertTrue { element.jsonPrimitive.isString }
        assertEquals(N, element.jsonPrimitive.content)
    }

    @Test
    fun testDecodeModule() {
        assertEquals(KBigInt(N), json.decodeFromJsonElement(JsonPrimitive(N)))
    }
}

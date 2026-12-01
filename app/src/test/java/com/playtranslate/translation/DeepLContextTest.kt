package com.playtranslate.translation

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * What a DeepL request carries in its `context` field, for each kind of
 * call: one text alone, one sentence cut from a screen
 * ([ScreenTextTranslator]) and a capture's batch, each with and without
 * recent lines. The lines themselves (which are taken, under which switch)
 * are [com.playtranslate.translationlog.ContextRingTest]'s and the
 * recorder's; here they are whatever the backend's provider returns.
 */
class DeepLContextTest {

    private val sentence = "彼は来た。"
    private val screen = "昨日のこと。彼は来た。"
    private val other = "別の文。"

    /** What the provider was asked with, one entry per request. */
    private val asked = mutableListOf<Triple<String, String, String?>>()

    /** The body of each request, parsed. */
    private val sent = mutableListOf<JsonObject>()

    /** A backend whose requests land in [sent] and are answered with one
     *  translation per text; its recent lines are [recent]. */
    private fun backend(recent: List<String> = emptyList()) = DeepLBackend(
        keyProvider = { "key:fx" },
        enabledProvider = { true },
        client = OkHttpClient.Builder().addInterceptor { chain ->
            val buffer = Buffer()
            chain.request().body?.writeTo(buffer)
            val body = Json.parseToJsonElement(buffer.readUtf8()).jsonObject
            sent += body
            val reply = body.getValue("text").jsonArray.indices
                .joinToString(",", """{"translations":[""", "]}") { """{"text":"t$it"}""" }
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(reply.toResponseBody("application/json".toMediaType()))
                .build()
        }.build(),
        recentLinesProvider = { source, target, screenText ->
            asked += Triple(source, target, screenText)
            recent
        },
    )

    private fun JsonObject.texts() = getValue("text").jsonArray.map { it.jsonPrimitive.content }
    private fun JsonObject.context() = get("context")?.jsonPrimitive?.content

    @Test fun `one text alone, with no recent lines, is the request it was before`() = runBlocking {
        assertEquals("t0", backend().translate(sentence, "ja", "en"))
        val body = sent.single()
        assertEquals(setOf("text", "target_lang", "source_lang"), body.keys)
        assertEquals(listOf(sentence), body.texts())
        assertEquals(Triple("ja", "en", null), asked.single())
    }

    @Test fun `one text alone is sent with the recent lines, oldest first`() = runBlocking {
        backend(recent = listOf("line one", "line two")).translate(sentence, "ja", "en")
        assertEquals("line one\nline two", sent.single().context())
        assertEquals(listOf(sentence), sent.single().texts())
    }

    @Test fun `a sentence cut from a screen is sent with that screen, and comes back alone`() = runBlocking {
        assertEquals("t0", backend().translate(sentence, "ja", "en", screen))
        assertEquals(screen, sent.single().context())
        assertEquals("the screen is not a text to translate", listOf(sentence), sent.single().texts())
    }

    @Test fun `the recent lines come before the screen, and the provider is handed the screen`() = runBlocking {
        backend(recent = listOf("line one", "line two")).translate(sentence, "ja", "en", screen)
        assertEquals("line one\nline two\n$screen", sent.single().context())
        assertEquals(Triple("ja", "en", screen), asked.single())
    }

    @Test fun `a batch is sent with its own texts as the context of each`() = runBlocking {
        assertEquals(listOf("t0", "t1"), backend().translateBatch(listOf(sentence, other), "ja", "en"))
        assertEquals("$sentence\n$other", sent.single().context())
        assertEquals(listOf(sentence, other), sent.single().texts())
    }

    @Test fun `a batch's recent lines come first, and the provider is handed the batch`() = runBlocking {
        backend(recent = listOf("line one")).translateBatch(listOf(sentence, other), "ja", "en")
        assertEquals("line one\n$sentence\n$other", sent.single().context())
        assertEquals(Triple("ja", "en", "$sentence\n$other"), asked.single())
    }

    @Test fun `a batch of one text has no others to send`() = runBlocking {
        backend().translateBatch(listOf(sentence), "ja", "en")
        assertNull(sent.single().context())
        assertFalse(sent.single().containsKey("context"))
        assertEquals(Triple("ja", "en", null), asked.single())
    }
}

package com.playtranslate.translation

import com.playtranslate.translation.llm.LlmPromptTemplates
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The two online backends that write their own prompt, as
 * [ScreenTextTranslator]s: the request for one sentence carries the screen
 * text that sentence was cut from, and no other request does. What the
 * prompt around it looks like is [com.playtranslate.translation.llm.LlmPromptTemplatesTest]'s;
 * the cloud backend, which sends it as a field,
 * is [com.playtranslate.cloud.PtCloudBackendTest]'s.
 */
class ScreenTextBackendsTest {

    private val sentence = "彼は来た。"
    private val screen = "昨日のこと。彼は来た。"

    @After fun tearDown() {
        LlmPromptTemplates.resetOverrides()
    }

    /** A client that records each request body and answers [reply]. */
    private fun client(seen: MutableList<String>, reply: (String) -> String) =
        OkHttpClient.Builder().addInterceptor { chain ->
            val buffer = Buffer()
            chain.request().body?.writeTo(buffer)
            seen += buffer.readUtf8()
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(reply(seen.last()).toResponseBody("application/json".toMediaType()))
                .build()
        }.build()

    private fun openAi(seen: MutableList<String>) = OpenAiBackend(
        id = "screen-test",
        displayName = "Test",
        priority = 15,
        keyProvider = { "sk-test" },
        enabledProvider = { true },
        modelProvider = { "gpt-6-luna" },
        baseUrlProvider = { "https://api.example.com/v1" },
        usageTracker = UsageTracker(FakeSharedPreferences(), "screen-test"),
        applyOwnedByFilter = { false },
        requestExtras = { emptyMap() },
        client = client(seen) { body ->
            if (body.contains("\"response_format\"")) OPENAI_BATCH_OK else OPENAI_SINGLE_OK
        },
    )

    private fun gemini(seen: MutableList<String>) = GeminiBackend(
        id = "gemini-screen-test",
        keyProvider = { "AIza-test" },
        enabledProvider = { true },
        modelProvider = { "gemini-test" },
        usageTracker = UsageTracker(FakeSharedPreferences(), "gemini-screen-test"),
        cooldownState = CooldownState(null, "gemini-screen-test"),
        client = client(seen) { body ->
            if (body.contains("\"responseSchema\"")) GEMINI_BATCH_OK else GEMINI_SINGLE_OK
        },
    )

    /** The one contract, for either backend: [withScreen], [alone] and
     *  [batch] each make one request and return the backend's answer. */
    private fun assertCarriesItOnlyForTheOneSentence(
        seen: MutableList<String>,
        withScreen: suspend () -> String,
        alone: suspend () -> String,
        batch: suspend () -> List<String>,
    ) = runBlocking {
        assertEquals("the sentence's translation alone comes back", "こんにちは", withScreen())
        assertTrue("the request carries the screen text", seen.single().contains("昨日のこと。"))
        assertTrue("and the sentence", seen.single().contains(sentence))

        seen.clear()
        alone()
        assertFalse("the plain call carries none", seen.single().contains("昨日のこと。"))

        seen.clear()
        batch()
        assertFalse("a batch carries none", seen.single().contains("昨日のこと。"))
    }

    @Test fun `OpenAI-compatible - the request for one sentence carries its screen text`() {
        val seen = mutableListOf<String>()
        val backend = openAi(seen)
        assertCarriesItOnlyForTheOneSentence(
            seen,
            withScreen = { backend.translate(sentence, "ja", "en", screen) },
            alone = { backend.translate(sentence, "ja", "en") },
            batch = { backend.translateBatch(listOf(sentence, "別の文。"), "ja", "en") },
        )
    }

    @Test fun `Gemini - the request for one sentence carries its screen text`() {
        val seen = mutableListOf<String>()
        val backend = gemini(seen)
        assertCarriesItOnlyForTheOneSentence(
            seen,
            withScreen = { backend.translate(sentence, "ja", "en", screen) },
            alone = { backend.translate(sentence, "ja", "en") },
            batch = { backend.translateBatch(listOf(sentence, "別の文。"), "ja", "en") },
        )
    }

    private companion object {
        const val OPENAI_SINGLE_OK = """{"choices":[{"message":{"content":"こんにちは"}}]}"""
        const val OPENAI_BATCH_OK = """{"choices":[{"message":{"content":"{\"translations\":[\"あ\",\"い\"]}"}}]}"""
        const val GEMINI_SINGLE_OK = """{"candidates":[{"content":{"parts":[{"text":"こんにちは"}]}}]}"""
        const val GEMINI_BATCH_OK = """{"candidates":[{"content":{"parts":[{"text":"{\"translations\":[\"あ\",\"い\"]}"}]}}]}"""
    }
}

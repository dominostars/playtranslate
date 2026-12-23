package com.playtranslate.translation.mnn

import com.playtranslate.ask.AskPrompts
import com.playtranslate.ask.AskQuestion
import com.playtranslate.ask.AskSentence
import com.playtranslate.translation.llm.PromptStyle
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * Writes the prompts the app feeds its on-device models, for the Mac harness
 * in `scripts/mnn-host` to run a bundle on. The harness has no template of
 * its own: every block comes from [MnnTranslator.translationPrompt] and
 * [MnnTranslator.answerPrompt], the functions the app's own calls go through,
 * so a harness run is the app's prompt byte for byte.
 *
 * Skipped unless `PLAYTRANSLATE_MNN_PROMPT_DUMP_DIR` names the folder to
 * write to. Run from the repo root:
 * ```
 * PLAYTRANSLATE_MNN_PROMPT_DUMP_DIR=$HOME/playtranslate/mnn-host-work/prompts \
 *   ./gradlew :app:testDebugUnitTest --tests 'com.playtranslate.translation.mnn.MnnPromptDumpTest' --rerun
 * ```
 * (`--rerun` because Gradle does not track environment variables as inputs.)
 *
 * Written, all UTF-8:
 *  - `translate_<style>.jsonl`: one line per sentence of
 *    `app/src/androidTest/assets/p5_500_ja.json`, Japanese to English:
 *    `{"id", "source", "system", "user", "max_new_tokens"}`. `system` is the
 *    block the engine keeps between sentences, `user` the turn that carries
 *    the sentence and opens the reply.
 *  - `ask_<style>.jsonl`: the same shape for a few Ask questions, built by
 *    [AskPrompts.build] as the Ask section builds them.
 *  - `meta.json`: the stop markers [MnnTranslator.shownText] cuts at, so the
 *    harness's scripts show what the app would.
 */
class MnnPromptDumpTest {

    @Test
    fun `dump the prompts of every on-device prompt style`() {
        val dumpPath = System.getenv(DUMP_DIR_ENV)
        assumeTrue("set $DUMP_DIR_ENV to write the prompt dumps", !dumpPath.isNullOrBlank())
        val dumpDir = File(dumpPath!!).apply { mkdirs() }

        val corpus = Json.parseToJsonElement(File(CORPUS_PATH).readText(Charsets.UTF_8))
            .jsonArray.map { it.jsonPrimitive.content }
        assertEquals("the Persona 5 sample is 500 lines", 500, corpus.size)

        for ((name, style) in STYLES) {
            File(dumpDir, "translate_$name.jsonl").writeLines(
                corpus.mapIndexed { id, text ->
                    record(
                        id = id,
                        source = text,
                        prompt = MnnTranslator.translationPrompt(style, text, SOURCE, TARGET),
                        maxNewTokens = MnnTranslator.TRANSLATION_MAX_NEW_TOKENS,
                    )
                },
            )
            File(dumpDir, "ask_$name.jsonl").writeLines(
                askQuestions(corpus).mapIndexed { id, (question, sentence) ->
                    val built = AskPrompts.build(question, sentence)
                    record(
                        id = id,
                        source = "${question.title} | ${sentence.text}",
                        prompt = MnnTranslator.answerPrompt(style, built.system, built.user),
                        maxNewTokens = MnnTranslator.ANSWER_MAX_NEW_TOKENS,
                    )
                },
            )
        }
        File(dumpDir, "meta.json").writeText(
            buildJsonObject {
                put("source", SOURCE)
                put("target", TARGET)
                put("stop_markers", JsonArray(MnnTranslator.STOP_MARKERS.map(::JsonPrimitive)))
            }.toString() + "\n",
            Charsets.UTF_8,
        )
    }

    private fun record(id: Int, source: String, prompt: MnnTranslator.Prompt, maxNewTokens: Int): String =
        buildJsonObject {
            put("id", id)
            put("source", source)
            put("system", prompt.systemBlock)
            put("user", prompt.userBlock)
            put("max_new_tokens", maxNewTokens)
        }.toString()

    private fun File.writeLines(lines: List<String>) =
        writeText(lines.joinToString(separator = "\n", postfix = "\n"), Charsets.UTF_8)

    /** A few of the questions the Ask section sends: the ready-made grammar
     *  breakdown, a question a user types, and a word explained in its
     *  sentence, each on a line of the corpus. */
    private fun askQuestions(corpus: List<String>): List<Pair<AskQuestion, AskSentence>> {
        fun sentence(index: Int) = AskSentence(corpus[index], SOURCE, TARGET)
        return listOf(
            AskQuestion.Custom(AskPrompts.GRAMMAR_BREAKDOWN) to sentence(0),
            AskQuestion.Custom(AskPrompts.GRAMMAR_BREAKDOWN) to sentence(6),
            AskQuestion.Custom("What does this sentence imply about the speaker's mood?") to sentence(10),
            AskQuestion.Custom("Why is the last word written in katakana?") to sentence(5),
            AskQuestion.Word(word = "約束", reading = "やくそく", surfaces = emptyList(), title = "約束") to sentence(7),
            AskQuestion.Word(word = "遊ぶ", reading = "あそぶ", surfaces = listOf("遊べない"), title = "遊ぶ") to sentence(11),
        )
    }

    private companion object {
        const val DUMP_DIR_ENV = "PLAYTRANSLATE_MNN_PROMPT_DUMP_DIR"

        /** Relative to the `app` module, the unit tests' working directory. */
        const val CORPUS_PATH = "src/androidTest/assets/p5_500_ja.json"
        const val SOURCE = "ja"
        const val TARGET = "en"

        /** Every prompt style, under the name its dump files carry. */
        val STYLES = listOf(
            "qwen25" to PromptStyle.StandardChat,
            "qwen35" to PromptStyle.Qwen35Chat,
            "gemma4" to PromptStyle.Gemma4Chat,
            "hymt" to PromptStyle.HyMtChat,
        )
    }
}

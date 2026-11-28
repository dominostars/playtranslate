package com.playtranslate.ask

import com.playtranslate.translation.llm.LlmPromptTemplates
import com.playtranslate.translation.llm.PromptKind
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * [AskPrompts.build], the two forms a question about a sentence is put in
 * (its parts, and the two messages made of them),
 * [AskPrompts.answerLanguage], the name the messages give the answer's
 * language, and [AskQuestion.title]:
 *  - the parts are the pair's codes as the sentence holds them, the
 *    sentence, and the question's wording without the sentence: a saved
 *    question's words as written and the user's own as typed;
 *  - the answer's language is named by its English name, its own name and
 *    its code, Chinese by its script and, for Taiwan and Hong Kong, its
 *    region; a code with no name is named by the code itself;
 *  - a saved question is asked exactly as the same words typed would be:
 *    the two messages are the same;
 *  - the system message is [AskPrompts.SYSTEM] filled: `{source}` the
 *    sentence's language's English name (the translation prompts'
 *    substitution,
 *    [com.playtranslate.translation.llm.LlmPromptTemplates.fill]) and
 *    `{target}` the answer's language named in full;
 *  - every user message, a saved question's or a typed one's, ends with
 *    the line "Answer in <the answer's language>.";
 *  - a question, saved or typed, and the sentence are plain words: none is
 *    read as a template, whatever braces it contains;
 *  - a word's question ([AskQuestion.Word]) names its word in quotes with
 *    the reading and the forms it has, goes in a frame of its own (the
 *    wording, then the sentence), and its word is a value like the
 *    sentence, never a template;
 *  - the system prompt and a word's question are the user's where they
 *    edited them ([PromptKind.ASK_SYSTEM], [PromptKind.ASK_WORD]), filled
 *    as the built-in ones are, and each alone: an edit of one leaves the
 *    other, and every other message, as it was.
 *
 * The wording of SYSTEM and of the typed question's frame is a first draft,
 * so it is pinned only through its tokens, never as literal text. The
 * language's name and the last line are the form that was measured, and are
 * pinned as written. Pure JVM.
 */
class AskPromptsTest {

    @After fun tearDown() {
        LlmPromptTemplates.resetOverrides()
    }

    private val sentence = AskSentence("猫が好きです", sourceLang = "ja", targetLang = "fr")

    /** A saved question of the test's own, with every language token in
     *  its words: none of them is one there. */
    private val preset = AskPreset(
        id = "test",
        title = "Explain it",
        question = "Explain this {source} sentence in {target} ({source_code} to {target_code}).",
    )

    private val grammar = AskPreset(AskPresets.GRAMMAR_BREAKDOWN, "Grammar breakdown", AskPrompts.GRAMMAR_BREAKDOWN)

    private fun count(haystack: String, needle: String): Int = haystack.windowed(needle.length).count { it == needle }

    // ── The answer's language ───────────────────────────────────────────

    @Test fun `a language is named by its English name, its own name and its code`() {
        assertEquals("Spanish (español, es)", AskPrompts.answerLanguage("es"))
    }

    @Test fun `Chinese is named by its script, and zh alone is Simplified`() {
        assertEquals("Traditional Chinese (繁體中文, zh-Hant)", AskPrompts.answerLanguage("zh-Hant"))
        assertEquals("Simplified Chinese (简体中文, zh-Hans)", AskPrompts.answerLanguage("zh"))
        assertEquals("Simplified Chinese (简体中文, zh-Hans)", AskPrompts.answerLanguage("zh-Hans"))
    }

    @Test fun `the Taiwan and Hong Kong variants are named with their region`() {
        assertEquals("Traditional Chinese (Taiwan) (繁體中文（台灣）, zh-Hant-TW)", AskPrompts.answerLanguage("zh-Hant-TW"))
        assertEquals("Traditional Chinese (Hong Kong) (繁體中文（香港）, zh-Hant-HK)", AskPrompts.answerLanguage("zh-Hant-HK"))
    }

    @Test fun `a code with no name is named by the code itself`() {
        // A well-formed subtag that is no language, which Locale names by
        // the subtag, and the undetermined tag, which it names with nothing.
        assertEquals("xx", AskPrompts.answerLanguage("xx"))
        assertEquals("und", AskPrompts.answerLanguage("und"))
    }

    // ── The messages ────────────────────────────────────────────────────

    @Test fun `a saved question is asked exactly as the same words typed would be`() {
        for (saved in listOf(preset, grammar)) {
            val asSaved = AskPrompts.build(AskQuestion.Preset(saved), sentence)
            val asTyped = AskPrompts.build(AskQuestion.Custom(saved.question), sentence)

            assertEquals(asTyped.user, asSaved.user)
            assertEquals(asTyped.system, asSaved.system)
            assertEquals(asTyped.question, asSaved.question)
        }
    }

    @Test fun `a saved question's words are not read as a template`() {
        val user = AskPrompts.build(AskQuestion.Preset(preset), sentence).user

        assertTrue("the question as written: $user", user.contains(preset.question))
        // The sentence appears once: where the frame puts it.
        assertEquals(user, 1, count(user, "猫が好きです"))
        assertTrue(user, user.endsWith("\n\nAnswer in French (français, fr)."))
    }

    // ── The parts ───────────────────────────────────────────────────────

    @Test fun `the parts are the codes as held, the sentence, and a saved question's words as written`() {
        val traditional = sentence.copy(targetLang = "zh-Hant-TW")

        val asked = AskPrompts.build(AskQuestion.Preset(preset), traditional)

        assertEquals("ja", asked.source)
        assertEquals("the code as it is, never the language's name", "zh-Hant-TW", asked.target)
        assertEquals("猫が好きです", asked.sentence)
        assertEquals("as written, its braces too", preset.question, asked.question)
        assertFalse("the wording leaves the sentence out", asked.question.contains("猫が好きです"))
    }

    @Test fun `a typed question's wording is the words as typed, never read as a template`() {
        val typed = "What does {text} mean, in {source} or {target}?"

        val asked = AskPrompts.build(AskQuestion.Custom(typed), sentence)

        assertEquals(typed, asked.question)
        assertEquals("猫が好きです", asked.sentence)
    }

    @Test fun `the system message is SYSTEM filled and names the answer's language in full`() {
        val messages = AskPrompts.build(AskQuestion.Preset(preset), sentence)

        val expected = AskPrompts.SYSTEM
            .replace("{source_code}", "ja").replace("{target_code}", "fr")
            .replace("{source}", "Japanese").replace("{target}", "French (français, fr)")
        assertEquals(expected, messages.system)
        assertTrue(messages.system, messages.system.contains("Answer in French (français, fr)."))
        assertFalse("no token left unfilled: ${messages.system}", Regex("\\{[a-z_]+\\}").containsMatchIn(messages.system))
    }

    @Test fun `a Traditional reader's script is named in both messages, last in every user message`() {
        val traditional = sentence.copy(targetLang = "zh-Hant")
        val name = "Traditional Chinese (繁體中文, zh-Hant)"
        val line = "Answer in $name."

        for (question in listOf(AskQuestion.Preset(grammar), AskQuestion.Custom("Why is が used here?"))) {
            val messages = AskPrompts.build(question, traditional)

            // {source} is still the English name.
            assertEquals(
                AskPrompts.SYSTEM.replace("{source}", "Japanese").replace("{target}", name),
                messages.system,
            )
            assertTrue(messages.system, messages.system.contains(line))
            assertTrue("the last line, after a blank one: ${messages.user}", messages.user.endsWith("\n\n$line"))
        }
    }

    @Test fun `the system message is the same whatever is asked`() {
        assertEquals(
            AskPrompts.build(AskQuestion.Preset(preset), sentence).system,
            AskPrompts.build(AskQuestion.Custom("Why?"), sentence).system,
        )
    }

    @Test fun `the built-in grammar breakdown prompt carries the sentence`() {
        val user = AskPrompts.build(AskQuestion.Preset(grammar), sentence).user

        assertTrue(user, user.contains("猫が好きです"))
        assertFalse("its {text} was filled: $user", user.contains("{text}"))
    }

    @Test fun `a typed question's user message carries the question verbatim and the sentence`() {
        val question = "Why is が used here, and not は?"

        val user = AskPrompts.build(AskQuestion.Custom(question), sentence).user

        assertTrue(user, user.contains(question))
        assertTrue(user, user.contains("猫が好きです"))
    }

    @Test fun `a typed question naming a token is not expanded`() {
        val question = "What does {text} mean, in {source} or {target}?"

        val user = AskPrompts.build(AskQuestion.Custom(question), sentence).user

        assertTrue("the question as typed: $user", user.contains(question))
        // The sentence appears once: where the frame puts it, not again
        // inside the question.
        assertEquals(user, 1, count(user, "猫が好きです"))
    }

    @Test fun `a sentence naming a token is not expanded either`() {
        val tricky = AskSentence("a {question} b {source}", sourceLang = "ja", targetLang = "en")

        val user = AskPrompts.build(AskQuestion.Custom("Q?"), tricky).user

        assertTrue("the sentence as captured: $user", user.contains("a {question} b {source}"))
        assertEquals("the question appears once: $user", 1, count(user, "Q?"))
    }

    @Test fun `a question's title is a preset's title or the typed words`() {
        assertEquals("Explain it", AskQuestion.Preset(preset).title)
        assertEquals("Why is が used here?", AskQuestion.Custom("Why is が used here?").title)
    }

    // ── A word's question ────────────────────────────────────────────────
    //
    // Its wording is a first draft, like SYSTEM's, so it is pinned through
    // what it must carry (the word as it is named, the sentence's language)
    // and never as literal text. How the word is named is pinned as written:
    // it is what the model has to find the word in the text by.

    private val eat = AskQuestion.Word("食べる", "たべる", listOf("食べさせられた"), title = "In this sentence")

    @Test fun `a word is named in quotes, with its reading and the forms it takes in the sentence`() {
        assertEquals(
            "\"食べる\" (read たべる; it appears here as \"食べさせられた\")",
            AskPrompts.wordValue(eat),
        )
        assertEquals(
            "every form, each once",
            "\"食べる\" (it appears here as \"食べた\", \"食べない\")",
            AskPrompts.wordValue(AskQuestion.Word("食べる", null, listOf("食べた", "食べない", "食べた"), "t")),
        )
    }

    @Test fun `a reading or a form that is the word itself says nothing and is left out`() {
        assertEquals("\"ねこ\"", AskPrompts.wordValue(AskQuestion.Word("ねこ", "ねこ", listOf("ねこ"), "t")))
        assertEquals("\"cat\"", AskPrompts.wordValue(AskQuestion.Word("cat", null, emptyList(), "t")))
        assertEquals(
            "a blank reading and a blank form are none",
            "\"cat\"",
            AskPrompts.wordValue(AskQuestion.Word("cat", " ", listOf(""), "t")),
        )
    }

    @Test fun `a word question's wording names the word and the language, and leaves the sentence out`() {
        val asked = AskPrompts.build(eat, sentence)

        assertTrue(asked.question, asked.question.contains(AskPrompts.wordValue(eat)))
        assertTrue("the sentence's language by its English name: ${asked.question}", asked.question.contains("Japanese"))
        assertFalse("no token is left unfilled: ${asked.question}", asked.question.contains("{"))
        assertFalse("the wording leaves the sentence out", asked.question.contains("猫が好きです"))
        assertEquals("ja", asked.source)
        assertEquals("fr", asked.target)
        assertEquals("猫が好きです", asked.sentence)
    }

    @Test fun `a word question's user message is its wording, the sentence, then the answer's language`() {
        val asked = AskPrompts.build(eat, sentence)

        assertEquals("${asked.question}\n\n猫が好きです\n\nAnswer in French (français, fr).", asked.user)
        assertEquals(
            "the system message is the one every question has",
            AskPrompts.build(AskQuestion.Custom("Q?"), sentence).system,
            asked.system,
        )
    }

    @Test fun `a word that reads like a token is not expanded`() {
        val tricky = AskQuestion.Word("{text}", "{source}", listOf("{question}"), "t")

        val asked = AskPrompts.build(tricky, sentence)

        assertTrue(asked.question, asked.question.contains("\"{text}\" (read {source}; it appears here as \"{question}\")"))
        // The sentence appears once: where the frame puts it, not again
        // where the word said {text}.
        assertEquals(asked.user, 1, count(asked.user, "猫が好きです"))
    }

    @Test fun `a word question's title is the one it was given`() {
        assertEquals("In this sentence", eat.title)
    }

    // ── The user's own prompts ───────────────────────────────────────────

    @Test fun `an edited system prompt is the system message, filled as the built-in one is`() {
        val default = AskPrompts.build(AskQuestion.Preset(preset), sentence)
        LlmPromptTemplates.overrideProvider = { kind ->
            if (kind == PromptKind.ASK_SYSTEM) "Tutor for {source} ({source_code}). Reply in {target}." else null
        }

        val built = AskPrompts.build(AskQuestion.Preset(preset), sentence)

        assertEquals("Tutor for Japanese (ja). Reply in French (français, fr).", built.system)
        assertEquals("the question is asked as it was", default.user, built.user)
        // Every kind of question carries it.
        assertEquals(built.system, AskPrompts.build(AskQuestion.Custom("Q?"), sentence).system)
        assertEquals(built.system, AskPrompts.build(eat, sentence).system)
    }

    @Test fun `an edited word prompt is a word question's wording, with the word named as ever`() {
        val default = AskPrompts.build(eat, sentence)
        LlmPromptTemplates.overrideProvider = { kind ->
            if (kind == PromptKind.ASK_WORD) "In this {source} line, what does {word} do?" else null
        }

        val built = AskPrompts.build(eat, sentence)

        val wording = "In this Japanese line, what does ${AskPrompts.wordValue(eat)} do?"
        assertEquals(wording, built.question)
        assertEquals("$wording\n\n猫が好きです\n\nAnswer in French (français, fr).", built.user)
        assertEquals("the system message is the built-in one still", default.system, built.system)
        // A saved question and a typed one are no word's question.
        assertFalse(AskPrompts.build(AskQuestion.Preset(preset), sentence).user.contains("what does"))
        assertFalse(AskPrompts.build(AskQuestion.Custom("Q?"), sentence).user.contains("what does"))
    }
}

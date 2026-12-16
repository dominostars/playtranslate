package com.playtranslate.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.Prefs
import com.playtranslate.ask.AskQuestion
import com.playtranslate.ask.AskState
import com.playtranslate.ask.CarriedAnswer
import com.playtranslate.ask.Explanation
import com.playtranslate.language.SourceLangId
import com.playtranslate.model.PendingTranslation
import com.playtranslate.model.TextSegments
import com.playtranslate.model.TranslationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Pins [TranslationResultViewModel.sentenceContext], the sentence context
 * an embedded word surface hands its Anki card: every field reads the VM
 * first and the fallback second (an Idle VM yields the fallback whole; a
 * Ready result's text wins field by field), a Ready result's BLANK
 * translation is the truth (an edit's re-translate in flight must not pair
 * the fallback's translation with a re-edited original), and the pending
 * rides the VM result only. The fallback's explanations ride only while
 * the sentence is the fallback's own.
 */
@RunWith(RobolectricTestRunner::class)
class TranslationResultViewModelSentenceContextTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val fallback = SentenceContext(
        original = "猫が食べる。",
        translation = "The cat eats.",
        wordResults = mapOf("猫" to Triple("ねこ", "cat", 5)),
    )

    private fun result(text: String, translation: String, pending: PendingTranslation? = null) =
        TranslationResult(
            originalText = text, segments = TextSegments.ofText(text), translatedText = translation,
            timestamp = "", pendingTranslation = pending, langContext = Prefs(ctx).langContext(),
        )

    @Test
    fun `an idle VM yields the fallback whole, with no pending`() {
        val vm = TranslationResultViewModel()
        val c = vm.sentenceContext(fallback)
        assertEquals(fallback.original, c.original)
        assertEquals(fallback.translation, c.translation)
        assertSame(fallback.wordResults, c.wordResults)
        assertNull(c.surfaceForms)
        assertNull(c.pending)
        assertNull(vm.sentenceContext(null).original)
    }

    @Test
    fun `a Ready result's text wins and its pending rides`() {
        val vm = TranslationResultViewModel()
        val pending = PendingTranslation(listOf("犬が走る。"), SourceLangId.JA, "en")
        vm.displayResult(result("犬が走る。", "", pending), ctx)
        val c = vm.sentenceContext(fallback)
        assertEquals("犬が走る。", c.original)
        assertEquals("a blank Ready translation is the truth", "", c.translation)
        assertSame(pending, c.pending)
        // Word maps come from a settled lookup or the fallback, never mixed
        // with the fallback's text.
        assertSame(fallback.wordResults, c.wordResults)
    }

    private val neko = CardTarget("猫", "猫", "ねこ")
    private val eating = Explanation("The one doing the eating.", "Test LLM")
    private val explained = fallback.copy(explanations = mapOf(neko to eating))

    // Mutations: drop the fallback's answers once a result is Ready; keep
    // them beside any text.
    @Test
    fun `the fallback's explanations ride while the sentence is the fallback's`() {
        val vm = TranslationResultViewModel()
        assertEquals("before a result", explained.explanations, vm.sentenceContext(explained).explanations)
        assertEquals(emptyMap<CardTarget, Explanation>(), vm.sentenceContext(null).explanations)

        vm.displayResult(result("猫が食べる。", "The cat eats."), ctx)
        assertEquals("the same sentence, settled", explained.explanations, vm.sentenceContext(explained).explanations)
    }

    // Mutation: an edit of the sentence keeps the answers about the old one.
    @Test
    fun `an edit of the sentence leaves the context with none of the fallback's explanations`() {
        val vm = TranslationResultViewModel()
        vm.displayResult(result("猫が食べる。", "The cat eats."), ctx)
        vm.updateOriginalText("犬が食べる。", ctx)

        val c = vm.sentenceContext(explained)
        assertEquals("犬が食べる。", c.original)
        assertEquals(emptyMap<CardTarget, Explanation>(), c.explanations)
    }

    // ── The Ask section's answer ────────────────────────────────────────

    private fun about(text: String) = askSentence(text, Prefs(ctx).langContext())
    private val marks = AskState.Answered(AskQuestion.Custom("Why が?"), "It marks the subject.", "Test LLM")
    private val earlier = CarriedAnswer(
        AskState.Answered(AskQuestion.Custom("Who eats?"), "The cat.", "Test LLM"), shelved = true,
    )
    private val askedBefore = fallback.copy(asked = earlier)

    // Nothing is on show on the page yet (the lookup page before its
    // Sentence tab was ever opened). Mutation: the opener's answer is
    // dropped until the model has a sentence of its own.
    @Test
    fun `with no sentence on show the fallback's Ask answer stands in, as its sentence does`() {
        val vm = TranslationResultViewModel()
        assertEquals(earlier, vm.sentenceContext(askedBefore).asked)
        assertNull(vm.sentenceContext(fallback).asked)
        assertNull(vm.sentenceContext(null).asked)
    }

    // Mutations: the context never carries the model's answer; it carries
    // it on show where the user had put it out of sight.
    @Test
    fun `with a sentence on show the Ask answer is the model's own, shelved or on show as it stands`() {
        val vm = TranslationResultViewModel()
        vm.displayResult(result("猫が食べる。", "The cat eats."), ctx)
        vm.ask.restore(about("猫が食べる。"), marks)
        assertEquals(CarriedAnswer(marks, shelved = false), vm.sentenceContext(fallback).asked)

        vm.ask.shelve(true)
        assertEquals(CarriedAnswer(marks, shelved = true), vm.sentenceContext(fallback).asked)
    }

    // The answer was put away on the page, or its question is still out.
    // Mutation: the opener's answer comes back in its place.
    @Test
    fun `with a sentence on show and no answer in hand the fallback's is not brought back`() {
        val vm = TranslationResultViewModel()
        vm.displayResult(result("猫が食べる。", "The cat eats."), ctx)
        vm.ask.bind(about("猫が食べる。"))
        assertNull("nothing asked here", vm.sentenceContext(askedBefore).asked)

        vm.ask.restore(about("猫が食べる。"), marks)
        vm.ask.close()
        assertNull("put away here", vm.sentenceContext(askedBefore).asked)
    }

    // A question can be asked and answered over a text whose translation
    // has not landed. Mutation: the model's answer counts only once it has
    // a result, so one that finished over the placeholder is left behind.
    @Test
    fun `an answer over a sentence still being translated is carried`() {
        val vm = TranslationResultViewModel()
        vm.showTranslatingPlaceholder("猫が食べる。", TextSegments.ofText("猫が食べる。"), ctx)
        vm.ask.restore(about("猫が食べる。"), marks)

        assertEquals(CarriedAnswer(marks, shelved = false), vm.sentenceContext(fallback).asked)
    }

    // An edit of the sentence is on show, still being translated, so the
    // context's text is still the opener's. Mutation: an answer about the
    // edited text rides beside the old one.
    @Test
    fun `an answer about another text than the context's is not carried`() {
        val vm = TranslationResultViewModel()
        vm.showTranslatingPlaceholder("犬が食べる。", TextSegments.ofText("犬が食べる。"), ctx)
        vm.ask.restore(about("犬が食べる。"), marks)

        val c = vm.sentenceContext(askedBefore)
        assertEquals("the context is still of the opener's sentence", "猫が食べる。", c.original)
        assertNull(c.asked)
    }

    // The detail screen's word tab, through the functions its card is
    // made by, in the order the screen calls them: the launch extras as a
    // context ([TranslationResultActivity.launchSentenceContext]), this
    // model over it (the activity's context), the page's own sentence
    // ([WordDetailBinder.pageSentence]) and the review's arguments
    // ([WordDetailBinder.wordAnkiArgs]). The page is the one the activity
    // mounts: opened with the word's key and no sentence of its own.
    // Mutation: any of the four hands the review a note that is not about
    // the sentence it hands it.
    @Test
    fun `the detail screen's word card starts with the launch answer until the sentence is edited under it`() {
        val vm = TranslationResultViewModel()
        val launch = android.content.Intent().apply {
            putExtra(TranslationResultActivity.EXTRA_SENTENCE_TEXT, "猫が食べる。")
            putExtra(TranslationResultActivity.EXTRA_DRAG_WORD, "猫")
            putExtra(TranslationResultActivity.EXTRA_DRAG_LOOKUP_FORM, "猫")
            putExtra(TranslationResultActivity.EXTRA_DRAG_LOOKUP_READING, "ねこ")
            // As the lens writes it ([putExplanation]).
            putExtras(android.os.Bundle().apply { putExplanation(TranslationResultActivity.EXTRA_DRAG_EXPLANATION, eating) })
        }
        val page = WordDetailBottomSheet.argsFrom(
            WordDetailBottomSheet.newInstance(
                word = "猫", reading = "ねこ", embedded = true, lookupForm = "猫", lookupReading = "ねこ",
            ).requireArguments(),
        )!!
        fun review(): WordDetailBinder.WordAnkiArgs {
            val activitys = vm.sentenceContext(TranslationResultActivity.launchSentenceContext(launch, null, null))
            return WordDetailBinder.wordAnkiArgs(
                WordDetailBinder.pageSentence(activitys, page), page.target, word = "猫", reading = "ねこ",
                pos = "noun", definition = "cat", screenshotPath = null, freqScore = 5, isCommon = true,
                sourceLangId = SourceLangId.JA,
            )
        }

        assertEquals("before the result has settled", "The one doing the eating.", review().notes)
        vm.displayResult(result("猫が食べる。", "The cat eats."), ctx)
        assertEquals("The one doing the eating.", review().notes)
        assertEquals("猫が食べる。", review().sentenceOriginal)

        vm.updateOriginalText("犬が食べる。", ctx)
        assertEquals("the card is on the edited sentence", "犬が食べる。", review().sentenceOriginal)
        assertEquals("the answer was about the sentence before the edit", "", review().notes)
    }

    @Test
    fun `a landed translation replaces the fallback's`() {
        val vm = TranslationResultViewModel()
        vm.displayResult(result("猫が食べる。", "The cat is eating."), ctx)
        assertEquals("The cat is eating.", vm.sentenceContext(fallback).translation)
        assertNull(vm.sentenceContext(fallback).pending)
    }

    // ── The screen text a sentence was cut from ──────────────────────────
    //
    // Like the pending, it is only meaningful beside its own sentence: a
    // result's own once there is a result, the fallback's until then.

    private val cut = fallback.copy(screenText = "昨日のこと。猫が食べる。")

    @Test
    fun `until there is a result the fallback's screen text rides with its sentence`() {
        val vm = TranslationResultViewModel()
        assertEquals("昨日のこと。猫が食べる。", vm.sentenceContext(cut).screenText)
        assertNull(vm.sentenceContext(fallback).screenText)
    }

    @Test
    fun `a Ready result's own screen text rides, never the fallback's`() {
        val vm = TranslationResultViewModel()
        // Another sentence, with none of its own: the fallback's belongs to
        // the fallback's sentence and must not cross over.
        vm.displayResult(result("犬が走る。", "The dog runs."), ctx)
        assertNull(vm.sentenceContext(cut).screenText)

        vm.displayResult(result("犬が走る。", "The dog runs.").copy(screenText = "犬が走る。速い。"), ctx)
        assertEquals("犬が走る。速い。", vm.sentenceContext(cut).screenText)
    }

    @Test
    fun `an edit of the sentence leaves the context with no screen text`() {
        val vm = TranslationResultViewModel()
        vm.displayResult(
            result(cut.original!!, "The cat eats.").copy(screenText = cut.screenText), ctx,
        )
        assertEquals(cut.screenText, vm.sentenceContext(cut).screenText)

        vm.updateOriginalText("猫が食べた。", ctx)

        assertNull(vm.sentenceContext(cut).screenText)
    }
}

package com.playtranslate.ask

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.Prefs
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * [AskPresets], the one source of the ready-made questions and their order,
 * and the two prefs behind the Ask section:
 *  - [AskPresets.order]: the presets named in the recency first, in its
 *    order, then the rest in declared order; an id naming no preset is
 *    skipped and a repeated id counts once;
 *  - [AskPresets.markAsked]: the asked preset leads, the others keep their
 *    order, nothing is duplicated;
 *  - [Prefs.askPresetRecency] and [Prefs.hideAskSection]: their defaults
 *    and round trips;
 *  - [AskPresets.ordered]: the built-in Grammar breakdown is offered;
 *  - the user's own: [AskPresets.save] adds a question after the built-in
 *    one and changes one in place, [AskPresets.delete] removes one with its
 *    place in the recency, and each is found by its id;
 *  - a built-in question keeps following the app wherever the user left it
 *    alone (only a changed field is stored, and saved back to how it comes
 *    nothing is), and deleted it stays deleted;
 *  - a change is told to the listeners, and a question created for an
 *    asker is taken once, by that asker's request.
 *
 * Robolectric for Prefs and the preset's title resource.
 */
@RunWith(RobolectricTestRunner::class)
class AskPresetsTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    private val a = AskPreset("a", "A", "a?")
    private val b = AskPreset("b", "B", "b?")
    private val c = AskPreset("c", "C", "c?")
    private val d = AskPreset("d", "D", "d?")
    private val declared = listOf(a, b, c, d)

    private fun sp() = ctx.getSharedPreferences("playtranslate_prefs", Context.MODE_PRIVATE)

    @Before fun clearPrefs() {
        sp().edit().clear().commit()
        AskPresets.resetForTest()
    }

    @After fun tearDown() {
        sp().edit().clear().commit()
        AskPresets.resetForTest()
    }

    // ── order ────────────────────────────────────────────────────────────

    @Test fun `order puts the recently asked first in recency order, then the rest in declared order`() {
        assertEquals(listOf(c, a, b, d), AskPresets.order(declared, listOf("c", "a")))
        assertEquals(listOf(d, c, b, a), AskPresets.order(declared, listOf("d", "c", "b", "a")))
    }

    @Test fun `order skips an id that names no preset`() {
        assertEquals(listOf(b, a, c, d), AskPresets.order(declared, listOf("gone", "b", "also-gone")))
    }

    @Test fun `order counts a repeated id once`() {
        assertEquals(listOf(b, a, c, d), AskPresets.order(declared, listOf("b", "b", "a", "b")))
    }

    @Test fun `an empty recency is the declared order`() {
        assertEquals(declared, AskPresets.order(declared, emptyList()))
    }

    // ── markAsked ────────────────────────────────────────────────────────

    @Test fun `markAsked puts the preset first, keeps the others' order and never duplicates`() {
        val prefs = Prefs(ctx)
        prefs.askPresetRecency = listOf("b", "c", "d")

        AskPresets.markAsked(prefs, a)
        assertEquals("a new preset leads", listOf("a", "b", "c", "d"), prefs.askPresetRecency)

        AskPresets.markAsked(prefs, c)
        assertEquals("an asked one moves up, once", listOf("c", "a", "b", "d"), prefs.askPresetRecency)

        AskPresets.markAsked(prefs, c)
        assertEquals("asking the leader again changes nothing", listOf("c", "a", "b", "d"), prefs.askPresetRecency)
    }

    @Test fun `asking A, B, A gives A then B`() {
        val prefs = Prefs(ctx)

        AskPresets.markAsked(prefs, a)
        AskPresets.markAsked(prefs, b)
        AskPresets.markAsked(prefs, a)

        assertEquals(listOf("a", "b"), prefs.askPresetRecency)
        // And a fresh Prefs reads the same order back from storage.
        assertEquals(listOf("a", "b"), Prefs(ctx).askPresetRecency)
    }

    // ── the prefs ────────────────────────────────────────────────────────

    @Test fun `askPresetRecency is empty by default and round-trips a list`() {
        assertEquals(emptyList<String>(), Prefs(ctx).askPresetRecency)

        Prefs(ctx).askPresetRecency = listOf(AskPresets.GRAMMAR_BREAKDOWN, "b", "a")

        assertEquals(listOf(AskPresets.GRAMMAR_BREAKDOWN, "b", "a"), Prefs(ctx).askPresetRecency)
    }

    @Test fun `hideAskSection is false by default and round-trips`() {
        assertFalse("the Ask section starts shown", Prefs(ctx).hideAskSection)

        Prefs(ctx).hideAskSection = true
        assertTrue(Prefs(ctx).hideAskSection)

        Prefs(ctx).hideAskSection = false
        assertFalse(Prefs(ctx).hideAskSection)
    }

    // ── ordered ──────────────────────────────────────────────────────────

    @Test fun `ordered offers the built-in Grammar breakdown`() {
        val grammar = AskPresets.ordered(ctx, Prefs(ctx)).singleOrNull { it.id == AskPresets.GRAMMAR_BREAKDOWN }

        requireNotNull(grammar) { "Grammar breakdown missing from AskPresets.ordered" }
        assertTrue("a title to show", grammar.title.isNotBlank())
        assertTrue("a wording to ask", grammar.question.isNotBlank())
        assertFalse("the wording leaves the sentence out: ${grammar.question}", grammar.question.contains("{text}"))
    }

    // ── The user's own questions ─────────────────────────────────────────

    private fun grammar(prefs: Prefs) = AskPresets.find(ctx, prefs, AskPresets.GRAMMAR_BREAKDOWN)

    @Test fun `a saved question joins the list after the built-in one, and is found by its id`() {
        val prefs = Prefs(ctx)

        val polite = AskPresets.save(ctx, prefs, id = null, title = "Politeness", question = "How polite is it?")
        val nuance = AskPresets.save(ctx, prefs, id = null, title = "Nuance", question = "What is implied?")

        assertEquals(
            listOf(AskPresets.GRAMMAR_BREAKDOWN, polite.id, nuance.id),
            AskPresets.ordered(ctx, prefs).map { it.id },
        )
        assertEquals(AskPreset(polite.id, "Politeness", "How polite is it?"), AskPresets.find(ctx, prefs, polite.id))
        assertFalse("an id the recency list can hold", polite.id.contains(","))
        // And a fresh Prefs reads the same list back from storage.
        assertEquals(listOf("Politeness", "Nuance"), AskPresets.ordered(ctx, Prefs(ctx)).drop(1).map { it.title })
    }

    @Test fun `a question asked leads, then the built-in one, then the rest as written`() {
        val prefs = Prefs(ctx)
        val polite = AskPresets.save(ctx, prefs, null, "Politeness", "How polite is it?")
        val nuance = AskPresets.save(ctx, prefs, null, "Nuance", "What is implied?")

        AskPresets.markAsked(prefs, nuance)

        assertEquals(
            listOf(nuance.id, AskPresets.GRAMMAR_BREAKDOWN, polite.id),
            AskPresets.ordered(ctx, prefs).map { it.id },
        )
    }

    @Test fun `saving a question again changes it in place`() {
        val prefs = Prefs(ctx)
        val polite = AskPresets.save(ctx, prefs, null, "Politeness", "How polite is it?")
        val nuance = AskPresets.save(ctx, prefs, null, "Nuance", "What is implied?")

        val changed = AskPresets.save(ctx, prefs, polite.id, "Register", "Which register is it in?")

        assertEquals("the same question", polite.id, changed.id)
        assertEquals(
            listOf(AskPresets.GRAMMAR_BREAKDOWN, polite.id, nuance.id),
            AskPresets.ordered(ctx, prefs).map { it.id },
        )
        assertEquals(AskPreset(polite.id, "Register", "Which register is it in?"), AskPresets.find(ctx, prefs, polite.id))
    }

    @Test fun `a deleted question goes, from the list and from the recency`() {
        val prefs = Prefs(ctx)
        val polite = AskPresets.save(ctx, prefs, null, "Politeness", "How polite is it?")
        val nuance = AskPresets.save(ctx, prefs, null, "Nuance", "What is implied?")
        AskPresets.markAsked(prefs, polite)
        AskPresets.markAsked(prefs, nuance)

        AskPresets.delete(ctx, prefs, polite.id)

        assertNull(AskPresets.find(ctx, prefs, polite.id))
        assertEquals(listOf(nuance.id, AskPresets.GRAMMAR_BREAKDOWN), AskPresets.ordered(ctx, prefs).map { it.id })
        assertEquals(listOf(nuance.id), prefs.askPresetRecency)
    }

    // ── A built-in question ──────────────────────────────────────────────

    @Test fun `only what the user changed of a built-in question is stored`() {
        val prefs = Prefs(ctx)
        val asItComes = requireNotNull(grammar(prefs))

        AskPresets.save(ctx, prefs, asItComes.id, "Grammar", asItComes.question)

        assertEquals(AskPreset(asItComes.id, "Grammar", asItComes.question), grammar(prefs))
        val stored = requireNotNull(prefs.askPresets)
        assertTrue("the title they wrote: $stored", stored.contains("Grammar"))
        assertFalse(
            "the wording still follows the app: $stored",
            stored.contains(AskPrompts.GRAMMAR_BREAKDOWN.take(24)),
        )
        assertEquals("still first in the list", asItComes.id, AskPresets.ordered(ctx, prefs).first().id)
    }

    @Test fun `a built-in question saved as it comes, or changed back, stores nothing`() {
        val prefs = Prefs(ctx)
        val asItComes = requireNotNull(grammar(prefs))

        AskPresets.save(ctx, prefs, asItComes.id, asItComes.title, asItComes.question)
        assertNull("saved unchanged", prefs.askPresets)

        AskPresets.save(ctx, prefs, asItComes.id, "Grammar", "Explain the grammar.")
        AskPresets.save(ctx, prefs, asItComes.id, asItComes.title, asItComes.question)
        assertNull("changed back", prefs.askPresets)
        assertEquals(asItComes, grammar(prefs))
    }

    @Test fun `a deleted built-in question stays gone`() {
        val prefs = Prefs(ctx)
        AskPresets.markAsked(prefs, requireNotNull(grammar(prefs)))

        AskPresets.delete(ctx, prefs, AskPresets.GRAMMAR_BREAKDOWN)

        assertNull(grammar(prefs))
        assertTrue(AskPresets.ordered(ctx, prefs).isEmpty())
        assertTrue(prefs.askPresetRecency.isEmpty())
        // A question of the user's own afterwards is the whole list.
        val own = AskPresets.save(ctx, Prefs(ctx), null, "Nuance", "What is implied?")
        assertEquals(listOf(own.id), AskPresets.ordered(ctx, Prefs(ctx)).map { it.id })
    }

    @Test fun `a stored value that cannot be read is the questions as they come`() {
        val prefs = Prefs(ctx)
        prefs.askPresets = "{not json"

        assertEquals(listOf(AskPresets.GRAMMAR_BREAKDOWN), AskPresets.ordered(ctx, prefs).map { it.id })
    }

    // ── What a change tells ──────────────────────────────────────────────

    @Test fun `a save and a delete are told to the listeners, until they are removed`() {
        val prefs = Prefs(ctx)
        var told = 0
        val listener = AskPresets.Listener { told++ }
        AskPresets.addListener(listener)

        val own = AskPresets.save(ctx, prefs, null, "Nuance", "What is implied?")
        assertEquals(1, told)
        AskPresets.delete(ctx, prefs, own.id)
        assertEquals(2, told)
        AskPresets.delete(ctx, prefs, "no-such-question")
        assertEquals("nothing went, nothing is told", 2, told)
        AskPresets.markAsked(prefs, a)
        assertEquals("the order is no change of the list", 2, told)

        AskPresets.removeListener(listener)
        AskPresets.save(ctx, prefs, null, "Register", "Which register?")
        assertEquals(2, told)
    }

    @Test fun `a question created for an asker is there at its listener's call, and taken once by its request`() {
        val prefs = Prefs(ctx)
        var takenAtCall: AskPreset? = null
        AskPresets.addListener { takenAtCall = AskPresets.takeCreated("mine") }

        val created = AskPresets.save(ctx, prefs, null, "Nuance", "What is implied?", createRequest = "mine")

        assertEquals(created, takenAtCall)
        assertNull("taken once", AskPresets.takeCreated("mine"))
    }

    @Test fun `a created question waits for its own asker, and one saved for nobody is nobody's`() {
        val prefs = Prefs(ctx)

        AskPresets.save(ctx, prefs, null, "Register", "Which register?")
        assertNull("saved from Settings: no asker", AskPresets.takeCreated("mine"))

        val created = AskPresets.save(ctx, prefs, null, "Nuance", "What is implied?", createRequest = "mine")
        assertNull("another asker's request", AskPresets.takeCreated("theirs"))
        assertEquals("kept for a surface rebuilt meanwhile", created, AskPresets.takeCreated("mine"))

        // An edit creates nothing, whatever request rides along.
        AskPresets.save(ctx, prefs, created.id, "Nuance", "What does it imply?", createRequest = "again")
        assertNull(AskPresets.takeCreated("again"))
    }
}

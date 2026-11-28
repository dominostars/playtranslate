package com.playtranslate.ask

import android.content.Context
import androidx.annotation.VisibleForTesting
import com.playtranslate.Prefs
import com.playtranslate.PtJson
import com.playtranslate.R
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

/**
 * One saved question the Ask section offers about a sentence: a chip to
 * tap, and the question it asks. The app's own (Grammar breakdown) or one
 * the user wrote.
 */
data class AskPreset(
    /** Stable identity. The recency order ([AskPresets]) and the store are
     *  keyed by it; never shown. */
    val id: String,
    /** The chip's text, and the title over the answer. */
    val title: String,
    /** The question's wording, in plain words and without the sentence in
     *  it: never read as a template, like a question the user types.
     *  [AskPrompts.build] puts the sentence after it for a model that is
     *  put a prompt, and a service that takes a question's parts is sent
     *  the wording alone. */
    val question: String,
)

/**
 * What the saved-question editor is opened for: [presetId]'s question, or a
 * new one when it is null. [createRequest] names the asker of a new one, a
 * surface that will ask it once it is saved ([AskPresets.takeCreated]);
 * null from Settings, where nothing is asked.
 */
data class AskPresetEdit(val presetId: String? = null, val createRequest: String? = null)

/**
 * The ONE source of the saved questions and of their order. Everything that
 * shows them (the Ask card's chips, the collapsed header's pill, the
 * Settings list) asks [ordered], and everything that changes them (the
 * editor) goes through [save] and [delete].
 *
 * The list is the app's built-in questions, then the user's own in the
 * order they were written. What the user did to it is one JSON value in
 * [Prefs.askPresets]: their own questions whole, and for a built-in one
 * only what they changed. A built-in field left as it came is stored as
 * null, so its title keeps following the app's language and its wording
 * any later rewrite; a built-in they deleted stays deleted, and one a later
 * release adds appears.
 *
 * Order: most recently asked first ([Prefs.askPresetRecency], ids), then
 * every question never asked, in the list's order.
 *
 * Read and written on the main thread, by the surfaces that show it.
 */
object AskPresets {

    const val GRAMMAR_BREAKDOWN = "grammar_breakdown"

    /** Told of every change to the list: a question saved or deleted. */
    fun interface Listener {
        fun onPresetsChanged()
    }

    private val listeners = CopyOnWriteArrayList<Listener>()

    /** The question last created for an asker ([AskPresetEdit.createRequest])
     *  and not yet taken. In memory only: a question is asked by the surface
     *  that is up when it is saved, or by the one rebuilt in its place. */
    private var created: Pair<String, AskPreset>? = null

    /** Every saved question, most recently asked first. */
    fun ordered(ctx: Context, prefs: Prefs): List<AskPreset> =
        order(all(ctx, prefs), prefs.askPresetRecency)

    /** The saved question [id] names, or null when there is none (any
     *  more). */
    fun find(ctx: Context, prefs: Prefs, id: String): AskPreset? =
        all(ctx, prefs).firstOrNull { it.id == id }

    /** [all] with the ones named in [recency] first, in its order. An id
     *  that names no preset (one that has since gone) is skipped. */
    internal fun order(all: List<AskPreset>, recency: List<String>): List<AskPreset> {
        val byId = all.associateBy { it.id }
        val recent = recency.mapNotNull { byId[it] }.distinct()
        return recent + all.filter { it !in recent }
    }

    /** [preset] was just asked: it leads the order from now on. */
    fun markAsked(prefs: Prefs, preset: AskPreset) {
        prefs.askPresetRecency = listOf(preset.id) + prefs.askPresetRecency.filter { it != preset.id }
    }

    /**
     * Keep [title] and [question] as the saved question [id], or as a new
     * one when [id] is null or names none. Returns it as it now reads.
     *
     * Of a built-in question only what differs from how it comes is kept,
     * so saving it unchanged, or changed back, leaves it following the app.
     * A new one made for an asker ([createRequest]) waits for it in
     * [takeCreated].
     */
    fun save(
        ctx: Context,
        prefs: Prefs,
        id: String?,
        title: String,
        question: String,
        createRequest: String? = null,
    ): AskPreset {
        val stored = read(prefs)
        val builtIn = builtIn(ctx).firstOrNull { it.id == id }
        val saved: AskPreset
        val next = when {
            builtIn != null -> {
                saved = AskPreset(builtIn.id, title, question)
                val edit = BuiltInEdit(
                    title = title.takeIf { it != builtIn.title },
                    question = question.takeIf { it != builtIn.question },
                )
                stored.copy(builtIn = (stored.builtIn - builtIn.id).plusUnlessDefault(builtIn.id, edit))
            }
            stored.custom.any { it.id == id } -> {
                saved = AskPreset(id!!, title, question)
                stored.copy(custom = stored.custom.map { if (it.id == id) saved.toStored() else it })
            }
            else -> {
                // A random id holds no comma, which the recency list is
                // joined by.
                saved = AskPreset(UUID.randomUUID().toString(), title, question)
                if (createRequest != null) created = createRequest to saved
                stored.copy(custom = stored.custom + saved.toStored())
            }
        }
        write(prefs, next)
        return saved
    }

    /** The saved question [id] goes, a built-in one for good. A no-op for
     *  an id that names none. */
    fun delete(ctx: Context, prefs: Prefs, id: String) {
        val stored = read(prefs)
        val next = when {
            builtIn(ctx).any { it.id == id } ->
                stored.copy(builtIn = stored.builtIn + (id to BuiltInEdit(deleted = true)))
            stored.custom.any { it.id == id } ->
                stored.copy(custom = stored.custom.filter { it.id != id })
            else -> return
        }
        prefs.askPresetRecency = prefs.askPresetRecency.filter { it != id }
        write(prefs, next)
    }

    /** The question created for the asker [request] names, once: the asker
     *  that takes it asks it. Null when none was, or it was taken. */
    fun takeCreated(request: String): AskPreset? {
        val (asker, preset) = created ?: return null
        if (asker != request) return null
        created = null
        return preset
    }

    fun addListener(listener: Listener) {
        listeners.addIfAbsent(listener)
    }

    fun removeListener(listener: Listener) {
        listeners.remove(listener)
    }

    /** Forget the listeners and any question waiting for its asker: a
     *  test's clean start (the object outlives a test's views). */
    @VisibleForTesting
    fun resetForTest() {
        listeners.clear()
        created = null
    }

    // ── The list ─────────────────────────────────────────────────────────

    /** Every saved question in the list's own order: the built-in ones as
     *  the user left them, then the user's own. */
    private fun all(ctx: Context, prefs: Prefs): List<AskPreset> {
        val stored = read(prefs)
        val builtIns = builtIn(ctx).mapNotNull { preset ->
            val edit = stored.builtIn[preset.id] ?: return@mapNotNull preset
            if (edit.deleted) return@mapNotNull null
            preset.copy(title = edit.title ?: preset.title, question = edit.question ?: preset.question)
        }
        return builtIns + stored.custom.map { AskPreset(it.id, it.title, it.question) }
    }

    /** The app's own questions, as they come. */
    private fun builtIn(ctx: Context): List<AskPreset> = listOf(
        AskPreset(
            GRAMMAR_BREAKDOWN,
            ctx.getString(R.string.ask_preset_grammar_breakdown),
            AskPrompts.GRAMMAR_BREAKDOWN,
        ),
    )

    // ── The store ────────────────────────────────────────────────────────

    @Serializable
    private data class Stored(
        /** The user's own questions, in the order they were written. */
        val custom: List<StoredPreset> = emptyList(),
        /** What the user changed of a built-in question, by its id. One
         *  left as it came has no entry. */
        val builtIn: Map<String, BuiltInEdit> = emptyMap(),
    )

    @Serializable
    private data class StoredPreset(val id: String, val title: String, val question: String)

    /** A built-in question's changes: a field of its own where the user
     *  wrote one, null where it follows the app; or that it was deleted. */
    @Serializable
    private data class BuiltInEdit(
        val title: String? = null,
        val question: String? = null,
        val deleted: Boolean = false,
    )

    private fun AskPreset.toStored() = StoredPreset(id, title, question)

    /** This map with [edit] under [id], unless [edit] changes nothing. */
    private fun Map<String, BuiltInEdit>.plusUnlessDefault(id: String, edit: BuiltInEdit) =
        if (edit == BuiltInEdit()) this else this + (id to edit)

    /** What is stored; nothing for a value that cannot be read (the
     *  built-in questions as they come, as with nothing stored). */
    private fun read(prefs: Prefs): Stored {
        val json = prefs.askPresets ?: return Stored()
        return runCatching { PtJson.lenient.decodeFromString<Stored>(json) }.getOrDefault(Stored())
    }

    /** Store [stored] (null for nothing changed, so the pref's default and
     *  an emptied store read the same) and tell the listeners. */
    private fun write(prefs: Prefs, stored: Stored) {
        prefs.askPresets = if (stored == Stored()) null else PtJson.lenient.encodeToString(stored)
        for (listener in listeners) listener.onPresetsChanged()
    }
}

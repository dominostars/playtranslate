package com.playtranslate.ui

import android.content.Context
import android.os.SystemClock
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/** An image of an imported dictionary: the dictionary, and the image's path
 *  in it (the key of the `media` table). */
data class DictImage(val dictId: String, val path: String)

/**
 * The names an Anki card's markup writes its dictionary images under
 * ([YomitanContentHtml.Images.Card]). A card is drawn before the Anki app
 * holds any of its images (the size probe) and again after, so there are
 * three of these:
 *
 *  - [probing]: every image has a stand-in name, its own, as long as a real
 *    one. The probe's card is then as large as the card that will be sent,
 *    and [drawnIn] reads off the probe's fields which images the card
 *    draws: the ones to store. Read from the fields, never from what was
 *    asked for: a card's builders draw every content source and the card
 *    type's mapping keeps some, so an image can be asked for and reach no
 *    field.
 *  - [stored]: the names the Anki app answered with. An image it did not
 *    store has none and is left out of the card.
 *  - [NONE]: no image has a name. What a caller that passes nothing gets.
 */
class CardDictImages private constructor(
    /** Null while probing. */
    private val names: Map<DictImage, String>?,
) {
    /** Probing only: each image asked for, to its stand-in name. */
    private val standIns = LinkedHashMap<DictImage, String>()

    /** The name the card writes for [path] of [dictId]; null leaves the
     *  image out. */
    fun nameOf(dictId: String, path: String): String? {
        val image = DictImage(dictId, path)
        if (names != null) return names[image]
        return standIns.getOrPut(image) { standIn(standIns.size) }
    }

    /** Probing only: the images whose stand-in name [fields] hold, in the
     *  order they were first asked for. */
    fun drawnIn(fields: List<String>): Set<DictImage> {
        if (standIns.isEmpty()) return emptySet()
        val found = HashSet<String>()
        for (field in fields) STAND_IN.findAll(field).forEach { found += it.value }
        return standIns.filterValues { it in found }.keys
    }

    companion object {
        val NONE = CardDictImages(emptyMap())

        fun probing() = CardDictImages(null)

        fun stored(names: Map<DictImage, String>) = CardDictImages(names)

        /** Fixed width, so no stand-in is part of another, and as long as
         *  [dictImageFileName]'s name with room for a unique suffix of
         *  nineteen digits: AnkiDroid's provider has added a suffix of its
         *  own to a name (the comment in
         *  [com.playtranslate.AnkiManager.addMediaFromFile]). A longer name
         *  than that is a few bytes an image against the size budget's
         *  headroom. */
        private fun standIn(index: Int): String =
            String.format(Locale.ROOT, "ptdict_%016x_0000000000000000000.img", index)

        private val STAND_IN = Regex("ptdict_[0-9a-f]{16}_0{19}\\.img")
    }
}

private const val TAG = "CardDictImages"

/** Under the cache directory; listed in `file_provider_paths.xml`, since
 *  the Anki app reads each file through the FileProvider. */
private const val DIR = "anki-dict-images"

/** Tells two sends started in one millisecond apart. */
private val sendCounter = AtomicInteger()

/**
 * The file an image goes to the Anki app as: named by its content, so the
 * same image asks for the same name on every card, with the extension its
 * path has in the dictionary, which is what tells the Anki app its type.
 * What the Anki app makes of the name is its own; a card writes the name it
 * answers with. Null for a path with no usable extension; the import stores
 * none.
 */
internal fun dictImageFileName(path: String, bytes: ByteArray): String? {
    val ext = path.substringAfterLast('.', "").lowercase(Locale.ROOT)
    if (ext.isEmpty() || !ext.all { it in 'a'..'z' || it in '0'..'9' }) return null
    val digest = MessageDigest.getInstance("SHA-1").digest(bytes)
    val hex = digest.take(8).joinToString("") { String.format(Locale.ROOT, "%02x", it.toInt() and 0xFF) }
    return "ptdict_$hex.$ext"
}

/**
 * Puts [images] into the Anki app's media and returns the name it gave each.
 * [bytesOf] reads an image out of the dictionary; [store] hands a file to
 * the Anki app and returns the name it was stored under
 * ([com.playtranslate.AnkiManager.addMediaFromFile]).
 *
 * An image that cannot be read, written or stored is absent from the
 * result, and the card leaves it out: an image never costs the card. So
 * nothing here throws but cancellation (a send's one-tap hosts run with no
 * handler). The files are this send's own, in a directory of its own, gone
 * when it returns.
 */
internal suspend fun storeDictImages(
    ctx: Context,
    images: Set<DictImage>,
    bytesOf: suspend (DictImage) -> ByteArray?,
    store: (File) -> String?,
): Map<DictImage, String> {
    if (images.isEmpty()) return emptyMap()
    return withContext(Dispatchers.IO) {
        val started = SystemClock.elapsedRealtime()
        val dir = File(File(ctx.cacheDir, DIR), "${System.currentTimeMillis()}-${sendCounter.incrementAndGet()}")
        val names = LinkedHashMap<DictImage, String>()
        try {
            for (image in images) {
                val name = try {
                    val bytes = bytesOf(image) ?: continue
                    val fileName = dictImageFileName(image.path, bytes) ?: continue
                    dir.mkdirs()
                    val file = File(dir, fileName)
                    file.writeBytes(bytes)
                    store(file)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Class only: no message (it may carry a path), no content.
                    Log.w(TAG, "an image was not stored: ${e.javaClass.simpleName}")
                    null
                }
                if (!name.isNullOrEmpty()) names[image] = name
            }
        } finally {
            dir.deleteRecursively()
        }
        Log.i(
            TAG,
            "dictionary images: drawn=${images.size} stored=${names.size} " +
                "ms=${SystemClock.elapsedRealtime() - started}",
        )
        names
    }
}

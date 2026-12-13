package com.playtranslate.ui

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/**
 * The names a card's dictionary images are drawn under ([CardDictImages]),
 * and the step that puts the images into the Anki app ([storeDictImages]).
 */
@RunWith(RobolectricTestRunner::class)
class CardDictImagesTest {

    private val app: Application = ApplicationProvider.getApplicationContext()

    private val one = DictImage("d1", "icons/1-fill.svg")
    private val two = DictImage("d1", "icons/2-fill.svg")
    private val other = DictImage("d2", "icons/1-fill.svg")

    // ── Probing ─────────────────────────────────────────────────────────

    // Mutations: every image shares one stand-in; a stand-in is made anew
    // each time its image is asked for.
    @Test
    fun `probing gives each image a stand-in of its own, the same each time`() {
        val probe = CardDictImages.probing()

        val first = probe.nameOf(one.dictId, one.path)!!

        assertEquals(first, probe.nameOf(one.dictId, one.path))
        assertNotEquals(first, probe.nameOf(two.dictId, two.path))
        assertNotEquals("the same path in another dictionary", first, probe.nameOf(other.dictId, other.path))
    }

    // The probe's card must be as large as the card that is sent.
    // Mutation: the stand-in is a short token.
    @Test
    fun `a stand-in is as long as a name with the unique suffix an Anki app may add`() {
        val real = dictImageFileName("a.svg", byteArrayOf(1))!!
        // "_" and the nineteen digits of the largest suffix.
        val longest = real.length + 20

        assertTrue(CardDictImages.probing().nameOf("d", "a.svg")!!.length >= longest)
    }

    // A card's builders draw every content source and the card type keeps
    // some. Mutation: every image asked for counts as drawn.
    @Test
    fun `the images drawn are the ones whose stand-in the fields hold`() {
        val probe = CardDictImages.probing()
        val a = probe.nameOf(one.dictId, one.path)!!
        val b = probe.nameOf(two.dictId, two.path)!!
        val c = probe.nameOf(other.dictId, other.path)!!

        assertEquals(
            setOf(two, other),
            probe.drawnIn(listOf("front", "<img src=\"$c\"> and <img src=\"$b\"><img src=\"$b\">")),
        )
        assertEquals(setOf(one), probe.drawnIn(listOf("<img src=\"$a\">", "")))
        assertEquals(emptySet<DictImage>(), probe.drawnIn(listOf("no image here")))
    }

    // More than sixteen images: the seventeenth's number has two digits.
    // Mutation: the number is not padded, and image 1's stand-in is found
    // inside image 17's.
    @Test
    fun `no stand-in is found inside another`() {
        val probe = CardDictImages.probing()
        val names = (0 until 300).map { probe.nameOf("d", "p$it.svg")!! }

        assertEquals(300, names.toSet().size)
        assertEquals(setOf(DictImage("d", "p17.svg")), probe.drawnIn(listOf(names[17])))
        assertEquals(setOf(DictImage("d", "p272.svg")), probe.drawnIn(listOf("x${names[272]}y")))
    }

    // ── Stored, and none ────────────────────────────────────────────────

    @Test
    fun `stored names answer for their images and for no other`() {
        val stored = CardDictImages.stored(mapOf(one to "ptdict_aa_1.svg"))

        assertEquals("ptdict_aa_1.svg", stored.nameOf(one.dictId, one.path))
        assertNull(stored.nameOf(two.dictId, two.path))
        assertNull(stored.nameOf(other.dictId, other.path))
        assertEquals("only a probe says what was drawn", emptySet<DictImage>(), stored.drawnIn(listOf("ptdict_aa_1.svg")))
    }

    @Test
    fun `with no names every image is left out`() {
        assertNull(CardDictImages.NONE.nameOf(one.dictId, one.path))
    }

    // ── The file an image is stored as ──────────────────────────────────

    // Mutations: the name is made from the path; the extension is dropped
    // or kept in the dictionary's case.
    @Test
    fun `a file is named by its content and keeps its extension`() {
        val a = dictImageFileName("icons/名.SVG", "<svg/>".toByteArray())!!

        assertEquals("the same content under another path", a, dictImageFileName("other/x.svg", "<svg/>".toByteArray()))
        assertNotEquals(a, dictImageFileName("icons/名.SVG", "<svg></svg>".toByteArray()))
        assertTrue(a, Regex("ptdict_[0-9a-f]{16}\\.svg").matches(a))
        assertTrue(dictImageFileName("a.b/c.Png", byteArrayOf(1))!!.endsWith(".png"))
    }

    @Test
    fun `a path with no usable extension is no file`() {
        assertNull(dictImageFileName("icons/noextension", byteArrayOf(1)))
        assertNull(dictImageFileName("icons/trailing.", byteArrayOf(1)))
        assertNull(dictImageFileName("icons/a.s/vg", byteArrayOf(1)))
    }

    // ── Storing ─────────────────────────────────────────────────────────

    private val svgOne = "<svg>1</svg>".toByteArray()
    private val svgTwo = "<svg>2</svg>".toByteArray()

    private fun bytes(image: DictImage): ByteArray? = when (image) {
        one -> svgOne
        two -> svgTwo
        else -> null
    }

    /** What the Anki app was handed: each file's name and content, read
     *  while the store holds it. */
    private class AnkiSide(val refuse: Set<String> = emptySet()) {
        val files = mutableListOf<Pair<String, ByteArray>>()
        val parents = mutableSetOf<File>()
        fun store(file: File): String? {
            files += file.name to file.readBytes()
            file.parentFile?.let { parents += it }
            return if (file.name in refuse) null else "anki_${file.name}"
        }
    }

    // Mutations: the name returned is ours and not the Anki app's; the file
    // is handed over before it is written.
    @Test
    fun `each image goes to the Anki app as a file and comes back under the app's name`() {
        val anki = AnkiSide()

        val names = runBlocking { storeDictImages(app, linkedSetOf(one, two), ::bytes, anki::store) }

        val fileOne = dictImageFileName(one.path, svgOne)!!
        val fileTwo = dictImageFileName(two.path, svgTwo)!!
        assertEquals(listOf(fileOne, fileTwo), anki.files.map { it.first })
        assertArrayEquals(svgOne, anki.files[0].second)
        assertArrayEquals(svgTwo, anki.files[1].second)
        assertEquals(mapOf(one to "anki_$fileOne", two to "anki_$fileTwo"), names)
    }

    // Mutation: the send's files stay in the cache after it.
    @Test
    fun `the send's files are gone when it returns, and they sat where the Anki app can read them`() {
        val anki = AnkiSide()

        runBlocking { storeDictImages(app, setOf(one), ::bytes, anki::store) }

        val dir = anki.parents.single()
        assertFalse("the send's own directory is removed", dir.exists())
        assertEquals(File(app.cacheDir, "anki-dict-images"), dir.parentFile)
    }

    // Two sends at once must not share a directory: one's cleanup would
    // take the other's files. Mutation: one fixed directory.
    @Test
    fun `each send has a directory of its own`() {
        val first = AnkiSide()
        val second = AnkiSide()

        runBlocking {
            storeDictImages(app, setOf(one), ::bytes, first::store)
            storeDictImages(app, setOf(one), ::bytes, second::store)
        }

        assertNotEquals(first.parents.single(), second.parents.single())
    }

    // Mutations: an image that cannot be read, or one the Anki app refuses,
    // ends the pass; a refused image is named anyway.
    @Test
    fun `an image that cannot be read or stored is left out and the others are stored`() {
        val refused = dictImageFileName(two.path, svgTwo)!!
        val anki = AnkiSide(refuse = setOf(refused))
        val third = DictImage("d1", "icons/3-fill.svg")
        val read: suspend (DictImage) -> ByteArray? = { image ->
            when (image) {
                other -> null
                third -> throw IllegalStateException("the database is locked")
                else -> bytes(image)
            }
        }

        val names = runBlocking { storeDictImages(app, linkedSetOf(other, third, two, one), read, anki::store) }

        assertEquals(setOf(one), names.keys)
        assertEquals("the unread ones were never handed over", listOf(refused, dictImageFileName(one.path, svgOne)), anki.files.map { it.first })
    }

    // Mutation: a store that answers "" is taken for a name, and the card
    // draws an image with no address.
    @Test
    fun `an empty name is no name`() {
        val names = runBlocking { storeDictImages(app, setOf(one), ::bytes) { "" } }

        assertTrue(names.isEmpty())
    }

    // A send that is cancelled must stop. Mutation: cancellation is logged
    // as a failed image and the pass goes on.
    @Test
    fun `a cancelled read stays cancelled, and the files are still removed`() {
        val anki = AnkiSide()
        val read: suspend (DictImage) -> ByteArray? = { image ->
            if (image == two) throw CancellationException("the sheet closed") else bytes(image)
        }

        try {
            runBlocking { storeDictImages(app, linkedSetOf(one, two), read, anki::store) }
            fail("cancellation was swallowed")
        } catch (_: CancellationException) {
        }

        assertFalse(anki.parents.single().exists())
    }

    // A card with no dictionary image touches neither the cache nor the
    // Anki app. Mutation: the directory is made before the images are read.
    @Test
    fun `with no image nothing is read, written or stored`() {
        val dir = File(app.cacheDir, "anki-dict-images")
        val before = dir.exists()

        val names = runBlocking {
            storeDictImages(app, emptySet(), { fail("nothing to read"); null }) { fail("nothing to store"); null }
        }

        assertTrue(names.isEmpty())
        assertEquals(before, dir.exists())
    }
}

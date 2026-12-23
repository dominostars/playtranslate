package com.playtranslate.translation

import android.app.ActivityManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.Prefs
import com.playtranslate.language.LanguagePackCatalogLoader
import com.playtranslate.translation.hymt.HyMt2Model
import com.playtranslate.translation.hymt.HyMt3Model
import com.playtranslate.translation.hymt.HyMtMnnModel
import com.playtranslate.translation.hymt.HyMtModel
import com.playtranslate.translation.llm.MultiFileSha
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowVMRuntime

/**
 * Guards for the Hy-MT3 rollout: the shipped catalog entry's
 * self-consistency, the retirement of Hy-MT2, the backend's wiring to its
 * own model files and to its own switch in the app, and the waterfall slot
 * Hy-MT3 was given. The backend's prompt envelope has no cover here (it is a
 * protected member, and a wrong one shows only in what the model writes).
 *
 * The catalog assertions read the real `langpack_catalog.json` asset (like
 * [com.playtranslate.language.LanguagePackCatalogCoverageTest]) because the
 * failure mode being guarded is a hand-edited entry: a size that doesn't match
 * the file list makes the storage preflight lie, and a mistyped sha makes every
 * download fail verification on device with nothing to show for the round trip.
 */
@RunWith(RobolectricTestRunner::class)
class HyMt3CatalogTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()

    private val hyMt3 get() = LanguagePackCatalogLoader.entryForKey(ctx, "engine-hy-mt3-1-8b-mnn")
    private val hyMt2 get() = LanguagePackCatalogLoader.entryForKey(ctx, "engine-hy-mt2-1-8b-mnn")

    @Test
    fun `hy-mt3 entry is multi-file and internally consistent`() {
        val entry = requireNotNull(hyMt3) { "engine-hy-mt3-1-8b-mnn missing from the catalog" }
        val files = requireNotNull(entry.files) { "Hy-MT3 must ship as a MultiFile entry" }

        assertTrue("Hy-MT3 file list is empty", files.isNotEmpty())
        assertEquals(
            "top-level size must equal the sum of the file sizes (the storage " +
                "preflight and the size label both read one of the two)",
            files.sumOf { it.size },
            entry.size,
        )
        // MultiFile entries carry per-file integrity only; a stray top-level
        // sha256 would silently win in HyMtMnnModel.isInstalled's fallback.
        assertNull("MultiFile entries must not carry a top-level sha256", entry.sha256)

        for (f in files) {
            assertTrue(
                "${f.path}: sha256 must be 64 lowercase hex chars, was '${f.sha256}'",
                Regex("^[0-9a-f]{64}$").matches(f.sha256),
            )
            assertTrue("${f.path}: url must be https", f.url.startsWith("https://"))
            assertTrue("${f.path}: url must serve that same file", f.url.endsWith("/${f.path}"))
            assertTrue("${f.path}: size must be positive", f.size > 0)
        }
        // The runtime needs all four to load: config.json names the other three.
        val paths = files.map { it.path }.toSet()
        assertTrue(
            "missing runtime files, have $paths",
            paths.containsAll(setOf("config.json", "llm_config.json", "llm.mnn", "llm.mnn.weight")),
        )
    }

    @Test
    fun `hy-mt3 is declared apache and claims no territory restriction`() {
        val licenses = requireNotNull(hyMt3?.licenses) { "Hy-MT3 must carry a licenses block" }
        val model = licenses.first()
        assertEquals("Apache-2.0", model.license)
        // The 1.5 entry's attribution carries the Territory carve-out; if this
        // text ever grows one, a region gate has to come with it.
        assertFalse(
            "Hy-MT3's attribution must not claim a restricted territory",
            model.attribution.contains("European Union") ||
                model.attribution.contains("Community License"),
        )
    }

    @Test
    fun `hy-mt3 is offered and hy-mt2 is retired`() {
        // deprecated == true is the whole retirement mechanism: the Settings row
        // renders only while the model is installed, and launch drops partials.
        // The successor carrying it too would leave no Hunyuan row to download.
        assertNotEquals(true, hyMt3?.deprecated)
        assertEquals(true, hyMt2?.deprecated)
    }

    @Test
    fun `hy-mt3 model helper reads its own entry and sums its files`() {
        assertEquals("engine-hy-mt3-1-8b-mnn", HyMt3Model.catalogKey)
        val files = requireNotNull(hyMt3?.files)
        assertEquals(files.sumOf { it.size }, HyMt3Model.expectedSize(ctx))
    }

    @Test
    fun `install state follows the aggregate-sha sentinel`() {
        val dir = HyMt3Model.file(ctx)
        dir.mkdirs()
        val sentinel = File(dir, ".sentinel")

        sentinel.delete()
        assertFalse("no sentinel means not installed", HyMt3Model.isInstalled(ctx))

        sentinel.writeText(MultiFileSha.aggregate(requireNotNull(hyMt3?.files)))
        assertTrue("aggregate sentinel means installed", HyMt3Model.isInstalled(ctx))

        // A catalog edit (any per-file sha/path change) flips the aggregate, which
        // is how a re-export forces the re-download.
        sentinel.writeText("0".repeat(64))
        assertFalse("stale sentinel means not installed", HyMt3Model.isInstalled(ctx))

        // Hy-MT2's own aggregate is not Hy-MT3's: the two bundles differ, so a
        // Hy-MT2 folder moved into place would not read as a Hy-MT3 install.
        sentinel.writeText(MultiFileSha.aggregate(requireNotNull(hyMt2?.files)))
        assertFalse("another model's sentinel means not installed", HyMt3Model.isInstalled(ctx))
    }

    @Test
    fun `the three generations install side by side`() {
        val dirs = listOf(HyMtModel, HyMt2Model, HyMt3Model).map { it.file(ctx).absolutePath }
        assertEquals(
            "a shared directory would make keeping a retired model impossible: $dirs",
            dirs.size,
            dirs.toSet().size,
        )
    }

    @Test
    fun `the backend is installed when hy-mt3's files are, not hy-mt2's`() {
        val backend = HyMt3Backend(ctx) { true }
        assertEquals("hymt3_mnn", backend.id)

        fun install(model: HyMtMnnModel, key: String) {
            val files = requireNotNull(LanguagePackCatalogLoader.entryForKey(ctx, key)?.files)
            File(model.file(ctx).apply { mkdirs() }, ".sentinel").writeText(MultiFileSha.aggregate(files))
        }
        HyMt3Model.file(ctx).deleteRecursively()
        HyMt2Model.file(ctx).deleteRecursively()

        // A backend pointed at the wrong helper would load Hy-MT2's files
        // under Hy-MT3's name, or call itself missing with its model on disk.
        install(HyMt2Model, "engine-hy-mt2-1-8b-mnn")
        assertFalse("hy-mt2 alone on disk", backend.isInstalled())
        install(HyMt3Model, "engine-hy-mt3-1-8b-mnn")
        assertTrue("hy-mt3 on disk", backend.isInstalled())
        HyMt2Model.file(ctx).deleteRecursively()
        assertTrue("hy-mt3 alone on disk", backend.isInstalled())
    }

    @Test
    fun `the app's hy-mt3 backend is on when hy-mt3's switch is, whatever hy-mt2's says`() {
        // The backend the app itself registered, with the switch it was given
        // there: the Settings row shows `hyMt3Enabled`, and a backend handed
        // another model's switch would leave a row that reads on over a model
        // the waterfall never uses.
        val backend = requireNotNull(TranslationBackendRegistry.byId("hymt3_mnn")) {
            "the app registers no hymt3_mnn backend"
        }
        ShadowVMRuntime.setIs64Bit(true)
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        shadowOf(am).setMemoryInfo(ActivityManager.MemoryInfo().apply {
            totalMem = 16_000_000_000L
            availMem = 8_000_000_000L
        })
        File(HyMt3Model.file(ctx).apply { mkdirs() }, ".sentinel")
            .writeText(MultiFileSha.aggregate(requireNotNull(hyMt3?.files)))
        val prefs = Prefs(ctx)
        try {
            for ((hyMt2, hyMt3) in listOf(false to false, true to false, false to true, true to true)) {
                prefs.hyMt2Enabled = hyMt2
                prefs.hyMt3Enabled = hyMt3
                assertEquals("hy-mt2 on=$hyMt2, hy-mt3 on=$hyMt3", hyMt3, backend.isUsable("ja", "en"))
            }
        } finally {
            prefs.hyMt2Enabled = false
            prefs.hyMt3Enabled = false
            HyMt3Model.file(ctx).deleteRecursively()
        }
    }

    @Test
    fun `hy-mt3 takes the specialist slot without reordering the rest of the band`() {
        // Gemma moved 24 -> 23 to open 24 for Hy-MT3, as it moved 25 -> 24 for
        // Hy-MT2; every relative order below it is unchanged, so a user who
        // keeps Hy-MT2 and never installs Hy-MT3 routes exactly as before, and
        // a user with both gets Hy-MT3.
        assertEquals(23, GemmaE2BMnnBackend.PRIORITY)
        assertEquals(24, HyMt3Backend.PRIORITY)
        assertEquals(25, HyMt2Backend.PRIORITY)
        assertEquals(26, HyMtBackend.PRIORITY)
        assertEquals(27, Qwen35Mnn2bBackend.PRIORITY)
        assertEquals(29, QwenMnnBackend.PRIORITY)

        val band = listOf(
            GemmaE2BMnnBackend.PRIORITY,
            HyMt3Backend.PRIORITY,
            HyMt2Backend.PRIORITY,
            HyMtBackend.PRIORITY,
            Qwen35Mnn2bBackend.PRIORITY,
            QwenMnnBackend.PRIORITY,
        )
        assertEquals("offline priorities must stay strictly ordered", band.sorted(), band)
        assertEquals("offline priorities must stay distinct", band.toSet().size, band.size)
    }
}

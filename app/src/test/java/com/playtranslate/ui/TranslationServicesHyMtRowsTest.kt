package com.playtranslate.ui

import android.app.ActivityManager
import android.content.Context
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.materialswitch.MaterialSwitch
import com.playtranslate.R
import com.playtranslate.TranslationCache
import com.playtranslate.cloud.PtCloudService
import com.playtranslate.cloud.PtCloudTestSupport
import com.playtranslate.translation.CooldownState
import com.playtranslate.translation.OnlineServiceStore
import com.playtranslate.translation.TranslationBackendRegistry
import com.playtranslate.translation.hymt.HyMt2Model
import com.playtranslate.translation.hymt.HyMt3Model
import com.playtranslate.translation.hymt.HyMtMnnModel
import com.playtranslate.translation.hymt.HyMtModel
import com.playtranslate.translation.llm.MultiFileSha
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.shadows.ShadowVMRuntime

/**
 * The Hunyuan rows of the Translation services page's offline card, for each
 * combination of Hy-MT2 and Hy-MT3 on the device.
 *
 * Hy-MT3 is the offered model: its row is there whether or not it is
 * downloaded. Hy-MT2 is retired (its catalog entry is deprecated): its row,
 * and the divider above it, are there only while the model is installed, and
 * then carry the Deprecated badge. Each row's switch shows its own model's
 * setting, and only while that model is downloaded. A backend's row, its
 * setting and its divider are found through three hand-written `when` blocks
 * over backend ids in [TranslationServicesBinder]; an id missing from one of
 * them leaves a row that never renders or a switch that never shows on, which
 * is what the page is opened for here.
 *
 * Installed means what a verified download leaves: the catalog's aggregate
 * sha in the model folder's sentinel.
 */
@RunWith(RobolectricTestRunner::class)
class TranslationServicesHyMtRowsTest {

    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private var controller: ActivityController<TranslationServicesActivity>? = null

    @Before fun setUp() {
        PtCloudTestSupport.sharedPrefs(ctx).edit().clear().commit()
        OnlineServiceStore.init(ctx, PtCloudTestSupport.prefs(ctx))
        PtCloudService.installForTest(CooldownState(null, PtCloudService.ID), PtCloudTestSupport.config(ctx, key = ""))
        // A device every on-device model can run, so no row is the inert
        // "this device cannot run it" form.
        ShadowVMRuntime.setIs64Bit(true)
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        shadowOf(am).setMemoryInfo(ActivityManager.MemoryInfo().apply {
            totalMem = 16_000_000_000L
            availMem = 8_000_000_000L
        })
        MODELS.forEach(::uninstall)
    }

    @After fun tearDown() {
        close()
        MODELS.forEach(::uninstall)
        OnlineServiceStore.all().forEach { TranslationBackendRegistry.removeOnlineBackend(it.id) }
        TranslationBackendRegistry.setOrder(null)
        TranslationCache.shared.resetForTest()
        // After every registry walk: one that reaches the cloud's cooldown
        // throws once it is uninstalled.
        PtCloudService.installForTest(null)
        PtCloudTestSupport.sharedPrefs(ctx).edit().clear().commit()
    }

    private fun open(): TranslationServicesActivity {
        close()
        val c = Robolectric.buildActivity(TranslationServicesActivity::class.java).setup()
        controller = c
        shadowOf(Looper.getMainLooper()).idle()
        return c.get()
    }

    private fun close() {
        controller?.pause()?.stop()?.destroy()
        controller = null
    }

    private fun install(model: HyMtMnnModel) {
        val files = requireNotNull(model.catalogEntry(ctx)?.files) { "${model.catalogKey} has no files in the catalog" }
        File(model.file(ctx).apply { mkdirs() }, ".sentinel").writeText(MultiFileSha.aggregate(files))
    }

    private fun uninstall(model: HyMtMnnModel) {
        model.file(ctx).deleteRecursively()
    }

    private fun View.title() = findViewById<TextView>(R.id.tvOfflineTitle).text.toString()
    private fun View.deprecatedBadge() = findViewById<View>(R.id.tvOfflineDeprecatedBadge).isVisible
    private fun View.switch() = findViewById<MaterialSwitch>(R.id.switchOfflineToggle)

    @Test fun `hy-mt3's row is always offered and hy-mt2's shows only while hy-mt2 is installed`() {
        // hyMt2 installed, hyMt3 installed
        for ((hyMt2, hyMt3) in listOf(false to false, true to false, true to true, false to true)) {
            MODELS.forEach(::uninstall)
            if (hyMt2) install(HyMt2Model)
            if (hyMt3) install(HyMt3Model)
            val page = open()
            val case = "hy-mt2 installed=$hyMt2, hy-mt3 installed=$hyMt3"

            val row3 = page.findViewById<View>(R.id.rowBackendHyMt3)
            assertTrue("$case: the Hy-MT3 row", row3.isVisible)
            assertTrue("$case: the divider above the Hy-MT3 row", page.findViewById<View>(R.id.dividerBackendHyMt3).isVisible)
            assertEquals("$case: the Hy-MT3 row's name", "Hy-MT3 1.8B", row3.title())
            assertEquals("$case: no Deprecated badge on Hy-MT3", false, row3.deprecatedBadge())

            val row2 = page.findViewById<View>(R.id.rowBackendHyMt2)
            assertEquals("$case: the Hy-MT2 row", hyMt2, row2.isVisible)
            assertEquals("$case: the divider above the Hy-MT2 row", hyMt2, page.findViewById<View>(R.id.dividerBackendHyMt2).isVisible)
            if (hyMt2) {
                assertEquals("$case: the Hy-MT2 row's name", "Hy-MT2 1.8B", row2.title())
                assertEquals("$case: the Deprecated badge on Hy-MT2", true, row2.deprecatedBadge())
            }
        }
    }

    @Test fun `each hunyuan row's switch follows its own model's setting`() {
        val prefs = PtCloudTestSupport.prefs(ctx)
        install(HyMt2Model)
        install(HyMt3Model)
        // hyMt2Enabled, hyMt3Enabled: every combination, so a row reading
        // the other model's setting cannot pass.
        for ((hyMt2, hyMt3) in listOf(false to false, true to false, false to true, true to true)) {
            prefs.hyMt2Enabled = hyMt2
            prefs.hyMt3Enabled = hyMt3
            val page = open()
            val case = "hy-mt2 on=$hyMt2, hy-mt3 on=$hyMt3"
            assertEquals("$case: the Hy-MT3 switch", hyMt3, page.findViewById<View>(R.id.rowBackendHyMt3).switch().isChecked)
            assertEquals("$case: the Hy-MT2 switch", hyMt2, page.findViewById<View>(R.id.rowBackendHyMt2).switch().isChecked)
        }
    }

    @Test fun `a downloaded model that is switched off shows its switch off, and one not downloaded too`() {
        val prefs = PtCloudTestSupport.prefs(ctx)
        // A setting left on by a model since deleted must not show as on.
        prefs.hyMt3Enabled = true
        assertEquals("not downloaded, setting on", false, open().findViewById<View>(R.id.rowBackendHyMt3).switch().isChecked)
        install(HyMt3Model)
        assertEquals("downloaded, setting on", true, open().findViewById<View>(R.id.rowBackendHyMt3).switch().isChecked)
        prefs.hyMt3Enabled = false
        assertEquals("downloaded, setting off", false, open().findViewById<View>(R.id.rowBackendHyMt3).switch().isChecked)
    }

    @Test fun `the hunyuan rows run newest first, under gemma`() {
        val page = open()
        val card = page.findViewById<View>(R.id.rowBackendHyMt3).parent as ViewGroup
        val order = (0 until card.childCount).map { card.getChildAt(it).id }
        val expected = listOf(
            R.id.rowBackendGemmaE2bMnn,
            R.id.dividerBackendHyMt3,
            R.id.rowBackendHyMt3,
            R.id.dividerBackendHyMt2,
            R.id.rowBackendHyMt2,
            R.id.dividerBackendHyMt,
            R.id.rowBackendHyMt,
        )
        assertEquals(expected, order.filter { it in expected })
    }

    private companion object {
        val MODELS = listOf(HyMtModel, HyMt2Model, HyMt3Model)
    }
}

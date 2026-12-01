package com.playtranslate.ui

import android.app.Application
import android.content.Context
import android.content.pm.PackageInfo
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.playtranslate.AnkiApp
import com.playtranslate.OverlayMode
import com.playtranslate.Prefs
import com.playtranslate.PtJson
import com.playtranslate.R
import com.playtranslate.audio.localaudio.LocalAudioFixture
import com.playtranslate.audio.online.OnlineTtsChoice
import com.playtranslate.audio.online.OnlineTtsConfig
import com.playtranslate.audio.online.OnlineTtsService
import com.playtranslate.cloud.KeyCheck
import com.playtranslate.cloud.PtCloudAccount
import com.playtranslate.cloud.PtCloudConfig
import com.playtranslate.cloud.PtCloudService
import com.playtranslate.cloud.PtCloudTestSupport
import com.playtranslate.cloud.SOURCE_TRIAL
import com.playtranslate.language.HintTextKind
import com.playtranslate.language.SourceLangId
import com.playtranslate.translation.CooldownState
import com.playtranslate.translation.Cooldownable
import com.playtranslate.translation.TranslationBackend
import com.playtranslate.tts.VoiceChoice
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * [RootSettingsViewModel] projects the root Settings drill-down cells. This
 * pins the Anki cell's two states (set-up while the chosen Anki app is not
 * ready, the deck and card type once it is) — the logic the renderer
 * consumes via render() instead of computing inline — plus the
 * language-name projection and the TTS Loading seed. The power card
 * and stale-pack card are deliberately not modelled here (live-system-state,
 * still renderer-owned). Construction seeds [RootSettingsViewModel.state]
 * synchronously, so each case sets the world up first, then asserts on
 * `state.value`.
 */
@RunWith(RobolectricTestRunner::class)
class RootSettingsViewModelTest {

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val ctx: Context = app

    @Before fun clearPrefs() {
        ctx.getSharedPreferences("playtranslate_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
        LocalAudioFixture.clear(ctx)
    }

    @After fun tearDown() {
        PtCloudService.installForTest(null)
        ctx.getSharedPreferences("playtranslate_prefs", Context.MODE_PRIVATE)
            .edit().clear().commit()
        LocalAudioFixture.clear(ctx)
    }

    @Test fun `target name projects from prefs`() {
        Prefs(ctx).setTarget("en")
        val vm = RootSettingsViewModel(app)
        assertEquals("English", vm.state.value.targetName)
    }

    @Test fun `source name is populated`() {
        Prefs(ctx).sourceLang = "ja"
        val vm = RootSettingsViewModel(app)
        assertTrue(vm.state.value.sourceName.isNotBlank())
    }

    @Test fun `anki cell — not installed → Setup`() {
        val vm = RootSettingsViewModel(app)
        assertEquals(RootSettingsViewModel.AnkiCell.Setup, vm.state.value.anki)
    }

    @Test fun `anki cell — installed without permission → Setup`() {
        installAnkiAppForTest(app)
        val vm = RootSettingsViewModel(app)
        assertEquals(RootSettingsViewModel.AnkiCell.Setup, vm.state.value.anki)
    }

    @Test fun `anki cell — installed + granted → Navigate, with the saved deck and card type`() {
        makeAnkiReadyForTest(app)
        Prefs(ctx).apply {
            ankiDeckName = "Mining"
            ankiModelName = "Lapis"
        }
        val vm = RootSettingsViewModel(app)
        assertEquals(RootSettingsViewModel.AnkiCell.Navigate("Mining", "Lapis"), vm.state.value.anki)
    }

    // Mutation: the cell asks about AnkiDroid whatever app is chosen.
    @Test fun `anki cell — follows the chosen Anki app, not whichever one is ready`() {
        makeAnkiReadyForTest(app, AnkiApp.ANKIDROID)
        Prefs(ctx).saveAnkiApp(AnkiApp.KUMA3)
        assertEquals(RootSettingsViewModel.AnkiCell.Setup, RootSettingsViewModel(app).state.value.anki)

        makeAnkiReadyForTest(app, AnkiApp.KUMA3)
        assertTrue(RootSettingsViewModel(app).state.value.anki is RootSettingsViewModel.AnkiCell.Navigate)
    }

    @Test fun `tts cell seeds as Loading`() {
        val vm = RootSettingsViewModel(app)
        assertEquals(RootSettingsViewModel.TtsCell.Loading, vm.state.value.tts)
    }

    @Test fun `tts cell — the language's voice is a voice service's → the service's host and the voice's name`() {
        val prefs = Prefs(ctx)
        prefs.sourceLang = "ja"
        // A keyless service: an empty key needs no keystore to store.
        assertTrue(
            OnlineTtsService.save(
                prefs,
                OnlineTtsConfig(
                    url = "http://192.168.1.5:8880/v1/audio/speech", model = OnlineTtsChoice("kokoro"),
                ),
                key = "",
            ),
        )
        prefs.setVoiceChoice(SourceLangId.JA, VoiceChoice.Online(OnlineTtsChoice("jf_alpha", "Alpha")))
        val vm = RootSettingsViewModel(app)
        vm.refresh()
        // No engine is asked: the cell names the service's voice whether or
        // not the device has one.
        assertEquals(
            RootSettingsViewModel.TtsCell.Available("192.168.1.5", "Alpha"),
            vm.state.value.tts,
        )
    }

    // ── The loaded android.db file in the TTS cell's digest ──────────────

    private val noEngine = "No speech engine is available. Tap to add one."
    private val loaded = "android.db file loaded"

    @Test fun `the tts digest is the engine and the voice, or the service and the voice, or that nothing can speak`() {
        val device = RootSettingsViewModel.TtsCell.Available("Google", "Voice II")
        assertEquals("Google · Voice II", ttsCellSummary(device, noEngine, recordingsLoaded = null))
        assertEquals(
            "Voice II",
            ttsCellSummary(RootSettingsViewModel.TtsCell.Available(null, "Voice II"), noEngine, recordingsLoaded = null),
        )
        assertEquals(noEngine, ttsCellSummary(RootSettingsViewModel.TtsCell.NoEngine, noEngine, recordingsLoaded = null))
        assertNull(ttsCellSummary(RootSettingsViewModel.TtsCell.Loading, noEngine, recordingsLoaded = null))
    }

    @Test fun `with an android db file loaded the tts digest says so first, whatever follows`() {
        val device = RootSettingsViewModel.TtsCell.Available("Google", "Voice II")
        assertEquals("android.db file loaded · Google · Voice II", ttsCellSummary(device, noEngine, loaded))
        assertEquals(
            "android.db file loaded · Voice II",
            ttsCellSummary(RootSettingsViewModel.TtsCell.Available(null, "Voice II"), noEngine, loaded),
        )
        assertEquals(
            "android.db file loaded · $noEngine",
            ttsCellSummary(RootSettingsViewModel.TtsCell.NoEngine, noEngine, loaded),
        )
        assertEquals(
            "a loaded file is known before the engine is",
            "android.db file loaded",
            ttsCellSummary(RootSettingsViewModel.TtsCell.Loading, noEngine, loaded),
        )
        assertEquals("the words the digest is given are the app's own", loaded, ctx.getString(R.string.local_audio_loaded_digest))
    }

    @Test fun `the state says whether an android db file is loaded, at the start and on each return to the page`() {
        val vm = RootSettingsViewModel(app)
        assertFalse(vm.state.value.recordingsLoaded)
        // Loaded on the voice page; the settings page refreshes on its return.
        LocalAudioFixture.install(ctx)
        vm.refresh()
        assertTrue(vm.state.value.recordingsLoaded)
        assertTrue("a page opened with a file there starts with it", RootSettingsViewModel(app).state.value.recordingsLoaded)
        // And removed there.
        LocalAudioFixture.clear(ctx)
        vm.refresh()
        assertFalse(vm.state.value.recordingsLoaded)
    }

    @Test fun `tts cell — another language's service voice does not name this language's cell`() {
        val prefs = Prefs(ctx)
        prefs.sourceLang = "ja"
        assertTrue(OnlineTtsService.save(prefs, OnlineTtsConfig(model = OnlineTtsChoice("m")), key = ""))
        prefs.setVoiceChoice(SourceLangId.ZH, VoiceChoice.Online(OnlineTtsChoice("coral")))
        val vm = RootSettingsViewModel(app)
        vm.refresh()
        assertFalse(
            (vm.state.value.tts as? RootSettingsViewModel.TtsCell.Available)?.voiceLabel == "coral",
        )
    }

    @Test fun `refresh re-resolves the anki cell after the grant lands`() {
        installAnkiAppForTest(app)
        val vm = RootSettingsViewModel(app)
        assertEquals(RootSettingsViewModel.AnkiCell.Setup, vm.state.value.anki)
        // Grant arrives while Settings is backgrounded (on the Anki page) —
        // refresh() (called on resume) must re-poll and flip the cell to
        // Navigate.
        shadowOf(app).grantPermissions(AnkiApp.ANKIDROID.permission)
        vm.refresh()
        assertTrue(vm.state.value.anki is RootSettingsViewModel.AnkiCell.Navigate)
    }

    // ── Translation digest ────────────────────────────────────────────────

    // The digest gates on isUsable (the waterfall's own gate), NOT the enable
    // pref — so the fake's usability is controlled directly.
    private open class FakeBackend(
        override val id: String,
        override val displayName: String,
        override val priority: Int,
        override val requiresInternet: Boolean,
        override val isDegradedFallback: Boolean = false,
        private val usable: Boolean = true,
    ) : TranslationBackend {
        override fun isUsable(source: String, target: String) = usable
        override suspend fun translate(text: String, source: String, target: String) = text
    }

    @Test fun `online digest is highest-priority usable + a plus per extra`() {
        val (online, _) = translationDigest(
            listOf(
                FakeBackend("gemini", "Gemini", 7, requiresInternet = true, usable = true),
                FakeBackend("deepl", "DeepL", 10, requiresInternet = true, usable = true),
                FakeBackend("lingva", "Lingva", 20, requiresInternet = true, usable = false),
            ),
            "ja", "en", "None", 0L,
        )
        assertEquals("Gemini+", online)
    }

    @Test fun `single usable online backend has no plus`() {
        val (online, _) = translationDigest(
            listOf(
                FakeBackend("gemini", "Gemini", 7, requiresInternet = true, usable = true),
                FakeBackend("deepl", "DeepL", 10, requiresInternet = true, usable = false),
            ),
            "ja", "en", "None", 0L,
        )
        assertEquals("Gemini", online)
    }

    @Test fun `no usable online backend reads None`() {
        val (online, _) = translationDigest(
            listOf(FakeBackend("gemini", "Gemini", 7, requiresInternet = true, usable = false)),
            "ja", "en", "None", 0L,
        )
        assertEquals("None", online)
    }

    @Test fun `enabled-but-unusable backend is not advertised`() {
        // Bergamot-style: present + toggled on, but no usable model for the pair
        // (isUsable false). Must not be advertised; ML Kit is the excluded
        // fallback, so the offline side reads None.
        val (_, offline) = translationDigest(
            listOf(
                FakeBackend("bergamot", "Bergamot", 28, requiresInternet = false, usable = false),
                FakeBackend("mlkit", "ML Kit", 30, requiresInternet = false, isDegradedFallback = true, usable = true),
            ),
            "ja", "en", "None", 0L,
        )
        assertEquals("None", offline)
    }

    @Test fun `offline digest excludes the ML Kit fallback even when usable`() {
        val (_, offline) = translationDigest(
            listOf(
                FakeBackend("bergamot", "Bergamot", 28, requiresInternet = false, usable = true),
                FakeBackend("mlkit", "ML Kit", 30, requiresInternet = false, isDegradedFallback = true, usable = true),
            ),
            "ja", "en", "None", 0L,
        )
        assertEquals("Bergamot", offline)
    }

    @Test fun `digest evaluates usability for the given pair`() {
        val seen = mutableListOf<Pair<String, String>>()
        translationDigest(
            listOf(
                object : FakeBackend("gemini", "Gemini", 7, requiresInternet = true) {
                    override fun isUsable(source: String, target: String): Boolean {
                        seen += source to target
                        return true
                    }
                },
            ),
            "ja", "en", "None", 0L,
        )
        assertEquals(listOf("ja" to "en"), seen)
    }

    private class CoolingFakeBackend(
        id: String,
        displayName: String,
        priority: Int,
        requiresInternet: Boolean,
        private val until: Long,
    ) : FakeBackend(id, displayName, priority, requiresInternet, usable = true), Cooldownable {
        override fun unavailableUntil(): Long? = until
        override fun unavailableDescription(): String? = "test cooldown"
        override fun recordSuccess(attemptStartedAtMs: Long) {}
        override fun onConnectivityRestored(): Boolean = false
        override fun resetCooldown() {}
    }

    @Test fun `a cooling-down backend is excluded from the digest`() {
        val now = 1_000L
        // Gemini cools down until now+1 (skipped, like the waterfall) → DeepL wins.
        val (online, _) = translationDigest(
            listOf(
                CoolingFakeBackend("gemini", "Gemini", 7, requiresInternet = true, until = now + 1),
                FakeBackend("deepl", "DeepL", 10, requiresInternet = true, usable = true),
            ),
            "ja", "en", "None", now,
        )
        assertEquals("DeepL", online)
    }

    @Test fun `an elapsed cooldown does not exclude the backend`() {
        val now = 1_000L
        // unavailableUntil <= now → ready (the waterfall's `> now` gate).
        val (online, _) = translationDigest(
            listOf(CoolingFakeBackend("gemini", "Gemini", 7, requiresInternet = true, until = now)),
            "ja", "en", "None", now,
        )
        assertEquals("Gemini", online)
    }

    @Test fun `overlay mode label falls back to Translation without a hint layer`() {
        assertEquals(
            R.string.overlay_mode_option_translation,
            overlayModeLabelRes(OverlayMode.FURIGANA, HintTextKind.NONE),
        )
        assertEquals(
            R.string.overlay_mode_option_furigana,
            overlayModeLabelRes(OverlayMode.FURIGANA, HintTextKind.FURIGANA),
        )
        assertEquals(
            R.string.overlay_mode_option_pinyin,
            overlayModeLabelRes(OverlayMode.FURIGANA, HintTextKind.PINYIN),
        )
        assertEquals(
            R.string.overlay_mode_option_translation,
            overlayModeLabelRes(OverlayMode.TRANSLATION, HintTextKind.FURIGANA),
        )
    }

    // ── Hotkeys / Appearance digests ──────────────────────────────────────

    @Test @Config(sdk = [34])
    fun `hotkeys digest shows the Add tile CTA when unadded on api 33+`() {
        Prefs(ctx).apply { quickTileAdded = false; hotkeyTranslation = ""; hotkeyFurigana = "" }
        val s = RootSettingsViewModel(app).state.value.hotkeysSummary
        assertTrue(s.startsWith("Add tile"))
        assertTrue(s.endsWith("No hotkeys set"))
    }

    @Test @Config(sdk = [34])
    fun `hotkeys digest drops the tile mention once the tile is added`() {
        Prefs(ctx).apply { quickTileAdded = true; hotkeyTranslation = "ctrl+t"; hotkeyFurigana = "" }
        // Tile added → not mentioned; just the hotkey state remains.
        assertEquals("Translation", RootSettingsViewModel(app).state.value.hotkeysSummary)
    }

    @Test @Config(sdk = [31])
    fun `hotkeys digest omits the tile CTA below api 33`() {
        Prefs(ctx).apply { quickTileAdded = false; hotkeyTranslation = ""; hotkeyFurigana = "" }
        assertEquals("No hotkeys set", RootSettingsViewModel(app).state.value.hotkeysSummary)
    }

    @Test @Config(sdk = [34])
    fun `hint hotkey is labeled Furigana for a Japanese source`() {
        Prefs(ctx).apply { quickTileAdded = true; hotkeyTranslation = ""; hotkeyFurigana = "ctrl+f" }
        // Default source is Japanese → hint layer present; tile added so dropped.
        assertEquals("Furigana", RootSettingsViewModel(app).state.value.hotkeysSummary)
    }

    @Test @Config(sdk = [34])
    fun `stale hint hotkey is not advertised when the source has no hint layer`() {
        Prefs(ctx).apply {
            sourceLang = "ko"; quickTileAdded = true; hotkeyTranslation = ""; hotkeyFurigana = "ctrl+f"
        }
        // Korean → HintTextKind.NONE → the leftover furigana hotkey must not show.
        assertEquals("No hotkeys set", RootSettingsViewModel(app).state.value.hotkeysSummary)
    }

    @Test @Config(sdk = [34])
    fun `tap-only hotkeys count toward the digest category`() {
        // Only the tap (auto-toggle) variants are bound — the category names
        // still surface, since the digest names the category not the trigger.
        Prefs(ctx).apply {
            quickTileAdded = true
            hotkeyTranslation = ""; hotkeyFurigana = ""
            hotkeyTranslationTap = "ctrl+t"; hotkeyFuriganaTap = "ctrl+f"
        }
        assertEquals("Translation, Furigana", RootSettingsViewModel(app).state.value.hotkeysSummary)
    }

    @Test @Config(sdk = [34])
    fun `stale tap hint hotkey is not advertised without a hint layer`() {
        Prefs(ctx).apply {
            sourceLang = "ko"; quickTileAdded = true
            hotkeyTranslation = ""; hotkeyFurigana = ""
            hotkeyTranslationTap = ""; hotkeyFuriganaTap = "ctrl+f"
        }
        // Korean → HintTextKind.NONE → the leftover tap furigana hotkey is hidden.
        assertEquals("No hotkeys set", RootSettingsViewModel(app).state.value.hotkeysSummary)
    }

    @Test @Config(sdk = [34])
    fun `hotkeys summary reacts to a tap-hotkey edit after construction`() {
        // Reactive, not just seeded: the VM is already alive when a tap-only
        // hotkey is added from the Hotkeys page. The summary only refreshes if
        // the tap-hotkey prefs are in observe()'s key list. (Codex review:
        // the digest counted the tap keys but didn't observe them.)
        Prefs(ctx).quickTileAdded = true // drop the Add-tile prefix from the digest
        val vm = RootSettingsViewModel(app)
        assertEquals("No hotkeys set", vm.state.value.hotkeysSummary)

        Prefs(ctx).hotkeyTranslationTap = "ctrl+t"
        shadowOf(Looper.getMainLooper()).idle() // flush the observe → recompute

        assertEquals("Translation", vm.state.value.hotkeysSummary)
    }

    @Test @Config(sdk = [34])
    fun `the game-language hotkey counts toward Translation, bound after construction`() {
        // It lives in the Hotkeys page's Translations section, so it names that
        // category; bound while the VM is alive, so its key must be observed.
        Prefs(ctx).quickTileAdded = true // drop the Add-tile prefix from the digest
        val vm = RootSettingsViewModel(app)
        assertEquals("No hotkeys set", vm.state.value.hotkeysSummary)

        Prefs(ctx).hotkeyChangeGameLanguageTap = "100"
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals("Translation", vm.state.value.hotkeysSummary)
    }

    @Test @Config(sdk = [34])
    fun `the tap-to-lookup hotkey counts toward Translation, bound after construction`() {
        // It lives in the Hotkeys page's Translations section too; bound
        // while the VM is alive, so its key must be observed.
        Prefs(ctx).quickTileAdded = true // drop the Add-tile prefix from the digest
        val vm = RootSettingsViewModel(app)
        assertEquals("No hotkeys set", vm.state.value.hotkeysSummary)

        Prefs(ctx).hotkeyTapToLookupTap = "102"
        shadowOf(Looper.getMainLooper()).idle()

        assertEquals("Translation", vm.state.value.hotkeysSummary)
    }

    // ── PlayTranslate Cloud digest ────────────────────────────────────────
    // The VM reads the service's settings (PtCloudService.config), so the
    // keyed cell stores its key through a reversible codec installed there;
    // a key written through the app's own Prefs stores nothing on the JVM
    // (the AndroidKeyStore codec fails closed). (Unit tests run the debug
    // variant, so the switch's debug-build gate reads through.)

    /** A usable key stored on the service's settings, through a reversible
     *  codec, so the switches count. */
    private fun cloudPrefsWithKey(): Prefs {
        val cloudPrefs = PtCloudTestSupport.prefs(ctx)
        PtCloudService.installForTest(CooldownState(null, PtCloudService.ID), PtCloudConfig(cloudPrefs))
        cloudPrefs.ptCloudClientKey = PtCloudTestSupport.KEY
        return cloudPrefs
    }

    @Test fun `cloud summary is the pitch while no key is saved, whatever the switches hold`() {
        val pitch = "Server-grade OCR and translation"
        assertEquals(pitch, RootSettingsViewModel(app).state.value.cloudSummary)
        Prefs(ctx).ptCloudOcrEnabled = true
        assertEquals(pitch, RootSettingsViewModel(app).state.value.cloudSummary)
        Prefs(ctx).ptCloudTranslateEnabled = true
        assertEquals(pitch, RootSettingsViewModel(app).state.value.cloudSummary)
    }

    @Test fun `cloud summary reads Off with a key while both switches are off`() {
        cloudPrefsWithKey()
        assertEquals("Off", RootSettingsViewModel(app).state.value.cloudSummary)
    }

    @Test fun `cloud summary follows either switch flipped after construction`() {
        cloudPrefsWithKey()
        val vm = RootSettingsViewModel(app)
        assertEquals("Off", vm.state.value.cloudSummary)

        Prefs(ctx).ptCloudOcrEnabled = true
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("Server-grade OCR only", vm.state.value.cloudSummary)

        Prefs(ctx).ptCloudOcrEnabled = false
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("Off", vm.state.value.cloudSummary)

        Prefs(ctx).ptCloudTranslateEnabled = true
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("the translation switch is observed too", "Translation only", vm.state.value.cloudSummary)
    }

    @Test fun `cloud summary names the routes once a key is saved`() {
        val cloudPrefs = PtCloudTestSupport.prefs(ctx)
        PtCloudService.installForTest(CooldownState(null, PtCloudService.ID), PtCloudConfig(cloudPrefs))
        // OCR only, so the key's arrival is visible: with both switches on the
        // cell reads the pitch before and after the key.
        Prefs(ctx).ptCloudOcrEnabled = true
        val vm = RootSettingsViewModel(app)
        assertEquals("Server-grade OCR and translation", vm.state.value.cloudSummary)

        cloudPrefs.ptCloudClientKey = PtCloudTestSupport.KEY
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("the key slot is observed", "Server-grade OCR only", vm.state.value.cloudSummary)

        Prefs(ctx).ptCloudOcrEnabled = false
        Prefs(ctx).ptCloudTranslateEnabled = true
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("Translation only", vm.state.value.cloudSummary)

        Prefs(ctx).ptCloudOcrEnabled = true
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("both routes on read as the pitch, the no-key line", "Server-grade OCR and translation", vm.state.value.cloudSummary)
    }

    /** The tint follows the account's admission (2026-10-29): muted with
     *  no key and with an ended account, accent while admitted, whatever the
     *  switches hold. Every step is a pref the ViewModel observes (the key
     *  slot, the record, the switches). */
    @Test fun `cloud cell reports whether the account is admitted for its icon tint, whatever the switches hold`() {
        val cloudPrefs = PtCloudTestSupport.prefs(ctx)
        PtCloudService.installForTest(CooldownState(null, PtCloudService.ID), PtCloudConfig(cloudPrefs))
        Prefs(ctx).ptCloudOcrEnabled = true
        Prefs(ctx).ptCloudTranslateEnabled = true
        val vm = RootSettingsViewModel(app)
        assertFalse("no key: the icon is muted under the pitch", vm.state.value.cloudAdmitted)

        cloudPrefs.ptCloudClientKey = PtCloudTestSupport.KEY
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("a key with no record: nothing against it", vm.state.value.cloudAdmitted)

        val now = System.currentTimeMillis()
        writeRecord(cloudPrefs, trialUntil(now + 3 * DAY_MS))
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("on the trial", vm.state.value.cloudAdmitted)

        Prefs(ctx).ptCloudOcrEnabled = false
        Prefs(ctx).ptCloudTranslateEnabled = false
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("both switches off while admitted: Off is the subtitle's to say", vm.state.value.cloudAdmitted)

        writeRecord(cloudPrefs, ended(SOURCE_TRIAL, now - DAY_MS))
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse("the trial ended: muted, under Trial ended", vm.state.value.cloudAdmitted)
        assertEquals("Trial ended", vm.state.value.cloudSummary)

        PtCloudService.onStoredKeyChecked(PtCloudTestSupport.KEY, PtCloudService.accountGeneration, KeyCheck.Accepted("kofi", now + 30 * DAY_MS))
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("an Accepted check back from Join: accent again", vm.state.value.cloudAdmitted)

        cloudPrefs.ptCloudClientKey = ""
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse("a cleared key mutes it again", vm.state.value.cloudAdmitted)
    }

    /** The standing moves with the clock and no pref signal carries it, so
     *  a resume's refresh recomputes the tint as it does the digest. Here
     *  the settings change under the ViewModel with no pref written, as in
     *  `refresh recomputes the cloud digest`. */
    @Test fun `refresh recomputes the cloud cell's tint`() {
        val cloudPrefs = cloudPrefsWithKey()
        writeRecord(cloudPrefs, trialUntil(System.currentTimeMillis() + 3 * DAY_MS))
        val vm = RootSettingsViewModel(app)
        assertTrue(vm.state.value.cloudAdmitted)

        PtCloudService.installForTest(CooldownState(null, PtCloudService.ID), PtCloudConfig(Prefs(ctx)))
        vm.refresh()

        assertFalse(vm.state.value.cloudAdmitted)
    }

    /** An account already ended when the view model is built: the seed and
     *  refresh read the admission, never the key slot, so the tint is
     *  muted while the key is still stored. The clock passing a trial's end
     *  between two resumes is the same read, with nothing written. */
    @Test fun `the tint seeds and refreshes muted for an ended account whose key is still stored`() {
        val cloudPrefs = cloudPrefsWithKey()
        writeRecord(cloudPrefs, ended(SOURCE_TRIAL, System.currentTimeMillis() - DAY_MS))
        val vm = RootSettingsViewModel(app)
        assertFalse("seeded from the admission, not the key", vm.state.value.cloudAdmitted)
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(vm.state.value.cloudAdmitted)

        vm.refresh()

        assertFalse("refreshed from the admission, not the key", vm.state.value.cloudAdmitted)
        assertEquals("Trial ended", vm.state.value.cloudSummary)
    }

    // ── The cloud digest's account line ───────────────────────────────────
    // From the record kept beside the key (PtCloudService.config.account),
    // never from the server; dates relative to the wall clock the ViewModel
    // reads.

    private fun writeRecord(cloudPrefs: Prefs, account: PtCloudAccount?) {
        cloudPrefs.ptCloudAccountJson = account?.let { PtJson.lenient.encodeToString(PtCloudAccount.serializer(), it) }
    }

    private fun trialUntil(untilMs: Long) = PtCloudAccount(
        email = "player@example.com", active = true, source = SOURCE_TRIAL, entitledUntilMs = untilMs, checkedAtMs = 1L,
    )

    private fun ended(lastSource: String?, endedAtMs: Long? = null) = PtCloudAccount(
        email = "player@example.com", active = false, lastSource = lastSource, endedAtMs = endedAtMs, checkedAtMs = 1L,
    )

    @Test fun `the digest says Trial until, Trial ended or Membership inactive from the cached account`() {
        val cloudPrefs = cloudPrefsWithKey()
        val now = System.currentTimeMillis()
        val until = now + 3 * DAY_MS
        writeRecord(cloudPrefs, trialUntil(until))
        assertEquals(
            "Free trial until " + CooldownTimeLabel.format(ctx, until, now),
            RootSettingsViewModel(app).state.value.cloudSummary,
        )

        writeRecord(cloudPrefs, ended(SOURCE_TRIAL, now - DAY_MS))
        assertEquals("Trial ended", RootSettingsViewModel(app).state.value.cloudSummary)
        writeRecord(cloudPrefs, ended("kofi", now - DAY_MS))
        assertEquals("Membership inactive", RootSettingsViewModel(app).state.value.cloudSummary)
        writeRecord(cloudPrefs, ended(null))
        assertEquals("nothing ever ended", "Membership inactive", RootSettingsViewModel(app).state.value.cloudSummary)
    }

    /** A record the server wrote as owing the current terms: the digest says
     *  so and the tint is muted (the account is not admitted until they are
     *  accepted), from the seed and from the observed record alike; the
     *  Accepted check after the acceptance lights the tint again and hands
     *  the digest back to the switches it turned on. */
    @Test fun `the digest says Terms not accepted for a record owing them, under a muted tint`() {
        val cloudPrefs = cloudPrefsWithKey()
        val now = System.currentTimeMillis()
        writeRecord(cloudPrefs, trialUntil(now + 3 * DAY_MS).copy(termsRequired = true))
        val seeded = RootSettingsViewModel(app)
        assertEquals("Terms not accepted", seeded.state.value.cloudSummary)
        assertFalse("seeded: not admitted, muted", seeded.state.value.cloudAdmitted)

        writeRecord(cloudPrefs, trialUntil(now + 3 * DAY_MS))
        val vm = RootSettingsViewModel(app)
        assertTrue(vm.state.value.cloudAdmitted)
        writeRecord(cloudPrefs, PtCloudAccount(email = "player@example.com", active = true, termsRequired = true, checkedAtMs = 2L))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("the record is observed", "Terms not accepted", vm.state.value.cloudSummary)
        assertFalse("observed: muted", vm.state.value.cloudAdmitted)

        PtCloudService.onStoredKeyChecked(PtCloudTestSupport.KEY, PtCloudService.accountGeneration, KeyCheck.Accepted("kofi", null))
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("accepted: accent again", vm.state.value.cloudAdmitted)
        assertEquals("both switches on: the pitch", "Server-grade OCR and translation", vm.state.value.cloudSummary)
    }

    /** The standing moves with time for a trial: an active trial whose end
     *  has passed reads as ended, never "Trial until" a date gone by. A
     *  lease's passed end says nothing (the next payment's lease is the
     *  server's to tell), so the digest keeps a member's silence; and the
     *  tint stays lit for both, since the account is admitted until the
     *  server says not (Codex adversarial review, 2026-10-29). */
    @Test fun `the digest reads a trial whose end has passed as ended, and a lease's passed end as nothing`() {
        val cloudPrefs = cloudPrefsWithKey()
        val now = System.currentTimeMillis()
        writeRecord(cloudPrefs, trialUntil(now - DAY_MS))
        var vm = RootSettingsViewModel(app)
        assertEquals("Trial ended", vm.state.value.cloudSummary)
        assertTrue("the words are the clock's; the admission is the server's", vm.state.value.cloudAdmitted)
        writeRecord(cloudPrefs, trialUntil(now - DAY_MS).copy(source = "kofi"))
        vm = RootSettingsViewModel(app)
        assertEquals("Off", vm.state.value.cloudSummary)
        assertTrue(vm.state.value.cloudAdmitted)
    }

    @Test fun `the digest is unchanged without an account record, with a member's, or one with no source or no end`() {
        val cloudPrefs = cloudPrefsWithKey()
        val now = System.currentTimeMillis()
        val cases = listOf(
            null,
            trialUntil(now + 3 * DAY_MS).copy(source = "kofi"),
            trialUntil(now + 3 * DAY_MS).copy(source = null),
            trialUntil(now + 3 * DAY_MS).copy(entitledUntilMs = null),
        )
        for (account in cases) {
            writeRecord(cloudPrefs, account)
            assertEquals("$account", "Off", RootSettingsViewModel(app).state.value.cloudSummary)
        }
        // And the switches still name the routes beside such a record.
        Prefs(ctx).ptCloudTranslateEnabled = true
        assertEquals("Translation only", RootSettingsViewModel(app).state.value.cloudSummary)
    }

    @Test fun `the digest follows a write of the account record`() {
        val cloudPrefs = cloudPrefsWithKey()
        val vm = RootSettingsViewModel(app)
        assertEquals("Off", vm.state.value.cloudSummary)

        writeRecord(cloudPrefs, ended(SOURCE_TRIAL))
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("the record is observed", "Trial ended", vm.state.value.cloudSummary)

        writeRecord(cloudPrefs, null)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("Off", vm.state.value.cloudSummary)
    }

    @Test fun `a record without a key shows nothing of it`() {
        val cloudPrefs = PtCloudTestSupport.prefs(ctx)
        PtCloudService.installForTest(CooldownState(null, PtCloudService.ID), PtCloudConfig(cloudPrefs))
        writeRecord(cloudPrefs, ended(SOURCE_TRIAL))
        assertEquals("Server-grade OCR and translation", RootSettingsViewModel(app).state.value.cloudSummary)
    }

    /** No pref signal carries the clock, so a resume's refresh recomputes
     *  the cell. Here the settings the service reads change under the
     *  ViewModel with no pref written (a config whose key does not decrypt
     *  on the JVM is installed), which only refresh() can see. */
    @Test fun `refresh recomputes the cloud digest`() {
        val cloudPrefs = cloudPrefsWithKey()
        writeRecord(cloudPrefs, ended(SOURCE_TRIAL))
        val vm = RootSettingsViewModel(app)
        assertEquals("Trial ended", vm.state.value.cloudSummary)

        PtCloudService.installForTest(CooldownState(null, PtCloudService.ID), PtCloudConfig(Prefs(ctx)))
        vm.refresh()

        assertEquals("Server-grade OCR and translation", vm.state.value.cloudSummary)
    }

    /** The capture digest names the reader captures go to: the cloud while
     *  its OCR switch is on (the selection, whatever the key or network), else
     *  the device engine; and that pref moves it, where the rest of the
     *  digest is polled. */
    @Test fun `capture summary names the cloud while its OCR switch is on`() {
        val vm = RootSettingsViewModel(app)
        val device = vm.state.value.captureSummary
        assertFalse(device.startsWith(PtCloudService.DISPLAY_NAME))

        Prefs(ctx).ptCloudOcrEnabled = true
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.state.value.captureSummary, vm.state.value.captureSummary.startsWith(PtCloudService.DISPLAY_NAME + " → "))

        Prefs(ctx).ptCloudTranslateEnabled = true
        Prefs(ctx).ptCloudOcrEnabled = false
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals("the translation switch does not name it", device, vm.state.value.captureSummary)
    }

    @Test fun `appearance digest is theme mode + accent name`() {
        val s = RootSettingsViewModel(app).state.value.appearanceSummary
        assertTrue(s.startsWith("System")) // default theme mode
        assertTrue(s.endsWith("Aqua"))     // default accent
    }

    private companion object {
        const val DAY_MS = 24L * 60 * 60 * 1000
    }
}

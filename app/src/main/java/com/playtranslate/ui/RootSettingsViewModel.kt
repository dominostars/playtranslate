package com.playtranslate.ui

import android.app.Application
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.playtranslate.AnkiManager
import com.playtranslate.OverlayMode
import com.playtranslate.Prefs
import com.playtranslate.R
import com.playtranslate.capturableDisplays
import com.playtranslate.cloud.PtCloudAccount
import com.playtranslate.cloud.PtCloudService
import com.playtranslate.language.ChineseScriptVariant
import com.playtranslate.language.HintTextKind
import com.playtranslate.language.SourceLangId
import com.playtranslate.language.SourceLanguageProfiles
import com.playtranslate.ocr.registry.OcrModelManager
import com.playtranslate.ocr.registry.ocrLabel
import com.playtranslate.translation.Cooldownable
import com.playtranslate.translation.TranslationBackend
import com.playtranslate.translation.TranslationBackendRegistry
import com.playtranslate.audio.localaudio.LocalAudioStore
import com.playtranslate.audio.online.OnlineTtsService
import com.playtranslate.tts.TtsEngine
import com.playtranslate.tts.TtsVoiceLabels
import com.playtranslate.tts.VoiceChoice
import com.playtranslate.yomitan.YomitanDataStore
import com.playtranslate.yomitan.YomitanDictionaryStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

/** Field separator shared by every cell digest ("System · Teal"). */
private const val SEP = " · "

/** Compose the ("online", "offline") translation digests from a backend list:
 *  the highest-priority **usable, non-cooling-down** backend on each side + a
 *  "+" per additional, or [none]. Degraded fallbacks (ML Kit) are excluded, and
 *  a backend in an active cooldown at [now] is skipped — matching the waterfall,
 *  so the digest never advertises a service translations won't actually use.
 *  Pure (no singleton / Context) → unit-testable; the VM passes the live
 *  [TranslationBackendRegistry.orderedBackends] + the pair + the clock. */
internal fun translationDigest(
    backends: List<TranslationBackend>,
    source: String,
    target: String,
    none: String,
    now: Long,
): Pair<String, String> {
    val active = backends.filter {
        !it.isDegradedFallback && it.isUsable(source, target) && !it.isCoolingDown(now)
    }
    val (online, offline) = active.partition { it.requiresInternet }
    fun digest(list: List<TranslationBackend>) =
        if (list.isEmpty()) none else list.first().displayName + "+".repeat(list.size - 1)
    return digest(online) to digest(offline)
}

/** True when a [Cooldownable] backend is in an active cooldown at [now] — the
 *  same gate the waterfall uses (it skips `unavailableUntil() > now`), so the
 *  digest reflects what would actually run. */
private fun TranslationBackend.isCoolingDown(now: Long): Boolean {
    val until = (this as? Cooldownable)?.unavailableUntil()
    return until != null && until > now
}

/** The capture overlay-mode label resource for [mode] + the source language's
 *  [hintKind]: hint mode shows Furigana/Pinyin only when the language actually
 *  has that layer; otherwise (incl. a stale FURIGANA mode on a no-hint language)
 *  it reads "Translation". Pure → unit-testable. */
@StringRes
internal fun overlayModeLabelRes(mode: OverlayMode, hintKind: HintTextKind): Int =
    (if (hintKind == HintTextKind.NONE) OverlayMode.TRANSLATION else mode).labelRes(hintKind)

/**
 * The digest under the settings page's Text-to-speech cell: what speaks.
 * "engine · voice" for a device voice, "service · voice" for a voice
 * service's, [noEngine] when nothing can speak yet, nothing while that is
 * still being found out. When an android.db file of recordings is loaded,
 * [recordingsLoaded] (the words that say so) comes first: the file is asked
 * before any voice.
 */
internal fun ttsCellSummary(
    cell: RootSettingsViewModel.TtsCell,
    noEngine: String,
    recordingsLoaded: String?,
): String? {
    val voice = when (cell) {
        RootSettingsViewModel.TtsCell.Loading -> null
        is RootSettingsViewModel.TtsCell.Available ->
            cell.engineLabel?.let { "$it · ${cell.voiceLabel}" } ?: cell.voiceLabel
        RootSettingsViewModel.TtsCell.NoEngine -> noEngine
    }
    return listOfNotNull(recordingsLoaded, voice).joinToString(" · ").ifEmpty { null }
}

/**
 * Root Settings drill-down state, projected from [Prefs] + live system state.
 *
 * Scope (Stage 6, "right-sized"): this VM owns the state-dependent CONFIGURE
 * cells, their status **digests** (the hub-cell summary lines), and the
 * language names. The power card / capture-lifecycle surface and the stale-pack
 * update card are deliberately NOT here — they project live system state with
 * no pref to observe and stay imperative + resume-driven in [SettingsRenderer].
 *
 * Two state channels:
 *  - **Reactive** — names + the Hotkeys / Appearance / Cloud digests re-derive
 *    from `Prefs.observe` (all their inputs are prefs), so an accent change,
 *    hotkey edit or cloud switch shows with no onResume catch-up.
 *  - **Polled** — the Translation digest (real backend *usability* — installed
 *    models + keys + pair, not just toggles), the Capture digest (display set /
 *    OCR availability / overlay mode), the Anki cell + deck/card-type, and the
 *    TTS engine + voice. [refresh] re-reads them on resume; their inputs change
 *    on sub-pages or at the system level, so resume is the catch-up point.
 */
class RootSettingsViewModel(app: Application) : AndroidViewModel(app) {

    /** Anki CONFIGURE cell: the get-app → grant → navigate conditional. */
    sealed interface AnkiCell {
        /** AnkiDroid not installed — tapping opens the Play Store listing. */
        object GetApp : AnkiCell
        /** Installed but the API permission isn't granted — tap requests it. */
        object GrantAccess : AnkiCell
        /** Installed + granted — tap opens [AnkiSettingsActivity]; the digest
         *  shows the chosen deck + card type. */
        data class Navigate(val deckName: String, val cardName: String) : AnkiCell
    }

    /** TTS CONFIGURE cell. A tap opens the voice page in every state. */
    sealed interface TtsCell {
        /** Engine availability not resolved yet (async check in flight). */
        object Loading : TtsCell
        /** The game language has a voice: the digest is "engine · voice"
         *  for a device voice, "service host · voice" for a voice service's.
         *  [engineLabel] is null when that name can't be read. */
        data class Available(val engineLabel: String?, val voiceLabel: String) : TtsCell
        /** No usable engine, and the language's voice is not a voice
         *  service's: nothing can speak yet. */
        object NoEngine : TtsCell
    }

    data class UiState(
        val sourceName: String,
        val targetName: String,
        /** Translation digest halves, each "Name", "Name+", or "None". The
         *  renderer prefixes them with the cloud / cloud-off glyphs. */
        val translationOnline: String,
        val translationOffline: String,
        val hotkeysSummary: String,
        /** Ask CONFIGURE cell digest: how many saved questions the Ask
         *  section offers ([askDigest]). */
        val askSummary: String,
        val appearanceSummary: String,
        val captureSummary: String,
        val anki: AnkiCell,
        val tts: TtsCell,
        /** Whether an android.db file of recordings is loaded
         *  ([LocalAudioStore.isImported]): the TTS cell's digest says so
         *  ahead of the voice ([ttsCellSummary]), since a loaded file speaks
         *  before any voice does. */
        val recordingsLoaded: Boolean,
        /** PlayTranslate Cloud CONFIGURE cell digest (debug builds only): the
         *  pitch while no key is saved and while both switches are on, else
         *  "Off" or the one route that is on ([cloudDigest]). */
        val cloudSummary: String,
        /** Whether the account is admitted ([PtCloudConfig.admitted]: a
         *  usable client key saved, its trial or membership not ended, and
         *  no acceptance of the current terms owed). True lights the cell's
         *  chip (an accent rim and a breathing glow on the accent glyph,
         *  SettingsRenderer.HubCell.lit), whatever the switches say. False
         *  mutes the cell's icon: the subtitle is then the pitch (no key) or
         *  the reason ("Trial ended", "Membership inactive", "Terms not
         *  accepted"), so the icon is what says the service is not in play. */
        val cloudAdmitted: Boolean,
        /** Yomitan CONFIGURE cell digest: import prompt when empty,
         *  dictionary count otherwise. Null until the first [refresh]
         *  resolves it (subtitle hidden). */
        val yomitanSummary: String? = null,
        /** Installed Yomitan dictionaries with no ingested rows (post-schema-
         *  bump). Non-zero swaps the cell digest for the warning treatment. */
        val yomitanOutdatedCount: Int = 0,
    )

    private val prefs = Prefs(app)

    private val _state = MutableStateFlow(seed())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        // Names + the Hotkeys / Appearance / Cloud digests react to their
        // backing prefs (source/target language, hotkey edits, accent/theme,
        // the cloud switches, key and account record). observe() seeds
        // on collect, so this also covers first render. The Translation digest
        // is polled in refresh() instead — it depends on non-pref state
        // (installed models, keys), so a pref signal can't carry it.
        viewModelScope.launch {
            prefs.observe(
                Prefs.KEY_SOURCE_LANG, Prefs.KEY_TARGET_LANG, Prefs.KEY_TARGET_CHINESE_VARIANT,
                Prefs.KEY_QUICK_TILE_ADDED, Prefs.KEY_HOTKEY_TRANSLATION, Prefs.KEY_HOTKEY_FURIGANA,
                Prefs.KEY_HOTKEY_TRANSLATION_TAP, Prefs.KEY_HOTKEY_FURIGANA_TAP,
                Prefs.KEY_HOTKEY_CAPTURE_TAP, Prefs.KEY_HOTKEY_CHANGE_GAME_LANGUAGE_TAP,
                Prefs.KEY_HOTKEY_TAP_TO_LOOKUP_TAP,
                Prefs.KEY_THEME_MODE, Prefs.KEY_ACCENT_NAME,
                Prefs.KEY_PT_CLOUD_OCR_ENABLED, Prefs.KEY_PT_CLOUD_TRANSLATE_ENABLED,
                Prefs.KEY_PT_CLOUD_CLIENT_KEY, Prefs.KEY_PT_CLOUD_ACCOUNT,
                Prefs.KEY_ASK_PRESETS,
            ).collect {
                _state.value = _state.value.copy(
                    sourceName = resolveSourceName(),
                    targetName = resolveTargetName(),
                    hotkeysSummary = hotkeysDigest(),
                    askSummary = askDigest(),
                    appearanceSummary = appearanceDigest(),
                    cloudSummary = cloudDigest(),
                    cloudAdmitted = PtCloudService.config.admitted,
                    // Names the cloud while its OCR switch is on, so that
                    // pref moves it too; the rest of it stays polled.
                    captureSummary = captureDigest(),
                )
            }
        }
    }

    /** Re-poll the state no pref signal carries: the Translation digest (real
     *  backend usability — installed models / keys / pair support), the Anki
     *  permission + deck/card, the TTS engine + voice, and the Cloud digest,
     *  whose account standing moves with the clock (a trial's end passing),
     *  with the icon's tint and lit chip beside it. Called on resume. */
    fun refresh() {
        val (online, offline) = translationDigests()
        _state.value = _state.value.copy(
            anki = resolveAnkiCell(),
            translationOnline = online,
            translationOffline = offline,
            captureSummary = captureDigest(),
            cloudSummary = cloudDigest(),
            cloudAdmitted = PtCloudService.config.admitted,
            // Loaded and removed on the voice page, which this is the
            // return from.
            recordingsLoaded = LocalAudioStore.isImported(getApplication()),
        )
        // The async writers below MUST resolve their value BEFORE touching
        // _state and write via update{}: `_state.value = _state.value.copy(
        // tts = resolveTtsCell())` reads the receiver, THEN suspends — any
        // state written during the suspension (e.g. the Yomitan digest
        // racing a slow cold-start TTS engine check) gets clobbered by the
        // stale snapshot on resume.
        viewModelScope.launch {
            val tts = resolveTtsCell()
            _state.update { it.copy(tts = tts) }
        }
        viewModelScope.launch {
            val count = YomitanDictionaryStore.load(getApplication()).dictionaries.size
            val outdated = YomitanDataStore.outdatedDictIds(getApplication()).size
            val summary = yomitanDigest(count)
            _state.update { it.copy(yomitanSummary = summary, yomitanOutdatedCount = outdated) }
        }
    }

    private fun seed(): UiState {
        val (online, offline) = translationDigests()
        return UiState(
            sourceName = resolveSourceName(),
            targetName = resolveTargetName(),
            translationOnline = online,
            translationOffline = offline,
            hotkeysSummary = hotkeysDigest(),
            askSummary = askDigest(),
            appearanceSummary = appearanceDigest(),
            captureSummary = captureDigest(),
            anki = resolveAnkiCell(),
            tts = TtsCell.Loading,
            recordingsLoaded = LocalAudioStore.isImported(getApplication()),
            cloudSummary = cloudDigest(),
            cloudAdmitted = PtCloudService.config.admitted,
        )
    }

    // ── Ask digest ────────────────────────────────────────────────────────

    /** "N saved questions": the questions the Ask section offers, the
     *  built-in ones the user kept and their own
     *  ([com.playtranslate.ask.AskPresets]). */
    private fun askDigest(): String {
        val count = com.playtranslate.ask.AskPresets.ordered(getApplication(), prefs).size
        return getApplication<Application>().resources
            .getQuantityString(R.plurals.settings_ask_summary, count, count)
    }

    // ── Translation digest ────────────────────────────────────────────────

    /** Wraps the pure [translationDigest] with the live registry + the same
     *  source/target the waterfall uses (CaptureService): the source's
     *  translationCode (not the raw stored code) + the target lang. So an
     *  enabled online backend still missing the key it requires, or Bergamot
     *  with no installed model for this pair, is correctly NOT advertised —
     *  `isUsable` is the gate (a provider that takes no key is usable keyless). */
    private fun translationDigests(): Pair<String, String> =
        translationDigest(
            TranslationBackendRegistry.orderedBackends(),
            SourceLanguageProfiles[prefs.sourceLangId].translationCode,
            prefs.targetLang,
            str(R.string.settings_digest_none),
            System.currentTimeMillis(),
        )

    // ── Hotkeys digest ────────────────────────────────────────────────────

    private fun hotkeysDigest(): String {
        val hintKind = SourceLanguageProfiles[prefs.sourceLangId].hintTextKind
        // The Translation category covers its hold (show), tap (auto-toggle),
        // one-shot capture, game-language and tap-to-lookup hotkeys — the
        // digest names the category, so any of the five being bound counts.
        // All five live under the Hotkeys page's Translations section.
        val hasTranslation =
            prefs.hotkeyTranslation.isNotEmpty() ||
                prefs.hotkeyTranslationTap.isNotEmpty() ||
                prefs.hotkeyCaptureTap.isNotEmpty() ||
                prefs.hotkeyChangeGameLanguageTap.isNotEmpty() ||
                prefs.hotkeyTapToLookupTap.isNotEmpty()
        // A leftover furigana hotkey from a prior language must not surface when
        // the current source has no hint layer — matches the Hotkeys page hiding
        // that section for HintTextKind.NONE.
        val hasHint = (prefs.hotkeyFurigana.isNotEmpty() || prefs.hotkeyFuriganaTap.isNotEmpty()) &&
            hintKind != HintTextKind.NONE
        val hintLabel = str(
            if (hintKind == HintTextKind.PINYIN) R.string.settings_hotkeys_pinyin
            else R.string.settings_hotkeys_furigana,
        )
        val translationLabel = str(R.string.settings_hotkeys_translation)
        val hotkeys = when {
            hasTranslation && hasHint -> "$translationLabel, $hintLabel"
            hasTranslation -> translationLabel
            hasHint -> hintLabel
            else -> str(R.string.settings_hotkeys_none)
        }
        // "Add tile" only when it's actionable: the add flow is API 33+
        // (StatusBarManager.requestAddTileService), and once the tile is added
        // there's nothing left to prompt — so it drops from the digest.
        val showAddTile = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !prefs.quickTileAdded
        return if (showAddTile) str(R.string.settings_hotkeys_tile_add) + SEP + hotkeys else hotkeys
    }

    // ── Appearance digest ─────────────────────────────────────────────────

    private fun appearanceDigest(): String {
        val mode = str(
            when (prefs.themeMode) {
                ThemeMode.SYSTEM -> R.string.pt_theme_mode_system
                ThemeMode.LIGHT -> R.string.pt_theme_mode_light
                ThemeMode.DARK -> R.string.pt_theme_mode_dark
            },
        )
        return mode + SEP + str(prefs.accent.displayName)
    }

    // ── PlayTranslate Cloud digest ────────────────────────────────────────

    /** "No key", "Off", "OCR and translation", "Translation only" or "OCR
     *  only": whether a call would have a key to send (without one the
     *  switches are shown off and disabled, whatever is stored), then the
     *  two switches as the service's settings read them
     *  ([PtCloudService.config], both already false outside debug builds).
     *  With a key, the account's standing comes first ([cloudStandingDigest]).
     *  All prefs, so it is observed, and polled on resume too, since the
     *  standing moves with the clock. */
    /** The pitch names both routes, so it serves the no-key cell (the sell,
     *  since the cell is the way to the page where the key goes) and the
     *  both-on cell alike (2026-10-25); the digest only departs from it
     *  to name the one route that is on, or to say both are off. */
    private fun cloudDigest(): String {
        val config = PtCloudService.config
        if (!config.hasKey) return str(R.string.settings_pt_cloud_summary_pitch)
        cloudStandingDigest(config.account)?.let { return it }
        return str(
            when {
                !config.anyEnabled -> R.string.settings_pt_cloud_summary_off
                config.ocrEnabled && config.translateEnabled -> R.string.settings_pt_cloud_summary_pitch
                config.translateEnabled -> R.string.settings_pt_cloud_summary_translation_only
                else -> R.string.settings_pt_cloud_summary_ocr_only
            },
        )
    }

    /** "Trial until {date}", "Trial ended", "Membership inactive" or "Terms
     *  not accepted", from the record kept beside the key
     *  ([PtCloudAccount.standing] now), never from the server; null for the
     *  standings the cell leaves to the switches: a membership, no details
     *  (no record, or one from a Worker that sent no account), and a trial
     *  with no end date. */
    private fun cloudStandingDigest(account: PtCloudAccount?): String? {
        if (account == null) return null
        val now = System.currentTimeMillis()
        return when (account.standing(now)) {
            PtCloudAccount.Standing.TRIAL -> account.entitledUntilMs?.let { until ->
                str(R.string.settings_pt_cloud_summary_trial, CooldownTimeLabel.format(getApplication(), until, now))
            }
            PtCloudAccount.Standing.TRIAL_ENDED -> str(R.string.settings_pt_cloud_summary_trial_ended)
            PtCloudAccount.Standing.INACTIVE -> str(R.string.settings_pt_cloud_summary_inactive)
            PtCloudAccount.Standing.TERMS_REQUIRED -> str(R.string.settings_pt_cloud_summary_terms_required)
            PtCloudAccount.Standing.MEMBER, PtCloudAccount.Standing.NO_DETAILS -> null
        }
    }

    // ── Capture digest (polled — live display / OCR state) ────────────────

    /** "[display →] OCR → mode": what the capture pipeline is set to do. Display
     *  is omitted single-screen, the display name when exactly one is selected,
     *  or "N Displays" for several. Live system state (display set, OCR
     *  availability), so it's recomputed in refresh(), not observed. */
    private fun captureDigest(): String {
        val ctx = getApplication<Application>()
        val parts = mutableListOf<String>()
        if (!Prefs.isSingleScreen(ctx)) {
            val ids = prefs.captureDisplayIds
            val displayPart = if (ids.size >= 2) {
                ctx.getString(R.string.settings_capture_displays_count, ids.size)
            } else {
                ids.firstOrNull()?.let { id ->
                    val dm = ctx.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
                    dm.capturableDisplays().firstOrNull { it.displayId == id }?.name
                }
            }
            if (displayPart != null) parts += displayPart
        }
        // The reader captures go to: PlayTranslate Cloud while its OCR switch
        // is on (the selection, as the quick menu's OCR row and picker show
        // it; whether a capture would reach it is the menu strip's question),
        // else the selected device engine. No-floor languages (e.g. Russian
        // on a 32-bit device) can resolve to no backend — omit the OCR label
        // rather than show a placeholder.
        if (PtCloudService.config.ocrEnabled) parts += PtCloudService.DISPLAY_NAME
        else OcrModelManager.selectedBackend(ctx, prefs.sourceLangId)?.let { parts += it.ocrLabel(ctx) }
        val hintKind = SourceLanguageProfiles[prefs.sourceLangId].hintTextKind
        parts += ctx.getString(overlayModeLabelRes(prefs.overlayMode, hintKind))
        return parts.joinToString(" → ")
    }

    // ── Anki / TTS (polled) ───────────────────────────────────────────────

    private fun resolveAnkiCell(): AnkiCell {
        val anki = AnkiManager(getApplication())
        return when {
            !anki.isAnkiDroidInstalled() -> AnkiCell.GetApp
            !anki.hasPermission() -> AnkiCell.GrantAccess
            else -> AnkiCell.Navigate(
                deckName = prefs.ankiDeckName.ifBlank { str(R.string.settings_anki_default) },
                cardName = prefs.ankiModelName.ifBlank { str(R.string.settings_anki_default) },
            )
        }
    }

    private suspend fun resolveTtsCell(): TtsCell {
        val ctx = getApplication<Application>()
        val lang = prefs.sourceLangId
        // The language's voice is a voice service's: the cell names the
        // service and the voice, whether or not the device has an engine.
        (prefs.voiceChoice(lang) as? VoiceChoice.Online)?.let { online ->
            return TtsCell.Available(OnlineTtsService.config(prefs)?.host, online.voice.name)
        }
        if (!TtsEngine.isEngineAvailable(ctx)) return TtsCell.NoEngine
        val voices = TtsEngine.voicesFor(ctx, lang)
        val voiceLabel = TtsVoiceLabels.titleFor(ctx, voices, prefs.ttsVoiceName(lang))
        return TtsCell.Available(TtsEngine.activeEngineLabel(ctx), voiceLabel)
    }

    // ── Language names ────────────────────────────────────────────────────

    private fun resolveSourceName(): String =
        SourceLangId.fromCode(prefs.sourceLang)?.displayName()
            ?: Locale.forLanguageTag(prefs.sourceLang)
                .getDisplayLanguage(Locale.getDefault())
                .replaceFirstChar { it.uppercase(Locale.getDefault()) }

    private fun resolveTargetName(): String =
        ChineseScriptVariant.targetDisplayName(
            prefs.targetLang,
            prefs.targetChineseVariant,
            Locale.forLanguageTag(prefs.targetLang),
        )

    // ── Yomitan digest ────────────────────────────────────────────────────

    private fun yomitanDigest(count: Int): String =
        if (count == 0) str(R.string.settings_yomitan_empty_summary)
        else getApplication<Application>().resources
            .getQuantityString(R.plurals.settings_yomitan_count_summary, count, count)

    private fun str(@StringRes id: Int, vararg args: Any): String =
        getApplication<Application>().getString(id, *args)
}

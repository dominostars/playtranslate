# German (values-de) localization review

Mechanical layer first: all `<xliff:g>` inner content, placeholders, `\n` / `\{\}` / `&lt;…&gt;` escapes, markup, and plural categories check out; the file uses „ " typographic quotes throughout, so there are no unescaped apostrophes. **No 🛑 findings.**

## Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| pack_upgrade_mandatory_message | ❌ | „Aktualisiere jetzt oder lösche **es**, um eine andere Sprache zu wählen." | „…oder lösche **das Paket**, um…" | "es" has no valid antecedent — the nearest noun is „die installierte Version" (feminine, would need „sie"); the actual referent is the language pack. As written, the destructive instruction is grammatically broken and ambiguous. |
| label_region_drag_hint | ❌ | „Ziehe die obere oder untere Kante oder die Mitte, um das gesamte Feld zu verschieben." | „Ziehe die obere oder untere Kante, oder ziehe die Mitte, um das gesamte Feld zu verschieben." | The DE merges all three drag targets under "moves the whole box". In the EN, the repeated "drag" scopes "to move the whole box" to the middle only; edges resize. The current DE actively misinstructs. |
| onboarding_a11y_title, mp_overlay_permission_title | ⚠ | „Über anderen Apps **anzeigen**" | „Über anderen Apps **einblenden**" | Android's German system wording for this permission screen is „Über anderen Apps einblenden". These dialogs send the user to that exact screen — the title should match verbatim. (Body prose in onboarding_a11y_body / mp_overlay_permission_message can keep „angezeigt werden".) |
| settings_capture_interval_hint | ⚠ | „Mindestens <xliff>%1$s</xliff> Sekunden." | „Mindestens <xliff>%1$s</xliff> Sek." | When the minimum is exactly "1" (the documented example), „Mindestens 1 Sekunden" is wrong number agreement. The abbreviation doesn't inflect, so it's safe for 0,5 / 1 / 2. |
| lang_setup_requires_64bit_msg | ⚠ | „…erfordert ein 64-Bit-Gerät, **was dieses Gerät nicht ist**." | „…erfordert ein 64-Bit-Gerät – dieses Gerät ist keines." | Direct calque of "which this device isn't"; reads as machine translation. |
| tts_no_engine_dialog_message | ⚠ | „Installiere eine – oder aktiviere sie, falls dein Gerät bereits eine Engine hat, in den Android-Einstellungen." | „Installiere eine – oder aktiviere sie in den Android-Einstellungen, falls dein Gerät bereits eine hat." | „in den Android-Einstellungen" dangles after the inserted falls-clause; the verb bracket is stretched past readability. |
| tr_service_offline_footer | ⚠ | „…können sehr langsam und **belastend** sein" | „…können sehr langsam sein und das Gerät stark belasten" | "taxing" means resource-heavy here; bare „belastend" reads as emotionally burdensome. |
| anki_content_flag_vocabulary_desc, anki_content_flag_sentence_desc, anki_content_flag_targeted_sentence_desc | ⚠ | „bei **Sendungen** im Wortmodus" / „bei **Satzsendungen**" | „beim Senden im Wortmodus" / „beim Senden von Satzkarten" | „Sendung" means broadcast/parcel; „Satzsendungen" is genuinely confusing. The nominalized infinitive is the natural rendering of "sends". |
| settings_show_overlay_icon | ⚠ | „**Zum** schwebenden Symbol" | „**Auf dem** schwebenden Symbol" | This is an informational header over the gesture list (gestures performed *on* the icon). „Zum…" reads like a navigation cell ("go to the floating icon"). |
| hymt_legal_message | ⚠ | „Indem du auf **Zustimmen** tippst" | „Indem du auf „Ich stimme zu" tippst" | The button (hymt_legal_agree) is labeled „Ich stimme zu – Hunyuan aktivieren". In an attestation, the referenced control name should match the actual button. Everything else is faithful: §5(b) kept, EU/UK/Südkorea enumeration intact, „versicherst und garantierst" carries the affirm-and-warrant force. |
| settings_header_ocr | ⚠ | „Bild zu Text (OCR)" | „Texterkennung (OCR)" | „Bild zu Text" is a calque; „Texterkennung" is the standard German term and already used in lang_setup_requires_64bit_msg („Die Texterkennung für…"). |
| target_pack_migration_title, target_pack_migration_message, anki_section_description | ⚠ | „Definitionen **in** Spanisch" / „Karteikarten **in** Englisch" | „Definitionen **auf** Spanisch" / „Karteikarten **auf** Englisch" | For content in a language, idiomatic German is „auf <Sprache>"; „in <Sprache>" reads like a school subject. Works with the bare language-name placeholder. |
| translate_button_prefix_translate, translate_button_prefix_reload | ⚠ | composed: „Übersetzen Vollbild" / „Neu laden Vollbild" | „Übersetzen:" / „Neu laden:" | The code joins prefix + space + region label; verb-first „Übersetzen Vollbild" is not grammatical German. Since the order is code-fixed, a trailing colon is the practical fix. |
| nav_settings | ⚠ | „Einstellungen" (8sp bottom-bar label) | verify on device; no good shorter standard term | 13 chars at 8sp next to Auto/Pause/Bereiche is the highest truncation risk in the file. German has no accepted short form for Settings — if it clips, prefer auto-shrink/marquee over a nonstandard word. |
| floating_menu_btn_capture_region | 💬 | „Aufnahme-\nbereich" | keep; verify at 9sp/54dp | Top line „Aufnahme-" is 9 glyphs vs EN „Capture" 7 — likely fits, but it's the two-line button the checklist calls out; worth one on-device look. |
| onboarding_notif_body | 💬 | „dass Apps, die im Hintergrund laufen, während sie aktiv sind, eine Benachrichtigung … anzeigen" | „dass Apps, die im Hintergrund laufen, eine Benachrichtigung in der Statusleiste anzeigen, solange sie aktiv sind" | Grammatical, but the stacked insertions force a re-read. |
| anki_content_section_flag | 💬 | „Kartentyp-**Kennzeichen**" | „Kartentyp-**Markierungen**" | The four items under this header all call themselves „…-Markierung (x)"; the header should use the same word. |
| btn_clear | 💬 | „Löschen" | „Leeren" | "Clear" (wipe a field on the Anki sheet) currently shares its label with destructive "Delete" („Löschen" in pack_upgrade_button_delete, settings_ocr_delete_confirm); „Leeren" disambiguates. |
| crash_dialog_title | 💬 | „PlayTranslate ist **zuvor** abgestürzt" | „PlayTranslate ist kürzlich abgestürzt" | „zuvor" without a reference point is stilted. |
| tts_no_engine_row_subtitle | 💬 | „Keine **Sprach-Engine** verfügbar" | „Keine Sprachausgabe-Engine verfügbar" | Everywhere else TTS engine = „Sprachausgabe-Engine" (tts_no_engine_dialog_message, tts_language_unsupported_unknown_engine_message). |
| tts_voices_section_header | 💬 | „<xliff>%1$s</xliff>-STIMMEN" → „JAPANISCH-STIMMEN" | „STIMMEN FÜR <xliff>%1$s</xliff>" | The hyphen compound with an uppercased language name is readable but clunky as a section header. |
| anki_long_press_footer | 💬 | „zur <xliff>anki</xliff>-Kartenerstellungsseite bringt" | „zur Kartenerstellungsseite von <xliff>anki</xliff> bringt" | Bolting a German compound onto the (source-lowercase) brand inside the xliff block looks off; repositioning the whole block is allowed and cleaner. |
| hint_region_name | 💬 | „z. B. Dialogfeld" | „z. B. Textbox" | „Dialogfeld" is the established term for an OS dialog window; gamers call the in-game element Textbox/Dialogbox. |
| accessibility_dialog_message, overlay_icon_a11y_required_message | 💬 | „Einstellungen → Bedienungshilfen → **Installierte Apps**" | „Heruntergeladene Apps" | Stock Android's German accessibility list names the section „Heruntergeladene Apps". The EN source has the same drift ("Installed apps"), so this is an upstream note, not a translation error. |
| anki_settings_get_ankidroid_title | 💬 | „AnkiDroid kostenlos bei Google Play **erhalten**" | „…kostenlos bei Google Play **laden**" | „erhalten" for "Get" is stiff; the sibling string settings_anki_get_app_summary already says „Lade … herunter". |
| settings_overlay_mode_subtitle | 💬 | „bei der **Halten-Vorschau**" | „bei der Vorschau durch Gedrückthalten" | Ad-hoc compound for "hold-to-preview" doesn't parse on first read. |
| cd_toggle_inline_furigana | 💬 | „**Integriertes** Furigana ein-/ausschalten" | „Inline-Furigana ein-/ausschalten" | „Integriert" is the established translation of "built-in" (and is used that way in settings_ocr_note_builtin); "inline" is the standard loanword. |
| a11y_required_enhanced_message | 💬 | „um das **Erlebnis der automatischen Übersetzung** zu verbessern" | „um die automatische Übersetzung zu verbessern" | "experience" calque; German drops it naturally. |
| anki_sort_field_empty | 💬 | „führen … zu **Duplikat-Ablehnungsfehlern**" | „führen dazu, dass die Karte beim Senden als Duplikat abgelehnt wird" | Triple compound is technically parseable but heavy for an error message. |
| word_detail_stroke_abbr | 💬 | „Str." | verify pill width; consider „STR" | Source says the pill fits three glyphs; „Str." is four and lowercase reads as the „Straße" abbreviation out of context. |

## Verdicts

- **Register consistency:** clean — informal lowercase `du/dein/dir/dich` throughout, no `Sie` anywhere, imperatives consistently du-form.
- **Terminology consistency:** good — Stapel/Kartentyp, Bereich, Bildschirmaufnahme, Sprachpaket, Tastenkürzel, Sprachausgabe, Bedienungshilfen, getaktetes Netzwerk, herunterladen/löschen all map 1:1; only minor drift ("Get"→erhalten/laden, Kennzeichen/Markierung, Sprach-Engine).
- **Android-settings wording:** mostly matches (Bedienungshilfen ✓, Schnelleinstellungen ✓, „getaktet" ✓, „Eingeschränkte Einstellungen zulassen" ✓); the overlay permission should be „Über anderen Apps einblenden", and the accessibility nav path inherits the source's "Installed apps" drift.
- **Plurals:** clean — all three `<plurals>` (Bedeutung/Bedeutungen, Zeichen, Treffer) are correct for German one/other.
- **Grammar around placeholders:** strong overall („Das 1,2 GB große Modell", „1,2 GB sind frei" all agree); two real defects: pack_upgrade_mandatory_message pronoun and „Mindestens 1 Sekunden".
- **Truncation risk:** Auto/Pause/Bereiche fine; „Einstellungen" at 8sp and „Aufnahme-\nbereich" at 9sp need one on-device check.
- **Legal text:** faithful and conservative — §5(b), the EU/UK/Südkorea enumeration, and the affirm-and-warrant force all intact; only the „Zustimmen"-vs-„Ich stimme zu" button-name mismatch to align.
- **Overall:** **fix-then-ship** — fix the two ❌ items and the system-wording/legal-button ⚠ items; the rest is polish on an otherwise genuinely natural, consistent translation.

---

# Delta review — 2026-06-23 sync (+29 keys)
Scope: Anki pitch/frequency content options, OpenAI custom base URL, Yomitan multi-file import + auto-update, Anki audio picker. Mechanical layer re-verified programmatically (analyzer 0/0; placeholder parity; plural CLDR sets; processDebugResources BUILD SUCCESSFUL) — no 🛑.

## Findings (delta)
| name | severity | current | suggested | note |
|---|---|---|---|---|
| anki_content_frequency_values_desc | 💬 | „…jeder **Häufigkeitswörterbuch-Wert** für das hervorgehobene Wort…“ | „…jeder **Wert aus den Häufigkeitswörterbüchern**…“ | Triple noun-stack for "frequency-dictionary value" is parseable but the heaviest compound in the set. The sibling anki_content_frequency_harmonic_desc renders the same concept more lightly as „Wörterbuch-Häufigkeiten“. Optional. |
| yomitan_import_summary_more | 💬 | one: „+<xliff>%1$d</xliff> **weiterer**“ | „+<xliff>%1$d</xliff> weiterer **Eintrag**“ (or keep) | Appended after an elided name list (e.g. „JMdict, +1 weiterer“). The masculine „weiterer“ silently agrees with an elided masc. noun (Eintrag/Name) and reads fine in context; standalone it's slightly bare. „other“ form „+%1$d weitere“ is clean. Acceptable as-is; flagged only for the elision assumption. |

## Clean areas (delta)
- **du-register:** clean across all 29 — every imperative is du-form (`Verwende https://`); no `Sie`/`Ihr`/`Ihre` anywhere (grep-verified on the exact target lines). Matches the file's established informal register.
- **Quotes:** all field-name and option-name citations use „ “ typographic quotes (`„PitchPosition“`, `„Frequency“`, `„FreqSort“`, `„FrequencySort“`, `„FrequenciesStylized“`, `„PAOverride“`); zero raw apostrophes, so no escaping needed.
- **Terminology — 1:1 with the rest of the file:** Tonhöhenakzent (= yomitan_category_pitch_accent), Häufigkeit/Häufigkeitsliste (= yomitan_category_frequency, anki_content_frequency*), Wörterbuch/Wörterbücher (file-wide), Import/importieren (= yomitan_importing_*, yomitan_io_error_*), `hervorgehobene(s) Wort` (matches all sibling anki_content_*_desc), Sprachausgabe for the TTS audio source (= settings_cell_tts / tts_no_engine_* / anki_content_*_audio_desc), Erweitert for "Advanced", Benutzerdefiniert(e) for "Custom" (= llm_backend_model_custom_entry), „Keine Ergebnisse“ for "No results" (= lang_search_no_results, dictionary_status_no_results), Stapel preserved for deck in neighbors. No drift introduced.
- **"Couldn't"/failure patterns:** consistent with the file's house style — `audio_error_loading` „Konnte nicht geladen werden“ mirrors word_detail_more_examples_error and the `konnte nicht … werden` family (anki_translation_error, dictionary_status_error); `yomitan_import_summary_title_none` „Import nicht möglich“ and `yomitan_import_summary_failed` „Fehlgeschlagen“ align with yomitan_io_error_title „Import fehlgeschlagen“.
- **"Loading…":** `audio_loading` „Wird geladen…“ and `yomitan_importing_progress` „… wird importiert…“ follow the dominant passive-`wird`-…-`-t` progress idiom used by llm_model_picker_loading, anki_deck_picker_loading, install_downloading_*, etc. Ellipsis character preserved.
- **Plurals / dative:** `yomitan_import_summary_count` correct — other: „<xliff>%1$d</xliff> von <xliff>%2$d</xliff> **Wörterbüchern** importiert.“ (dative plural after „von“ ✓); one (fires when total = 1): „… von <xliff>%2$d</xliff> **Wörterbuch** importiert.“ (neuter dative singular, no inflection ✓). `yomitan_import_summary_more` carries both German one/other with correct weiterer/weitere split. Both `<xliff:g>` spans byte-identical to EN.
- **Placeholder grammar:** `llm_backend_base_url_invalid` keeps the literal `https://`/`http://` tokens verbatim and reads naturally („Verwende https:// – http:// ist nur für eine lokale oder LAN-Adresse zulässig“); `yomitan_importing_progress` „%1$d von %2$d wird importiert…“ reads correctly with real counts (noun deliberately omitted, matching the EN comment, so no agreement trap); the summary-line `: %1$s` strings are clean colon-prefix constructions.
- **Short-label truncation:** the audio-picker section headers (`audio_source_tts_name` „Sprachausgabe“ 13 ch, `audio_source_commons_name` brand, `audio_no_results`/`audio_loading`/`audio_error_loading` cell text) and `audio_source_picker_title` „Audio“ are section headers / full-width cells, not the tiny bottom-bar labels — no clipping risk. `llm_backend_advanced_header` „Erweitert“ (9 ch) and `yomitan_auto_update_label` „Automatische Updates“ are card/group headers with room. „Benutzerdefinierte URL“ (Custom URL row label) is long but a standard full-width row label.
- **`Example:` / quoted-field-name rule:** honored — `anki_content_pitch_position_desc` keeps `Beispiel: 0,2` verbatim (sample untranslated, only the lead-in „Beispiel:“ localized), and all brand-template field names („PitchPosition“, „FreqSort“, „FrequenciesStylized“, …) are left in their original English inside the typographic quotes. Brands Lapis/JPMN/Wikimedia Commons/OpenAI untranslated.
- **Overall (delta):** **ship** — no 🛑/❌/⚠️; two 💬 nits only, both optional. The 29 new keys are natural, du-consistent, and reuse the file's established terminology verbatim.

---

# Delta review — 2026-07-14 sync (174 keys)

Scope: the 170 newly translated + 4 changed-English keys (History/translation log, LLM prompt editor, in-app updater, game-audio trim, single-app capture, OCR picker, the 38 `misc_*` dictionary tags).

**Mechanical layer — verified programmatically, no 🛑.** All 174 keys present, none extra; every `%1$s`/`%2$s`/`%d` present and matching EN; all `<xliff:g>` spans byte-identical to EN including `id`/`example`; `\n` preserved in `floating_menu_capture_screen`; no unescaped `'`/`"`; `<plurals>` = one/other (German CLDR); XML parses. The bare in-prose keyword tokens (`{N}`, `{source}`, `{source_code}`, `{target}`, `{target_code}`, `{text}`, `{strings}`, `{context}`) are byte-identical Latin in every string that carries them. The only EN↔DE `&amp;` delta is `update_dialog_download` ("Download & install" → „Herunterladen und installieren“) — correct German, not a lost escape.

## Findings (delta)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| history_clear_menu, history_clear_confirm_title | ❌ | „Verlauf **löschen**“ / „Gesamten Verlauf **löschen**?“ | „Verlauf **leeren**“ / „Gesamten Verlauf **leeren**?“ | **"Clear" collapsed into "Delete", against a committed precedent.** This file already distinguishes them: `btn_clear` = „Leeren“ and `dictionary_clear_query` = „Leeren“ (both applied from the previous review round), while Delete = „löschen“. The glossary mandates Clear stay distinct from deleting one entry — yet on the History screen the danger row „Verlauf löschen“ (wipes everything) and the per-entry action `history_action_delete` = „Löschen“ (one row) now share a verb, on two destructive actions with very different blast radius. „Verlauf leeren“ is standard German (cf. Firefox „Chronik leeren“) and the word is already in the file. **Leave `history_clear_confirm_message` („…werden … gelöscht.“) alone** — that describes the *effect*, and EN says "deleted" there too. |
| floating_menu_capture_screen | ⚠️ | „Vollbild-\naufnahme“ | „Bildschirm\naufnehmen“ | Three problems, none of them width (it fits — see Truncation below). (1) **„Vollbild“ already means *fullscreen*** in this very delta: `error_single_app_not_fullscreen` = „…sobald die App wieder **im Vollbild** läuft“. Reusing it for "the whole screen" muddles two different concepts. (2) The file's established capture noun is **„Bildschirmaufnahme“** (`error_capture_blocked_secure` „blockiert die **Bildschirmaufnahme**“; committed `region_overlay_drag_instruction` „**Bildschirmaufnahmen**“). (3) **It breaks the button's own two-state parallel:** this is the *same* button as committed `floating_menu_btn_capture_region` = „Aufnahme-\nbereich“, and the head noun flips as the label swaps in place — region state ends in „…bereich“ (a region), screen state ends in „…aufnahme“ (a capture). EN keeps them parallel (Capture Region / Capture Screen). The suggested form uses the established noun + verb, matches the verb-phrase register of `floating_menu_edit_region` („Bereich bearbeiten“), and needs no mid-compound hyphen break. **Companion fix (outside the delta, but this is the drift):** `floating_menu_btn_capture_region` → „Bereich\naufnehmen“, making the pair parallel again. |
| settings_debug_log_trace | ⚠️ | „Trace des Übersetzungs**protokolls** aufzeichnen“ | „Trace des Übersetzungs**verlaufs** aufzeichnen“ | **Terminology collision.** In the *same* Settings → Debug list, „Protokoll“ already means *debug log*: `settings_debug_show_detection_log` = „Erkennungs**protokoll** anzeigen“, `settings_debug_log_pinhole` / `_log_grouping` = „… **protokollieren**“, `settings_debug_export_logs_title` = „**Protokolle** exportieren“. So „Übersetzungsprotokoll“ reads as *the debug log of translations*. But EN "translation-log" is the **History** subsystem, which this file calls **„Verlauf“** (`history_screen_title`, `settings_cell_history`). Debug-only string, so low blast radius — but it is a straight collision between two established terms. |
| misc_informal | ⚠️ | „Informell“ | „Salopp“ | **A gloss of English, not a German usage label.** German lexicography's register ladder is *umgangssprachlich → salopp → derb → vulgär*; there is no „informell“ label, and in ordinary German „informell“ means *unofficial* („informelle Gespräche“). „Salopp“ is the real Duden label for exactly this slot and is instantly read as a register tag. Cluster stays fully distinct: **Umgangssprachlich / Salopp / Familiär / Slang**. Trade-off to note: it drops the surface pairing with `misc_formal` = „Formell“ — cosmetic only, since the two never contrast on one word and are not a glossary cluster. |
| misc_dated | ⚠️ | „Veraltend“ | „Altmodisch“ | **The one-letter-neighbour question, answered: semantically right, but a genuine readability bug as rendered.** Duden does use *veraltet* (obsolete) / *veraltend* (dated) as distinct labels, so this is not a mistranslation. But the tags render as a single 12.5sp **italic** `" · "`-joined run (not as separate chips — see below), so a reader is distinguishing „Veraltend“ from `misc_obsolete` = „Veraltet“ by one terminal *d* in small italic type — and the audience is JA/ZH/KO *learners*, not lexicographers. „Altmodisch“ is exactly what the EN source comment glosses it as (`<!-- Misc tag: dated — old-fashioned. -->`), is unmistakable at a glance, and keeps the obsolescence cluster four-way distinct: **Archaisch / Veraltet / Altmodisch / Historisch**. (Keeping „Veraltend“ is defensible if strict Duden fidelity is preferred — flagging it as the judgment call it is.) |
| settings_yomitan_empty_summary | ⚠️ | „**Importiere** Wörterbücher, um die Wortsuche zu verbessern“ | „**Wörterbücher importieren**, um die Wortsuche zu verbessern“ | Imperative in a *cell subtitle*. Every sibling subtitle in the delta is an infinitive/declarative — `history_toggle_subtitle` „Aufgenommene Sätze … **speichern**“, `anki_game_audio_row_subtitle` „Die letzten Minuten … **behalten**, damit…“. The imperative also mis-signals that the row *is* the import action; it only opens the Yomitan hub. |
| update_unknown_sources_message | ⚠️ | „…erlaube PlayTranslate **auf dem Einstellungsbildschirm, der sich öffnet,** App-Updates zu installieren.“ | „…erlaube PlayTranslate **auf dem folgenden Einstellungsbildschirm die Installation von App-Updates**.“ | Garden-path sentence: the relative clause is wedged between the dative object and the infinitive complement, stretching „erlaube PlayTranslate … zu installieren“ across eight intervening words. Grammatical, but it forces a re-read and reads like MT. Rest of the string is fine. |
| llm_prompt_warning_title | 💬 | „**Prüfe** diesen Prompt“ | „**Diesen Prompt prüfen**“ | Imperative as a dialog *title*; German titles are conventionally noun/infinitive phrases. Its sibling `llm_prompt_invalid_title` is a statement („Dieser Prompt kann nicht gespeichert werden“), so the two dialogs currently disagree on form. |
| settings_ocr_use_manga_subtitle | 💬 | „…und kann nicht allein **arbeiten**“ | „…und **funktioniert nicht allein**“ | „arbeiten“ (to work, as a *person* works) is odd for software; German says *funktionieren*. |
| llm_prompt_advisory_foreign_token | 💬 | „…wird von diesem Prompt **nicht gefüllt und als wörtlicher Text gesendet**.“ | „…wird von diesem Prompt nicht gefüllt und **daher** als wörtlicher Text gesendet.“ | One „wird“ governs two participles with „nicht“ before the first, so the negation can momentarily be read as scoping over both ("is not filled *and not sent*"). „daher“ fixes the scope and supplies the causal link EN implies. |
| stream_kind_prompt_title | 💬 | „Welche **Freigabe**option hast du gewählt?“ | „Welche Option hast du gewählt?“ | Two nouns for one concept inside one dialog: the title says „Freigabe“, while its own body says „…was **geteilt** wurde“ and both buttons say „…**teilen**“. The buttons are deliberately AOSP wording, so the title should bend to them. Dropping the modifier is cleanest — the body already establishes the subject. |
| update_error_install_launch | 💬 | „Das Installationsprogramm konnte nicht geöffnet werden.“ | „Der **System-Installer** konnte nicht geöffnet werden.“ | Drops EN's "**system** installer", losing the cue that the failing component is Android's, not PlayTranslate's. |
| misc_humble | 💬 | „Bescheiden“ | „Demütig“ | „bescheiden“ colloquially means *lousy / poor* in German („die Aussicht war bescheiden“), so on an italic tag row it can momentarily read as a quality judgement **on the word**. „Demütig“ is the standard German gloss for 謙譲語 (Demutsform / Bescheidenheitssprache), has no second reading, and is shorter. Honorific cluster stays distinct: Ehrerbietig / Demütig / Höflich. (`misc_honorific` = „Ehrerbietig“ is precise but rare/literary; „Respektvoll“ would be more current. Optional.) |
| misc_nonstandard | 💬 | „Nicht standardsprachlich“ (24 ch) | keep — or „Nichtstandard“ if a shorter tag is wanted | Called out for measurement: it is the longest tag in the set (2.4× EN) **but it cannot truncate** (see below), and „nicht standardsprachlich“ is the literal Duden label — i.e. correct, not a defect. Its only cost is pushing the tag row to wrap one line earlier. Shorten only if the tag row's line count is being optimised. |

## Truncation — measured against the render code, not estimated

The German failure mode does **not** materialise in this delta. I read the render sites rather than guessing, and every surface the brief named is either wrapping or self-sizing:

- **The 38 `misc_*` tags are not chips.** `renderMiscText` (`ui/MiscLabels.kt`) joins them with `" · "` into **one string**, rendered by `buildMiscRow` (`ui/WordDefinitionsView.kt:269`) as a plain italic 12.5sp `TextView`, `MATCH_PARENT` × `WRAP_CONTENT`, with **no `maxLines`, no `ellipsize`, no `singleLine`** — identically in `WordAnkiReviewSheet` (:1046) and `WordDetailBottomSheet`; `MagnifierLens` passes `showMisc = false` and never shows them at all. **They wrap; they cannot be cut off.** So „Nicht standardsprachlich“ (24 ch) and „Umgangssprachlich“ (17 ch) are safe, and the real cost of a long label is one extra wrapped line, not a truncated word. *(Note for the docs: `l10n-language-parameters.md` describes these as "short chips … width-constrained" — that is not what the code does, and it drove at least one wrong prior on this review. Worth correcting.)*
- **`probe_initializing`** — safe by construction. `StreamKindProbe.onMeasure` sets the view width to `labelPaint.measureText(labelText) + 2 * labelPadding`; the chip **self-sizes to the localized string** (the code comment says so explicitly: *"Width is MEASURED from the localized string — every locale fits exactly"*). „Initialisierung…“ needs no shortening.
- **`floating_menu_capture_screen`** — **fits at full size.** The primary button gives the label a 66dp text column (78dp button − 2 × 6dp padding), `maxLines = 2`, and `fitLabel` shrinks 11sp → 8.5sp in 0.5sp steps only if the longest *unbreakable run* overflows. The explicit `\n` supplies the two lines; the longest run, „aufnahme“, is ≈50dp at 11sp — comfortably inside 66dp, so `fitLabel` never has to shrink. The suggested „Bildschirm\naufnehmen“ also fits (longest run „aufnehmen“ ≈56dp), and even if a glyph-width estimate is off, the failure mode is a graceful 0.5sp shrink, never a clip. This also **closes the open 💬 on `floating_menu_btn_capture_region`** from the previous round ("verify at 9sp/54dp"): the column is 66dp with auto-shrink, so „Aufnahme-\nbereich“ was never at risk.
- **`service_llm_badge`** = „LLM“ — unchanged from EN, `wrap_content` in all three layouts. Zero risk.
- **`tr_service_status_*`, `service_account_required*`, `tr_service_key_tail_fmt`, `llm_backend_preset_custom`** — all `wrap_content`/`match_parent` with no `ellipsize` (`item_online_service.xml`, `item_add_online_service.xml`). „Kein Internet, Nutzung kann nicht geprüft werden“ (47 ch) and „Benutzerdefiniert“ (17 ch) wrap rather than clip.

## Clean areas (checked, no findings)

- **Register:** `du` throughout, zero formal address. The four capitalised „Sie“ hits in the file are all 3rd-person feminine pronouns (die Übersetzung / die Berechtigung / die Benachrichtigung); three are committed+reviewed precedent, and the delta's `error_single_app_not_fullscreen` („**Sie** wird fortgesetzt“ = die Übersetzung) follows it — the finite verb `wird` disambiguates it from formal *Sie werden* immediately. Not a defect.
- **The `misc_*` clusters are all four-way distinct** and use real Duden labels, not English glosses: offensiveness **Abwertend / Beleidigend / Vulgär / Diskriminierend**; obsolescence **Archaisch / Veraltet / Veraltend / Historisch**; informality **Umgangssprachlich / Informell / Familiär / Slang**; honorifics **Ehrerbietig / Bescheiden / Höflich**. Genuine Duden labels used throughout: *abwertend, veraltet, veraltend, umgangssprachlich, familiär, scherzhaft, ironisch, dichterisch, lautmalerisch, selten, verhüllend*→euphemistisch. Two calls I checked and **endorsed**: `misc_figurative` = „**Bildlich**“ (not Duden's „übertragen“ — correctly avoids colliding with *transmit*), and `misc_sarcastic` = „**Ironisch**“ (a real Duden label; „sarkastisch“ is not). `misc_kana_only`/`misc_kanji_only` keep the kana/kanji loanwords ✓; `misc_yojijukugo` = „Vier-Zeichen-Idiom“ describes rather than romanizes ✓.
- **`Stapel` (deck) collision avoided.** `llm_prompt_row_batch_*` / `llm_prompt_kw_count_desc` use **„Batch“**, not „Stapel“ — correct, since „Stapel“ = Anki deck in 8 committed strings. Deliberate and right.
- **`ocr_source_label` mirrors its sibling exactly.** „**Erkannt von** %1$s“ against committed `translation_source_label` „**Übersetzt von** %1$s“ — same participle + *von* + engine structure, which is precisely what the glossary asks for.
- **Remove vs Delete kept apart** as EN does: services are *entfernt* (`tr_service_remove_confirm` „Entfernen“, `tr_service_delete_cd` „Dienst entfernen“, `tr_service_remove_title_fmt`), entries and models are *gelöscht* (`history_action_delete`, `settings_ocr_disable_delete`). `tr_service_remove_message` correctly uses both verbs in one sentence.
- **The MangaOCR disable dialog matches its committed siblings verbatim.** `settings_ocr_disable_manga_title` = „MangaOCR **deaktivieren**?“ follows the committed „X deaktivieren?“ pattern (bergamot/qwen/gemma/hymt); `settings_ocr_disable_delete` = „Modell löschen“ is byte-identical to `bergamot_disable_delete`/`qwen_mnn_disable_delete`/`hymt_disable_delete`; `settings_ocr_disable_manga_msg` reuses the committed phrasing „…behalten oder löschen, um Speicherplatz freizugeben“.
- **Other terminology, all 1:1 with the committed file:** „Anbieter“ (Provider — matches `tr_service_order_footer`), „Übersetzungsdienst(e)“ (matches `settings_cell_translation_services`), „Bereich“ (region — matches `nav_regions`/`region_picker_editing_title`/`cd_delete_region`), „Overlays“ (matches `settings_overlay_mode_title`), „Verlauf“ (History — one noun across `settings_cell_history`/`history_screen_title`/`history_toggle_title`), „aufnehmen/Aufnahme“ as the single capture verb (per the glossary's "Captured" rule), „Sprachausgabe“ (TTS), „getaktetes Netzwerk“ (metered), „zuschneiden“ + „Auswahl“ (Trim / selection, consistent across all `game_audio_trim_*`), „Prompt“ as the single LLM-template noun.
- **Grammar around placeholders — read with real values dropped in:** „OpenAI entfernen?“, „PlayTranslate wird aktualisiert“, „Downloadgröße: 128 MB“, „(230 MB erforderlich)“, „Heute: 12.345 Tokens“, „Erkannt von PaddleOCR“, „Das heruntergeladene Modell (68 MB) behalten oder löschen…“, „3 Wörterbücher importiert“, „Auto-Furigana“ / „Auto-Pinyin“. All agree in case, gender and number. `tr_service_remove_title_fmt` and `floating_menu_panel_open_app` correctly **move the whole `<xliff:g>` span to the front** so the German verb lands final — no article or case suffix is ever attached to a runtime value.
- **Hotkey family is parallel:** „Gedrückt halten, um X anzuzeigen“ (hold) vs „Tippen, um X zu starten/stoppen“ (tap), with the hyphenated „Auto-%1$s“ compound sidestepping any article-agreement trap when `%1$s` = Furigana / Pinyin / Bopomofo.
- **Plurals:** `settings_yomitan_count_summary` is correct for German — one „1 **Wörterbuch** importiert“, other „3 **Wörterbücher** importiert“, and *other* also carries 0 („0 Wörterbücher importiert“ ✓).
- **AOSP share-scope buttons** (`stream_kind_share_one_app` / `_entire_screen`) left alone per the brief. „Gesamten Bildschirm teilen“ matches AOSP German; if anyone has a German device handy, `_share_one_app` is worth one look — AOSP's own string may read „Eine einzelne App teilen“ — but that is an AOSP-match question, not an EN-match one, and is explicitly out of scope here.
- **Overall (delta):** **fix-then-ship.** One ❌ (the Clear/Delete collapse — a free fix, the right word is already in the file), then the two terminology collisions (`floating_menu_capture_screen`, `settings_debug_log_trace`) and the two `misc_*` label calls. The remaining 174-key body is natural, du-consistent, and reuses the committed file's terminology with real discipline — the `Batch`/`Stapel` and `Bildlich`/`Übertragen` avoidances in particular show the translator was checking for collisions.

---

# Delta review round 2 — 2026-07-14

Fresh, independent re-derivation of the 174 delta keys in the **corrected** file. Primary target: regressions introduced by round 1's 15 edits.

**Mechanical layer re-verified _after_ the edits — no 🛑.** This matters: round 1's mechanical pass ran on the pre-fix file. Re-run on the current file, all 174 keys are present with no extras; every `%1$s`/`%2$s`/`%d` matches EN; all `<xliff:g>` spans are byte-identical to EN including `id`/`example`; every bare `{keyword}` token (`{N}`, `{source}`, `{source_code}`, `{target}`, `{target_code}`, `{text}`, `{strings}`, `{context}`) is byte-identical Latin; `\n` preserved in `floating_menu_capture_screen`; no unescaped `'`/`"`; `<plurals>` = one/other; XML parses. **The edits broke nothing mechanical.**

## Findings (round 2)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| game_audio_trim_use_tts | ❌ | „Stattdessen Sprachausgabe verwenden“ (273.3dp button) | „Sprachausgabe“ (121.9dp) — or „Stattdessen TTS“ (128.2dp) | **The primary confirm is unreachable in German. Measured, not estimated — see the section below.** This label alone eats 273dp of a 336dp budget and shoves `game_audio_trim_save` („Auswahl verwenden“) off the right edge: on a **360dp** phone Save's left edge lands at **x=348dp** — **7% of the button on screen, label entirely gone, a 12dp touch target**; on **411dp**, x=381dp — **17% visible, label gone**. The user can only reach the two *decline* buttons. Both suggestions restore Save to **100% visible with its label intact at 411dp**. „Sprachausgabe“ is preferred: it is the file's established TTS noun (`settings_cell_tts`, `audio_source_tts_name`, ×10) and is the *same width* as the acronym variants. Dropping "instead" follows the sanctioned **pt-BR** precedent (`"Usar TTS"`). ⚠️ **This is a mitigation, not the fix — the layout is the real bug (see below); 360dp cannot be rescued by any string.** |
| misc_informal | ❌ | „Salopp“ | „Informell“ (revert) | **Regression introduced by round 1.** Three problems. (1) **Asymmetric fix.** Round 1's rationale was Duden fidelity — „informell“ is not a Duden *Stilschicht*. True, but neither is **„Formell“** (Duden's would be *gehoben*/*bildungssprachlich*), and `misc_formal` was left untouched. The set is therefore now half-Duden, half-gloss, and the reader loses the **Formal ⇄ Informal** pole pair that the EN source comments make explicit (`<!-- Misc tag: informal register. -->` / `<!-- …formal register. -->`). (2) **It inverts a tier.** On the Duden ladder *umgangssprachlich → salopp → derb → vulgär*, „salopp“ sits **below** „umgangssprachlich“ = `misc_colloquial`. So the tag now asserts "coarser than colloquial" — but the source comments put them at the same level (`misc_colloquial` = "casual/everyday speech"; there is no ordering in `MiscVocabulary`). A learner reads a severity that isn't in the data. (3) „Informell“ is current, standard German in exactly this domain — DaF/language pedagogy says „formelle und informelle Sprache“ routinely. Reverting keeps the cluster four-way distinct: **Umgangssprachlich / Informell / Familiär / Slang**. |
| error_capture_blocked_secure | ⚠️ | „…– **die aufgenommene App** blockiert die Bildschirmaufnahme.“ | „…– **die App im Vordergrund** blockiert die Bildschirmaufnahme.“ | **Regression introduced by round 1.** The change was directionally right — EN's "this app" is genuinely ambiguous (could be read as PlayTranslate) — but the replacement is self-contradictory: *"the **captured** app blocks screen **capture**"*. It also over-claims: the emitter (`ReconcilerLiveMode.kt:360`, sustained-black-frame path) fires in **whole-screen** capture too, where nothing was captured "as an app", so the phrasing quietly re-opens the ambiguity it was meant to close. „Die App im Vordergrund“ is precise, has no paradox, and is true in both capture modes. |
| settings_debug_log_trace | 💬 | „Trace des **Übersetzungsverlaufs** aufzeichnen“ | „Trace des **Textverlaufs** aufzeichnen“ | The fix worked — grep confirms „Protokoll“ is now *exclusively* the debug-log sense (Erkennungsprotokoll, protokollieren, Protokolle exportieren, App-Protokolle) and „Verlauf“ *exclusively* the History sense. **No collision remains.** Residual: it coins a **third** German noun for one subsystem, where the file already has „Verlauf“ (`history_screen_title`, `settings_cell_history`) and „Textverlauf“ (`history_toggle_title`, `history_empty_off`). The code comment calls it the "translation-log validation feed", i.e. the History recorder — so „Textverlauf“ names it exactly and ties the debug row to the user-facing noun. Debug-only, hence 💬; EN drifts the same way ("translation-log" vs "text history"). |
| stream_kind_prompt_title | 💬 | „Welche Option hast du gewählt?“ | „Was hast du geteilt?“ | The fix correctly killed the Freigabe/teilen noun-verb clash, but the title now names no subject at all — it leans entirely on the body. „Was hast du geteilt?“ restores the anchor *and* reuses the body's own verb („…was **geteilt** wurde“) and the buttons' („…**teilen**“), so all three agree on one word. |
| probe_initializing | 💬 | „Initialisierung…“ | „Wird initialisiert…“ | The only progress string in the whole file that breaks the house `wird …`-passive idiom — 13 of the other 14 ellipsis strings use it („Wird übersetzt…“, „Text wird erkannt…“, „Stapel werden geladen…“, „Modelle werden geladen…“, „Wird nachgeschlagen…“ …). Round 1 established the chip **self-sizes to the localized string** (`StreamKindProbe.onMeasure`), so the extra width is free. |
| settings_llm_context_subtitle | 💬 | „Nur online. **Gibt** Online-LLM-Übersetzern die letzten Zeilen…“ | „Nur online. **Online-LLM-Übersetzer bekommen** die letzten Zeilen…“ | Round-1 miss, made conspicuous by round 1's own fix. Having normalised `settings_yomitan_empty_summary` to the infinitive, this is now the **only finite-verb subtitle in the file** (0 of the other 27 `*_subtitle`/`*_summary` strings use the elided-subject 3rd person). It is also one letter from the du-imperative „**Gib**“, so it can momentarily read as a typo. An explicit subject removes both problems and keeps the declarative sense. |

## The `game_audio_trim` button row — measured

`activity_game_audio_trim.xml`, bottom bar: `LinearLayout`, `padding=12dp`, `gravity=center_vertical`, no scroll, no ellipsize, children `[btnTrimUseTts] 4dp [btnTrimNoAudio] [Space weight=1] [btnTrimSave]`. Buttons are `wrap_content` `MaterialButton`s: the two secondaries are `Widget.Material3.Button.TextButton` (**12+12dp** padding), the confirm inherits `materialButtonStyle` → `Widget.Material3.Button` (**24+24dp** padding). All three carry AppCompat's **88dp `minWidth`** floor and `android:textAllCaps="false"`. Label typescale = `?attr/textAppearanceLabelLarge` → **14sp**, letterSpacing 0.00714em; the theme's `android:fontFamily="sans-serif"` overrides the M3 medium weight, so it renders **Roboto Regular**. Widths below are HarfBuzz-shaped against real Roboto at 14sp, fontScale 1.0. (Roboto Medium moves every number by <1% and changes no conclusion.)

| element | German | width |
|---|---|---|
| row padding | 12 + 12 | 24.0dp |
| `game_audio_trim_use_tts` | „Stattdessen Sprachausgabe verwenden“ | text 249.3 → **button 273.3dp** |
| margin | | 4.0dp |
| `game_audio_trim_no_audio` | „Kein Audio“ | text 67.8 → **button 91.8dp** |
| `game_audio_trim_save` | „Auswahl verwenden“ | text 126.2 → **button 174.2dp** |
| **TOTAL ROW** | | **567.3dp** |

**567dp of content — 1.58× a 360dp screen, 1.38× a 411dp screen.**

**Is `game_audio_trim_save` reachable? No — on both.** The `Space(weight=1)` collapses to 0 under overflow (`LinearLayout` clamps a negative weight share), and children are laid out left→right from `paddingLeft`, so the confirm is what falls off the end:

| screen | laid-out row | Save left edge | Save visible | label |
|---|---|---|---|---|
| **360dp** | 534.2dp (`no_audio` is crushed to 58.7dp by LinearLayout's sequential `AT_MOST`) | **x = 348.0** | **12.0 / 174.2dp — 7%** | **entirely off-screen** |
| **411dp** | 567.3dp | **x = 381.1** | **29.9 / 174.2dp — 17%** | **entirely off-screen** |

At 360dp the confirm is a **12dp-wide unlabelled sliver** — a quarter of the 48dp minimum touch target. The German user cannot save a trim; only the two decline paths (`use_tts`, `no_audio`) are reachable.

**Root cause is the layout, not German.** Two facts fix the blame:
1. **English overflows too** — the EN row is **375.7dp**, over a 360dp screen by 15.7dp (there it only clips Save's trailing corner, so it reads as fine).
2. **The structural floor is 382.0dp** — 24dp padding + three buttons at their 88dp `minWidth` + the confirm's 48dp padding. **At 360dp, no string in any language can make this row fit.** A locale fix cannot close this; the row needs weights + `ellipsize`, a wrapping/flex container, or the confirm moved to its own line.

**What the string lever buys** (`save` unchanged at „Auswahl verwenden“):

| `game_audio_trim_use_tts` | row | 360dp | 411dp |
|---|---|---|---|
| „Stattdessen Sprachausgabe verwenden“ (current) | 567.3 | 7% visible, label cut | 17% visible, label cut |
| „Sprachausgabe verwenden“ | 488.1 | 33%, cut | 63%, cut |
| **„Stattdessen TTS“** | 422.2 | 71%, cut | **100%, label OK** |
| **„Sprachausgabe“** ← recommended | 415.9 | 75%, cut | **100%, label OK** |

If the layout genuinely cannot change, a second lever exists: shortening the confirm to „Übernehmen“ (128.4dp) *together with* „Sprachausgabe“ brings the row to **370.1dp** — it **fits outright at 411dp**, and at 360dp Save is 100% visible with its label fully readable (the 10dp overflow eats only the row's right padding). That breaks the „Auswahl abspielen“ / „Auswahl verwenden“ pair, so it is a fallback, not a recommendation.

## Regression checks the brief asked for — all clear

- **Does „leeren“ now collide with anything? No.** Four hits in the whole file, all Clear-semantics: `btn_clear` „Leeren“, `dictionary_clear_query` „Leeren“, and the two fixed History keys. „löschen“ remains exclusively Delete (`history_action_delete`, `settings_ocr_disable_delete`, `pack_upgrade_button_delete`). The Clear/Delete split round 1 restored is intact, and `history_clear_confirm_message` correctly still says „gelöscht“ (it describes the *effect*; EN says "deleted" too). ✔
- **Does „Verlauf“ now mean two things? No.** It is never used in German's other sense (course/progression). And the fix fully drained the collision it was aimed at: „Protokoll“ is now *only* the debug log. ✔ (One residual — the third compound „Übersetzungsverlauf“ — is filed 💬 above.)
- **Are the 38 `misc_*` labels still mutually distinct? Yes — verified programmatically.** Zero duplicates, so `renderMisc`'s `.distinct()` collapses nothing. Zero labels contain the `" · "` join separator. The one-letter-neighbour hazard round 1 targeted is **gone**: an edit-distance sweep over all 703 pairs finds no pair within distance 2 except „Nur Kana“/„Nur Kanji“ (inherent to the source, transparent to a JA learner). The four clusters remain readable: offensiveness **Abwertend / Beleidigend / Vulgär / Diskriminierend**; obsolescence **Archaisch / Veraltet / Altmodisch / Historisch**; honorifics **Ehrerbietig / Demütig / Höflich**; informality — see the ❌ above.

## Round-1 fixes re-derived and endorsed

- **`history_clear_menu` / `history_clear_confirm_title` → „leeren“** ✔ correct and collision-free (above).
- **`misc_dated` → „Altmodisch“** ✔ The right call. It kills the „Veraltend“/„Veraltet“ one-letter neighbour at 12.5sp italic *and* preserves the tier (altmodisch is milder than veraltet, which is what "dated" vs "obsolete" means). Contrast this with `misc_informal`, where the same instinct inverted a tier.
- **`misc_humble` → „Demütig“** ✔ Distinct, no second reading (unlike „bescheiden“ = *lousy*), and apt for 謙譲語 (self-lowering).
- **`settings_yomitan_empty_summary` → infinitive** ✔ Matches the house style — 0 of 28 `*_subtitle`/`*_summary` strings in the file are imperatives except `settings_anki_get_app_summary` (already logged in the first review).
- **`update_unknown_sources_message`** ✔ Garden path gone. „erlaube PlayTranslate **auf dem folgenden Einstellungsbildschirm** die Installation von App-Updates“ is a standard Mittelfeld order (dative → locative adverbial → accusative).
- **`update_error_install_launch` → „Das System-Installationsprogramm…“** ✔ Restores EN's "**system** installer" cue, and „Installationsprogramm“ is better German than round 1's suggested anglicism „Installer“.
- **`llm_prompt_advisory_foreign_token` → „…und **daher** als wörtlicher Text gesendet“** ✔ Negation scope fixed.
- **`llm_prompt_warning_title` → „Diesen Prompt prüfen“** ✔ German titles take the infinitive, not the imperative. It still differs in *form* from `llm_prompt_invalid_title` (a statement) — but so does EN, and the difference encodes the real distinction: a soft warning you can override vs a hard block.
- **`settings_ocr_use_manga_subtitle` → „funktioniert nicht allein“** ✔.
- **`floating_menu_capture_screen` → „Bildschirm\naufnehmen“** ✔ correct in itself — **but it is half of a two-string fix.** `FloatingIconMenu.kt:623-624` confirms this is the *same button* swapping its label, and the other state, `floating_menu_btn_capture_region` = „Aufnahme-\nbereich“, is committed and out of this delta's scope. Shipping the fix alone leaves the button's two states non-parallel (verb phrase ⇄ noun) where EN keeps them parallel. **Not re-filed** — round 1 already logged the companion („Bereich\naufnehmen“). Flagged only as a shipping dependency: apply both, or neither.

## Also clean (re-checked independently)

- **Register:** `du` throughout. A scan of the delta for `Sie`/`Ihr`/`Ihnen` returns exactly one hit — `error_single_app_not_fullscreen`'s „**Sie** wird fortgesetzt“ (= die Übersetzung), where the finite `wird` rules out formal address. No new formal address introduced by the edits.
- **On/Off:** `settings_cell_history_summary_on`/`_off` = „An ·“/„Aus ·“ matches the committed `capture_lifecycle_state_on`/`_off` („An“/„Aus“) exactly. ✔
- **„Screenshot“** in `ocr_picker_message` matches the file (8 uses; „Bildschirmfoto“ 0). ✔
- **Plurals:** `settings_yomitan_count_summary` correct at every band — 0 → „0 Wörterbücher importiert“ (*other*), 1 → „1 Wörterbuch importiert“ (*one*), 3 → „3 Wörterbücher importiert“. ✔
- **`{strings}` vs `{text}`:** rendering both as „Text(e)“ is safe — they live in *different* prompts (batch vs translation) and the number tracks. Endorsed over „Phrase“, which in German carries the pejorative *empty phrase* reading.
- **Placeholders with real values:** „OpenAI entfernen?“, „Downloadgröße: 128 MB“, „(230 MB erforderlich)“, „Heute: 12.345 Tokens“, „Erkannt von PaddleOCR“, „Auto-Furigana“ all agree. `Locale.US` second-formatting in `GameAudioTrimActivity` means `game_audio_trim_duration` renders „2.4 s ausgewählt“ with a decimal *point* — noted once, per the brief; it is a code defect, not a locale one.
- **`btnTrimPlay`** („Auswahl abspielen“, 166dp) sits alone in a 264dp column — no risk. The bottom row is the only overflowing surface in the delta.

## Verdict (round 2)

**FIX FIRST.** 🛑 0 · ❌ 2 · ⚠️ 1 · 💬 4.

Round 1's edits were mechanically safe and mostly right — 10 of 15 re-derive cleanly, and the two collision checks the brief called out (`leeren`, `Verlauf`) are genuinely clean. Two of the fixes **regressed**: `misc_informal` → „Salopp“ (breaks the Formal/Informal pair and inverts a register tier) and `error_capture_blocked_secure` → „die aufgenommene App“ (self-contradictory, and false in whole-screen capture). Both are free reverts/rewordings.

The blocker is not a round-1 regression at all: **`game_audio_trim_use_tts` makes the trim screen's primary confirm unreachable in German on every mainstream phone width.** Shortening it is a mitigation that recovers 411dp; **360dp needs a layout change, which no locale can supply — English already overflows there too.**

## Delta review — 2026-07-25 sync (95 keys)

Scope: the 89 keys `scripts/l10n_diff.py` reported MISSING and the 6 it reported
MODIFIED against the `l10n-sync` baseline (`54809b6c`) — the camera tool, the file-import
tool, the slow-OCR rescue prompt, the PaddleOCR accurate/fast tier split, the manual
update check, the History capture + live-session cards, the accessibility-stuck alert,
the audio-recording row, and the capture standby state. Two orphans
(`settings_footer_version`, `settings_ocr_footer`) were deleted.

Two of the six MODIFIED keys — `capture_lifecycle_on_subtitle` and
`capture_lifecycle_off_subtitle` — were already carrying the current English meaning in
every locale; they flag only because the baseline tag has not advanced since 2026-07-14.
No change was needed. The other four (`game_screen_controls_title`,
`settings_ocr_use_manga_subtitle`, `yomitan_page_description`, `yomitan_importing_message`)
were genuinely stale and were re-translated.

Mechanical layer verified programmatically over the delta: every translatable EN key
present and no extras; placeholder multisets identical to EN; all `<xliff:g>` spans
byte-identical to EN; `<b>`, `\n`, `\{ \}`, `&lt;/&gt;/&amp;` counts match; no unescaped
quotes; `<plurals>` categories exactly one/other. `./gradlew :app:processDebugResources`
is green. **No 🛑 build-breaking issues.**

### Findings (delta) — all applied

| name | severity | was | now | why |
|---|---|---|---|---|
| `settings_ocr_note_mlkit` | ⚠️ | "Schnell, auch bei viel Text auf dem Bildschirm" | "Flott, auch bei viel Text auf dem Bildschirm" | The English comment forbids reusing the literal Fast tier label; the first pass reused «Schnell», the same word as `ocr_label_paddle_fast`, so the two rows read as the same tier sitting side by side in one list. |

### Clean areas (delta) — checked, no findings

Lowercase **du** throughout and never Sie — Wechsle, Du kannst, Dein Gerät, Schalte, Aktiviere, Füge, probiere, Tippe, wähle, geh näher, Überprüfe, Nutze, Importiere, Richte, Erlaube. (The `Sie` occurrences elsewhere in this file are the feminine pronoun — «Die Übersetzung … Sie wird fortgesetzt» — not formal address.) „ “ quotes in `a11y_stuck_message_xiaomi` and `settings_ocr_footer_guidance`. **Engine** was chosen for *engine* over Modul, because Modul/Modell is a genuine near-collision in German and the file already uses Modell for the downloadable OCR model (`settings_ocr_delete_msg`); **Tool** stays the tool word, matching the committed `settings_header_tools` = Tools. Both meet in `settings_ocr_delete_camera_import_note` and stay separable. **Standbild** for the camera freeze-frame keeps Screenshot free (`anki_group_screenshot`). Compounds kept readable rather than stacked (Dateiimport-Tool, Aufnahmebilder, Einstellungszahnrad). `image_import_no_text` reuses the committed `status_no_text` frame («Kein %1$s-Text … erkannt»). Autostart and „Keine Einschränkungen“ are the wordings the system settings show. Plurals one/other.

**Render constraints read, not guessed.** `capture_show_on_screen` renders through
`Text.PT.GroupHeader` (`textAllCaps`, `letterSpacing` 0.12) at 9sp in
`section_target.xml`, but the view is `wrap_content` in a row whose sibling label carries
`layout_weight="1"` — the label squeezes, this button never clips, so no accuracy was
traded for brevity. `capture_sliver_expand_hint` is `isSingleLine` but sits `WRAP` and
centred in a screen-wide sheet strip. `camera_region_remove` measures itself
`UNSPECIFIED` before placement (`CameraRegionUi`), so the pill grows to its text.
`image_import_no_text` / `camera_snapshot_no_text` locate the tappable language span by
the invisible FSI/PDI sentinels `markNoTextLanguage` injects, not by substring search, so
word order and a tight prefix are both safe.

### Verdict

**PASS.** One ⚠️ found and fixed, no ❌.

---

## Delta review 2026-08-04 (8 keys: one-tap card toasts, first-field guard, hide-translations toggle, waveform zoom hint)

Scope: `card_words_in_sentence`, `anki_added_sentence_success`, `anki_added_word_success`,
`game_audio_zoom_hint`, `anki_first_field_unmapped`, `anki_first_field_empty`,
`history_hide_translations_toggle_title`, `history_hide_translations_toggle_subtitle`.

Mechanical layer verified programmatically over the eight keys: all present, none extra;
every `<xliff:g>` span byte-identical to EN in inner content, `id` and `example`
(`field_name`/`Key`, `brand_anki`/`Anki`); `%1$s` parity in both first-field strings; no
`<b>`, `\n`, `\{ \}` or entity counts to preserve in this set; no raw `'` or `"` outside
the xliff attributes; German „ “ used in the correct low-open/high-close order in
`anki_first_field_unmapped` and `anki_first_field_empty`; `name="…"` untouched; **Anki**
left untranslated everywhere it appears. **No 🛑 build-breaking issues.**

### Findings (delta)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| `anki_first_field_unmapped` | 💬 | „%1$s“ … damit Anki die Notiz **erkennen kann**. | „%1$s“ … damit Anki die Notiz **erkennt**. | Length safety only. The source comment pins this string to a two-line Android 12+ toast clamp, which *clips* rather than wraps, and `%1$s` is a free-form user-defined field name that can be long. DE is 63 chars to EN's 52 before the name is substituted. Dropping the modal recovers 6 chars with no meaning lost — «damit Anki die Notiz erkennt» is fully idiomatic. Grammar itself is correct: `zuordnen` is the file's committed verb for *map* (`anki_content_source_pick_title` = „%1$s“ zuordnen), the separable prefix lands correctly in final position, and the dative/accusative pair reads right — the overtly marked accusative «einen Wert» forces „%1$s“ into the dative, so the bare unarticled name cannot be misparsed for more than a word. Inserting «dem Feld» would remove even that momentary garden path and cost only +3 chars net alongside this trim, but against a clipping toast the trim alone is the safer half. |
| `anki_first_field_empty` | 💬 | „%1$s“ ist auf dieser Karte leer. Anki erkennt Notizen anhand des ersten Feldes, **deshalb braucht es** auf jeder Karte einen Wert. | **Das Feld** „%1$s“ ist auf dieser Karte leer. Anki erkennt Notizen anhand des ersten Feldes, **deshalb muss dort** auf jeder Karte **ein Wert stehen**. | Two small polish items in a string the comment explicitly frees from any length limit ("Shown in a full alert, so length is fine"), so both are free. (a) The bare quoted name as grammatical subject *does* work for every possible user-defined field name — there is no article to inflect and the copula is invariant `ist` regardless of what the name looks like — but German prefers a head noun before a quoted identifier; «Das Feld „Key“ ist … leer» anchors the token as a referent rather than a mention. (b) `es` in the final clause is meant to be *das erste Feld* (neuter, correct antecedent), but it competes with two other readings — Anki as the subject carried over from the preceding clause, and the impersonal «es braucht + Akk.» — and all three happen to converge on the intended meaning, which is why it survives. «deshalb muss dort … ein Wert stehen» names the slot with `dort` and removes the pronoun entirely. Neither item is an error; the current text is grammatical and faithful. |
| `game_audio_zoom_hint` | 💬 | Ziehe zwei Finger zusammen oder auseinander, um mehr oder weniger Audio anzuzeigen | Ziehe zwei Finger zusammen oder auseinander für mehr oder weniger Audio | Purely optional compression. **No truncation risk** — the caption is a `match_parent` / `wrap_content` `TextView` at 11sp in `anki_game_audio_panel.xml` with no `maxLines` and no `ellipsize`, so it wraps rather than clips. But at 82 chars against EN's 32 it takes two lines under the waveform where EN takes one, doubling the height of what is meant to be a whisper-weight hint. The `für`-tail drops 11 chars and the slightly abstract «Audio anzuzeigen» while keeping the du imperative. **Explicit verdict on the proposed alternative «Zum Anpassen des Ausschnitts zwei Finger zusammen- oder auseinanderziehen»: worse, do not adopt.** It saves only ~10 chars (still two lines, so it buys nothing), abandons the du imperative for a nominalized infinitive that breaks with the file's own gesture-hint precedent `floating_menu_drag_instruction` («Ziehe mit dem Finger, um …»), and swaps the concrete «Audio» for the abstract «Ausschnitt», which is exactly the information the caption exists to convey. |

### Clean areas (delta) — checked, no findings

**Register.** All three imperatives in this batch are du and match the file: «Ordne … zu»,
«Tippe auf …», «Ziehe …». A naive grep for `Sie|Ihre` still turns up five hits file-wide,
and all five are re-verified as the *feminine/neuter third-person pronoun* in
sentence-initial position, not formal address — `onboarding_notif_row_silent_sub` (die
Benachrichtigung), `error_single_app_not_fullscreen` (die Übersetzung),
`a11y_required_displays_message` and `a11y_required_hotkey_message` (die Berechtigung),
`dialog_hotkey_setup_typing_key` (die Taste). No Sie leak.

**Compounds and the toast pattern.** `anki_added_sentence_success` / `anki_added_word_success`
sit on the committed frame from `anki_added_no_audio` («Zu Anki hinzugefügt»), just with
the card noun fronted — the elliptical verb-final toast fragment is consistent across all
three. **Satzkarte** is not a new coinage: it is already committed four times
(`anki_game_audio_row_subtitle`, `anki_content_words_table`, `anki_content_flag_sentence`,
`anki_content_flag_targeted_sentence`), and **Wortkarte** is its obvious and standard
parallel. Correctly *not* collapsed to the bare `anki_mode_sentence` / `anki_mode_word`
values (Satz / Wort): those two are mode chips, whereas these toasts exist precisely to
name the *card shape* that one-tap silently produced, so the `-karte` compound is
load-bearing, exactly as in EN.

**Notiz — first use, and it is the right call.** The translator introduces *Notiz* for
Anki's *note*, a word this file had never used (it says Karte / Kartentyp, 11 occurrences).
Checked and accepted on three grounds. (1) It is AnkiDroid's own German term — a German
AnkiDroid user has already seen Notiz / Notiztyp in that app, so the toast points at
something nameable rather than inventing vocabulary. (2) It is faithful to a deliberate
split in the source: EN uses "card type" in 12 user-facing strings and "note" only in these
two, so DE's Kartentyp/Notiz pairing mirrors EN's Karte-vs-Notiz distinction rather than
drifting from it. (3) The distinction is carried, not blurred, in `anki_first_field_empty`:
«Anki erkennt Notizen anhand des ersten Feldes» attributes identification to the *note*
while «ist auf dieser Karte leer» / «auf jeder Karte» keep the user's object the *card* —
the same two-level structure EN uses, and the reader does not need to understand Anki's
note→card model to act on the message. `erkennen` is also the right verb for *identify*
here, matching the duplicate-detection sense.

**`card_words_in_sentence`.** «Wörter im Satz» is baked into the card at send time and
rendered through `gl-section`, which applies `text-transform:uppercase` (`PtCardTemplates.kt`,
`AnkiHtmlStylers.kt`). Verified safe under uppercasing: `ö` → `Ö` is lossless, and the
string contains **no ß**, which is the one German character that would have turned a
CSS-uppercased header into SS or ẞ depending on engine. Sentence case in the source, as the
comment requires.

**History strings.** `history_hide_translations_toggle_title` = «Übersetzungen ausblenden»
uses Android's standard *ausblenden* for hide. In the subtitle, **aufgenommen** is the
correct participle and is not ambiguous with audio recording here: it is the file's
committed screen-capture verb (`history_toggle_subtitle` «Aufgenommene Sätze auf diesem
Gerät speichern», `settings_cell_history_summary_on/_off` «Liste der aufgenommenen Sätze»),
the language-parameters doc names this an explicit hard constraint (reuse the locale's
existing capture verb, never introduce a second), and the noun **Text** in «den
aufgenommenen Text» rules out the audio reading outright — the audio sense of the same
participle lives on a duration, `game_audio_trim_duration` («147 s aufgenommen»), where no
confusion is reachable. **Zeile** for EN's "row" is likewise consistent rather than new: the
DE History family already renders EN's *line* as Zeile in `history_line_count`,
`history_empty_none` and `history_clear_confirm_message`, while *Eintrag* stays reserved for
EN's *entry* (`history_delete_confirm_title`) — so DE keeps one noun per object where EN
itself is looser. The infinitive-then-imperative shift across the two sentences («Nur den
aufgenommenen Text anzeigen. Tippe auf eine Zeile …») is deliberate and correct: sentence
one is a setting description and matches the infinitive style of its sibling subtitles
(`history_toggle_subtitle`, `history_capture_image_toggle_subtitle`), sentence two is an
actual instruction to the user and takes the du imperative. Dropping EN's possessive "its"
in favour of «die Übersetzung» is the more natural German.

### Verdict (delta)

**PASS.** No 🛑, no ❌, no ⚠️ — three 💬 polish items, two of them free (an unconstrained
alert, a wrapping caption) and one a length-safety trim on the clipping toast.

## Delta review 2026-08-19 (25 keys: language wildcard, Bergamot device gate, dictionary-styling toggle, Source Language row, manual dictionary-update flow, debug angle rollback)

Mechanical layer verified programmatically across all 12 locales: all 25 delta names
present, no extras, no duplicate `name=`; every `%n$s` present and matching EN; all
`<xliff:g>` spans byte-identical to EN (`id`, `example`, inner placeholder); `<b>`, `\n`,
`\{ \}`, `&lt;/&gt;/&amp;` counts match; no unescaped `'`/`"`. Analyzer reports
`missing=0 orphan=0 modified=0`; `:app:processDebugResources` BUILD SUCCESSFUL. No
`<plurals>` in this delta. **No 🛑 build-breaking issues.**

### Findings (delta) — all applied

| name | severity | current | suggested | note |
|---|---|---|---|---|
| settings_debug_angle_gate | 💬 | «Klassischer Winkel-Schwellenwert (10°)» | «Klassischer Winkelschwellenwert (10°)» | This file hyphenates only where one half is a loanword, acronym or brand — API-Schlüssel, Offline-Übersetzung, Live-Modus, Auto-Übersetzung, UI-Inhalte, Update-Prüfung, Sprachausgabe-Engine. Native German compounds are written solid: Kameraeinstellungen, Systemeinstellungen, Kontextgrenze, Häufigkeitsbewertung. Winkel + Schwellenwert are both native, so the hyphen is out of pattern. |

### Clean areas (delta) — checked, no findings

**Update vocabulary reused from the app updater.** «Update verfügbar» and
«Update-Prüfung fehlgeschlagen» are byte-identical to `update_dialog_title` /
`update_check_failed_title`; `yomitan_update_check_failed_message` follows
`yomitan_download_error_message`'s «Überprüfe deine Verbindung und versuche es erneut»;
`yomitan_update_scan_active_message` closes with `anki_models_unavailable`'s «Versuche es
gleich noch einmal»; «im Hintergrund» matches `onboarding_notif_row_silent_sub`. The
noun/verb split is kept: «Nach Updates suchen» for the tappable row, «Suche nach Updates»
for the progress popup.

**No agreement exposure around the placeholder.** German predicative adjectives do not
inflect, so «%1$s ist auf dem neuesten Stand» and «%1$s kann auf Version %2$s aktualisiert
werden» are safe for any dictionary title regardless of gender — the same reason
`yomitan_duplicate_message` («%1$s ist bereits importiert») needed no head noun. «Die Daten
von %1$s … damit **sie** … funktionieren» refers to Daten (pl.), which is what EN's "to
work" attaches to; the Arabic locale had the mirror-image bug here and was fixed.

**«Ausgangssprache» is the file's existing term**, already used twice in
`llm_prompt_kw_source_desc` / `_source_code_desc`, and deliberately not «Spielsprache»
(4 occurrences) — that names the capture language, not the dictionary's declared one.

**«jetzt» is present where EN says "now"**, keeping `yomitan_update_done_message` distinct
from `yomitan_update_none_message`.

**Register and length.** Informal lowercase du throughout («Überprüfe», «Versuche»,
«schalte die Option aus»); no Sie. The long styling subtitle and repair message land in
`Text.PT.RowSubtitle` / the alert body, neither of which sets `maxLines` or `ellipsize`,
so German compounding wraps rather than clipping — checked in `settings_row_value.xml` and
`styles.xml` rather than assumed.

### Verdict

**PASS after fix.** One 💬, no ⚠️/❌/🛑. German is structurally the least exposed locale in
this delta: no case, gender or particle contact with the dictionary-title placeholder.

### Delta review round 2 — 2026-08-19 (`lang_pick_any` read against the render code)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| lang_pick_any | ⚠️ | «Alle Sprachen» | «Beliebige Sprache» | The pinned wildcard row repeated `lang_section_all` verbatim: «Alle Sprachen» sat two rows above a header reading «Alle», so it read as a shortcut into the full list rather than "no language restriction". «Beliebige Sprache» is the standard German wildcard and is lexically distinct in both slots. |

**Why round 1 missed it.** The string was reviewed against its English source and its two
slots in isolation. It only fails when read against its *neighbours on screen*:
`LanguageSetupActivity` passes the Any row as `leadingRows` (:282) and heads the list
below it with `lang_section_suggested` then `lang_section_all` (:544, :550), so the pinned
row and the "All" header are two rows apart. This is the doc's own lesson — read the render
code, not the string — arriving from the other direction: not a truncation constraint, but
an adjacency one.

**Cross-locale shape.** Twelve independent renderings split into two camps: five chose an
*any*-flavoured word (zh-rCN 任意语言, ru «Любой язык», ar «أي لغة», es «Cualquier idioma»,
pt-BR «Qualquer idioma») and seven an *all*-flavoured one. Only the *all* camp can collide,
and only where the pinned row repeats the header's own word — ja, tr, de and fr, now fixed.
ko (모든 언어 / 전체), th (ทุกภาษา / ทั้งหมด) and vi (Mọi ngôn ngữ / Tất cả) use lexically
distinct words in the two slots and were left alone. The fix also moves these four closer
to the English, which deliberately says "Any" rather than "All" (and was itself renamed
from "None" — the row means *no restriction*, not *unset*, and not *the whole list*).

### Verdict (revised after round 2)

**PASS after fixes.** One ⚠️ (round 2) and one 💬 (round 1). German remains the least
exposed locale for placeholder grammar in this delta; both findings were lexical.

## Delta review 2026-09-08 (7 keys: oversize-card guard + two debug rows)

Mechanical layer verified programmatically across all 12 locales: all 7 delta names
present, no extras, no duplicate `name=`; every `<xliff:g>` span byte-identical to EN
(`id`, `example`, inner brand text); no `%n$s` in this delta; `<b>`, `\n`, `\{ \}`,
`&lt;/&gt;/&amp;` counts match; no unescaped `'`/`"`; no em/en dashes. Analyzer reports
`missing=0 orphan=0 modified=0`; `:app:processDebugResources` BUILD SUCCESSFUL. No
`<plurals>` in this delta. **No 🛑 build-breaking issues.**

**Render code read before reviewing** (per the 2026-07-14 lesson): the prompt is an
`OverlayAlert` capped at 280 dp with **full-width, vertically stacked** buttons
(`OverlayAlert.kt` :306-341) and the debug rows are `settings_row_switch.xml` →
`Text.PT.RowTitle`, 15 sp, **no `maxLines`, no `ellipsize`**. Nothing in this delta
clips; long labels wrap. Accuracy was preferred over brevity throughout.

**Source-side finding (EN, applies to all 12 locales) — ❌ fixed in this pass.** The
comment on `anki_card_too_large_title` claimed the title serves "the oversize-card prompt
AND the too-large failure alert". It does not: every failure path shows
`anki_card_too_large_failed` either under `anki_send_failed_title` (`AnkiUiHelper.kt`
:1060, `TranslationResultFragment.kt` :967, `WordDetailBinder.kt` :691) or with **no title
at all** as a `LENGTH_LONG` Toast (`AnkiOneTapDispatch.kt` :162,
`TranslationResultFragment.kt` :1082). The failure string therefore has to name its own
subject, and was reviewed on that basis in every locale. The EN comment now says so.

### Findings (delta)

None. No 🛑/❌/⚠️/💬.

### Clean areas (delta) — checked, no findings

**du throughout, never Sie.** The failure body's imperatives are „Entferne ein paar Wörter
oder kürze den Satz" — the same person and tone as the committed
`anki_send_failed_message` „Stelle sicher, dass AnkiDroid läuft, und versuche es erneut".
The prompt and the toast carry no second person at all, so there is no mixing.

**Infinitive question.** „Eine vereinfachte Karte mit Definitionen als reinem Text
speichern?" matches `llm_prompt_discard_title` „Änderungen verwerfen?" and
`bergamot_disable_title` „Firefox Translations deaktivieren?". The dative *reinem*
agrees with *Definitionen* through *als*, which is the prescriptive form.

**Terminology.** Karte (card), Definitionen, Wörterbuch, „reiner Text" for plain text — the
last from `yomitan_styling_subtitle`'s „immer reinen Text zu verwenden". Wörter and Satz in
the advice match `anki_mode_word` „Wort" and `anki_mode_sentence` „Satz". „auf dem Gerät"
for on-device comes from `llm_prompt_row_system_subtitle` „in der Cloud und auf dem Gerät",
deliberately not a Gerätemodell compound.

**Compounds stay readable.** „Wörterbuchdefinitionen" is one compound and is the only long
one; the mmap row was written „Laden der Gewichte per mmap erzwingen" rather than a
Gewichtsladen compound, which would be opaque. „…erzwingen" matches
`settings_debug_force_single_screen` „Einzelbildschirm erzwingen" and
`settings_debug_force_crash_title` „Absturz erzwingen".

**Length.** German runs long, and both debug rows plus the toast were measured against the
render code before being accepted: `Text.PT.RowTitle` has no `maxLines` and the alert
buttons are full-width and stacked, so nothing in this delta clips.

### Verdict

**PASS.** No fixes required. vereinfach- is one stem across all four oversize strings.

## Delta review 2026-09-23 (6 keys: the results headers' ⋯ overflow menu)

Mechanical layer verified programmatically across all 12 locales: all 6 delta names
present once, no extras; no `<xliff:g>`, placeholders, `<plurals>`, quotes or
apostrophes, and no em/en dashes in this delta. The two orphans `cd_copy_original` /
`cd_copy_translation` (the headers' copy buttons, removed with this change) are deleted.
For this delta's keys the analyzer reports nothing missing and nothing orphaned; the
remaining `missing=14 orphan=1` belong to other, not-yet-synced features (icon gestures,
edge indicator, the Anki words helper). `:app:processDebugResources` BUILD SUCCESSFUL.
**No 🛑 build-breaking issues.**

**Render code read before reviewing.** The four `header_action_*` names, like the reused
`cd_add_to_anki`, `cd_text_size` and `capture_show_on_screen`, are the rows of
`ActionOverflowMenu`: 15 sp medium, `maxLines=1` + `ellipsize=end`, in a card 160 to 280
dp wide less 72 dp of icon and padding, so up to about 208 dp of label. `cd_more_actions`
is spoken only (the ⋯ button's description and the menu's pane title);
`cd_toggle_inline_pinyin` is the furigana button's spoken name when the source is Chinese
(it replaces a hardcoded English "Toggle inline pinyin").

### Findings (delta)

None.

### Clean areas (delta) — checked, no findings

**Siblings, one term swapped.** «Inline-Pinyin ein-/ausschalten» mirrors the furigana
string.

**The ⋯.** «Weitere Aktionen» parallels the parked sheet's «Für weitere Optionen tippen».

**Row names.** «Vorlesen» is `cd_read_original_aloud`'s verb («Originaltext vorlesen»);
«Text bearbeiten» its sibling. Longest row: the reused «Am Bildschirm zeigen», 20
characters, about 170 dp, inside the 208 dp label room. No pronouns, so du/Sie does not
arise.

### Verdict

**PASS.** Every delta string reuses the locale's own committed wording for its sibling
(the furigana toggle, the read-aloud and edit descriptions, the parked sheet's "more"
hint), so the menu reads in the same voice as the buttons it replaces.

## Delta review 2026-09-29 (39 keys + 1 orphan: floating-icon gestures and the no-menu alert, "Change game language", the translation error pill and its discard confirm, the hold failure pill, the Overlay card rows, the Anki words helper)

Mechanical layer verified programmatically across all 12 locales: all 39 delta names
present once, the orphan `anki_words_helper` deleted (its replacement
`anki_words_helper_hide` was translated afresh, as its commit asked), no duplicate `name=`;
every `<xliff:g>` span byte-identical to EN (`id`, `example`, inner text); `%1$s`/`%2$s`
parity; `<b>`, `\n`, `\{ \}`, `&lt;/&gt;/&amp;` counts match; no unescaped `'`/`"`; each file
parses. Analyzer reports `missing=0 orphan=0 modified=0`; `:app:processDebugResources` BUILD
SUCCESSFUL. No `<plurals>` in this delta. `settings_filter_furigana_title` (already
translated) was moved from its old Debug position to its English position between the new
Overlay rows, text unchanged, so the file stays diffable against English. **No 🛑
build-breaking issues.**

**Render code read before reviewing.**
- `icon_gesture_*` are bold 15 sp in the Settings cell's `TableLayout`; only the action
  column shrinks (`shrinkColumns="2"`), so the longest gesture word sets the width left for
  all three action titles. They are also the picker page's section headers
  (`Text.PT.GroupHeader`, ALL CAPS, 11 sp). Action titles wrap freely in the cell and in the
  picker's `settings_row_choice` rows (no `maxLines`).
- `icon_action_translating_from` and `hold_translation_failed` are drawn by
  `OverlayUiController.showNoTextPill` as ONE line of `Canvas.drawText` in a window sized to
  the text: no wrapping, so both must stay short. `%1$s` is `SourceLangId.displayName()`,
  the language name in the UI locale with its first letter capitalized.
- The error pill (`TranslationErrorPills`) is a 14 sp TextView, `maxLines=2`, ellipsized,
  spanning most of the display width; every message but the connection one leads with the
  service name.
- The no-menu alert and the discard confirm are `OverlayAlert`s with full-width stacked
  buttons (the confirm in the danger colour, then `btn_cancel`).
- `anki_words_helper_hide`'s `%1$s` becomes an ImageSpan of the eye glyph
  (`inlineIconString`).
- The Overlay card on screen: Overlay Mode, Minimum text size (title, subtitle, warning,
  value + slider, example), Filter furigana (Japanese only), Widen vertical text, Edge
  indicator.

**Source-side observations (EN; reported, not changed):**
1. `settings_overlay_min_text_warning` ends without a period after two sentences; every
   locale mirrors that.
2. The comments on `icon_action_translating_from` and `hold_translation_failed` do not say
   the pill is a single canvas-drawn line that never wraps. A translator who writes a long
   sentence there gets it drawn past the pill's edge.
3. The error-pill banner asks every message to start with the service name. In an RTL
   locale that makes the first strong character Latin, so the pill's TextView resolves an
   LTR paragraph (see the ar report).
4. `icon_gesture_*` asks for "short imperative verbs". Several locales label gestures with
   an infinitive or a noun instead (see each report); the binding constraint is the width
   one above.

### Findings (delta, round 1)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| settings_edge_indicator_subtitle | 💬 | Zeigt … solange das Overlay angezeigt wird. | Zeigt … solange das Overlay zu sehen ist. | zeigt … angezeigt. |
| icon_gesture_hold | 💬 (decision) | Gedrückt halten | — | 15 letters widen the gesture column on narrow phones, but «Halten» alone can read as "stop", so the Android term stays. |

### Clean areas (delta) — checked, no findings

**Register and quotes.** du throughout (Weise … zu, Tippe, du musst); „ “ quotes; the
alert's „Schnellmenü öffnen“ byte-matches, and the gesture names are quoted as names.
Lowercase after a colon unless a noun follows (Duden).

**Terms.** Reused: Schnellmenü, Spielsprache ändern, Bildschirm aufnehmen,
Auto-Übersetzung starten/stoppen, Konnte nicht übersetzt werden, API-Schlüssel,
Kontingent, Guthaben, EXPERIMENTELL., verwerfen, Overlay. The pill «Spielsprache: %1$s»
avoids declining the language name.

### Verdict (round 1)

1 💬 to apply; 1 💬 recorded as a decision.

### Round 2 (2026-09-29), after applying round 1

Round-1 fix present: «…solange das Overlay zu sehen ist.» Mechanical layer re-run after the fixes: 0 problems; analyzer `missing=0 orphan=0 modified=0`; `:app:processDebugResources` BUILD SUCCESSFUL. Every screen of the delta was re-read in full, not only the changed keys.

No new findings.

**Verdict (round 2):** **PASS.**

## Delta review 2026-10-07 (41 keys + 2 orphans: bug-report email, Support rows, kill notice, Fix disappearing icon page)

Mechanical layer verified: `python3 PKT/../tools/mech_check.py PKT/../keys.txt de` reports
"checked 1 locales x 41 keys; problems: 0" (every key present; `<xliff:g>` spans and
`%1$s` byte-identical to EN; `\n`, `<b>`, `\{ \}`, `&amp;/&lt;/&gt;` counts match; no
unescaped `'`/`"`, stray tags, double spaces or edge whitespace). `python3
scripts/l10n_diff.py --locale app/src/main/res/values-de/strings.xml` reports
`missing=0 orphan=0 modified=0`, "in sync". The two orphans
(`settings_debug_export_logs_title`, `_subtitle`) are gone, `_subject` stays; no duplicate
`name=`; the file parses as XML. **No 🛑 build-breaking issues.**

**Render code read before reviewing.**
- `MainActivity.maybeShowKillNotice`: the body is one of the three `kill_notice_body_*`, plus
  `' '` + `kill_notice_restored` only when `CaptureBackendResolver.activeOverlayUi?.hasAnyFloatingIcon`
  is true, so that sentence shows exactly when a floating icon is back on screen.
  `OverlayAlert`: 280 dp card, title 17 sp bold, body 13 sp, both centered and wrapping;
  See options / Not now stacked full width.
- `KeepRunningActivity.titleOf/lineOf`: the Xiaomi battery card reuses `keep_running_battery_line`;
  an enabled-but-unbound accessibility service swaps in `a11y_stuck_title` + the restart line; the
  Report a bug row binds the two Settings strings in a wrapping `settings_row_link`. The Samsung
  card opens `com.samsung.android.lool …BatteryActivity`, the Xiaomi battery card the per-app
  `HiddenAppsConfigActivity` (package extras), Huawei close-after-lock `ACTION_POWER_USAGE_SUMMARY`,
  so the paths in those lines matter mostly for the App info fallback.
- `SettingsRenderer.setupSupportSection` + `settings_row_hub.xml` (summary `singleLine`,
  `ellipsize=end`); `LogExporter.emailFiles`: no email app → `email_no_app_fallback` toast
  (LENGTH_LONG, `SUPPORT_EMAIL`) → `shareFiles` with chooser `share_chooser_share_logs`. The
  packet's Measure/Wrap tools reproduce its figures (226, 378, 214, 219 dp), so the alternatives
  below were measured the same way.

### Findings (delta, round 1)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| kill_notice_restored | ⚠️ | `Jetzt ist es wieder eingeschaltet.` | `Das Symbol ist jetzt wieder da.` | „es“ has three neuter candidates (Smartphone, PlayTranslate, Symbol) and binds differently per body. After `_memory` and `_stopped` the nearest is „das schwebende Symbol“, and an icon is not „eingeschaltet“. After `_other` the sentence before is „Manche Smartphones tun das, um Akku zu sparen.“: „es“ can pick up its „das“ ("that battery saving is on again") or reach back to „Dein Smartphone“, the strongest collocation for „wieder eingeschaltet“. The sentence shows only when an icon is back on screen; „wieder da“ answers „verschwunden“ after all three bodies. („PlayTranslate ist jetzt wieder an.“ also works.) |
| keep_running_tile_line | ⚠️ | `Einmal wischen und tippen, und <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> ist auf jedem Bildschirm wieder an.` | `Mit einmal Wischen und Tippen schaltest du <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> von jedem Bildschirm aus wieder ein.` | „auf jedem Bildschirm“ attaches to „ist … wieder an“: PlayTranslate is back on *on every screen* (on a dual-screen handheld, on every display), not that the tile works *from any* screen. „von jedem Bildschirm aus“ is the English meaning; „schaltest … ein“ is the file's Einschalten. |
| keep_running_oppo_auto_launch_line, keep_running_vivo_autostart_line | ⚠️ | `Sonst beendet das Smartphone <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> kurz nachdem du es verlässt.` | `Sonst beendet das Smartphone <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g>, kurz nachdem du es verlässt.` | Missing comma before the subordinate clause; with „kurz nachdem“ it goes before the whole group (Duden: „Er kam, kurz bevor das Spiel begann.“). Same fix in both keys, which stay byte-identical. |
| keep_running_accessibility_line | 💬 | `Führt <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> mit der Priorität eines Bedienungshilfen-Dienstes aus, den Speicherbereinigungen kaum erreichen.` | `Führt <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> mit der Priorität eines Bedienungshilfen-Dienstes aus, den die Speicherbereinigung kaum erreicht.` | Garden path: „den Speicherbereinigungen“ first parses as a dative plural ("to the cleanups"); only „erreichen“ shows „den“ is the relative pronoun. The singular with its article removes the misparse and matches the Xiaomi lock line's „Die Speicherbereinigung überspringt …“. |
| keep_running_xiaomi_lock_line | 💬 | `Öffne die letzten Apps, halte die Karte von <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> gedrückt und tippe auf das Schloss. Die Speicherbereinigung überspringt gesperrte Apps.` | `Öffne die Übersicht der letzten Apps, halte die Karte von <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> gedrückt und tippe auf das Schloss. Die Speicherbereinigung überspringt gesperrte Apps.` | „Öffne die letzten Apps“ first reads as "open your most recent apps". Naming the screen fixes it; the title's „in den letzten Apps“ can stay. No official Xiaomi DE label exists for Recents (AOSP's framework says „Kürzlich geöffnete Apps“; a HyperOS 2 guide, TechBone, secondary, „Kürzliche Apps“), and the card is instructions only, so plain words beat a guessed label. |
| keep_running_xiaomi_autostart_title | 💬 | `Autostart erlauben` | `Autostart zulassen` | Same English "Allow autostart" as the vivo title („Autostart und … zulassen“). The file renders "Allow …" as „… zulassen“ in 4 of 5 strings (Benachrichtigungen, Eingeschränkte Einstellungen, Bildschirmaufnahme, Installation von Updates), and AOSP's German button is „Zulassen“. Xiaomi's own switch is just „Autostart“, so no OEM label is at stake. |
| keep_running_battery_title, keep_running_xiaomi_battery_title | 💬 | `Akkunutzung auf „Uneingeschränkt“ setzen` · `Energiesparmodus auf „Keine Einschränkungen“ setzen` | `Akkunutzung auf „Uneingeschränkt“ stellen` · `Energiesparmodus auf „Keine Einschränkungen“ stellen` | Values in name order. The reviewed `a11y_stuck_message_xiaomi` renders the same English ("set Battery saver to No restrictions") as „stelle den Energiesparmodus … auf „Keine Einschränkungen““, the file's only other "set … to"; „auf … stellen“ is the everyday verb for a setting, „setzen“ leans IT jargon. |

### Clean areas (delta) — checked, no findings

**Kill notice, read as the user meets it.** „Android hat PlayTranslate beendet“, then each body
alone and with the appended sentence (finding above). Every other „es“ binds cleanly:
`_body_memory`'s „deshalb hat es …“ can only be the Smartphone (Arbeitsspeicher is masculine);
in `_body_stopped`, „Wenn du es nicht selbst gestoppt hast“ is PlayTranslate and „war es
vielleicht …“ is a cleft's dummy subject. The bodies keep English's closed/stopped split
(beendet, as in the title; gestoppt, as in the reviewed `a11y_stuck_message`), and „im
laufenden Betrieb“ renders "while it was on" without a pronoun. „Optionen ansehen“; „Nicht
jetzt“ byte-matches `btn_not_now`.

**Support card, five rows in order.** „Nach Updates suchen“, „Discord beitreten“, „Symbol
verschwindet?“, „Fehler melden“, „PlayTranslate unterstützen“. The question title follows the
„Passwort vergessen?“ pattern and leads with the symptom, as the English comment asks; an
infinitive („Verschwindendes Symbol beheben“) measures 342 dp against the 272 dp toolbar. Row
and page titles are byte-identical. „Damit PlayTranslate nicht beendet wird“ is 226 dp, whole at
249 dp. Report a bug: the first sentence is 214 dp, whole at 249 dp; a 360 dp phone shows
„Protokolle per E-Mail an den Suppo…“, which still says what a tap does. The full 378 dp comes
from the hold hint „Zum Teilen gedrückt halten“, the Android idiom (bare „Halten“ reads as
"stop", as the 2026-09-29 round decided); no natural German gets both sentences near English's
256 dp, and on the Fix page the row wraps in full.

**Fix disappearing icon page.** Toolbar 219 of 272 dp. Intro natural („beim Spielen
seltener“). Empty label: „melde dann einen Fehler“ points at the „Fehler melden“ row beneath;
„reproduziere es“ binds to „das Problem“ and echoes the crash body's „Reproduzieren“. The shared
battery line reads right under both the generic and the Xiaomi title, and its „während du es
nutzt“ works whether „es“ is the app or the phone. The OPPO and vivo lines are byte-identical.
Accessibility: „Bedienungshilfen-Dienst“ as in `accessibility_service_description`; the stuck
variant repeats `a11y_stuck_message` word for word under `a11y_stuck_title`, with „den Dienst“
making English's "it" explicit. The tile title byte-matches `quick_tile_add_row_title`. In the
Xiaomi autostart line, „lässt es nicht wieder starten“ can only be PlayTranslate.

**Platform labels.** AOSP: „Akkunutzung“ (from „Akkunutzung von Apps“), „Uneingeschränkt“,
„Bedienungshilfen“, „Schnelleinstellungen“, all exact. Samsung DE, fetched today
(samsung.com/de/support/mobile-devices/hintergrundnutzung-von-apps/, updated 19.12.2023, Galaxy
Z Flip5): „Einstellungen“ › „Akku und Gerätewartung“ › „Akku“ › „Grenzen der
Hintergrundnutzung“, lists „Apps im Standby“ and „Apps, die nie im Standby sind“. The title and
line match exactly; the page prints „und“, so the „&“ in oem-labels.md came from the video
transcript. On One UI 6.1+ the entry is „Akku“ directly; the line's „Akku → Grenzen der
Hintergrundnutzung“ still leads there, and the card opens Samsung's battery screen itself.
Huawei DE: „App-Start“, „Manuell verwalten“, „Auto-Start“, „Sekundärer Start“, „Im Hintergrund
ausführen“ (official), and „Akku“ › „Weitere Akkueinstellungen“, a GUESS in oem-labels.md, now
confirmed on consumer.huawei.com/de/support/content/de-de00428704/ (fetched today). The
close-after-lock label itself is known issue 1. OPPO („Autostart zulassen“,
„Hintergrundaktivität zulassen“) and vivo („Autostart“, „Hohe Akkunutzung im Hintergrund“) match
the Huawei-authored German pages (secondary); folding „hohe“ into the vivo title follows the
on-screen label rather than English's "background power use". Xiaomi: „Autostart“ (official FAQ
titles) and „Keine Einschränkungen“ (secondary) match; „Energiesparmodus“ follows the reviewed
`a11y_stuck_message_xiaomi`. Unverified and left alone: a German HyperOS 1/2 guide (TechBone,
secondary, seen through a search) puts the per-app setting on the app's „Akku“ page, with
„Energiesparmodus“ as one of the options beside „Keine Einschränkungen“, and another of its
articles says „Keine Beschränkungen“. The card opens the per-app screen directly and quotes the
value to pick, so this needs a device check, not a rewrite.

**Email flow.** „Absturzbericht senden“ / „Fehlerbericht senden“; the subject
„PlayTranslate-Fehlerbericht – v3.3.0“ mirrors `crash_email_subject`; the body is natural, with
„aktuelle Protokolle“ as in `crash_dialog_message`. Toast: two lines at 296 and 320 dp, address
whole on line 2 (285 of 296 dp: tight, inside the noise). It drops "found", unlike the file's
seven „… gefunden“ strings, because „Keine E-Mail-App gefunden.“ with „auf anderem Weg“ pushes
the address to line 3 at 296 dp; „… anderweitig an …“ fits but puts line 1 at 287 dp and reads
stiffer. „Keine E-Mail-App.“ is ordinary toast German (like „Keine Internetverbindung“), so the
trade-off stands. Then the share sheet, „Protokolle teilen“.

**Register and typography.** du throughout (Beschreibe, Aktiviere, Öffne, Schalte, Sende,
melde; du nutzt, du verlässt), never Sie. „ “ quotes, balanced; → paths as in
`overlay_icon_a11y_required_message`; the subject's en dash mirrors English; no em dash.
Compounds read naturally (Absturzbericht, Fehlerbericht, Geräteinformationen, Akkunutzung,
Bildschirmsperre, Speicherbereinigung); the two hyphenated ones follow the file's
„Bedienungshilfen-Dienst“. „Smartphone“ for "phone" is known issue 3 (on handhelds and tablets
it is as off as the English; the rest of the app says „Gerät“). „Speicher“ alone can mean
storage, but each use is pinned by context, and the low-memory body says „Arbeitsspeicher“.

### Verdict (round 1)

3 ⚠️ and 4 💬 across 9 keys; no ❌, no 🛑. Apply the three ⚠️: `kill_notice_restored`,
`keep_running_tile_line`, and the comma in `keep_running_oppo_auto_launch_line` /
`keep_running_vivo_autostart_line`. The 💬 are optional; the two consistency ones
(`keep_running_xiaomi_autostart_title`, the two battery titles) cost nothing to take.

## Follow-up review 2026-10-07, round 1 (15 keys after the Fix disappearing icon rewrite, plus the final review of the first pass's 41 keys)

Mechanical layer: `python3 TOOLS/mech_check.py F2/keys2.txt de` reports "checked 1 locales x
15 keys; problems: 0", and `python3 TOOLS/mech_check.py …/scratchpad/keys.txt de` "checked 1
locales x 39 keys; problems: 0" (every key present; `<xliff:g>` spans, `app_name2` included,
and `%1$s` byte-identical to EN; `\n`, `<b>`, `\{ \}`, `&amp;/&lt;/&gt;` counts match; no
unescaped `'`/`"`, stray tags, double spaces or edge whitespace). `python3 scripts/l10n_diff.py
--locale app/src/main/res/values-de/strings.xml` reports `missing=0 orphan=0 modified=0`, "in
sync". The four keys English removed (`restricted_settings_title`, `_message`,
`keep_running_huawei_close_after_lock_title`, `_line`) are gone from the file; no duplicate
`name=`; the file parses as XML. **No 🛑 build-breaking issues.**

**Render code read before reviewing.**
- `AccessibilityHelp.withRestrictedSettingsStep` appends `"\n\n" + a11y_restricted_settings_addendum`
  on API 33+ to `accessibility_dialog_message` (MainActivity, AlertDialog),
  `overlay_icon_a11y_required_message` (SettingsRenderer, AlertDialog), the three
  `a11y_required_*_message` (AccessibilityAlert → OverlayAlert, 280 dp card) and, on the Fix page,
  `keep_running_accessibility_line` while the service is not enabled. The stuck alert
  (`SettingsRenderer.showA11yStuckAlert`) is `a11y_stuck_message` plus, on Xiaomi only,
  `"\n\n" + a11y_stuck_message_xiaomi`, without the addendum.
- `KeepRunningActivity`: cards in `KeepRunningItems.ids` order, title + line in a wrapping
  `settings_row_link`; the Xiaomi battery card now has its own line; `openFirst` tries the ROM's
  screens (Xiaomi autostart list and per-app battery screen, Huawei startup list, ColorOS
  startup list, vivo background-startup manager, Samsung's never-sleeping list), and only when
  none launches shows `keep_running_screen_unavailable` (Toast, LENGTH_LONG) and opens App info.
  So the search words in the lines are read on the fallback path, with App info open.
- Kill notice unchanged (`body + ' ' + kill_notice_restored` only when an icon is on screen);
  hub summary still `singleLine` + `ellipsize=end`, the Fix page's Report a bug row wraps.

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| keep_running_vivo_autostart_line | 💬 | `Suche in den Einstellungen nach „Autostart“ und lass ihn für <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> zu. Lass dann in den Akkueinstellungen für die App hohe Akkunutzung im Hintergrund zu. Ohne diese Einstellungen stoppt das Smartphone <xliff:g id="app_name2" example="PlayTranslate">PlayTranslate</xliff:g> womöglich im Hintergrund oder verhindert, dass die App wieder startet.` | `Suche in den Einstellungen nach „Autostart“ und lass ihn für <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> zu. Lass dann in den Akkueinstellungen hohe Akkunutzung im Hintergrund für die App zu. Ohne diese Einstellungen stoppt das Smartphone <xliff:g id="app_name2" example="PlayTranslate">PlayTranslate</xliff:g> womöglich im Hintergrund oder verhindert, dass die App wieder startet.` | Right after „Akkueinstellungen“, „für die App“ can attach to the noun ("the app's battery settings", which is what the OPPO line rightly says for English's "its battery settings") instead of to the allowing. For vivo, English means the system's Battery section ("the Battery settings", Settings › Battery in the comment's source) and "allow it" there. With „für die App“ after the object, only that reading is left; nothing else changes. Optional. |

### Clean areas — checked, no findings

**Round-1 fixes of the first pass, verified in the file.** `kill_notice_restored` „Das Symbol ist
jetzt wieder da.“, `keep_running_accessibility_line` „…, den die Speicherbereinigung kaum
erreicht.“, `keep_running_xiaomi_lock_line`'s „Öffne die Übersicht der letzten Apps, …“ (kept
word for word through the rewrite), `keep_running_xiaomi_autostart_title` „Autostart zulassen“,
and „stellen“ in `keep_running_xiaomi_battery_title`. The rewrite superseded the rest: the tile
line keeps its fix („von jedem Bildschirm aus … wieder ein“), the OPPO/vivo sentence that lacked
the comma is gone, and the generic battery title was rewritten.

**CHANGED keys moved exactly as far as English** (compared with HEAD and the first-pass packet).
`a11y_stuck_message`: only the cause sentence is gone; the rest is byte-identical.
`a11y_stuck_message_xiaomi`: „Aktiviere … den Autostart“ → „Lass … den Autostart … zu“ (allow),
„den Energiesparmodus“ → „die Akkunutzung“ (its battery use), „stoppt … immer wieder“ → „stoppt …
möglicherweise immer wieder“ (may); nothing else touched. `keep_running_tile_line`: „Mit einmal
Wischen und Tippen“ → „Damit“, the rest byte-identical. `keep_running_xiaomi_battery_title`: only
the entry noun changed.

**The addendum after each of its six hosts.** AOSP: „App-Info“ and „Eingeschränkte Einstellungen
zulassen“ exact (the latter also the deleted, reviewed `restricted_settings_title`); „ausgegraut“
is the usual UI word, „Dreipunkt-Menü (⋮)“ the common German name with the glyph. After
`accessibility_dialog_message` and `overlay_icon_a11y_required_message`, whose paths end
„→ PlayTranslate → Aktivieren“, „der Schalter“ is that switch and „darauf“ binds to it; under the
Fix page's accessibility card it reads as the card's own next step. „unter Android 13 oder
neuer“ inside the wenn-clause scopes as English does (the paragraph exists only on 13+). du
imperatives throughout (tippe, öffne, tippe, wähle). The three in-app alerts: see the known gap
below.

**Cards, title then line.** Xiaomi: „Autostart zulassen“ over the search word „Autostart“ and
„lass ihn … zu“ (der Autostart); „Akkunutzung auf „Keine Einschränkungen“ stellen“ over a line
that names the entry by version and the value to pick; the lock card's „Bei manchen Versionen
ziehst du die Karte stattdessen nach unten.“ is natural instruction German. Huawei: the path,
then the switches, all five labels official. OPPO and vivo: search word, the battery step as its
own sentence, then the hedged effect (last sentence byte-identical in both, as in English).
Samsung: „Öffne in den Akkueinstellungen „Grenzen der Hintergrundnutzung“ und füge … zu „Apps,
die nie im Standby sind“ hinzu.“ matches its title, and „Standby“ is Samsung's own German word for
sleep. Generic battery: the title echoes AOSP's „Soll die App immer im Hintergrund ausgeführt
werden?“, and the line's „die App“ avoids an „es“ that could be the Smartphone. Tile: „Damit
schaltest du … von jedem Bildschirm aus wieder ein.“ The three two-span lines carry both spans
and read naturally with the name twice. Closed and stopped stay apart as in the first pass
(„beendet“, „nach dem Beenden“ for close; „stoppt“ for stop).

**Labels.** Huawei DE official (first pass): „App-Start“, „Automatisch verwalten“, „Auto-Start“,
„Sekundärer Start“, „Im Hintergrund ausführen“. Samsung DE official (first pass): „Grenzen der
Hintergrundnutzung“, „Apps, die nie im Standby sind“. vivo (Huawei-authored, secondary):
„Autostart“, „Hohe Akkunutzung im Hintergrund“. OPPO, checked today through a search summary
(secondary): TechBone gives OxygenOS 12 „Einstellungen → Apps → Automatisch starten“
(techbone.de/oneplus/smartphone/apps-autostart-aktivieren-oder-deaktivieren) and ColorOS 13 „App →
Akkuverbrauch → Automatisch Starten erlauben“
(techbone.de/oppo/smartphone/apps-automatisches-starten-einer-app-zulassen); an older OxygenOS
guide (schieb.de/766343) has „Berechtigung → Autostart“. A search for „Automatisch starten“
matches both current forms and „Autostart“ only the old one, so the translator's choice over the
Huawei-authored „Autostart zulassen“ stands; the title's generic „Autostart“ and „lass den
Autostart … zu“ bridge to it without confusion. Xiaomi, two TechBone pages read today (HyperOS 2,
Android 15, secondary): „Einstellungen → Apps → Hintergrund-Autostart“
(techbone.de/xiaomi/smartphone/autostart-von-apps?from=12), which contains the search word
„Autostart“, and the per-app „Apps → App-Info → Akku“ with „App einschränken“ and, in its FAQ,
„Keine Einschränkungen“ (techbone.de/xiaomi/akku-optimierung-fuer-apps-deaktivieren-oder-aktivieren).
That supports „Akku“ for HyperOS 2 and the value; „Energiesparmodus“ (MIUI / HyperOS 1) and
„Energie“ (HyperOS 3) stay unverified (known issue 2), and another TechBone article says „Keine
Beschränkungen“, as the first pass recorded. The card opens the per-app screen itself, so the
list matters on the fallback path only. „Systemeinstellungen von PlayTranslate“ for "app
settings" keeps the line from pointing into PlayTranslate's own settings and matches
`a11y_stuck_message_xiaomi`'s „Systemeinstellungen der App“.

**Toast, then App info.** „Die Seite fehlt auf diesem Smartphone. Suche die Option in den
Einstellungen.“ wraps to 2 lines at 296 dp (line 1 284 dp) and at 320 dp (306 dp). „Die Seite“,
not „Diese“, keeps it off the App-Info page opening underneath; „Option“ avoids „Einstellung …
Einstellungen“ and echoes the kill notice's „Optionen ansehen“, which leads to this page.
Dropping "instead" was a choice, not a constraint („… Suche die Option stattdessen in den
Einstellungen.“ also fits: 284/272 dp at 296, 306/250 dp at 320); the sentence reads complete
without it, and sentence 1's „auf diesem Smartphone“ carries English's "your phone's".

**Stuck alert, as a set.** Title, the two-sentence body, the repair line and, on Xiaomi, the
paragraph whose two settings now say what the two Xiaomi cards say („Autostart … zulassen“,
„Akkunutzung … auf „Keine Einschränkungen““). Two „möglicherweise“ in separate paragraphs are fine.

**The first pass's keys, final read.** Email flow, Support rows, kill notice (each body alone
and with „Das Symbol ist jetzt wieder da.“), intro, empty label, accessibility and restart lines,
card titles: nothing new. Widths reproduce: `settings_support_keep_running_subtitle` 226 dp
(whole at 249), Report a bug's first sentence 214 dp, toolbar „Symbol verschwindet?“ 219 of 272
dp, `email_no_app_fallback` 2 lines at 296 and 320 dp with the address whole on line 2. Row and
page titles are byte-identical; the tile title byte-matches `quick_tile_add_row_title`.

**Register and typography.** du throughout, no Sie/Ihr/Ihnen in the 44 keys (the 39 plus the 5
follow-up keys outside them); „ “ balanced; no straight quotes, em dashes or double spaces.

**Known gap, English source (reported, not a German finding).** As the translator noted, „der
Schalter“ names no switch in the three `a11y_required_*` alerts, exactly like English's "the
switch". It is sharpest after `a11y_required_enhanced_message`: that alert opens from the
„Verbesserte automatische Übersetzung“ row, whose own switch (unchecked, not greyed) sits right
behind the card, and the sentence before says „diese erweiterten Steuerelemente“, so the in-app
switch is the nearest candidate in both languages. If English names it ("if PlayTranslate's
switch in accessibility settings is greyed out"), German follows as „Wenn der Schalter für
PlayTranslate in den Bedienungshilfen unter Android 13 oder neuer ausgegraut ist, …“ (with
whatever span English adds).

### Verdict (round 1)

0 🛑, 0 ❌, 0 ⚠️, 1 💬. **PASS** for the 15 follow-up keys and the final review of the first
pass's 39 remaining keys. The 💬 (`keep_running_vivo_autostart_line`, move „für die App“ behind
the object) is optional and costs nothing to take. One English-source gap is reported above for
the developer.

### Follow-up round 2 (2026-10-07), final review after applying round 1

Mechanical layer re-run: `python3 TOOLS/mech_check.py F2/keys2.txt de` reports "checked 1
locales x 15 keys; problems: 0" (every key present; `<xliff:g>` spans, `app_name2` included,
byte-identical to EN; none of the 15 has a printf placeholder; `\n` counts match; no
unescaped `'`/`"`, stray tags, double spaces or edge whitespace). The same check reports
"checked 1 locales x 39 keys; problems: 0" over the first pass's remaining keys
(`…/scratchpad/keys.txt`) and "checked 1 locales x 3 keys; problems: 0" over
`F2/keys-extra-f2.txt`. `python3 scripts/l10n_diff.py --locale
app/src/main/res/values-de/strings.xml` reports `missing=0 orphan=0 modified=0`, "in sync".
The file parses as XML (1047 names, no duplicate). Against `HEAD` the string-level changes are
exactly the 42 added keys, the two changed stuck-alert keys and four deletions
(`restricted_settings_title` / `_message` and the first pass's two orphans).
`keep_running_huawei_close_after_lock_title` / `_line` are absent, and the 15 values equal
`F2/frag/de.src`.
**No 🛑 build-breaking issues.**

**Round-1 fixes:**
- `keep_running_vivo_autostart_line` (💬, move „für die App“ behind the object): applied,
  byte-identical to the suggestion („Lass dann in den Akkueinstellungen hohe Akkunutzung im
  Hintergrund für die App zu.“). Only that phrase moved. The last sentence is still
  byte-identical to the OPPO line's, as in English. Under the title „Autostart und hohe
  Akkunutzung im Hintergrund zulassen“, „für die App“ now attaches only to the allowing or to
  „Akkunutzung“, which mean the same thing, so the "the app's battery settings" reading has
  not come back.
- The first pass's fixes, confirmed in round 1, are still in the file: `kill_notice_restored`
  („Das Symbol ist jetzt wieder da.“), `keep_running_accessibility_line` („…, den die
  Speicherbereinigung kaum erreicht.“), `keep_running_xiaomi_lock_line` („Öffne die Übersicht
  der letzten Apps, …“), `keep_running_xiaomi_autostart_title` („Autostart zulassen“), „…
  stellen“ in `keep_running_xiaomi_battery_title`, and the tile line's „von jedem Bildschirm
  aus … wieder ein“.

#### Findings (round 2)

No new findings.

**Fresh read: checked, no finding.**
- **The addendum after its six hosts:** the two system dialogs, the three OverlayAlert
  messages and the accessibility card line, each composed as `message + "\n\n" + addendum`.
  It reads as a closing paragraph every time, and its four imperatives (tippe, öffne, tippe,
  wähle) run in English's order. „App-Info“ and „Eingeschränkte Einstellungen zulassen“ are
  AOSP's exact labels. The OverlayAlert message scrolls above the buttons, so the German
  length costs nothing. The English-source gap round 1 reported (the unanchored "the switch"
  after the three in-app alerts) is unchanged in English; it is still not a German finding.
- **The stuck alert:** the body is `HEAD` minus exactly the cause sentence. The Xiaomi
  paragraph's two steps repeat the two Xiaomi card titles.
- **Each card, title then line, per ROM, then the shared cards:**
  - Xiaomi: in „lass ihn … zu“, „ihn“ can only be „der Autostart“. The battery entries are
    listed in English's order.
  - Huawei: all five labels are official.
  - OPPO: „Automatisch starten“ is secondary, as round 1 recorded.
  - vivo: the search word and the line match the title (Huawei-authored label, secondary).
  - Samsung: both labels are official, and „Standby“ is Samsung's own word.
  - Generic battery card: the title echoes AOSP's „Soll die App immer im Hintergrund ausgeführt
    werden?“.
  - Close („beendet“) and stop („stoppt“) stay apart. The hedged effects stay hedged
    („womöglich“), and the battery line's verified effect stays plain, as in English.
- **Placeholder grammar:** PlayTranslate never takes an article or a genitive -s („von
  PlayTranslate“, „für PlayTranslate“). None of the three two-span lines uses „es“ for the app,
  so no pronoun can bind to the wrong noun: OPPO and vivo say „die App“ after the second
  mention, and the Xiaomi line needs no pronoun.
- **The toast, then App info:** re-measured with `TOOLS/Wrap` at 14 sp. It is 483 dp in all and
  wraps to 2 lines at 296 dp (284 + 195 dp) and at 320 dp (306 + 173 dp).
- **Register and typography** (checked by script over the 15): du only, no Sie/Ihr/Ihnen. The
  „ “ quotes are balanced and never nested, with no other quote characters and no em dash.
  Every subordinate clause has its comma.
- **Web checks: 3 of 4.**
  - One search for the German name of HyperOS 3's per-app battery entry found no German source,
    so „Energie“ stays unverified (known issue 2). Its summary attributes „Energiesparmodus“ as
    the HyperOS 1 entry to TechBone (secondary, not read).
  - One fetch of a German OnePlus manual URL, built from the French one's pattern, returned 404.
  - One search of oneplus.com and oppo.com for the German auto-launch label found no German
    page.

#### Verdict (round 2)

**PASS** (0 🛑, 0 ❌, 0 ⚠️, 0 💬). The one round-1 fix landed exactly as suggested, and nothing
around it broke. The 15 follow-up keys and the first pass's 39 keys have no open items. Two items
carry over, neither blocking:
1. A device check of the unverified Xiaomi and OPPO labels (known issue 2).
2. The English-source "the switch" gap that round 1 reported.

## Delta review 2026-10-14 (Bilibili Index-Translate: 3 keys)

Mechanical layer: `python3 scripts/l10n_diff.py --locale app/src/main/res/values-de/strings.xml` reports `missing=0 orphan=0 modified=0`, "in sync". The three keys are present once each, beside the same neighbours as in English, and the file parses as XML. This delta has no `<xliff:g>`, placeholder, plural, markup, apostrophe, ASCII quote or dash. "Bilibili" stays in Latin script, twice in the note. **No 🛑 build-breaking issues.**

Render code read before reviewing: the note is `tvProviderNote` (RowSubtitle, wraps, no `maxLines`), shown in place of the API-key section under the untranslated title "Bilibili Index-Translate". The picker line is a 13 sp wrapping TextView, used when the account takes no key. The keyless body appears under `tr_service_remove_title_fmt` for Lingva and Bilibili Index-Translate.

No findings.

Clean areas: The note keeps all three English facts: free and keyless; run by Bilibili, with no published limits; the captured text goes to Bilibili. «Betrieben von Bilibili, das dafür keine Nutzungslimits veröffentlicht» uses the neuter relative pronoun for the brand, and «dafür» carries "for it". «Nutzungslimits» is in line with «Tageslimit» (`translation_error_daily_quota`). «Der aufgenommene Text» is the captured-text term of `tr_service_order_footer` and `history_hide_translations_toggle_subtitle`, and «API-Schlüssel» is `llm_backend_api_key_label`. The note has no pronoun, so du/Sie does not arise. The keyless picker line keeps the sibling's first sentence and its «gib über „Benutzerdefiniert…“ eine Modell-ID ein» byte for byte. „Benutzerdefiniert…“ matches `llm_backend_model_custom_entry` and keeps the sibling's „ “ quotes. «Versuche es später erneut» is the file's du-form retry («versuche es erneut», `settings_ocr_download_failed`, `yomitan_update_busy_message`). Read as one screen, the delete alert is «Lingva entfernen?», then «Dadurch wird der Dienst aus der Liste entfernt.», then the button «Entfernen». The body is the sibling without its key clause, and it uses entfernen (remove), not löschen, since nothing is deleted.

### Disposition (2026-10-14)

No findings; nothing to apply.

## Delta review 2026-10-27 (PlayTranslate Cloud: 24 keys; plus the owed review of 15 keys localized outside the sync)

Mechanical layer: `python3 SP/mechcheck.py <the 39 keys>` reports "39 keys x 13 locales: 0 problems", with no line for de (every key present; `<xliff:g>` spans byte-identical to English; placeholder multiset, `<b>`, `\n`, `\{ \}`, `&lt;/&gt;/&amp;` counts match; no unescaped `'` or `"`; no edge or double space; the file parses as XML); `python3 scripts/l10n_diff.py --locale app/src/main/res/values-de/strings.xml` reports `missing=0 orphan=0 modified=0`, "in sync". **No 🛑 build-breaking issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| pt_cloud_key_hint | ⚠️ | Füge den Schlüssel ein, den du erhalten hast | Füge den erhaltenen Schlüssel ein | Clipping confirmed in code: the hint sits in a `singleLine` 13 sp monospace EditText (`activity_pt_cloud_settings.xml`), so it never wraps and is cut at the padding edge with no ellipsis. Android's monospace, Droid Sans Mono, advances 0.6 em (font metric from memory), 7.8 dp a character. The 44 characters need 343 dp; the field gives 280 dp on a 360 dp phone (313 at 393, 331 at 411), so a 360 dp phone cuts it inside „erhalten“: „Füge den Schlüssel ein, den du erhal“. The suggestion is 33 characters (257 dp). It keeps the du imperative and `hint_deepl_key`'s „einfügen“, and „den erhaltenen Code/Schlüssel“ is the everyday German pattern. Outside the delta and on another page: the reviewed `hint_deepl_key` (40 characters, 312 dp) clips the same way at 360 dp. |
| anki_screenshot_crop_instruction | ⚠️ | Ziehe die Kanten, um den Screenshot zuzuschneiden | Ziehe die Kanten zum Zuschneiden | Clipping confirmed in code: `RegionEditorControls.pill` is `isSingleLine` with `ellipsize=END` at 14 sp, with a 16 dp margin and 16 dp padding on each side. The review sheets open the crop editor as a full-screen dialog, which leaves 296 dp of text on a 360 dp portrait phone; the workspace page sits in a card inset 12 dp, which leaves 272 dp. The current text measures 332 dp (Arial) and ends „…Screenshot zuzus…“. English is 215 dp. The suggestion is 220 dp. „zum Zuschneiden“ is the file's „tippe zum Fokussieren“ (`camera_no_text_hint`) pattern, it still opens like `region_overlay_drag_instruction` („Ziehe die Kanten, …“), and the screenshot is the only thing on the page. |
| pt_cloud_ocr_toggle_title | 💬 | Bildschirmtext erkennen | Text erkennen | „Bildschirmtext“ is the lexicalized name of Btx, the Bundespost's videotex service (that is Duden's entry, from memory). In context it reads as "screen text", but older readers will hear the service. „Text erkennen“ pairs with the second switch, „Text übersetzen“, and echoes the section header „Texterkennung (OCR)“ and `ocr_source_label` „Erkannt von …“. |
| llm_backend_thinking_subtitle | 💬 | Das Modell denkt nach, bevor es antwortet. Langsamer, und das Nachdenken wird als Ausgabe-Tokens abgerechnet. | Das Modell denkt nach, bevor es antwortet. Das ist langsamer, und das Nachdenken wird als Ausgabe-Tokens abgerechnet. | „Langsamer, und …“ uses „und“ to join a verbless comparative to a full clause, which is English's shape. „Das ist langsamer“ makes it one sentence of two clauses. The sibling `llm_backend_reasoning_subtitle` can stay as it is, because „Je höher, desto langsamer“ is an idiom. |

### Clean areas (checked, no findings)

**Translation error pill** (`TranslationErrorMessages`, `TranslationErrorPills`: 14 sp, `maxLines=2`, most of the display wide). „PlayTranslate Cloud: läuft nicht“ has the family's shape: the service name, a colon, then a lowercase status, since no sentence follows (Duden). It reads like its nearest siblings „reagiert nicht“ and „keine Verbindung möglich“, and it fits on one line.

**PlayTranslate Cloud page.** The two `settings_row_switch` rows wrap (no `maxLines`). Their titles are a pair of infinitives, like the file's „Textverlauf speichern“ (one finding on the first title's noun). „Stärkere OCR auf einer Server-GPU“ takes OCR as feminine (die Texterkennung); nothing in the file fixes another gender, since it uses „OCR“ without an article („OCR erkennt den Text …“). GPU is feminine too. „Die ganze Leistung deines Geräts bleibt fürs Spiel“ is idiomatic (bleiben für, as in „mehr Zeit bleibt für …“). In „…, für jede Aufgabe wird das beste gewählt“, lowercase „das beste“ stands for the implied „Modell“ (Duden), and the comma joins two main clauses. For the key, „Client-Schlüssel“ sits beside „API-Schlüssel“ (`llm_backend_api_key_label`) and „Schlüssel ••••“ (`tr_service_key_tail_fmt`), and the hint uses `hint_deepl_key`'s verb (width finding above). The status row is „Dienst“, the file's word for a service („der Dienst“ in `tr_service_remove_message`, „den Dienst“ in `a11y_stuck_message`). Its values are Läuft, Startet, Läuft nicht, Keine Verbindung möglich, Unerwartete Antwort (500), Wird geprüft and Nicht geprüft. The three that pair with pill strings match them word for word („keine Verbindung möglich“, „unerwartete Antwort“, „läuft nicht“), capitalized as standalone values. „Wird geprüft“ follows the file's „Nutzung wird geprüft…“ (`tr_service_status_loading`); AOSP's „Wird überprüft…“ would also be correct. The value shares one row with the title, and the longest value (25 characters) fits.

**Settings hub, Configure card** (`cloudDigest`; `settings_row_hub.xml` summary `singleLine`, `ellipsize=end`, 13 sp, 216 dp on a 360 dp phone). All four values show whole: „Server-OCR und -Übersetzung“ (179 dp), „Nur Server-OCR“ (96), „Nur Übersetzung“ (98) and „Aus“. „Aus“ is the History cell's off word („Aus · Liste der aufgenommenen Sätze“). The hyphen in „-Übersetzung“ correctly stands in for the shared „Server-“ (Duden: „Bahnhofsvorplatz und -halle“). „Server-“ renders "Server-grade" as the English comment defines it: on the server, not on the device.

**Capture & overlay, OCR section** (`bindCloudOcrRow`). „Server-OCR, keine Last auf dem Gerät“ has the "trait, trait" shape of the engine notes below it („Findet kleinen Text, langsamer“, „Flott, auch bei viel Text auf dem Bildschirm“) and uses the hub's „Server-OCR“.

**Translation services page** (`PtCloudBackend.status`, `tvRowSubtitle2`, which wraps). „Die besten bezahlten Übersetzungsmodelle inklusive“ stands where other rows read „Konto erforderlich“. A trailing „inklusive“ is everyday German pitch („Frühstück inklusive“), and „bezahlte“ is the usual word for paid content.

**Floating icon quick menu** (contentDescription). „PlayTranslate Cloud: verfügbar“ and „…: nicht verfügbar“ use `backend_status_unavailable_default`'s „Nicht verfügbar“ and AOSP's media-route pair „Verfügbar“ / „Nicht verfügbar“ (framework values-de), lowercase after the colon as in the pill.

**Fix disappearing icon toast** (`openFirst`, LENGTH_LONG). „Die Seite ließ sich nicht öffnen. Suche die Option stattdessen in den Einstellungen.“ now says what the English says: the screen could not be opened, so search Settings instead. The old "missing on this phone" is gone. It wraps to 2 lines at 296 dp (258 + 251 dp) and at 320 dp. „Die Seite“ and „Option“ are the 2026-10-07 decisions, kept. „Suche … in den Einstellungen“ is the cards' own wording („Suche in den Einstellungen nach …“). There is no room for English's "your phone's": „… in den Einstellungen deines Geräts.“ needs a third line at 296 dp, which Android drops.

**Part B.** The group headers go through `addGroupHeader`, which uppercases with `Locale.ROOT`. For these words that gives the same result as German casing (no ß): KONJUGATION, DEKLINATION and FORMEN, beside DEFINITIONEN. Each is a single noun and the standard grammar term. „Screenshot zuschneiden“ pairs with „Screenshot entfernen“ on the button beside it; the workspace crop page hides its header, so this string is mainly that button's label. The crop instruction keeps its sibling's „Ziehe die Kanten, um …“ (width finding above). „Denkmodus“ and „Denkstufe“ both use „Denk-“, as the two English comments require. „Wie viel das Modell nachdenkt, bevor es antwortet.“ follows the file's „Wie oft der Spielbildschirm … aufgenommen wird.“ (`settings_capture_interval_hint`), and „Ausgabe-Tokens“ matches the file's „Tokens“ (`tr_service_status_usage_today_fmt`). The segments Aus, Minimal, Niedrig, Mittel and Hoch are 7 characters or fewer and at most 45 dp at 13 sp. A four-segment row leaves about 56 dp per label at 360 dp (`buildPillToggle` shrinks 13 to 10 sp before it ellipsizes), so none shrinks. „Aus“ is the file's off word. „Mehr laden (2)“ (13 sp, `maxLines=1`) reads well beside the lens's „Auch möglich“ and „Wird nachgeschlagen…“.

**Outside the delta: code, not a string (read from code, not seen on a device).** The cooldown line under the cloud page's status row is `cooldownLine(…, PtCloudService.unavailableDescription(), …)`. `PtCloudErrors` records that description from English constants („Not running“, „Rate limited“, „Server error“), so a German device can show „Läuft nicht“ with „Not running · Neuer Versuch um 14:05“ under it. The Translation services rows build the same line the same way for the other backends („Connection failed“), so this is app-wide and predates the delta. It is not a German finding.

### German: register, compounds, widths

- **du.** „deines Geräts“ and „den du erhalten hast“, plus the imperatives Füge, Suche and Ziehe. A script over all 39 values finds no Sie, Ihr, Ihre or Ihnen. None of the 39 has a quotation, so „ “ does not come up.
- **Compounds.** Hyphenated where an acronym or loanword meets a German noun: Server-OCR, Server-GPU, Client-Schlüssel and Ausgabe-Tokens (the file's API-Schlüssel and OCR-Tool pattern). Closed and ordinary: Übersetzungsmodelle, Denkmodus and Denkstufe. „Bildschirmtext“ is the one that carries another meaning (💬 above).
- **Widths read in code** (360 dp phone). Hub summary: 216 dp, one line. Toast: 296 dp, two lines. Crop pill: 296 dp (review sheets) and 272 dp (workspace), one line. Key field: 280 dp, monospace, one line. Level segment: about 56 dp, autosized. Error pill: two lines. The switch subtitles, the services status line and the Capture row subtitle all wrap.

### Disposition (2026-10-27)

All four findings applied: `pt_cloud_key_hint` „Füge den erhaltenen Schlüssel ein“ (fits the one-line monospace field), `anki_screenshot_crop_instruction` „Ziehe die Kanten zum Zuschneiden“, `pt_cloud_ocr_toggle_title` „Text erkennen“ (pairs with „Text übersetzen“ and avoids Btx), and `llm_backend_thinking_subtitle` „… Das ist langsamer, und …“. The out-of-delta note on `hint_deepl_key` was verified (same monospace field style; de and tr both measure about 313 dp against 280 dp) and is left for the next sync, since it is a reviewed string outside this scope. The cooldown line's English description is a code finding, verified in code; reported, not fixed.

### Round 2 (2026-10-27), final review after applying round 1

Mechanical layer: `python3 SP/mechcheck.py <the 39 keys>` reports "39 keys x 13 locales: 0 problems", with no line for de (every key present; `<xliff:g>` spans byte-identical to English; placeholders, markup and escapes match; no unescaped `'` or `"`; the file parses as XML); `python3 scripts/l10n_diff.py --locale app/src/main/res/values-de/strings.xml` reports `missing=0 orphan=0 modified=0`, "in sync". **No 🛑 build-breaking issues.**

Round-1 changes checked. All four values are byte-identical to round 1's suggestions, and the file's hash equals `SP/locale-hashes-after-fixes.txt`. Against the sync's drafts (`SP/drafts.py`), only the two Part A keys below changed. Against `HEAD`, only the two Part B keys below changed.
- `pt_cloud_key_hint`, „Füge den erhaltenen Schlüssel ein“: confirmed.
  - Width: 33 characters are 257 dp of advance at 13 sp in a 0.6 em monospace (258 dp measured in Menlo). The `singleLine` monospace field gives 280 dp on a 360 dp phone; re-read in `activity_pt_cloud_settings.xml`: 14 dp page, 16 dp card and 10 dp field padding on each side.
  - Wording: „einfügen“ is `hint_deepl_key`'s verb and AOSP's „Einfügen“. „den du erhalten hast“ is gone, so the imperative „Füge“ now carries the du register on its own.
- `anki_screenshot_crop_instruction`, „Ziehe die Kanten zum Zuschneiden“: confirmed.
  - Width: 220 dp (Arial, 14 sp) in the `isSingleLine`, `ellipsize=END` pill. The pill has 296 dp in the review sheets' full-screen dialog and 272 dp in the workspace card (`pt_workspace_inset` 12 dp, then 16 dp of margin and 16 dp of padding a side).
  - Shape: it still opens like `region_overlay_drag_instruction` („Ziehe die Kanten, …“).
- `pt_cloud_ocr_toggle_title`, „Text erkennen“: confirmed. It pairs with „Text übersetzen“ and uses the file's OCR verb („Erkannt von …“, „Texterkennung (OCR)“). Its subtitle still says OCR, which ties the row to the hub's „Nur Server-OCR“.
- `llm_backend_thinking_subtitle`, „… Das ist langsamer, und das Nachdenken …“: confirmed. „Das“ refers back to the first sentence, as in „Das ist zwar langsamer, aber …“. The subtitle wraps, and the sibling `llm_backend_reasoning_subtitle` („Je höher, desto langsamer, …“) is unchanged.

#### Findings (round 2)

No findings.

Fresh read of all 39 values (checked, no finding):
- **Error pill.** „PlayTranslate Cloud: läuft nicht“ has the family's lowercase status after the colon („reagiert nicht“, „keine Verbindung möglich“). Only `PtCloudErrors` raises `NOT_RUNNING`, so no other service name fills it. It fits on one line of the 14 sp pill (`maxLines=2`).
- **Cloud page.** The switch subtitles wrap.
  - Genders: „Stärkere OCR“ and „einer Server-GPU“ are feminine, as the section header „Texterkennung (OCR)“ implies.
  - „das beste“ is lowercase because it stands for „Modell“.
  - Key: „Client-Schlüssel“ matches „API-Schlüssel“ and „Schlüssel ••••“.
  - Status row: under „Dienst“, the three values that echo pill strings match them word for word. The longest value, „Unerwartete Antwort (500)“ (153 dp at 13 sp), fits beside the title in the 300 dp row.
- **Hub** (`settings_row_hub.xml`: 13 sp, `singleLine`, 216 dp). All four summaries fit on one line; the widest, the pitch, is 179 dp. „Aus“ is the History cell's off word.
- **Capture & overlay row and services line.** Both wrap. The Capture & overlay row reads „Server-OCR, keine Last auf dem Gerät“. Each has the shape of its neighbours.
- **Screen-reader labels.** „verfügbar“ / „nicht verfügbar“, as in `backend_status_unavailable_default`.
- **Toast.** It wraps to 2 lines at 296 dp: „Die Seite ließ sich nicht öffnen. Suche die“ / „Option stattdessen in den Einstellungen.“
- **Part B.**
  - `uppercase(Locale.ROOT)` gives KONJUGATION, DEKLINATION and FORMEN (no ß).
  - „Denkmodus“ and „Denkstufe“ share „Denk-“.
  - The widest level label, „Minimal“ (48 dp in bold at 13 sp), fits the roughly 56 dp a four-segment row leaves.
  - „Mehr laden (2)“ shows „Wird nachgeschlagen…“ in the same row while it loads.
- **Register and typography** (checked by script over the 39). No Sie, Ihr or Ihnen, and no quotation mark, dash or NBSP.

#### Verdict (round 2)

**PASS** (0 🛑, 0 ❌, 0 ⚠️, 0 💬). All four round-1 fixes landed exactly as suggested and broke nothing around them, and the fresh read of the 39 keys found nothing new. Two recorded items stay open. Neither blocks the sync, and neither changes these strings:
- `hint_deepl_key` clips in the same kind of monospace field. It is outside the scope and left for the next sync.
- The cloud page's cooldown line can show its English description. This is a code finding.

### After the final review (2026-10-27)

At the developer's request, `hint_deepl_key` was changed after round 2: «Füge hier deinen DeepL-API-Schlüssel ein» measured 312 dp in the DeepL page's 276 dp one-line monospace key field (Droid Sans Mono, 13 sp) and was cut inside its verb. It is now «DeepL-API-Schlüssel einfügen» (218 dp), in the infinitive the file's other hints use («Wörter suchen», «Sprachen suchen»). Not yet independently reviewed.

## Delta review 2026-11-16 (Ask and word explain, voice service, imported recordings, PlayTranslate Cloud account, Anki notes, Japanese part-of-speech labels: 206 new keys and 7 changed)

Mechanical layer: `mech_check.py --locale de --aapt2` -> `de: 213 keys checked, 0 errors, 2 warnings, aapt2 ok` (both warnings are "identical to English": `pt_cloud_display_name_alpha` and `pt_cloud_code_label`, judged below); `l10n_diff.py` against `l10n-sync` -> `missing=0 orphan=0 modified=7`, the 7 being the delta's MODIFIED keys, each already carrying the new English meaning (the tag has not moved). **No 🛑 issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| pt_cloud_terms_title | ⚠️ | Bedingungen und Datenschutz | Bedingungen &amp; Datenschutz | The terms page's MaterialToolbar title is one ellipsized line at 22 sp Roboto Regular (M3 TitleLarge). The 56 dp back button and 4 dp title margins on each side leave 296 dp at 360 dp. The current title measures 298.3 dp (kerning changes nothing), so a 360 dp phone shows „Bedingungen und Datensch…“. It fits only from about 362 dp. The „&amp;“ form is 275.3 dp and is the usual German way to write such a title („AGB &amp; Datenschutz“). „Nutzungsbedingungen …“ is 368 to 391 dp, so the translator was right to drop it. |
| settings_pt_cloud_summary_trial | 💬 | Kostenloser Testzeitraum bis <xliff:g id="end" example="Nov 3">%1$s</xliff:g> | Testzeitraum bis <xliff:g id="end" example="Nov 3">%1$s</xliff:g> | The hub summary is one ellipsized line at 13 sp in about 216 dp. The code formats the date as „MMM d“, which is „Sept. 28“ or „März 28“ in German (see the source-side notes). With those dates the line is 219.6 to 219.9 dp, so the ellipsis cuts the day: „bis Sept. 2…“. The short form is about 140 dp. It also reads like the hub's next state, „Testzeitraum beendet“, and the pill drops „kostenlos“ in the same way. |
| ask_no_llm_message | 💬 | Fragen zu diesem Satz beantwortet ein KI-Modell. Füge unter „Übersetzungsdienste“ einen Online-KI-Dienst hinzu oder schalte ein Modell auf dem Gerät ein. | Fragen zu diesem Satz beantwortet ein KI-Modell. Füge unter „Übersetzungsdienste“ einen Online-KI-Dienst hinzu oder aktiviere ein Modell auf dem Gerät. | On Übersetzungsdienste the on-device models are aktiviert/deaktiviert: `offline_backend_enabled_cd` „Aktiviert“, „… deaktivieren?“, „Nur deaktivieren“, `hymt_legal_agree` „… aktivieren“. The alert should use the verb the user will find on that page. |
| anki_notes_hint | 💬 | Füge dieser Karte eine Anmerkung hinzu | Anmerkung zu dieser Karte hinzufügen | The file writes field hints in the infinitive: `yomitan_alias_hint` „Spitznamen hinzufügen“, „Wörter suchen“, „Sprachen suchen“, `hint_deepl_key` „… einfügen“. The suggestion is 275 dp, against 286 dp now. |
| ask_question_hint | 💬 | Stelle deine eigene Frage… | Eigene Frage stellen… | Same infinitive convention for field hints. 154 dp, against 188 dp now; either fits beside the 36 dp send button. Optional: the current hint is natural. |
| tts_recordings_section_header | 💬 | Importierte Aufnahmen | Importierte Sprachaufnahmen | In this file „Aufnahme“ on its own mostly means the screen capture (Bildschirmaufnahme, Aufnahmebereich, „aus einer neuen Aufnahme“). The group's own subtitle and errors already say „Sprachaufnahmen“. The capitalized header is about 219 dp with its 0.12 em letter spacing and wraps freely. |

### Source-side notes

- `ask_no_llm_title` / `ask_no_llm_message`: the comments say the alert appears when the user taps a question or the field in the Ask section. It is also raised from places with no Ask section: the word page's "In this sentence" row (`WordDetailBottomSheet.kt:305`, `WorkspaceWordDetailPage.kt:247`), the word rows' explain button, and the drag lens over a game (`AskHosting.kt:81`). There, "Ask needs an AI model" and "Ask sends your question" name a section the user is not in. The German title („Für Fragen ist ein KI-Modell nötig“) and body („Fragen zu diesem Satz beantwortet …“) are generic and read correctly on every surface. This confirms the translator's note.
- Code, not strings: the hub's trial digest formats its date with `CooldownTimeLabel.format`, which uses a fixed `SimpleDateFormat("MMM d")`. In German that gives „Nov. 3“ (month first, which German does not write). The PlayTranslate Cloud page formats through `getBestDateTimePattern` and gives „3. Nov.“. So one trial end reads „bis Nov. 3“ in the hub and „bis 3. Nov., 15:42“ on the page. The existing cooldown line's date has the same root cause.
- Width, no change suggested (the state's words are shared by three surfaces): the pill `translation_error_terms_required` „PlayTranslate Cloud: Bedingungen nicht akzeptiert“ ellipsizes on a 360 dp phone held in portrait. The pill is 328 dp wide; logo, gear, × and padding take 154 dp, which leaves 174 dp of text per line, with `maxLines=2`. Line 1 is „PlayTranslate Cloud:“ (128 dp). Line 2, „Bedingungen nicht akzeptiert“, needs 180.9 dp, so it shows as „Bedingungen nicht akzep…“. It fits at 384 dp and wider (198 dp or more of text), and in any landscape layout. Shortening only the pill would split one state across the pill, the hub and the page, so this is left for the developer to weigh.

### Clean areas (checked, no findings)

**The translator's length decisions, measured** (Android's Roboto from the Robolectric jar; Roboto Bold extracted for the bold buttons):
- **`pt_cloud_show_terms` „Anzeigen“ (confirmed).**
  - Layout: the button is 14 sp bold with 16 dp padding a side and a 12 dp margin, in the terms card's 300 dp row (360 dp, less 14 dp of page padding and 16 dp of card padding on each side). The title beside it is 15 sp medium and wraps.
  - „Bedingungen anzeigen“: 143.6 dp of text, which leaves the title about 112 dp. „Bedingungen nicht akzeptiert“ (196.2 dp) would then break over three lines, since even „Bedingungen nicht“ does not fit.
  - „Anzeigen“: 58.6 dp of text, which leaves about 197 dp. The title fits on one line at 360 dp, by about 1 dp, and at worst wraps to two.
  - Meaning: the card's line „Lies und akzeptiere die Bedingungen, …“ says what is shown, and no other string quotes "Show terms".
- **`pt_cloud_terms_title`: the translator was right that „Nutzungsbedingungen …“ overflows.** The chosen form still clips by 2 dp at 360 dp (finding above).
- **`translation_error_trial_ended` without „kostenlos“ (confirmed).** At 174 dp of text, „Kostenloser Testzeitraum beendet“ needs 213 dp on line 2. It ellipsizes at 360 and 393 dp and fits only from about 404 dp. „Testzeitraum beendet“ (136.1 dp) fits at every width. It is also exactly the hub's and the page's wording for the state, so the drop makes the family more consistent.
- **The two trial buttons** (15 sp bold, full width, 24 dp of M3 padding a side, so 252 dp of text at 360 dp; each is a 56 dp slot that can hold two lines):
  - „PlayTranslate Cloud kostenlos testen“ is 251.3 dp kerned. It fits by under 1 dp at 360 dp. At worst it wraps to two lines inside the 56 dp button and is not cut.
  - „Kostenlosen Testzeitraum starten“ is 228.0 dp.
  - „PlayTranslate Cloud beitreten“ (Join) is 199.8 dp.
  - All three read naturally („kostenlos testen“ is the stock German call to action).

**The other one-line widgets:**
- `section_ask` „FRAGEN“ (about 42 dp).
- `ask_question_hint` (188 dp at 16 sp in about 270 dp).
- `ask_preset_grammar_breakdown` „Grammatikanalyse“ (101 dp at 12 sp medium, plus 20 dp of chip padding).
- `service_llm_badge` „KI“.
- `pt_cloud_email_hint` „name@example.com“ (13 sp, `singleLine`; the reserved domain is kept and „name@“ is the usual German placeholder).
- The toolbar title `pt_cloud_display_name_alpha` (272.8 dp of 296 dp).
- The hub's other digests: „Testzeitraum beendet“ 126 dp, „Mitgliedschaft inaktiv“ 124 dp, „Bedingungen nicht akzeptiert“ 168 dp.
- `section_words_count` „Wörter · 6“.
- `dictionary_title_builtin` „Integriert“, the same word as `settings_ocr_note_builtin` and the „integrierte Wörterbuch“ of `yomitan_single_dict_subtitle`. The WebView capitalizes it as INTEGRIERT, with no ß to trip on.
- The overlay mode options „Definitionen“ and „Keine“: the PillToggle shrinks 13 to 10 sp and sizes itself with `pillToggleFitWidthPx`. „Keine“ agrees with „Overlays“.
- Two-line text toast: „Zu Anki hinzugefügt (Sprachausgabe-Dienst nicht verfügbar, Gerätestimme verwendet)“ wraps in 2 lines at 296 dp (272.8 and 261.5 dp). The other pills fit in two lines at 174 dp:
  - „…: Testzeitraum beendet“
  - „…: Mitgliedschaft inaktiv“
  - „…: Dienst eingestellt“

**PlayTranslate Cloud, read as state families:**
- Trial: „Kostenloser Testzeitraum bis …“ on both the hub and the page.
- Trial ended: „Testzeitraum beendet“ on the pill, the hub and the page; „Testzeitraum am 3. Nov. beendet“ with a date.
- Inactive: „Mitgliedschaft inaktiv“ on the pill and the hub, „Mitgliedschaft inaktiv seit 3. Nov.“ and „Keine aktive Mitgliedschaft“ on the page.
- Terms: „Bedingungen nicht akzeptiert“ on all three.
- Closed: „Dienst eingestellt“, „Eingestellt“ and „PlayTranslate Cloud wurde eingestellt“.

Each state reads the same everywhere, and no two states share wording. After the colon the pills keep the family's convention: German noun capitals, lowercase otherwise („läuft nicht“, „zu viele Anfragen“).

On the page:
- The sign-in, code, account, Join, sign-out and error notices are idiomatic and use one term each: Konto, Anmeldecode/Code, Schlüssel, Testzeitraum, Mitgliedschaft, beitreten (as „Discord beitreten“), Bedingungen, eingestellt.
- „Neuen Code senden“ is echoed exactly as „sende einen neuen Code“ in `pt_cloud_code_invalid` and `pt_cloud_key_not_stored`.
- `pt_cloud_agree_terms` with its link filled in reads „Ich stimme den Bedingungen und Datenschutzhinweisen zu“. That is correct dative plural with one shared article. The link takes the form the sentence needs, as its comment allows.
- „Zustimmen“ and „Stimme den Bedingungen zu, …“ share the agree verb.
- The MODIFIED feature rows carry the new meaning and the old one is gone: „Leistungsstarke Bildverarbeitung“ and „Stärkere OCR auf einer Server-GPU, ohne die Leistung deines Geräts zu beanspruchen.“ replace „Text erkennen“ and „… bleibt fürs Spiel“, and „Premium-Übersetzungen“ replaces „Text übersetzen“.
- „Gerade offline“ matches „ist gerade offline“ in the notices.
- `pt_cloud_headline` „… auf Serverniveau“ is acceptable marketing German (the „auf Profi-Niveau“ pattern).

**Ask and „In diesem Satz“:**
- „Fragen“ works as the section name next to Original, Übersetzung and Wörter, and in „Fragen ein-/ausblenden“ (the `cd_toggle_*_visibility` pattern).
- „Gemini wird gefragt…“ / „Wird gefragt…“ follow „Wird nachgeschlagen…“.
- „Beantwortet von Gemini“ mirrors „Übersetzt von“.
- „Erneut versuchen“ byte-matches `update_error_retry`.
- The out-of-scope line reads correctly with PlayTranslate Cloud filled in.
- The spoiler line uses the section-hide verb „ausgeblendet“.
- The alert as a set: the title, the body and the button „Übersetzungsdienste“, which byte-matches `settings_cell_translation_services` and is quoted the same way in the body.
- On the word page: „IN DIESEM SATZ“ as the group header, „Erklären, wie dieses Wort verwendet wird“ as the row, and „In diesem Satz erklären“ for the screen reader.

**AI:** „KI“ is the one word throughout:
- the chip;
- „Erweiterte KI-Konfiguration“;
- „Online-KI-Übersetzern“ and „KI-Übersetzer“ in the two subtitles, where only LLM→KI changed against the old text;
- „KI-Modell“ and „Online-KI-Dienst“ in the alert;
- „Online-KI-Stimme“.

The `hymt_legal_message` precedent is „KI-Modell“. No user-facing „LLM“ is left except the debug row.

**Anki:**
- „Anmerkung/Anmerkungen“ for the user's note is kept apart from Anki's own „Notiz“ (`anki_first_field_unmapped`), which avoids a real collision.
- The group header, the picker option and the alert's quote are the same word.
- „keinem Feld zugeordnet“ uses the picker's „zuordnen“.
- The alert reads as one: title, body, „Trotzdem speichern“ (= `llm_prompt_save_anyway`) and Abbrechen.
- The Yomitan rows follow the file's „„Field“ von Lapis“ shape. The brand spans are intact.

**Voice service:**
- „Sprachausgabe-Dienst“ builds on the file's TTS term with its hyphenated compounds (Sprachausgabe-Engine, -Einstellungen, -Audio). Next to the device's „Sprachausgabe“ it reads as the connected kind, and the connect row's subtitle („Eine Online-KI-Stimme mit deinem eigenen API-Schlüssel nutzen“) makes the difference explicit.
- The failure lines read as one family (Der Dienst hat …).
- „Diensteinstellungen“ and „Modell“ are quoted byte-exact in `voice_service_failure_rejected_asked`, `voice_service_no_model_list_type_model` and `voice_service_model_not_listed_message`.
- The tokens `{text}`, `{voice}`, `{model}`, `{instructions}`, `{speed}`, `{language}`, `{language_name}` and `{key}` are untouched.
- „Sprechanweisungen“, „Der Dienst führt dieses Modell nicht“ and „Speichern noch nicht möglich“ are idiomatic.

**Imported recordings:**
- No language, no community name for the file and no website appear anywhere.
- „Diese Datei musst du dir selbst besorgen“ says the user sources the file.
- android.db stays as written („android.db-Datei“).
- The read failure follows „Download fehlgeschlagen: %1$s“.
- The remove alert („entfernen“ on the button, „gelöscht“ in the message) mirrors the English.

**Japanese POS:**
- The labels use the romanized class plus „-Verb“/„-Adjektiv“, as German learner material does, and „Transitiv“/„Intransitiv“ stand beside the class as the English does.
- „Kopula“, „Pränominal“, „(Sonderfall)“ and „(unregelmäßig)“ are used.
- No label holds „·“ or „/“.

**Register:** a script over the 213 keys found no Sie, Ihr or Ihnen. Every imperative is du: Füge, Lies, Schließe … ab, Verwende, Prüfe, Stimme … zu, Tippe, brich ab, Besorge dir.

### German appendix

- **Placeholders, with real values:**
  - „Gemini wird gefragt…“, „Beantwortet von Hy-MT2“.
  - „PlayTranslate Cloud beantwortet nur Fragen …“.
  - The code plurals: „… Er ist 1 Minute gültig.“ and „… Er ist 10 Minuten gültig.“ The categories are one/other, and each form is right.
  - „Kostenloser Testzeitraum bis 3. Nov., 15:42“, „Testzeitraum am 3. Nov. 2025 beendet“, „Mitgliedschaft inaktiv seit 3. Nov.“, „Mitglied bis 5. Dez., 15:42“. These are the page's locale patterns; for the hub's date see the source-side notes.
  - „Verwende beim Abschluss you@example.com, damit …“.
  - „1,2 GB von 5,8 GB kopiert“, „Sie umfasst nur 2,1 GB von 5,8 GB“.
  - „Das Modell tts-1 kann die folgenden Stimmen nicht verwenden.“
  - „Die Anfrage nannte die Stimme Coral und das Modell gpt-4o-mini-tts.“
  - „(HTTP 503)“.
  - „Overlays: Übersetzung. Zum Ändern tippen.“
- **The one capital „Sie“** in the delta (`local_audio_error_incomplete`, „unvollständig: Sie umfasst nur …“) is the pronoun for „die Datei“. It is capitalized because a full sentence follows the colon (Duden), and the singular verb „umfasst“ keeps it from reading as formal address.
- **The two mechanical warnings are correct German:** „PlayTranslate Cloud (Alpha)“ and „Code“ are written the same way in German.


### Disposition (2026-11-16)

All 6 findings in the table applied byte-exact (1 ⚠️: `pt_cloud_terms_title`; 5 💬: `settings_pt_cloud_summary_trial`, `ask_no_llm_message`, `anki_notes_hint`, `ask_question_hint`, `tts_recordings_section_header`). The CooldownTimeLabel.format date order is a code finding reported to the developer. The error pill «PlayTranslate Cloud: Bedingungen nicht akzeptiert» ellipsizes its last word at 360 dp portrait (181 dp needed, 174 dp available); the reviewer suggested no change because the wording is shared with the hub and the page, so it stays and is reported as open. After applying: `de: 213 keys checked, 0 errors, 3 warnings, aapt2 ok` (the new warning is the ampersand in the toolbar title, valid XML and usual German UI); only delta keys changed (scope check).

### Round 2 (2026-11-16), final review after applying round 1

Mechanical layer: `mech_check.py --locale de --aapt2` -> `de: 213 keys checked, 0 errors, 3 warnings, aapt2 ok` (the warnings: `pt_cloud_display_name_alpha` and `pt_cloud_code_label` identical to English, and the `&amp;` in `pt_cloud_terms_title`, all three judged correct in round 1 and its Disposition); `l10n_diff.py` against `l10n-sync` -> `values-de   missing=0  orphan=0  modified=7` (the 7 changed keys, each holding the new meaning); README `readme_l10n_check.py de` -> `[PASS] de -> readme/README.de.md` (the same with `--require-header`).

Round-1 changes checked (each compared byte for byte with round 1's `suggested` cell, then read beside its neighbours):
- `pt_cloud_terms_title` „Bedingungen &amp; Datenschutz“: landed. 275.3 dp at 22 sp, inside the toolbar's 296 dp at 360 dp. No string quotes the page title; `pt_cloud_terms_link` („Bedingungen und Datenschutzhinweisen“, the dative the sentence needs) was never meant to byte-match it.
- `settings_pt_cloud_summary_trial` „Testzeitraum bis …“: landed. 147.5 dp with „Sept. 28“ and 132.4 dp with „15:42“, inside the hub's 216 dp. Its page sibling `pt_cloud_trial_until` still says „Kostenloser Testzeitraum bis …“ (💬 below).
- `ask_no_llm_message` „… oder aktiviere ein Modell auf dem Gerät.“: landed. It matches the page's `offline_backend_enabled_cd` „Aktiviert“, and „Übersetzungsdienste“ still byte-matches `settings_cell_translation_services` and `ask_no_llm_open_services`.
- `anki_notes_hint` „Anmerkung zu dieser Karte hinzufügen“: landed. It sits in a multi-line field, and „Anmerkung“ matches `anki_group_notes`, `anki_content_notes` and `cd_anki_notes_clear`.
- `ask_question_hint` „Eigene Frage stellen…“: landed. 153.9 dp at 16 sp.
- `tts_recordings_section_header` „Importierte Sprachaufnahmen“: landed. It now matches „Sprachaufnahmen“ in `local_audio_load_subtitle`, `local_audio_error_not_database` and `local_audio_error_invalid_format`, and no other string quotes the header.

#### Findings (round 2)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| pt_cloud_trial_until | 💬 | Kostenloser Testzeitraum bis <xliff:g id="end" example="Nov 3, 3:42 PM">%1$s</xliff:g> | Testzeitraum bis <xliff:g id="end" example="Nov 3, 3:42 PM">%1$s</xliff:g> | The neighbour of round 1's hub fix. The English is the same on the hub and on the account card ("Free trial until"). The hub now reads „Testzeitraum bis 3. Nov.“ and the card „Kostenloser Testzeitraum bis 3. Nov., 15:42“. The state is still recognisable, so this is optional. With the change, the trial reads the same on both surfaces, as the trial-ended state already does („Testzeitraum beendet“ on the pill, the hub and the card). „Kostenlos“ is still said where the trial is offered: „… kostenlos testen“ and „Kostenlosen Testzeitraum starten“. |
| pt_cloud_intro | 💬 | Die genauesten Modelle für Texterkennung und Übersetzung sind zu schwer für ein Mobilgerät. <xliff:g id="service" example="PlayTranslate Cloud">%1$s</xliff:g> führt sie stattdessen auf einem Server aus: Du bekommst bessere Ergebnisse, und dein Gerät muss nichts davon leisten. | Die genauesten Modelle für Texterkennung und Übersetzung sind zu rechenintensiv für ein Mobilgerät. <xliff:g id="service" example="PlayTranslate Cloud">%1$s</xliff:g> führt sie stattdessen auf einem Server aus: Du bekommst bessere Ergebnisse, und dein Gerät muss nichts davon leisten. |  „Zu schwer für ein Mobilgerät“ copies the English "too heavy". In German it first reads as physical weight. German tech writing says a model is „zu rechenintensiv“ (or „zu groß“) for a phone. „Rechenintensiv“ also gives the closing „nichts davon“ (none of the computing) something to point back to. The rest of the string is unchanged. |

**The open pill, ruled: `translation_error_terms_required` stands.** I re-derived the layout from `TranslationErrorPills.buildRow` and it confirms round 1:
- The pill is the display less 2 × 16 dp, so 328 dp at 360 dp.
- Its text gets 174 dp: 328 dp less the 10 dp logo inset, the 28 dp logo, 10 + 2 dp of text padding, the 48 dp gear, the 8 dp gap and the 48 dp ×.
- The text is 14 sp, `maxLines=2`, ellipsized at the end.
- Line 1 can only hold „PlayTranslate Cloud:“ (128.1 dp), so the state gets line 2 to itself.
- „Bedingungen nicht akzeptiert“ is 180.9 dp (181.1 kerned), so it shows as „Bedingungen nicht akzep…“.

Every wording I measured either still clips or changes the state:
- „Bedingungen nicht bestätigt“ is 174.3 dp, so it still clips at exactly 174 dp. It would also bring a second verb into a page that says „akzeptiere“ / „akzeptiert sind“ / „Zustimmung“.
- „Bedingungen nicht angenommen“ (205.3) and „Bedingungen nicht zugestimmt“ (193.5, and wrong without the dative article) are longer.
- „AGB nicht akzeptiert“ (126.8) fits. But AGB is a legal term for contract terms, not terms of use and a privacy notice, and it would split the term from the „Bedingungen“ that the 8 other strings naming the terms use (the hub, and on the page the notice, its line, the paused note, the load and agree notes, the title and the link).
- „Zustimmung fehlt“ (110.6), „Zustimmung erforderlich“ (154.3) and „Zustimmung ausstehend“ (155.2) fit, but they drop what is not agreed to. On the hub, under the PlayTranslate Cloud cell, they do not say what is missing.
- „Bedingungen offen“ (117.9) and „Bedingungen ausstehend“ (157.5) fit, but they are vague, and the second also reads as terms the server still owes.
- „Bedingungen unbestätigt“ (155.6) fits, but it says the terms themselves are unverified.
- „Bedingungen akzeptieren“ (157.2) fits, but it turns a state into an instruction. Every other pill (`… beendet`, `… inaktiv`, `… eingestellt`, `Tageslimit erreicht`, `Anfrage abgelehnt`) is noun plus participle, as this one is now. On the page it would also repeat the line under it.

The current form is the family's shape, and what the ellipsis leaves („Bedingungen nicht akzep…“) is still unambiguous. It is whole on the hub (168.0 dp of 216 dp) and on the page, it fits at 384 dp and wider, and it fits in any landscape layout, which is where the app is used most (over a game on a handheld). Shortening the pill alone would cost more than it gains.

**Fresh read by screen** (all 213 keys, beside the strings already on each screen):
- **Ask and „In diesem Satz“:**
  - The section name „Fragen“ sits beside Original / Übersetzung / Wörter.
  - The status lines follow „Wird nachgeschlagen…“. „Beantwortet von“ mirrors „Übersetzt von“, and „Erneut versuchen“ = `update_error_retry`.
  - The alert reads as one: title, the applied body, and the button = the page name.
  - On the word page: the header, the row and the screen-reader label.
  - The spoiler and cut-off lines are natural, and the out-of-scope line reads correctly with PlayTranslate Cloud filled in.
- **Word list:**
  - „Wörter · 6“.
  - „Integriert“, which is `settings_ocr_note_builtin`'s word.
  - The 27 Japanese POS labels use the romanized class plus „-Verb“/„-Adjektiv“, capitalized like `pos_verb` / `pos_adjective`, and none holds „·“ or „/“.
  - The WebView line keeps the app's own name.
- **Anki:**
  - „Anmerkung(en)“ in the header, the hint, the clear button, the picker option and its quote in the alert. It stays apart from Anki's „Notiz“.
  - „Trotzdem speichern“ = `llm_prompt_save_anyway`.
  - The voice fall-back toast follows the other „Zu Anki hinzugefügt (…)“ toasts.
  - The Yomitan rows keep the „„Glossary“ von Lapis“ shape.
- **Capture:** „Definitionen“ / „Keine“, the two pill descriptions, and „Nachschlagen per Antippen aktivieren“, an infinitive like its sibling icon actions („Schnellmenü öffnen“, „Spielsprache ändern“).
- **PlayTranslate Cloud, read as state families:**
  - Each state reads the same on the pill, the hub and the page, apart from the trial row above. No two states share wording.
  - The pills keep the noun-plus-participle shape.
  - On the page: sign-in, code, account, Join, the terms card and the closed card. One term each: Konto, Code/Anmeldecode, Schlüssel, Testzeitraum, Mitgliedschaft, beitreten, Bedingungen, eingestellt.
  - „sende einen neuen Code“ echoes „Neuen Code senden“, and the dative in „Ich stimme den Bedingungen und Datenschutzhinweisen zu“ is correct.
  - The code plural: „1 Minute“ / „10 Minuten“.
  - With real values, the card titles read „Mitglied bis 5. Dez., 15:42“, „Testzeitraum am 3. Nov. 2025 beendet“ and „Mitgliedschaft inaktiv seit 3. Nov.“.
- **Voice service:**
  - „Sprachausgabe-Dienst“ throughout.
  - The failure lines read as one family.
  - „Diensteinstellungen“ and „Modell“ byte-match their rows where they are quoted.
  - The eight {tokens} are byte-exact.
  - „eine pro Zeile“ agrees with „die ID“.
- **Imported recordings:** no language, no community name for the file and no site anywhere. „Diese Datei musst du dir selbst besorgen“ says the user sources it. The remove alert pairs „entfernen“ with „gelöscht“.
- **The 7 changed keys:** each carries the new meaning, and „KI“ is the one word across the chip, the header, both subtitles and the Ask alert.
- **Register:** a script over the 213 values finds no Sie, Ihr or Ihnen except the settled pronoun in `local_audio_error_incomplete`.
- **Typography:** every „ has its “, there are no straight quotes, and no em dashes.

#### Verdict (round 2)

**PASS**: 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 2 (`pt_cloud_trial_until`, `pt_cloud_intro`, both optional). Round 1's open item, the terms pill's ellipsis at 360 dp portrait, is ruled: it stands, for the reasons above.

#### Disposition (round 2, 2026-11-16)

Both optional 💬 applied byte-exact at the developer's request: `pt_cloud_trial_until` („Testzeitraum bis …“, now the same as the hub) and `pt_cloud_intro` („zu rechenintensiv“). After applying: mech_check 0 errors, aapt2 ok, only delta keys changed, `:app:processDebugResources` green.

## Delta review 2026-11-23 (translation service picker, detached window, Auto Copy to Clipboard, text-to-speech auto-play, AI Voice Service: 27 new keys, 1 changed, 1 orphan removed)

Mechanical layer: `mech_check.py de` -> `de: 28 keys checked, 0 problems, 3 warnings` (all three "identical to English": `detached_menu_group_text`, `tts_voice_online`, `tts_voice_offline`; „Text“, „Online“ and „Offline“ are correct German, as in the file's „Online-Übersetzungen“ / „Offline-Übersetzungen“; no placement warning). `l10n_diff.py` against `en-base.xml` -> `values-de   missing=0  orphan=0  modified=1`, the one being `audio_source_voice_service_name`, which already holds the new meaning („KI-Sprachausgabe-Dienst“). `git diff` on the locale file: only the 27 inserted keys, the one changed value and the removed `tts_voices_section_header` line; nothing outside the delta. The xliff span of `translation_pick_failed_generic` is byte-identical to English; the „ “ quotes are U+201E/U+201C; the ⋯ is U+22EF, as in English. **No 🛑 issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| translation_pick_failed_title | 💬 | Konnte nicht übersetzt werden | Übersetzung fehlgeschlagen | Optional. The two places that already say „Konnte nicht übersetzt werden“ are a pill and an Anki field's placeholder; this one is an alert title, and the file titles its failure alerts „X fehlgeschlagen“ (`lang_download_error_title` „Download fehlgeschlagen“, `update_error_title`, `update_check_failed_title`, `yomitan_io_error_title` „Import fehlgeschlagen“). It also avoids the echo in the alert as a whole: „Konnte nicht übersetzt werden“ over „DeepL konnte diesen Text nicht übersetzen.“ says the same thing twice. It does not suggest the translation on screen is gone; the message names the service. The translator's reason for reuse (one wording for one English string) is sound, so keeping it is also acceptable. |

### Clean areas (checked, no findings)

**Widths, measured with Measure.java (Android's Roboto), against the render code:**
- ⋯ menu rows, 15 sp medium, room at most 208 dp: „Original ausblenden“ 133.6, „Original einblenden“ 129.6, „Übersetzung ausblenden“ 166.6, „Übersetzung einblenden“ 162.6, „Minimieren“ 75.8, the folded „Aufnehmen“ 77.8 dp. All fit at font scale 1.0; at 1.3 the two Übersetzung rows are 216.5 / 211.4 dp and ellipsize by 3 to 9 dp, with no shorter wording that keeps the file's „ausblenden/einblenden“ and „Übersetzung“ (noted, not a finding).
- ⋯ menu headings, 12 sp medium, room 248 dp: „Dieses Ergebnis“ 86.1, „Text“ 23.8, „Aufnahme“ 55.6, „PlayTranslate“ 74.0 dp.
- Bar pill, 14 sp regular (`DetachedWindowBar`: 11 dp + 18 dp icon + 6 dp + label + 14 dp): „Aufnehmen“ 72.0 dp, so a 121.0 dp pill against English's 98.1 dp; beside it „Auto“ 29.4 dp (78.4 dp pill) and „Pause“ 38.8 dp (87.8 dp pill). `applyFit` drops both pills to icons when they do not fit with names, so the German bar loses its names about 23 dp sooner than English and never clips. „Aufnehmen“ is the one short word the comment asks for and the file's capture verb.
- Toolbar title, 22 sp regular, room 296 dp at 360 dp: „KI-Sprachausgabe-Dienst“ 246.4 dp (fits; 320.2 dp at font scale 1.3, where it ellipsizes, as would „KI-Sprachausgabedienst“ at 238.3 / 309.8 dp).
- Floating menu panel row: „Abdocken“ 67.5 dp, beside „PlayTranslate öffnen“ 140.1 dp.
- Wrapping widgets, no constraint: „Automatisch in die Zwischenablage kopieren“ (301.1 dp at 15 sp medium) breaks as „Automatisch in die“ / „Zwischenablage kopieren“ (125.8 / 171.5 dp), two lines as the brief allows; the group headers „AUTOMATISCH VORLESEN“ and „KI-SPRACHAUSGABE-DIENST“ (134.3 / 146.9 dp before letter spacing, about 161 / 177 dp with it) stay on one line on a phone and contain no ß.

**The picker as a set:** „Übersetzungsdienst auswählen“ mirrors `ocr_picker_title` „OCR-Tool auswählen“ (tool → service), and `cd_choose_translation_service` is the same text, as `cd_choose_ocr` is. The message carries both facts in two sentences: „Der Dienst, den du hier auswählst, übersetzt diesen Text noch einmal.“ (only this text, once) and „Deine Einstellungen bleiben unverändert.“ (nothing remembered). Its subject is the singular service picked „hier“, so it cannot be read as describing the plural footer button „Übersetzungsdienste“ (byte-equal to `settings_cell_translation_services`). Beside the existing headers „Online-Übersetzungen“ / „Offline-Übersetzungen“ and „Abbrechen“ the dialog reads as one. The gear's label is read after „Übersetzt von DeepL“ and makes sense there.

**The failure alert:** `translation_pick_failed_generic` with real values: „Firefox Translations konnte diesen Text nicht übersetzen.“, „DeepL konnte …“, „Gemini konnte …“, „ML Kit konnte …“, „Hunyuan-MT 7B konnte …“, and a user-typed „Mein Server konnte …“. German takes any name as an uninflected nominative subject, so no value breaks it; a brand that looks plural takes the singular verb as a product name does („Google Maps zeigt“). The title is the 💬 above.

**Detached window:**
- `icon_action_pull_out_window` „Ergebnisfenster herausziehen“ is an infinitive with no period like its siblings („Schnellmenü öffnen“, „Bildschirm aufnehmen“, „Spielsprache ändern“), and „herausziehen“ is the drawer verb the comment asks for. On the gestures page it reads „Ziehen · Ergebnisfenster herausziehen“, beside „Über ein Wort fahren, um seine Definition zu sehen“. „Ergebnisfenster“ names the window once; the window's own text says „dieses Fenster“.
- `floating_menu_panel_detach` „Abdocken“: a command beside „PlayTranslate öffnen“, with the row's window-detach icon. It is German UI's verb for turning a docked panel into a window, and the code's own model is a dock (the window returns to the icon by the „dock gesture“ at the edge), so the metaphor is the app's. English "Detach" is no less abstract. Accepted.
- `detached_bar_minimize` „Minimieren“ is the window-control word.
- `detached_bar_capture` „Aufnehmen“ (command) and `detached_menu_group_capture` „Aufnahme“ (noun) differ as the brief asks, and „Aufnahme“ is the app's capture noun („Aufnahme und Overlay“).
- `detached_status_idle` „Tippe auf „Aufnehmen“, um den Spielbildschirm zu übersetzen“: the quoted name byte-matches `detached_bar_capture`; „Spielbildschirm“ as in `status_idle`; no final period, as English and as `status_idle`. Quoting the button is the file's convention for a named button („Tippe auf „Modell““ in `voice_service_no_model_list_type_model`) and needed here, since an unquoted verb would not read as a name.
- `detached_status_idle_hint`: three du-sentences, drag phrasing as in `label_region_drag_hint` („Ziehe …“), „seine Größe“ referring correctly to „dieses Fenster“, and „im Menü ⋯“ with the character kept.
- The four headings as a set: „Dieses Ergebnis / Text / Aufnahme / PlayTranslate“, all nouns, all one line.
- The menu rows as a set: „Zu Anki hinzufügen“, „Vorlesen“, „Original ausblenden/einblenden“, „Übersetzung ausblenden/einblenden“, „Textgröße“, „Bereich bearbeiten“: infinitive commands throughout, and the two eye pairs use one verb pair, „ausblenden/einblenden“, exactly as `cd_toggle_original_visibility` / `cd_toggle_translation_visibility` („… ein-/ausblenden“), with „Original“ and „Übersetzung“ = `section_original` / `section_translation`.

**Auto Copy to Clipboard:** „Zwischenablage“ is Android's German term („In die Zwischenablage kopiert“); the locale had no clipboard string before, and „kopieren/Kopiert“ is the file's copy verb (`history_action_copy`, `toast_copied`). The title is an infinitive in German sentence case, like the Overlay group's other switch titles („Furigana aus dem OCR-Ergebnis filtern“, „Vertikalen Text verbreitern“). The subtitle opens with a third-person verb like its neighbour „Zeigt ein sanftes Leuchten …“, uses „Originaltext“ (= `tts_auto_play_original_title`) and „während der automatischen Übersetzung“ (= `settings_header_auto_translate`, and the phrase of `settings_capture_interval_hint`), and shares „nach jeder Aufnahme“ and „, aber nicht während der automatischen Übersetzung“ word for word with `tts_auto_play_original_subtitle`. Joining the English's two sentences with „, aber nicht …“ avoids a verbless German fragment and keeps the mirror; I agree with the translator. „Aufnahme“ rather than „Bildschirmaufnahme“ is right here: the copy also follows a Camera snapshot, and the file says „Kamera- oder Bildschirmaufnahme“ for the two.

**Text-to-speech page, read top to bottom** (toolbar „Sprachausgabe“, „Geschwindigkeit“, „AUTOMATISCH VORLESEN“ with its two rows, „KI-SPRACHAUSGABE-DIENST“ with „Sprachausgabe-Dienst verbinden“, the device voices under „Sprachausgabe“ or the engine's name, „IMPORTIERTE SPRACHAUFNAHMEN“):
- „Automatisch vorlesen“ uses the file's TTS verb (`header_action_read_aloud` „Vorlesen“, „um Wörter vorzulesen“), and both subtitles continue it („Liest … vor“).
- „Wörter“ = `section_words`; „Liest jedes Wort vor, das du nachschlägst.“ is a native subtitle in place of the English fragment, with the file's lookup verb.
- „Originaltext“ is the text under „Original“, not the translation.
- „nach jeder Aufnahme“ on this page: since round 1 of 2026-11-16 the recordings header says „Sprachaufnahmen“, so „Aufnahme“ alone on the page reads as the capture, as it does across the file.
- `tts_voice_online` / `tts_voice_offline` are short standalone status words, so a row reads „… · Online · Download erforderlich“.
- `audio_source_voice_service_name` „KI-Sprachausgabe-Dienst“: „KI“ is the locale's one AI word (`service_llm_badge` „KI“, „Erweiterte KI-Konfiguration“, „Für Fragen ist ein KI-Modell nötig“), „Sprachausgabe-Dienst“ is the noun settled on 2026-11-16, and the other `voice_service_*` strings keep the generic „Sprachausgabe-Dienst“, as English keeps "voice service". No German string quotes the page title by name, so nothing has to follow the change. Not „Online“.

**Register and typography:** a scan of the 28 added values finds no Sie, Ihr or Ihnen; every address is du („Tippe“, „Ziehe“, „findest du“, „du auswählst“, „du nachschlägst“, „Deine Einstellungen“). No em dash, no straight quote, every „ closed by “.

### Source-side notes

- `TtsVoiceLabels.subtitle` (`app/src/main/java/com/playtranslate/tts/TtsVoiceLabels.kt:66-80`) hard-codes the quality part in English („High quality“, „Very high quality“ …), so a German voice row reads „High quality · Online · Download erforderlich“. No string can fix it. (Confirms the translator's note.)
- `detached_status_idle` names the Capture button by its label, but where the bar is too narrow for names (`DetachedWindowBar.applyFit`), the pill shows only its icon or folds into the menu, so „Tippe auf „Aufnehmen““ then names a word that is not on screen. The same is true in English; a design point, not a string fix. (Confirms the translator's note.)

### German appendix

- Placeholder contact point (the one in the delta): `translation_pick_failed_generic` puts the service name first as the nominative subject of „konnte“; no case, article or gender meets it.
- Compounds: „Übersetzungsdienst“, „Ergebnisfenster“, „Spielbildschirm“, „Zwischenablage“, „Originaltext“ are closed compounds; „KI-Sprachausgabe-Dienst“ keeps the file's hyphenated „Sprachausgabe-Dienst“ and joins the abbreviation with a hyphen, which the orthography allows for readability.

### Verdict (round 1)

**PASS**: 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 1 (`translation_pick_failed_title`, optional). Nothing outside the delta changed.

### Disposition (round 1, 2026-11-23)

Applied by the coordinator: `translation_pick_failed_title` «Konnte nicht übersetzt werden» → «Übersetzung fehlgeschlagen» (💬; the file's failure-alert titles take the «X fehlgeschlagen» form, and the old title repeated the message). Left as noted, no fix proposed: the toolbar title and the two «Übersetzung …» menu rows ellipsize at font scale 1.3. Mechanical check after the fix: `de: 28 keys checked, 0 problems, 3 warnings` (Text, Online, Offline identical to English, correct German).

### Round 2 (2026-11-23), final review after applying round 1

Mechanical layer: `mech_check.py de` -> `de: 28 keys checked, 0 problems, 3 warnings` (`detached_menu_group_text`, `tts_voice_online`, `tts_voice_offline`: identical to English, correct German; no placement warning). `l10n_diff.py` against `en-base.xml` -> `values-de   missing=0  orphan=0  modified=1`, the one being `audio_source_voice_service_name` („KI-Sprachausgabe-Dienst“, the new meaning). `git diff` on the locale file (read-only): the 27 inserted keys, the one changed value and the removed `tts_voices_section_header` line, nothing else. A script over the 28 values: the xliff span of `translation_pick_failed_generic` is byte-identical to English; the only non-ASCII characters besides umlauts are „ “ (U+201E/U+201C) in `detached_status_idle` and ⋯ (U+22EF, as in English) in `detached_status_idle_hint`; no em dash, no straight quote or apostrophe, no Sie/Ihr/Ihnen. **No 🛑 issues.**

Round-1 fix checked: `translation_pick_failed_title` now reads „Übersetzung fehlgeschlagen“, byte-equal to round 1's `suggested`. The alert as a set (`ChosenServiceTranslation.failureAlert`): title „Übersetzung fehlgeschlagen“, then either „DeepL konnte diesen Text nicht übersetzen.“ or an online service's reason in the error pill's words („DeepL: …“), then „OK“. Title and message no longer repeat each other, the title does not suggest the translation on screen is gone, and it takes the file's failure-alert form (`lang_download_error_title`, `update_error_title`, `yomitan_io_error_title`). The two older „Konnte nicht übersetzt werden“ strings (`anki_translation_error`, `hold_translation_failed`) are a field placeholder and a pill, not alert titles, so they need not follow. No neighbour broke.

#### Findings (round 2)

None.

#### Clean areas (round 2)

**Widths re-measured** (Measure.java, Roboto; font scale 1.0 unless stated):
- Bar pill, now at the corrected 14 sp sans-serif-medium (`DetachedWindowBar.iconAndLabel`, constants 11 + 18 + 6 + label + 14 dp): „Aufnehmen“ 72.6 dp, so a 121.6 dp pill against English „Capture“'s 98.5 dp; „Auto“ 29.7, „Pause“ 39.1 dp. Round 1 measured at regular weight (72.0 dp); the 0.6 dp changes nothing. `applyFit` measures each pill at its natural width and drops both to icons when they do not fit, so the label never clips; the German bar loses its names about 23 dp sooner.
- ⋯ menu rows, 15 sp medium, room 280 − 72 = 208 dp (`ActionOverflowMenu` MAX_W_DP 280): „Original ausblenden“ 133.6, „Original einblenden“ 129.6, „Übersetzung ausblenden“ 166.6, „Übersetzung einblenden“ 162.6, „Minimieren“ 75.8, the folded „Aufnehmen“ 77.8, beside the existing „Zu Anki hinzufügen“ 129.8 and „Bereich bearbeiten“ 126.2 dp. All fit; the two Übersetzung rows ellipsize only at font scale 1.3, as round 1 and the disposition left.
- ⋯ menu headings, 12 sp medium, room 248 dp: „Dieses Ergebnis“ 86.1, „Text“ 23.8, „Aufnahme“ 55.6, „PlayTranslate“ 74.0 dp.
- Toolbar title, 22 sp regular, 296 dp at 360 dp: „KI-Sprachausgabe-Dienst“ 246.4 dp (320.2 dp at 1.3, left as disposed).
- Panel row: „Abdocken“ 67.5 dp beside „PlayTranslate öffnen“ 140.1 dp.
- Wrapping: „Automatisch in die Zwischenablage kopieren“ 301.1 dp breaks into „Automatisch in die“ / „Zwischenablage kopieren“ (125.8 / 171.5 dp), two lines; the group headers „AUTOMATISCH VORLESEN“ / „KI-SPRACHAUSGABE-DIENST“ are about 161 / 177 dp with letter spacing, one line, no ß for the caps to change.

**The picker as one dialog:** title „Übersetzungsdienst auswählen“ mirrors `ocr_picker_title` „OCR-Tool auswählen“; the gear's label is the same text, as `cd_choose_ocr` is, and reads well after „Übersetzt von DeepL“. The message („Der Dienst, den du hier auswählst, übersetzt diesen Text noch einmal. Deine Einstellungen bleiben unverändert.“) carries both facts in natural German; its singular subject picked „hier“ belongs to the service buttons under „Online-Übersetzungen“ / „Offline-Übersetzungen“ and cannot be read as describing the plural footer button „Übersetzungsdienste“ (= `settings_cell_translation_services`, which `TranslationPicker` uses as is) beside „Abbrechen“.

**The detached window as a set:**
- The bar: „Auto“ / „Pause“ and „Aufnehmen“; the idle text „Tippe auf „Aufnehmen“, um den Spielbildschirm zu übersetzen“ names the button byte-exact, quoted so the verb reads as a name, and mirrors the in-app `status_idle` („Tippe auf Übersetzen, um den Spielbildschirm aufzunehmen“).
- The hint: three du-sentences; „seine Größe“ can only refer to „dieses Fenster“ (die Ecke is feminine); „im Menü ⋯“ keeps the character.
- The menu: headings „Dieses Ergebnis / Text / Aufnahme / PlayTranslate“, all nouns; under „Aufnahme“ the folded command „Aufnehmen“ sits beside the noun heading, which is the noun/command split the brief asks for. The two eye pairs use one verb pair, „ausblenden/einblenden“, the file's („… ein-/ausblenden“ in `cd_toggle_*_visibility`), with „Original“ / „Übersetzung“ = `section_original` / `section_translation`. All rows are infinitive commands, as „Vorlesen“, „Textgröße“, „Bereich bearbeiten“ around them.
- Entry points: „Ergebnisfenster herausziehen“ is an infinitive like its siblings under „Ziehen“ („Über ein Wort fahren, …“) and names the window once; „Abdocken“ on the panel row was accepted in round 1 with reasons (the icon docks at the edge; German UI's verb for a docked panel becoming a window), and I have no new evidence to reopen it. „Minimieren“ is the window-control word.

**Overlay group's last rows:** „Randanzeige“ / „Zeigt ein sanftes Leuchten …“, then „Automatisch in die Zwischenablage kopieren“ / „Kopiert den Originaltext nach jeder Aufnahme, aber nicht während der automatischen Übersetzung.“ German sentence case like „Vertikalen Text verbreitern“ above; „Zwischenablage“ is Android's German term and „kopieren“ the file's copy verb; the subtitle opens with a verb like its neighbour; „während der automatischen Übersetzung“ is `settings_header_auto_translate`'s term and the phrase this same screen uses (`settings_capture_interval_hint`); „jeder …, aber nicht …“ is a normal German exception pattern, not a contradiction.

**Text-to-speech page:** „AUTOMATISCH VORLESEN“ over „Wörter“ (= `section_words`) / „Liest jedes Wort vor, das du nachschlägst.“ and „Originaltext“ / „Liest den Originaltext nach jeder Aufnahme vor, aber nicht während der automatischen Übersetzung.“: titles are the things read, „vorlesen“ is the file's TTS verb, and the second subtitle shares its two phrases word for word with the Auto Copy subtitle. A voice row reads „High quality · Online · Download erforderlich“ (quality hard-coded in `TtsVoiceLabels.subtitle`, as round 1 noted). „KI-SPRACHAUSGABE-DIENST“ over „Sprachausgabe-Dienst verbinden“: „KI“ is the locale's AI word (`service_llm_badge`, `settings_header_advanced_llm`, `ask_no_llm_title`), the other `voice_service_*` strings keep the generic „Sprachausgabe-Dienst“ as English keeps "voice service", and the same name serves the Anki audio picker header and the service page's toolbar.

**Register:** du throughout („Tippe“, „Ziehe“, „findest du“, „du auswählst“, „du nachschlägst“, „Deine Einstellungen“ capitalized only as a sentence start).

#### Verdict (round 2)

**PASS**: 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 0. The applied round-1 fix is correct and broke nothing; nothing outside the delta changed. Still open from round 1, no fix proposed: the toolbar title and the two „Übersetzung …“ menu rows ellipsize at font scale 1.3.

### Disposition (round 2, 2026-11-23)

Round 2 found nothing. Applied after the final review at the developer's request, by the coordinator, without a further review round: `ocr_picker_message` (outside the delta) gets the final stop its English has, as its new twin `translation_picker_message` does. Analyzer, mechanical check and `:app:processDebugResources` green afterwards.

## Feature-time review 2026-11-23 (voice quality levels, the detached Capture button's spoken name: 7 keys localized with the code change)

Mechanical: `python3 scripts/l10n_diff.py --locale app/src/main/res/values-de/strings.xml` -> "values-de   missing=0  orphan=0  modified=0"; each of the 7 keys has English's previous and next key as its neighbours (the two spoken names after `detached_bar_capture`, before `detached_bar_minimize`; the five levels after `tts_voice_needs_download`, before `tts_voice_online`); no raw quote or apostrophe, no em dash, no leading or trailing space, no line break. **No 🛑 issues.**

### Findings

None.

### Checked (no findings)

- **Values:** «Sehr hohe Qualität» / «Hohe Qualität» / «Normale Qualität» / «Niedrige Qualität» / «Sehr niedrige Qualität».
- **The five levels as a set:** one noun, «Qualität», the word of `note_mlkit_*` («geringere Qualität») and `offline_backend_quality_label`; hohe / niedrige, the usual antonym pair, with «Sehr» at both ends. «Normale» for the middle is right here and «Standardqualität» would be wrong: in this file «Standard» means default, and the same voice list's first row is `tts_voice_default` «Standard» («Die Standardstimme der Engine»), so a «Standard…» level would read as "the default voice".
- **Style against what follows:** «Online» / «Offline» / «Download erforderlich»; noun phrases capitalised as German requires, so «Hohe Qualität · Offline · Download erforderlich» reads as three tags.
- **The spoken names:** «Bildschirm aufnehmen» is `icon_action_capture_screen` byte for byte; «Bereich aufnehmen» uses «Bereich» as `floating_menu_btn_capture_region` «Bereich\naufnehmen» does. Both hold `detached_bar_capture` «Aufnehmen» (case-insensitively, as the test reads it) as a word; infinitive commands, the German UI norm and the file's own.
- Render, from the code: the subtitle is `TtsVoiceLabels.subtitle` (quality · Online/Offline [· Needs download], joined with " · "), drawn in `settings_row_choice`'s `tvRowSubtitle` (13 sp, wrap_content, no maxLines) by `TtsVoiceActivity.addChoiceRow` and by the Anki audio picker (`AudioSourcePickerView.renderRows`, same layout), so a long subtitle wraps and no width limit applies. The spoken name is set by `DetachedWindow.refreshActions` as the button's contentDescription; the pill keeps `detached_bar_capture`.

### Verdict

**PASS**: 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 0. Not checked: nothing was seen on a device or heard through TalkBack.

## Delta review 2026-12-08 (Ask answer picker, saved questions and the Ask settings page, the Anki page for any Anki app, the audio recording alert, the built-in dictionary row: 46 new keys, 11 changed, 8 orphans removed)

Mechanical layer: `mech.py values-de` -> `values-de: 0 problems, 1 notes` (the note: `ask_prompt_word_editor_title` „Frage zum Wort“ does not contain the section name „Fragen“; judged correct below). `widths.py values-de` -> `HARD rows over budget: 0`, with two SOFT rows marked `wide`, both judged below: `ask_prompt_system_editor_title` (179 of 167 dp) and `ask_question_editor_new_title` while typing (244 of 196 dp). `git diff` on the locale file (read-only) shows the 46 inserted keys, the 11 changed values and the 8 removed orphans, and nothing else. A script over the 57 values found:
- every `<xliff:g>` span byte-identical to today's English (the Anki keys carry `brand_anki`; `anki_send_failed_message` has one span);
- `{word}` literal, and one `\n\n` in `fast_path_alert_message`;
- „ “ as U+201E/U+201C, and no straight quote;
- two dashes, both the file's spaced en-dash Gedankenstrich (as in `llm_prompt_row_system_subtitle` and `llm_prompt_fatal_missing_strings`);
- no Sie, Ihr or Ihnen. The one capital „Sie“ is sentence-initial in `anki_page_description` („Sie nutzt …“, for „die App“, singular verb).

**No 🛑 issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| ask_prompt_system_editor_title | 💬 | Prompt für Fragen | Fragen-Prompt | This title sits beside ZURÜCKSETZEN, which leaves 167 dp on a 360 dp phone (`widths.py`). Dropping „System-“ did not make the title whole there: „Prompt für Fragen“ is 178.6 dp and shows as „Prompt für Fr…“. „Fragen-Prompt“ is 146.6 dp and fits. It is the file's own form for the titles of this same toolbar: `llm_prompt_row_system_title` „System-Prompt“, `llm_prompt_row_translation_title` „Übersetzungs-Prompt“, `llm_prompt_row_batch_title` „Batch-Prompt“ (`LlmPromptEditorActivity.titleRes`). It keeps the section name „Fragen“ (= `section_ask`) whole, and it tells this editor from the Translation services page's „System-Prompt“, which is the title's job. Neither form says "system". The full „System-Prompt für Fragen“ is 257.7 dp, which is cut even on a 411 dp phone (about 218 dp of room), so it is not the better title. |
| fast_path_alert_message | 💬 | Damit die Audioaufnahme funktioniert, schließe dein Spiel vollständig und öffne es dann wieder, während <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> bereits läuft.\n\nManche Spiele spielen Audio so ab, dass es sich nur aufnehmen lässt, wenn die Aufnahme schon vor dem Öffnen des Spiels eingeschaltet ist. | Damit die Audioaufnahme funktioniert, schließe dein Spiel vollständig und öffne es dann wieder, während <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> bereits läuft.\n\nManche Spiele geben Audio so wieder, dass es sich nur aufnehmen lässt, wenn die Aufnahme schon vor dem Öffnen des Spiels eingeschaltet ist. | Only the second paragraph's verb changes. „Spiele spielen … ab“ is an echo in the alert's one sentence of why, the sentence the brief wants plain. „Audio wiedergeben“ is the everyday German for playing sound and removes the echo. „es“ still refers to „Audio“, and nothing else changes. |

### Clean areas (checked, no findings)

**1. Ask answer picker.**
- `ask_picker_title` / `cd_choose_ask_service` „Auswählen, wer antwortet“: an infinitive title like its twin „Übersetzungsdienst auswählen“. It names no service, as the brief requires, and the „Auswählen, wer/was …“ form is standard in German Android. As the gear's label it is read after „Beantwortet von Gemini“, and it makes sense there.
- `ask_picker_message`: built sentence for sentence on `translation_picker_message`. The second sentence is byte-equal to the twin's („Deine Einstellungen bleiben unverändert.“).
- The translator's „die KI“ is right: it covers both Gemini and an on-device model, which neither „der Dienst“ nor „das Modell“ does. It is the `service_llm_badge` word, and „die KI“ for one AI is everyday German.
- Headers: „Online-KI-Dienste“ is the plural of `ask_no_llm_message`'s „Online-KI-Dienst“, and „Modelle auf dem Gerät“ is its „ein Modell auf dem Gerät“. Neither reuses „Online-/Offline-Übersetzungen“. Uppercased they are 122 and 163 dp of 232 dp, with no ß.

**2. Saved questions: the button row and the editor.**
- One phrase, „gespeicherte Frage“, in `cd_ask_add_question`, `ask_question_editor_new_title`, `ask_question_delete_message`, `ask_settings_header_saved`, `ask_settings_add_title`, `settings_ask_summary` and `ask_prompt_system_row_subtitle`. `cd_ask_add_question` is byte-equal to `ask_settings_add_title`.
- The translator's titles are confirmed.
  - „Gespeicherte Frage bearbeiten“ is 299.3 dp against 232 dp. „Frage bearbeiten“ (165 dp) still says what the page is, since only a saved question can be edited and the page shows its title and question.
  - „Neue gespeicherte Frage“ (244 of 296 dp) is whole when the page opens. `AskPresetEditorView.init` focuses no field, and nothing in the layout or the manifest asks for the keyboard, so the keyboard comes up only when a field is tapped. The cut while Save sits in the bar comes after the title has been read. „Neue Frage“ (112 dp) would drop "saved" where there is room for it, so it is not better.
  - The floating header over a game (16 sp bold, `OverlayWorkspace`, 56 dp title clearance a side) holds the two titles at 180 and 122 dp.
- Hints: „Titel“ (31 dp), and „Frage zum aufgenommenen Text“, which uses the file's capture word (`history_hide_translations_toggle_subtitle`, `tr_service_order_footer`) and does not say "Satz".
- Delete: „Löschen“ on the icon and on the button (`history_action_delete`, `yomitan_delete_confirm`). „%1$s löschen?“ mirrors `yomitan_delete_title`.
- The delete message reads as a set with its title and buttons. The translator's „Abschnitt „Fragen““ is right: „Bereich“ is the file's region word (16 strings: „Bereich auswählen“, „Benutzerdefinierten Bereich hinzufügen“ …), while „Abschnitt“ is its word for a section (`yomitan_delete_message_multi` „in mehreren Abschnitten“). The quoted name byte-matches `section_ask`. „löschen“ in the title and „entfernt“ in the body follow the English Delete/removes.

**3. Ask settings page.**
- „Sprachenlernen“ is the usual German noun for the activity, and it stands well beside „Konfigurieren / Tools / Support“ (SPRACHENLERNEN, 116 dp, no ß). „Lernen“ alone would also work; this is not a finding.
- `settings_cell_ask` „Fragen“ is `section_ask` exactly.
- The plural: one „1 gespeicherte Frage“, other „0 / 2 / 3 / 5 / 11 / 21 gespeicherte Fragen“. Each form is right, and „12 gespeicherte Fragen“ is 136 of 216 dp.
- „Erweitert“ is byte-equal to `voice_service_advanced_header`.
- „System-Prompt für alle Fragen“ uses `llm_prompt_row_system_title`'s term, with „für alle Fragen“ on the prompt.
- The system prompt's subtitle is not a calque. It is a native relative clause plus a dash list: saved questions, „eigene Fragen“ (= `ask_question_hint` „Eigene Frage stellen…“) and „wenn du dir ein Wort erklären lässt“, which uses `cd_word_explain`'s verb „erklären“.
- „Frage zum Wort“ cannot read as "a question's word" or "a spoken question". The translator was right to avoid „Wortfrage“, a grammar term for a wh-question.
- The word row's subtitle: „Der System-Prompt darüber“ is locative („die Zeile darüber“) and points at the row above.
- The editor title „Frage zum Wort“ (156 of 167 dp) needs no section name, since there is only one word question in the app. The mech note is therefore not an issue. The system editor's title is the 💬 above.

**4. Prompt editor.**
- The reset alert: „Diesen Prompt zurücksetzen?“ takes the verb of `llm_prompt_reset` „Zurücksetzen“. „durch den integrierten Prompt ersetzt“ uses the built-in word („Integriert“). It reads as a set with Zurücksetzen / Abbrechen.
- The three legend lines follow their siblings.
  - The context line starts byte-equal to `llm_prompt_kw_context_desc`, and „bei einem nachgeschlagenen Satz der übrige Text auf dem Bildschirm“ is the rest of the screen's text.
  - The answer-language line has „Sprachcode“, as in the `_code_desc` lines. The translator's „Eigenbezeichnung“ is the established German term for a language's own name, and it suits the prompt editor's readers.
  - „Lesung“ is the pronunciation reading (`anki_content_reading` „Wortlesung (Kana)“), not the act of reading, and „seinen Formen im Satz“ are its inflected forms.
- `llm_prompt_fatal_missing_word` copies the `{strings}` sibling's shape („Der Prompt muss … enthalten – sonst …“), with `{word}` literal.

**5. Anki page and its errors.**
- `anki_page_description` is plain German for a newcomer. It reuses the reviewed „verteilte Wiederholung“ from the retired `anki_not_installed_message`, and „kurz bevor du sie vergessen würdest“ / „Schwieriges oft und Leichtes selten“ are faithful and natural.
- „Anki-App“ works as both the row title and the alert title. „Wähle die App, in der PlayTranslate Karten speichert.“ sits over the app buttons.
- „%1$s herunterladen“ reads „AnkiDroid herunterladen“ / „kuma3 Anki herunterladen“ (186 of 284 dp). It is the retired `anki_not_installed_get` form.
- „Zugriff zulassen“ uses the verb of German Android's permission prompt („Zulassen“ / „Nicht zulassen“), as the file's „Benachrichtigungen zulassen“ does.
- The audio offer: „Spiel-Audio aufnehmen?“ is the question form of `anki_game_audio_row_title`. Its message reuses the subtitle's „die letzten Minuten des Spiel-Audios“ and „Originalstimme aus dem Spiel“, and it reads well over „Audio aufnehmen“ / „Abbrechen“.
- `settings_anki_setup_summary` „Wörter und Sätze als Karten anlegen“: 210 of 216 dp, whole, and natural under „Anki-Karteikarten“.
- „deine Anki-App“ is the one phrase in all four keys, declined right: „in deiner Anki-App“ (dative), „Deine Anki-App hat / war“ (nominative). The span is joined with „-App“, as in the file's „Yomitan-Format“.
- The translator's three toast rewordings, measured:
  - The reviewed „Stelle sicher, dass sie läuft“ makes `anki_send_failed_message` three lines (280 dp lines), so „Prüfe, ob sie läuft“ is needed.
  - The reviewed structure of `anki_models_unavailable` with „Deine Anki-App konnte nicht erreicht werden, um …“ is three lines. The two sentences fit in two lines (290 of 296 dp) and keep both facts.
  - In `anki_permission_denied`, the more natural „Du kannst ihn in den App-Berechtigungen von PlayTranslate zulassen.“ is three lines, so the imperative „Lass ihn … zu“ (two lines) is the fit. It is grammatical („ihn“ = der Zugriff), keeps Android's verb and names PlayTranslate, as the comment requires.
- `anki_card_too_large_prompt` / `_failed`: only the span changed. „an Anki zu senden“ and „zu groß für Anki“ take the shorter name with no change to the grammar.

**6. Audio recording alert.**
- „Fehler bei der Audioaufnahme“ is short and uses the file's „Audioaufnahme“ (`audio_recording_row_failed`), not a screen recording.
- The body puts the fix first: close the game „vollständig“, then „öffne es dann wieder, während PlayTranslate bereits läuft“, which is a state, not a step. Then one sentence of why, with no audio terms. The one wording point is the 💬 above.

**7. Yomitan page.**
- „Integriertes Wörterbuch“ (159 of 182 dp) uses `dictionary_title_builtin`'s „Integriert“.
- The subtitle fits two lines at 182 dp. The translator's „Aus: …“ is the fit: „Wenn deaktiviert, nur für Wörter, die kein anderes Wörterbuch hat“ is three lines, and „Ausgeschaltet nur für …“ would misread as switched off for those words.
- In both reworded keys only the clause went: „; das integrierte Wörterbuch ist die letzte Ausweichlösung“ and „Das integrierte Wörterbuch kommt zuletzt.“. Every other byte is the reviewed text.

**8. Translation services.**
- „… Online-KI-Übersetzern und DeepL …“: the only change is the added name, in the dative, with DeepL uninflected.
- The Bilibili note adds one sentence and keeps the rest: „Auch deine Fragen dazu können dorthin gesendet werden.“ Here „dazu“ is the captured text, and „können“ carries "may".

**9. Voice page.** The new subtitle names the row as „unter „Diensteinstellungen““, byte-equal to `voice_service_settings_row` and the way `voice_service_failure_rejected_asked` names it. It also uses „Stimmen-IDs“ (= `voice_service_manual_voices_label`).

**10. One label.** „In der App öffnen“ is a screen-reader label for the header button beside „Schließen“.

**Register:** du throughout: Wähle, Lass, Prüfe, Füge, gib, schließe, öffne, du auswählst, du dir … erklären lässt, du gefragt hast.

### Source-side notes

- Prompt editor toolbar: `menu` `action_reset` is a text action (`app:showAsAction="always"`, no icon). The brief has Android draw it in capitals, so ZURÜCKSETZEN (about 105 dp plus 24 dp of padding) leaves German titles 167 dp on a 360 dp phone. The shipped „Übersetzungs-Prompt“ (214 dp) is already cut there. An icon for Reset would give every locale's titles their room back, and no string can do that. This comes from the code and the width tool; nothing was seen on a device.
- English comments: `ask_question_editor_new_title` says a saved question is asked "about any sentence", while `ask_question_editor_question_hint` says the captured text "is not called a sentence here". This affects comments only; the German follows the hint's rule („aufgenommenen Text“).

### German appendix

- Placeholders with real values:
  - „Grammatikanalyse löschen?“ / „Grammar breakdown löschen?“: the typed title is an uninflected object, as in `yomitan_delete_title`.
  - „AnkiDroid herunterladen“ / „kuma3 Anki herunterladen“.
  - „Wähle die App, in der PlayTranslate Karten speichert.“
  - „… während PlayTranslate bereits läuft.“
  - „Keine Stapel in deiner Anki-App gefunden“, „Deine Anki-App hat die Karte nicht akzeptiert.“
  - „1 gespeicherte Frage“ / „0 gespeicherte Fragen“ / „21 gespeicherte Fragen“.
- Compounds: „Anki-App“ hyphenates the brand span, „Online-KI-Dienste“ follows „Online-KI-Dienst“, and „Fragen-Prompt“ (suggested) follows „Übersetzungs-Prompt“ / „Batch-Prompt“.

### Verdict (round 1)

**PASS**: 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 2 (`ask_prompt_system_editor_title`, `fast_path_alert_message`). Nothing outside the delta changed. Not checked:
- Nothing was seen on a device or heard through TalkBack.
- Widths are the tool's (Android's Roboto, 360 dp, font scale 1), plus my own runs of its `Measure` for the alternatives quoted.
- The German Android wording („Zulassen“, „App-Berechtigungen“) is from AOSP's German strings as I know them, not read on a device.

### Disposition (round 1, 2026-12-08)

Applied by the coordinator. Both findings applied byte-exact (💬 `ask_prompt_system_editor_title` „Fragen-Prompt“, 💬 `fast_path_alert_message` „geben Audio so wieder“). Afterwards the analyzer reads missing=0 orphan=0 for the locale, the mechanical check reports 0 problems on the 57 keys, no HARD row of the width check is over, and `:app:processDebugResources` passes. Nothing was looked at on a device.

### Round 2 (2026-12-08), final review after applying round 1

Mechanical layer: `mech.py values-de` -> `values-de: 0 problems, 1 notes`. The note is `ask_prompt_word_editor_title` „Frage zum Wort“ lacking the section name „Fragen“; round 1 kept it with reasons and I agree (screen 3 below). `widths.py values-de` -> `HARD rows over budget: 0`, with one SOFT row `wide`: `ask_question_editor_new_title` while typing (244 of 196 dp), weighed under screen 2. `git diff` on the locale file (read-only) shows the 46 inserted keys, the 11 changed values and the 8 removed orphans, and nothing else. A script over the 67 added lines found:
- „ “ as U+201E/U+201C (`ask_question_delete_message`, `anki_content_glossary_primary_desc`, `voice_service_no_voices_subtitle`);
- two dashes, both the file's spaced en dash (`ask_prompt_system_row_subtitle`, `llm_prompt_fatal_missing_word`);
- no raw apostrophe, no double or edge space;
- no Sie, Ihr or Ihnen. The one „Sie“ opens a sentence in `anki_page_description` and is the app (singular „nutzt“).

**No 🛑 issues.**

Round-1 changes, both landed byte-equal to round 1's `suggested`:
- `ask_prompt_system_editor_title` „Fragen-Prompt“: 147 of 167 dp beside ZURÜCKSETZEN, so whole on a 360 dp phone. It is opened from the row „System-Prompt für alle Fragen“, carries `section_ask` „Fragen“ whole, and stands apart from the Translation services editors' „System-Prompt“ / „Übersetzungs-Prompt“ / „Batch-Prompt“ in their own form (`LlmPromptEditorActivity.titleRes`). The editor's alerts still fit it: „Diesen Prompt zurücksetzen?“, „… durch den integrierten Prompt ersetzt“, „Deine Änderungen an diesem Prompt …“ (der Prompt). No wording I measured does better: „System-Prompt (Fragen)“ 240.2, „Fragen: System-Prompt“ 230.3 and „System-Prompt für Fragen“ 257.7 dp are cut even on a 411 dp phone (about 218 dp of room).
- `fast_path_alert_message`: the second paragraph reads „Manche Spiele geben Audio so wieder, dass …“. The span and the one `\n\n` are intact (mech). „es“ still refers to „Audio“, and the „wieder“ of paragraph 1 („öffne es dann wieder“) is a paragraph away and another verb, so it makes no new echo. The title „Fehler bei der Audioaufnahme“ and OK are unchanged.

#### Findings

None.

#### Checked

All 57 values, by screen, each beside its neighbours and with real values in its placeholders.

1. **Ask answer picker.** „Auswählen, wer antwortet“ is the title and the gear's label (read after „Beantwortet von Gemini“). The message mirrors `translation_picker_message`, and its second sentence is byte-equal („Deine Einstellungen bleiben unverändert.“). „Die KI, die du hier auswählst“ fits a service and a model alike. The headers „Online-KI-Dienste“ / „Modelle auf dem Gerät“ come from `ask_no_llm_message`, not from the translation picker's headers, at 122 / 163 of 232 dp.
2. **Saved questions.**
   - „gespeicherte Frage(n)“ is the one phrase in all seven keys, and `cd_ask_add_question` is byte-equal to `ask_settings_add_title`.
   - Round 1's two title keeps stand. „Neue gespeicherte Frage“ is whole when the page opens (244 of 296 dp): `AskPresetEditorView` focuses a field only on a tap (lines 105-106), so the 196 dp state with Save in the bar comes after the title has been read. „Frage bearbeiten“ is 165 of 232 dp, where the full „Gespeicherte Frage bearbeiten“ is 299.3 dp. The floating header over a game holds „Neue gespeicherte Frage“ at 180.3 dp (16 sp bold).
   - The hints: „Titel“, and „Frage zum aufgenommenen Text“, which uses the capture word and does not say „Satz“.
   - Delete is „Löschen“ on the icon and the button. „Grammatikanalyse löschen?“ / „Grammar breakdown löschen?“ follows `yomitan_delete_title`, and „aus dem Abschnitt „Fragen““ quotes `section_ask` exactly.
3. **Settings, Language learning, and the Ask page.**
   - The main screen reads SPRACHENLERNEN over „Fragen“ / „3 gespeicherte Fragen“, „Anki-Karteikarten“, Yomitan and „Sprachausgabe“. The plural: one for 1; other for 0, 2, 3, 5, 11 and 21 (136 of 216 dp).
   - The page: GESPEICHERTE FRAGEN with „Gespeicherte Frage hinzufügen“, then ERWEITERT (= `voice_service_advanced_header`).
   - „System-Prompt für alle Fragen“: its subtitle names the three kinds, gespeicherte, eigene (= `ask_question_hint`) and „wenn du dir ein Wort erklären lässt“ (`cd_word_explain`'s verb).
   - „Frage zum Wort“ is a question about a word, not „Wortfrage“. Its subtitle's „Der System-Prompt darüber“ is locative. Read as "about it", it still says something true, so the ambiguity costs nothing.
   - The word editor's title is 156 of 167 dp.
4. **Prompt editor.**
   - The reset alert uses the button's verb and „integrierten“.
   - The Ask editors' legend as it renders (`ASK_LANGUAGE_KEYWORDS` plus {word}) matches the code. The answer-language line matches `AskPrompts.answerLanguage` ("Spanish (español, es)"). The word line matches `wordValue` (reading, then the forms in the sentence), and „Lesung“ is `anki_content_reading`'s term.
   - The Translation editor's {context} line opens byte-equal to `llm_prompt_kw_context_desc`.
   - The fatal line copies the {strings} sibling, with {word} literal.
5. **Anki page and errors.**
   - The description reuses the reviewed „verteilte Wiederholung“; „Sie“ is the app and „sie“ the card.
   - „Anki-App“ titles the row and the `AnkiAppPicker` alert, over „Wähle die App, in der PlayTranslate Karten speichert.“
   - The buttons: „kuma3 Anki herunterladen“ (186 of 284 dp) and „Zugriff zulassen“.
   - „deine Anki-App“ is declined right in all four keys.
   - I re-measured round 1's three toast keeps. Each minimal edit of the reviewed text is three lines: „Stelle sicher, dass sie läuft“, „Deine Anki-App konnte nicht erreicht werden, um …“ (289.0 dp) and „Du kannst ihn … zulassen.“ (283.1 dp). The shipped forms are two lines each, so the keeps stand.
   - The two too-large keys changed only the span.
   - The audio offer: its title is the question form of the switch's title, its message reuses the subtitle's phrases, and it sits over „Audio aufnehmen“ / „Abbrechen“.
   - „Wörter und Sätze als Karten anlegen“ is 209.7 of 216 dp. „… als Karten speichern“ would be 220.5 dp and cut, so „anlegen“ (natural for cards) is the fit.
6. **Audio recording alert.** The fix comes first („Damit die Audioaufnahme funktioniert, schließe dein Spiel vollständig …“). „vollständig schließen“ is the usual German support wording, and „während PlayTranslate bereits läuft“ is a state, not a step. Then comes one plain sentence of why.
7. **Yomitan.** „Integriertes Wörterbuch“ is 159 of 182 dp, and round 1's keep of „Aus: …“ (2 of 2 lines) stands. I compared both reworded keys byte for byte with the precedent file's part C: each lost only its clause.
8. **Translation services.** Only „und DeepL“ was added (dative, uninflected). The Bilibili note gains one sentence and nothing else changed.
9. **Voice page.** „unter „Diensteinstellungen““ is byte-equal to `voice_service_settings_row`. „Stimmen-IDs“ and „aufgelistet“ follow `voice_service_manual_voices_label` / `_hint`.
10. **One label.** „In der App öffnen“.

Register: du throughout.

#### Verdict

**PASS**: 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 0. Both round-1 changes are correct and broke nothing, and nothing outside the delta changed. There are no new source-side notes; round 1's two still stand (Reset as a capitalized text action that squeezes the editor titles, and the "any sentence" comment). Not checked:
- Nothing was seen on a device or heard through TalkBack.
- Widths are the tool's and my own `Measure` runs (Roboto, 360 dp, font scale 1).
- The German Android wording („Zulassen“, „App-Berechtigungen“) is from memory of AOSP, not read on a device.

## Delta review 2026-12-15 (the Anki editor's Sentence header, the Yomitan page's Hanzi headers: 2 new keys, 1 existing key on a new screen)

Mechanical layer: a script given `values-de` parses the file as XML and finds `anki_group_sentence`, `yomitan_category_hanzi_frequency` and `word_detail_group_hanzi` exactly once each. None of them is `translatable="false"` in English, neither side has a placeholder, and the three values hold no raw apostrophe or quote, no backslash, no entity, no edge space and no dash. Against HEAD the file adds exactly the two new names and removes none, and no name in it is missing from English. `git diff` (read-only) shows only the two inserted lines and one blank line after the Yomitan key, which matches that block's spacing. Each key sits where English puts it: after `anki_group_notes`, and after `yomitan_category_kanji_frequency`. `word_detail_group_hanzi` is unchanged. **No 🛑 issues.**

### Findings

None.

### Clean areas (checked, no findings)

- `anki_group_sentence` „Satz“ is byte-equal to `anki_mode_sentence` „Satz“, as the comment asks. That is the Sentence-side chip beside „Wort“ (`WordAnkiReviewBinder.kt:353`) and the Sentence page's title (`WorkspaceSentencePage.kt:69`). I read it as the Word tab renders it (`WordAnkiReviewBinder.kt` ~695-725, where `Text.PT.GroupHeader` caps it in the UI locale): DEFINITIONEN, ANMERKUNGEN, SATZ, WEITERE BEISPIELE, SCREENSHOT. It is one noun among nouns, and „Weitere Beispiele“ under it follows naturally, since the sentence is the card's first example. It has no ß, so the caps are SATZ. „Ausgangssatz“ (`anki_content_sentence`) translates a different English string ("Source sentence") on the field-mapping page, so the two need not match.
- `yomitan_category_hanzi_frequency` „Hanzi-Häufigkeit“ takes „Hanzi“ from `word_detail_group_hanzi`, as the comment asks. It is built exactly like `yomitan_category_kanji_frequency` „Kanji-Häufigkeit“, so the header's two forms differ only in the character word. The caps are HANZI-HÄUFIGKEIT.
- `word_detail_group_hanzi` „Hanzi“ on the new screen: with a Chinese source the Yomitan page reads BEGRIFFE, HANZI, HÄUFIGKEIT, HANZI-HÄUFIGKEIT, TONHÖHENAKZENT, AUSSPRACHE (`yomitanCategoryTitle`, `YomitanSettingsActivity.kt` ~59-73, applied at ~433). Under any other source it reads KANJI and KANJI-HÄUFIGKEIT. „Hanzi“ works as a section header the same way „Kanji“ (`yomitan_category_kanji`) does, and the frequency header below repeats it. On the word page (`WordDetailBinder.kt:1421`) it is still the sibling of `word_detail_group_kanji` „Kanji“. The loanword is the right choice: it matches Kanji, which the glossary keeps as a loanword. The descriptive alternative „Schriftzeichen“ would break the Kanji/Hanzi pair and would sit close to „Zeichen“, the file's word for counted characters (the `char_count` plurals).
- Register and typography: none of the three addresses the user. The nouns are capitalized, and there are no quotes or dashes.

### Source-side notes

- `yomitan_category_kanji_frequency`'s comment does not name its Chinese twin, although `yomitan_category_kanji`'s comment names `word_detail_group_hanzi`. Someone translating the Kanji frequency header on its own would not learn that the pair must stay parallel. The Hanzi key sits right under it in the file, so the risk is low. One clause would make the two comments match: "While the source language is Chinese the header is yomitan_category_hanzi_frequency."

### German appendix

- Compounds: „Hanzi-Häufigkeit“ hyphenates the loanword exactly as „Kanji-Häufigkeit“ does. The delta has no placeholder, so no case or article meets a runtime value.

### Verdict

**PASS**: 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 0. Nothing outside the delta changed. Not checked:
- Nothing was seen on a device.
- No widths were measured. The longest value, HANZI-HÄUFIGKEIT, is 16 characters at 11 sp in a full-width header row.

### Round 2 (2026-12-15), final review after applying round 1

Mechanical layer: a script given `values-de` (it builds the path itself) parses both files as XML. Every translatable English name is in the locale, and the locale has no extra name. `anki_group_sentence`, `yomitan_category_hanzi_frequency` and `word_detail_group_hanzi` each occur once. None has a placeholder or an `<xliff:g>` on either side, and none of the three values holds a raw apostrophe, an em dash or an edge space. `git diff` (read-only) shows only the two inserted lines and one blank line after the Yomitan key. Each sits where English puts it: after `anki_group_notes`, and after `yomitan_category_kanji_frequency`. `word_detail_group_hanzi` is unchanged. **No 🛑 issues.**

#### Findings

None.

#### Checked

- `anki_group_sentence` „Satz“ is byte-equal to `anki_mode_sentence` „Satz“, as its comment asks. On the editor's Word side (`WordAnkiReviewBinder.kt` ~700-725, capped by `Text.PT.GroupHeader`) the headers read DEFINITIONEN, ANMERKUNGEN, SATZ, WEITERE BEISPIELE, SCREENSHOT. It is one noun among nouns, and „Weitere Beispiele“ under it reads as the examples after this one. The Sentence side's chip is „Satz“ beside „Wort“, so both sides name the sentence with the same word.
- `yomitan_category_hanzi_frequency` „Hanzi-Häufigkeit“ takes „Hanzi“ from `word_detail_group_hanzi`, as its comment asks. It is built like „Kanji-Häufigkeit“, the same hyphenated loanword compound. In caps it is HANZI-HÄUFIGKEIT, 16 characters at 11 sp in a full-width header row (`settings_group_header`, included at match_parent, no badge), so it does not truncate.
- `word_detail_group_hanzi` „Hanzi“: with a Chinese source the Yomitan page reads BEGRIFFE, HANZI, HÄUFIGKEIT, HANZI-HÄUFIGKEIT, TONHÖHENAKZENT, AUSSPRACHE. Under any other source it reads KANJI and KANJI-HÄUFIGKEIT, so the swap changes only the character word. On the word page (`WordDetailBinder.kt:1421`) it heads the breakdown beside the badge „3 Zeichen“ (`word_detail_chars_count`), as the sibling of „Kanji“. „Hanzi“ occurs only in these two keys, so the file uses one word for it.
- The two extended English comments. `anki_mode_sentence`: „Satz“ fits all three uses the comment now lists. It is the chip beside „Wort“ (`WordAnkiReviewBinder.kt:353`, `TranslationResultActivity.kt:475`, `WorkspaceLookupPage.kt:145`), the Sentence page's title (`WorkspaceSentencePage.kt:69`), and the same word as `anki_group_sentence`. `yomitan_category_kanji_frequency`: „Kanji-Häufigkeit“ and its named twin „Hanzi-Häufigkeit“ are parallel. The new clause is the one round 1's source-side note asked for, so that note is now resolved.
- Register and typography: none of the three addresses the user. The nouns are capitalized, and there are no quotes or dashes.

Against round 1: I agree with all of it and found nothing it missed. I checked two of its claims in the files. `anki_content_sentence` „Ausgangssatz“ translates the different "Source sentence", so it need not match „Satz“. The Yomitan section header is the full-width `settings_group_header`.

**PASS**: 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 0. Not checked: nothing was seen on a device, and no width was measured.

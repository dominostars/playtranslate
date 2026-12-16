# Spanish (values-es) targeted review

*(Targeted hotlist pass + whole-file scans, not a full string-by-string review.)*

## Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| hymt_legal_message | ❌ | "Al tocar Aceptar, declaras y garantizas que:" | "Al tocar \"Acepto: activar Hunyuan\", declaras y garantizas que:" (or at minimum "Al tocar \"Acepto\"") | The button (hymt_legal_agree) is **"Acepto: activar Hunyuan"** — there is no "Aceptar" button in this dialog. Same exact-match failure as the other 5 languages. Everything else in the legal block is solid: §5(b) kept, "la Unión Europea, el Reino Unido y Corea del Sur" kept, "declaras y garantizas" carries the affirm-and-warrant force, and clause (1) "No resides ni te encuentras actualmente en…" covers both residing and located with a single clean negation. |
| settings_header_ocr | ⚠️ | "Imagen a texto (OCR)" | "Reconocimiento de texto (OCR)" | "Imagen a texto" is a calque of "Image-to-text"; not idiomatic as a section header. |
| status_idle | ⚠️ | "Toca Traducir para capturar la pantalla del juego" | "Toca \"Traducir\" para capturar la pantalla del juego" | Genuine garden path: *tocar + infinitive* is the idiom "it's someone's turn / it's time to" — "toca traducir" reads as "time to translate." Quoting the button name kills the misreading. Name matches the real button (translate_button_prefix_translate = "Traducir"). |
| status_hold_hint | ⚠️ | "Mantén presionado Regiones o Auto para ver menús de selección rápida" | "Mantén presionado \"Regiones\" o \"Auto\" para ver menús de selección rápida" | Unmarked button names; "presionado Regiones" also momentarily reads as a failed participle agreement (Regiones is fem. pl.). Quotes fix both. Names do match nav_regions = "Regiones", live_mode_auto_label = "Auto". |
| tts_language_unsupported_with_engine_message | ⚠️ | "…pero no es compatible con \<lang\>." | "…pero no es compatible con el \<lang\>." | Renders "no es compatible con japonés" — Spanish needs the article with language names ("con el japonés"). Safe fix: all Spanish language names are masculine, so "el" before the placeholder always agrees. Same fix for **tts_language_unsupported_unknown_engine_message** ("…activo no es compatible con el \<lang\>"). |
| pack_upgrade_mandatory_message | ⚠️ | "Actualiza ahora o elimínala para elegir otro idioma." | "Actualiza ahora o elimina el paquete instalado para elegir otro idioma." | "elimínala" has two feminine candidates — "Esta actualización" (the clause subject) and "la versión instalada". Reading it as "delete the update" is the natural-but-wrong parse. Name the referent explicitly. |
| settings_capture_interval_hint | ⚠️ | "Mínimo \<n\> segundos." | "Mínimo: \<n\> s." | When the value is "1" this renders "Mínimo 1 segundos" — ungrammatical. The unit abbreviation sidesteps agreement for both "0.5" and "1". (EN has the same flaw, but es shouldn't inherit it.) |
| accessibility_dialog_message | ⚠️ | "Ajustes → Accesibilidad → Apps instaladas → …" | "Ajustes → Accesibilidad → Aplicaciones descargadas → …" | Stock Android Spanish names that accessibility section «Aplicaciones descargadas»; "Apps instaladas" is inherited from the EN drift ("Installed apps"). Same path in **overlay_icon_a11y_required_message**. "Ajustes → Accesibilidad" itself matches Android es. |
| quick_tile_add_row_title | 💬 | "Añadir mosaico a Ajustes rápidos" | judge: "Añadir función a Ajustes rápidos" or keep | Cross-locale mix: "mosaico" is the es-419 SystemUI term for tile, while "Ajustes rápidos" is the es-ES name (es-419 says "Configuración rápida"; es-ES QS edit uses "funciones"). Understandable as-is; flagging for awareness, not insisting. Same word in **settings_hotkeys_tile_add** ("Añadir mosaico") — at least it's internally consistent. |
| floating_menu_btn_capture_region | 💬 | "Región de\ncaptura" | "Capturar\nregión" | First line is 9 chars vs EN's 7 at 9sp under a 54dp icon — borderline. The verb form is also more action-shaped for a menu button, and shorter (8/6). |

Checked clean: live_mode_auto_with_hint ("Auto Furigana" parallels the "Auto" toggle — fine); anki_sort_field_empty ("errores de rechazo por duplicado al enviar" is clear, no gibberish calque); anki_permission_rationale_message / anki_settings_grant_access_subtitle (comma cleanly separates "…a Anki, PlayTranslate necesita…", and "Toca Continuar" matches btn_continue = "Continuar"); label_region_drag_hint (repeating "arrastra el centro para mover todo el cuadro" preserves the middle-only scoping); translate_button_prefix_translate/_reload ("Traducir/Recargar Pantalla completa" composes fine); backend_cooldown_status_fmt + retry_at/retry_on ("Límite… · Reintentar a las 3:42" / "Reintentar el 1 jun" read naturally; only edge case is "a las 1:00" where "a la" would be strictly correct — not worth a string change); onboarding_a11y_title / mp_overlay_permission_title ("Mostrar sobre otras apps" = exact es-419 Android wording; es-ES says "aplicaciones" but this is fine for neutral); crash_dialog_discard ("Descartar" — exactly right, not Cancelar/Eliminar); btn_clear ("Borrar" is the standard Android es term for Clear, correct for wiping a field); nav_settings/live_mode_pause_label/nav_regions/live_mode_auto_label ("Ajustes"/"Pausar"/"Regiones"/"Auto" — all short, agreed Settings term used, no Configuración anywhere).

## Scan results
- **Apostrophes:** 0 unescaped `'` in the entire file (PCRE negative-lookbehind scan) — clean.
- **Register:** no `usted`/`ustedes`, no vosotros forms, no -áis/-éis verbs; tú-imperatives throughout; verbs uniform ("toca" ×11, "presionado/presionas" ×12, zero "pulsa") — clean.
- **Inverted punctuation:** all 21 strings containing ?/! open with ¿/¡ (incl. mid-string questions like "…¿Continuar?"); no ?/! in multi-line continuation content — clean.
- **Brands:** PlayTranslate ×36, DeepL ×13, AnkiDroid ×15, Anki always as-is; no translated brand forms found — clean.
- **Regionalisms:** zero hits for ordenador/computadora/coger/enchufar/celular/vosotros — vocabulary is neutral throughout.

## Verdicts
- **Register:** pass — consistent informal tú, neutral international.
- **Terminology:** pass — mazo (8, no "baraja"), atajo (7), texto a voz (8, no "síntesis de voz"), captura de pantalla (9), Accesibilidad (14), "red de uso medido" (8, internally consistent and acceptable — Android uses both "de/con uso medido" across surfaces), paquete(s) de idioma consistent ("paquete de definiciones" is a distinct, correct concept).
- **Android-settings wording:** mostly pass — «Ajustes», «Accesibilidad», «Ajustes rápidos», «Mostrar sobre otras apps» all match; the one drift is «Apps instaladas» vs stock «Aplicaciones descargadas» (inherited from EN).
- **Inverted punctuation:** pass.
- **Legal text:** fix required — content and force are correct, but the quoted button name ("Aceptar") doesn't match the actual button ("Acepto: activar Hunyuan").
- **Truncation:** pass — all 8sp bar labels short; one 💬 on the two-line floating button.
- **Overall:** **fix-then-ship** — one ❌ (legal button mismatch) and six ⚠️, all one-line string edits; no structural problems. Caveat: this was a targeted hotlist pass, not a full review.

---

# Delta review — 2026-06-23 sync (+29 keys)
Scope: Anki pitch/frequency content options, OpenAI custom base URL, Yomitan multi-file import + auto-update, Anki audio picker. Mechanical layer re-verified programmatically (analyzer 0/0; placeholder parity; plural CLDR sets; processDebugResources BUILD SUCCESSFUL) — no 🛑.

## Findings (delta)

**Zero findings.** All 29 keys read as native-quality, neutral-international Spanish, with consistent tú-register and terminology. The one structural trap a reviewer would expect to flag here — the curly-quote → escaped-straight-quote conversion on field-name literals — is in fact the **correct** house convention, so it is intentionally *not* flagged (see below). No ❌/⚠️/💬.

| name | severity | current | suggested | note |
|---|---|---|---|---|
| — | — | — | — | (no findings) |

## Clean areas (delta)

- **¿ / ¡ inverted punctuation:** none of the 29 strings is a question or exclamation (all are labels, descriptions, status lines, or list prefixes), so no opener is required and none is missing. Verified by scanning every in-scope line for `?!¿¡` — zero hits. No risk here this sync.
- **tú-register + neutral vocab:** every imperative/verb form is tú and matches its siblings — `Usa https://` (`llm_backend_base_url_invalid`), `Úsalo solo en tarjetas de JPMN` (`anki_content_frequency_stylized_desc`, parallels the existing `anki_content_flag_*_desc` "Úsalo…" rows), `Importando … de …` (`yomitan_importing_progress`). No `usted`, no vosotros (`-áis/-éis`), no regionalisms. `yomitan_auto_update_subtitle` uses the descriptive **infinitive** ("Descargar e instalar automáticamente…"), which is the file's convention for toggle subtitles that describe an automatic behavior rather than command the user (cf. `yomitan_single_dict_subtitle`, `tts_voice_default_subtitle`) — correct, not a register slip.
- **Agreement around placeholders (the `summary_count` plural):** both forms agree — `one` = "Se importó %1$d de %2$d **diccionario**." / `other` = "Se importaron %1$d de %2$d **diccionarios**." Verb (importó/importaron) and noun (diccionario/diccionarios) both track quantity; the one-form even reads correctly at the literal "1 de 1 diccionario." The list-prefix lines use number-agnostic phrasing that works for a 1-or-many comma list: `No se pudieron leer:` / `Espacio insuficiente:` / `Ya importados:` / `Error:`. `yomitan_import_summary_more` plural ("+%1$d más") is invariant in Spanish and correct for both forms.
- **Terminology reuse (all match the rest of the file):** *acento tonal* / *descenso tonal* (`anki_content_pitch_position*`) align with `yomitan_category_pitch_accent` = "Acento tonal" and `yomitan_page_description`; *frecuencia* aligns with `yomitan_category_frequency`; *diccionario* (25×) and *tarjeta* (38×, zero "carta") are uniform; *Texto a voz* (`audio_source_tts_name`) matches `settings_header_text_to_speech` / `settings_cell_tts` (no "síntesis de voz"); *palabra resaltada* (9×) is the consistent rendering of "highlighted word"; *URL personalizada* parallels the existing `…_custom_entry` "Personalizado…"; *Avanzado* is the standard Android section header. Failure strings reuse the dominant "No se pudo…" pattern (`audio_error_loading` = "No se pudo cargar", `yomitan_import_summary_title_none` = "No se pudo importar"). Brand names (Lapis, JPMN, Wikimedia Commons, Yomitan) left untranslated.
- **The `\"FieldName\"` / `Ejemplo:` rule (deliberately not flagged):** the four `anki_content_*_desc` strings localize the explanatory prose, keep the literal field names verbatim (`\"PitchPosition\"`, `\"PAOverride\"`, `\"Frequency\"`, `\"FrequenciesStylized\"`, `\"FreqSort\"`, `\"FrequencySort\"`), and translate "Example:" → "Ejemplo:" while leaving the sample `0,2` as-is — all per spec. The EN curly quotes around those literals are rendered as **escaped straight quotes** `\"…\"`, which is the established Spanish-file convention (39 `\"` occurrences across the Anki `_desc` block and elsewhere; the lone curly-quote string, `onboarding_a11y_enable_title`, quotes an Android setting name, a different case). Converting to straight quotes here is therefore correct and consistent, not a deviation.
- **Short-label truncation:** the new short labels are all comfortably sized for their surfaces — `audio_source_picker_title` "Audio" (toolbar title), `audio_no_results` "Sin resultados", `audio_loading` "Cargando…", `llm_backend_advanced_header` "Avanzado", `yomitan_auto_update_label` "Actualización automática" (toggle row title; full-width, fine). None sits in a tiny bottom-bar slot, so no shortening needed.
- **Placeholder/markup integrity (spot-confirmed alongside the quality pass):** `yomitan_importing_progress` keeps both `%1$d`/`%2$d` spans; `summary_duplicates/invalid/no_space/failed` keep the single `%1$s` names span; both plurals keep their count spans; em-dash in `llm_backend_base_url_invalid` preserved, with "LAN" sensibly expanded to "red local (LAN)". No unescaped apostrophes in any of the 29 lines.

**Verdict:** ship as-is — no edits needed for this delta. (Scoped to the 29 synced keys; pre-existing findings above are unchanged.)

---

# Delta review — 2026-07-14 sync (174 keys)

Scope: the 174 delta keys (170 new + 4 changed) — game-audio capture/trim, History screen, Advanced LLM prompt editor, in-app updater, translation-service rows, stream-scope prompt, and the 38 `misc_*` dictionary chips. Independent review; findings are mine, not the translator's.

**Mechanical layer verified programmatically (delta only):** all 174 names present, none missing; every `%1$s`/`%2$s`/`%d` placeholder present and matching; all `<xliff:g>` spans byte-identical to EN in inner content, `id` and `example`; `\n` count matches (`floating_menu_capture_screen` keeps its break); `<b>`, `\{ \}`, `&lt;/&gt;` counts match; **0** raw/unescaped `'` or `"` in delta text content; `<plurals>` CLDR set is `one`/`other`; the eight literal keyword tokens (`{text}` `{source}` `{source_code}` `{target}` `{target_code}` `{context}` `{N}` `{strings}`) all survive byte-identical, including the three that appear as bare literals in running prose. File parses as XML. **No 🛑 build-breaking issues.**

The one EN/ES glyph delta is intentional and correct: `update_dialog_download` renders EN's `&amp;` as the conjunction — and as **"e"**, not "y", which is the right form before *instalar*. Same correct choice in `update_error_incomplete` / `_verification` ("**u** obtén", not "o obtén").

## Findings (delta)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| misc_female_speech<br>misc_male_speech | ❌ | "Término femenino"<br>"Término masculino" | "Habla femenina"<br>"Habla masculina" | **Reads as grammatical gender, not speech register.** The tag is `FEMALE_SPEECH`, whose vocabulary aliases are *"female term or language"* / *"female speech"* (`misc_vocabulary.json`) — a *register* mark meaning "used chiefly by/about women". But `misc_*` chips render **side by side with `pos_*` chips**, so the user sees `[Sustantivo] [Término femenino]` and reads "feminine noun". And these tags are not Japanese-only: `MiscVocabulary` feeds `scripts/wiktionary_filters.py filter_misc`, so they render on **every** source pack — including es/fr/de, where nouns genuinely *do* have gender and the misreading is not a misreading at all, it's the default one. "Habla femenina/masculina" is the standard Spanish linguistic term for 女性語/男性語 and is also **shorter** (14/15 vs 16/17). (Alt if brevity wins: "Uso femenino" / "Uso masculino".) |
| game_audio_trim_duration | ⚠️ | "\<seconds\> s seleccionados · \<total_seconds\> s **grabados**" | "Selección: \<seconds\> s · Grabación: \<total_seconds\> s" | **Number disagreement, confirmed reachable.** `%2$s` is `(totalDurationMs / 1000).toString()` (`GameAudioTrimActivity.kt:206`, `SentenceAnkiContentFragment.kt:293`) — a bare integer. The code's own comment says the buffer "holds only what has played since recording started this session", i.e. a tiny total is exactly the case this readout exists to explain → **"1 s grabados"** (should be *grabado*). `%1$s` is always `"%.1f"` so it is already safe (Spanish takes plural after a decimal). The label:value form kills agreement at every count and is the same shape already adopted for `settings_capture_interval_hint` ("Mínimo: \<n\> s."). Reads fine in both render sites (waveform header and card-editor row title). |
| update_error_no_space | ⚠️ | "…la actualización (**se necesitan** \<needed\>)." | "…la actualización (espacio necesario: \<needed\>)." | **Number disagreement, confirmed reachable.** `humanSize()` (`LlmModelUtils.kt:11`) emits `"%.0f MB"` and `"%d KB"` — **integers** — so "1 MB" / "1 KB" are real values, and `needed` is a *shortfall*, which is exactly where small values live → "se necesitan 1 MB". The label form is agreement-free at every value and keeps EN's parenthetical. |
| audio_source_game_enable_hint | ⚠️ | "No se está grabando: **actívalo** para capturar el audio del juego y usarlo en futuras tarjetas" | "La grabación está desactivada: **actívala** para capturar el audio del juego y usarlo en futuras tarjetas" | **Dangling masculine clitic.** "actívalo" has no masculine antecedent: the referent primed by "No se está grabando" is *la grabación* (fem.), and the only masculine noun in the sentence is *el audio del juego* — which you don't activate. The file's own sibling gets this right by naming the subject first: `history_empty_off` = "El historial de texto está desactivado. **Actívalo** para…". The suggestion reuses that shape *and* the file's existing wording for this very feature (`anki_game_audio_permission_denied` = "la grabación … permanece **desactivada**"). (Lighter alt: "…: **activa esta opción** para…".) |
| update_dialog_metered_note | ⚠️ | "Estás usando una **conexión** de uso medido." | "Estás usando una **red** de uso medido." | Terminology drift. The file's established term is **"red de uso medido"** — 4× in the committed file (`qwen_mnn_metered_warning_title`, `qwen35_2b_mnn_…`, `gemma_e2b_mnn_…`, `hymt_metered_warning_title`), plus "Esta **red** está marcada como de uso medido" ×4. The domain glossary names this exact string ("metered connection → reuse the existing metered-network term"). Tracking EN's head noun introduces a second surface form for one concept. |
| llm_status_low_memory_badge | ⚠️ | "Memoria insuficiente: traduciendo **con alternativa**" | "Memoria insuficiente: traduciendo **con una alternativa**" | Missing article. Spanish does not drop the article before a countable singular noun the way English does; "con alternativa" is not idiomatic even in terse status text. The file's own correct bare use is *after* «como»: `tr_service_offline_footer` "se usan **como** alternativa" — which is a different construction. Still comfortably short for the row (51 chars). *(Dash deliberately not flagged, per brief.)* |
| misc_yojijukugo | 💬 | "Compuesto de cuatro caracteres" (30) | "Compuesto de 4 caracteres" (25) | Truncation risk on a width-constrained chip: it is **2× the longest `pos_*` sibling** ("Verbo auxiliar", 14) and 13 chars longer than the next-longest `misc_*`. Describing it is correct (Spanish has no native term, and the glossary forbids romanizing "yojijukugo") — just tighten it. |
| misc_idiomatic | 💬 | "Idiomático" | "Modismo" | As a bare chip, "Idiomático" reads as *"relating to language"*; the collocation that carries the sense is "expresión idiomática". **"Modismo"** is the standard Spanish lexicographic term for an idiomatic expression (and the tag's own alias is literally `idiomatic expression`), is shorter, and collides with neither `pos_phrase` = "Locución" nor `pos_expression` = "Expresión". |

## Clean areas (delta) — checked, no findings

- **Inverted punctuation.** All **7** questions in the delta open correctly, including the two the brief called out as mid-string/placeholder risks: `history_clear_confirm_title` «¿Borrar todo el historial?», `history_delete_confirm_title` «¿Eliminar esta entrada?», `llm_prompt_discard_title` «¿Descartar los cambios?», `settings_ocr_disable_manga_title` «¿Desactivar MangaOCR?», `settings_ocr_disable_manga_msg` «¿Conservar el modelo descargado (…) o eliminarlo…?», `stream_kind_prompt_title` «¿Qué opción de uso compartido elegiste?», `tr_service_remove_title_fmt` «¿Quitar \<service\>?». Zero exclamations in the delta, so no `¡` is owed. Programmatic `?`/`¿` and `!`/`¡` count parity: clean.
- **Register.** Zero `usted`/`ustedes`, zero vosotros forms, zero `-áis`/`-éis`. (The only regex hit, `game_audio_trim_use_tts` "en **su** lugar", is the fixed idiom for "instead", not a possessive.) The file's three-way system holds across the delta: **buttons/content-descriptions = infinitive** (Copiar, Eliminar, Descartar, Restablecer, Quitar, Reintentar, Detener, Abrir ajustes, Descargar e instalar, Guardar de todos modos, Usar/Reproducir la selección, Eliminar/Conservar modelo, Añadir a Anki, Cambiar el idioma de origen/destino, Elegir herramienta de OCR, Editar región, Quitar servicio); **instructional prose = tú imperative** (Introduce la URL…, Importa diccionarios…, Actívalo…, Inténtalo de nuevo…, Toca para iniciar o detener…, Mantén presionado…); **titles = noun phrase or infinitive** (Historial, Error de actualización, Recortar el audio del juego, Añadir servicio de traducción). **No imperative button among infinitive siblings.** `llm_prompt_warning_title` "Revisa este prompt" is the delta's only imperative *title* — considered and passed: EN is imperative there too ("Check this prompt"), it is an advisory call-to-action, and its fatal sibling correctly stays a statement ("No se puede guardar este prompt"), mirroring EN's own pairing.
- **Prose-imperative vs button-infinitive is not a cross-reference break.** `update_error_incomplete`/`_verification` say "Inténtalo de nuevo" in the body while the button (`update_error_retry`) says "Reintentar". In EN both are "Try again". This is the register system working as designed, not drift — EN neither quotes nor capitalizes it as a button citation.
- **The *prompt* / *instrucción* collision does not exist.** "prompt" is the single noun across all 20 `llm_prompt_*` keys (44 occurrences, masc.); **"instrucciones" appears exactly once in the whole file** — in `llm_prompt_row_system_subtitle`, precisely where EN says "instructions". "petición" appears exactly twice — in the two subtitles where EN itself says "request". No term is doing double duty.
- **The *Obsoleto* collision does not exist.** `deprecated_badge_label` = "Obsoleto" (committed); `misc_obsolete` = **"Desusado"** — which is not a dodge but the *correct* DLE mark (`desus.`). Deliberate and right.
- **Remove / Delete / Clear stay three distinct verbs**, exactly as EN keeps them: **Quitar** (services — `tr_service_remove_confirm`, `_title_fmt`, `_delete_cd`), **Eliminar** (entries/models — `history_action_delete`, `settings_ocr_disable_delete`), **Borrar** (clear-all — `history_clear_menu`, matching committed `btn_clear`/`lang_search_clear_cd`). `tr_service_remove_message` nails the distinction in one sentence: "Esto **quita** el servicio de la lista y **elimina** su clave de API guardada." `history_clear_confirm_message` correctly uses "se eliminarán" because **EN's own message says "deleted"** under a "Clear" action.
- **`settings_yomitan_count_summary` plurals.** `one` = "%d **diccionario importado**", `other` = "%d **diccionarios importados**" — noun *and* participle both track the count, and the `one` form reads correctly at the literal "1 diccionario importado". CLDR set is `one`/`other`. Correct.
- **The other placeholder-adjacent strings read correctly with real values.** "¿Quitar **OpenAI**?" (no article → no gender risk, unlike a "Remove the %s?" shape); "Tamaño de la descarga: **128 MB**" and "…el modelo descargado (**68 MB**)…" are label/parenthetical → agreement-free; "Hoy: **12.345** tokens"; "Reconocido por **PaddleOCR**"; "Abrir **PlayTranslate**"; "**Auto Furigana**"; "**{text}** no se rellena en este prompt…". Only the two flagged above can disagree.
- **`ocr_source_label` mirrors its sibling's structure**, as the glossary requires: committed `translation_source_label` = "**Traducido por** %1$s" → delta "**Reconocido por** %1$s". Not a fresh translation of the English.
- **"Captured" stays one verb.** `settings_cell_history_summary_on/off` "frases **capturadas**", `history_toggle_subtitle` "las frases **capturadas**", `history_empty_off` "las frases que **captura** PlayTranslate", `audio_source_game_enable_hint` "**capturar** el audio", `floating_menu_capture_screen` "**Capturar**" — all on the committed "captura de pantalla" verb. No second verb introduced.
- **Hotkey rows byte-match their real control labels** — the best work in this delta. `hotkey_auto_translation_dialog_title` = "Traducción automática" **byte-matches** committed `live_mode_auto_translate_label`; `hotkey_auto_hint_dialog_title` = "Auto \<hint\>" **byte-matches** committed `live_mode_auto_with_hint`. The resulting asymmetry ("…detener **la traducción automática**" vs "…detener **Auto** Furigana") is therefore *correct*: each row names the control the user actually sees. `settings_ocr_use_manga_subtitle` "el **modo automático**" likewise matches committed `settings_hide_overlays_during_auto_mode` / `settings_overlay_mode_subtitle`.
- **Other terminology all resolves against the committed file:** *servicio de traducción* (`settings_cell_translation_services` = "Servicios de traducción"); *Proveedor*; *LLM* kept as the Latin initialism; *Superposiciones* (`settings_overlay_mode_title` "Modo de superposición", `settings_hide_overlays_*`); *modo/traducción **en vivo*** (`error_live_mode_unsupported_backend`); *tarjetas de frase* (`anki_content_flag_sentence`, `anki_content_words_table`); *texto a voz*; *consultas de palabras* (`onboarding_welcome_learn_body`); *lote* ↔ "Prompt por lotes"; *Palabras clave*; *Personalizado* (`llm_backend_preset_custom`); *clave de API*; *alternativa* = fallback. `settings_header_advanced_llm` "**Configuración** avanzada de LLM" is the file's only "Configuración" — considered and passed: EN deliberately says *configuration*, not *Settings*, and rendering it "Ajustes" would collapse two distinct English terms. System-settings strings correctly keep **"ajustes"** (`update_unknown_sources_button` "Abrir ajustes").
- **`stream_kind_*` (deliberate, not flagged).** The two share-scope buttons keep AOSP SystemUI's Spanish ("Compartir una aplicación" / "Compartir toda la pantalla"). Worth noting the body was made to *agree with them*: `stream_kind_prompt_message` says "una sola **aplicación**" where the rest of the file says "app". Those are the **only 2** "aplicación" in the file vs 19 "app/apps" — and that is the right call, because the dialog must read coherently against its own AOSP-locked buttons.
- **The 38 `misc_*` chips — the four clusters are each internally distinguishable**, and most are real DLE marks rather than glosses of the English: obsolescence = **Arcaico / Desusado** (`desus.`) **/ Anticuado** (`ant.`) **/ Histórico**, with **Poco usado** (`p. us.`) correctly kept outside the cluster for `misc_rare`; informality = **Coloquial** (`coloq.`) **/ Informal / Familiar** (`fam.`) **/ Jerga**, with a consistent Jerga / Jerga de internet / Jerga del manga family; honorifics = **Honorífico / Humilde / Cortés**, the standard Spanish trio for sonkeigo/kenjōgo/teineigo and distinct from **Formal**; offensiveness = **Despectivo** (`despect.`) **/ Ofensivo / Vulgar** (`vulg.`) **/ Insulto** — four distinct words, and while "Insulto" is a noun-gloss rather than a mark, Spanish lexicography has no dedicated *slur* mark and it is the shortest unambiguous option, so it stands. Also correct: **Figurado** (`fig.`), **Poético** (`poét.`), **Irónico** (`irón.`), **Onomatopeya**, **Infantil** (`infant.`), **Neologismo**, **Solo kana** / **Solo kanji** (loanwords kept per glossary). Register and brevity match the committed `pos_*` family.
- **Truncation.** `service_llm_badge` = "LLM" (3); `probe_initializing` = "Iniciando…" (10 — correctly chosen over the longer, more literal "Inicializando…", per the "keep short" note); `floating_menu_capture_screen` = "Capturar\npantalla" (8/8) — its `\n` survives, and its first line is exactly the "Capturar" that the previous cycle recommended for the sibling `floating_menu_btn_capture_region`, so the two buttons now line up. Only `misc_yojijukugo` needs shortening (💬 above).

**Verdict:** **fix-then-ship.** One ❌ (the fem/male chips assert grammatical gender instead of speech register — the only finding that changes what the UI *claims*), five ⚠️ (two confirmed-reachable number-agreement breaks, one dangling clitic, one glossary term, one missing article), two 💬. All are one-line string edits; no structural problems. The delta is otherwise strong — the Remove/Delete/Clear three-way split, the DLE-grade `misc_*` marks, the "e"/"u" conjunction choices, and the hotkey↔control byte-matches are all better than a literal pass would have produced.

---

# Delta review round 2 — 2026-07-14

Fresh independent re-derivation of the 174 delta keys. I wrote none of this and reviewed none of it. Primary target per brief: **regressions introduced by round 1's 8 edits**.

**Mechanical layer re-verified after the edits (delta only):** file parses as XML; `%n$s`/`%d` placeholder sets match EN key-for-key; every `<xliff:g>` span matches EN on `id` *and* inner content; the eight literal keyword tokens (`{text}` `{source}` `{source_code}` `{target}` `{target_code}` `{context}` `{N}` `{strings}`) survive byte-identical; `\n` counts match; **0** unescaped `'`/`"` in delta text; plurals CLDR set is `one`/`other`. All 7 delta questions open with `¿`, zero `!` so zero `¡` owed — parity clean. **No 🛑.**

## Round-1 fixes, re-derived from scratch

| key | round-1 change | verdict |
|---|---|---|
| `misc_female_speech` / `misc_male_speech` | → "Habla femenina" / "Habla masculina" | **Holds.** `habla` is a feminine noun (takes `el` for phonetic reasons only), so both adjectives correctly agree feminine — "Habla masculina" is right, not a typo. Rendered beside a `pos_*` chip (`Sustantivo · Habla femenina`) it can no longer be parsed as "feminine noun": it is a noun phrase, not an adjective. Verified `renderMisc`'s `.distinct()` (`MiscLabels.kt:26`) — **all 38 `misc_*` labels are still mutually distinct**, so nothing silently collapses; **no `misc_*` ↔ `pos_*` label is identical**. |
| `game_audio_trim_duration` | → "Selección: %1$s s · Grabación: %2$s s" | **Holds, and is a net width win.** Agreement-free at every count. Measured at 15sp (`Text.PT.RowTitle`): new = **229.8dp** vs pre-fix **247.7dp** — the fix made it *narrower*, and it fits the trim column (264dp at 360dp) and the Anki cell. No wrap regression. |
| `update_error_no_space` | → "(espacio necesario: %1$s)" | **Holds** — and it is more literally correct than round 1 knew: `preflightStorage` (`ApkUpdateManager.kt:74`) returns `(assetSize − partial) + 100 MB headroom`, i.e. **the total space required**, so "espacio necesario" is exactly the quantity. (Side note: the 100 MB headroom means the old "se necesitan %s" was never actually reachable at "1 MB" — but the replacement is correct and no worse.) |
| `audio_source_game_enable_hint` | → "La grabación está desactivada: actívala…" | **Holds.** Clitic now resolves (`la` → *la grabación*), and the later "usarlo" still correctly points at *el audio del juego*. Checked the truncation risk the fix created (90 → 103 chars): it renders into `settings_row_switch`'s `tvRowSubtitle`, style `Text.PT.RowSubtitle` — **no `maxLines`, no `ellipsize`** — so the extra length can only wrap, never clip. |
| `update_dialog_metered_note` | → "red de uso medido" | **Holds.** Matches the 4 committed uses of the term; no second surface form. |
| `llm_status_low_memory_badge` | → "traduciendo con una alternativa" | **Holds.** Grammatical, and it cannot overflow: it renders into `tvOfflineWarningLine` (`settings_row_backend_offline.xml:209`), `match_parent` × `wrap_content`, **no `maxLines`** — despite the key's name it is a wrapping warning *line*, not a fixed-width badge. |
| `error_capture_blocked_secure` | → "la app capturada" | **Holds, and fixes more than it claimed.** The error fires on a sustained all-black captured frame (`ReconcilerLiveMode.kt:360`), i.e. the *captured* surface is FLAG_SECURE — so the referent is right in both single-app and whole-screen modes. It also kills EN's real ambiguity ("this app" could be read as PlayTranslate itself) and now **matches its sibling** `error_single_app_not_fullscreen`, which already said "la app capturada". |

**Zero regressions from the 8 edits.** Round 1's two 💬 were correctly *not* applied: `misc_idiomatic` stays "Idiomático" (settled), and `misc_yojijukugo` stays "Compuesto de cuatro caracteres" — the brief retracts that one outright (misc chips join into one wrapping `TextView` with no `maxLines`/`ellipsize`, so accuracy beats brevity and it must **not** be shortened).

## Findings (round 2)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| game_audio_trim_use_tts<br>game_audio_trim_save | ❌ | "Usar texto a voz en su lugar"<br>"Usar la selección" | "Usar TTS" **or** "Texto a voz"<br>"Usar selección" | **The trim action row overflows and hard-clips the primary confirm button. Measured: 472dp.** See the measurement below. Both strings must change: the 88dp `minWidth` floor means shortening `use_tts` *alone* cannot fit a 360dp screen while `save` = "Usar la selección". |
| update_error_no_space | 💬 | "No hay suficiente **espacio** libre … (**espacio** necesario: 230 MB)." | "No hay suficiente espacio para descargar la actualización (espacio necesario: 230 MB)." | Round-1's fix introduced an *espacio … espacio* echo in one sentence. Dropping "libre" removes it at no cost to meaning. Cosmetic. |
| settings_llm_context_subtitle | 💬 | "Solo en línea. Envía a **los traductores LLM** las últimas líneas de texto registrado…" | "Solo en línea. Envía las últimas líneas de texto registrado a **los traductores LLM en la nube**…" | EN marks the destination as *online* **twice** ("Online only. Give **online** LLM translators…") — deliberate redundancy on a data-egress disclosure. ES marks it once. The scope is still recoverable from "Solo en línea.", so this is polish, not a defect; reusing "en la nube" (already the delta's term in `llm_prompt_row_system_subtitle`) restores the signal without an "en línea … en línea" echo. |
| error_capture_blocked_secure | 💬 | "la app **capturada** bloquea la **captura** de pantalla" | "…la app capturada **impide** la captura de pantalla." | Same-root echo introduced by the (correct) round-1 fix. "impide" breaks it. Purely cosmetic — the string is accurate as it stands. |

## The trim-row measurement (`activity_game_audio_trim.xml`)

**Model** — read from the layout + the resolved styles, not assumed:
- Row = `LinearLayout`, `match_parent`, `padding=12dp` (→ 24dp horizontal).
- `btnTrimUseTts`, `btnTrimNoAudio` = `Widget.Material3.Button.TextButton` → `m3_btn_text_btn_padding_left/right` = **12dp + 12dp**; `btnTrimNoAudio` has `layout_marginStart=4dp`.
- `btnTrimSave` has **no** `style` → theme `materialButtonStyle` → `Widget.Material3.Button` (filled) → `m3_btn_padding_left/right` = **24dp + 24dp**. (Theme is stock `Theme.Material3.*`; no `materialButtonStyle` override in `styles.xml`.)
- All three inherit **`android:minWidth = 88dp`** from `Base.Widget.AppCompat.Button` (Material overrides only `maxWidth`). This floor is load-bearing below.
- Type: `?attr/textAppearanceLabelLarge` → **14sp, sans-serif-medium, letterSpacing 0.00714286em** (= +0.1dp per char); `textAllCaps=false` in the layout. Measured with the real Roboto (google/fonts variable, wght 500 / wdth 100).
- The `Space` (0dp, `weight=1`) is a **spacer, not a shrinker**: on overflow `LinearLayout` hands it `max(0, delta)` = **0**, and the non-weighted buttons keep their natural widths. `MaterialButton` sets no `ellipsize`, so the last child simply runs off the right edge and is pixel-clipped.

**Spanish, at 14sp:**

| button | string | width |
|---|---|---|
| `game_audio_trim_use_tts` | "Usar texto a voz en su lugar" | 200.0dp |
| `game_audio_trim_no_audio` | "Sin audio" | 88.0dp *(at the minWidth floor)* |
| `game_audio_trim_save` | "Usar la selección" | 156.1dp |

> **Row = 12 + 200.0 + 4 + 88.0 + [Space→0] + 156.1 + 12 = 472.1dp**

**Is `game_audio_trim_save` reachable?** **No — it is clipped at both widths.** Laid out LTR it occupies x = **[304, 460]**, its label x = [328, 436]:

| screen | overflow | confirm button visible | label visible | user sees |
|---|---|---|---|---|
| **360dp** | **+112dp** | 56 / 156dp (**36%**) | 32 / 108dp (30%) | ≈ **"Usar"**, right edge gone |
| **411dp** | **+61dp** | 107 / 156dp (**69%**) | 83 / 108dp (77%) | ≈ **"Usar la selec"**, hard cut mid-word |

The 56dp sliver still exceeds the 48dp touch target, so the button is technically *tappable* — but at neither width is it fully visible, and at 360dp its label is unreadable. For a screen's primary confirm, that is a break.

**Root cause is the layout, not Spanish.** English measures **377.6dp** and therefore *already overflows a 360dp phone* (it fits 411dp). Spanish is the second-worst locale and fails at **every** common width. Six other locales fail too:

| fits both | fr 530 · de 571 · tr 565 · ru 535 · vi 489 · **es 472** · ar 448 — overflow 360 **and** 411 |
|---|
| **EN 378** — overflows 360 only · th 357 · pt-BR 337 · ja 326 · ko 297 · zh 292 — fit both |

**The locale fix, with the floor math.** Because `no_audio` is already pinned at the 88dp `minWidth` floor, the row's *minimum possible* width while `save` = "Usar la selección" is `12 + 88 + 4 + 88 + 156.1 + 12` = **360.1dp** — over budget even if `use_tts` were a single character. **`game_audio_trim_use_tts` cannot be fixed on its own.** Both must shrink:

| variant | row | 360dp | 411dp |
|---|---|---|---|
| current | 472.1dp | OVER | OVER |
| "Usar texto a voz" + "Usar la selección" | 398.2dp | OVER | ok |
| "Usar TTS" + "Usar la selección" | 360.1dp | **OVER by 0.1dp** | ok |
| **"Texto a voz" + "Usar selección"** | **354.6dp** | ok (5dp slack) | ok |
| **"Usar TTS" + "Usar selección"** | **345.2dp** | ok (15dp slack) | ok |

- "Usar TTS" is the widest-margin option and has direct precedent (pt-BR took exactly this width exception). Its cost: the ES file otherwise only uses "TTS" inside the brand "Google TTS"; standalone the glossary term is "Texto a voz".
- "Texto a voz" keeps the glossary term (`audio_source_tts_name` = "Texto a voz"), still fits, and pairs cleanly with the noun-phrase sibling "Sin audio". 10dp less slack.
- **If `save` drops its article, `game_audio_trim_play` should too** — "Reproducir la selección" → "Reproducir selección" — or the two selection verbs stop being parallel. (Play is centered in a 264dp column at 193dp; it fits either way, so this is for consistency, not width.)

**Caveat the string edit cannot remove:** even the best variant clears a 360dp phone by 5–15dp. Any `fontScale > 1.0` (accessibility large text) re-breaks the row instantly, and EN stays broken at 360dp regardless. **The durable fix is the layout** — give the two `TextButton`s `layout_weight` + `maxLines=1` + `ellipsize=end` so they yield instead of pushing, or stack the row. Filed here because I was asked to measure it; the layout change is code, not `values-es`.

## Clean areas (round 2) — checked, no findings

- **Agreement around placeholders with real values.** Swept every delta string that takes one: "¿Quitar **OpenAI**?" (no article → no gender exposure), "Abrir **PlayTranslate**", "Actualizando **PlayTranslate**", "Reconocido por **PaddleOCR**", "Clave ••••**4f2a**", "Tamaño de la descarga: **128 MB**", "(espacio necesario: **230 MB**)", "¿Conservar el modelo descargado (**68 MB**) o **eliminarlo**…?" (→ *el modelo* ✓), "Auto **Furigana**", "**{text}** no se rellena…", "Selección: **2,4** s · Grabación: **147** s". **After round 1's edits there is no reachable agreement break left in the delta.**
- **`tr_service_status_usage_today_fmt` is safe.** "Hoy: %1$s tokens" is fed by `UsageTracker.todayString()` = `NumberFormat.getNumberInstance(Locale.getDefault())` (`UsageTracker.kt:61`) → renders "12.345" with the Spanish thousands separator. Correctly localized; not a third instance of the `Locale.US` bug class.
- **The 38 `misc_*` chips.** All distinct (verified against `.distinct()`); four clusters still separable — offensiveness (Despectivo / Ofensivo / Vulgar / Insulto), obsolescence (Arcaico / Desusado / Anticuado / Histórico, with Poco usado held out for `rare`), informality (Coloquial / Informal / Familiar / Jerga + Jerga de internet / del manga), honorifics (Honorífico / Humilde / Cortés, distinct from Formal) — and the new Habla femenina / masculina pair sits outside all four. The set mixes nouns (Eufemismo, Onomatopeya, Jerga, Insulto) with adjectives (Arcaico, Figurado, Coloquial); considered and passed — that mix is normal for Spanish lexicographic marks and mirrors what each term naturally is.
- **`misc_polite` = "Cortés" collides with `inflection_polite` = "Cortés" — inherited, not a bug.** EN has the identical collision (`misc_polite` = `inflection_polite` = "Polite"), the two render in different rows through different joins, and both readings are correct (丁寧語 register vs ます polite form). No action.
- **Register survived the edits.** "actívala" (`audio_source_game_enable_hint`) now matches the shape of its committed sibling `history_empty_off` ("Actívalo"). Buttons stay infinitive (Copiar / Eliminar / Descartar / Restablecer / Quitar / Reintentar / Detener / Abrir ajustes / Guardar de todos modos), prose stays tú-imperative (Introduce / Actívala / Inténtalo / Toca / Mantén presionado), titles stay noun-phrase. Zero `usted`, zero vosotros, zero `-áis`/`-éis`.
- **Terminology after the edits.** "red de uso medido" is now the single form (no "conexión" variant left). "la app capturada" is now used by both `error_capture_blocked_secure` and `error_single_app_not_fullscreen`. "grabación" is the one noun for the recording across `audio_source_game_enable_hint`, `anki_game_audio_permission_denied` and `game_audio_trim_duration`'s new "Grabación:" label. "alternativa" = fallback, unchanged.

**Verdict: FIX FIRST** — 1 ❌, 0 ⚠️, 3 💬. The ❌ is the trim action row: at **472dp** it overruns a 360dp phone by 112dp and a 411dp phone by 61dp, hard-clipping the primary confirm button (36% / 69% visible). It needs **two** string edits (`game_audio_trim_use_tts` *and* `game_audio_trim_save`) because the 88dp button `minWidth` floor puts the row's best case at 360.1dp otherwise — plus a layout fix that is out of scope for this file and that EN needs too. Round 1's 8 corrections are all sound and introduced **no regressions**; everything else in the delta is clean.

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
| `settings_ocr_note_mlkit` | ⚠️ | "Rápido, incluso en pantallas con mucho texto" | "Ágil, incluso en pantallas con mucho texto" | The English comment forbids reusing the literal Fast tier label; the first pass reused «Rápido», the same word as `ocr_label_paddle_fast`, so the two rows read as the same tier sitting side by side in one list. |

### Clean areas (delta) — checked, no findings

**tú** throughout — Cambia, Puedes, Añade, Comprueba, prueba, Toca, Elige, Apunta, Permítelo, acércate, Desliza, Úsalo, Importa, activa, configura, desactiva. Neutral international vocabulary only: ajustes, pantalla, archivo, aplicación/app, eliminar — no vosotros and no regionalisms. The delta contains no question or exclamation sentence, so there is no ¿ / ¡ contact point to get wrong; the one interrogative surface nearby (`settings_ocr_delete_title`) is untouched and already correct. “ ” quotes in `a11y_stuck_message_xiaomi` and `settings_ocr_footer_guidance`. **motor** (engine) / **herramienta** (tool) / **modelo** (model) stay distinct and all three meet in `settings_ocr_delete_camera_import_note`. **instantánea** for the camera freeze-frame keeps «captura de pantalla» free (`anki_group_screenshot`). Gender and number agree around every placeholder read with a real value (Se importó 1 diccionario / Se importaron 4 diccionarios). Plurals one/other.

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

Independent pass — I wrote none of these strings. Scope: `card_words_in_sentence`,
`anki_added_sentence_success`, `anki_added_word_success`, `game_audio_zoom_hint`,
`anki_first_field_unmapped`, `anki_first_field_empty`,
`history_hide_translations_toggle_title`, `history_hide_translations_toggle_subtitle`.

**Mechanical layer verified programmatically over the 8 keys:** all 8 present, no extras;
file parses as XML; every `<xliff:g>` span matches EN byte-for-byte on `id`, `example`
*and* inner content (`field_name`/`brand_anki` spans in both first-field strings);
placeholder multisets identical to EN (`%1$s` ×1 in each first-field string, none
elsewhere); `<b>`, `\n`, `\{ \}`, `&lt;/&gt;/&amp;` counts match (all zero here); **0**
unescaped `'` or `"` in the delta — the four field-name quotes are escaped straight
`\"`; `name=` untouched; `Anki` untranslated in all four strings that carry it. Each key
also sits in its EN neighbourhood (`anki_added_no_audio` → sentence → word;
`audio_source_game_enable_hint` → zoom hint; `anki_field_mapping_unconfigured` →
unmapped → empty; `history_capture_image_toggle_subtitle` → title → subtitle). The one
file-order divergence from EN is the pre-existing relocation of the `pos_*` /
`inflection_*` blocks, untouched by this delta. **No 🛑 build-breaking issues.**

### Findings (delta)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| `anki_first_field_empty` | ⚠️ | "…<xliff:g>Anki</xliff:g> usa el primer campo para identificar la nota, así que **necesita** un valor en todas las tarjetas." | "…, así que **ese campo** necesita un valor en todas las tarjetas." | Pro-drop hands the null subject of `necesita` to the last overt 3sg subject — **Anki** — so the clause lands as "Anki needs a value on every card" and the alert stops pointing at the field the user has to fill. EN's "it" is loose in the same spot, but English adjacency pulls it back to "the first field"; Spanish subject continuity does not. Both sibling locales had to name the referent for exactly this reason (`pt-rBR` "então **esse campo** precisa ter um valor", `fr` "**ce champ** doit donc contenir une valeur"). It is a full alert, so the three extra characters are free. |
| `history_hide_translations_toggle_title` | 💬 | "Ocultar las traducciones" | "Ocultar traducciones" | The article is grammatical, but this file uses it only where the referent is deictic — the translations currently on the game screen (`translate_button_subtitle_hold_to_hide_translations`, `cd_toggle_translation_visibility`, `overlay_hide_controls_title`). Bare label positions drop it: the sibling toggle title immediately above is `history_capture_image_toggle_title` = "Guardar imágenes de captura", and the closest verb-matched labels are `settings_hide_overlays_during_auto_mode` = "Ocultar superposiciones" and `hotkey_show_translations_dialog_title` = "Mostrar traducciones". Also 24 → 20 chars in a settings-row title. |
| `anki_first_field_unmapped` | 💬 | "Asigna un valor a \"…\" para que <xliff:g>Anki</xliff:g> **pueda** identificar la nota." | "Asigna un valor a \"…\" para que <xliff:g>Anki</xliff:g> identifique la nota." | The EN comment pins this string to the Android 12+ two-line toast clamp. At `example="Key"` ES is 64 chars to EN's 51; with a long real field name — `IsTargetedSentenceCard`, which this app's own `anki_content_flag_targeted_sentence_desc` names — it is 83 to EN's 70, and the field name is user-defined and unbounded. `para que` + subjunctive already carries the "can", so dropping `pueda` buys back 6 chars with no loss of meaning; `fr` shipped that same compression ("pour qu\'Anki identifie la note"). Not wrong as written — take this only if the toast is observed clipping. |

### Clean areas (delta) — checked, no findings

**The two one-tap toasts are the strongest pair in the delta.** `anki_added_sentence_success`
"Tarjeta de frase añadida a Anki" / `anki_added_word_success` "Tarjeta de palabra añadida a
Anki": feminine `añadida` agrees with `tarjeta`; the compounds byte-match the mode chips the
toast exists to make visible — `anki_mode_sentence` = "Frase", `anki_mode_word` = "Palabra" —
and "tarjeta de frase" is already the file's established compound (`anki_game_audio_row_subtitle`,
`anki_content_words_table`, `anki_content_flag_sentence`). `añadir` (not `agregar`) matches
`anki_added_no_audio` and `history_action_anki`, keeping the neutral-international line. I
checked the participle-attachment trap — `tarjeta` and `frase`/`palabra` are both feminine, so
`añadida` is formally free to attach to the nearer noun — and cleared it: "tarjeta de frase" is a
determinerless classifying compound, which blocks internal modification, so the head-noun reading
is the only live one. One out-of-scope observation, no action asked: `anki_added_no_audio`
"Añadido a Anki" is masculine and now sits one string above two feminine "…añadida" toasts;
that asymmetry is inherited from EN ("Added to Anki" vs "Sentence card added to Anki") and the
string is not in this delta.

**`nota` for Anki's "note" is the right call, and the mixed vocabulary is EN's, not the
translator's.** AnkiDroid's own Spanish UI uses *nota* / *tipo de nota*, so a user who has ever
opened AnkiDroid reads it immediately. The file otherwise says *tarjeta* / *tipo de tarjeta*
because the app's English says "card type" where Anki says "note type" — a source-side divergence,
not a locale drift. `anki_first_field_empty` puts both nouns in one alert ("está vacío en esta
**tarjeta** … identificar la **nota** … en todas las **tarjetas**"), which is faithful to EN and
actually makes the one-note-many-cards relation visible rather than hiding it.

**`Asigna` is the file's mapping verb.** It matches `anki_content_source_pick_title` = "Asignar
\"%1$s\"" — the very dialog that opens right after this toast — and `anki_card_type_edit_mapping_row_label`
= "Editar asignación de campos". No stray *mapear*. The fronted "El campo \"X\"" in
`anki_first_field_empty` is a deliberate improvement on EN's bare quoted placeholder: it gives
`está vacío` a masculine anchor instead of leaving agreement to a free-form user string, the same
move `pt-rBR` made ("O campo …"). Kept out of `anki_first_field_unmapped`, where the placeholder is
a `a`-marked object and needs no anchor — correct asymmetry, not an inconsistency.

**Field-name quotes: escaped straight `\"` is correct and already adjudicated.** EN's comment
calls its curly quotes intentional typography, and `de`/`fr`/`pt-rBR` all used their typographic
pairs for these two keys — but this file's rule (settled in the 2026-06-23 delta review above) is
*escaped straight quotes for literal field names*, curly `“ ”` reserved for names the user sees in
Android or in another app's chrome (`onboarding_a11y_enable_title`, `a11y_stuck_message_xiaomi`,
`settings_ocr_footer_guidance`), and `« »` for this app's own button labels
(`status_idle`, `status_hold_hint`, `hymt_legal_message`). The two new strings quote an AnkiDroid
field name and match `anki_content_source_pick_title` and the `anki_content_*_desc` block exactly —
the sub-family the user meets in the same flow. Note for the record that the premise "the file has
zero curly quotes" is not accurate: it has 3 `“ ”` pairs and 4 `« »` pairs. The `\"` choice is
family-consistent, not file-uniform, and family consistency is the right axis here.

**`card_words_in_sentence`** "Palabras en la frase" — *frase* matches the app's one word for
"sentence" everywhere (`anki_mode_sentence`, `history_toggle_subtitle`), so the baked-in card header
and the mode chip that produced the card agree. Uppercased by the card CSS it is 20 chars to EN's
17; the alternative "Palabras de la frase" is the same length and no clearer, so there is no
shortening available and none needed for a full-width card-back header.

**`game_audio_zoom_hint`** "Pellizca para ver más o menos audio" — *pellizcar* is Google's own
Spanish verb for the pinch gesture, and the tú imperative is right. The bare, object-less imperative
is this file's established hint shape (`notif_text` "Toca para volver a…", `cd_drag_to_reorder`
"Arrastra para reordenar", `capture_sliver_expand_hint` "Toca para ver más opciones"), so no object
is owed. I considered the "más o menos" fixed-adverbial garden path ("roughly") and cleared it:
`ver más o menos` in the adverbial reading would mean "to see approximately", which is semantically
empty, so the comparative-quantifier reading resolves at once. I also checked the alternatives that
would remove the adjacency — *ampliar/reducir el audio*, *acercar/alejar el audio* — and rejected
them: every one of them invites a volume reading, which "ver" cleanly forecloses. At 35 chars to
EN's 32 it is safe in a centered caption. No waveform noun exists in this file, so none was owed.

**`history_hide_translations_toggle_subtitle`** "Muestra solo el texto capturado. Toca una línea
para ver su traducción." — the 3sg-descriptive opener is the file's toggle-subtitle voice, not a
register slip: `history_toggle_subtitle` "Guarda las frases capturadas…" and
`history_capture_image_toggle_subtitle` "Conserva una foto de cada captura…" are the two subtitles
it sits between, both built the same way. *texto capturado* reuses the app's established capture
verb (`history_toggle_subtitle`, `history_empty_off`) rather than opening a second one. **línea**
for EN's "row" is better than a literal *fila*: this screen already calls its entries *líneas*
(`history_empty_none` "Las líneas aparecen a medida que se traducen", `history_clear_confirm_message`
"Todas las líneas guardadas"), and EN itself uses three nouns (line/row/entry) for one object, so
the translator collapsed to the one the screen already teaches — `entrada` stays reserved for
`history_delete_confirm_title`, matching EN's "entry". Second sentence imperative matches EN.

**Register, punctuation, brands.** tú throughout the delta (Asigna, Pellizca, Toca; Muestra/Conserva
in the descriptive voice; `Ocultar` infinitive for the label). No `usted`, no vosotros forms, no
regionalisms (*audio*, *tarjeta*, *pantalla*, *campo*). None of the 8 is a question or exclamation,
so there is no ¿ / ¡ contact point to miss. `Anki` untranslated in all four occurrences.

**Verdict: ship with one edit.** One ⚠️ (`anki_first_field_empty`'s null subject — it changes what
the alert tells the user to do) and two 💬. No ❌, no 🛑.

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
| yomitan_update_done_message | ⚠️ | «%1$s **ya** está actualizado.» | «%1$s **ahora** está actualizado.» | Meaning shift plus a collision. EN is "X is **now** up to date" — the alert that fires *after* a successful install, where "now" reports the result. «ya» says *already*, which is the no-update case, and it made this string echo `yomitan_update_none_title` («Ya está actualizado») verbatim, so success and no-op read alike. |
| settings_debug_angle_gate | 💬 | «Umbral de ángulo clásico (10°)» | «Umbral clásico de ángulo (10°)» | Attachment: a postposed adjective binds to the nearest noun, so this reads "classic **angle**". The EN comment is explicit that the *threshold* is the legacy one (10° instead of the current 3°). Moving «clásico» onto «Umbral» fixes it without adding words. Same fix applied in ar / fr / pt-BR this round. |

### Clean areas (delta) — checked, no findings

**Update vocabulary reused from the app updater.** «Actualización disponible» and «No se
pudo buscar actualizaciones» are byte-identical to `update_dialog_title` /
`update_check_failed_title`; `yomitan_update_check_failed_message` follows
`yomitan_download_error_message`'s «Comprueba tu conexión e inténtalo de nuevo»;
`yomitan_update_scan_active_message` closes with `anki_models_unavailable`'s «Inténtalo de
nuevo en un momento». «Buscando actualizaciones» is the gerund progress form of
`update_progress_verifying` «Verificando…».

**Gender around the placeholder is anchored, not guessed.** «%1$s se puede actualizar»,
«los datos de %1$s», «%1$s tiene la última versión» — the only agreeing forms
(«actualizado» in the success message) default to masculine, matching the file's own
`yomitan_duplicate_message` («%1$s ya está importado»), i.e. agreement with the implied
*diccionario*, not with an arbitrary title.

**«Hay que volver a descargarlo» matches the file's own repair idiom.** `yomitan_outdated_label`
already says «Hay que volver a importarlo tras actualizar la aplicación», so the re-download
prompt is the same construction one verb over, rather than a new one.

**«Idioma de origen» is the file's term**, from `llm_prompt_kw_source_desc` («del idioma de
origen»), and deliberately not «Idioma del juego» (`pack_upgrade_label_source`) — the row
names the dictionary's declared language, not the capture language.

**Register and punctuation.** Informal tú throughout («Comprueba», «Inténtalo», «importes»,
«desactívalo»); neutral international vocabulary, no vosotros and no regionalisms; no
question or exclamation in the delta, so no ¿ / ¡ obligations. «aplicación» matches
`yomitan_outdated_label` rather than switching to «app».

### Verdict

**PASS after fixes.** One ⚠️, one 💬, no ❌, no 🛑. The ⚠️ is the same class as the Korean
one this round: the success and no-update alerts were written independently and collapsed
onto the same wording, which the "now"/"already" distinction exists to prevent.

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

Two applied — one ⚠️, one 💬.

| name | severity | current (was) | applied | note |
|---|---|---|---|---|
| anki_card_too_large_simplify | ⚠️ | «Guardar simplificada» | «Guardar versión simplificada» | The adjective agreed with an elided *tarjeta*, so the button read as a fragment — "Save simplified-[fem]" with nothing feminine in sight. Naming *versión* gives the adjective a noun and matches the French button's shape. It still fits one line on a full-width dialog button. |
| settings_debug_short_text_routing | 💬 | «Enrutamiento sin conexión de textos cortos» | «Enrutamiento sin conexión para textos cortos» | The attachment was already correct — *sin conexión* directly follows *enrutamiento* — but two consecutive *de*-style complements invite a second-pass misread. *para* makes the beneficiary reading the only one available at no cost in length. |

### Clean areas (delta) — checked, no findings

**Inverted punctuation.** The one question in the delta opens with ¿ — «¿Guardar una tarjeta
simplificada con definiciones en texto sin formato?» — consistent with the file's 31 other
¿ occurrences. No exclamations in this delta.

**tú, neutral international.** «Prueba a quitar algunas palabras o a acortar la frase»
matches `anki_send_failed_message`'s «Asegúrate de que… e inténtalo de nuevo». No vosotros,
no regionalisms; *añadir* rather than *agregar*, following the committed
`anki_added_no_audio` «Añadido a Anki».

**Terminology.** tarjeta (card), definiciones, diccionario, «texto sin formato» for plain
text — the last from `yomitan_styling_subtitle`'s «desactívalo para usar siempre texto sin
formato». palabras and frase in the advice match `anki_mode_word` «Palabra» and
`anki_mode_sentence` «Frase». «en el dispositivo» for on-device comes from
`llm_prompt_row_system_subtitle` «tanto en la nube como en el dispositivo».

**Gender agreement around the brand names.** Both AnkiDroid references are objects of
prepositions («para enviarlas a AnkiDroid», «demasiado grande para AnkiDroid») and agree
with *tarjeta*, not with the brand, so nothing depends on the fill's gender.

**Debug rows.** «Forzar la carga de pesos con mmap» matches
`settings_debug_force_single_screen` «Forzar pantalla única» and
`settings_debug_force_crash_title` «Forzar fallo».

### Verdict

**PASS after fixes.** One ⚠️ and one 💬, both applied. simplificad- is one stem across all
four oversize strings.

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

**Siblings, one term swapped.** «Activar o desactivar pinyin en línea» mirrors the
furigana string.

**The ⋯.** «Más acciones» parallels «Toca para ver más opciones».

**Row names.** «Leer en voz alta» and «Editar texto» (the article dropped for a menu
label, as `label_edit` «Editar» does). Neutral vocabulary; no questions or exclamations.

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
| icon_gesture_hold (+ icon_gestures_no_menu_message, which names it) | ⚠️ | Mantener presionado | Mantener | 19 letters in the non-shrinking bold column leave the three action titles about 45 dp on a 360 dp phone, and EN asks for short. Mantener is the hold prompt in Spanish game UIs and sits beside the long-press glyph. |
| settings_overlay_min_text_warning | 💬 | …al jugar a juegos con muchas animaciones | …sobre todo en juegos con muchas animaciones | jugar a juegos is clumsy. |

### Clean areas (delta) — checked, no findings

**Form.** tú; ¿…? on the discard title; straight \" quotes as
`overlay_hide_controls_message`; «Idioma del juego: %1$s» sidesteps the article and the
capitalized language name; lowercase after a colon.

**Terms.** Reused: menú rápido, Cambiar el idioma del juego, Capturar pantalla, Iniciar o
detener la traducción automática, No se pudo traducir, clave de API no válida, cuota …
agotada, EXPERIMENTAL., Descartar, superposición, ajustes.

### Verdict (round 1)

1 ⚠️ + 1 💬, to apply.

### Round 2 (2026-09-29), after applying round 1

Round-1 fixes present: «Mantener» as the gesture, and the alert now says «al gesto Mantener o Tocar», so the two still match; the warning ends «…sobre todo en juegos con muchas animaciones». Mechanical layer re-run after the fixes: 0 problems; analyzer `missing=0 orphan=0 modified=0`; `:app:processDebugResources` BUILD SUCCESSFUL. Every screen of the delta was re-read in full, not only the changed keys.

No new findings.

**Verdict (round 2):** **PASS.**

## Delta review 2026-10-07 (41 keys + 2 orphans: bug-report email, Support rows, kill notice, Fix disappearing icon page)

Mechanical layer verified: `python3 PKT/../tools/mech_check.py PKT/../keys.txt es` reports
`checked 1 locales x 41 keys; problems: 0` (all 41 present; every `<xliff:g>` span and
`%1$s` byte-identical to EN; the email body's four `\n` kept; no unescaped `'`/`"`, no stray
tag, no double space, no leading/trailing space). `python3 scripts/l10n_diff.py --locale
app/src/main/res/values-es/strings.xml` reports `values-es missing=0 orphan=0 modified=0`
("in sync"), so the orphans `settings_debug_export_logs_title` / `_subtitle` are gone (grep: 0
hits) and their neighbour `settings_debug_export_logs_subject` stays. No `<plurals>` in this
delta. **No 🛑 build-breaking issues.**

**Render code read before reviewing.**
- `MainActivity.maybeShowKillNotice`: one body by exit kind, then `append(' ').append(kill_notice_restored)`
  only when a floating icon is really on screen (`hasAnyFloatingIcon`), so «Ya vuelve a estar
  activado.» has to stand after each body; buttons are `addButton` (See options) then `addCancelButton`.
- `settings_row_hub.xml` `hubRowSummary` is `singleLine` + `ellipsize="end"`; the Fix page's
  Report a bug row (`KeepRunningActivity.bindReportBugRow`, `settings_row_link.xml`) shows the
  same two strings with a wrapping subtitle. `lineOf` gives `keep_running_battery_line` to both
  BATTERY and XIAOMI_BATTERY, and `KeepRunningItems.ids` never shows the generic battery card on
  Xiaomi, so the two battery titles never appear together.
- `LogExporter.emailFiles`: with no email app, `email_no_app_fallback` (LENGTH_LONG) and then
  `shareFiles` with the same subject; `BugReport.share` (hold) uses
  `settings_debug_export_logs_subject` and the chooser `share_chooser_share_logs`.

### Findings (delta, round 1)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| settings_support_report_bug_subtitle | ⚠️ | `Envía los registros por correo a soporte. Mantén para compartir.` | `Envía los registros por correo a soporte. Mantén presionado para compartir.` | A bare «Mantén» has no complement. Every hold instruction in the file is «Mantén presionado para…» (status_hold_hint, the four translate_button_subtitle_hold_*, hotkey_show_translations_title, hotkey_show_hint_title), and so is this delta's «mantén presionada la tarjeta»; «Mantener» (icon_gesture_hold) is a label, not a sentence. Costs nothing on the hub row, which shows only the 230 dp first sentence on any phone; on the Fix page it still wraps to 2 lines (measured at 232 and 260 dp). |
| keep_running_tile_line | 💬 | `Con deslizar y tocar una vez, vuelves a activar <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> desde cualquier pantalla.` | `Con solo deslizar y tocar, vuelves a activar <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> desde cualquier pantalla.` | For "it only takes…", «con + infinitivo» needs «solo». Without it the opening reads like a calque of "One swipe and a tap", and «una vez» could apply to either action. |
| keep_running_accessibility_line | 💬 | `Ejecuta <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> con la prioridad de un servicio de accesibilidad, al que las limpiezas de memoria rara vez llegan.` | `Ejecuta <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> con la prioridad de un servicio de accesibilidad, al que rara vez afectan las limpiezas de memoria.` | Both the word order and the verb follow the English ("which memory cleanups rarely reach"). In Spanish the long subject goes after the verb in a relative clause, and «afectar» is the verb a native would use for a cleanup. |
| keep_running_samsung_never_sleeping_title | 💬 | `Añadir a “Aplicaciones sin autosuspensión”` | `Añadir a “Aplicaciones sin autosuspensión” (o “nunca inactivas”)` | This label is official for Latin America (oem-labels es-419). values-es also serves Spain, whose One UI names these lists with «inactivas» (official Spain page: «Apps inactivas», «Aplicaciones siempre inactivas»). Only SECONDARY sources give Spain's never-sleeping list: «Apps/Aplicaciones nunca inactivas» (Xataka Android, One UI 3.0, fetched; Samsung EU community threads, search summary only). The card line already uses Spain's official path. Optional. The title wraps to 2 lines (435 dp at 15 sp medium). |

### Clean areas (delta) — checked, no findings

**Form and placeholders.** tú throughout, with no usted and no vosotros. «¿Qué ha pasado?» has its
opening mark. Accents are right (reprodúcelo, Desactívalo, continúa, tú, más). «si no» (two words)
means "otherwise" where it should, «e informa» comes before the i- sound, and «Se adjuntan» is
plural for the compound subject. The subject keeps the en dash and «v» of crash_email_subject. With
real values: «Informe de error de PlayTranslate – v3.3.0» and «…de otra forma a
support@playtranslate.com.» read correctly. PlayTranslate is a bare direct object (cierre / cerró
/ detiene PlayTranslate), with no article and no personal «a».

**Kill notice, as read.** PlayTranslate is masculine throughout (fue detenido, activado, lo
detuviste), as in notif_title «está activo». "On" is «activado», the file's
capture_lifecycle_state_on. The memory and other bodies say «cerró PlayTranslate, que estaba
activado»; «mientras estaba activado» would have made the phone the subject, so this was a good
choice. I read `kill_notice_restored` after each body, joined by the code's one space:
- memory: it follows «…el icono flotante.»
- other: the masculine singular rules out «Algunos teléfonos», and the echo of «estaba activado» points to PlayTranslate.
- stopped: PlayTranslate is the topic, so «el gestor» two sentences back does not take over.

Every reading lands on PlayTranslate or the icon, and both are true. Perfect tense in the title
and preterite in the bodies read naturally. «detenido / lo detuviste» matches what a user who
force-stopped the app saw (AOSP «Forzar detención»). The buttons are «Ver opciones» and «Ahora
no» (= btn_not_now).

**Support card and Fix page.** The rows read Buscar actualizaciones · Unirse a Discord · Si el
icono desaparece · Informar de un error · Apoyar a PlayTranslate, and every subtitle is a tú
imperative. «Si el icono desaparece» is the only title that is not an infinitive, and I passed it:
- It leads with the symptom, as the English asks, and reads as a help-topic link.
- It sits well above «Evita que tu teléfono cierre PlayTranslate».
- It is byte-identical to keep_running_title and measures 220 of 272 dp. Infinitive versions («Evitar que el icono desaparezca», «Arreglar el icono que desaparece») measure 310-321 dp and would be cut off in the toolbar.

Widths: that subtitle is 237 dp against 249, and the bug subtitle's first sentence is 230 dp
against 249. On the page, the intro comes first, then the cards: infinitive titles (Configurar,
Usar, Añadir, Permitir, Bloquear, Gestionar, Desactivar) over tú lines. The stuck variant's line
names «el servicio», so «Desactívalo» still agrees under «Hay que reiniciar la accesibilidad».
The empty label's «informa de un error» matches the «Informar de un error» row under it.

**Email flow.** «Enviar informe de fallos» (crash) and «Enviar informe de error» (bug) keep the
two reports apart. Each matches its own family: crash_dialog_message and toast_no_crash_report for
the crash, the row title for the bug. The body follows crash_email_body. The toast wraps to 2
lines at both 296 and 320 dp, with the address whole on line 2, and «Compartir registros» opens
after it. «registros» is used everywhere.

**Same words.** One battery line serves both battery cards, and «Si no lo haces» fits both titles.
The oppo and vivo lines are byte-identical. These are reused from their precedents: «icono
flotante», «Añadir mosaico a Ajustes rápidos», «ajustes de accesibilidad», «inicio automático»,
«ahorro de batería», “Sin restricciones” and «no lo reiniciará por sí solo».

**Platform labels.**
- AOSP: «Sin restricciones», «Batería», and «uso de batería» (AOSP has «Gestionar el uso de batería» and «Uso de batería de las aplicaciones»).
- Huawei, official for Spain: «Inicio de aplicaciones», «Inicio automático», «Inicio secundario», «Ejecutar en segundo plano». «Más ajustes de batería» was confirmed this run on Huawei Spain's es-es00428704 page, which also uses «Tareas recientes» and «Bloquear» for the Recents lock; that supports the Xiaomi card's words.
- «Gestionar manualmente» is unverified; it is the counterpart of the official «Gestionar automáticamente».
- Close-after-lock is known issue 1. The Spain page names no such option either.
- OPPO: both labels (Huawei-authored, es-us) appear in its title.
- vivo: the labels are UNVERIFIED; «consumo de energía en segundo plano» is a plausible fragment.
- Xiaomi: the labels are secondary (AdGuard ES) and match the reviewed a11y_stuck_message_xiaomi.
- Samsung: the path is Spain's official one.

Web use: 7 of the 8 allowed calls (2 searches; Xataka and Huawei Spain fetched; the
samsung.com/es optimization page returned 404 and two Spanish forum threads returned 403).

**Quotes.** The delta puts “ ” around OEM and Android option and list labels, which follows the
closest precedent: a11y_stuck_message_xiaomi (“Sin restricciones”) and
onboarding_a11y_enable_title. Straight \" stays with the app's own names
(icon_gestures_no_menu_message, overlay_hide_controls_message). Screen names and → paths stay
unquoted, as in overlay_icon_a11y_required_message. This is consistent, so I left it as is.

**Vocabulary.** «teléfono» avoids both móvil and celular, and app/aplicación follows the file.
«gestor», «Añadir» and «Ajustes» follow the file's es-ES base from Google. «¿Qué ha pasado? … qué
salió mal» mixes perfect and preterite, which reads naturally in both regions, so I left it as is.

### Verdict (round 1)

1 ⚠️ + 3 💬. To apply: settings_support_report_bug_subtitle (⚠️), keep_running_tile_line,
keep_running_accessibility_line. keep_running_samsung_never_sleeping_title is the developer's call,
because the evidence for Spain's label is secondary.

## Follow-up review 2026-10-07, round 1 (15 keys after the Fix disappearing icon rewrite, plus the final review of the first pass's 41 keys)

Mechanical layer: `python3 TOOLS/mech_check.py F2/keys2.txt es` reports `checked 1 locales x
15 keys; problems: 0`, and `python3 TOOLS/mech_check.py …/scratchpad/keys.txt es` reports
`checked 1 locales x 39 keys; problems: 0` (the first pass's 41 less the two close-after-lock keys
English removed): every key present, every `<xliff:g>` span (both `app_name` and `app_name2` in
the three two-span lines) and placeholder byte-identical to English, the `\n` counts kept, no
unescaped `'`/`"`, no stray tag, no double space, no leading or trailing space.
`python3 scripts/l10n_diff.py --locale app/src/main/res/values-es/strings.xml` reports
`values-es missing=0 orphan=0 modified=0` ("in sync"), so `restricted_settings_title` /
`_message` and the two `keep_running_huawei_close_after_lock_*` keys are gone. No `<plurals>` in
scope. **No 🛑 build-breaking issues.**

**Render code read before reviewing.**
- `AccessibilityHelp.withRestrictedSettingsStep` returns `message + "\n\n" + addendum`, on API 33+
  only. Its callers are `MainActivity.showAccessibilityDialog` and
  `SettingsRenderer.showOverlayIconA11yAlert` (system AlertDialogs, both bodies ending «→ Activar.»),
  `AccessibilityAlert` (the three `a11y_required_*` in the 280 dp OverlayAlert, where the message is
  13 sp, centered, inside a ScrollView), and `KeepRunningActivity.lineOf` for the accessibility card
  unless the service is stuck. `showA11yStuckAlert` takes no addendum. It appends
  `a11y_stuck_message_xiaomi` after `\n\n` when `Build.MANUFACTURER` is Xiaomi.
- `KeepRunningActivity.openFirst`: when no candidate intent starts, the app shows
  `keep_running_screen_unavailable` (LENGTH_LONG), then App info. The battery card fires
  `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, which shows AOSP's «¿Permitir que la aplicación se
  ejecute siempre en segundo plano?». The Xiaomi battery card targets powerkeeper's per-app page.
  The lock card and the tile card never toast.
- `KeepRunningItems.ids`: Xiaomi shows autostart, Xiaomi battery and lock, and never the generic
  battery card. Every other ROM shows its one card, then battery (until exempt), accessibility (API
  30+) and the tile (API 33+). Titles (15 sp medium) and lines (13 sp) wrap freely.

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|

None.

### Clean areas — checked, no findings

**The addendum after each of the five messages.** «A partir de Android 13» means "13 and later".
«Información de la app» and «Permitir ajustes restringidos» are AOSP's `application_info_label` and
`app_restricted_settings_lockscreen_title`, checked against the android16-qpr2 es Settings strings
on disk. The «Ajuste restringido» dialog goes unnamed, as in English. Two of the five messages,
`accessibility_dialog_message` and `overlay_icon_a11y_required_message`, end «→ PlayTranslate →
Activar.», so «el interruptor» is the switch that step turns on. After the three `a11y_required_*`
bodies and the card line, it reads as its own closing paragraph, with the same unanchored "the
switch" as the English. It is one sentence in tú, and «selecciona» is the verb the deleted
`restricted_settings_message` used. Labels take “ ”, as in `onboarding_a11y_enable_title` and
`a11y_stuck_message_xiaomi`, and paths stay unquoted. «la página “Información de la app” de
PlayTranslate» needs its quotes, or the label would run into «de PlayTranslate».

**Stuck alert.** Against HEAD, `a11y_stuck_message` lost only the cause sentence. The Xiaomi
paragraph makes exactly the English's three moves: activa → permite, el ahorro de batería → el uso
de batería, seguirá → podría seguir. It now uses the words of the two Xiaomi card titles («Permitir el
inicio automático», «Configurar el uso de batería como “Sin restricciones”»). Title, body, Xiaomi
paragraph and «Abrir ajustes de accesibilidad» read as one alert.

**Cards, title + line.**
- Battery: the title is AOSP's `high_power_prompt_title` with the app name and without ¿?, so the
  dialog the card opens repeats the card's words. Like the English, it names neither «Sin
  restricciones» nor «No optimizada». The line's «por sí solo» agrees with masculine PlayTranslate,
  as «no lo reiniciará por sí solo» does.
- Tile: «Vuelve a activar PlayTranslate…» is third person with the tile as its subject, the form of
  `quick_tile_add_row_subtitle` («Activa o desactiva…») and the accessibility line («Ejecuta…»).
- Verbs pair up between titles and lines: Permitir / permítelo / permítele, Añadir / añade,
  Gestionar manualmente / desactiva “Gestionar automáticamente”. «Si no lo permites» follows Xiaomi's
  one action, and «Si no lo haces» the two actions of OPPO and vivo.
- Hedges: «podría» stands wherever the English says "may" (Xiaomi, OPPO, vivo, the stuck paragraph).
  Nothing is hedged that the English states flatly (the battery line, Samsung's description).
- Search words are in “ ”: lowercase where the English gives a search word (autostart,
  auto-launch), capitalized where it gives a label (vivo's Autostart, Huawei's App launch).

**Changed keys, minimal edits.** In `keep_running_xiaomi_battery_title`, only the entry changed
(«el ahorro de batería» → «el uso de batería»). The lock line's first sentence and the three Huawei
switch labels are byte-identical to the reviewed versions.

**Two-span lines.** All three keep both spans. The second mention opens a new sentence («Si no lo
permites, Xiaomi podría impedir que PlayTranslate…», «Si no lo haces, el teléfono podría detener
PlayTranslate…»), so the repetition reads naturally.

**Toast, then App info.** The toast fits in 2 lines at both widths, where the English needs 3 at
296 dp:
- 296 dp: «Esa pantalla no está disponible en este | teléfono. Busca la opción en Ajustes.»
- 320 dp: the line breaks after «teléfono.»

«Esa» points at the screen the card failed to open. «la opción» is the setting the card title
names, and AOSP calls this kind of setting «esta opción» too (`high_power_prompt_body`). "Instead"
and "your phone's" drop without loss, because App info opens next, inside Ajustes.

**Labels (web: 4 of 6 calls).**
- Huawei: all five labels are official for Spain (earlier section).
- Xiaomi: AdGuard ES (fetched) gives these labels:
  - «Inicio automático en segundo plano» on HyperOS (Configuración → Aplicaciones → Permisos)
  - «Inicio automático» on the app page
  - «Ahorro de batería» → «Sin restricciones»
  - «Tareas recientes» and the «candado»

  A Xataka search result gives «Autoinicio en segundo plano» instead. The two sources disagree on
  HyperOS, and the line's two search words match both. «Batería» and «Energía» stay unverified: one
  search found only DriveQuant's English "Battery" / "Power".
- OPPO: AdGuard ES's ColorOS section has «Aplicaciones → Inicio automático» and «Permitir actividad
  en segundo plano». Both are secondary, and both match the line.
- vivo: Huawei's es-us15977905 (fetched, Huawei-authored) says «busca la opción Inicio automático».
  «alto consumo de energía» is unverified and, as in English, unquoted.
- Samsung:
  - «Límites de uso en segundo plano» is official in both regions.
  - «Aplicaciones sin autosuspensión» is official for Latin America.
  - For Spain's «nunca inactivas», Samsung's EU community threads in Spanish (search result) name
    «Aplicaciones nunca inactivas» under Mantenimiento del dispositivo → Batería → Límites de uso
    en segundo plano. That makes two secondary sources, still none official.
  - AdGuard ES's «Nunca autodormir apps» translates AdGuard's own English; it is not a label.

**The first pass's keys, final.** The round-1 fixes landed verbatim:
- `settings_support_report_bug_subtitle`: «Mantén presionado para compartir»
- `keep_running_accessibility_line`: «al que rara vez afectan las limpiezas de memoria»
- `keep_running_samsung_never_sleeping_title`: with «(o “nunca inactivas”)»
- the tile fix «Con solo deslizar y tocar…» (in the PKT1 packet), since superseded by the rewrite

Kill notice: «Ya vuelve a estar activado.» after each of the three bodies lands on PlayTranslate or
the icon. Widths, re-measured:
- the Support subtitles: 237 dp, and 230 dp for the bug subtitle's first sentence, against 249
- the toolbar title: 220 dp against 272
- the email toast: 2 lines at 296 and 320 dp, with the address whole on line 2

All 39 keys were re-read alongside the follow-up keys. The page reads in one voice: infinitive
titles over tú lines, with «ajustes», «teléfono», «registros» and «icono flotante» throughout. The
diff against HEAD touches only the in-scope keys, the two banners and four deletions
(`restricted_settings_*` and the first pass's two orphans).

**Spain and Latin America.** The Android labels follow es-ES AOSP («Ajustes», «Información de la
app», «Permitir ajustes restringidos»), like every Settings path already in the file. A phone set to
Latin-American Spanish shows its own strings; that is a file-wide choice outside this delta. The
vocabulary is neutral: teléfono, app/aplicación, «Mantén presionado(a)», icono.

### Verdict (round 1)

0 🛑, 0 ❌, 0 ⚠️, 0 💬. **PASS.** Nothing to apply. The unverified labels are Xiaomi's «Batería» and
«Energía», vivo's battery wording and Spain's «nunca inactivas»; all are known issues or
developer's-call items already recorded.

### Follow-up round 2 (2026-10-07), final review after applying round 1

Mechanical layer re-run: `python3 TOOLS/mech_check.py F2/keys2.txt es` reports `checked 1 locales
x 15 keys; problems: 0` (every key present; every `<xliff:g>` span, both `app_name` and
`app_name2` in the three two-span lines, byte-identical to English; the stuck message's two `\n`
kept; no unescaped `'`/`"`, no stray tag, no double space, no leading or trailing space). The
same check reports `checked 1 locales x 39 keys; problems: 0` over the first pass's remaining keys
(`…/scratchpad/keys.txt`) and `checked 1 locales x 3 keys; problems: 0` over
`F2/keys-extra-f2.txt`. `python3 scripts/l10n_diff.py --locale
app/src/main/res/values-es/strings.xml` reports `values-es missing=0 orphan=0 modified=0` ("in
sync"). The file parses as XML (1047 names, no duplicate), and `restricted_settings_*`, the two
`keep_running_huawei_close_after_lock_*` keys and the first pass's two orphans have 0 hits. No
`<plurals>` in scope.
**No 🛑 build-breaking issues.**

**Round-1 fixes:** none to apply. Round 1 (the 15 keys plus the final read of the first pass's
39) reported no findings, and the file still holds what it passed: all 15 values equal the
translator's source (`F2/frag/es.src`), the regenerated packet and the values round 1 quoted.
The first pass's fixes that round 1 confirmed are still in place:
- `settings_support_report_bug_subtitle`: «… Mantén presionado para compartir.»
- `keep_running_accessibility_line`: «… al que rara vez afectan las limpiezas de memoria.»
- `keep_running_samsung_never_sleeping_title`: «… (o “nunca inactivas”)»
- The tile fix «Con solo deslizar y tocar…» was superseded by the rewrite.

#### Findings (round 2)

No new findings.

**Fresh read: checked, no finding.**
- **The addendum after its six hosts**, each composed as `message + "\n\n" + addendum`: the two
  system dialogs ending «→ PlayTranslate → Activar.», the three `a11y_required_*` in the
  OverlayAlert card, and the accessibility card line. It reads as its own closing paragraph every
  time: one sentence in tú, with its four steps in English's order (tócalo, abre, toca,
  selecciona). «Información de la app» and «Permitir ajustes restringidos» match the
  android16-qpr2 es Settings file on disk, and the «Ajuste restringido» dialog goes unnamed, as in
  English. The unanchored «el interruptor» after the three in-app alerts is the English's own gap.
- **Stuck alert.** The body is HEAD minus exactly the cause sentence. The Xiaomi paragraph repeats
  the two Xiaomi card titles («permite … el inicio automático», «configura el uso de batería como
  “Sin restricciones”»), and «podría» carries the English "may".
- **Cards, title + line, per ROM, then the shared cards.** Infinitive titles sit over tú lines;
  the two lines that describe (battery, tile) are third person, like
  `quick_tile_add_row_subtitle`. PlayTranslate stays masculine («por sí solo») and takes no
  article and no personal «a». Every hedge sits where English hedges, and «mantén presionada la
  tarjeta» agrees with «tarjeta».
- **Labels and search words.**
  - The battery title is AOSP's `high_power_prompt_title` with the app name and without ¿?.
  - Huawei's five labels are official for Spain, and the Mexico page prints the same three
    switches.
  - The Samsung line names Latin America's official «Aplicaciones sin autosuspensión» and
    Spain's secondary «nunca inactivas», under «Límites de uso en segundo plano», which is
    official in both regions.
  - «autoinicio» and «inicio automático» cover both Xiaomi sources. «inicio automático» is also
    OPPO's and vivo's search word (secondary: Huawei-authored pages and AdGuard ES).
  - No string asks a question or exclaims, so none needs ¿ or ¡.
- **Toast.** Re-measured with the wrap tool (14 sp Roboto): 475 dp in all, so 2 lines at 296 dp
  («Esa pantalla no está disponible en este | teléfono. Busca la opción en Ajustes.», 242 and
  230 dp) and at 320 dp (break after «teléfono.»).
- **Typography, by script over the 15 values:** “ ” only, balanced and alternating; no straight
  quote, NBSP or space before punctuation. Accents read correct.
- **Web: 3 of 4 calls.**
  - A search for Xiaomi's Spanish per-app «Energía» found only DriveQuant's English "Power".
  - A fetched mundoxiaomi.com HyperOS guide (2026-03-11) confirms «Ajustes» as Xiaomi's Spanish
    Settings name but names no battery entry.
  - A search for vivo's Spanish battery label found only English sources.

  Xiaomi «Batería» / «Energía» and vivo's «alto consumo de energía en segundo plano» stay
  unverified (known issue 2).

#### Verdict (round 2)

**PASS** (0 🛑, 0 ❌, 0 ⚠️, 0 💬). Round 1 had no findings, so nothing was applied, and the file
still holds what round 1 passed; the first pass's fixes are intact. Two items carry over, neither
blocking:
1. The unverified labels: Xiaomi «Batería» / «Energía» and vivo's battery wording (known issue 2).
2. Spain's «nunca inactivas» for Samsung, which rests on secondary sources only (developer's call,
   recorded in the first pass).

## Delta review 2026-10-14 (Bilibili Index-Translate: 3 keys)

Mechanical layer: `python3 scripts/l10n_diff.py --locale app/src/main/res/values-es/strings.xml` reports `missing=0 orphan=0 modified=0`, "in sync". The three keys are present once each, beside the same neighbours as in English, and the file parses as XML. This delta has no `<xliff:g>`, placeholder, plural, markup, apostrophe, ASCII quote or dash. "Bilibili" stays in Latin script, twice in the note. **No 🛑 build-breaking issues.**

Render code read before reviewing: the note is `tvProviderNote` (RowSubtitle, wraps, no `maxLines`), shown in place of the API-key section under the untranslated title "Bilibili Index-Translate". The picker line is a 13 sp wrapping TextView, used when the account takes no key. The keyless body appears under `tr_service_remove_title_fmt` for Lingva and Bilibili Index-Translate.

| key | severity | current | suggested | note |
|---|---|---|---|---|
| llm_model_picker_fetch_failed_keyless | 💬 | `No se pudo obtener la lista de modelos. Vuelve a intentarlo más tarde o escribe un ID de modelo en Personalizado….` | `No se pudo obtener la lista de modelos. Inténtalo de nuevo más tarde o escribe un ID de modelo en Personalizado….` | «Inténtalo de nuevo» is the file's "try again" in 14 strings (`hidden_word_save_failed`, `anki_models_unavailable`, `settings_ocr_download_failed`, `yomitan_update_busy_message`, …), and «Vuelve a intentarlo» appears only here. Both are idiomatic, but the file should use one phrase. |

Clean areas: The note keeps all three English facts: free and keyless; run by Bilibili, with no published limits; the captured text goes to Bilibili. «Gratis, sin clave de API.» is the natural standalone label, and the README bullet uses the same «gratis, sin clave de API». In «Lo gestiona Bilibili, que no publica límites de uso para este servicio», «Lo» resolves through «este servicio» in the same sentence and through the page title above it. «límites de uso» is in line with «límite diario» (`translation_error_daily_quota`) and the Samsung «Límites de uso en segundo plano». «El texto capturado» is the captured-text term of `tr_service_order_footer`, and «clave de API» is `llm_backend_api_key_label`. The picker line keeps the sibling's first sentence and its «o escribe un ID de modelo en Personalizado….» byte for byte. «Personalizado…» matches `llm_backend_model_custom_entry` and is unquoted, as in the sibling. tú throughout. Read as one screen, the delete alert is «¿Quitar Lingva?», then «Esto quita el servicio de la lista.», then the button «Quitar». The body is the sibling without its key clause, and it keeps quitar (remove) apart from eliminar (delete).

### Disposition (2026-10-14)

Applied the 1 💬 («Inténtalo de nuevo», the file's wording in 14 other strings).

## Delta review 2026-10-27 (PlayTranslate Cloud: 24 keys; plus the owed review of 15 keys localized outside the sync)

Mechanical layer: `python3 SP/mechcheck.py <the 39 keys>` reports `39 keys x 13 locales: 0 problems`, with no line for es (all 39 present; every `<xliff:g>` span, placeholder, markup count and escape as in English; no raw `'` or `"`; no edge or double space; the file parses as XML); `python3 scripts/l10n_diff.py --locale app/src/main/res/values-es/strings.xml` reports `values-es missing=0 orphan=0 modified=0`, "in sync". `git diff` of the locale file touches exactly the 24 Part A keys. No `<plurals>` in scope. **No 🛑 build-breaking issues.**

**Render code read before reviewing.** Error pill: `TranslationErrorPills` (14 sp, `maxLines=2`, ellipsized); `NOT_RUNNING` comes only from PlayTranslate Cloud (`PtCloudErrors`), so `%1$s` is always "PlayTranslate Cloud". Cloud page (`activity_pt_cloud_settings.xml`, `settings_row_switch.xml`): titles 15 sp and subtitles 13 sp wrap freely; the key hint is a `singleLine` 13 sp monospace EditText (about 278 dp of room on a 360 dp phone); the status row is title (weight 1) plus a wrap-content value. Hub cell (`settings_row_hub.xml`): summary `singleLine` + `ellipsize="end"`, 216 dp on a 360 dp phone. Capture & overlay: the cloud card sits under the OCR header, above the engine card. Services row: `tvRowSubtitle2`, no `maxLines`. Quick menu: the two strings are the strip's `contentDescription` only. Toast: `LENGTH_LONG`, two lines at 296 dp. Thinking row: `buildPillToggle` (13 sp autosizing down to 10 sp, then ellipsized; 8 dp pill padding at four segments). Crop pill: `RegionEditorControls.pill` (14 sp, `singleLine`, ellipsized, 16 dp padding) with 16 dp margins in the workspace card, which is inset 12 dp from each screen edge; the crop page hides the workspace header, so `anki_screenshot_crop` is read only by TalkBack there and on the crop button. Group headers: `addGroupHeader` uppercases with `Locale.ROOT`, which is correct for every Spanish letter. Load more: `maxLines=1`, ellipsized.

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| pt_cloud_translate_row_subtitle_no_key | ⚠️ | Los mejores modelos de traducción de pago, incluidos | Los mejores modelos de traducción de pago, ya incluidos | In Spanish, «…, incluidos» after a noun phrase is how "including …" opens («todos los modelos, incluidos los de pago»), so the line reads as if something were missing. «ya incluidos» says "bundled in", like pt-rBR's «já incluídos». The services row's status line wraps (`tvRowSubtitle2`, no `maxLines`), so the extra word costs nothing. |
| llm_backend_reasoning_off | ⚠️ | Desactivado | Ninguno | With four segments on a 360 dp phone, each label gets about 56 dp (296 dp row, minus 6 dp of track padding, divided by 4, minus 2 × 8 dp of pill padding). Labels autosize from 13 sp down to 10 sp and are then ellipsized. At the 10 sp floor «Desactivado» measures 55.0 dp regular and 58.9 dp bold (Arial). So it always shrinks to 10 sp beside 13 sp «Bajo · Medio · Alto», and once selected (bold) it sits at the ellipsis point. The comment's comfortable limit is about 8 letters, and this is 11. «Ninguno» fits at 13 sp (52.7 dp bold), agrees with «nivel», is the file's "None" (`settings_digest_none`), and names what the segment sends: the API value `none` (`Reasoning.apiName`). Off + Low + Medium + High does occur (`GROQ_QWEN_LEVELS`; and per the English comment, some OpenRouter models). |
| anki_screenshot_crop_instruction | ⚠️ | Arrastra los bordes para recortar la captura de pantalla | Arrastra los bordes para recortar la captura | The pill is one ellipsized line inside the workspace card. On a 360 dp portrait phone that leaves about 270 dp (360, minus 24 for the card inset, 32 for the pill margins and 32 for its padding). The current text measures 340 dp, so «de pantalla» turns into «…» on any phone narrower than about 420 dp held in portrait (a portrait game). The suggestion measures 268 dp in Arial (Roboto runs a few percent narrower), keeps the shape of `region_overlay_drag_instruction` («Arrastra los bordes para …»), and on this page «la captura» can only be the screenshot. For more margin: «Arrastra los bordes para recortar» (202 dp). It fits in landscape either way. |

**Outside the delta (code, not a string, so it has no table row).** Under the status row, the cloud page shows `cooldownLine`. For PlayTranslate Cloud that line's description is an English constant in `PtCloudErrors`: "Not running", and also "Rate limited", "Server error", "Bad key" and "No membership". So with the server stopped, the page can show «Servicio … Detenido» above "Not running · Reintentar a las 15:42". Every service's cooldown line works this way ("Connection failed" and "Rate limited" in the store backends). The fix belongs in code (a string resource per cause), not in `values-es`. Read in code, not seen on a device.

### Clean areas (checked, no findings)

**Form.** tú throughout (tu dispositivo, Pega, te dieron, busca, Arrastra), with no usted and no vosotros. None of the 39 strings asks a question or exclaims, so none needs ¿ or ¡. «Solo» has no accent; the file never writes «sólo». No em dash, no straight quote, no apostrophe.

**Error pill.** «PlayTranslate Cloud: detenido» has the family's lowercase "service: status" shape (… no responde, … no se puede conectar, … respuesta inesperada). «detenido» is a masculine participle agreeing with the service, like the family's «alcanzado» and «rechazada». It matches the status row's «Detenido». At 174 dp it is one line of the two-line pill.

**Cloud page, read as one screen.** The switches «Reconocimiento de texto» and «Traducción de texto» are two parallel nouns over tú subtitles, so they read as a pair. «Reconocimiento de texto» is the file's OCR term (`settings_header_ocr` «Reconocimiento de texto (OCR)», `slow_ocr_prompt_title`), so the plain-words "Read the screen" lands on the word the Capture page uses.

The two subtitles:
- «OCR más potente en una GPU del servidor. Toda la potencia de tu dispositivo queda para el juego.» keeps both English facts. The potente/potencia echo mirrors English's stronger/power, and «una GPU» is correctly feminine.
- «Incluye modelos de traducción de pago y elige el mejor para cada tarea.»: «de pago» is the neutral form (not «pagos»), and «el mejor» agrees with «modelo».

The key:
- «Clave de cliente» follows «Clave de API» (`llm_backend_api_key_label`) and the services row's «Clave ••••…» (`tr_service_key_tail_fmt`).
- «Pega» is the verb of `hint_deepl_key` and AOSP's paste.
- The hint is 27 characters, about 211 dp in the 13 sp monospace field (0.6 em a glyph) against about 278 dp.

The status row:
- «Servicio» takes seven values: «En ejecución», «Iniciando», «Detenido», «No se puede conectar», «Respuesta inesperada (500)», «Comprobando», «Sin comprobar».
- «en ejecución» and «Comprobando» are AOSP es's own words (`heavy_weight_notification`, `lockscreen_glogin_checking_password`), and «Iniciando» repeats `settings_ocr_downloading_msg`. «En ejecución» / «Detenido» is also the pair Windows' Spanish service status shows (from memory).
- The three pairs the brief names match their pill twins word for word, capitalized as standalone values: `translation_error_unreachable`, `translation_error_bad_response` and `translation_error_not_running`.
- The widest value (164 dp) fits on one line beside «Servicio».

**Settings hub.** Measured at 13 sp against the 216 dp a summary gets on a 360 dp phone: «OCR y traducción en el servidor» 184 dp, «Solo OCR en el servidor» 140, «Solo traducción» 90, «Desactivado» 72. All four are one line. «en el servidor» is what the English comment says "Server-grade" means. «Desactivado» is the file's Off (`capture_lifecycle_state_off`, `settings_cell_history_summary_off`), and it is masculine to match the service. The four are noun phrases, like the cell's neighbours («Ninguno», «Sin atajos configurados»).

**Capture & overlay.** «OCR en el servidor, sin carga para el dispositivo» has the engine notes' "what, then what it costs" comma shape («Ágil, incluso en pantallas con mucho texto», «Detecta texto pequeño, más lento»). «carga» is meant as workload, as in «carga de trabajo». After «sin … para el dispositivo» it does not read as battery charge, though the shorter verb form («sin cargar el dispositivo») would, so I passed this wording. pt-rBR gets a 💬 here for its Brazilian idiom «pesar no»; Spanish has no equally short idiom.

**Quick menu.** «disponible» and «no disponible» match `backend_status_unavailable_default` «No disponible». They are lowercase after the colon, as in the pill family.

**Toast.** «No se pudo abrir esa pantalla. En su lugar, busca la opción en Ajustes.» says what the new English says: the app could not open the screen, so search Settings.
- «No se pudo abrir» is the file's pattern (`image_import_decode_failed`, `update_error_install_launch`).
- «busca … en Ajustes» uses the cards' own frame («En Ajustes, busca …»).
- «En su lugar» is a standard Spanish "instead", already in the file (`llm_backend_key_needs_workspace_scope`).
- "your phone's" drops, as the reviewed version did: App info opens next, inside Ajustes.
- It measures 2 lines at 296 dp (269 + 170 dp) and at 320 dp.

**Part B.**
- **Group headers.** «Conjugación», «Declinación» and «Formas» are the standard grammar terms, one noun each. `Locale.ROOT` uppercases them correctly (CONJUGACIÓN, DECLINACIÓN) beside DEFINICIONES.
- **Crop button and page title.** «Recortar captura de pantalla» pairs with the ✕'s «Quitar captura de pantalla» and uses the file's screenshot term (`anki_group_screenshot`). «Recortar» also stays clear of AOSP es's «Cortar» (cut).
- **Thinking titles.** «Modo de razonamiento» and «Nivel de razonamiento» use one word for "thinking", as both comments require. It is the same root as the subtitles' «razona … razonamiento», so no title and subtitle use two words for one idea.
- **Thinking subtitles.** «se factura como tokens de salida» uses the providers' Spanish term and the file's «facturación». In «Cuánto razona … Cuanto más alto, más lento», the accent keeps the two words apart. The comma before «y» is right, since a new subject follows.
- **Levels.** «Mínimo · Bajo · Medio · Alto» agree with «nivel» and fit at 13 sp (Mínimo is 45.5 dp bold, against about 56).
- **Load more.** «Cargar más (2)» is 87 dp in the one-line 13 sp row, beside «Otra coincidencia» and «Buscando…». The count in parentheses needs no plural.

### Spanish appendix: agreement around implied nouns, placeholders, neutral vocabulary

- **Agreement with an implied noun.**
  - The service: «Desactivado» (hub), «detenido» / «Detenido» (the row title is «Servicio»).
  - The model: «Más lento», «el mejor».
  - The level: «Mínimo», «Bajo», «Medio», «Alto», and the suggested «Ninguno».
  - The models: «incluidos».

  No feminine noun is implied anywhere. «la GPU» takes «una». «OCR» stays masculine and goes without an article in every string.
- **Placeholders, read with real values.**
  - Both `service` spans fill with "PlayTranslate Cloud" (`pt_cloud_display_name`). A participle or adjective after the colon needs no article.
  - `http_code` sits in parentheses after a noun («Respuesta inesperada (500)»).
  - `count` sits in parentheses, so «Cargar más (1)» needs no singular form.
- **Neutral vocabulary.** dispositivo (the file's device word), Ajustes (es-ES AOSP and the file's recorded choice), pantalla, captura de pantalla, clave, pegar, de pago, tarea, tokens de salida. There is no móvil or celular, no ordenador or computadora, and no regional verb. «te dieron» (preterite) reads naturally in Spain and Latin America alike, where «te han dado» would lean peninsular.

### Disposition (2026-10-27)

All three findings applied: `pt_cloud_translate_row_subtitle_no_key` «…, ya incluidos», `llm_backend_reasoning_off` «Ninguno» (measured: «Desactivado» still overflows its 56 dp segment at the 10 sp floor when selected), and `anki_screenshot_crop_instruction` «Arrastra los bordes para recortar la captura». The cooldown line's English description is a code finding, verified in code; reported, not fixed.

### Round 2 (2026-10-27), final review after applying round 1

Mechanical layer: `python3 SP/mechcheck.py <the 39 keys>` reports `39 keys x 13 locales: 0 problems`, with no line for es (all 39 present; every `<xliff:g>` span, placeholder, markup count and escape as in English; no raw `'` or `"`; no edge or double space; the file parses as XML); `python3 scripts/l10n_diff.py --locale app/src/main/res/values-es/strings.xml` reports `values-es missing=0 orphan=0 modified=0`, "in sync". `git diff` of the locale file touches 26 names: the 24 Part A keys and the two Part B keys round 1 changed (`anki_screenshot_crop_instruction`, `llm_backend_reasoning_off`). No `<plurals>` in scope. **No 🛑 build-breaking issues.**

Round-1 changes checked. Nothing moved beyond the Disposition: the file's hash equals the post-fix record (`SP/locale-hashes-after-fixes.txt`), and the 24 Part A values equal the translator's drafts (`SP/drafts.py`) except the one fixed key. Widths below are Roboto, the font Android draws, extracted from Robolectric's runtime jar.
- `pt_cloud_translate_row_subtitle_no_key` «Los mejores modelos de traducción de pago, ya incluidos»: confirmed. «ya incluidos» reads as "bundled in", no longer as the opening of an "including" list. It is the services row's status line (`tvRowSubtitle2`, wraps), where the other rows read «Requiere cuenta», and «de pago» and «incluidos» agree with «modelos».
- `llm_backend_reasoning_off` «Ninguno»: confirmed. It agrees with «Nivel de razonamiento», is the file's None (`settings_digest_none`), and never shares a row with «Mínimo» (`Reasoning.reported` drops Minimal beside Off). At 13 sp it measures 49.0 dp, and 49.5 dp in Roboto Black, the face a selected segment gets (sans-serif-medium plus BOLD asks for weight 800, which fonts.xml serves from Black). A segment has about 56.5 dp on a 360 dp phone, so «Ninguno» stays at 13 sp beside «Bajo · Medio · Alto». For the record: in Roboto, «Desactivado» would have fit at the 10 sp floor (55.4 dp in Black), so the Disposition's "still overflows" is the Arial figure. The fix stands on the 13 sp size and the comment's 8-character limit.
- `anki_screenshot_crop_instruction` «Arrastra los bordes para recortar la captura»: applied as the Disposition says. Meaning, tú and the «Arrastra los bordes para …» shape of `region_overlay_drag_instruction` are right. Its width is the 💬 below.

#### Findings (round 2)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| anki_screenshot_crop_instruction | 💬 | Arrastra los bordes para recortar la captura | Arrastra los bordes para recortar | Fits, with almost no room to spare. Round 1 measured 268 dp in Arial and expected Roboto to run narrower, but Roboto 14 sp also gives 267.5 dp. The pill is one ellipsized line (`RegionEditorControls.pill`). In the floating workspace on a 360 dp portrait phone it has 272 dp: the card is inset 12 dp a side, the pill has 16 dp margins and 16 dp padding, and `FrostedCard` adds none. So at the default text size it fits by 4.5 dp, and at any larger setting (from 1.02×; Pixel's first step up is 1.15×, from memory) it ends «…la cap…». English holds to 1.27×. The suggestion measures 202 dp and holds to 1.34×. It keeps the shape, and on a page that shows only the screenshot it loses nothing. Optional. |

#### Verdict (round 2)

**PASS** (0 🛑, 0 ❌, 0 ⚠️, 1 💬). The three round-1 fixes landed as the Disposition says and read right on their screens, and no other value moved. A fresh read of all 39 keys found nothing else:
- **Form and agreement.** tú throughout, and no string needs ¿ or ¡. Every word agrees with its implied noun (servicio, nivel, modelo), and «una GPU» is feminine.
- **Terms.** The file's own: Reconocimiento de texto, Clave de cliente after «Clave de API», Pega, Ajustes, captura de pantalla, and Recortar beside AOSP es «Cortar» (cut). «en ejecución», «Comprobando» and «No disponible» are AOSP es wording, and the three status values match their pill twins.
- **Widths, in Roboto.** Everything fits: hub summaries (180 dp at most, of 216), status values, the key hint (DroidSansMono, 211 of about 280 dp), the level segments, Load more, and the toast (2 lines through 1.3× text size).

Left open: the optional 💬, and the code finding round 1 recorded (the cloud page's cooldown line takes an English description from `PtCloudErrors`), which no string can fix.

## Delta review 2026-11-16 (Ask and word explain, voice service, imported recordings, PlayTranslate Cloud account, Anki notes, Japanese part-of-speech labels: 206 new keys and 7 changed)

Mechanical layer: `mech_check.py --locale es --aapt2` -> `es: 213 keys checked, 0 errors, 1 warnings, aapt2 ok` (the warning: `pos_prenominal` identical to English, judged below); `l10n_diff.py --english-base <l10n-sync English>` -> `values-es missing=0 orphan=0 modified=7`, the 7 MODIFIED being exactly the 7 changed keys of this delta, each already carrying the new English meaning. **No 🛑 issues.**

Also checked: `git diff` of the locale file adds exactly the 213 delta keys (206 new, 7 replaced in place) and deletes four keys English no longer has (`lens_also_matches`, `pt_cloud_key_label`, `pt_cloud_key_hint`, `tts_voice_picker_title`: present in the `l10n-sync` English, absent from HEAD), so the analyzer's `orphan=0` is right. No other value moved. The mechanical warning is judged correct: `pos_prenominal` «Prenominal» is the Spanish linguistic term itself (posición prenominal), not an untranslated string.

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| anki_content_notes_desc | ⚠️ | La nota que escribes en la tarjeta antes de guardarla. Queda vacío si no escribes ninguna. | La nota que escribes en la tarjeta antes de guardarla. El campo queda vacío si no escribes ninguna. | The second sentence has no subject, and the only noun before it is «La nota», which «vacío» does not agree with, so it reads as an agreement slip. Naming the field fixes it, as `anki_content_none_desc` does («el campo de Anki permanece vacío»). |
| pt_cloud_trial_until | 💬 | Prueba gratuita hasta <xliff:g id="end" example="Nov 3, 3:42 PM">%1$s</xliff:g> | Prueba gratuita hasta el <xliff:g id="end" example="Nov 3, 3:42 PM">%1$s</xliff:g> | The bare «hasta» is right for the hub digest, whose value can be a time. On the page, though, the value always starts with the day: `PtCloudSettingsActivity` fills it through `CooldownTimeLabel.formatDateTime`, the locale's date-then-time pattern («3 nov, 15:42»). «hasta el 3 nov, 15:42» is the natural form, and it matches the page's own «Prueba finalizada el» and «desde el». |
| pt_cloud_member_until | 💬 | Miembro hasta <xliff:g id="end" example="Dec 5, 3:42 PM">%1$s</xliff:g> | Miembro hasta el <xliff:g id="end" example="Dec 5, 3:42 PM">%1$s</xliff:g> | Same as the row above: the same formatter, and always a date first. |
| voice_service_failure_rate_limited | 💬 | Se agotó el límite de solicitudes o la cuota del servicio. | Se alcanzó el límite de solicitudes del servicio o se agotó su cuota. | «agotar» fits a quota but not a limit. A limit is reached, and that is the file's own word pairing: «límite diario alcanzado» beside «cuota mensual agotada». |
| voice_service_failure_server_error | 💬 | El servicio tuvo un error (HTTP <xliff:g id="status" example="503">%1$d</xliff:g>). | El servicio devolvió un error (HTTP <xliff:g id="status" example="503">%1$d</xliff:g>). | «tuvo un error» follows the English "had an error" word for word. For a service answering with an HTTP status, «devolvió un error» is the usual technical phrase, and it pairs with «rechazó la solicitud (HTTP 400)» in the next string. |

### Clean areas (checked, no findings)

**Open question from the translator: `overlay_mode_option_definitions` «Definiciones» in the four-segment control. It fits; keep it.** The control is the capture's floating mode pill (`OverlayModePill`, built by `buildPillToggle`). A capture on Japanese offers four segments: Traducción, Furigana, Definiciones, Ninguno. The camera and import tools, live mode and the Settings toggle offer only Translation and the hint mode, so «Definiciones» never shares their two-segment controls.
- Labels are 13 sp, autosize down to 10 sp, then ellipsize. Four segments get 8 dp side padding each.
- The selected segment is sans-serif-medium plus BOLD, which Android serves from Roboto Black (weight 800 rounds up to Black). Measured with Robolectric's Roboto: «Definiciones» is 73.4 dp in Black at 13 sp and 72.4 dp in Medium. English "Translation" is 67.2 dp in Black.
- The pill sizes each segment to its widest label: max(78 dp, ceil(73.4) + 16) = 90 dp. With the 6 dp track inset, the 8 dp capsule inset, the 4 dp gap and the 38 dp X, the whole pill is 416 dp. Its window parent leaves the display width minus a 16 dp end margin, so every label shows at the full 13 sp on any display at least 432 dp wide. That covers every phone in landscape and the Thor (English needs 408 dp).
- Narrower displays (phones in portrait) shrink the toggle (`OverlayModePillWidthTest`, "the X stays on screen"), so each label gets (W − 16 − 50 − 6) / 4 − 16 dp:
  - 411 dp: 68.8 dp, «Definiciones» at 12 sp (67.8 Black).
  - 393 dp: 64.3 dp, 11 sp (62.1).
  - 360 dp: 56.0 dp, 10 sp. Unselected it fits (Medium 55.7). Selected, Black is 56.5 dp, 0.5 dp over. That is inside this tool's error (Java2D against Skia), and the pill fits from 362 dp up. English also drops to 10 sp at 360 dp.
- No shorter Spanish word means the same thing. «Definición» reads as a single definition. «Consulta» names the gesture (`icon_action_tap_to_lookup`), not the mode. «Definiciones» also matches `word_detail_group_definitions` and `anki_group_definitions`.
- The other host is the two-screen capture-mode row (`fragment_translation_result.xml` `captureModeRow`, 14 dp paddings, the plain `buildPillToggle`). It shows «Definiciones» at 13 sp from a 392 dp wide row up, and it reaches its ellipsis only below 324 dp.

**Ask section and the word page's "In this sentence" group.**
- **Header and cards.** «Preguntar» stands as the section name. It is an infinitive among noun headers, a normal Spanish choice for an action section. The alert avoids it as a subject. The eye's label says «la sección Preguntar», since «Mostrar u ocultar preguntar» would not parse. Its siblings «Mostrar u ocultar la traducción / las palabras / el original» keep the same frame.
- **Status lines.** «Preguntando a Gemini…» has the personal «a». «Preguntando…», «Respuesta de Gemini» (also natural with an on-device model's name), «Esta respuesta alcanzó el límite de longitud y quedó cortada.», «⚠ Las respuestas pueden revelar la traducción oculta.» and the out-of-scope line all read natively. Its three nouns («su significado, su gramática o su vocabulario») are idiomatic.
- **Failure.** «No se pudo obtener una respuesta.» is followed by the pill wording on a second line. «Reintentar» is the file's Try again (`update_error_retry`).
- **The alert, read as title, body and button.**
  - Title: «Para preguntar necesitas un modelo de IA». It avoids the calque «Preguntar necesita…».
  - Body: «Tu pregunta sobre esta frase se envía a un modelo de IA. En Servicios de traducción, añade un servicio de IA en línea o activa un modelo en el dispositivo.»
  - Button: «Servicios de traducción».
  - Both references byte-match `settings_cell_translation_services`. «en línea» and «en el dispositivo» are the page's own words (`settings_header_online_translations`, `llm_prompt_advisory_too_long`).
- **Preset chip.** «Análisis gramatical» is the standard Spanish term for a point-by-point grammar breakdown. At 12 sp medium it is 103 dp, against 113 for English, in a wrap-content chip.
- **Hint.** «Haz tu propia pregunta…» is 173.3 dp at 16 sp, against 172.1 for English, so it needs nothing more than the English already does.
- **Word explain.** `cd_word_explain` «Explicar su uso en esta frase» («su» is the row's word), `word_explain_title` «En esta frase» (a few words, uppercased by the style) and `word_explain_ask` «Explicar cómo se usa esta palabra». «frase» is the file's sentence word (31 uses, against 0 of «oración» for "sentence").

**Word list and definitions.**
- «Palabras · 6».
- «Las definiciones requieren Android System WebView.»: Android shows the WebView app under that English name in Spanish too.
- «Integrado» is masculine for «diccionario», the file's «diccionario integrado» (Settings, `anki_content_glossary_primary_desc`). It is drawn as an HTML title (`DefRowHtml`), so its width is no issue.
- **POS labels.** They follow the file's sentence case («Verbo auxiliar»).
  - «Verbo godan / ichidan / suru / kuru …» keep the romanized class, as Spanish learner grammars do. «Adjetivo -i / -na / -no …» and «Adverbio -to» use the «adjetivos -i / -na» convention of Spanish Japanese textbooks.
  - «Transitivo» and «Intransitivo» agree with the verb they stand beside («Verbo godan · Transitivo»), and with «Sustantivo» before «Verbo suru».
  - «Cópula», «Sin clasificar», «(especial)» and «(irregular)» are all right.
  - No label holds «·», «・» or «/». The hyphen of «-i» matches the English "I-adjective" and splits nothing (`localizePos` joins on " · ").

**Anki.**
- **The notes alert, read as a set.** Title «No hay ningún campo para tu nota». Body: «…ningún campo asignado a “Notas”… ¿Guardar la tarjeta sin ella?». Buttons «Guardar de todos modos» (the file's `llm_prompt_save_anyway`) and Cancel. «asignado a» is the picker's verb (`anki_content_source_pick_title` «Asignar …»), and «Notas» byte-matches `anki_content_notes` and `anki_group_notes`.
- **Editor box.** «Añade una nota a esta tarjeta» and «Borrar la nota» («Borrar» is the file's Clear).
- **Yomitan rows.** «Definiciones (formato de Yomitan)» and «Diccionario principal (formato de Yomitan)». The two descriptions keep the Lapis field names verbatim in the `\"…\"` style of their `anki_content_*` siblings («Para \"MainDefinition\" de Lapis»).
- **Toast.** «Añadido a Anki (servicio de voz no disponible, se usó la voz del dispositivo)» keeps the family's «Añadido a Anki (… no disponible)» frame. It wraps to 2 lines at 296 dp (283.7 + 179.0 dp), the toast's limit.

**Capture overlay and icon actions.**
- «Activar la consulta al tocar» uses the file's lookup noun («consultas de palabras», `settings_yomitan_empty_summary`). It is verb-led like its neighbours («Capturar pantalla», «Cambiar el idioma del juego»).
- «Superposiciones: Traducción. Toca para cambiar.» reuses `floating_menu_panel_overlays`. «Ocultar las opciones de superposición» is the X's label.
- «Ninguno» agrees with «modo» and is the file's None (`settings_digest_none`).

**PlayTranslate Cloud, read by state family.**
- **Each state reads the same in the pill, the hub and the page.**
  - Trial ended: «prueba gratuita finalizada» / «Prueba finalizada» / «Prueba finalizada el 3 nov».
  - Membership inactive: «membresía inactiva» / «Membresía inactiva» / «Membresía inactiva desde el 3 nov» and «Sin membresía activa».
  - Terms not accepted: «términos no aceptados» / «Términos no aceptados» / the notice card «Términos no aceptados» and «En pausa hasta que se acepten los términos.»
  - Closed: «servicio cerrado» / status «Cerrado» / «PlayTranslate Cloud ha cerrado» and «El servicio ya no está disponible.»
  - The four stay distinct. Pills are lowercase after the colon, as in the existing family («…: detenido»).
- **Widths.**
  - The pill text column on a 360 dp phone is 176 dp (328 dp pill less logo, paddings and two 48 dp buttons). All four pills take 2 lines; the longest first line, «PlayTranslate Cloud: prueba», is 174.8 dp.
  - Hub digests at 13 sp, of 216 dp: «Prueba gratuita hasta 15:42» 160 dp, with a 12-hour clock 185 dp; «Términos no aceptados» 137.
  - Toolbar titles: «PlayTranslate Cloud (alfa)» is 233 dp at 20 sp medium (English 251); «Términos y privacidad» 198.
  - «tu@example.com» is shorter than the English hint.
  - «IA» is shorter than «LLM».
- **Sign-in.**
  - «Prueba PlayTranslate Cloud gratis» and «Iniciar prueba gratuita».
  - The plural «Te enviamos un código a you@example.com. Es válido durante 10 minutos.», with «1 minuto» in `one`.
  - «Enviar un código nuevo», and the strings that refer to it say «envía un código nuevo» / «envía uno nuevo».
  - «Usar otro correo electrónico», and «introdúcelo», the file's verb (`llm_backend_invalid_key_alert_message_fmt`).
  - The error notices use the file's «No se pudo …» and «Inténtalo de nuevo …».
- **Terms.** «Acepto los» + «términos y la política de privacidad» reads «Acepto los términos y la política de privacidad». The page is titled «Términos y privacidad», which the link comment allows. «Aceptar», «Ver términos» and «Acepta los términos para continuar.» complete the set.
- **Join.** «¿Ya te uniste? El pago puede tardar unos segundos en procesarse.» «Únete a PlayTranslate Cloud» (Ko-fi's own Spanish says «membresía»). «Añade una membresía de Ko-fi para…», with Ko-fi as written. «Suscríbete con you@example.com para que se vincule automáticamente a esta cuenta.»
- **Sign-out.** Title «¿Cerrar sesión en PlayTranslate Cloud?», a body that names the device, the key and the account, and the button «Cerrar sesión».
- **Page copy.** The headline, the intro (with no "instead" calque), «Funciones» and the privacy footnote are fine. «Fuera de línea ahora mismo» keeps the server's offline state apart from the device's «sin conexión», and the two sign-in notices say the same.

**The 7 changed keys.** Each carries the new English and none keeps the old meaning:
- «Configuración avanzada de IA».
- «…Envía a los traductores de IA…»: «en línea» stays in the opening «Solo en línea.», as before.
- «…se envían a los traductores de IA…».
- «IA».
- «Procesamiento de imágenes potente»: number agreement ties «potente» to «procesamiento», not «imágenes».
- «OCR más potente en una GPU del servidor, sin consumir los recursos de tu dispositivo.»
- «Traducciones premium».

"AI" is «IA» everywhere: the chip, «de IA» in the header and both subtitles, «modelo de IA» / «servicio de IA» in the alert, «voz de IA» on the voice page. «LLM» is left only in `settings_debug_force_mmap_weights` and in banner comments, as the glossary says.

**Voice service.**
- **Rows.** «Servicio de voz», which stays clear of the device rows' «En línea» / «Sin conexión». «Conectar un servicio de voz» / «Usa una voz de IA en línea con tu propia clave de API». «Ajustes del servicio», «Sin voces», «Sin motor de texto a voz» (`tts_no_engine_dialog_title` «Sin texto a voz»).
- **Service page.** «Servicio», «Compatible con OpenAI», «URL de la solicitud», «Clave de API» (= `llm_backend_api_key_label`), «Modelo», «Elegir», «Instrucciones de voz», «Avanzado», «Solicitud», «ID de voz, uno por línea», «Quitar servicio» (Quitar = the file's Remove).
- **Literal tokens.** The legend keeps all eight tokens intact.
- **Cross-references.** All byte-match: «Toca Modelo» ×2 = `voice_service_row_model`; «otro modelo en Ajustes del servicio» = `voice_service_settings_row`.
- **Alerts, read as sets.**
  - Remove: «¿Quitar el servicio de voz?», the body, «Quitar servicio».
  - «Aún no se puede guardar», over each issue line.
  - «No se pudo comprobar la clave» and «Este modelo no está en la lista del servicio», over «Guardar de todos modos» / Cancel.
  - «No se ha introducido ninguna clave de API.» stands as a statement above both of its follow-ups.
  - «no se pudieron comprobar la URL ni la clave de API» agrees in the plural.
- **Failure lines.** They read as one family, apart from the two 💬 above.

**Imported recordings.**
- **Group.** «Grabaciones importadas», «Archivo android.db», «Cargar archivo android.db». The subtitle says the user gets the file («Tendrás que conseguir este archivo por tu cuenta») and names no language, community name or website. It uses the file's «ajustes de texto a voz».
- **Progress.** «Cargando archivo android.db», «1,2 GB de 5,8 GB copiados» («copiados» agrees with gigabytes), «Comprobando el archivo…».
- **Remove alert.** «¿Quitar el archivo android.db?», «El archivo se elimina de la app…», with the button «Quitar archivo android.db». Remove and Delete stay apart, as in English.
- **Failures.** «No se pudo cargar el archivo» over the four reasons. The English causes sit after a colon or in parentheses.
- **Digest.** «Archivo android.db cargado» is 159.5 dp at 13 sp in the 216 dp single-line summary. That leaves about 47 dp for « · engine · voice» on a 360 dp phone, where English leaves 81. The engine name clips in both, and the digest leads, as the comment orders. Noted, not a finding.

### Spanish appendix

- **Placeholder grammar, read with real values.**
  - «Preguntando a Gemini…», «Respuesta de Qwen 3.5 2B».
  - «PlayTranslate Cloud solo responde…», «PlayTranslate Cloud: membresía inactiva».
  - «Prueba gratuita hasta 15:42» (hub).
  - «Prueba finalizada el 3 nov 2025», «Membresía inactiva desde el 3 nov».
  - «Te enviamos un código a you@example.com. Es válido durante 1 minuto / 10 minutos.»
  - «Suscríbete con you@example.com para que…», «Acepto los términos y la política de privacidad».
  - «La solicitud indicaba la voz Coral y el modelo gpt-4o-mini-tts.», «El modelo tts-1 no puede usar…», «no incluye tts-1-hd».
  - «(HTTP 503)».
  - «Este archivo está incompleto: tiene 2,1 GB de 5,8 GB.»
  - «Error al leer este archivo: database disk image is malformed».
  - «Superposiciones: Definiciones.», «Añadido a Anki (…)», «Compatible con ElevenLabs».
  - The `<plurals>` covers one/other, the set this doc gives for es.
- **Agreement with implied nouns.** «Transitivo» / «Intransitivo» (verbo), «Integrado» (diccionario), «Ninguno» (modo), «Cerrado» (servicio), «Archivo android.db cargado», «ID … uno por línea». The one slip is `anki_content_notes_desc` (finding).
- **¿ ¡.** Every question opens with ¿: «¿Ya te uniste?», «¿Cerrar sesión en …?», «¿Quitar el servicio de voz?», «¿Quitar el archivo android.db?», «¿Guardar la tarjeta sin ella?». No string exclaims.
- **Register and neutral vocabulary.**
  - tú throughout, no vosotros.
  - «correo electrónico», «introducir» (the file's verb), «membresía» (accepted by the RAE and used by Ko-fi), «caducado», «contacta con», «app».
  - Preterites («Te enviamos», «¿Ya te uniste?», «se usó») read naturally on both sides of the Atlantic.

### Source-side notes

- `CooldownTimeLabel.format` writes a date more than a day out with the fixed pattern `SimpleDateFormat("MMM d", Locale.getDefault())`, not the locale's best pattern. So the hub digest `settings_pt_cloud_summary_trial` reads «Prueba gratuita hasta nov 3» in Spanish, where Spanish writes «3 nov», and the cooldown labels that share `format` do the same. The page's dates go through `getBestDateTimePattern` and come out in Spanish order. No string can fix it (from the code; the Spanish month abbreviation's exact form was not checked on a device).
- Correction to this section: the two mentions of Ko-fi's own Spanish using «membresía» (Join, and the appendix) are not checked; no web source was read. «membresía» stands on the RAE's dictionary and on its use across Latin American and Spanish subscription UIs, not on Ko-fi.

### Disposition (2026-11-16)

All 5 findings in the table applied byte-exact (1 applied: `⚠️`; 4 💬: `pt_cloud_trial_until`, `pt_cloud_member_until`, `voice_service_failure_rate_limited`, `voice_service_failure_server_error`). The CooldownTimeLabel.format date order (fixed "MMM d") is a code finding reported to the developer. After applying: `es: 213 keys checked, 0 errors, 1 warnings, aapt2 ok`; only delta keys changed (scope check).

### Round 2 (2026-11-16), final review after applying round 1

Mechanical layer: `mech_check.py --locale es --aapt2` -> `es: 213 keys checked, 0 errors, 1 warnings, aapt2 ok` (the warning is `pos_prenominal` identical to English, already judged correct in round 1); `l10n_diff.py --english-base <l10n-sync English>` -> `values-es missing=0 orphan=0 modified=7`, the 7 being the changed keys, each now carrying the new English; README `readme_l10n_check.py es` -> `[PASS] es -> readme/README.es.md`.

Round-1 changes checked (each compared byte for byte with the table's `suggested` cell; `scope_check.py es` -> `OK; 213 delta keys differ from HEAD`, nothing outside the delta moved):
- `anki_content_notes_desc`: landed. «El campo queda vacío…» now names its subject, the same noun as `anki_content_none_desc`.
- `pt_cloud_trial_until`: landed. Read through the code: `PtCloudSettingsActivity.accountLine` fills it with `CooldownTimeLabel.formatDateTime` (the best pattern for `MMMdHm` / `MMMdhm`), so it shows «Prueba gratuita hasta el 3 nov, 15:42». The title is `Text.PT.RowTitle` with no `maxLines`, so the extra «el» wraps and clips nothing. The hub digest `settings_pt_cloud_summary_trial` keeps the bare «hasta», as round 1 ruled.
- `pt_cloud_member_until`: landed, same formatter and the same widget: «Miembro hasta el 5 dic, 15:42».
- `voice_service_failure_rate_limited`: landed. It reads well beside its family under «El servicio de voz no respondió», and «alcanzar el límite» now matches the pill's «límite diario alcanzado».
- `voice_service_failure_server_error`: landed. «devolvió un error (HTTP 503)» pairs with the next line, «rechazó la solicitud (HTTP 400)». No other string quotes either line.

#### Findings (round 2)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| anki_content_glossary_primary_desc | 💬 | Solo las definiciones del primer diccionario de tu orden que tenga la palabra resaltada, escritas tal como las escribe <xliff:g id="brand_yomitan" example="Yomitan">Yomitan</xliff:g>. El diccionario integrado va al final. Para \"MainDefinition\" de <xliff:g id="brand_lapis" example="Lapis">Lapis</xliff:g>. | Solo las definiciones del diccionario de mayor prioridad que tenga la palabra resaltada, escritas tal como las escribe <xliff:g id="brand_yomitan" example="Yomitan">Yomitan</xliff:g>. El diccionario integrado va al final. Para \"MainDefinition\" de <xliff:g id="brand_lapis" example="Lapis">Lapis</xliff:g>. | «el primer diccionario de tu orden» follows "the first dictionary in your order" word for word, and «de tu orden» is not how Spanish names a user's ordering. The file already names this concept on the Yomitan page: `yomitan_single_dict_subtitle` «el diccionario de mayor prioridad que tenga resultados; el diccionario integrado es la alternativa final». The suggestion reuses that phrase, and «va al final» still follows from it. Optional. |

**Fresh read, by screen.** I read all 213 keys against their comments and their neighbours in the file.
- **Ask section and "In this sentence".** The header «Preguntar» sits among «Original / Traducción / Palabras», and the eye's label keeps the «Mostrar u ocultar la …» frame of its three siblings. «Preguntando a Gemini…» has the personal «a». «Respuesta de Qwen 3.5 2B» works for an on-device model too. The alert reads as one set: title «Para preguntar necesitas un modelo de IA», a body that names «Servicios de traducción», and a button with the same words, both byte-matching `settings_cell_translation_services`. «Reintentar» is the file's Try again. «frase» is the file's sentence word; «oración» is not used anywhere.
- **Word list, definitions, POS.** They are in sentence case like the existing `pos_*` labels («Verbo auxiliar»). «Transitivo» / «Intransitivo» agree with «Verbo …» and still read correctly after «Sustantivo · Verbo suru». No label holds a separator character. «Integrado» agrees with «diccionario». «Android System WebView» is the name Android uses in Spanish.
- **Anki.** The notes alert reads as one set: title, body (with “Notas” byte-matching `anki_content_notes` and `anki_group_notes`), «Guardar de todos modos» and Cancel. The Yomitan rows keep the `\"…\"` field-name style of their `anki_content_*` siblings. The new toast keeps the «Añadido a Anki (… no disponible)» frame. I measured it with Robolectric's Roboto at 14 sp and it takes two lines at 296 dp: 283.7 dp, then 179.0 dp, which is the toast's limit.
- **Capture overlay and icon actions.** «Activar la consulta al tocar» is verb-led like «Capturar pantalla» and «Cambiar el idioma del juego». «Superposiciones: Traducción. Toca para cambiar.» reuses `floating_menu_panel_overlays`. «Definiciones» and «Ninguno» were settled in round 1.
- **PlayTranslate Cloud.** I read each state as a set across the pill, the hub and the page:
  - Trial: «prueba gratuita finalizada» / «Prueba finalizada» / «Prueba finalizada el 3 nov».
  - Membership: «membresía inactiva» / «Membresía inactiva desde el 3 nov» / «Sin membresía activa».
  - Terms: «términos no aceptados» in all three places.
  - Closed: «servicio cerrado» / «Cerrado» / «PlayTranslate Cloud ha cerrado».

  The four states stay apart, and the pills are lowercased after the colon like `translation_error_not_running` «detenido». The server's «Fuera de línea ahora mismo» stays separate from «No se puede conectar». Cross-references byte-match: «envía un código nuevo» against «Enviar un código nuevo», and «Acepto los» + «términos y la política de privacidad». The sign-in notices use the file's «No se pudo …» and «Inténtalo de nuevo …», and «introducir» is the file's verb for typing in a code.
- **Voice service.** «Quitar» means Remove and «eliminar» means Delete, as in English: the key and the file «se elimina[n]», the service is «quitado». «Toca Modelo» ×2 byte-matches `voice_service_row_model`, and «Ajustes del servicio» matches `voice_service_settings_row`. The legend keeps all eight `{tokens}`. The service row's value «Compatible con ElevenLabs» is a wrap-content `settings_row_value` beside the short title «Servicio», so nothing clips. «No se ha introducido ninguna clave de API.» stays a statement, as the comment asks.
- **Imported recordings.** No string names a language, the file's community name or a website. «1,2 GB de 5,8 GB copiados» agrees in gender and number. Remove and delete stay apart in the confirmation.
- **The 7 changed keys and "AI".** All seven carry the new English. «IA» is the one word for "AI" across the chip, the header, both subtitles, the Ask alert and the voice subtitle. «LLM» survives only in `settings_debug_force_mmap_weights` and in banner comments.
- **Mechanics of form.** Every question opens with ¿ (5 of 5), and no string exclaims. Raw apostrophes and dashes: none. Register: tú throughout, no vosotros.

#### Verdict (round 2)

**PASS.** 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 1 (`anki_content_glossary_primary_desc`, optional).

**Correction to the round-1 Disposition (2026-11-16):** its list names the first applied finding as "1 applied: `⚠️`", a slip of the coordinator's script; that finding is ⚠️ `anki_content_notes_desc`, applied byte-exact like the others.

#### Disposition (round 2, 2026-11-16)

The optional 💬 applied byte-exact at the developer's request: `anki_content_glossary_primary_desc` («el diccionario de mayor prioridad»). After applying: mech_check 0 errors, aapt2 ok, only delta keys changed, `:app:processDebugResources` green.

## Delta review 2026-11-23 (translation service picker, detached window, Auto Copy to Clipboard, text-to-speech auto-play, AI Voice Service: 27 new keys, 1 changed, 1 orphan removed)

Mechanical layer: `mech_check.py es` -> `es: 28 keys checked, 0 problems, 0 warnings`; `l10n_diff.py --english-base <l10n-sync English>` -> `values-es   missing=0  orphan=0  modified=1`, the 1 being `audio_source_voice_service_name` (by design), which now reads «Servicio de voz de IA», the new English meaning. `git diff` of the locale file: exactly the 27 new keys added at English order, `audio_source_voice_service_name` replaced in place, and `tts_voices_section_header` deleted; no other line moved. **No 🛑 issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| floating_menu_panel_detach | 💬 | Separar en ventana | Convertir en ventana | «separar en» is the "split into" construction («separar en grupos»), so «Separar en ventana» reads as a word-for-word "Detach to window". «Convertir en ventana» says what the row does, in the English comment's own terms ("turns the floating icon into a floating window"), and keeps the «ventana» of the gesture and the window's hint. Width: 138.8 dp at 15 sp medium against 159 dp of room (fits; the current value is 129.6). Cost, stated: at font scale 1.15 it is 159.6 dp and ellipsizes by under 1 dp (inside the tool's error), where the current value (149.1) still fits; at 1.3 both ellipsize, as the sibling «Abrir PlayTranslate» does. Optional. |

### Clean areas (checked, no findings)

**Translation service picker, read as one dialog.** Title «Elegir servicio de traducción» has the structure of `ocr_picker_title` «Elegir herramienta de OCR», and `cd_choose_translation_service` is the same text, as `cd_choose_ocr` is to its title (read after «Traducido por DeepL»). The message «El servicio que elijas volverá a traducir solo este texto. Tus ajustes no cambian.» carries both facts of the comment (only this text; no setting changes). Its subject is the service the user picks, so above the service buttons, the existing headers «Traducciones en línea» / «Traducciones sin conexión» and the footer «Servicios de traducción» / «Cancelar» it cannot be read as describing the footer button. «solo» without accent is the file's spelling (20 uses, 0 of «sólo»).

**Failure alert, read as title + message + button.** «No se pudo traducir» is byte-identical to `anki_translation_error` and `hold_translation_failed` and works as a title. «%1$s no pudo traducir este texto.» puts the name as a bare subject, so no article or agreement depends on it: «Firefox Translations no pudo…», «DeepL no pudo…», «Gemini no pudo…», «Hunyuan-MT 7B no pudo…», and a typed name («Mi servidor no pudo…»). Then «OK».

**Detached window.**
- Gesture row: «Arrastrar» + «Sacar la ventana de resultados», an infinitive with article like its siblings («Abrir el menú rápido», «Cambiar el idioma del juego»); «sacar» carries the drawer sense. The window keeps one name: «ventana de resultados» here, «esta ventana» in the hint.
- Bar: «Minimizar» is Android's word for the window control. Pills (11 + 18 + 6 + label + 14 dp, label at 14 sp regular): «Auto» 29.4 dp (pill 78.4), «Pausar» 43.8 (92.8), «Capturar» 54.0 (103.0) against English "Capture" 49.1 (98.1). The bar drops the pills' names about 5 dp sooner than English; nothing clips (the fold rule in CONTEXT, which I did not re-derive from the bar code).
- Idle text «Toca Capturar para traducir la pantalla del juego»: «Capturar» byte-matches `detached_bar_capture`; unquoted after «Toca», the file's form («Toca Modelo», «cuando tocas Traducir»); «la pantalla del juego» is the file's phrase (`accessibility_dialog_message`). The hint's three sentences are natural, tú, «⋯» kept as is; «su tamaño» refers back to «esta ventana».
- Menu headings (`ActionOverflowMenu`: 12 sp sans-serif-medium, `maxLines = 1`, ellipsized; room 248 dp): «Este resultado» 77.1, «Texto» 30.6, «Captura» 42.5, «PlayTranslate» 74.0. «Captura» is the noun and the bar's «Capturar» the command, as the comments ask; a folded «Capturar» row under the «Captura» heading reads correctly.
- Menu rows (15 sp sans-serif-medium, one line, room 208 dp): «Ocultar el original» 118.4, «Mostrar el original» 122.7, «Ocultar la traducción» 139.8, «Mostrar la traducción» 144.2, «Minimizar» 67.0, beside «Leer en voz alta» 105.7 and «Tamaño del texto» 117.3. One verb pair, Ocultar/Mostrar, used identically in both pairs, with the articles of the eye labels «Mostrar u ocultar el original / la traducción». Read with the groups' other rows: «Añadir a Anki», «Leer en voz alta» / furigana switch, the two eyes, «Tamaño del texto» / «Editar región», the language rows, OCR, Superposiciones / «Abrir PlayTranslate», «Desactivar» or «Ocultar».
- Panel row room re-derived from the code (`FloatingIconMenu`: card 300 dp less 2 × 11 padding, 48 secondary lane, 11 lane gap = 219; `QuickSettingsRows.populate` with `settings_row_link`: less 2 × 12 row padding, 16 title margin, 20 icon = 159 dp, `maxLines = 1`, ellipsized). The translator's derivation is right; the finding above is wording only.

**Auto Copy to Clipboard.** Title «Copia automática en el portapapeles»: sentence case like its group («Indicador de bordes», «Tamaño mínimo del texto»; the group mixes noun and verb titles, so the noun phrase fits); «portapapeles» with «en el» is Android's Spanish construction («copiado en el portapapeles»; from the translator's AOSP check and my own knowledge of AOSP's es strings, not fetched by me); «en el portapapeles» keeps «copia automática» from reading as a backup. 246.0 dp at 15 sp medium, so one or two lines, which the row allows. Subtitle «Copia el texto original al hacer una captura, pero no durante la traducción automática.»: third-person present like the edge indicator's «Muestra…» above it; «texto original» = `tts_auto_play_original_title`; «traducción automática» = `settings_header_auto_translate`; «al hacer una captura» and «no durante la traducción automática» are word for word those of `tts_auto_play_original_subtitle`. The translator joined English's two sentences into one in both subtitles, against the comment's "keep the two short sentences". I agree: the comment's purpose is that the two subtitles mirror each other, which they do, and a standalone «No durante la traducción automática.» is the verbless fragment CONTEXT warns about.

**Text-to-speech page.** «En línea» / «Sin conexión» are the file's online/offline terms (`settings_header_online_translations` / `_offline_translations`) and read as standalone status words: «High quality · Sin conexión · Requiere descarga». Header «Reproducción automática» (the standard Spanish UI term, and «reproducir» is the file's audio verb), 154.6 dp + 23 × 1.32 letter spacing ≈ 185 dp uppercased, wraps if ever needed. Rows as a set: «Palabras» = `section_words` / «Al consultar una palabra» («consultar» is the file's lookup verb); «Texto original» (as in `cd_read_original_aloud`) / «Al hacer una captura, pero no durante la traducción automática.» The two subtitles open in parallel («Al consultar… / Al hacer…»); the period pattern follows English (none on the first, one on the second).

**AI Voice Service (changed key).** «Servicio de voz de IA»: keeps the generic «Servicio de voz» of the other `voice_service_*` strings (which correctly stay unchanged) and adds the file's «de IA» («modelo de IA», «servicio de IA», «voz de IA» in `voice_service_connect_subtitle`); «IA» = `service_llm_badge`; not «en línea». Toolbar title (`OnlineTtsServiceActivity`, 22 sp regular, one line): 202.0 dp against 296 dp room on a 360 dp phone (English 157.7). Group header on the voice page: 117.4 + 21 × 1.32 ≈ 145 dp uppercased, one line. The Anki audio picker's header (`AudioSourcePickerView`, `source.label`) shows the same text.

**Form.** tú throughout, no vosotros, no regionalisms; no question or exclamation in the delta; no raw apostrophe, quote or em dash; the one placeholder keeps its `<xliff:g>` span byte-identical.

### Source-side notes

- `settings_auto_copy_title` "Auto Copy to Clipboard" is the only Title Case row title in its group (English neighbours: "Edge indicator", "Filter furigana from OCR", "Minimum text size"). English-only; harmless to the locales. Confirmed from the translator's note.
- `TtsVoiceLabels.subtitle` still writes the voice quality in English («High quality · Sin conexión»), already known in CONTEXT.
- Outside this delta, noticed and not a finding of this review: `ocr_picker_message` in es has no final period («…distintos tipos de fuente»), where English ends with one and the new `translation_picker_message` of its twin dialog does too. Fixing it means touching a key outside the delta, which is the coordinator's call. Full value with the fix: `El OCR es lo que extrae el texto de una captura de pantalla. Distintas herramientas pueden funcionar mejor con distintos tipos de fuente.`

### Spanish appendix: placeholder and agreement read-through

- «Firefox Translations / DeepL / Gemini / ML Kit / Hunyuan-MT 7B / Mi servidor no pudo traducir este texto.»: singular verb, no article, fine for a brand that looks plural.
- «Traducido por DeepL», then the gear: «Elegir servicio de traducción».
- Agreement: «ventana de resultados» … «esta ventana» … «su tamaño» (feminine antecedent, «su» neutral); «Este resultado» (masculine); «Copia automática» (feminine); «Reproducción automática» (feminine); «Texto original» (masculine).

### Verdict (round 1)

**PASS.** 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 1 (`floating_menu_panel_detach`, optional, with a stated width cost at font scale 1.15). One out-of-delta note for the coordinator (`ocr_picker_message` final period).

### Disposition (round 1, 2026-11-23)

Applied by the coordinator: `floating_menu_panel_detach` «Separar en ventana» → «Convertir en ventana» (💬; the reviewer's width cost at font scale 1.15 is under 1 dp, inside the tool's error, and the sibling row already ellipsizes at 1.3). Also applied, outside the delta: `ocr_picker_message` gets the final period the English has (the reviewer's out-of-delta note). Mechanical check after the fixes: `es: 28 keys checked, 0 problems, 0 warnings`.

### Round 2 (2026-11-23), final review after applying round 1

Mechanical layer: `mech_check.py es` -> `es: 28 keys checked, 0 problems, 0 warnings`; `l10n_diff.py --english-base <l10n-sync English>` -> `values-es   missing=0  orphan=0  modified=1`, the 1 being `audio_source_voice_service_name` (by design; `loc: Servicio de voz de IA`). `git diff` of the locale file (read-only): the 27 new keys at English order, `audio_source_voice_service_name` replaced in place, `tts_voices_section_header` deleted (absent from HEAD English, no code reference left), and the coordinator's final period on `ocr_picker_message`; nothing else moved. **No 🛑 issues.**

Round-1 changes checked:
- `floating_menu_panel_detach` «Convertir en ventana»: landed byte-exact. Room re-derived from the code, not taken from round 1: `FloatingIconMenu` widens the right stack to 300 dp − (2 × 11 + 48 + 11) = 219 dp; `QuickSettingsRows.populate` gives `settings_row_link` 12 dp padding a side, `maxLines = 1`, ellipsized, and the layout takes a 16 dp end margin and the 20 dp icon: 159 dp for the title, 15 sp sans-serif-medium (`Text.PT.RowTitle`). Measured 138.8 dp at scale 1, 159.6 at 1.15 (the round-1 cost, under 1 dp, which the coordinator accepted; no new evidence, so not re-opened). It reads well beside «Abrir PlayTranslate» (129.0 dp), and it stays clear of the gesture row's «Sacar la ventana de resultados» and the hint's «esta ventana»: one window, one noun.
- `ocr_picker_message` (outside the delta): «…con distintos tipos de fuente.» now ends with the period the English has, as its twin `translation_picker_message` does. Nothing else in the string moved.

#### Findings (round 2)

None.

#### Clean areas (round 2)

**A correction to the measurements, not to any value.** CONTEXT now gives the bar pill's label as 14 sp sans-serif-medium (`DetachedWindowBar.iconAndLabel`, `Typeface.create("sans-serif-medium")`, `maxLines = 1`), where round 1 measured it regular. Measured again in medium: «Capturar» 54.5 dp (pill 11 + 18 + 6 + 54.5 + 14 = 103.5), «Auto» 29.7 (78.7), «Pausar» 44.1 (93.1), against English "Capture" 49.5 (98.5) and "Pause" 39.1. The conclusion holds: `applyFit` measures each pill and, where both named pills do not fit, drops both names (`setPillsIconOnly`) before folding, so «Capturar» costs the bar its names about 5 dp sooner than English and clips nowhere.

**Translation service picker, read as one dialog.** «Elegir servicio de traducción» (title, and the gear's spoken name after «Traducido por DeepL», as `cd_choose_ocr` = `ocr_picker_title` «Elegir herramienta de OCR»); «El servicio que elijas volverá a traducir solo este texto. Tus ajustes no cambian.», the comment's two facts, its subject the service picked from the buttons below, so it cannot be read as describing the footer's «Servicios de traducción» (= `settings_cell_translation_services`); the existing headers «Traducciones en línea» / «Traducciones sin conexión»; «Cancelar». Its twin now ends with a period like it.

**Failure alert.** «No se pudo traducir» (= `anki_translation_error`, `hold_translation_failed`), «%1$s no pudo traducir este texto.», «OK». The name is a bare subject, so no article or agreement hangs on it: «Firefox Translations / DeepL / Gemini / ML Kit / Hunyuan-MT 7B no pudo…».

**Detached window.**
- Gestures page, under «Arrastrar»: «Pasar sobre una palabra para ver su definición» / «Sacar la ventana de resultados», both infinitive phrases, like «Abrir el menú rápido» and «Cambiar el idioma del juego».
- Bar and idle text: «Toca Capturar para traducir la pantalla del juego», with «Capturar» byte-matching `detached_bar_capture`, unquoted after «Toca» as the file does («Toca Modelo»). The hint's three sentences are natural tú imperatives; «⋯» kept; «su tamaño» is read as the window's (the topic of the previous sentence; a corner has no size to change).
- Menu headings (12 sp medium, one line, 248 dp): «Este resultado» 77.1, «Texto» 30.6, «Captura» 42.5, «PlayTranslate» 74.0. «Captura» is the noun, the bar's «Capturar» the command; a folded «Capturar» row under «Captura» reads correctly.
- Menu rows (15 sp medium, one line, 208 dp): «Ocultar el original» 118.4, «Mostrar el original» 122.7, «Ocultar la traducción» 139.8, «Mostrar la traducción» 144.2, «Minimizar» 67.0. One pair, Ocultar/Mostrar, built the same way in both, with the articles of the eye labels «Mostrar u ocultar el original / la traducción» (`TranslationSectionBinder` swaps them on the eye's state). «Minimizar» is Android's window-control word.

**Auto Copy to Clipboard, read in its group.** Overlay rows in es: «Ocultar superposiciones en el modo automático», «Tocar la pantalla actualiza la traducción», «Filtrar los furigana del resultado del OCR», «Ensanchar el texto vertical», «Indicador de bordes», then «Copia automática en el portapapeles» (sentence case; the group mixes noun and verb titles; «en el portapapeles» is AOSP's Spanish construction, from the translator's AOSP check, not fetched by me; 246.0 dp, one or two lines in a row that wraps). Subtitle «Copia el texto original al hacer una captura, pero no durante la traducción automática.» follows «Muestra un brillo suave…» in person and tense, and carries the exact words of `tts_auto_play_original_subtitle` («al hacer una captura», «no durante la traducción automática»), «texto original» of `tts_auto_play_original_title` and «traducción automática» of `settings_header_auto_translate`. Joining English's two sentences was judged in round 1 and stands.

**Text-to-speech page, read top to bottom.** Headers «Grabaciones importadas», «Servicio de voz de IA» (117.4 + 21 × 1.32 ≈ 145 dp uppercased), «Texto a voz», the speed section, «Reproducción automática» (154.6 + 23 × 1.32 ≈ 185 dp uppercased, accented capitals fine). Rows: «Palabras» (= `section_words`) / «Al consultar una palabra»; «Texto original» / «Al hacer una captura, pero no durante la traducción automática.». The period on the second subtitle only: considered and left. The page's es subtitles follow English punctuation throughout («Usa una voz de IA en línea con tu propia clave de API», «La voz predeterminada del motor» without; the two-sentence ones with), and English puts a period on this one alone, so no page convention argues against it. Voice subtitles: «High quality · En línea», «High quality · Sin conexión · Requiere descarga», the file's online/offline pair as standalone status words (the quality stays English in code, known).

**AI Voice Service.** «Servicio de voz de IA»: «IA» = `service_llm_badge`, «de IA» as in `voice_service_connect_subtitle`; not «en línea»; the other `voice_service_*` strings keep «servicio de voz». Toolbar title (`OnlineTtsServiceActivity`, 22 sp regular, one line): 202.0 dp against 296 dp on a 360 dp phone. Same text in the Anki audio picker's header (`AudioSourcePickerView`, `source.label`).

**Form.** tú throughout, no vosotros, no regionalisms; no question or exclamation in the delta; no raw apostrophe, quote or em dash; the one placeholder keeps its `<xliff:g>` span byte-identical.

#### Verdict (round 2)

**PASS.** 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 0. Both applied round-1 changes are correct and broke no neighbour.

### Disposition (round 2, 2026-11-23)

Round 2 found nothing; nothing applied.

## Feature-time review 2026-11-23 (voice quality levels, the detached Capture button's spoken name: 7 keys localized with the code change)

Mechanical: `python3 scripts/l10n_diff.py --locale app/src/main/res/values-es/strings.xml` -> "values-es   missing=0  orphan=0  modified=0"; each of the 7 keys has English's previous and next key as its neighbours (the two spoken names after `detached_bar_capture`, before `detached_bar_minimize`; the five levels after `tts_voice_needs_download`, before `tts_voice_online`); no raw quote or apostrophe, no em dash, no leading or trailing space, no line break. **No 🛑 issues.**

### Findings

None.

### Checked (no findings)

- **Values:** «Calidad muy alta» / «Calidad alta» / «Calidad normal» / «Calidad baja» / «Calidad muy baja».
- **The five levels as a set:** one noun, «calidad», the word of `note_mlkit_*` («menor calidad») and `offline_backend_quality_label`; one order (noun, then adjective) for all five, alta / baja with «muy» at both ends, so the set reads as one scale. «normal» does not collide with the default voice («Predeterminada»).
- **Style against what follows:** sentence case like «En línea» / «Sin conexión» / «Requiere descarga».
- **The spoken names:** «Capturar pantalla» is `icon_action_capture_screen` byte for byte; «Capturar región» uses «región» as `floating_menu_btn_capture_region` «Capturar\nregión» does, and matches its article-less form. Both hold `detached_bar_capture` «Capturar» as a word; infinitives, neutral for the tú register.
- Render, from the code: the subtitle is `TtsVoiceLabels.subtitle` (quality · Online/Offline [· Needs download], joined with " · "), drawn in `settings_row_choice`'s `tvRowSubtitle` (13 sp, wrap_content, no maxLines) by `TtsVoiceActivity.addChoiceRow` and by the Anki audio picker (`AudioSourcePickerView.renderRows`, same layout), so a long subtitle wraps and no width limit applies. The spoken name is set by `DetachedWindow.refreshActions` as the button's contentDescription; the pill keeps `detached_bar_capture`.

### Verdict

**PASS**: 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 0. Not checked: nothing was seen on a device or heard through TalkBack.

## Delta review 2026-12-08 (Ask answer picker, saved questions and the Ask settings page, the Anki page for any Anki app, the audio recording alert, the built-in dictionary row: 46 new keys, 11 changed, 8 orphans removed)

Mechanical layer: `mech.py values-es` -> `values-es: 0 problems, 0 notes` (57 keys). `git diff` of the locale file: the 46 new keys at their English positions, the 11 changed keys replaced in place, the 8 orphans deleted (`anki_not_installed_title`, `anki_not_installed_message`, `anki_not_installed_get`, `anki_permission_rationale_title`, `anki_permission_rationale_message`, `btn_continue`, `settings_anki_get_app_summary`, `settings_anki_grant_summary`); nothing else moved. `widths.py values-es` -> `HARD rows over budget: 0`, four SOFT rows `wide`, each judged below. **No 🛑 issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| ask_prompt_word_editor_title | ⚠️ | Palabra (Preguntar) | Pregunta sobre una palabra | The bracketed fragment says "Word (Ask)". It names neither a question nor a prompt, and «Palabra» alone is what the `{word}` keyword stands for, so the title no longer says what the page is. The cut did not buy the fit either: 192 dp against 179 dp of room beside RESTABLECER on a 360 dp phone, so it shows «Palabra (Pregun…» there. The suggestion is the row title the user has just tapped (`ask_prompt_word_row_title`), the way the file's other prompt editors carry their row's name («Prompt del sistema», «Prompt de traducción»). Dropping «Preguntar» costs nothing here: `LlmPromptEditorActivity.titleRes` has no other word prompt for it to be told apart from, and the brief allows this cut. Width, stated: 270 dp at 22 sp. It shows «Pregunta sobre…» on a 360 dp phone and about «Pregunta sobre una p…» on a 411 dp phone (about 230 dp of room). It is whole from about 451 dp wide (phones in landscape, tablets). While typing, Save replaces RESTABLECER and the room grows by about 24 dp. No natural title naming a question about a word fits 230 dp: «Pregunta sobre palabras» is 240, and «Pregunta de palabra» (197) is not how Spanish says it. The shipped «Prompt de traducción» (212 dp) and «Prompt del sistema» (191) are cut in the same toolbar on a 360 dp phone too. |
| llm_prompt_fatal_missing_word | 💬 | El prompt debe incluir {word}: de lo contrario, nunca se le indica al modelo por qué palabra preguntaste. | El prompt debe incluir {word}: de lo contrario, nunca se le indica al modelo sobre qué palabra preguntaste. | «por qué palabra» is correct, but the eye first takes «por qué» as "why" and has to back up at «palabra». «sobre qué palabra» avoids that, and it matches «La palabra sobre la que se pregunta» (`llm_prompt_kw_word_desc`) and «Pregunta sobre una palabra». The frame stays that of its siblings («: de lo contrario, …») and of `llm_prompt_advisory_missing_source` («no se le indicará al modelo desde qué idioma traduce»). |

### Clean areas (checked, no findings)

**1. The Ask answer picker, read as one alert.**
- Title and gear: «Elegir quién responde». It has the structure of its twin «Elegir servicio de traducción», and «quién» takes its accent in the indirect question. The gear's label is read after «Respuesta de Gemini».
- Message: «El que elijas volverá a responder solo esta pregunta. Tus ajustes no cambian.» It follows the twin «El servicio que elijas volverá a traducir solo este texto. Tus ajustes no cambian.» sentence for sentence, and the second sentence is byte-identical. «El que elijas» is masculine, which fits both «servicio» and «modelo» in the lists below, and after the title's «quién» it reads as "the one you pick". «responder … esta pregunta» without «a» is the file's form (`ask_out_of_scope` «solo responde preguntas»).
- Headers: «Servicios de IA en línea» (165 of 232 dp, uppercased) and «Modelos en el dispositivo» (184). These are the words of `ask_no_llm_message`, and they stay apart from «Traducciones en línea» / «Traducciones sin conexión».

**2. Saved questions: the row's plus button and the editor page.**
- **One term.** «pregunta guardada» / «preguntas guardadas» in every key that has it: `cd_ask_add_question`, `ask_question_editor_new_title`, `ask_question_delete_message`, `ask_settings_header_saved`, `ask_settings_add_title`, `settings_ask_summary`, `ask_prompt_system_row_subtitle`. The edit title drops it (judged below).
- «Añadir pregunta guardada» is the file's article-less «Añadir …» title form (`label_add_custom_region_title`, `add_online_service_title`). The label and the row are the same text.
- **`ask_question_editor_new_title` «Nueva pregunta guardada»: keep.** It is 253 dp. It is whole with the keyboard down (296 dp of room). While typing on a 360 dp phone (207 dp) it shows about «Nueva pregunta gu…». While typing on a 411 dp phone (about 258 dp) it is whole. «guardada» is what tells this page from the Ask section's own one-off field («Haz tu propia pregunta…»), and the plus button opens this page right beside that field. «Nueva pregunta» (155 dp) would always fit and would lose that. The cut takes only the last word, after the user has seen the whole title before typing. Over a game the header is 186 dp at 16 sp bold; I did not derive that header's room.
- **`ask_question_editor_edit_title` «Editar pregunta»: keep.** It is 150 of 232 dp. «Editar pregunta guardada» would be 248 dp and cut beside Delete. Only a saved question can be edited, so nothing is lost.
- Hints: «Título» and «Pregunta sobre el texto capturado». «texto capturado» is the file's term (`history_hide_translations_toggle_subtitle`), and the hint does not say «frase».
- **Delete, read as one alert.**
  - The bar's label and the button are «Eliminar» (= `history_action_delete`, `yomitan_delete_confirm`).
  - Title: «¿Eliminar Análisis gramatical?» / «¿Eliminar Grammar breakdown?». It is built like `yomitan_delete_title`, and no article touches the typed title.
  - Body: «Esto quita la pregunta guardada de la sección Preguntar.» This is the file's remove-alert frame (`tr_service_remove_message_keyless` «Esto quita el servicio de la lista.»). It keeps English's Delete-then-removes pairing, and «la sección Preguntar» is the eye label's form.

**3. The Ask settings page.**
- Group header «Aprendizaje de idiomas», between «Configurar» and «Herramientas».
- Cell and toolbar: «Preguntar» = `section_ask` (96 of 296 dp).
- Plural: «1 pregunta guardada», then «0 / 2 / 3 / 5 / 11 / 21 preguntas guardadas» (21 is `other` in Spanish). 141 of 216 dp at 12.
- Headers: «Preguntas guardadas», and «Avanzado» = `voice_service_advanced_header`.
- **«Prompt del sistema para todas las preguntas».** It is 302 of 264 dp, so it wraps to two lines, which this SOFT row allows. No shorter wording keeps both the file's term and "for all questions".
- **Subtitle.** «Las instrucciones que se envían con cada pregunta: las preguntas guardadas, las que escribes y las del botón que explica el uso de una palabra.» It turns the verbless English into a Spanish subtitle. «explicar … uso» is the verb of `cd_word_explain` («Explicar su uso en esta frase»), and the word row's subtitle names the button with the same words.
- «Pregunta sobre una palabra» is a question about a word, not "a question's word". Its subtitle is «La pregunta que se hace al tocar el botón que explica el uso de una palabra. El prompt del sistema de arriba se envía con ella, como con todas las preguntas.» «de arriba» points at the row above, and «ella» is «la pregunta».
- **`ask_prompt_system_editor_title` «Prompt (Preguntar)»: keep.**
  - Its job is to tell the Ask prompt from Translation services' «Prompt del sistema», and it does that with the section's own word. It drops «del sistema», which the brief allows.
  - It is 190 dp: cut by 11 dp on a 360 dp phone, whole on a 411 dp phone.
  - The full alternatives are worse in use. «Prompt del sistema (Preguntar)» (308 dp) and «Prompt del sistema de Preguntar» (322) show only the start of «Prompt del sistema» on a 360 dp phone, which is the Translation services title, the one thing this title must not look like. «Preguntar: prompt del sistema» (297) is cut on every phone in portrait. «Prompt de preguntas» (206) drops the section's word.
  - With the word editor titled «Pregunta sobre una palabra» (finding), this is the only Ask page titled "prompt", so it is not ambiguous.

**4. The prompt editor.**
- Reset confirm: «¿Restablecer este prompt?» takes the verb of the button `llm_prompt_reset` «Restablecer». «Tus cambios se sustituirán por el prompt integrado.» uses «cambios» as `llm_prompt_discard_message` does, and «integrado» as the file's built-in word.
- **Legend.**
  - «Las líneas recientes, cuando el contexto está activado, y el texto de la pantalla que rodea a una frase consultada»: the sibling `llm_prompt_kw_context_desc` word for word, plus the screen text. «consultar» is the file's lookup verb.
  - «El idioma de las respuestas: su nombre en inglés, su nombre en ese idioma y su código»: «su nombre en ese idioma» is the language's own name.
  - «La palabra sobre la que se pregunta, con su lectura y las formas que adopta en la frase»: «lectura» is `anki_content_reading`'s pronunciation reading, not the act of reading, and «las formas que adopta» are its inflected forms.
- `llm_prompt_fatal_missing_word` keeps `{word}` literal and its siblings' frame; the finding is wording only.

**5. The Anki page and its errors.**
- **Description.** «tarjetas de estudio» for flashcards is natural and neutral («tarjetas de memoria» would read as memory cards). «repetición espaciada» is the retired reviewed term. «te muestra cada tarjeta justo cuando estás a punto de olvidarla, así que repasas lo difícil a menudo y lo fácil rara vez» reads naturally to someone who has never heard of Anki.
- **Row and alert.** «App de Anki», with «AnkiDroid» / «kuma3 Anki» as its value. It is also the alert's title, over «Elige la app en la que PlayTranslate guarda las tarjetas.».
- **Buttons.** «Descargar AnkiDroid» / «Descargar kuma3 Anki» (161 of 284 dp). «Permitir el acceso» uses «Permitir», the positive answer of Android's Spanish permission prompt.
- **Toasts.**
  - «Acceso no permitido. Puedes permitirlo en los permisos de la app de PlayTranslate.» «lo» is «el acceso». It takes two lines.
  - «tu app de Anki» is one phrase in all four keys.
  - `anki_send_failed_message`: «Asegúrate de que esté en ejecución» drops the second name, as English did.
- **Brand swaps.** `anki_card_too_large_prompt` and `_failed` changed only the span. «enviarlas a Anki» and «demasiado grande para Anki» need no other change.
- **`anki_models_unavailable` changed beyond the English, for the toast.** The translator wrote «consultar» → «ver» and «Inténtalo de nuevo en un momento» → «Inténtalo en breve». Measured at 14 sp on 296 dp:
  - The old wording with «tu app de Anki» takes 3 lines.
  - With «ver», every ending that keeps «de nuevo» plus a time phrase also takes 3: «en breve», «en un momento», «enseguida», and «Vuelve a intentarlo en breve».
  - The only two-line endings are «Inténtalo en breve.» and «Inténtalo de nuevo.». The translator kept the "in a moment" sense, which is the one worth keeping, since the Anki app may still be starting.
- **Audio offer, read as one alert.**
  - Title: «¿Grabar el audio del juego?», the question form of the switch title.
  - Buttons: «Grabar audio» and «Cancelar».
  - Message: it reuses the switch subtitle's «los últimos minutos», «tarjetas de frase» and «voz original», and ends «Puedes cambiarlo cuando quieras en los ajustes.»
- **Hub summary.** «Guarda palabras y frases en tarjetas» is 208 of 216 dp. It is an imperative, like «Importa diccionarios…».

**6. The audio recording alert.**
- Title: «Error de grabación de audio». It names the game-audio recording, not a screen recording.
- Body: the fix comes first, «cierra tu juego por completo y vuelve a abrirlo mientras PlayTranslate sigue en ejecución». «sigue» states a condition the reader is already in, not a step, and «Para solucionarlo» points back at the title's error. Then comes one plain sentence of why, with no audio terms. There is one `\n\n`, and the span is intact.

**7. The Yomitan page.**
- «Diccionario integrado» is 144 of 182 dp and uses `dictionary_title_builtin`'s «Integrado».
- «Desactivado: solo se usa si la palabra no está en los demás» takes 2 of 2 lines at 182 dp. «Desactivado» agrees with «diccionario», and «los demás» reads as the other dictionaries under the row title.
- `yomitan_single_dict_subtitle` and `anki_content_glossary_primary_desc` lost only their clause about the built-in dictionary; the rest is byte-identical.

**8. Translation services.**
- `settings_llm_context_subtitle` adds «y a DeepL» after «los traductores de IA», and nothing else moved.
- `llm_backend_index_translate_note` appends «Las preguntas que hagas sobre ese texto también pueden enviarse a Bilibili.», and the rest is byte-identical.

**9. Text-to-speech voice page.** «…o escribe los ID de voz en Ajustes del servicio.» «Ajustes del servicio» byte-matches `voice_service_settings_row` and is unquoted, as in `voice_service_failure_rejected_asked`. «ID de voz» matches `voice_service_manual_voices_label`. «devolvió» is the file's verb for a service's list.

**10.** `cd_open_in_app` «Abrir en la app».

**Form.** tú throughout. All four questions open with ¿ (`ask_question_delete_title`, `anki_audio_offer_title`, `llm_prompt_reset_confirm_title`, `anki_card_too_large_prompt`). Nothing exclaims. No raw apostrophe and no em dash. «solo» is unaccented, as everywhere in the file.

**The translator's notes, tested.** All of these hold: «pregunta guardada» and «tu app de Anki» / «App de Anki»; the two question-editor titles; the wrapped system row title; «en breve»; the built-in subtitle; «tarjetas de estudio», «El que elijas», «su nombre en ese idioma», «Para solucionarlo,» and «el botón que explica el uso de una palabra». Of the two prompt-editor titles, «Prompt (Preguntar)» stands and «Palabra (Preguntar)» does not (finding).

### Spanish appendix: placeholder read-through

- «¿Eliminar Análisis gramatical?», «¿Eliminar Grammar breakdown?»: the typed title takes no article and agrees with nothing.
- «Descargar AnkiDroid», «Descargar kuma3 Anki».
- «Elige la app en la que PlayTranslate guarda las tarjetas.», «…en los permisos de la app de PlayTranslate.», «…mientras PlayTranslate sigue en ejecución.»
- «Tu app de Anki no aceptó la tarjeta», «No se encontraron mazos en tu app de Anki», «…tipos de tarjeta en tu app de Anki», «…conectar con tu app de Anki…»: «esté» agrees with «tu app» and needs no adjective.
- «Anki es una app gratuita y popular…»: feminine agreement with «app».
- «0 preguntas guardadas», «1 pregunta guardada», «21 preguntas guardadas».

### Source-side notes

- The prompt editor's Reset action is drawn in capitals. Under `Theme.Material3.Dark.NoActionBar`, Material sets no `actionMenuTextAppearance` of its own, so AppCompat's caps default applies. That is from the library's values, not seen on a device. «RESTABLECER» takes about 117 dp with its padding, which leaves the title 179 dp on a 360 dp phone. The shipped «Prompt del sistema» (191 dp) and «Prompt de traducción» (212) are already cut there, and no Spanish title that names the Ask system prompt in full fits. An icon or a non-caps text action would give the room back. No string can fix it.
- The English comment of `ask_question_editor_new_title` says a saved question is asked "about any sentence", while the comment of `ask_question_editor_question_hint` says the captured text is not called a sentence. It is harmless here, since the Spanish uses neither word on the page.

### Verdict (round 1)

**PASS once the two changes are applied.** 🛑 0 / ❌ 0 / ⚠️ 1 (`ask_prompt_word_editor_title`) / 💬 1 (`llm_prompt_fatal_missing_word`). Not checked: nothing was seen on a device or heard through TalkBack. I did not derive the floating page header's room for the question-editor titles. The Spanish wording of Android's per-app Permissions page was not checked against AOSP. The toolbar's capitals come from the library defaults and were not seen on a device.

### Disposition (round 1, 2026-12-08)

Applied by the coordinator. Both findings applied byte-exact (⚠️ `ask_prompt_word_editor_title` «Pregunta sobre una palabra», 💬 `llm_prompt_fatal_missing_word` «sobre qué palabra»). As the review states, the new editor title is 270 dp: it shows «Pregunta sobre…» on phones narrower than about 451 dp. It is left to the final review and the developer. Afterwards the analyzer reads missing=0 orphan=0 for the locale, the mechanical check reports 0 problems on the 57 keys, no HARD row of the width check is over, and `:app:processDebugResources` passes. Nothing was looked at on a device.

### Round 2 (2026-12-08), final review after applying round 1

Mechanical layer: `mech.py values-es` -> `values-es: 0 problems, 1 notes` (57 keys). The note says `ask_prompt_word_editor_title` does not contain «Preguntar». That is the round-1 change, and the note is a false alarm: the brief allows the section's name to drop from that title, and `LlmPromptEditorActivity.titleRes` has no other word prompt it must be told apart from. `widths.py values-es` -> `HARD rows over budget: 0`. Four SOFT rows are `wide`: the two prompt-editor titles, the new-question title while typing, and the system row title, which wraps. Each is judged below. `git diff` of the locale file (read only): the 46 new keys are at their English positions, the 11 changed keys are replaced in place, the 8 orphans are deleted, and nothing else moved. **No 🛑 issues.**

Round-1 changes checked:
- `ask_prompt_word_editor_title` «Pregunta sobre una palabra»: landed byte-exact. It is word for word the row title the user has just tapped, and it collides with nothing. The saved-question editor is titled «Nueva pregunta guardada» / «Editar pregunta». Its hint «Pregunta sobre el texto capturado» uses the same «Pregunta sobre …» frame for a different thing, which reads correctly. Inside the page, «¿Restablecer este prompt?» and «El prompt debe incluir {word}» call the text a prompt, as English does on its "Ask word question" page. Width: see the pair below.
- `llm_prompt_fatal_missing_word` «…sobre qué palabra preguntaste.»: landed byte-exact. The «: de lo contrario, …» frame of `llm_prompt_fatal_missing_text` / `_strings` is intact, and `{word}` stays literal.

#### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| yomitan_builtin_subtitle | 💬 | Desactivado: solo se usa si la palabra no está en los demás | Si se desactiva, solo se usa si ningún otro tiene la palabra | The subtitle never changes, and it sits beside the row's switch, which is on by default (`YomitanDictionaryStore`: `builtInTermsEnabled = true`; `YomitanSettingsActivity.bindBuiltIn` sets the same text whatever the switch shows). So most users see «Desactivado» as the first word beside a switch that is on. This file uses a leading «Desactivado» as a state word in summaries (`settings_cell_history_summary_off` «Desactivado · Registro de frases capturadas», `settings_pt_cloud_summary_off`, `capture_lifecycle_state_off`). The first reading is therefore "this is off", and only the rest of the line turns it into a condition. English "When off," cannot be misread. «Si se desactiva,» states the condition as a condition, and «ningún otro» takes «diccionario» from the row title, as «los demás» does now. Width at 13 sp in 182 dp: two lines of 171.1 + 157.5 dp (current: 170.2 + 169.8), so it fits the two-line cut with more room to spare. «…ningún otro diccionario tiene la palabra» would take three lines and be cut. Round 1 checked this string for agreement and fit, not for this reading. Optional, because the whole line does read correctly as it stands. |

#### Checked

**The open question: the two prompt-editor titles, weighed as a pair. Keep both as they are.**
- **Room.** The toolbar title has 179 dp on a 360 dp phone: 296 dp less «RESTABLECER» (93.1 dp, 14 sp medium, caps) and its 24 dp of padding. On a 411 dp phone it has about 230 dp. These are the pack tool's figures. English "RESET" leaves 230 dp on a 360 dp phone, so Spanish loses 52 dp to the action's word alone.
- **Current widths (22 sp).**
  - «Prompt (Preguntar)» is 189.6 dp. It shows «Prompt (Pregunt…» on a 360 dp phone and is whole on a 411 dp phone.
  - «Pregunta sobre una palabra» is 270.2 dp. It shows «Pregunta sobre…» (164.3) on a 360 dp phone and «Pregunta sobre una p…» (223.9) on a 411 dp phone. It is whole from about 451 dp: phones in landscape, and tablets.
  - The shipped siblings in the same bar are already cut on a 360 dp phone: «Prompt del sistema» 191.2, «Prompt de traducción» 211.9.
- **What the pair must do, and does.**
  - The system editor's title must not look like Translation services' «Prompt del sistema». «Prompt (Preguntar)» is the only Ask page whose title says "prompt". Its bracket holds the section's name exactly as the file writes it everywhere (`section_ask`, `settings_cell_ask`, «la sección Preguntar»), so it reads as a qualifier, never as an order to ask.
  - The word editor's title must name a question about a word, and it carries its row's own title.
  - The two cannot be taken for each other.
  - They do not share a form (a bracket against a phrase). Each is read alone, though, arriving from its own row, and no form that both could share does better.
- **Alternatives measured; none is better on the brief's terms.**
  - Word editor (nothing natural fits 230 dp):
    - «Pregunta sobre palabras» 239.9: still cut on a 411 dp phone, and the plural reads as a topic.
    - «Pregunta de palabra» 197.2: not Spanish.
    - «Pregunta por palabra» 205.5: reads "per word".
    - «Pregunta (palabra)» 182.9: a fragment whose bracket does not say how the question and the word relate. Still cut on a 360 dp phone.
    - «Explicar una palabra» 198.0: names the button's action and loses the row title's echo.
  - System editor (nothing natural under 189.6 dp):
    - «Prompt de Preguntar» 204.0: wider, and «de» followed by an infinitive reads oddly.
    - «Prompt de preguntas» 206.3: wider, and loses the section's name.
    - «Prompt del sistema (Preguntar)» / «… de Preguntar»: show only «Prompt del siste…» on a 360 dp phone, which is the Translation services title (as round 1 found).
- **Conclusion.**
  - The system title is natural, does its job, and is whole on a 411 dp phone.
  - The word title is the natural title and is whole on no phone in portrait. That is as close as Spanish gets to the brief's fallback ("prefer the natural title that is whole on wider phones"), since no natural wording fits 230 dp.
  - The cost: on a 360 dp phone the word editor shows «Pregunta sobre…», after the user has read the whole title on the row they tapped. While typing, Save replaces RESTABLECER and gives back about 24 dp (round 1's figure). The word title is still cut then. The fix is on the source side (below).

**1. The Ask answer picker, read as one alert.**
- «Elegir quién responde» (title, and the gear's label after «Respuesta de Gemini») has the shape of its twin «Elegir servicio de traducción».
- «El que elijas volverá a responder solo esta pregunta. Tus ajustes no cambian.» follows the twin sentence for sentence. The second sentence is byte-identical. The masculine «El que» fits both «servicio» and «modelo».
- Headers: «Servicios de IA en línea» 165 dp and «Modelos en el dispositivo» 184 dp, both under 232. They are the words of `ask_no_llm_message` and are not the Translation services headers.

**2. Saved questions.**
- **One term.** «pregunta guardada» in all seven keys that have it. «Añadir pregunta guardada» is the file's article-less «Añadir …» title (`label_add_custom_region_title`, `add_online_service_title`), and the label and the row are the same text.
- **Delete alert.** «Eliminar» (bar label and button) = `history_action_delete`. «¿Eliminar Análisis gramatical?» / «¿Eliminar Grammar breakdown?»: no article touches the typed title. «Esto quita la pregunta guardada de la sección Preguntar.» uses the file's `tr_service_remove_message_keyless` frame and the eye label's «la sección Preguntar».
- **Hints.** «Título»; «Pregunta sobre el texto capturado» («texto capturado» = `history_hide_translations_toggle_subtitle`, not «frase»).
- **Titles in the floating header over a game, derived here (round 1 did not).**
  - Room: `OverlayWorkspace` insets the card 12 dp from each edge and centres a 16 sp bold, one-line title. Its side margins are max(56 dp, end control + 12 dp). The end control is nothing for a new question, Delete (48 dp) for an existing one, and Save while typing: «Guardar» 46.9 dp bold + 32 dp padding + 10 dp margin.
  - In portrait on a 360 dp phone that leaves 224 / 216 / 134 dp.
  - «Nueva pregunta guardada» (185.8 dp) is whole with the keyboard down, and is cut while typing in portrait. English (144.8 dp) fits its own 171 dp there.
  - «Editar pregunta» (110.6 dp) fits in every state.
  - In landscape, the usual orientation for a game, there is far more room.
  - None of this outweighs round 1's reasons for keeping «guardada».

**3. The Ask settings page.**
- «Aprendizaje de idiomas» sits between «Configurar» and «Herramientas».
- «Preguntar» = `section_ask`.
- «1 pregunta guardada» / «0, 2, 3, 5, 11, 21 preguntas guardadas» (141 of 216 dp).
- «Avanzado» = `voice_service_advanced_header`.
- The wrapped «Prompt del sistema para todas las preguntas» (302 of 264 dp, two lines, which this row allows).
- The two subtitles name the explain button with `cd_word_explain`'s «explicar … uso», and «de arriba» / «ella» point where they should.

**4. The prompt editor.**
- «¿Restablecer este prompt?» uses the button's verb. «Tus cambios se sustituirán por el prompt integrado.» has the right preposition for "replace with" («sustituir … por»).
- Legend:
  - «…el texto de la pantalla que rodea a una frase consultada»: «frase que consultas» is already the file's phrase in `llm_prompt_row_translation_subtitle`.
  - «su nombre en ese idioma» is the language's own name.
  - «lectura» is the pronunciation reading of `anki_content_reading`, and «las formas que adopta» are its inflected forms.

**5. The Anki page and its errors.**
- **Description.** «repetición espaciada» is the retired, reviewed term. «tarjetas de estudio» is plain for a newcomer.
- **Row, alert and buttons.**
  - «App de Anki», with AnkiDroid / kuma3 Anki as its value, over «Elige la app en la que PlayTranslate guarda las tarjetas.».
  - «Descargar kuma3 Anki» (161 of 284 dp).
  - «Permitir el acceso»: «Permitir» is the Allow of Android's Spanish permission prompt (from my knowledge of AOSP, not fetched).
- **Toasts, each within two lines of 296 dp at 14 sp.**
  - «tu app de Anki» is one phrase in all four keys.
  - I re-measured `anki_models_unavailable`. «Inténtalo en breve.» and «Inténtalo más tarde.» take two lines. «Vuelve a intentarlo en breve.», «Inténtalo de nuevo en breve.» and the old «consultar» each take three. So the translator's departure from the English is forced, and it keeps the "in a moment" sense.
- **Brand swaps.** `anki_card_too_large_prompt` / `_failed` changed the span only.
- **Audio offer, read as one alert.** «¿Grabar el audio del juego?», then «Grabar audio» / «Cancelar». The body reuses the switch subtitle's «los últimos minutos», «tarjetas de frase» and «voz original». «Puedes cambiarlo cuando quieras en los ajustes» is the file's own phrase (`slow_ocr_prompt_message`).
- **Hub summary.** «Guarda palabras y frases en tarjetas» is 208 of 216 dp.

**6. The audio recording alert.** «Error de grabación de audio». The fix comes first, and «sigue en ejecución» is a state, not a step. Then one plain sentence of why. There is one `\n\n`, and the span is intact.

**7. The Yomitan page.**
- «Diccionario integrado» is 144 of 182 dp.
- The subtitle: see the finding.
- The two shortened keys lost only their built-in clause; everything else is byte-identical to the text before the sync.

**8. Translation services.** «y a DeepL» was inserted and nothing else changed. The Bilibili note gains one sentence at its end and is otherwise byte-identical.

**9. Text-to-speech.** «…o escribe los ID de voz en Ajustes del servicio.»: the row name byte-matches `voice_service_settings_row`, and «ID de voz» = `voice_service_manual_voices_label`.

**10.** `cd_open_in_app` «Abrir en la app».

**Form.**
- tú throughout, and no vosotros.
- ¿ on all four questions; nothing exclaims.
- No raw apostrophe and no em dash; «solo» unaccented as everywhere in the file.
- The 11 reworded keys changed only where the English did, apart from the forced `anki_models_unavailable` above.

#### Source-side notes

- Round 1's note on the Reset action in capitals still stands, and it is the whole cause of the open question. «RESTABLECER» with its padding takes 117 dp of the bar, where English "RESET" takes 66.
  - A non-caps label (74.5 dp + 24) would give Spanish 197 dp on a 360 dp phone. «Prompt (Preguntar)» and «Prompt del sistema» would then be whole.
  - An icon action (48 dp) would give 248 dp on a 360 dp phone and about 299 on a 411 dp phone, so «Pregunta sobre una palabra» would be whole there.
  - No string can do this.

#### Verdict

**PASS.** 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 1 (`yomitan_builtin_subtitle`, optional). Both round-1 changes landed byte-exact and broke nothing around them. On the open question, both prompt-editor titles stand, with the widths and cuts stated above. Not checked: nothing was seen on a device or heard through TalkBack. The Spanish wording of Android's per-app Permisos page and of its permission prompt is from my knowledge, not checked against AOSP. All widths are the pack's Java measurement at font scale 1, not Skia on a device.

### Disposition (round 2, 2026-12-08)

The one optional finding of round 2 applied byte-exact: `yomitan_builtin_subtitle` «Si se desactiva, solo se usa si ningún otro tiene la palabra» (two lines of 182 dp). Applied by the coordinator after the final review, at the developer's request, without a further review round. Afterwards the analyzer reads missing=0 orphan=0, the mechanical check reports 0 problems on the 57 keys, no HARD row of the width check is over, and `:app:processDebugResources` passes. Nothing was looked at on a device.

## Delta review 2026-12-15 (the Anki editor's Sentence header, the Yomitan page's Hanzi headers: 2 new keys, 1 existing key on a new screen)

Mechanical layer: checked with a scratch script given `values-es`. The file parses as XML. `anki_group_sentence`, `yomitan_category_hanzi_frequency` and `word_detail_group_hanzi` are each present exactly once, and no name in the file is duplicated. Against English: nothing translatable is missing, there is no orphan, and no `translatable="false"` key is present. `git diff` of the locale file (read only): 3 insertions, the two new keys plus one blank line, at their English positions (`anki_group_sentence` after `anki_group_notes` and before `anki_notes_hint`; `yomitan_category_hanzi_frequency` after `yomitan_category_kanji_frequency` and before `yomitan_category_pitch_accent`). Nothing else moved, and `word_detail_group_hanzi` is untouched. The three values hold no placeholder, `<xliff:g>`, markup, escape, apostrophe, quote or em dash. **No 🛑 issues.**

Render code read: all three are group headers inflated from `settings_group_header` (`Text.PT.GroupHeader`, `textAllCaps`), so they show as FRASE, HANZI and FRECUENCIA DE HANZI. The Anki header comes from `ankiGroupHeader` (`AnkiUiHelper.kt`) in `WordAnkiReviewBinder`; the Yomitan headers from `yomitanCategoryTitle` (`YomitanSettingsActivity.kt`); the word page's from `WordDetailBinder.addGroupHeader`, with the `word_detail_chars_count` badge beside it.

### Findings

None.

### Clean areas (checked, no findings)

- **`anki_group_sentence` «Frase».** It byte-matches `anki_mode_sentence` «Frase», the Sentence side's chip beside «Palabra» and the Sentence page's title, as the English comment requires. «frase» is the file's one word for sentence (42 uses, among them `anki_content_sentence` «Frase de origen», `card_words_in_sentence` «Palabras en la frase», `anki_added_sentence_success` «Tarjeta de frase…»); «oración» appears nowhere as sentence. Read down the Word tab: «Definiciones», «Notas», «Frase», «Más ejemplos», «Captura de pantalla». Singular nouns as the siblings are, and «Frase» above «Más ejemplos» reads as the first example followed by more, which is what the card does with it. Short, so no width question.
- **`yomitan_category_hanzi_frequency` «Frecuencia de hanzi».** It takes «hanzi» from `word_detail_group_hanzi`, as the comment asks, and the structure of its Japanese twin `yomitan_category_kanji_frequency` «Frecuencia de kanji» word for word. Lowercase inside the phrase, as the file writes kanji in running text («por kanji», «Solo kanji»). It stays apart from the word list's «Frecuencia» directly above it.
- **`word_detail_group_hanzi` «Hanzi», on both screens.**
  - Word page: the sibling of «Kanji» (`word_detail_group_kanji`), with the badge «2 caracteres» beside it, which glosses the loanword for anyone who does not know it.
  - Yomitan page, Chinese source: the headers read «Términos», «Hanzi», «Frecuencia», «Frecuencia de hanzi», «Acento tonal», «Pronunciación». Under every other source they read «Términos», «Kanji», «Frecuencia», «Frecuencia de kanji», …, so the swap changes one loanword for its twin and nothing else. «Hanzi» works as a section name over dictionaries as well as over a word's characters: it names the kind of entry, exactly as «Kanji» does in the same slot. Keeping the loanword follows the parameters file's rule for kanji in non-CJK locales; «Caracteres» or «Caracteres chinos» would lose the parallel with the Japanese header and with the word page group these dictionaries fill.
- **Form.** No question, exclamation or register contact in three nouns. No accented letter to uppercase.

### Source-side notes

- Harmless asymmetry in the comments: `yomitan_category_kanji`'s comment names its Chinese-source swap (`word_detail_group_hanzi`), while `yomitan_category_kanji_frequency`'s does not name `yomitan_category_hanzi_frequency`. The next key's comment («The same header while the source language is Chinese») covers it by being directly below, so a translator working down the file is not misled.

### Spanish appendix: agreement and casing

- «hanzi» is used invariant, as the file uses «kanji» («Solo kanji», «por kanji»), so «Frecuencia de hanzi» needs no plural form.
- «Frase» is feminine and has nothing on the screen agreeing with it.
- `textAllCaps` in the Spanish UI gives FRASE, HANZI, FRECUENCIA DE HANZI; no accented capital is involved.

### Verdict

**PASS.** 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 0. `anki_group_sentence` keep; `yomitan_category_hanzi_frequency` keep; `word_detail_group_hanzi` keep on both screens. Not checked: nothing was seen on a device or heard through TalkBack.

### Round 2 (2026-12-15), final review after applying round 1

Mechanical layer: a scratch script given `values-es` parses the file as XML and finds no duplicated name. `anki_group_sentence` «Frase», `yomitan_category_hanzi_frequency` «Frecuencia de hanzi» and `word_detail_group_hanzi` «Hanzi» are each present exactly once, none is `translatable="false"` in English, and none holds a placeholder, `<xliff:g>`, markup, escape, raw apostrophe, quote or em dash, as in English. `git diff` of the locale file (read only) shows only the two new keys, at their English positions, and `word_detail_group_hanzi` untouched. **No 🛑 issues.**

#### Findings

None.

#### Checked

- **`anki_group_sentence` «Frase».** Group header on the Word side of the Anki card editor (`WordAnkiReviewBinder.kt:723`, `ankiGroupHeader`, `Text.PT.GroupHeader` with `textAllCaps`, so FRASE). The side reads «Definiciones», «Notas», «Frase», «Más ejemplos» (`word_detail_more_examples`, `WordAnkiReviewBinder.kt:1168`), «Captura de pantalla»: singular nouns like its siblings, and «Frase» before «Más ejemplos» reads as the first example. It byte-matches `anki_mode_sentence` «Frase», which the comment asks for. «frase» is the file's one word for sentence (42 lines); «oración» never appears as one (the only grep hits are inside «valoración»).
- **`yomitan_category_hanzi_frequency` «Frecuencia de hanzi».** Takes «hanzi» from `word_detail_group_hanzi`, as the comment asks, and mirrors its twin «Frecuencia de kanji» word for word. «hanzi» is lowercase and invariant, as the file writes «kanji» in running text («por kanji», «Solo kanji»). It is distinct from «Frecuencia» directly above it.
- **`word_detail_group_hanzi` «Hanzi», on both screens.** On the Yomitan page with a Chinese source (`yomitanCategoryTitle`, `YomitanSettingsActivity.kt:64`) the headers read TÉRMINOS, HANZI, FRECUENCIA, FRECUENCIA DE HANZI, ACENTO TONAL, PRONUNCIACIÓN. Under any other source they read the same with KANJI in the second and fourth places, so the swap is one loanword for its twin. As a section name over character dictionaries it works the way «Kanji» already does in that slot. On the word page (`WordDetailBinder.kt:1421`) it is the sibling of «Kanji», with the badge «2 caracteres» beside it.
- **The two extended English comments.**
  - `anki_mode_sentence`: «Frase» works as the chip beside «Palabra» (`WordAnkiReviewBinder.kt:353`, `TranslationResultActivity.kt:475`, `WorkspaceLookupPage.kt:145`), as the title of the workspace's Sentence page (`WorkspaceSentencePage.kt:69`), and as the word of `anki_group_sentence`, which holds the same «Frase». These are the only two English values that read "Sentence", and both are «Frase».
  - `yomitan_category_kanji_frequency`: «Frecuencia de kanji» and its now-named twin «Frecuencia de hanzi» have the same structure.
- **Form.** Nothing asks a question or exclaims. None of the three values has an accented letter to capitalize. All three headers are short enough that width is not a concern.

**Round 1 compared.** I agree with all of round 1's section: no findings and the same three keeps. I also re-checked its supporting claims (the 42 uses of «frase», no «oración», the lowercase invariant «hanzi», the order of the Word side, the badge beside the word page header), and each holds. One difference: round 1's source-side note, that the `yomitan_category_kanji_frequency` comment did not name its Chinese-source twin, no longer applies, because that comment now names `yomitan_category_hanzi_frequency`.

**PASS.** 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 0. Not checked: nothing was seen on a device or heard through TalkBack.

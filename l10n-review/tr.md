# Turkish (values-tr) localization review

Mechanical layer verified programmatically: all string/plurals names present, no extras; every `%n$s`/`%d` placeholder present; all `<xliff:g>` inner contents byte-identical to EN; `<b>`, `\n`, `\{ \}`, `&lt;/&gt;/&amp;` counts match; every literal apostrophe is `\'`-escaped (all 16 brand-suffix sites); no raw `"` in text. **No 🛑 build-breaking issues.**

## Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| hymt_legal_message | ❌ | "Kabul Et düğmesine dokunarak" | "Kabul Ediyorum düğmesine dokunarak" | In-text button reference must match the actual `hymt_legal_agree` label ("Kabul Ediyorum — Hunyuan\'ı Etkinleştir"). Same failure as 5 of 6 other languages. |
| hymt_legal_message | ❌ | "ikamet etmiyor ya da bulunmuyorsunuz" | "ikamet etmiyor ve bulunmuyorsunuz" | Two negated verbs joined by "ya da" = "not residing OR not located" — logically weaker than EN's "not (residing or located)". The attestation must negate both conjuncts; "ve" fixes it. |
| hymt_legal_message | ⚠️ | "AB, BK veya Güney Kore" | "AB, Birleşik Krallık veya Güney Kore" | "BK" is not an established Turkish abbreviation for the UK (unlike "AB" for the EU); in a legal attestation, spell it out. |
| onboarding_notif_body | ❌ | "uyarı, ses veya başlık göndermez" | "uyarı, ses veya banner bildirimi göndermez" | "başlık" = "title/heading" — mistranslation of "banners" (pop-up notifications); users will not understand what is being promised. |
| crash_dialog_message | ⚠️ | "Bir yığın izi, son uygulama günlükleri ve … metinleri içerir." | "Rapor; bir yığın izini, son uygulama günlüklerini ve … metinleri içerir." | Subjectless sentence garden-paths: sentence-initial nominative "Bir yığın izi" reads as the subject ("a stack trace contains the logs and texts…"). Mixed case-marking on the conjuncts compounds it. |
| settings_header_ocr | ⚠️ | "Görüntüden metne (OCR)" | "Metin tanıma (OCR)" | "Image-to-text" calque; "metin tanıma" is the standard Turkish term and matches `status_ocr` ("Metin tanınıyor…"). |
| qwen_mnn_metered_warning_title / _message, qwen35_2b_mnn_metered_warning_title / _message, gemma_e2b_mnn_metered_warning_title / _message, hymt_metered_warning_title / _message | ⚠️ | "Ölçülü ağda indirilsin mi?" / "Bu ağ ölçülü olarak işaretlenmiş." | "Sayaçlı ağda indirilsin mi?" / "Bu ağ sayaçlı olarak işaretlenmiş." | Android's Turkish UI uses "sayaçlı" for metered (Data Saver / Wi-Fi "Sayaçlı"); "ölçülü" primarily means "moderate/restrained" and doesn't match the system toggle the user knows. 8 strings, one fix. |
| anki_sort_field_empty | ⚠️ | "yinelenen kaydı reddetme hatalarına neden olur" | "gönderim sırasında kartın yinelenen (kopya) olarak reddedilmesine neden olur" | "duplicate rejection errors" calque — parses as "errors of rejecting the duplicate record"; restructure around what actually happens. |
| pack_upgrade_mandatory_message | ⚠️ | "veya başka bir dil seçmek için silin" | "veya başka bir dil seçmek için paketi silin" | "silin" has no object; nearest noun is "yüklü sürüm". Add "paketi" so the delete target is unambiguous. |
| accessibility_dialog_message, overlay_icon_a11y_required_message | ⚠️ | "Erişilebilirlik → Yüklü uygulamalar" | "Erişilebilirlik → İndirilen uygulamalar" | Faithful to the EN source ("Installed apps", known upstream drift), but stock Android Turkish labels the accessibility app-list section "İndirilen uygulamalar" — users follow this path literally. |
| settings_anki_get_app_summary | ⚠️ | "ücretsiz indir" | "ücretsiz indirin" | Sen-register in a sentence-style digest; the sister row `anki_settings_get_ankidroid_title` says "ücretsiz edin" (siz) for the same content. |
| settings_anki_grant_summary | ⚠️ | "AnkiDroid kullanmak için izin ver" | "AnkiDroid kullanmak için izin verin" | Same register slip as above; all other digest/subtitle prose uses siz. |
| translate_button_prefix_translate, translate_button_prefix_reload | ⚠️ | "Çevir" / "Yenile" | "Çevir:" / "Yenile:" | Code composes prefix + space + region name → "Çevir Tam ekran" is verb-object inversion in Turkish. A trailing colon ("Çevir: Tam ekran") reads naturally without code changes. |
| tr_service_offline_footer | ⚠️ | "çok yavaş ve yorucu olabilir" | "çok yavaş olabilir ve cihazı zorlayabilir" | "taxing" means resource-heavy on the device; "yorucu" means tiring for a person. |
| anki_content_part_of_speech, anki_content_part_of_speech_desc | ⚠️ | "Söz türü" / "söz türü etiketi" | "Sözcük türü" / "sözcük türü etiketi" | "Sözcük türü" is the standard Turkish grammar term for part of speech; the file otherwise consistently uses "sözcük". |
| dialog_hotkey_setup_countdown | 💬 | "Basılı tutun 1.4" | "Basılı tutun: %1$s" | Verb-first then a bare number reads like a stray digit; a colon makes the countdown read as a value. |
| crash_dialog_discard | 💬 | "Sil" | "Raporu Sil" | Bare "Sil" next to "Gönder"/"Sonra" doesn't say what gets deleted; naming the report removes the destructive ambiguity. (It correctly does not read as "Cancel".) |
| settings_anki_digest | 💬 | "Deste %1$s · Kart türü %2$s" | "Deste: %1$s · Kart türü: %2$s" | `anki_deck_label_format` already uses "Deste: %1$s"; colons also read better with arbitrary deck names. |
| bergamot_warmup_downloading_multi | 💬 | "Çevrimdışı model indiriliyor %1$d/%2$d…" | "Çevrimdışı model %1$d/%2$d indiriliyor…" | The count reads tacked-on after the verb; "model 1/2 indiriliyor" is the natural order (placeholders are positional, reordering is safe). |
| anki_content_words_table_desc | 💬 | "her sözcüğün; okunuşları ve tanımlarıyla birlikte" | "her sözcüğün, okunuşları ve tanımlarıyla birlikte" | Semicolon splits the genitive from its head noun; comma (or nothing) is correct. |

Clean areas (checked, no findings): all three `<plurals>` (anlam/karakter/sonuç — singular noun after numeral in both `one` and `other`, correct Turkish); bottom-bar labels ("Ayarlar" 7, "Bölgeler" 8, "Otomatik" 8, "Duraklat" 8) and "Yakalama\nBölgesi" — comparable to EN lengths, low truncation risk; i/İ casing ("İndir", "İptal", "İzin Ver", "İPUCU", "SESLERİ", "ÇİZ" all correct, no dotless-I errors found by scan or read); hotlist items `live_mode_auto_with_hint` ("Otomatik Furigana" — correct order), `status_idle`/`status_hold_hint` (button names anchored by "düğmesine", no garden path), `label_region_drag_hint` ("tüm kutuyu taşımak için" correctly scoped to the middle-drag only), `settings_capture_interval_hint` ("En az 1 saniye" — correct), `anki_permission_rationale_message`/`anki_settings_grant_access_subtitle` (no brand adjacency; "Devam Et" matches `btn_continue` exactly), `backend_cooldown_*` ("Yeniden deneme saati: 15:42" — natural colon construction), Quick Settings terminology ("Hızlı Ayarlar", "kutucuk" — matches Android TR), `btn_clear` ("Temizle" — correct, not "Sil"), `restricted_settings_message` ("Kısıtlı ayarlara izin ver" matches the Android 13 TR label), `overlay_hide_controls_message` (quoted "Şimdilik Gizle"/"Kapat" exactly match their button strings).

## Suffix coverage appendix

Every site where a runtime placeholder meets Turkish grammar — all use a head noun, postposition, or colon, so no suffix ever attaches directly to a placeholder; vowel harmony cannot break:

- status_no_text — %1$s + "metni"; %2$s + "içinde" ✓
- lang_setup_requires_64bit_msg — %1$s + "metnini" ✓
- anki_section_description — %1$s + "dilinde" ✓
- lang_section_offline_models_subtitle — %1$s → %2$s + "için" ✓
- anki_field_mapping_title — %1$s + "öğesini" ✓
- anki_sort_field_empty — %1$s + "alanına" ✓ (separate finding is about a later clause)
- anki_content_source_pick_title — %1$s + "alanını" ✓
- custom_region_edit_title — %1$s + "öğesini" ✓
- settings_ocr_delete_cd / _msg — %1$s + "modelini" ✓; settings_ocr_delete_title — %1$s + separate word "silinsin mi" ✓; settings_ocr_delete_shared_msg / _downloading_title — no suffix ✓
- llm_backend_get_key_title_fmt — %1$s + "API anahtarı" ✓
- llm_backend_invalid_key_alert_message_fmt — %1$s + verb phrase; %2$s + "adresinden" ✓
- llm_low_memory_message — %1$s + "çalışmak için"; %2$s/%3$s + "boş bellek"/"boş" ✓
- qwen_mnn / qwen35_2b / gemma_e2b / hymt disable_message — %1$s + "boyutundaki" ✓; metered_warning_message — %1$s + "boyutundadır" ✓; status lines — %1$s + "bellek", %2$s + "disk alanı", "(diskte %1$s)" ✓
- tts_language_unsupported_with_engine_message — %1$s + comma clause; %2$s + "dilini" ✓
- tts_language_unsupported_unknown_engine_message — %1$s + "dilini" ✓
- tts_voices_section_header — %1$s + "SESLERİ" (suffix on SESLER, not the placeholder) ✓
- tts_voice_region_numbered / tts_voice_numbered — bare juxtaposition ✓
- target_pack_migration_title / _message — %1$s + "tanımları"/"tanım paketi"; %2$s + "dilinde" ✓
- overlay_turn_off_title — %1$s + "kapatılsın mı" (separate word) ✓; overlay_turn_off_message — %1$s + "uygulamasından" ✓; overlay_hide_controls_title/_message — %1$s + "oyun ekranı kontrolleri"/"uygulamasını" ✓
- notif_text, status_accessibility_needed, quick_tile_add_row_subtitle, crash_dialog_message, settings_capture_display_footer, anki_permission_rationale_message, anki_settings_grant_access_subtitle, anki_not_installed_message, anki_models_unavailable, a11y_required_*, mp_overlay_permission_message — app/brand + "uygulaması…" head noun ✓
- pack_upgrade_progress_format(_with_bytes), install/bergamot/OCR download lines — placeholder + "indiriliyor" or "/" ✓
- tr_service_status_quota_fmt / _with_reset_fmt — "karakter kullanıldı"; "· sıfırlanma: %2$s" colon ✓
- backend_cooldown_status_fmt — "%1$s · %2$s %3$s" with colon-bearing connectors ✓
- word_detail_not_found — %1$s + "için" ✓; word_anki_deck_badge_cd — colon ✓; word_anki_in_decks — "%1$d Anki destesi" ✓
- status_error / settings_debug_export_logs_failed — colon ✓; settings_footer_version / crash_email_subject — "v" prefix ✓
- hotkey_show_hint_title / _dialog_title, live_mode_auto_with_hint, translate_button_subtitle_* — placeholder + bare verb phrase or "yerine" postposition ✓
- Fixed-text suffixes after xliff brand blocks (harmony decidable, all correct, all `\'`-escaped): Anki\'ye ×4, Anki\'de, AnkiDroid\'e ×3, AnkiDroid\'i ×3, Hunyuan\'ı, GitHub\'da, Discord\'a, PlayTranslate\'i, Google Play\'den ×2, TTS\'yi, Migaku\'nun ✓

## Verdicts

- Register consistency: good — siz throughout prose, platform-conventional short imperatives on buttons; two digest slips (`settings_anki_get_app_summary`, `settings_anki_grant_summary`).
- Terminology consistency: good — deste/kart/bilgi kartı/dil paketi/kısayol tuşu/yer paylaşımı/sözcük all consistent; fix "ölçülü ağ", "Görüntüden metne", "söz türü".
- Android-settings wording: mostly matches (Erişilebilirlik, "Diğer uygulamaların üzerinde göster", "Kısıtlı ayarlara izin ver", Hızlı Ayarlar/kutucuk); misses on metered ("sayaçlı") and the a11y nav-path section name.
- Vowel harmony at placeholders: clean — head-noun strategy applied at every site; zero direct-suffix-on-placeholder cases.
- i/İ casing: clean.
- Plurals: correct (singular noun in both categories).
- Truncation risk: low; no changes needed.
- Legal text: structure, §5(b), and country list preserved, but two ❌ fixes required (button-name mismatch, "ya da"→"ve" negation scope) plus the "BK" spelling-out.
- Overall: **fix-then-ship** — three ❌ items (two in the legal attestation) and the metered/OCR-header terminology before release; the rest are polish.

---

# Delta review — 2026-06-23 sync (+29 keys)
Scope: Anki pitch/frequency content options, OpenAI custom base URL, Yomitan multi-file import + auto-update, Anki audio picker. Mechanical layer re-verified programmatically (analyzer 0/0; placeholder parity; plural CLDR sets; processDebugResources BUILD SUCCESSFUL) — no 🛑.

## Findings (delta)
| name | severity | current | suggested | note |
|---|---|---|---|---|
| yomitan_auto_update_subtitle | ⚠️ | "Bu sözlüğün yeni sürümlerini otomatik olarak indir ve yükle" | "Bu sözlüğün yeni sürümlerini otomatik olarak indirir ve yükler" | Bare **sen**-imperative ("indir ve yükle") in a toggle-caption — both a register slip (file uses siz, e.g. `quick_tile_add_row_subtitle` "açıp kapatın", and `settings_anki_get_app_summary` was corrected to "indirin") and a mood mismatch: EN is a *descriptive caption* of what the switch does, not a command. Sibling toggle subtitles describe behavior in 3rd person (`settings_overlay_mode_subtitle` "…gösterileceği", `settings_vertical_grow_subtitle` "…genişletir"); the descriptive "indirir ve yükler" matches that pattern and sidesteps the imperative entirely. |

## Clean areas (delta)
Suffix-on-placeholder — clean at every contact point; the two highest-risk Turkish sites are correct:
- `yomitan_importing_progress` — "%2$d dosyadan %1$d. içe aktarılıyor…": the ablative case suffix ("-dan") attaches to the **fixed head noun** "dosya", not to %2$d; the "." after %1$d is an ordinal marker valid for any value. EN deliberately omits the noun; TR adds "dosya" (more natural than a bare ordinal in Turkish) — placeholder reorder is allowed and harmony cannot break. ✓
- `yomitan_import_summary_count` (one/other) — "%2$d sözlükten %1$d tanesi içe aktarıldı.": ablative "-ten" on fixed "sözlük", partitive "tanesi" on %1$d; no suffix on either placeholder. ✓
- `yomitan_import_summary_more` (one/other) — "+%1$d tane daha": classifier "tane" follows the count as a separate word; no suffix glued on. ✓
- Summary list lines (`_duplicates` "Zaten içe aktarılmış:", `_invalid` "Okunamadı:", `_no_space` "Yeterli alan yok:", `_failed` "Başarısız:") all use the **colon construction** before the `%1$s` file-name list — never a possessive/case suffix on the placeholder. ✓
- `anki_content_*_desc` brand refs use the colon-free **head-noun "alanı için"** after each `<xliff:g>` brand span; the brand suffixes themselves attach to fixed names and are all `\'`-escaped: Lapis\'in ×3, JPMN\'in ×3, Migaku\'nun ×1 (neighbor). ✓

i/İ casing — clean; no dotless-I errors (scan + read). Sentence-initial dotted-İ correct in "İçe aktarma tamamlandı", "İçe aktarılamadı", "Sözlük içe aktarılıyor"; mid-word "içe" stays dotted-lowercase. None pre-uppercased (the app uppercases labels at runtime), so labels like "Gelişmiş", "Özel URL", "Otomatik güncelle", "Metin okuma", "Ses" carry correct lowercase spelling. ✓

Terminology reuse — consistent with the file and the parameters: **sıklık** (frequency, matching `anki_content_frequency` "Sıklık yıldızları"), **perde vurgusu** (pitch accent, matching `yomitan_category_pitch_accent`), **sözlük** (dictionary), **içe aktar** (import, matching the whole Yomitan block), **alan(ı)** (field, matching `anki_content_source_pick_title`/`anki_sort_field_empty`), **metin okuma** (TTS — `audio_source_tts_name` "Metin okuma" matches `settings_header_text_to_speech`/`settings_cell_tts` 3×), **Ses** (`audio_source_picker_title` matches `anki_group_audio`/`tts_voice_picker_title`), **Sonuç yok** (`audio_no_results` matches `lang_search_no_results`/`dictionary_status_no_results`), **Yükleniyor…** (`audio_loading` matches `settings_ocr_installing`), **Gelişmiş** (standard Android "Advanced"). ✓

Register — siz throughout the new prose: `llm_backend_base_url_invalid` "https:// kullanın…" (siz-imperative), `anki_content_frequency_stylized_desc` "…kullanın" (siz). Toggle/label titles use the noun/infinitive form per convention ("Otomatik güncelle", "İçe aktarma tamamlandı"). Sole exception is the `yomitan_auto_update_subtitle` slip above. ✓

Plurals — both `<plurals>` correct: `yomitan_import_summary_count` keeps the singular noun "sözlük" after the numeral in **both** one/other (correct Turkish, not a copied EN split); `yomitan_import_summary_more` keeps singular "tane …daha" in both. ✓

Short-label truncation — low risk: "Ses", "Gelişmiş", "Özel URL", "Metin okuma", "Sonuç yok", "Yükleniyor…", "Yüklenemedi", "Bilinmeyen dosya" are all comparable to or shorter than typical row/label space; the only multi-word title ("İçe aktarma tamamlandı") is an alert title with room. ✓

`Example:` rule — `anki_content_pitch_position_desc` correctly leaves "Örnek: 0,2" as-is (sample not localized); the quoted field names ("PitchPosition", "PAOverride", "Frequency", "FrequenciesStylized", "FreqSort", "FrequencySort") are kept verbatim inside curly typographic quotes. ✓

Delta verdict: **ship after the one ⚠️** — `yomitan_auto_update_subtitle` (sen→descriptive). No ❌, no 🛑. The two Turkish-critical mechanics (no suffix on a bare placeholder; i/İ casing) are clean across all 29 keys.

---

## Delta review — 2026-07-14 sync

Scope: the 174 delta keys (170 new + 4 changed English) — game-audio recording & trim editor, translation History, Advanced LLM prompt editor, in-app updater, translation-service cells, single-app capture, the 38 `misc_*` dictionary chips.

Mechanical layer re-verified programmatically across all 174 keys: every key present, no extras; every `%1$s`/`%2$s`/`%d` present and matching EN; every `<xliff:g>` span byte-identical to EN (inner content, `id`, `example`); `\n` preserved in `floating_menu_capture_screen` ("Ekranı\nYakala"); every bare keyword literal (`{text}` `{strings}` `{N}` `{source}` `{source_code}` `{target}` `{target_code}`) byte-identical Latin and **unsuffixed**; every apostrophe `\'`-escaped (`Anki\'ye`, `GitHub\'dan` ×4, `URL\'sini`), no raw `'`; `<plurals>` = one/other. The `&amp;` absent from `update_dialog_download` is correct — TR uses "ve", not "&". **No 🛑 build-breaking issues. No ❌.**

**The two Turkish-critical mechanics are clean across all 174 keys** — see the Suffix coverage appendix below. This is why nothing reached ❌.

### Findings (delta)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| llm_prompt_row_translation_subtitle, llm_prompt_row_batch_subtitle | ⚠️ | "…çevresini saran **metin**." / "…kullandığı **metin**." | "…çevresini saran **istem**." / "…kullandığı **istem**." | **Binding-glossary violation.** The glossary requires *one noun across all `llm_prompt_*`* for "prompt". The file uses **istem** in the other 8 (`Sistem istemi`, `Çeviri istemi`, `Toplu istem`, `İstem boş olamaz`, `Bu istem çok uzun`…) and drops to **metin** ("text") in exactly the two strings that *explain what a prompt row is* — so the row titled "Çeviri istemi" is glossed as a "metin", and the user never learns the two are the same object. TR is the outlier: de/fr/es/ru all keep one terminological noun in these subtitles (Anfrage / requête / petición / Запрос). "istem" is the only choice that satisfies the glossary (which also forbids "request" → so **not** "istek"). |
| llm_prompt_fatal_missing_text, llm_prompt_fatal_missing_strings | ⚠️ | "…içermelidir — **o olmadan çevrilecek ifade** modele hiç gönderilmez." | "…içermelidir — **aksi takdirde** çevrilecek ifade modele hiç gönderilmez." | Garden path. `olmadan` is a converb and readily attaches to the following participle, so "o olmadan çevrilecek ifade" first parses as *"the phrase that will be translated **without it**"* — the opposite of a warning. The intended reading needs "o olmadan" to be a sentence adverbial. `aksi takdirde` ("otherwise") can only be sentence-level, so the ambiguity disappears; the em dash is kept. (Same class as the `crash_dialog_message` garden path in the base review.) 2 strings, one fix. |
| llm_prompt_discard_title, llm_prompt_discard_confirm | ⚠️ | "Değişiklikler **sil**insin mi?" / "Değişiklikleri **sil**" | "Değişiklikler **at**ılsın mı?" / "Değişiklikleri **at**" | **sil** is the app's committed *Delete* verb — `history_action_delete` "Sil", `pack_upgrade_button_delete` "Sil", `settings_ocr_disable_delete` "Modeli sil", `cd_delete_region`, `cd_yomitan_delete`. Nothing is *deleted* here: an unsaved edit buffer is abandoned. Reusing "sil" both collides with the glossary's Remove/Delete pair and misstates the action ("silmek" implies something persisted is destroyed). "atmak" is the idiomatic Turkish discard verb and is unused elsewhere in the file. (Avoid "Vazgeç" — it sits next to `btn_cancel` "İptal" and the two would read as the same button.) |
| tr_service_status_invalid_key | ⚠️ | "Geçersiz API **A**nahtarı" | "Geçersiz API **a**nahtarı" | Title-cases a common noun in a body-text status line. Turkish does not title-case, and the committed file already writes it lowercase everywhere in prose: `llm_backend_invalid_key_alert_title` "API anahtarı doğrulanamadı", `llm_backend_get_key_title_fmt` "…API anahtarı edinin", `llm_model_picker_fetch_failed` "API anahtarını kontrol edin", and its own delta sibling `tr_service_remove_message` "…API anahtarını siler". (Title Case is reserved in this file for *field labels* — `llm_backend_api_key_label`, `deepl_api_key_field_label` — which this is not.) Its four sibling status lines are all sentence case. |
| add_online_service_title | ⚠️ | "Çeviri **H**izmeti **E**kle" | "Çeviri hizmeti ekle" | The row `tr_service_add_online` ("Çevrimiçi çeviri hizmeti ekle") *opens the screen* whose toolbar this is — the same phrase, two capitalizations, on two surfaces the user sees back-to-back. The file's toolbar/picker titles are sentence case (`ocr_picker_title` "OCR aracını seçin", `pack_upgrade_progress_title` "Dil paketleri güncelleniyor", `lang_section_offline_models_title` "Çevrimdışı modelleri indir"); Title Case is the button/dialog family (`btn_continue`, `pack_upgrade_button_now`). Align the toolbar to the row. |
| game_audio_trim_duration | ⚠️ | "%1$s sn **seçildi** · %2$s sn **kaydedildi**" | "%1$s sn **seçili** · %2$s sn **kayıtlı**" | A status readout, not an event. `-di` announces something that *just happened* ("2,4 seconds got selected"), but this line renders continuously above the waveform **and** as the sentence-audio row title in the card editor. EN's "selected"/"recorded" are stative participles; Turkish's stative equivalents are `seçili` / `kayıtlı`. Also 4 chars shorter, which helps the row title. ("sn" itself is correct — matches the committed `settings_capture_interval_seconds_suffix`.) |
| game_audio_trim_no_audio | ⚠️ | "Ses yok" | "Ses olmadan devam et" | The only one of the trim editor's four buttons that doesn't read as an action — and **"X yok" is this file's status-line idiom**: `tr_service_status_no_internet` "İnternet yok", `tr_service_status_no_usage_today` "Bugün kullanım yok", `audio_no_results` "Sonuç yok". Beside "Seçimi kullan" / "Seçimi oynat" / "Bunun yerine metin okuma kullan", "Ses yok" reads as *"there is no sound"* (i.e. playback is broken), not as *"send the card silent"*. Avoid "Ses ekleme"/"Ses kullanma" — the negative imperative `-ma` is homographic with the verbal noun and stays ambiguous. |
| **(code, not strings)** `GameAudioTrimActivity.kt:207`, `SentenceAnkiContentFragment.kt:294` | ⚠️ | `String.format(Locale.US, "%.1f", seconds)` | `Locale.getDefault()` | Hard-codes a **period** decimal separator into the `game_audio_trim_duration` seconds value, so Turkish renders "2**.**4 sn seçildi" where it must read "2**,**4". The app's own Turkish text already uses comma decimals (`anki_content_pitch_position_desc` "Örnek: 0,2"). Cannot be fixed in `values-tr`. Affects every comma-decimal locale (tr, de, fr, es, pt-BR, ru, ar, vi) — flagging here because the value is only observable through this string. |
| misc_endearing | 💬 | "Sevecen" | "Sevgi sözü" | "Sevecen" describes a *person's disposition* (an affectionate person); the chip labels what a **word** does. "Sevgi sözü" (term of endearment) reads as a lexicographic label. |
| misc_polite | 💬 | "Kibar" | "Nezaket dili" | Breaks the parallelism of its own cluster — `misc_honorific` "Saygı dili" and `misc_humble` "Tevazu dili" are both `X dili`; "Kibar" is a bare adjective. The three render side by side on one word (JA sonkeigo/kenjougo/teineigo), where the shared shape is what makes them read as a set. |
| misc_idiomatic | 💬 | "Deyimsel" | "Deyim" | **Deyim** is the actual TDK label and is free — no `pos_*` collision (`pos_expression` "İfade", `pos_phrase` "Öbek", `pos_proverb` "Atasözü"). Also 3 chars shorter on a width-constrained chip. "Deyimsel" is a coined adjective. |
| misc_dated | 💬 | "Modası geçmiş" | "Demode" (only if truncation bites) | Largest EN→TR growth in the chip family (13 chars vs "Dated" 5) and the longest non-`yojijukugo` chip. "Modası geçmiş" is the more precise label, so keep it unless the chips actually clip — noted for the truncation ledger, not as a defect. |
| game_audio_trim_title | 💬 | "Oyun Sesini Kırp" | "Oyun sesini kırp" | Same toolbar-title casing question as `add_online_service_title`, but with no conflicting sibling to force it. Defensible either way; listed for consistency if the casing fix is applied. |

### Clean areas (delta)

**Suffix-on-placeholder — clean at all 30 contact points, zero exceptions** (see appendix). This is the finding I went looking hardest for and did not find: **no case/possessive suffix is glued to a variable placeholder anywhere in the delta.** Every `%1$s` / `%2$s` / `%d` is followed by a space and a head noun (`%1$s uygulamasını`, `%1$s modunu`, `%1$s güncellemesi`, `%d sözlük`, `%1$s sn`, `%1$s token`), a postposition (`%1$s tarafından`), a separate verb (`%1$s kaldırılsın mı`, `%1$s göstermek için`), or punctuation (`İndirme boyutu: %1$s`, `(%1$s)`). Vowel harmony cannot break for any runtime value.

**Brand suffixes on fixed spans — harmonized and escaped.** `Anki\'ye` (last vowel *i* → front → `-e`; vowel-final → buffer *y*) ✓. `GitHub\'dan` ×4 (pronounced final vowel *a* → back → `-dan`; voiced final *b* → `-dan`, not `-tan`) ✓ — the standard form in Turkish tech writing. `URL\'sini` (abbreviation takes its suffix behind an apostrophe per TDK; `sunucunuzun URL'si` + acc. `-ni`) ✓. The head-noun compounds correctly take **no** apostrophe: `PlayTranslate güncellemesi`, `PlayTranslate uygulamasının / uygulamasına` ✓ (TDK: the compound marker on the second element is not an inflectional suffix).

**`settings_yomitan_count_summary`** — correct. one/other (Turkish CLDR set), and the noun stays **singular after the numeral in both** ("1 sözlük içe aktarıldı" / "3 sözlük içe aktarıldı"). The two forms being *identical* is the correct Turkish outcome, not a copy-paste — and it matches the committed `yomitan_import_summary_count` precedent. ✓

**The 38 `misc_*` chips — the strongest part of this delta.** All four near-synonym clusters are internally distinguishable, with four (three) separate lexemes each:
- offensiveness: **Aşağılayıcı** / **Kırıcı** / **Kaba** / **Hakaret** ✓
- obsolescence: **Arkaik** / **Eskimiş** / **Modası geçmiş** / **Tarihsel** ✓
- informality: **Konuşma dili** / **Teklifsiz** / **Senli benli** / **Argo** ✓
- honorifics: **Saygı dili** / **Tevazu dili** / **Kibar** ✓

They are genuine **TDK dictionary labels**, not glosses of English — *Argo, Kaba, Mecaz, Örtmece, Yansıma, Teklifsiz, Eskimiş, Şaka yollu, Alay yollu, Çocuk dili* are all real TDK register marks. `misc_kana_only`/`misc_kanji_only` keep **kana**/**kanji** as loanwords per the glossary ✓. `misc_yojijukugo` correctly **describes** it ("Dört karakterli deyim") rather than romanizing ✓. Circumflexes are right where TDK wants them (**Resmî**, **Edebî**) — a careful-translator tell. Register and brevity match the committed `pos_*` family (single-word Turkish grammatical terms, sentence-cap); the noun/adjective mix mirrors TDK's own labels. Casing is uniformly sentence-case across all 38.

**Hard constraints, both verified against the committed file:**
- `ocr_source_label` — **mirrors `translation_source_label` exactly**. Committed: `%1$s tarafından çevrildi`. Delta: `%1$s tarafından tanındı` ✓ — identical structure, and `tanı-` ties to the app's OCR term "metin tanıma".
- **"Captured" is one verb** — `yakala-` throughout: `settings_cell_history_summary_*` "Yakalanan cümlelerin kaydı", `history_toggle_subtitle` "Yakalanan cümleleri", `history_empty_off` "…yakaladığı cümleleri", `audio_source_game_enable_hint` "…yakalamak için", `error_capture_blocked_secure` "ekran yakalamayı", matching the committed `floating_menu_capture_screen` / "Yakalama Bölgesi". No second verb introduced ✓.

**Terminology** — consistent with the committed file and the glossary: **istem** (prompt, 8/10 — see finding), **anahtar sözcük** (keyword), **Sağlayıcı** (Provider), **çeviri hizmeti** (matching the committed page title `settings_cell_translation_services` "Çeviri hizmetleri"), **kaldır/sil/temizle** correctly kept apart for Remove/Delete/Clear, **Geçmiş** (History, one noun), **kırp** + **seçim** (Trim + selection), **Oyun sesi** (reads as a noun phrase on both the pill and the section header), **LLM** kept as the Latin initialism, **güncelleme** (update) vs the committed pack **güncelleme**… — and critically, **sayaçlı** for metered (`update_dialog_metered_note`), which matches the corrected committed value in all 8 `*_metered_warning_*` strings. No `ölçülü` drift survives. **yedek** for fallback (`llm_status_low_memory_badge`) matches the committed `tr_service_offline_footer` "…yedek olarak kullanılır" ✓.

**Register** — siz throughout prose ("Tekrar deneyin", "açın", "izin verin", "girin", "gözden geçirin", "…oynadığınız"); buttons and toggle titles use the file's established bare imperative ("Kaldır", "Sıfırla", "Durdur", "Kopyala", "Tekrar dene", "Modeli sil", "Oyun sesini kaydet"); subtitles are descriptive 3rd person ("saklar", "kaydeder", "verir"). **No repeat of the `yomitan_auto_update_subtitle` sen-imperative slip** from the last delta ✓.

**i/İ casing — clean.** Sentence-initial dotted İ correct throughout (İzin, İndir, İndirme, İndirilen, İstem, İnternet argosu); dotless ı correct in Yalnızca, Başlatılıyor, Sıfırla, Kırıcı, Yansıma, Aşağılayıcı, Standart dışı, Modası geçmiş, Şaka yollu, Alay yollu. The one pre-uppercased string is correct ("UYARI:" ← uyarı, ı→I ✓), and the two runtime-uppercased headers spell correctly for the transform ("Gelişmiş LLM yapılandırması" → GELİŞMİŞ LLM YAPILANDIRMASI ✓, "Anahtar sözcükler" → ANAHTAR SÖZCÜKLER ✓). No dotless-I errors found by scan or read.

**Truncation** — low risk. `service_llm_badge` "LLM" (3) ✓; `probe_initializing` "Başlatılıyor…" (13 = EN's 13) ✓; `floating_menu_capture_screen` "Ekranı\nYakala" — `\n` intact, 6/6 balanced across two lines, and correctly inverted to object-then-verb for Turkish ✓. Longest `misc_*` chip is "Dört karakterli deyim" (21) vs EN's "Four-character compound" (22) ✓; only `misc_dated` grows materially (💬 above).

**`ör.`** is *not* a drift — the committed `hint_region_name` already uses "ör. Diyalog kutusu", and the full "Örnek:" form is reserved for the Anki `*_desc` strings that mirror EN's "Example:" ✓. Checked and dismissed.

**Naturalness** — no calques found in the new prose. `audio_source_game_ready` "Yakın zamanda oynadığınız oyundan" (avoids a stiff "son oyununuzdan"), `history_empty_none` "Satırlar çevrildikçe burada görünür" (`-dikçe` is exactly right for "as they translate"), `stream_kind_prompt_message` (correct `X için Y'den farklı çalışır` comparative), `settings_ocr_use_manga_subtitle` (semicolon improves on EN's comma splice), `update_error_signature` / `_downgrade` / `_no_space` all read natively.

**Verification note (not a finding):** `stream_kind_share_one_app` "Tek bir uygulamayı paylaş" / `stream_kind_share_entire_screen` "Tüm ekranı paylaş" are exempt per the review brief (AOSP SystemUI wording, deliberate) and are **not** flagged. Worth one device check nonetheless: Android 14's Turkish MediaProjection chooser may label the options "Tek bir uygulama" / "Ekranın tamamı" (noun phrases, no verb). If so, matching them exactly would strengthen the "name the option you just tapped" contract. I could not verify AOSP's `values-tr` from here, so no fix is proposed.

### Suffix coverage appendix (delta) — all 30 contact points

Every site in the 174 delta keys where a runtime value meets Turkish grammar. **Zero suffixes attached directly to a placeholder.**

*Head noun after the placeholder (harmony resolves on the fixed noun):*
- `floating_menu_panel_open_app` — %1$s + **uygulamasını** ✓
- `history_empty_off` — PlayTranslate + **uygulamasının** ✓
- `update_unknown_sources_message` — PlayTranslate + **uygulamasına** ✓
- `update_error_wrong_package` — PlayTranslate + **güncellemesi** ✓ (compound; correctly no apostrophe)
- `hotkey_auto_hint_title` — %1$s + **modunu** ✓ (parallel to `hotkey_auto_translation_title`)
- `game_audio_trim_duration` — %1$s + **sn**, %2$s + **sn** ✓
- `tr_service_status_usage_today_fmt` — %1$s + **token** ✓ (singular after a numeral — correct Turkish)
- `settings_yomitan_count_summary` — %d + **sözlük** in both one/other ✓

*Postposition:*
- `ocr_source_label` — %1$s + **tarafından** ✓ (mirrors `translation_source_label`)
- `llm_prompt_advisory_foreign_token` — %1$s + **bu istem tarafından** ✓ (nominative subject position)

*Separate word / verb phrase — no suffix:*
- `tr_service_remove_title_fmt` — %1$s + **kaldırılsın mı?** ✓
- `hotkey_show_hint_title` — %1$s + **göstermek için** ✓ (bare indefinite object; harmony cannot arise)
- `update_progress_title` — PlayTranslate + **güncelleniyor** ✓
- `update_error_no_space` — %1$s + **gerekiyor)** ✓
- `hotkey_auto_hint_dialog_title` — %1$s at end ✓ · `tr_service_key_tail_fmt` — %1$s at end ✓

*Colon / parentheses construction:*
- `update_dialog_size_note` — **İndirme boyutu:** %1$s ✓
- `settings_ocr_disable_manga_msg` — **(**%1$s**)** ✓

*Bare `{keyword}` literals in running prose — all followed by a space, never suffixed:*
- `llm_prompt_fatal_missing_text` **{text}** + içermelidir ✓ · `llm_prompt_fatal_missing_strings` **{strings}** + içermelidir ✓
- `llm_prompt_advisory_missing_count` **{N}** + eksik ✓ · `_missing_source` **{source}** / **{source_code}** + veya/eksik ✓ · `_missing_target` **{target}** / **{target_code}** + veya/eksik ✓

*Fixed-span brand suffixes (harmony decidable, all correct, all `\'`-escaped):*
- **Anki\'ye** (cd_add_to_anki, history_action_anki) ✓ · **GitHub\'dan** ×4 (update_error_incomplete / _signature / _verification / _wrong_package) ✓ · **URL\'sini** (llm_backend_base_url_custom_hint) ✓

### Delta verdict

**Ship after the ⚠️ set.** No 🛑, no ❌. The four Turkish-critical mechanics — suffix-on-placeholder, brand-suffix harmony, singular-noun-after-numeral plurals, i/İ casing — are clean across all 174 keys, and the `misc_*` chip family (the highest-risk group) is the best work in this delta: real TDK labels, four distinguishable clusters. The eight ⚠️ are one binding-glossary term drift (`istem` → `metin` in two subtitles), one garden-path (2 keys), one Delete/Discard verb collision (2 keys), two casing slips, two register/idiom slips in the trim editor, and one **code-side** decimal-separator bug that no locale file can fix.

---

## Delta review round 2 — 2026-07-14

Fresh independent re-derivation of the 174 delta keys after round 1's 15 corrections. Primary target: regressions introduced by the fixes.

Mechanical layer re-verified across all 174 keys: placeholder parity with EN (`%1$s`/`%2$s`/`%d`), `{keyword}` literal parity, `<xliff:g>` inner content + `id` + `example` byte-identical, every apostrophe `\'`-escaped, `\n` intact, plurals = one/other. **No 🛑.**

**Suffix audit — the primary job — PASSES.** All 20 placeholder/keyword contact points re-scanned mechanically (regex: placeholder immediately followed by a letter or apostrophe). **Zero hits.** None of the 15 edits glued a suffix to a variable. The two edits that touch a placeholder-bearing string are both safe: `game_audio_trim_duration` keeps the fixed head noun (`%1$s` + **sn** + `seçili`), and `llm_prompt_fatal_missing_text`/`_strings` keep `{text}`/`{strings}` followed by a space + `içermelidir` (bare indefinite object — the only suffix-safe construction, and correct Turkish SOV). Vowel harmony cannot break anywhere in the delta.

### Findings (round 2)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| game_audio_trim_use_tts, game_audio_trim_no_audio | ❌ | "Bunun yerine metin okuma kullan" / "Ses olmadan devam et" | "TTS kullan" / "Ses olmasın" | **Round 1 pushed the trim editor's primary button off-screen.** `activity_game_audio_trim.xml:80-116` is a fixed **horizontal LinearLayout** — `[TextButton use_tts][4dp][TextButton no_audio][Space weight=1][Button save]` — with `wrap_content` buttons, **no weights, no ellipsize, no wrap, no scroll**. AOSP `LinearLayout.measureHorizontal` gives the buttons their full desired widths, the `Space` absorbs the negative delta and clamps to 0, and everything past the parent edge is simply **clipped**. Modelled at 14sp/411dp (Pixel-class): EN row = **372dp** (fits, 39dp slack). TR row = **564dp** → `game_audio_trim_save` ("Seçimi kullan", 131dp) starts at **x=421dp on a 411dp screen: 0 of 131dp visible.** The user cannot confirm a trim. Round 1 did not cause this alone — `use_tts` at 31 chars (2× EN) was already over budget (pre-round-1 row = 468dp, save button 86/131dp visible: **clipped but still tappable**) — but the `no_audio` expansion (7→20 chars, +96dp) took it from *degraded* to *unusable*. Round 1's semantic objection to "Ses yok" was sound (it is this file's status-line idiom: `tr_service_status_no_internet` "İnternet yok", `audio_no_results` "Sonuç yok"); the replacement just cost 13 characters on the one row in the entire delta that cannot afford them. **"Ses olmasın"** (11 ch) keeps the fix — the optative `-sın` marks a *choice*, not an existential status, so it cannot read as "playback is broken" — at 9 chars less. **"TTS kullan"** mirrors pt-BR's already-sanctioned width exception ("Usar TTS"), and the TTS initialism is already committed in this file (`tts_no_engine_get_google` "Google TTS\'yi Edin", `tts_no_engine_open_settings` "TTS ayarlarını aç"). Result: **353dp — fits even a 360dp phone, and is narrower than English.** |
| misc_yojijukugo | 💬 | "Dört karakterli deyim" | "Dört karakterli kalıp" | Round 1's `misc_idiomatic` "Deyimsel" → **"Deyim"** was right (real TDK label; independently re-verified free of any `pos_*` collision — `pos_expression` "İfade", `pos_phrase` "Öbek", `pos_proverb` "Atasözü", `pos_counter` "Sayma sözcüğü"), but it made `misc_idiomatic` a **substring of `misc_yojijukugo`**. The two tags co-occur on JMdict senses (a yojijukugo is routinely also `id`), and `renderMisc` joins with " · " → "**Deyim · Dört karakterli deyim**". `.distinct()` does not catch it (the strings differ), so the echo renders. EN has no echo because it says "compound", not "idiom". **kalıp** (set phrase) is the faithful rendering of "compound", is a real lexicographic term, and breaks the repetition. Cosmetic and rare — not a blocker. |
| llm_prompt_discard_message | 💬 | "Bu istemde yaptığınız **değişiklikler** kaydedilmedi." | "Bu istemde yaptığınız **düzenlemeler** kaydedilmedi." | After round 1's sil→at fix, the discard dialog reads title "Değişiklik**ler** atılsın mı?" / message "…değişiklik**ler** kaydedilmedi." / button "Değişiklik**leri** at" — **"değişiklik" three times in one small dialog.** EN deliberately varies: *changes* / *edits* / *Discard*. "düzenleme" is already this file's word for edit (`floating_menu_edit_region` "Bölgeyi düzenle"), so this both restores EN's variation and removes the echo. No width cost — `OverlayAlert` stacks its buttons vertically (`OverlayAlert.kt:204` `orientation = VERTICAL`), so "Değişiklikleri at" (17 ch) is safe on its own full-width button. |

### The 15 round-1 edits, re-derived from scratch

**14 of 15 are correct and integrate cleanly.** Verified individually:

- **`llm_prompt_row_translation_subtitle` / `_batch_subtitle` (metin → istem)** — correct, and it **resolved a collision rather than creating one.** "metin" is this file's word for *text*, and `llm_prompt_kw_text_desc` ("Çevrilecek metin" = EN "The text to translate") uses it that way. Before the fix, the same noun named both *prompt* and *text* inside one screen. Post-fix the glossary is airtight: **"istem" = prompt in 12/12 sites** (`Sistem istemi`, `Çeviri istemi`, `Toplu istem`, `İstem boş olamaz`, `İstem {text} içermelidir` ×2, `Bu istem çok uzun`, `Bu istem kaydedilemiyor`, `Bu istemi gözden geçirin`, `Bu istemde…`, `bu istem tarafından`, + the 2 fixed subtitles), **"metin" = text in 1/1**. Zero leaks. Both new subtitles are grammatical (`-an` and `-dığı` participles with correct genitive subjects).
- **`llm_prompt_fatal_missing_text` / `_strings` (→ aksi takdirde)** — correct. `aksi takdirde` can only be sentence-level, so the `o olmadan` converb garden path is gone. `{text}`/`{strings}` remain unsuffixed and sit in canonical SOV object position; the em dash is kept (locale-exempt).
- **`llm_prompt_discard_title` / `_confirm` (sil → at)** — correct, and **the `at-` / `kapat-` collision check passes.** Swept the whole file: `at-` (discard) appears at exactly two sites (lines 776, 780); `kapat-` (turn off) at ten (`overlay_turn_off_title`, `bergamot_disable_title`, `settings_ocr_disable_manga_title`, `menu_close`, `cd_close`, …). Distinct stems, distinct surface forms (**atılsın** vs **kapatılsın**), never co-resident on a screen. Better still, the fix *inherited* the file's confirm-title grammar: `X kapatılsın mı?` / `Bu kayıt silinsin mi?` / `Tüm geçmiş temizlensin mi?` / `%1$s kaldırılsın mı?` / **`Değişiklikler atılsın mı?`** — one shared "-Ilsın mı?" template signalling *confirm dialog*, five distinct verbs signalling five distinct actions. **temizle (Clear) / sil (Delete) / kaldır (Remove) / at (Discard) / kapat (Turn off) are now cleanly separated.** Plural inanimate subject + singular verb ("Değişiklikler atılsın") is correct Turkish. "Değişiklikleri at" correctly carries its object — bare "At" would read as the noun *horse*.
- **`tr_service_status_invalid_key` / `add_online_service_title` (casing)** — both correct. `tr_service_status_invalid_key` "Geçersiz API anahtarı" now matches all four sibling status lines (sentence case). `add_online_service_title` "Çeviri hizmeti ekle" is confirmed a **MaterialToolbar title** (`activity_add_online_service.xml:21`) opened by the row `tr_service_add_online` "Çevrimiçi çeviri hizmeti ekle" (`settings_row_add.xml:36`) — same phrase, now one casing, and TR drops "Çevrimiçi" in the toolbar exactly as EN drops "Online". No ellipsis risk (19 chars on a match_parent toolbar).
- **`game_audio_trim_title` (sentence case)** — correct, and the resulting register split is **principled, not a slip**: toolbar titles name a screen with a bare imperative ("Oyun sesini kırp", "Çeviri hizmeti ekle"), while dialog/picker titles prompt the user with siz ("OCR aracını seçin"). Both conventions are internally consistent.
- **`game_audio_trim_duration` (→ seçili / kayıtlı)** — correct. The stative participles are right for a continuously-rendered readout, and safe in **both** render sites: `tvTrimDuration` in the editor and the sentence-audio row title in the card editor (`SentenceAnkiContentFragment.kt:292`). `Text.PT.RowTitle` (`styles.xml:228`) sets **no `maxLines` and no `ellipsize`**, so it wraps — and the TR string is 30 chars, identical to EN's 30. No truncation. The `%1$s` head-noun **sn** is intact.
- **`error_capture_blocked_secure` (→ yakalanan uygulama)** — correct, and the **referent is right**: `ReconcilerLiveMode.kt:354-361` fires this only after a sustained all-black frame in the single-app capture path, i.e. the app *being captured* holds `FLAG_SECURE`. EN's "this app" is genuinely ambiguous; "yakalanan uygulama" resolves it and matches its sibling `error_single_app_not_fullscreen` ("yakalanan uygulama ekranı kaplamıyor") word for word. The "yakalanan … yakalamayı" root echo is the price of the committed capture glossary (`yakala-` is the one verb, per `floating_menu_capture_screen`); considered and **dismissed** — swapping to "ekran görüntüsü" to gain euphony would fracture the glossary. No change recommended.
- **`misc_polite` (→ Nezaket dili)** — correct and an improvement. The honorific triad is now parallel — **Saygı dili / Tevazu dili / Nezaket dili** — which is what makes the three read as a set when JA sonkeigo/kenjougo/teineigo land on one word. It joins a coherent 7-member "X dili" register frame (+ Konuşma / Çocuk / Kadın / Erkek dili); all seven are distinct and each genuinely names a speech register.
- **`misc_idiomatic` (→ Deyim)** — correct (see 💬 above for the one side effect).
- **`misc_endearing` (→ Sevgi sözcüğü)** — correct. Note this **deviates from round 1's written suggestion** ("Sevgi sözü"); the applied form is the more standard collocation and is equally free of collisions. No width cost (chips wrap). Accepted as-is.

### Clean areas (round 2)

**`misc_*` — all 38 labels mutually distinct, mechanically verified.** `renderMisc` (`MiscLabels.kt:31`) calls `.distinct()`, so an accidental duplicate would silently collapse two tags into one. None do. All six near-synonym clusters remain internally separable after round 1's three edits: offensiveness (Aşağılayıcı / Kırıcı / Kaba / Hakaret / Hassas), obsolescence (Arkaik / Eskimiş / Modası geçmiş / Tarihsel), informality (Konuşma dili / Teklifsiz / Senli benli / Argo / İnternet argosu / Manga argosu), honorifics (Saygı dili / Tevazu dili / Nezaket dili / Resmî), figurative (Deyim / Mecaz / Dört karakterli deyim / Örtmece), affect (Sevgi sözcüğü / Şaka yollu / Alay yollu / Çocuk dili). The only substring overlaps are `Argo` ⊂ `İnternet argosu` / `Manga argosu` — **intentional and correct** (EN does the same), since these are specializations of slang.

**Width sweep — the whole delta, not just the chips.** Every delta string referenced from a layout was checked against its container. `activity_game_audio_trim.xml`'s action bar is the **only** hard-clip site: everything else is a `match_parent` toolbar (ellipsizes, but 16-19 chars on a full-width bar), a wrapping `TextView`, an icon `FrameLayout`/`ImageView` carrying only a content description (`history_action_*`, `tr_service_delete_cd`, `cd_choose_ocr`), or the 3-char `service_llm_badge`. Round 1 checked the `misc_*` chips for truncation and declared "low risk" — that was right for the chips and wrong for the one row that matters.

**Plurals.** `settings_yomitan_count_summary` is the delta's only `<plurals>`: one/other both "%d sözlük içe aktarıldı". Read at every band (0 / 1 / 3), the singular noun after the numeral is correct Turkish; the two forms being identical is the right outcome, not a copy-paste. `settings_yomitan_empty_summary` covers the zero case separately.

**Register / i-İ casing / brand suffixes** — re-checked, unchanged and clean. siz throughout prose; bare imperatives on buttons and toggle titles; descriptive 3rd person on subtitles. No dotless-I errors. `Anki\'ye`, `GitHub\'dan` ×4, `URL\'sini` all harmonized and escaped; head-noun compounds (`PlayTranslate güncellemesi`, `PlayTranslate uygulamasının`) correctly take no apostrophe.

**Known code defects, not re-filed** (per brief): `SentenceAnkiContentFragment.kt:294` and `GameAudioTrimActivity.kt` format seconds with `Locale.US`, so `game_audio_trim_duration` renders "2**.**4 sn seçili" where Turkish requires "2**,**4". Unfixable in `values-tr`.

### Round-2 verdict

**FIX FIRST** — one ❌. The Turkish trim editor's confirm button ("Seçimi kullan") is laid out entirely off-screen; shortening `game_audio_trim_use_tts` → "TTS kullan" and `game_audio_trim_no_audio` → "Ses olmasın" brings the row to 353dp (narrower than English) and restores it. Everything else round 1 touched is correct: the suffix audit passes with zero hits, the `at-`/`kapat-` verbs do not collide, and all 38 `misc_*` labels remain distinct. The two 💬 are polish.

**Cross-locale escalation (not a TR finding).** The same row overflows a 411dp screen in **de (572dp), fr (524dp), ru (521dp), es (469dp)** as well as tr (564dp). Only EN (372dp) and pt-BR (336dp) fit — and pt-BR fits *because* it was measured and cut. The root cause is the layout, not the translations: a fixed horizontal `LinearLayout` of `wrap_content` buttons with no weight, ellipsize, wrap, or scroll will clip its last child in any locale that runs long. Shortening strings is a mitigation; giving the row a wrapping/`FlexboxLayout`/stacked-button treatment is the cure.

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
| `settings_ocr_note_mlkit` | ⚠️ | "Metni yoğun ekranlarda bile hızlı" | "Metni yoğun ekranlarda bile yavaşlamaz" | The English comment forbids reusing the literal Fast tier label; the first pass reused «hızlı», the same word as `ocr_label_paddle_fast`, so the two rows read as the same tier sitting side by side in one list. |

### Clean areas (delta) — checked, no findings

**No suffix is attached to any placeholder** anywhere in the delta — vowel harmony is never guessed. `settings_ocr_footer_guidance` uses a free-standing head word (“`%1$s`” etiketli motor), `image_import_no_text` and `camera_snapshot_no_text` suffix the head noun instead (`%1$s` metni algılanmadı, mirroring the committed `status_no_text`), `settings_support_check_updates_subtitle` uses a colon frame, and `update_none_message` leaves both spans bare. i/ı are spelled for runtime uppercasing (`capture_show_on_screen` → EKRANDA GÖSTER carries no dotted-i hazard). Both plural categories take the singular noun after the numeral, which is correct Turkish, matching `yomitan_import_summary_count`. **motor** for engine matches Android's Turkish for a pluggable engine and stays clear of **araç** (tool) and **model** — all three meet in `settings_ocr_delete_camera_import_note`. anlık görüntü for the camera freeze-frame stays distinct from ekran görüntüsü (`anki_group_screenshot`). `hotkey_capture_screen_dialog_title` (Ekranı Yakala) matches `floating_menu_capture_screen`'s wording. siz-level imperatives throughout.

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

## Delta review 2026-08-04 (8 keys: one-tap card toasts, first-field guard, hide-translations toggle, waveform zoom hint)

Scope: the eight keys added since the 2026-07-25 sync — `card_words_in_sentence`,
`anki_added_sentence_success`, `anki_added_word_success`, `game_audio_zoom_hint`,
`anki_first_field_unmapped`, `anki_first_field_empty`,
`history_hide_translations_toggle_title`, `history_hide_translations_toggle_subtitle`.
Reviewed independently of the translator, against `values/strings.xml` and its
per-string comments, plus the surrounding Turkish for terminology and register.

Mechanical layer verified programmatically over the eight keys: each name present
exactly once and matching EN; placeholder multisets identical (`%1$s` in the two
first-field strings, none elsewhere); every `<xliff:g>` span byte-identical to EN
including `id` and `example` (`brand_anki`/`Anki`, `field_name`/`Key`); `<b>`, `\n`,
`\{ \}`, `&lt;/&gt;/&amp;` counts match; the “ ” pairs in both first-field strings
preserved 1:1; every apostrophe escaped (`Anki\'ye` ×2, `Anki\'nin`) with no raw `'`
or `"` outside markup; brand name untranslated and untouched inside its span.
**No 🛑 build-breaking issues.**

### Findings (delta)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| `game_audio_zoom_hint` | ⚠️ | "Daha fazla veya daha az ses görmek için iki parmağınızla sıkıştırın" | "Daha fazla veya daha az ses görmek için parmaklarınızı yaklaştırıp uzaklaştırın" | **sıkıştır-** is not how Android speaks about pinch in Turkish (Google's TR describes the finger movement — *parmaklarınızı yaklaştırın / uzaklaştırın* — rather than naming the gesture), and it re-opens the misreading the translator worked to close: **ses sıkıştırma** is the standard Turkish term for *audio compression*, so a caption that already contains «ses» and ends in «sıkıştırın» offers "compress the audio" as a live parse. The suggestion also restores EN's two-way gesture ("more **or less**"), which a bare *sıkıştırın* (squeeze inward) drops. Length 79 vs 67 — still inside the shipped band for this caption (ru 68, de 82). |
| `anki_first_field_unmapped` | 💬 | "Anki\'nin notu tanımlayabilmesi için “%1$s” alanına bir değer eşleyin." | "Anki\'nin notu tanıması için “%1$s” alanına bir değer eşleyin." | This is the one string in the delta with a hard render budget: it is a `Toast.LENGTH_LONG` (`AnkiSendDispatch.kt:218`) and Android 12+ clamps toasts to two lines, which is why EN is deliberately terse. With the `example` value it is 68 chars — the longest of all twelve locales (pt-BR 66, es 64, de 62, EN 51) — and `%1$s` is a user-defined field name that can be far longer than "Key". Dropping the ability suffix (`tanıması` for `tanımlayabilmesi`) buys 8 chars with no loss of meaning. Optional: the current text is only 2 chars over pt-BR, which shipped. |
| `anki_first_field_empty` | 💬 | "…Anki, notu tanımlamak için ilk alanı kullanır; bu nedenle **bu alanın** her kartta bir değeri olmalıdır." | "…Anki, notu tanımlamak için ilk alanı kullanır; bu nedenle her kartta bir değeri olmalıdır." | The sentence already opens with «Bu kartta»; «bu nedenle bu alanın» stacks two more demonstratives into one clause. Dropping «bu alanın» leaves `değeri` bound to «ilk alanı» — the only candidate antecedent — so nothing becomes ambiguous, and the alert reads less legalistic. Pure polish; the current text is correct. |

### Clean areas (delta) — checked, no findings

**`card_words_in_sentence` — the dotted-i claim holds, character by character.**
"Cümlede geçen sözcükler" is `C ü m l e d e / g e ç e n / s ö z c ü k l e r`: no `i`,
no `ı`, and the three non-ASCII letters it does carry (ü, ç, ö) case identically under
Turkish and locale-blind rules, so the CSS produces **CÜMLEDE GEÇEN SÖZCÜKLER** either
way. The hazard is real, not theoretical: the header is emitted into
`<div class="gl-section">` (`PtNoteBuilder.kt:138`) and both stylers give that class
`text-transform:uppercase` (`PtCardTemplates.kt:132`, `AnkiHtmlStylers.kt:164`), with
no Kotlin-side uppercasing anywhere (asserted in `SentenceAnkiHtmlBuilderTest.kt:683`).
The obvious sibling-shaped rendering — *Cümledeki sözcükler*, patterned on
`anki_group_words_count` "Karttaki sözcükler" — would have come out **CÜMLEDEKI**, so
the departure from the `-deki` pattern is the correct call, not drift. It also costs
nothing in naturalness: *cümlede geçen* is ordinary Turkish for "occurring in the
sentence" and reads better as a card header than the flat locative would. Worth noting
that `anki_group_words_count` is an in-app Compose label, not card HTML, so it is under
no such constraint and the two strings are free to diverge.

**One-tap toasts.** `anki_added_sentence_success` / `anki_added_word_success` keep the
committed toast frame from `anki_added_no_audio` (`Anki\'ye eklendi`) and simply front
the card shape, exactly as EN does. The shape names are the file's own:
**Cümle kartı** / **Sözcük kartı** reuse `anki_mode_sentence` (Cümle) and
`anki_mode_word` (Sözcük) verbatim, so the toast names the silently-applied mode in the
same words the picker uses — which is the whole point of these two strings. Both land at
27 chars, identical to EN, so the two-line toast clamp is not in play. **sözcük** (never
*kelime*) is consistent with `section_words`, `anki_group_words_count` and
`anki_words_helper`.

**"not" for Anki's *note* — correct and consistently applied.** *Not* is Anki's and
AnkiDroid's own Turkish term for a note, so a user who reads the toast and then opens
AnkiDroid sees the same word. The generic-Turkish ambiguity (grade / memo) is defused by
grammar in both strings: *Anki* is the genitive subject in `anki_first_field_unmapped`
("**Anki\'nin** notu tanımlayabilmesi için") and the sentence subject in
`anki_first_field_empty` ("**Anki**, notu tanımlamak için…"), so *not* never appears
un-anchored. Both use the identical accusative *notu*. The apparent split with the app's
**kart türü** (`anki_card_type_*`, `anki_field_mapping_unconfigured`) is inherited from
English, which likewise says "card type" in the picker and "note" only here — TR mirrors
the source rather than inventing a divergence.

**tanımla- for "identify"** was checked rather than assumed: *tanımlamak* carries the
"identify" sense in Turkish technical writing (whence **tanımlayıcı** = identifier), so
"Anki\'nin notu tanımlayabilmesi" is not the "define the note" misreading it might look
like at first glance. Left as-is. Likewise **eşle-** for *map* matches the file's
established `anki_card_type_edit_mapping_row_label` ("Alan eşlemesini düzenle").

**Surfaces read before judging length.** `anki_first_field_unmapped` is a toast
(clamped — see the finding); `anki_first_field_empty` is the body of an
`AnkiSendResult.Failed` alert (`AnkiSendDispatch.kt:270`, `:303`), where 127 chars is
comfortably fine and the fuller explanation is appropriate. `game_audio_zoom_hint` is a
wrapping caption, so its 67 chars are a wording question, not a truncation one.

**History toggle — register matches the file's actual split.**
`history_hide_translations_toggle_title` "Çevirileri gizle" uses the bare-stem verbal
title that every sibling toggle uses (`history_toggle_title` "Metin geçmişini tut",
`history_capture_image_toggle_title` "Yakalama görüntülerini kaydet",
`anki_game_audio_row_title` "Oyun sesini kaydet"), so it is consistent, not an
informal-imperative slip. The subtitle's two halves are deliberately different moods and
both are right: descriptive 3rd-person **gösterir** for what the setting does, matching
`history_toggle_subtitle` (kaydeder) and `history_capture_image_toggle_subtitle`
(saklar); polite siz **dokunun** for the instruction, matching `anki_words_helper`
("bir sözcüğe dokunun") and `overlay_icon_gesture_drag`. Terminology is on-file:
**satır** for row (`history_empty_none`, `history_clear_confirm_message`), **yakalanan
metin** carrying over `history_toggle_subtitle`'s *Yakalanan cümleleri*. The cataphoric
possessive ("Çevirisini görmek için bir satıra dokunun") is standard Turkish UI phrasing
— purpose clause first, referent after — not a dangling reference. EN's promise that
nothing is lost survives intact, and at 77 chars it sits mid-pack (fr 78, ru 78, de 87).

**`game_audio_zoom_hint`'s "görmek" is the right instinct and the suggested fix keeps
it.** Without it, "daha fazla veya daha az ses" reads as *more or less volume*, which is
the one wrong idea this caption must not plant; *ses görmek* is mildly odd literally, but
EN's "show more or less audio" is equally odd literally, and the odd reading here is
harmless while the volume reading is not. Only the gesture verb is at issue.
**parmağınızla / parmaklarınızı** are correctly siz-level possessive.

**Out of scope, flagged not filed:** the same card CSS that uppercases
`card_words_in_sentence` also uppercases the POS headers (`gl-pos-h`,
`AnkiHtmlStylers.kt:156`/`PtCardTemplates.kt:126`), and production passes
`Context::localizePos` into the builder — so `pos_noun` "İsim" and `pos_verb` "Fiil"
would render **İSIM** and **FIIL** under the same locale-blind rule that this delta was
careful about. That is a pre-existing condition of keys outside these eight (and the
export-vs-preview path was not traced here), so it is recorded, not filed as a finding
against this delta.

### Suffix coverage appendix — the eight keys

Every suffix contact point, with real runtime values substituted. **No suffix in this
delta attaches to a free-form placeholder.**

| key | contact point | resolution |
|---|---|---|
| `card_words_in_sentence` | none (no placeholder) | Locative `Cümle+de` on a fixed noun. Front-unrounded harmony from *e* → `-de`, unvoiced-consonant rule not triggered. ✓ |
| `anki_added_sentence_success` | `</xliff:g>\'ye` | Dative on the **brand**, whose value is the literal string "Anki" and never runtime-variable, so harmony is knowable. Final vowel *i* (front, unrounded) → `-e`; vowel-final stem → buffer *y*: **Anki\'ye**. Suffix sits outside the span; span inner text untouched. Matches `anki_added_no_audio`, `history_action_anki`. ✓ |
| `anki_added_word_success` | `</xliff:g>\'ye` | Identical to the above. ✓ |
| `game_audio_zoom_hint` | none (no placeholder) | `parmak+ınız+la` — 2pl possessive + instrumental on a fixed noun, back harmony throughout. ✓ |
| `anki_first_field_unmapped` | `%1$s` → `” alanına` | The placeholder is closed by `”` and every suffix lands on the head noun **alan**: `alan + ı + na` → **alanına** (back harmony from *a*; possessive *-ı* then dative *-na*). Substituting real field names changes nothing: “Key” alanına ✓, “Kelime” alanına ✓, “Word Audio” alanına ✓, “語彙” alanına ✓. |
| `anki_first_field_unmapped` | `</xliff:g>\'nin` | Genitive on the brand: vowel-final → *-nin*, front-unrounded harmony from *i* → **Anki\'nin**. ✓ |
| `anki_first_field_empty` | `%1$s` → `” alanı boş` | Same head-noun strategy in the nominative: `alan + ı` → **alanı**. “Key” alanı boş ✓, “Kelime” alanı boş ✓. Later in the same string `ilk alanı` (accusative) and `bu alanın … değeri` (genitive + 3sg possessive) are both on fixed nouns. ✓ |
| `history_hide_translations_toggle_title` | none | `Çeviri+ler+i` accusative plural on a fixed noun, front harmony. ✓ |
| `history_hide_translations_toggle_subtitle` | none | `metn+i` (accusative with regular vowel drop — *metin* → *metni*, correct), `satır+a` (dative, back harmony), `Çeviri+si+ni` (3sg possessive + accusative). ✓ |

### Verdict

**PASS with one ⚠️.** The mechanical layer is clean. The dotted-i avoidance in
`card_words_in_sentence` is verified and well-judged, the brand suffixes are correctly
harmonized and escaped, no suffix touches a free-form placeholder anywhere in the delta,
and the register split across the History toggle matches the file's own precedent. The
single ⚠️ is `game_audio_zoom_hint`'s pinch verb; the two 💬 are optional polish.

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
| yomitan_update_repair_message | 💬 | «… uygulamanın bu sürümüyle **çalışmak için** yeniden indirilmelidir.» | «… uygulamanın bu sürümüyle **çalışabilmesi için** yeniden indirilmelidir.» | The bare -mak için infinitive requires the purpose clause to share the main clause's subject, which technically holds (veriler … çalışmak) but reads as a stated intention rather than a capability. EN is "**to work with** this version", i.e. so that it *can* work; the -Abilme + possessive gerund is the idiomatic Turkish for that, and it also removes the momentary garden-path where «uygulamanın» looks like the subject of çalışmak. |

### Clean areas (delta) — checked, no findings

**No suffix is ever attached to a placeholder.** This is the file's hard Turkish rule, and
the delta respects it everywhere: «%1$s sözlüğü», «%1$s sözlüğünün verileri», «%1$s sözlüğü
en son sürümde», «%1$s sözlüğü artık güncel» all hang the case and possessive marking on
the head noun *sözlük*, whose vowel harmony is known. «%2$s sürümüne» likewise suffixes
*sürüm*, not the revision string. A dictionary title can be «JMdict», «Jitendex.org» or
«JMnedict [2026-08-13]» — none of those has predictable harmony, and none has to.

**i / İ casing.** «Klasik», «İndir»-family forms and «denetle» are spelled with the correct
dotted/dotless letters; nothing in the delta is pre-uppercased, so the runtime uppercasing
in label views cannot produce an İSIM/FIIL-class defect here.

**Update vocabulary reused from the app updater.** «Güncelleme mevcut» and «Güncellemeler
denetlenemedi» are byte-identical to `update_dialog_title` / `update_check_failed_title`,
and the whole family stays on **denetle** rather than mixing in kontrol et;
`yomitan_update_check_failed_message` follows `yomitan_download_error_message`'s
«Bağlantınızı kontrol edip tekrar deneyin»; `yomitan_update_scan_active_message` closes
with `anki_models_unavailable`'s «Birazdan tekrar deneyin»; «Güncellemeler denetleniyor»
matches `update_progress_verifying` «Doğrulanıyor…»; «arka planda» matches
`onboarding_notif_row_silent_sub`.

**«Kaynak dil» is the file's own term**, from `llm_prompt_kw_source_desc` («Kaynak dilin
İngilizce adı»), and distinct from «Oyun Dili» (`pack_upgrade_label_source`).

**Register.** siz-level imperatives throughout («deneyin», «kapatın», «kontrol edip»); the
row and button labels take the short imperative/noun form («Güncelle», «Yeniden indir»,
«Güncellemeleri denetle»), matching the file.

**«artık güncel» carries EN's "now"**, keeping the success alert distinct from the
no-update alert.

### Verdict

**PASS after fix.** One 💬, no ⚠️/❌/🛑. The usual Turkish failure mode in this app — a
case suffix landing on a runtime value — does not occur anywhere in the delta.

### Delta review round 2 — 2026-08-19 (`lang_pick_any` read against the render code)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| lang_pick_any | ⚠️ | «Tüm diller» | «Herhangi bir dil» | The pinned wildcard row shared its root with `lang_section_all`: «Tüm diller» sat two rows above a header reading «Tümü», so it read as a shortcut into the full list rather than "no language restriction". «Herhangi bir dil» is the ordinary Turkish wildcard and is lexically distinct in both slots. No suffix contact with any placeholder, so the change is free of harmony risk. |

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

**PASS after fixes.** One ⚠️ (round 2) and one 💬 (round 1). The Turkish-specific hazard —
a case suffix landing on a runtime value — remains absent from the whole delta.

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

One ⚠️, applied.

| name | severity | current (was) | applied | note |
|---|---|---|---|---|
| settings_debug_force_mmap_weights | ⚠️ | 「mmap ile ağırlık yüklemeyi zorla…」 | 「Ağırlık yüklemeyi mmap ile zorla…」 | The row title opened on a lowercase Latin literal. Capitalising it to *Mmap* would be wrong — it is a C function name — so the fix reorders instead, putting the object first and leaving mmap mid-sentence where its case is unremarkable. Turkish word order (object · instrument · verb) is unchanged and idiomatic. |

### Clean areas (delta) — checked, no findings

**No suffix is attached to a placeholder.** Both AnkiDroid references take the head-noun
construction — «AnkiDroid uygulamasına gönderilemeyecek», «AnkiDroid uygulamasının kabul
edemeyeceği» — which is exactly what the committed `anki_send_failed_message` already does
(«AnkiDroid uygulamasının çalıştığından emin olun»). The one brand suffix in the delta is
on the fixed name in the toast and uses the escaped apostrophe: «Anki\'ye eklendi», byte-
identical to `anki_added_no_audio`'s opening.

**Passive confirm question.** «…kaydedilsin mi?» matches `llm_prompt_discard_title`
«Değişiklikler atılsın mı?» and `bergamot_disable_title` «Firefox Translations kapatılsın
mı?» — the file's established shape for a yes/no dialog.

**Terminology.** kart (card), tanım (definitions), sözlük (dictionary), «düz metin» for
plain text — the last from `yomitan_styling_subtitle`'s «her zaman düz metin kullanmak
için». sözcük and cümle in the advice match `anki_mode_word` «Sözcük» and
`anki_mode_sentence` «Cümle». «cihaz üzerindeki» for on-device comes from
`llm_prompt_row_system_subtitle` «Bulut ve cihaz üzerindeki LLM çevirmenlerine».

**Casing.** No word is pre-uppercased; ı/i are spelled correctly throughout (kısaltmayı,
sığsın, Ağırlık, Kısa metinler). sadeleştir- is one stem across all four oversize strings.

**Register.** siz-level imperatives in the advice («…deneyin»), matching
`anki_send_failed_message` «…emin olun, ardından tekrar deneyin».

### Verdict

**PASS after fix.** One ⚠️, corrected. The locale's two standing hazards — suffixes on
placeholders and i/İ casing — were both checked string by string and neither is
present.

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

**Siblings, one term swapped.** «Satır içi pinyini aç/kapat» mirrors «Satır içi
furiganayı aç/kapat», the accusative -i by harmony on pinyin (no placeholder to suffix).

**The ⋯.** «Diğer işlemler»: işlem is the file's word (`tr_service_remove_message` «Bu
işlem…»).

**Row names.** «Sesli oku» and «Metni düzenle» keep the plain-imperative button form of
`label_edit` «Düzenle» and `cd_read_original_aloud`. No pre-uppercased ı/i.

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
| translation_error_discard_card_message | 💬 | …bu kartı kaybedersiniz ve kartı yeni bir… | …bu kartı kaybedersiniz ve onu yeni bir… | kartı twice. |

### Clean areas (delta) — checked, no findings

**No suffix on a placeholder.** The pill is «Oyun dili: %1$s» (colon); service names end
at a colon; the helper says «%1$s simgesine», so the suffix sits on the head noun.

**Gestures.** Verbal nouns (Sürükleme / Basılı tutma / Dokunma), so the alert can say
«basılı tutma veya dokunma hareketine atayın». The ALL CAPS headers rely on Android's
locale-aware uppercasing (BASILI TUTMA).

**Terms.** Reused: Hızlı menü, Oyun dilini değiştir, Ekranı yakala, otomatik çeviri,
Çevrilemedi, geçersiz API anahtarı, kota doldu, bakiye, DENEYSEL., atılsın mı?, Yer
paylaşımı. siz register.

### Verdict (round 1)

1 💬, to apply.

### Round 2 (2026-09-29), after applying round 1

Round-1 fix present: «…bu kartı kaybedersiniz ve onu yeni bir…». Mechanical layer re-run after the fixes: 0 problems; analyzer `missing=0 orphan=0 modified=0`; `:app:processDebugResources` BUILD SUCCESSFUL. Every screen of the delta was re-read in full, not only the changed keys.

No new findings.

**Verdict (round 2):** **PASS.**

## Delta review 2026-10-07 (41 keys + 2 orphans: bug-report email, Support rows, kill notice, Fix disappearing icon page)

Mechanical layer verified: `python3 PKT/../tools/mech_check.py PKT/../keys.txt tr` reports
`checked 1 locales x 41 keys; problems: 0` (every key present; `<xliff:g>` spans and
`%1$s` byte-identical to EN; `\n` count matches in the email body; no unescaped `'`/`"`, no
stray tags, no double spaces). `python3 scripts/l10n_diff.py --locale
app/src/main/res/values-tr/strings.xml` reports `values-tr missing=0 orphan=0 modified=0`,
"in sync". The two orphans (`settings_debug_export_logs_title`, `_subtitle`) are gone,
`settings_debug_export_logs_subject` stays; no duplicate `name=`; the file parses.
**No 🛑 build-breaking issues.**

**Render code read before reviewing.**
- `MainActivity.maybeShowKillNotice`: the message is one of the three bodies, plus `' '` and
  `kill_notice_restored` only when `activeOverlayUi?.hasAnyFloatingIcon` (an icon is on
  screen). It is an `OverlayAlert` with See options (accent) above Not now.
- `settings_row_hub.xml`: the summary is `singleLine` + `ellipsize="end"`, titles wrap.
  `KeepRunningActivity` puts the same two Report a bug strings in a wrapping
  `settings_row_link`, and sets each card's title and line with `setText` (no format
  arguments; the app-name span renders its literal text). Xiaomi's battery card reuses
  `keep_running_battery_line`; the stuck accessibility card pairs `a11y_stuck_title` with
  the restart line.
- `LogExporter.emailFiles`: when no email app resolves, it shows the LENGTH_LONG toast
  `email_no_app_fallback` (with `SUPPORT_EMAIL`), then `shareFiles`, whose chooser is
  `share_chooser_share_logs` («Günlükleri paylaş»).

### Findings (delta, round 1)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| kill_notice_restored | ⚠️ | Şu anda yeniden açık. | Simge şu anda yeniden ekranda. | Turkish drops the subject, and a dropped subject continues the previous one. After `kill_notice_body_other` ends «Bazı telefonlar bunu pil tasarrufu için yapar.», this reads as "they (the phones) are on again"; English's singular "It" rules the phones out, and Turkish has no such cue. Naming the icon, which is what the code checks, reads right after all three bodies («Uygulama şu anda yeniden açık.» would also work). |
| settings_support_keep_running_subtitle | 💬 | <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> uygulaması kapatılmasın | <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> kapatılmasın | The jussive reads naturally as a subtitle: Turkish settings state a wanted state this way («… açık kalsın»), and it keeps the mechanism (being closed). But the negation comes at the end of the verb, and that is the part a 360 dp phone clips: at 216 dp the row shows «PlayTranslate uygulaması kapatılm…». A bare brand needs no head noun in the nominative (as in «PlayTranslate açıkken durduruldu»); at 157 dp it fits every width. |
| keep_running_battery_line | 💬 | Bu ayar yapılmazsa telefonunuz, kullanırken <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> uygulamasını kapatabilir. | Bu ayar yapılmazsa telefonunuz, siz kullanırken <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> uygulamasını kapatabilir. | A -ken clause with no subject of its own takes the main clause's subject, so «telefonunuz, kullanırken» says the phone is the one using it (the textbook converb slip). Readers recover the meaning; «siz» removes the slip. This line also sits under the Xiaomi battery card. |
| keep_running_oppo_auto_launch_line, keep_running_vivo_autostart_line | 💬 | Bunlara izin verilmezse telefon, <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> uygulamasından çıktıktan kısa süre sonra uygulamayı kapatır. | Bunlara izin verilmezse telefon, siz <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> uygulamasından çıktıktan kısa süre sonra uygulamayı kapatır. | The same slip: «telefon, … uygulamasından çıktıktan» means after the phone leaves the app. Keep the two lines byte-identical. |
| keep_running_xiaomi_lock_line | 💬 | Son uygulamaları açın, <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> kartını basılı tutun ve kilide dokunun. Bellek temizliği kilitli uygulamaları atlar. | Son uygulamalar ekranını açın, <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> kartını basılı tutun ve kilide dokunun. Bellek temizliği kilitli uygulamaları atlar. | With the accusative on the label, «Son uygulamaları açın» reads as "open your recent apps", while the card's own title says «Son uygulamalar ekranında». This uses one name for Recents within the card. |
| keep_running_huawei_close_after_lock_line | 💬 | Pil ayarları → Diğer pil ayarları bölümündedir. Kapatılmazsa <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> ekran her kilitlendiğinde kapanır. | Pil → Diğer pil ayarları bölümündedir. Bu seçenek devre dışı bırakılmazsa <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g>, ekran her kilitlendiğinde kapanır. | Huawei Turkey prints «Ayarlar > Pil > Diğer pil ayarları» (official, tr-tr00428704), so the path's first label is «Pil». «Kapatılmazsa … kapanır» puts "turn off" right beside "closes", although the title already chose «devre dışı bırak»; the comma stops «PlayTranslate ekran» reading as one noun. This is moot if the card is dropped (known issue 1). |

### Clean areas (delta) — checked, no findings

**The kill notice, read as a set.** The title «Android, PlayTranslate uygulamasını kapattı»
has a comma after the subject, which keeps «Android PlayTranslate» from reading as one noun.
All three bodies read naturally and keep the attribution where English puts it: «Belleği
azalan telefonunuz» (memory), «Telefonunuz» (other), and «PlayTranslate açıkken durduruldu.
Uygulamayı kendiniz durdurmadıysanız … durdurmuş olabilir.» (stopped), which leaves the
attribution to the user. That body says «durduruldu», not AOSP's «Durmaya zorla», because
English says "was stopped". «Kayan simgenin kaybolmasının nedeni budur» is a little formal
but natural. I read the restored sentence after each body (finding above). The buttons are
«Seçenekleri gör» and «Şimdi değil», the latter identical to `btn_not_now`.

**The Support card in order.** The rows are «Güncellemeleri denetle / Geçerli sürüm: 3.3.0»,
«Discord'a Katıl», «Kaybolan simgeyi düzelt / … kapatılmasın», «Hata bildir / Günlükleri
desteğe e-postayla gönderin. Paylaşmak için basılı tutun.» and «PlayTranslate'i Destekle».
The new titles use sentence case, like «Güncellemeleri denetle» and Android. The capitalized
verbs in «Katıl» and «Destekle» predate this delta. In the Report a bug subtitle, the tap
clause is 228 dp and fits 249. What the row shows: at 216 dp «Günlükleri desteğe e-postayla
gönd…», at 249 dp «…gönderin. P…», at 267 dp «…gönderin. Payl…». The whole string is 388 dp
against English's 256, for a reason: Turkish needs «e-postayla gönderin» for "email", and
«Paylaşmak için basılı tutun» is the file's hold phrase. «destek ekibine» would push the tap
clause past 249 dp, so «desteğe» is the right call. Dropping "instead" loses nothing.

**The Fix disappearing icon page.** The toolbar title is 237 dp of about 272, and it is
byte-identical to the Support row title. The intro is natural, and «oyun oynarken» needs no
subject. Card titles are bare imperatives, like the file's «Hızlı Ayarlar kutucuğu ekle»;
card lines use siz. The stuck card's restart line reuses `a11y_stuck_message` word for word
under `a11y_stuck_title`. In the empty label, «hata bildirin» matches the row title «Hata
bildir». «yeniden oluşturun» is the file's word for reproduce («Yeniden oluşturma adımları»
in `crash_email_body`), and the «Sorun … sorunu» repetition is acceptable. The Report a bug
row under it carries the same two strings, and here the subtitle wraps.

**The email flow.** The chooser titles «Çökme raporunu gönder» and «Hata raporunu gönder» are
parallel bare imperatives, like «Günlükleri paylaş». The subject mirrors
`crash_email_subject`, and the body is natural («… ektedir»). The toast's «E-posta uygulaması
yok.» departs from the file's «… bulunamadı», used in 7 strings. But at 296 dp «bulunamadı»
pushes the address onto a third line, which the toast drops, so «yok» is the right trade. As
written, the toast wraps to 2 lines at both 296 and 320 dp, with the address whole on line 2.
The colon puts no suffix on the address. The share sheet «Günlükleri paylaş» follows.

**Same words for the same thing.** The page title is the Support row title. «hata bildirin»
matches «Hata bildir». The battery line («Bu ayar yapılmazsa …») works under both «Pil
kullanımını “Kısıtlanmamış” olarak ayarla» and Xiaomi's «Pil tasarrufunu “Kısıtlama yok”
olarak ayarla». The OPPO and vivo lines are byte-identical. «bellek temizliği» appears twice,
the same both times. Xiaomi, OPPO and vivo all use «Otomatik başlatma», while Huawei keeps its
own «Oto-başlatma». Reused precedents: günlük(ler), kayan simge, basılı tutun, açık(ken),
«Hızlı Ayarlar kutucuğu ekle», «Şimdi değil», «hizmeti kapatıp yeniden açın», and «pil
tasarrufunu “Kısıtlama yok” olarak ayarlayın».

**Platform labels.** AOSP tr «Kısıtlanmamış» is exact. «Pil kullanımını» follows English's
generic "battery usage"; the AOSP entry reads «Uygulamaların pil kullanımı», but the card
opens the system dialog «Uygulama arka planda çalışmaya devam etsin mi?» directly. Samsung
Turkey's official labels are all exact: Cihaz bakımı → Pil → Arka plan kullanım sınırları,
“Hiç oto. uykuya geçirilmeyen uygulamalar” (with Samsung's own «oto.»), and uyku modundaki
uygulamalar. Huawei Turkey's official labels are exact too: Uygulama başlatma, Oto-başlatma,
İkincil başlatma, Arka planda çalışma. «Diğer pil ayarları» is now verified on Huawei
Turkey's own page, which also has no close-after-lock option (known issue 1 holds in
Turkish). «manuel olarak yönet» stays unverified: Huawei has no Turkish copy of the page
that shows the Manage manually pop-up. Xiaomi has secondary sources only: HyperOS «Arka Plan
Otomatik Başlatma», MIUI «Uygulama Pil Tasarrufu» and «Son uygulamalar»; «Kısıtlama yok» is
unverified. The delta reuses the reviewed `a11y_stuck_message_xiaomi`, which is right until
a device shows otherwise. I found no Turkish source for OPPO or vivo; their labels are
literal renderings and unverified. The Huawei close-after-lock label is a translation, since
no current Huawei label exists.

**Suffix coverage, all 19 spans.** No suffix touches the app-name span, the version or the
address. Most of the 17 app-name spans take the head noun «uygulaması / uygulamasını /
uygulamasından» (subtitle, kill title, intro, battery, accessibility, tile, Xiaomi
autostart, Xiaomi lock title, OPPO, vivo). The others: «kartını» in the Xiaomi lock line,
the postposition «için» on the Huawei App launch line, and a bare nominative subject
(«PlayTranslate açıkken» in the three bodies, and the Huawei close-after-lock line). In the
subject line the name and version take no suffix («v» before the version), and the toast
puts the address after a colon. «Android,» and «Xiaomi,» are bare subjects as well.

**Casing, quotes, register.** «İkincil» and «Kısıtlanmamış» are spelled right, and nothing
is pre-uppercased. Every quoted label uses “ ” (U+201C/U+201D). Every body uses siz; titles,
buttons and chooser titles are bare imperatives, like their neighbours.

### Verdict (round 1)

1 ⚠️ and 5 💬 (6 keys); no ❌, no 🛑. To apply: `kill_notice_restored` (⚠️);
`settings_support_keep_running_subtitle`, `keep_running_battery_line`,
`keep_running_oppo_auto_launch_line` + `keep_running_vivo_autostart_line`,
`keep_running_xiaomi_lock_line` and `keep_running_huawei_close_after_lock_line` (💬). The
other 34 keys pass as they are.

## Follow-up review 2026-10-07, round 1 (15 keys after the Fix disappearing icon rewrite, plus the final review of the first pass's 41 keys)

Mechanical layer: `python3 TOOLS/mech_check.py F2/keys2.txt tr` reports `checked 1 locales x
15 keys; problems: 0`, and `python3 TOOLS/mech_check.py …/scratchpad/keys.txt tr` reports
`checked 1 locales x 39 keys; problems: 0` (every key present; `<xliff:g>` spans and
placeholders byte-identical to EN, both `app_name` and `app_name2` in the three two-span lines;
`\n` counts match; no unescaped `'`/`"`, no stray tags, no double spaces).
`python3 scripts/l10n_diff.py --locale app/src/main/res/values-tr/strings.xml` reports
`values-tr missing=0 orphan=0 modified=0`, "in sync". The four keys English removed
(`restricted_settings_title`, `restricted_settings_message`,
`keep_running_huawei_close_after_lock_title`, `_line`) are gone; no duplicate `name=`; the
file parses.
**No 🛑 build-breaking issues.**

**Render code read before reviewing.**
- `AccessibilityHelp.withRestrictedSettingsStep` appends the addendum as `message + "\n\n" +
  step`, on Android 13+ only, in `MainActivity.showAccessibilityDialog`,
  `SettingsRenderer.showOverlayIconA11yAlert` (both system AlertDialogs),
  `showAccessibilityRequiredAlert` (the 280 dp OverlayAlert, three messages) and
  `KeepRunningActivity.lineOf` for the accessibility card (not when the service is stuck).
  `SettingsRenderer.showA11yStuckAlert` builds the stuck alert as `a11y_stuck_message` plus,
  when `Build.MANUFACTURER` is Xiaomi, `"\n\n"` and `a11y_stuck_message_xiaomi`; no addendum.
- `KeepRunningActivity.openFirst`: when no candidate screen launches, the LENGTH_LONG toast
  `keep_running_screen_unavailable`, then `startActivity(appDetails)`, so App info is what
  the user sees while the toast is up. Each card is `setText(title)` + `text = line`, with
  no format arguments; the Xiaomi battery card now has its own line and opens
  `HiddenAppsConfigActivity` (the per-app battery page) directly.
- `KeepRunningItems.ids`: Xiaomi gets autostart, battery and lock, and no generic battery
  card; Huawei gets App launch only; then battery (not on Xiaomi), accessibility (API 30+)
  and tile (API 33+) on every ROM. `MainActivity.maybeShowKillNotice` is unchanged from the
  first pass (body, then `' '` and `kill_notice_restored` while an icon is on screen).

Scope: 44 keys in all, the 39 first-pass keys (10 of them rewritten in this follow-up) and the
five follow-up keys outside them (`a11y_restricted_settings_addendum`, `a11y_stuck_message`,
`a11y_stuck_message_xiaomi`, `keep_running_screen_unavailable`,
`keep_running_xiaomi_battery_line`).

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| a11y_stuck_message | 💬 | <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> için Erişilebilirlik açık, ancak Android hizmeti durdurdu ve kendiliğinden yeniden başlatmayacak. Cihazınız, erişilebilirlik ayarlarında uygulamanın düzgün çalışmadığını bildirebilir.\n\nDüzeltmek için erişilebilirlik ayarlarından hizmeti kapatıp yeniden açın. | <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> için Erişilebilirlik açık, ancak Android, hizmeti durdurdu ve kendiliğinden yeniden başlatmayacak. Cihazınız, erişilebilirlik ayarlarında uygulamanın düzgün çalışmadığını bildirebilir.\n\nDüzeltmek için erişilebilirlik ayarlarından hizmeti kapatıp yeniden açın. | «Android hizmeti» first reads as the compound "the Android service" (like «sistem hizmeti»), which leaves «durdurdu» without an object until the reader backs up. This delta's Xiaomi paragraph writes «sistem, hizmeti» for exactly this reason, and on a Xiaomi phone both paragraphs sit in one dialog, one with the comma and one without. The kill notice title's «Android, PlayTranslate uygulamasını kapattı» follows the same rule. Only the comma changes; the rest stays the reviewed text. |
| keep_running_accessibility_restart_line | 💬 | Android hizmeti durdurdu ve kendiliğinden yeniden başlatmayacak. Erişilebilirlik ayarlarından hizmeti kapatıp yeniden açın. | Android, hizmeti durdurdu ve kendiliğinden yeniden başlatmayacak. Erişilebilirlik ayarlarından hizmeti kapatıp yeniden açın. | The same fix. This line repeats the stuck message under `a11y_stuck_title`, and here «Android hizmeti» opens the sentence, where it reads most like a subject noun phrase. Keep the two in step. |
| keep_running_xiaomi_battery_line | 💬 | <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> uygulamasının sistem ayarlarında pil ayarını (sürümünüze göre Pil tasarrufu, Pil veya Güç) açın ve “Kısıtlama yok” seçeneğini seçin. | <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> uygulamasının sistem ayarlarında pil ayarına (sürümünüze göre Pil tasarrufu, Pil veya Güç) dokunun ve “Kısıtlama yok” seçeneğini seçin. | «X ayarını açın» is the everyday Turkish for "turn X on" (the file's own «… seçeneklerini açın» on the Huawei card means exactly that). With the parenthesis, the line can therefore read «Pil tasarrufunu açın», turn Battery saver on, the opposite of No restrictions, until «Kısıtlama yok» undoes it. «dokunun» is the file's tap verb («kilide dokunun», «⋮ menüsüne dokunun») and can only mean opening the entry; «pil bölümünü (…) açın» would also work. The three names remain unverified (see Clean areas). |

### Clean areas — checked, no findings

**The 15 follow-up keys against the English that moved.** A word-level diff against each
key's previous value shows every small change tracking the English exactly.
`a11y_stuck_message` lost the cause sentence and nothing else. `a11y_stuck_message_xiaomi`
changed where the English did: «otomatik başlatmaya izin verin» for "allow autostart" (the
Xiaomi autostart card's title), «pil kullanımını» for "its battery use" (the Xiaomi battery
card's title) and «edebilir» for "may". It also gained the comma «sistem, hizmeti», which keeps
«sistem hizmeti» from reading as "the system service". `keep_running_tile_line` lost «Tek bir
kaydırma ve dokunuşla» and nothing else; `keep_running_xiaomi_lock_line` keeps round 1's first
sentence; `keep_running_xiaomi_battery_title` changed one word. The seven rewritten lines
translate the new English clause by clause, with nothing dropped or added, and each keeps the
English hedge («başlayabilir», «engelleyebilir», «durdurabilir»).

**The addendum, read after each of its six hosts.** After the two system dialogs (whose path
ends «→ Etkinleştir yolunu izleyin»), the three OverlayAlert messages and the accessibility
card's line, it reads as a closing paragraph of its own. «anahtar» is the usual Turkish name
for a toggle. In every host the text before it is about enabling the service, so it cannot be
taken for the «API anahtarı» sense of the LLM settings, and the hotkey message calls keys
«tuşlar», so nothing clashes there either. «Uygulama bilgileri» is AOSP's
`application_info_label`. «Kısıtlanmış ayarlara izin verme» is AOSP's
`app_restricted_settings_lockscreen_title` (android16-qpr2), and the quotes earn their place.
Of the 46 AOSP Turkish Settings strings that end «izin ver…», it is the only one ending «izin
verme», and AOSP uses a bare «İzin verme» for "Don't allow"
(`request_manage_credentials_dont_allow`), so unquoted it would read as a prohibition. Quoted
and followed by «seçeneğini seçin», it reads as the item's name. It is what AOSP phones print,
which per the brief beats the old reviewed «Kısıtlı ayarlara izin ver». The menu holds one
such item, and Android confirms the tap with «… için kısıtlanmış ayarlara izin veriliyor».
Google's Turkish help prints «…izin ver» (translator's note), a prefix of the AOSP label, so a
phone printing either form is found. The span takes «için», no suffix.

**The toast, then App info.** «O ekran» rather than «Bu ekran» keeps the sentence off App
info, the page in front of the user while the toast is up. «kullanılamıyor» is AOSP's own word
for an unavailable setting («Güvenliğiniz için bu ayar şu anda kullanılamıyor»). «ayarı» is the
setting the card title names, and «arayın» matches AOSP's search label «Ara». Measured with
`Wrap`, the toast fits 2 lines at 296 dp (277 + 261 dp) and at 320 dp (318 + 221 dp), with
nothing lost; the English needs 3 lines at 296 dp.

**The cards as title + line.** The battery card's title echoes the body of the dialog the card
opens («… uygulamasının her zaman arka planda çalıştırılmasına izni vermeniz …»,
`high_power_prompt_body`), and «bu ayar» in its line points back at it. The tile line now
leans on its title for the "how", as the English does («açabilirsiniz»; «aç» is the app's
Turn On). Xiaomi autostart's search word is its title's noun, the Xiaomi battery line ends on
its title's «“Kısıtlama yok”», and the lock line opens the «Son uygulamalar ekranı» its title
names. Huawei's line explains its title: turning «Otomatik olarak yönetiliyor» off is managing
manually. The OPPO and vivo titles' «arka plan etkinliği» and «arka planda güç kullanımı» recur
in their lines, and the two second sentences are byte-identical. Samsung's line names the list
its title quotes, byte for byte. In the three two-span lines, the second «PlayTranslate»
starts a new clause after «Xiaomi,» or «telefon,», so it does not read heavy.

**Converbs.** «kapatıldıktan sonra» (Xiaomi autostart) is passive, so its subject is the app,
the same as the subject of «yeniden başlamasını». The rewrite removed both converbs that round 1
had to fix («siz kullanırken», «siz … çıktıktan»). I read the first pass's «oyun oynarken»
(intro) and «PlayTranslate açıkken» (three bodies) again: the first can only mean the user,
and the second carries its own subject.

**Labels and search words.** Huawei, verified today on Huawei Turkey's own page
(tr-tr00414587): «Ayarlar menüsünü açın, Uygulama başlatma öğesini arayın», «ilgili uygulama
için Otomatik olarak yönetiliyor özelliğini devre dışı bırakın», «Oto-başlatma, İkincil
başlatma veya Arka planda çalışma». The line matches all five labels in that order, and its
«kapatın» for Huawei's «devre dışı bırakın» pairs with «açın» for the three switches. Samsung
Turkey's «Pil», «Arka plan kullanım sınırları» and «Hiç oto. uykuya geçirilmeyen uygulamalar»
are exact, and «uyku moduna alır» matches Samsung's «Uyku modundaki uygulamalar». Xiaomi: the
search word «otomatik başlatma» is contained in the secondary HyperOS label «Arka Plan
Otomatik Başlatma». «Kısıtlama yok», «Pil tasarrufu», «Pil» and «Güç» remain unverified: two
searches found no Turkish source for the per-app entry, and the Kaspersky Turkish Xiaomi page
the first pass listed as a lead now redirects to a landing page. One lead for whoever holds a
Turkish HyperOS 2 phone: DonanımHaber (16 Feb 2025, HyperOS 2) writes «Batarya'ya dokunarak pil
ayarlarını açın». The label «Batarya» beside the common noun «pil» suggests the Settings entry
reads «Batarya», but that is the top-level entry, the article cites English sources, and it
does not say it copies a screen. So «Pil» stays, and a reader shown «Batarya» still knows it.
OPPO and vivo: no Turkish source (a ColorOS search found none). «otomatik başlatma» is the
plain term, and Settings search suggests matches as one types, before the word's ending
matters. The search words take the accusative unquoted («otomatik başlatmayı arayın»,
«Uygulama başlatmayı arayın»), which is natural Turkish, and the suffix sits on fixed text,
not a placeholder. Huawei's own page puts «öğesini» after the label instead; either reads well.
«Ayarlarda» has no apostrophe, like the file's «Ayarlardan» and «Ayarlara».

**The first pass's keys, final read.** Round 1's fixes landed. `kill_notice_restored` is now
«Simge şu anda yeniden ekranda.»; read again after all three bodies, it names what the code
checks, an icon on screen. `settings_support_keep_running_subtitle` is now «PlayTranslate
kapatılmasın» (157 dp, whole at 216). `keep_running_xiaomi_lock_line`'s «Son uygulamalar
ekranını açın» landed and survives the rewrite. The `keep_running_battery_line` and OPPO/vivo
fixes landed, then the rewrite replaced those lines; the Huawei close-after-lock fix landed,
and the key is now gone along with the English. The other first-pass keys pass again, as
round 1 found them:
- the kill notice set: the title's comma, the three attributions, «Seçenekleri gör», and
  «Şimdi değil», which matches `btn_not_now`;
- the Support rows and the email flow: the subtitle's tap clause is 228 dp of 249, and the
  email toast fits 2 lines at 296 and 320 dp with the address whole on line 2;
- the toolbar title, 237 dp of about 272 and byte-identical to the Support row title;
- the intro, the empty label and the accessibility card;
- the tile title, identical to `quick_tile_add_row_title`, and the ROM card titles.

**Suffix coverage, all 44 values.** No case or possessive suffix touches a span. The app-name
spans take «uygulaması / uygulamasının / uygulamasını», «için» or «kartını», or stand as bare
nominatives («PlayTranslate açıkken», «PlayTranslate kapatılmasın»). The version follows «v»,
and the address follows a colon. «Android,», «Xiaomi,», «Samsung,», «telefon,» and «sistem,»
are bare subjects with the comma (two «Android hizmeti» sites excepted: Findings).

**Casing, quotes, register.** «İkincil» is spelled right and nothing is pre-uppercased; a scan
of all 44 values found no capital I standing for İ. Every quotation mark is “ or ”, and they
pair up (the addendum, the three Xiaomi strings, Huawei, Samsung twice). Every line and the
toast use siz, and card titles are bare imperatives like their neighbours.

### Verdict (round 1)

3 💬 (two fixes in three keys); no ❌, no ⚠️, no 🛑. To apply: the comma «Android, hizmeti» in
`a11y_stuck_message` and `keep_running_accessibility_restart_line` (keep the two in step), and
«pil ayarına (…) dokunun» in `keep_running_xiaomi_battery_line`. The other 41 of the 44 keys
pass as they are.

### Follow-up round 2 (2026-10-07), final review after applying round 1

Mechanical layer re-run: `python3 TOOLS/mech_check.py F2/keys2.txt tr` reports `checked 1
locales x 15 keys; problems: 0`, and the first pass's list (`…/scratchpad/keys.txt`) reports
`checked 1 locales x 39 keys; problems: 0` (every key present; `<xliff:g>` spans and
placeholders byte-identical to EN, both `app_name` and `app_name2` in the three two-span lines;
`\n` counts match; no unescaped `'`/`"`, no stray tags, no double spaces).
`python3 scripts/l10n_diff.py --locale app/src/main/res/values-tr/strings.xml` reports
`values-tr missing=0 orphan=0 modified=0`, "in sync". The file parses (1047 entries, no
duplicate `name=`), and its uncommitted diff touches only this sync's keys and banners.
**No 🛑 build-breaking issues.**

**Round-1 fixes:**
- `a11y_stuck_message`: applied, byte-identical to the suggestion («ancak Android, hizmeti
  durdurdu»). Nothing else in the string moved, and on a Xiaomi phone the alert's two
  paragraphs now agree with the appended «sistem, hizmeti».
- `keep_running_accessibility_restart_line`: applied, byte-identical («Android, hizmeti
  durdurdu»), in step with the alert it repeats under `a11y_stuck_title`.
- `keep_running_xiaomi_battery_line`: applied, byte-identical («pil ayarına (…) dokunun»). The
  dative reads cleanly across the parenthesis, «dokunun» can only mean opening the entry, and
  the line still ends on its title's «“Kısıtlama yok”».

#### Findings (round 2)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| keep_running_vivo_autostart_line | 💬 | Ayarlarda otomatik başlatmayı arayın ve <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> için izin verin, ardından Pil ayarlarında arka planda yüksek güç kullanımına da izin verin. Bunlara izin verilmezse telefon, <xliff:g id="app_name2" example="PlayTranslate">PlayTranslate</xliff:g> uygulamasını arka planda durdurabilir veya yeniden başlamasını engelleyebilir. | Ayarlarda otomatik başlatmayı arayın ve <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> için izin verin, ardından Pil ayarlarında arka planda yüksek güç tüketimine de izin verin. Bunlara izin verilmezse telefon, <xliff:g id="app_name2" example="PlayTranslate">PlayTranslate</xliff:g> uygulamasını arka planda durdurabilir veya yeniden başlamasını engelleyebilir. | vivo's own Turkish user guide (a PDF on vivo's file server, de-gdpr-exstatic-vivofs.vivo.com/sFhAQhTYYDsNOJz1/1704157871051/acd3d4aeda86cad1dd02fb26818b40f1.pdf, made 2023-12-28, no model or OS version named) says, in its Pil section: «Arka plan güç tüketimi yönetimi'nde … belirli uygulamaların arka planda çalışmaya devam etmesine izin verin veya vermeyin». vivo's noun is «güç tüketimi»; «güç kullanımı» is ours. With vivo's noun, the line uses the words the Pil page shows, so the entry is easy to spot. Mind the harmony: «tüketimine de». Round 1 found no Turkish vivo source, so this is the first. It confirms «Pil» but has no autostart entry, so «otomatik başlatma» stays unverified (known issue 2). |
| keep_running_vivo_autostart_title | 💬 | Otomatik başlatmaya ve arka planda güç kullanımına izin ver | Otomatik başlatmaya ve arka planda güç tüketimine izin ver | Same fix, applied together with the line so the title's noun still recurs in it. |

#### Verdict (round 2)

2 💬 (one optional fix in two keys); no ❌, no ⚠️, no 🛑. All three round-1 fixes landed.
Optional: vivo's «güç tüketimi» in `keep_running_vivo_autostart_line` and
`keep_running_vivo_autostart_title`. The other 14 of the 15 keys pass as they are. I read them
as sets:
- the addendum after its six hosts (the OverlayAlert body sits in a ScrollView, so its length
  is safe);
- the stuck alert with and without the Xiaomi paragraph;
- every card's title and line;
- the toast, which still wraps to 2 lines at 296 dp (277 + 261) and 320 dp (318 + 221).

No suffix touches a span, every quote is “ ”, nothing is pre-uppercased, and none of the 15
keys has a -ken clause. The AOSP label «Kısıtlanmış ayarlara izin verme» stands per the
AOSP-wins rule: quoted and followed by «seçeneğini seçin», it reads as the item's name.

## Delta review 2026-10-14 (Bilibili Index-Translate: 3 keys)

Mechanical layer: `python3 scripts/l10n_diff.py --locale app/src/main/res/values-tr/strings.xml` reports `missing=0 orphan=0 modified=0`, "in sync". The three keys are present once each, beside the same neighbours as in English, and the file parses as XML. The one apostrophe is escaped (`Bilibili\'ye`). This delta has no `<xliff:g>`, placeholder, plural, markup, ASCII quote or dash. "Bilibili" stays in Latin script, twice in the note. **No 🛑 build-breaking issues.**

Render code read before reviewing: the note is `tvProviderNote` (RowSubtitle, wraps, no `maxLines`, not uppercased), shown in place of the API-key section under the untranslated title "Bilibili Index-Translate". The picker line is a 13 sp wrapping TextView, used when the account takes no key. The keyless body appears under `tr_service_remove_title_fmt` for Lingva and Bilibili Index-Translate.

No findings.

Clean areas: The note keeps all three English facts: free and keyless; run by Bilibili, with no published limits; the captured text goes to Bilibili. «bu hizmet için» carries English's "for it". «kullanım sınırı» is in line with «günlük sınır» (`translation_error_daily_quota`) and the Samsung «Arka plan kullanım sınırları». «Yakalanan metin» is the captured-text term of `tr_service_order_footer` and `history_hide_translations_toggle_subtitle`, and «API anahtarı» is `llm_backend_api_key_label`. On suffixes, «Bilibili'ye» is right: the last vowel is i and the name ends in a vowel, so it takes -ye, with the escaped apostrophe the brand rule asks for. No suffix sits on anything variable. The keyless picker line keeps the sibling's first sentence and its «veya Özel… ile bir model kimliği yazın.» byte for byte. «Özel…» matches `llm_backend_model_custom_entry`. «Daha sonra tekrar deneyin» reuses the file's «tekrar deneyin» (`hidden_word_save_failed`, `settings_ocr_download_failed`), in the siz form. Read as one screen, the delete alert is «Lingva kaldırılsın mı?», then «Bu işlem hizmeti listeden kaldırır.», then the button «Kaldır». The body is the sibling without its key clause, and it keeps kaldırmak (remove) apart from silmek (delete), which the sibling uses only for the key.

### Disposition (2026-10-14)

No findings; nothing to apply.

## Delta review 2026-10-27 (PlayTranslate Cloud: 24 keys; plus the owed review of 15 keys localized outside the sync)

Mechanical layer: `python3 SP/mechcheck.py <the 39 keys>` reports "39 keys x 13 locales: 0 problems" and prints no line for tr (xliff spans byte-identical to EN, placeholder multiset, `<b>`/`\n`/`\{ \}`/`&lt; &gt; &amp;` counts, no raw `'` or `"`, no stray or double space, XML well-formed); `python3 scripts/l10n_diff.py --locale app/src/main/res/values-tr/strings.xml` reports `values-tr missing=0 orphan=0 modified=0`, "in sync". `git diff` on the locale touches exactly the 24 Part A keys. **No 🛑 build-breaking issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| word_detail_group_conjugation, word_detail_group_declension, word_detail_group_forms | ⚠️ | `word_detail_group_conjugation`: `Çekim`<br>`word_detail_group_declension`: `Ad çekimi`<br>`word_detail_group_forms`: `Biçimler` | `word_detail_group_conjugation`: `ÇEKİM`<br>`word_detail_group_declension`: `AD ÇEKİMİ`<br>`word_detail_group_forms`: `BİÇİMLER` | Confirmed in code: `WordDetailBinder.addGroupHeader` sets `title.uppercase(Locale.ROOT)` on the `textAllCaps` header, and the root locale maps i to I, so these render «ÇEKIM», «AD ÇEKIMI», «BIÇIMLER» (checked with a locale-blind uppercase). The strings are spelled right; the transform is not Turkish-aware. Preferred fix, in code: uppercase with the UI locale instead of `Locale.ROOT` and keep these strings as they are. That one line also mends three headers outside the delta on the same sheet: `section_other_matches` «Diğer eşleşmeler» (now «DIĞER EŞLEŞMELER»), `word_detail_group_kanji` «Kanji» («KANJI») and `word_detail_group_hanzi` «Hanzi» («HANZI»). The suggested values are the string-only fallback if the code stays: `Locale.ROOT` leaves İ alone, and these keys are used nowhere else. They break the parameters' "do not pre-uppercase" rule, which assumes a locale-aware transform. Optional 💬 while touching them: «Fiil çekimi» / «İsim çekimi» (fallback «FİİL ÇEKİMİ» / «İSİM ÇEKİMİ»). Bare «Çekim» is the umbrella term for both tables, and the sheet's own POS chips say «Fiil» and «İsim» (`pos_verb`, `pos_noun`) where «Ad çekimi» says noun as «ad». |
| anki_screenshot_crop_instruction | ⚠️ | `Ekran görüntüsünü kırpmak için kenarları sürükleyin` | `Görüntüyü kırpmak için kenarları sürükleyin` | The pill is one line with an end ellipsis (`RegionEditorControls.pill`: `isSingleLine`, `TruncateAt.END`, 14 sp, 16 dp padding inside 16 dp margins), so its text gets the host width minus 64 dp: 296 dp in the full-screen crop dialog on a 360 dp phone (`showScreenshotCropDialog`, opened from the in-app Anki sheets; the manifest locks no orientation), and about 272 dp on the floating workspace's crop page (12 dp insets) over a portrait game. Measured at 14 sp in Arial (a few percent wider than Roboto): 322 dp, against the English's 215. Turkish puts the verb last, so the ellipsis eats the instruction's verb («…kenarları sür…»). The suggestion is 269 dp. «görüntü» is the head noun of the file's «ekran görüntüsü» and unambiguous over the screenshot being cropped, and the «… için kenarları sürükleyin» frame of `region_overlay_drag_instruction` stays. Landscape fits either way. |
| pt_cloud_ocr_row_subtitle | 💬 | `Sunucu düzeyinde OCR, cihaza sıfır yük` | `Sunucu düzeyinde OCR, cihazı hiç zorlamaz` | «cihaza sıfır yük» mirrors "zero device load" word for word. Turkish says a device is strained, as this file already does for the same idea («cihazı zorlayabilir», `tr_service_offline_footer`), and the engine notes under this row end on verbs («yavaşlamaz», «bulur», «kaçırabilir»). The subtitle wraps (switch-row subtitle, no maxLines), so the extra length costs nothing. |

### Clean areas (checked, no findings)

**Render code, read per surface.** Error pill: `TranslationErrorMessages.text` maps `BackendFailureKind.NOT_RUNNING` to `translation_error_not_running` with the backend's display name, and the only producer is `PtCloudErrors.classifyHttp` (a 404 with an empty body), so the span always holds «PlayTranslate Cloud»; the pill text is 14 sp, `maxLines = 2`. Cloud page (`activity_pt_cloud_settings.xml`): two `settings_row_switch` rows whose title and subtitle wrap; the key label over a single-line 13 sp monospace field; the status row, `pt_cloud_status_title` at weight 1 with the value at its end (`Text.PT.RowValue`, wrap_content), set by `healthStatusText`, «Kontrol ediliyor» on every resume and `_unchecked` only before the first answer; the cooldown line under it. Hub: the summary in `settings_row_hub.xml` is `singleLine` + `ellipsize="end"` at 13 sp, about screen width minus 144 dp (216 dp on a 360 dp phone), picked by `RootSettingsViewModel.cloudDigest`. Capture & overlay: `bindCloudOcrRow` puts `pt_cloud_ocr_row_subtitle` under the brand title in a wrapping switch-row subtitle. Translation services: `PtCloudBackend.status` shows the no-key line in `tvRowSubtitle2` (wraps) only while no key is saved. Floating menu: `updateCloudHeader` sets only the strip's contentDescription. Toast: `KeepRunningActivity.openFirst`, `LENGTH_LONG`, then App info. Part B: `WordDetailBinder.addGroupHeader`, `RegionEditorControls.pill`, `buildPillToggle`, `MagnifierLens.addLoadMoreRow`. None of the 39 is uppercased anywhere except the three headers in the first finding.

**Error pill.** «çalışmıyor» joins the family's lower-case predicate after the colon («bağlanılamıyor», «yanıt vermiyor»), and nothing is attached to the span.

**Cloud page, the switch pair.** «Metin tanıma» / «Metin çevirisi» read as a pair, and the first is the file's OCR term (`settings_header_ocr` «Metin tanıma (OCR)», `slow_ocr_prompt_title`) and the parameters' «metin tanıma». The -ma question is in the appendix. «Sunucudaki GPU ile daha güçlü OCR» and «Cihazınızın tüm gücü oyuna ayrılır» are natural, with the siz possessive. In «Ücretli çeviri modelleri dahil; her iş için en iyisi seçilir», «dahil» can only mean included (this file says on and enabled with «Açık» and «etkinleştirilmiş»), so the bundled-in lines carry none of the switch ambiguity that Russian's «включены» has in this delta.

**Cloud page, the key.** «İstemci anahtarı» keeps the file's «anahtar» (`llm_backend_api_key_label` «API Anahtarı», `tr_service_key_tail_fmt` «Anahtar ••••»), «istemci» is the standard Turkish for client, and each label follows its own English casing. «yapıştırın» is the verb of `hint_deepl_key`. The hint is 32 characters in the 13 sp monospace field (0.6 em a glyph, about 250 dp), inside the 278 dp the single-line field leaves on a 360 dp phone.

**Cloud page, the status row.** «Hizmet» is the file's word (`settings_cell_translation_services` «Çeviri hizmetleri»). The three pairs the brief names match their pill twins word for word, capitalized as standalone values: «Bağlanılamıyor» = `translation_error_unreachable`, «Beklenmeyen yanıt» = `translation_error_bad_response`, «Çalışmıyor» = `translation_error_not_running`. «Kontrol ediliyor» is AOSP's `ext_media_status_checking`, «Başlatılıyor» matches `probe_initializing` and AOSP's «Uygulamalar başlatılıyor», «Çalışıyor» / «Çalışmıyor» pair, and «Kontrol edilmedi» is natural for a check that has not run. The widest value, «Beklenmeyen yanıt (500)» (145 dp at 13 sp), sits on one line beside «Hizmet» (47 dp at 15 sp) in the 298 dp row, and the code takes no suffix inside its parentheses.

**Settings hub.** «Kapalı» is `settings_cell_history_summary_off`, `capture_lifecycle_state_off` and AOSP's Off. Measured at 13 sp against the 216 dp a summary gets on a 360 dp phone: «Sunucu düzeyinde OCR ve çeviri» 191 dp, «Yalnızca sunucu düzeyinde OCR» 191, «Yalnızca çeviri» 84, «Kapalı» 37. «sunucu düzeyinde» is the Turkish pattern for "X-grade" (as «askerî düzeyde şifreleme» renders military-grade, from memory) and also reads as "at the server", the comment's gloss, and all three strings use it alike. «Yalnızca» is the file's "only".

**Capture & overlay, OCR section.** Apart from «sıfır yük» (💬), the row has the engine notes' two-part shape and the hub's «Sunucu düzeyinde OCR».

**Translation services.** «En iyi ücretli çeviri modelleri dahil» stands where the store rows read «Hesap gerekli», in the same noun-plus-predicate shape.

**Floating menu labels.** «kullanılabilir» is AOSP's `media_route_status_available`, and «kullanılamıyor» is the file's `backend_status_unavailable_default` («Kullanılamıyor»). Colon frame, no suffix on the span.

**Toast.** «O ekran açılamadı» says what the English now says (the app could not open the screen) and keeps the reviewed distal «O ekran», which points away from the App info page in front of the user. In «Bunun yerine ayarı telefonunuzun Ayarlar uygulamasında arayın», «Bunun yerine» keeps "instead", the definite «ayarı» is the setting the card names, «Ayarlar» is the Settings app as the cards' «Ayarlarda … arayın» use it, and «arayın» matches AOSP's search label «Ara» (`search_go`). Measured 2 lines at 296 dp (244 + 282 dp) and at 320 dp, so nothing is dropped.

**Part B, word-detail headers.** The casing and the optional term pair are the first finding; «Biçimler» is natural for an English word's forms.

**Part B, crop.** «Ekran görüntüsünü kırp» pairs with the remove button beside it (`anki_screenshot_remove_content_description` «Ekran görüntüsünü kaldır») as a bare imperative, like the file's other action labels. «kırp» is the usual Turkish photo-editor verb (from memory; the framework has no crop label), and it does not clash with the audio editor's «kırpılacak» (audio, not image). On the workspace page the header is hidden (`hidesHeader`), so the title is spoken, not seen. The instruction is the ⚠️ above.

**Part B, thinking rows.** «Düşünme modu» and «Düşünme düzeyi» share «Düşünme», as both English comments require. The subtitles say «akıl yürütme» for the English "reasons / reasoning", keeping apart the two words the source keeps apart. «çıktı tokenleri» uses the file's «token» (`tr_service_status_usage_today_fmt`), with the harmony of its written vowel. «akıl yürütme de» adds "too", which is accurate, since the answer is billed as output tokens as well. «Yükseldikçe yavaşlar» is the idiomatic "the higher, the slower".

**Part B, level segments.** «Kapalı», «Minimum», «Düşük», «Orta», «Yüksek». `buildPillToggle` gives each of four segments about 56 dp of text on a 360 dp phone and shrinks 13 sp to 10 sp before any ellipsis; the widest, «Minimum», is 53 dp at 13 sp, so nothing shrinks more than a step. «Kapalı» is the file's Off.

**Part B, lens.** «Daha fazla yükle (2)» is the usual Turkish button text; the count sits in parentheses with no suffix, at 116 dp in the one-line 13 sp row.

**File layout (cosmetic, not a string).** In the uncommitted diff the new block opens with a blank line, but no blank line separates `floating_menu_pt_cloud_unavailable` from `yomitan_page_description`, unlike the rest of the file (the ru block has it).

**Outside the delta, not filed.** Under the status row the cloud page shows `cooldownLine`, whose description for PlayTranslate Cloud is the English constant in `PtCloudErrors` ("Not running", also "Rate limited", "Server error", "Bad key"), so a stopped service can show «Çalışmıyor» above "Not running · Yeniden deneme saati: 15:42". It is code, not a string, and every service's cooldown works the same way ("Connection failed" and "Rate limited" in the store backends).

### Turkish suffix coverage, casing and -ma/-me titles

- **Suffixes.** Every span sits behind a colon or inside parentheses: `translation_error_not_running` «PlayTranslate Cloud: çalışmıyor», `floating_menu_pt_cloud_available` / `_unavailable` «PlayTranslate Cloud: kullanılabilir» / «… kullanılamıyor», `pt_cloud_status_other` «Beklenmeyen yanıt (500)», `load_more_count` «Daha fazla yükle (2)». The bare acronyms take none either: «daha güçlü OCR.», «… düzeyinde OCR ve çeviri», and «Sunucudaki GPU ile», where «ile» written apart avoids the harmony a suffixed «GPU'yla» would need. The one suffixed loanword, «tokenleri», is a fixed word, not a variable.
- **Casing.** Of the 39, only the three `word_detail_group_*` are uppercased at runtime, and through `Locale.ROOT` (first finding). Everything else renders as written: hub summaries, status values, switch titles, segment labels (`buildPillToggle` applies no transform), the crop pill. A scan of the 39 values finds no capital I, and «İstemci anahtarı» starts with the right İ.
- **-ma/-me titles.** «Metin tanıma» is the one bare -ma title, on a switch row. It reads as the compound noun "text recognition", not as "don't recognize text": it is the file's OCR header verbatim and the shape of AOSP's own «Yüz tanıma» (`face_or_screen_lock_app_setting_name`), and the switch beside it and «…daha güçlü OCR» under it settle the sense. «Metin çevirisi» rather than «Metin çevirme» sidesteps the same trap (bare «çevirme» is also "don't translate"). «Düşünme modu» and «Düşünme düzeyi» are compounds and cannot read as imperatives, and «akıl yürütme» in the subtitles is a sentence subject with its own finite verb.
- **Register.** siz in every imperative and possessive («yapıştırın», «arayın», «sürükleyin»; «Cihazınızın», «Size», «telefonunuzun»); the bare imperative appears only in the action label «Ekran görüntüsünü kırp», like its sibling.

**Tally:** 2 ⚠️ (four keys), 1 💬 (plus the optional term 💬 in the first row's note); no ❌, no 🛑. The other 34 keys pass as they are.

### Disposition (2026-10-27)

- `word_detail_group_*` (⚠️): the strings stay correctly spelled and are NOT pre-uppercased, per the parameters doc's "do not pre-uppercase" rule; the root cause is code (`WordDetailBinder.addGroupHeader` uppercases with `Locale.ROOT`, verified at line 1862), which also breaks the out-of-delta DİĞER / KANJİ / HANZİ headers. Reported to the developer with the one-line fix (uppercase with the UI locale), not fixed in this sync. The optional 💬 is applied: `word_detail_group_conjugation` «Fiil çekimi» and `word_detail_group_declension` «İsim çekimi», matching the sheet's own POS chips (`pos_verb` «Fiil», `pos_noun` «İsim») and pairing the two headers as the Arabic sync did.
- `anki_screenshot_crop_instruction` (⚠️): applied, «Görüntüyü kırpmak için kenarları sürükleyin».
- `pt_cloud_ocr_row_subtitle` (💬): applied, «Sunucu düzeyinde OCR, cihazı hiç zorlamaz».
- The cooldown line's English description is a code finding outside the delta, verified in code; reported, not fixed.

### Round 2 (2026-10-27), final review after applying round 1

Mechanical layer: `python3 SP/mechcheck.py <the 39 keys>` reports "39 keys x 13 locales: 0 problems" and prints no line for tr (xliff spans byte-identical to EN, placeholder multiset, markup and escape counts, no raw `'` or `"`, no stray or double space, XML well-formed); `python3 scripts/l10n_diff.py --locale app/src/main/res/values-tr/strings.xml` reports `values-tr missing=0 orphan=0 modified=0`, "in sync". `git diff` on the locale touches the 24 Part A keys and the three round-1 changes (`word_detail_group_conjugation`, `word_detail_group_declension`, `anki_screenshot_crop_instruction`), nothing else; every applied value byte-matches the round-1 text. **No 🛑 build-breaking issues.**

Round-1 changes checked:
- `word_detail_group_conjugation` «Fiil çekimi» and `word_detail_group_declension` «İsim çekimi»: wording confirmed. Only verbs get a CONJUGATION table (`RomanceParadigm.table`, es/fr/pt/de), and only German nominals get DECLENSION (`GermanParadigm.nominalTable`), so «Fiil» and «İsim» never mislabel a table. They match the sheet's chips `pos_verb` «Fiil» and `pos_noun` «İsim». Rendering: `addGroupHeader` still uppercases with `Locale.ROOT` (`WordDetailBinder.kt:1862`, unchanged), so they show as «FIIL ÇEKIMI» and «İSIM ÇEKIMI» (checked with Java's root vs Turkish uppercase). This is the recorded code finding, not re-raised; see the verdict.
- `anki_screenshot_crop_instruction` «Görüntüyü kırpmak için kenarları sürükleyin»: confirmed. 269 dp at 14 sp in Arial, so it is one line both in the 296 dp dialog pill and in the 272 dp workspace pill (card inset 12 dp) on a 360 dp portrait phone. The verb is no longer cut, and «… için kenarları sürükleyin» is `region_overlay_drag_instruction`'s frame.
- `pt_cloud_ocr_row_subtitle` «Sunucu düzeyinde OCR, cihazı hiç zorlamaz»: confirmed. It reads as one sentence, with the comma setting off the subject. It keeps the hub's «Sunucu düzeyinde OCR», puts no suffix on OCR, and ends on a verb like the engine notes under it («yavaşlamaz», «bulur», «kaçırabilir»). On a 360 dp phone it wraps to a second line (switch-row subtitle, no maxLines), which costs nothing.

#### Findings (round 2)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| llm_backend_reasoning_subtitle | 💬 | `Modelin yanıtlamadan önce ne kadar akıl yürüteceği. Yükseldikçe yavaşlar ve akıl yürütme de çıktı tokenleri olarak ücretlendirilir.` | `Modelin yanıtlamadan önce ne kadar akıl yürüteceği. Düzey yükseldikçe model yavaşlar ve akıl yürütme de çıktı tokenleri olarak ücretlendirilir.` | «Yükseldikçe yavaşlar» drops both subjects, so the natural reading gives the two verbs one subject. Nothing on the row both rises and slows: the level rises, the model slows. The reader has to rebuild English's "Higher is slower". «Düzey» names the level from the title («Düşünme düzeyi»), and «model» is the first sentence's subject, as in the sibling's «Model … Daha yavaştır». The Russian names its level the same way («Чем выше уровень, тем медленнее»). The subtitle wraps (RowSubtitle, no maxLines), so two more words cost nothing. |

#### Verdict (round 2)
Passes, with one optional 💬. I re-read all 39 from scratch. Every span sits behind a colon or inside parentheses, and OCR and GPU take no suffix. siz is used in every instruction and possessive («yapıştırın», «arayın», «sürükleyin», «Cihazınızın», «telefonunuzun»); bare imperatives appear only on action labels («Ekran görüntüsünü kırp», «Daha fazla yükle»). No title reads as a prohibition: «Metin tanıma» is the file's OCR term, and «Metin çevirisi», «Düşünme modu» and «Düşünme düzeyi» are compounds. No other value of the 39 passes through an uppercase transform. Widths re-measured on a 360 dp phone: hub summaries at most 191 dp of about 216, status values at most 145 dp, the key hint 251 dp in monospace of about 278, and level segments drop at most one size step. Left open, both code, not strings. First, the recorded `Locale.ROOT` fix in `addGroupHeader`. Since the applied 💬, the headers render «FIIL ÇEKIMI», «İSIM ÇEKIMI» (a dotted İ beside dotless I in one word) and «BIÇIMLER», more visible than the «ÇEKIM» and «AD ÇEKIMI» round 1 saw, so that one-line fix is worth landing with this sync. Second, the cooldown line's English description from `PtCloudErrors`. The missing blank line before `yomitan_page_description` that round 1 noted (cosmetic) is still there.

### After the final review (2026-10-27)

At the developer's request, two changes landed after round 2. Neither has had an independent review yet.
- **The header casing is fixed in code, not in the strings.** Group headers now take their capitals only from their style (`Text.PT.GroupHeader`, textAllCaps, which applies the UI language's rules). The code that uppercased them first with the root locale is deleted at all seven sites: word detail, the Anki sheets and pickers, the audio-source picker, the TTS voices header. «Fiil çekimi» therefore shows as FİİL ÇEKİMİ, and DİĞER EŞLEŞMELER, KANJİ and HANZİ show with their dots too (`GroupHeaderCasingTest`). The POS lines (`WordDetailBinder`, `WordAnkiReviewBinder`, `WordDefinitionsView` and the definitions WebView) still uppercase with the root locale, so «FIIL» survives there; they mix UI labels with dictionary tokens and need a per-token rule. That is reported as a follow-up.
- `hint_deepl_key` is now «DeepL API anahtarınızı yapıştırın» (dropped «buraya»): the old hint measured 312 dp in the 276 dp one-line monospace field (Droid Sans Mono, 13 sp) and lost its verb; the new one measures 257 dp.

## Delta review 2026-11-16 (Ask and word explain, voice service, imported recordings, PlayTranslate Cloud account, Anki notes, Japanese part-of-speech labels: 206 new keys and 7 changed)

Mechanical layer: `mech_check.py --locale tr --aapt2` -> "tr: 213 keys checked, 0 errors, 1 warnings, aapt2 ok" (the warning: `voice_service_row_model` «Model» identical to English, which is the right Turkish word and the file's own «Model» elsewhere); `l10n_diff.py` against `l10n-sync` -> `values-tr missing=0 orphan=0 modified=7`, the seven being the delta's MODIFIED keys, each already carrying the new English meaning (the tag has not moved). **No 🛑 issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| service_llm_badge | ⚠️ | YZ | AI | The AI glossary row asks for the local acronym only where it is the everyday short form, and otherwise the Latin "AI". In Turkish, YZ is the acronym of formal and academic writing (strategy papers, articles, "yapay zekâ (YZ)" glosses). Consumer apps spell out "Yapay zekâ", and where they shorten it they show the Latin "AI" (Galaxy AI, Meta AI, the OEM camera and gallery features such as «AI Silgi»). That is the Vietnamese case (TTNT exists, vi chose AI), not the German KI or the Spanish IA case. On a chip beside "Gemini", "AI" is read at a glance and "YZ" has to be decoded. "AI" always comes before a head noun here, so it never takes a suffix. From knowledge; no consumer UI was checked live in this run (no web access). One fix, seven keys, one row each. |
| settings_header_advanced_llm | ⚠️ | Gelişmiş YZ yapılandırması | Gelişmiş AI yapılandırması | Same term fix. The header's locale-aware textAllCaps gives «GELİŞMİŞ AI YAPILANDIRMASI», and "AI" passes through unchanged. |
| settings_llm_context_subtitle | ⚠️ | Yalnızca çevrimiçi. Zamirlerin ve adların daha tutarlı olması için çevrimiçi YZ çevirmenlerine kaydedilen metnin son birkaç satırını verir. | Yalnızca çevrimiçi. Zamirlerin ve adların daha tutarlı olması için çevrimiçi AI çevirmenlerine kaydedilen metnin son birkaç satırını verir. | Same term fix; the suffix stays on «çevirmen». |
| llm_prompt_row_system_subtitle | ⚠️ | Bulut ve cihaz üzerindeki YZ çevirmenlerine gönderilen kişilik ve talimatlar. | Bulut ve cihaz üzerindeki AI çevirmenlerine gönderilen kişilik ve talimatlar. | Same term fix. |
| ask_no_llm_title | ⚠️ | Soru sormak için YZ modeli gerekir | Soru sormak için AI modeli gerekir | Same term fix. |
| ask_no_llm_message | ⚠️ | Bu cümleyle ilgili sorunuz bir YZ modeline gönderilir. Çeviri hizmetleri bölümünde çevrimiçi bir YZ hizmeti ekleyin veya cihaz üzerindeki bir modeli açın. | Bu cümleyle ilgili sorunuz bir AI modeline gönderilir. Çeviri hizmetleri bölümünde çevrimiçi bir AI hizmeti ekleyin veya cihaz üzerindeki bir modeli açın. | Same term fix, both occurrences. |
| voice_service_connect_subtitle | ⚠️ | Kendi API anahtarınızla çevrimiçi bir YZ sesi kullanın | Kendi API anahtarınızla çevrimiçi bir AI sesi kullanın | Same term fix; the English says "AI voice" with the chip's word. |
| ask_out_of_scope | 💬 | `<xliff:g id="service_name" example="PlayTranslate Cloud">%1$s</xliff:g> yalnızca bu cümleyle ilgili soruları yanıtlar: anlamı, dil bilgisi veya sözcükleri gibi.` | `<xliff:g id="service_name" example="PlayTranslate Cloud">%1$s</xliff:g> yalnızca bu cümleyle ilgili soruları (anlamı, dil bilgisi veya sözcükleri gibi) yanıtlar.` | After the colon the sentence ends in a verbless «… gibi.» fragment, which mirrors English's trailing "such as …" clause. A parenthesis inside the sentence is how Turkish places the examples. The restriction ("only about this sentence") and the three examples are unchanged. |
| anki_content_glossary_desc | 💬 | `Vurgulanan sözcüğün tüm sözlüklerdeki tanımları, <xliff:g id="brand_yomitan" example="Yomitan">Yomitan</xliff:g>\'ın yazdığı biçimde. <xliff:g id="brand_yomitan2" example="Yomitan">Yomitan</xliff:g> için hazırlanmış kart türleri için; örneğin <xliff:g id="brand_lapis" example="Lapis">Lapis</xliff:g>\'in “Glossary” alanı.` | `Vurgulanan sözcüğün tüm sözlüklerdeki tanımları, <xliff:g id="brand_yomitan" example="Yomitan">Yomitan</xliff:g>\'ın yazdığı biçimde. <xliff:g id="brand_yomitan2" example="Yomitan">Yomitan</xliff:g> için hazırlanmış kart türlerine yöneliktir; örneğin <xliff:g id="brand_lapis" example="Lapis">Lapis</xliff:g>\'in “Glossary” alanı.` | «… için hazırlanmış kart türleri için» says "for" twice in four words. «… türlerine yöneliktir» ("is meant for card types made for Yomitan") removes the echo and gives the sentence a verb. |
| anki_content_glossary_primary_desc | 💬 | `Yalnızca sıralamanızda vurgulanan sözcüğü içeren ilk sözlük, <xliff:g id="brand_yomitan" example="Yomitan">Yomitan</xliff:g>\'ın yazdığı biçimde. Yerleşik sözlük en sona gelir. <xliff:g id="brand_lapis" example="Lapis">Lapis</xliff:g>\'in “MainDefinition” alanı için.` | `Vurgulanan sözcüğü içeren sözlüklerden yalnızca sıralamanızda ilk gelen, <xliff:g id="brand_yomitan" example="Yomitan">Yomitan</xliff:g>\'ın yazdığı biçimde. Yerleşik sözlük en sona gelir. <xliff:g id="brand_lapis" example="Lapis">Lapis</xliff:g>\'in “MainDefinition” alanı için.` | «sıralamanızda» sits right before the participle «vurgulanan», so the first parse is "the word highlighted in your order", and the reader has to re-attach it to «ilk». Naming the set first and then "only the one that comes first in your order" leaves one parse. «ilk gelen» also sets up the next sentence's «en sona gelir». |
| anki_content_notes_desc | 💬 | Kartı kaydetmeden önce üzerine yazdığınız not. Not yazmazsanız boş kalır. | Kaydetmeden önce karta eklediğiniz not. Not eklemezseniz boş kalır. | «üzerine yazmak» is the established Turkish UI phrase for "overwrite" («… üzerine yazılsın mı?»), so «üzerine yazdığınız not» can read as "the note you overwrite". «eklemek» is the editor's own verb for the box (`anki_notes_hint` «Bu karta bir not ekleyin»). |
| local_audio_loaded_digest | 💬 | android.db dosyası içe aktarıldı | android.db içe aktarıldı | It leads the one-line Text-to-speech hub summary (`settings_row_hub.xml`, singleLine + ellipsize end, 13 sp), and the engine and voice follow after « · ». On a 360 dp phone the summary has 216 dp (360 − 28 section padding − 2 stroke − 32 row padding − 36 chip − 28 margins − 18 chevron). The current digest measures 179 dp, 189 dp with the separator, so about 27 dp are left and the engine name shows as «G…». English (125 dp) leaves about 81 dp. «android.db içe aktarıldı» measures 132 dp and leaves about 74 dp. The file name alone still says what was loaded. |
| icon_action_tap_to_lookup | 💬 | Dokunarak aramayı etkinleştir | Dokunarak sözcük aramayı etkinleştir | Bare «arama» first reads as "search" (or a phone call). The comment says "lookup" here is the noun of "word lookups", which the file renders «sözcük aramaları» (`onboarding_welcome_learn_body`, `settings_yomitan_empty_summary`). The sibling «Üzerine gelinen sözcüğün tanımını göster» is longer, so this adds no new width risk in the icon-action and Hotkeys lists. |
| pos_ichidan_verb | 💬 | Ichidan fiil | İchidan fiil | `pos_i_adjective` spells the same Japanese vowel い as Turkish İ («İ-sıfatı»), but Ichidan keeps a capital I, which in Turkish is the capital of ı. These labels are always drawn in capitals. Once the open follow-up uppercases labels in the UI locale, «Ichidan fiil» becomes «ICHİDAN FİİL», with I and İ for one vowel in one word, while «İchidan fiil» becomes «İCHİDAN FİİL». Keeping the romanization's own I, as Turkish keeps foreign proper names, is defensible on Anki cards, where the label shows in mixed case. In that case «İ-sıfatı» is the outlier. Either way the two should agree. |
| pos_ichidan_verb_special | 💬 | Ichidan fiil (özel) | İchidan fiil (özel) | Same as `pos_ichidan_verb`. |
| pos_prenominal | 💬 | Ad niteleyici | İsim niteleyici | The file's word for "noun" is «İsim» (`pos_noun`, and `word_detail_group_declension` «İsim çekimi»). The comment says this tag also marks a noun used before a noun, so «İsim · Ad niteleyici» can stand in one line, with two words for one term. Both «ad» and «isim» are correct Turkish; the point is only to keep one. |

### Clean areas (checked, no findings)

**Ask section, the word explain row and group, the "needs an AI model" alert.**
- Header: «Soru sor» is a one-line ellipsized header (11 sp caps). It is short, and «SORU SOR» has no i to mis-case.
- Field: the hint «Kendi sorunuzu sorun…» measures 165 dp at 16 sp. With two 36 dp buttons the field has about 238 dp on a 360 dp phone.
- Preset chip: «Dil bilgisi çözümlemesi» measures 124 dp at 12 sp medium, 144 dp with its padding, one line in a flow row of about 296 dp.
- Status and answer lines: «Soruluyor: %1$s…» puts the name behind a colon. «%1$s tarafından yanıtlandı» is the frame of `translation_source_label`. «Bu yanıt uzunluk sınırına ulaştığı için kesildi.» keeps the cause. «⚠ Yanıtlar gizli çeviriyi ele verebilir.» and «Yanıt alınamadı.» read as written by a native. «Tekrar dene» = `update_error_retry`.
- Alert: the title «Soru sormak için … modeli gerekir» names the need without calquing "Ask needs". The body's «Çeviri hizmetleri» and the button byte-match `settings_cell_translation_services`, and «… bölümünde» is the file's way to point at a screen (`keep_running_samsung_never_sleeping_line`).
- Screen-reader labels: `cd_toggle_ask_visibility` adds «bölümünün» because a verb-phrase section name cannot take «görünürlüğünü» directly. The siblings («Çeviri görünürlüğünü değiştir») have noun names.
- Explain row and group: «Bu cümledeki kullanımını açıkla» and «Bu sözcüğün nasıl kullanıldığını açıkla» use bare imperatives, like the file's action labels. The row has no maxLines and wraps at 15 sp. «Bu cümlede» has no lowercase i, so it caps correctly even under the definitions WebView's root-locale CSS uppercase. «Yanıtı kapat» also reads right as the explain row's X.

**Word list and definitions.**
- «Sözcükler · 6» is `section_words` plus the count.
- «Tanımlar için Android System WebView gerekir.» keeps the system app's name, which Android shows untranslated, and is one line's worth.
- «Yerleşik» is the file's «yerleşik sözlük» (`yomitan_single_dict_subtitle`, and the new `anki_content_glossary_primary_desc`).
- POS labels, apart from the three rows above: no label holds a separator, and the parentheses in «(özel)» and «(düzensiz)» are the English's own.
- «Geçişli» and «Geçişsiz» are the school-grammar terms (geçişli/geçişsiz fiil) and stand alone beside the class, as the English drops "verb".
- «Koşaç» is the grammar term for the copula. It is in the register of the file's existing «İlgeç», «Sontakı» and «Tanımlık».
- The class names Godan, Ichidan, Nidan and Yodan act as modifiers («Godan fiil», like «geçişli fiil»). The verbs named by their ending take the compound: «Suru fiili», «Kuru fiili», «Su fiili», «Zuru fiili», «Nu fiili», «Ri fiili». This is the verb する and its kin, which is what those tags mean. The split is principled and holds across all 12 verb tags.
- The adjective tags are uniform compounds («Na-sıfatı», «No-sıfatı», «Taru-sıfatı», «Ku-sıfatı», «Shiku-sıfatı», «Nari-sıfatı»), and so is «To-zarfı». «İ-sıfatı» gives the vowel い its correct Turkish capital.
- These lines render through `Locale.ROOT` / CSS uppercase today («FIIL», «GEÇIŞLI», «YERLEŞIK»). That is the known code issue and not raised.

**Anki.**
- The notes alert reads as one unit: title «Notunuz için alan yok»; body «… Notlar ile eşlenmiş bir alan yok …», where «Notlar» byte-matches `anki_content_notes` and `anki_group_notes` and «eşle» is the file's mapping verb (`anki_content_source_pick_title` «… alanını eşle»); button «Yine de kaydet» = `llm_prompt_save_anyway`. Cancel keeps the note, which «Kart notunuz olmadan kaydedilsin mi?» asks about.
- Hint «Bu karta bir not ekleyin»; X «Notu temizle».
- New options «Tanımlar (Yomitan biçimi)» and «Ana sözlük (Yomitan biçimi)» sit well beside «Tanım» and «Sıklık listesi (JPMN stili)». Their descriptions end in the neighbours' «Lapis\'in “…” alanı için» frame.
- Suffixes on the fixed brand spans are harmonic: «Yomitan\'ın» (a → ın), «Lapis\'in» (i → in).
- `anki_added_voice_fell_back` joins the «Anki\'ye eklendi (…)» family and uses the past tense for what happened on this card.

**Capture overlay and icon actions.**
- «Tanımlar» (= `word_detail_group_definitions`) and «Yok» (= `settings_digest_none`) are shorter than the English in the four-segment control.
- The two pill descriptions use the file's «Yer paylaşımları» (`floating_menu_panel_overlays`) and «Değiştirmek için dokunun».

**PlayTranslate Cloud.**
- Pills: the text column of a 2-line, 14 sp pill on a 360 dp phone is about 174 dp (328 − 10 − 28 logo − 12 padding − 48 gear − 8 − 48 X). The longest new pill, «PlayTranslate Cloud: ücretsiz deneme sona erdi», measures 296 dp, two lines. All four use lowercase after the colon, like the existing family.
- Hub digests: at most 167 dp («Ücretsiz deneme bitişi: 3 Kas», and the same with «15:42») of the 216 dp single line.
- States, read as sets:
  - Trial ended: pill «ücretsiz deneme sona erdi», hub «Deneme sona erdi», page «Deneme %1$s tarihinde sona erdi» / «Deneme sona erdi».
  - Membership: «üyelik etkin değil» in pill and hub, «Üyelik %1$s tarihinden beri etkin değil», and «Etkin üyelik yok» where English has its own "No active membership".
  - Terms: «koşullar kabul edilmedi» in pill, hub and notice title, «Koşullar kabul edilene kadar duraklatıldı.»
  - Closed: «hizmet kapandı», «Kapandı», «%1$s kapandı», «Hizmet artık kullanılamıyor.»
  - Each state reads the same on every surface. All stay apart from each other and from the existing «çalışmıyor», «Bağlanılamıyor» and «Şu anda çevrimdışı».
- Cross-references: «Yeni kod gönder» is picked up as «yeni kod gönderin» in `pt_cloud_code_invalid`, `pt_cloud_key_not_stored` and `pt_cloud_signin_rate_limited`. «Tekrar kontrol et» and «Koşulları göster» stand alone. «Koşulları göster» measures 99 dp plus 32 dp padding in its 40 dp button, and the title and line beside it wrap.
- `pt_cloud_agree_terms` with `pt_cloud_terms_link` filled in reads «Koşullar ve Gizlilik metnini kabul ediyorum». Putting the accusative inside the link is right, and it is what the English comment provides for ("a string of its own so the words can take the form the sentence needs"): «kabul etmek» needs a definite accusative object, and «%1$s kabul ediyorum» then needs no suffix on a placeholder. The link keeps the page title `pt_cloud_terms_title` «Koşullar ve Gizlilik» verbatim and adds the head noun «metni». The tappable span is found by `indexOf(link)` (`PtCloudSettingsActivity.kt:971`), so it covers exactly those words. Turkish apps routinely put the case ending inside the link («… Koşullarını kabul ediyorum»). Keep it.
- Toolbars: «PlayTranslate Cloud (Alfa)» is the English length (Turkish spells it Alfa); «Koşullar ve Gizlilik» measures 164 dp at 20 sp.
- Email hint «adiniz@example.com», ASCII as an address must be: 124 dp at 13 sp, single line.
- `pt_cloud_code_sent_to`: one and other both say «dakika», correctly singular after a numeral.
- siz is used in every instruction. The two call-to-action buttons («… hizmetini ücretsiz deneyin», «… üyesi olun») use the siz imperative, as Turkish store CTAs do. The flow buttons are bare («Ücretsiz denemeyi başlat», «Yeni kod gönder», «Kabul et»).

**Voice service.**
- «Ses hizmeti» heads the TTS page group and the picker section. The comment's "not Online" is respected.
- «Hizmet ayarları» is byte-matched in `voice_service_failure_rejected_asked`. «Model satırına dokunun» in two messages names the «Model» row. «iptal edip» names Cancel.
- The failure lines are one family, each with «Hizmet» as subject (reddetti / doldu / zamanında yanıt vermedi / ulaşılamadı / bir hata oluştu / reddetti, plus HTTP in parentheses).
- `{text}`, `{voice}`, `{model}`, `{instructions}`, `{speed}`, `{language}`, `{language_name}` and `{key}` are verbatim in the legend and the two issue lines.
- «URL\'yi» and «URL\'si» follow the file's «URL\'sini» (`llm_backend_base_url_custom_hint`). «API Anahtarı» as a label = `llm_backend_api_key_label`.
- The service is «kaldır» and its key «silinir», keeping Remove and Delete apart. All three Save-anyway alerts use the shared «Yine de kaydet». «API anahtarı girilmedi.» is a statement, as the comment requires.

**Imported recordings.**
- «İçe aktarılan kayıtlar» and «android.db dosyasını içe aktar» share the app's import verb (Yomitan's «içe aktar»), so the header and the row agree. «yükle» would have read as upload or install.
- None of the 17 strings names a language, the file's community name or a website. «Bu dosyayı kendiniz edinmelisiniz» carries "source this file yourself".
- The remove confirmation reads as one unit: «android.db dosyası kaldırılsın mı?» / «Dosya uygulamadan silinir ve tüm sözcükler yeniden metin okuma ile seslendirilir.» / «android.db dosyasını kaldır».
- The failure lines keep the database's English words after a colon or in parentheses. Progress is «1,2 GB / 5,8 GB kopyalandı», and «boyutu 2,1 GB, olması gereken 5,8 GB» states both sizes.

**The 7 MODIFIED keys.** Each carries the new English, and nothing of the old remains: no «LLM», no «oyun» in the OCR subtitle, «Güçlü görüntü işleme» and «Premium çeviriler» as the new titles. The AI word is the same across the chip, the header, the two subtitles, the Ask alert and the voice-service subtitle. The finding above changes all seven together.

### Source-side notes
- None.

### Turkish appendix

- **Suffix coverage.** No delta string attaches a suffix to a placeholder:
  - Colon: `ask_status_asking`, the four `translation_error_*`, `capture_overlay_pill_collapsed_cd`, the three «… bitişi: %1$s» lines (whose value can be a time), `local_audio_read_problem`.
  - Head noun: «%1$s hizmetini» / «hizmetine», «%1$s adresine» / «adresiyle», «%1$s tarihinde» / «tarihinden beri» (date-only values), «%1$s modeli», «%1$s üyesi olun» (the -si sits on «üye»), «%1$s oturumu».
  - Separate word: «%1$s tarafından», «%1$s ile», «ses olarak %1$s, model olarak %2$s».
  - Parentheses: «(HTTP %1$d)», «(%1$s)».
  - Bare subject or predicate: «%1$s yalnızca …», «%1$s şu anda çevrimdışı», «%1$s kapandı», «listesinde %1$s yok», «boyutu %1$s».
  - Suffixed brand spans (fixed text, known harmony): «Anki\'ye», «Yomitan\'ın», «Lapis\'in»; «OpenAI uyumlu» and «ElevenLabs uyumlu» take none.
  - The link string carries its own accusative («metnini»), a fixed word.
- **Casing.**
  - Through locale-aware textAllCaps (`Text.PT.GroupHeader`), so they cap correctly: `section_ask`, `pt_cloud_features_title`, `pt_cloud_account_title`, `pt_cloud_after_trial_title`, `tts_recordings_section_header` («İÇE AKTARILAN KAYITLAR»), `audio_source_voice_service_name`, `voice_service_advanced_header` («GELİŞMİŞ»), `settings_header_advanced_llm`.
  - Through root rules (known code issue): the POS labels, and `word_explain_title` and `dictionary_title_builtin` in the WebView. Of these, «Bu cümlede» survives intact.
  - Nothing is pre-uppercased. «İ-sıfatı» and «İçe» start with the right İ. The one capital I in the delta is «Ichidan» (finding above).
- **-ma/-me readings.** «Görüntü işleme» and «metin tanıma» are compound nouns, not prohibitions. «Oturum açma» in `pt_cloud_signin_unavailable` and `pt_cloud_privacy_signin` is a noun with its own verb.
- **Register.** siz in every instruction and possessive («ekleyin», «girin», «deneyin», «Notunuz», «Hesabınız», «anahtarınızın»). Bare imperatives appear only on buttons, rows and screen-reader action labels.
- **The translator's notes.** `glossary.md` lists `pt_cloud_terms_link` as «Koşulları ve Gizlilik Bildirimini». The file and `report.md` have «Koşullar ve Gizlilik metnini», which is better, as it keeps the page title verbatim. The glossary line is stale.

**Tally:** 7 ⚠️ (one fix, AI for YZ, on seven keys), 9 💬 (eight fixes). No ❌, no 🛑. The other 197 keys pass as they are. A dry run of `apply_findings.py` matched all 16 rows against the file.

### Disposition (2026-11-16)

All 16 findings in the table applied byte-exact (1 applied: `⚠️`; 6 ⚠️: `settings_header_advanced_llm`, `settings_llm_context_subtitle`, `llm_prompt_row_system_subtitle`, `ask_no_llm_title`, `ask_no_llm_message`, `voice_service_connect_subtitle`; 9 💬: `ask_out_of_scope`, `anki_content_glossary_desc`, `anki_content_glossary_primary_desc`, `anki_content_notes_desc`, `local_audio_loaded_digest`, `icon_action_tap_to_lookup`, `pos_ichidan_verb`, `pos_ichidan_verb_special`, `pos_prenominal`). After applying: `tr: 213 keys checked, 0 errors, 1 warnings, aapt2 ok`; only delta keys changed (scope check).

### Round 2 (2026-11-16), final review after applying round 1

Mechanical layer: `mech_check.py --locale tr --aapt2` -> "tr: 213 keys checked, 0 errors, 1 warnings, aapt2 ok" (the warning: `voice_service_row_model` «Model» identical to English, correct Turkish); `l10n_diff.py --english-base` (l10n-sync) -> `values-tr missing=0 orphan=0 modified=7`, the seven changed keys, each now carrying the new English; README `readme_l10n_check.py tr` -> `[PASS] tr -> readme/README.tr.md` with the standing `warning 39 bold spans, English has 38` (**Özel URL**, settled 2026-10-06).


Round-1 changes checked (each compared byte for byte with the round-1 `suggested` cell; the Disposition's first item, printed as «1 applied: `⚠️`», is `service_llm_badge`, which is in the file):
- `service_llm_badge`: landed («AI»).
- `settings_header_advanced_llm`: landed.
- `settings_llm_context_subtitle`: landed.
- `llm_prompt_row_system_subtitle`: landed.
- `ask_no_llm_title`: landed.
- `ask_no_llm_message`: landed (both occurrences).
- `voice_service_connect_subtitle`: landed.
- `ask_out_of_scope`: landed.
- `anki_content_glossary_desc`: landed.
- `anki_content_glossary_primary_desc`: landed.
- `anki_content_notes_desc`: landed; its «eklediğiniz / eklemezseniz» now matches the box's hint `anki_notes_hint` «Bu karta bir not ekleyin».
- `local_audio_loaded_digest`: landed; no other string quotes the old «android.db dosyası içe aktarıldı».
- `icon_action_tap_to_lookup`: landed; the Hotkeys row and its record dialog read the same key (`HotkeysSettingsActivity.kt:119/121`), so they changed with it.
- `pos_ichidan_verb`, `pos_ichidan_verb_special`: landed; «İchidan» now agrees with «İ-sıfatı».
- `pos_prenominal`: landed; «İsim niteleyici» now shares «İsim» with `pos_noun` and `word_detail_group_declension`.

AI term, whole file: «YZ» occurs nowhere. «AI» stands in exactly the seven keys that say "AI" in the English UI (the chip, the header, the two "AI translators" subtitles, the Ask alert's title and body, the voice-service subtitle), always before a Turkish head noun (modeli, modeline, hizmeti, çevirmenlerine, sesi, yapılandırması) and never with a suffix of its own. «LLM» survives only in `settings_debug_force_mmap_weights`, as the glossary requires, and in section banner comments. The eighth English "AI" is `hymt_legal_message` (outside the delta), which says «yapay zekâ modeli»: the license attestation spells terms out, it is not one of the surfaces the glossary's AI row lists, and it was reviewed as faithful; not raised.

Placeholder suffixes, all 213 keys: a script listed every `<xliff:g>` span (53) with the text that follows it. No placeholder span is followed by a letter or an apostrophe suffix; each meets a space, a colon, a parenthesis, an ellipsis, a full stop or the end of the string. The only suffixed spans are fixed brand text with known harmony: «Anki\'ye» (i → ye), «Yomitan\'ın» (a → ın), «Lapis\'in» (i → in). No placeholder sits outside an `<xliff:g>`.

#### Findings (round 2)

No findings.

Fresh read of the 213 keys by screen, against their on-screen neighbours in the file:

- **Ask section, explain row and group, "needs an AI model" alert.** «Soru sor» is the header, and `cd_toggle_ask_visibility` uses it as the section's name. «Soruluyor: %1$s…» puts the name after a colon, and «%1$s tarafından yanıtlandı» is the frame of `translation_source_label`. In `ask_out_of_scope` the applied parenthesis sits between the object and «yanıtlar», and the three examples and "only" are intact. The alert reads as one unit: «Soru sormak için AI modeli gerekir»; a body whose «Çeviri hizmetleri bölümünde» and button byte-match `settings_cell_translation_services`; «cihaz üzerindeki» is the file's on-device phrase (`llm_prompt_advisory_too_long`). «Bu cümlede», «Bu cümledeki kullanımını açıkla» and «Bu sözcüğün nasıl kullanıldığını açıkla» agree with each other.
- **Word list and definitions.** «Sözcükler · %1$d» = `section_words` plus the count. «Yerleşik» = the file's «yerleşik sözlük». Each of the 26 new POS labels sits beside the existing 22 without a separator character. «İsim niteleyici» now agrees with «İsim». The verb split (class names as modifiers, «Godan fiil»; verbs named by their ending as compounds, «Suru fiili») and the hyphenated adjective compounds follow round 1's reasoning. Root-locale uppercasing of these lines and the WebView titles is the known code issue.
- **Anki.** The notes alert's title, body and «Yine de kaydet» (= `llm_prompt_save_anyway`) read as one unit, and «Notlar» byte-matches `anki_content_notes` / `anki_group_notes`. The new content-source rows sit apart from «Tanım» and follow the neighbours' «{Lapis}\'in “…” alanı için» frame. The applied «… kart türlerine yöneliktir» and «… sözlüklerden yalnızca sıralamanızda ilk gelen» are grammatical and leave one parse each. `anki_added_voice_fell_back` joins the «Anki\'ye eklendi (…)» family, and «cihazın sesi» is the device-voice phrase of both voice alerts.
- **Capture overlay and icon actions.** «Tanımlar» / «Yok» join «Çeviri / Furigana / Pinyin» in the four-segment control. The pill descriptions use «Yer paylaşımları» and «Değiştirmek için dokunun». The applied «Dokunarak sözcük aramayı etkinleştir» is shorter than its sibling «Üzerine gelinen sözcüğün tanımını göster».
- **PlayTranslate Cloud.** The four new error pills match the existing «%1$s: …» family's lowercase. Each state reads the same across pill, hub and page, and different states stay apart (round 1's table re-read on the final text). «Sunucu düzeyinde» in the headline is the file's existing "server-grade" (`settings_pt_cloud_summary_pitch`). «Ödemenin» in the two join hints is what the comment says reaches the account (a payment). «Yeni kod gönder» is picked up as «yeni kod gönderin» in three messages. `pt_cloud_agree_terms` with its link reads «Koşullar ve Gizlilik metnini kabul ediyorum». Width of the sign-in button: it is a full-width MaterialButton (no maxLines, 56 dp box) holding `pt_cloud_free_trial`. On a 360 dp phone the label has about 250 dp (360 − 28 − 2 − 32 − 48 M3 padding), and «PlayTranslate Cloud hizmetini ücretsiz deneyin» measures 314 dp at 15 sp medium, so it wraps to two lines (about 35 to 40 dp) inside the 44 dp content height. It does not clip, and the placeholder rule leaves no shorter form that keeps the name. Not raised.
- **Voice service.** «Ses hizmeti» heads the group, and the row «Ses hizmeti bağla» uses it. «Hizmet ayarları» and «Model satırına» byte-match their rows. The failure lines are one family with «Hizmet» as subject. All eight brace tokens are verbatim. «API Anahtarı» is the file's field-label form (`llm_backend_api_key_label`, `deepl_api_key_field_label`). Remove («kaldır») and Delete («silinir») stay apart.
- **Imported recordings.** The header, the row and the progress title share «içe aktar». No string names a language, the file's community name or a website. The remove confirmation reads as one unit. The sizes are placeholders after «/», «boyutu» and «olması gereken».
- **The 7 MODIFIED keys.** Each carries the new English, and the analyzer's `loc` column shows nothing of the old wording (no «LLM», no «YZ», no screen-reading title). The two cloud toggle titles («Güçlü görüntü işleme», «Premium çeviriler») sit above subtitles that match them.
- **Register and casing.** siz throughout. Bare imperatives appear only on buttons, rows and screen-reader labels, and the cloud page's CTAs and card titles («… deneyin», «… üyesi olun», «… ile devam edin») use siz together. Nothing is pre-uppercased. Every new group header goes through the locale-aware style («İÇE AKTARILAN KAYITLAR», «SES HİZMETİ», «GELİŞMİŞ AI YAPILANDIRMASI»).

#### Verdict (round 2)

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. All 16 round-1 changes are in the file byte-exact. «AI» is the one form on all seven AI surfaces. No placeholder carries a suffix in any of the 213 keys. The README bullet is right and the only change in its file.

**Correction to the round-1 Disposition (2026-11-16):** its list names the first applied finding as "1 applied: `⚠️`", a slip of the coordinator's script; that finding is ⚠️ `service_llm_badge`, applied byte-exact like the others.

## Delta review 2026-11-23 (translation service picker, detached window, Auto Copy to Clipboard, text-to-speech auto-play, AI Voice Service: 27 new keys, 1 changed, 1 orphan removed)

Mechanical layer: `mech_check.py tr` -> "tr: 28 keys checked, 0 problems, 0 warnings"; `l10n_diff.py --english-base en-base.xml` -> `values-tr   missing=0  orphan=0  modified=1`, the one being `audio_source_voice_service_name` (base "Voice service", now "AI Voice Service", loc «AI ses hizmeti»), listed by design. `git diff --stat` on the file: 55 insertions, 2 deletions. The 55 are the 27 new keys with their blank lines, and the deletions are the orphan `tts_voices_section_header` («… SESLERİ») and the old «Ses hizmeti». Nothing outside the delta changed. The one `<xliff:g>` (`translation_pick_failed_generic`) is byte-identical to English. The "⋯" in the hint is U+22EF, as in English. The delta has no apostrophe, quote or em dash. **No 🛑 issues.**

### Findings

No findings.

### Clean areas (checked, no findings)

**Translation service picker and its failure alert** (read as one dialog with the existing strings around it).
- Title «Çeviri hizmetini seçin» has the structure of `ocr_picker_title` «OCR aracını seçin». `cd_choose_translation_service` «Çeviri hizmetini seç» relates to the title as `cd_choose_ocr` «OCR aracını seç» does, bare imperative against siz.
- Message «Seçtiğiniz hizmet bu metni yeniden çevirir. Ayarlarınız değişmez.» carries both facts: «bu metni» is "only this text", and the second sentence says settings stay. The service is the subject, so the sentence cannot read as describing the footer button «Çeviri hizmetleri» (`settings_cell_translation_services`) under the lists. It sits well above the existing headers «Çevrimiçi çeviriler» / «Çevrimdışı çeviriler» and the footer's «İptal».
- Alert title «Çevrilemedi» is the file's wording for the same English (`anki_translation_error`, `hold_translation_failed`) and works as a title. The message «… bu metni çeviremedi.» and «Tamam» follow it. With real values: «Firefox Translations bu metni çeviremedi.», «DeepL …», «Gemini …», «ML Kit …», «Hunyuan-MT 7B …», and a user-typed name all read correctly, because the placeholder is a bare subject followed by a space.

**Detached window.**
- Gestures page: «Sonuç penceresini çekip aç» stands in the Drag picker beside «Üzerine gelinen sözcüğün tanımını göster» as the same kind of verb phrase. «çekip aç» is the drawer idiom (pull, and it opens). «Sonuç penceresi» is singular in the compound, as Turkish compounds are. The window keeps that name, and the detached strings say «bu pencere». The 💬 alternatives «Pencereye dönüştür» for the panel row and «çekip çıkar» for the gesture were weighed and not raised: neither is clearer in context, and «Pencere olarak ayır» sits beside «PlayTranslate uygulamasını aç» as a command row.
- Bar: «Yakala» is the file's capture verb (`icon_action_capture_screen` «Ekranı yakala», `floating_menu_capture_screen` «Ekranı\nYakala»), one word as the comment asks. «Küçült» is AOSP WM Shell's `minimize_button_text` (checked in the translator's fetched `wmshell-tr.xml`, line 115).
- Idle text «Oyun ekranını çevirmek için Yakala düğmesine dokunun» names the button byte-exact («Yakala» = `detached_bar_capture`). It uses the frame of `status_idle` («… için Çevir düğmesine dokunun»).
- Hint «Bu pencereyi taşımak için üst çubuğu sürükleyin. Yeniden boyutlandırmak için alt köşelerden birini sürükleyin. Diğer tüm işlemler ⋯ menüsünde.» has three short sentences, siz imperatives, and the glyph kept. The suffix sits on «menü» (compound «⋯ menüsü»), never on the glyph. «Yeniden boyutlandırmak için … sürükleyin» is AOSP SystemUI's own sentence shape (`magnification_drag_corner_to_resize` «Yeniden boyutlandırmak için köşeyi sürükleyin»).
- Menu headings, as a set: «Bu sonuç» (rows «Anki\'ye ekle», «Sesli oku»), «Metin» (rows «Furigana», «Orijinal metni gizle», «Çeviriyi gizle», «Metin boyutu»), «Ekran yakalama» (rows «Otomatik», «Yakala», «Bölgeyi düzenle», the languages, OCR, MangaOCR, «Yer paylaşımları»), «PlayTranslate». Each is a noun phrase, not a sentence. The capture heading is a noun, kept apart from the command «Yakala» on a row under it. It is the file's existing noun (`capture_lifecycle_standby_subtitle` «Ekran yakalama beklemede», `notif_channel_name`), and it avoids bare «Yakalama», which can also read as "don't capture". `ActionOverflowMenu.buildHeading` applies no caps transform, so the headings show as written.
- Eye rows: «Orijinal metni gizle / göster», «Çeviriyi gizle / göster». One verb pair, used identically in both pairs. «Orijinal metni …» is the frame of the same section's existing actions (`cd_read_original_aloud` «Orijinal metni sesli oku», `cd_edit_original` «Orijinal metni düzenle»). Nothing collides with the PlayTranslate group's «Gizle» (`floating_icon_close_label_hide`), which hides the app, as English's "Hide" beside "Hide original" does.

**Auto Copy to Clipboard.**
- «Panoya otomatik kopyala»: «Pano» is Android's clipboard (SystemUI `clipboard` «Pano», `build_number_copy_toast` «… panoya kopyalandı.», checked in `systemui-tr.xml`). «kopyala» is the file's copy verb (`history_action_copy`, `toast_copied`). It is in sentence case and imperative, like the Overlay group rows above it («OCR sonucundaki furiganayı filtrele», «Dikey metni genişlet»).
- The subtitle «Bir yakalamadan sonra orijinal metni kopyalar. Otomatik çeviri sırasında kopyalamaz.» has the third-person form of its neighbours («… genişletir.», «… parıltı gösterir.»). «orijinal metin» = `tts_auto_play_original_title`, and «Otomatik çeviri» = `settings_header_auto_translate`. It mirrors `tts_auto_play_original_subtitle` word for word in both frames, each with its own verb.

**Text-to-speech page.**
- The headers on the page, together: «İÇE AKTARILAN KAYITLAR», «AI SES HİZMETİ», «METİN OKUMA», «OTOMATİK SESLİ OKUMA». They are distinct. `settings_group_header.xml` uses `Text.PT.GroupHeader` (textAllCaps, locale-aware), so the dotted İ comes out right.
- «Otomatik sesli okuma» is a noun heading on the file's read-aloud verb («Sesli oku»), in the shape of Android's own «Otomatik doldurma» / «Otomatik yedekleme». It cannot be taken as a prohibition over two switches.
- Rows: «Sözcükler» = `section_words`, and «Orijinal metin» is the original and not the translation. Subtitles: «Bir sözcük aradığınızda sesli okur», where «sözcük arama» is the file's lookup (`icon_action_tap_to_lookup`). «Bir yakalamadan sonra sesli okur. Otomatik çeviri sırasında okumaz.» works as a set with the auto-copy subtitle. The ellipsis «okumaz» after «sesli okur» is ordinary Turkish, and «sesli okumaz» was weighed and not raised.
- «Çevrimiçi» / «Çevrimdışı» are the file's online/offline words (the picker's own headers). They are short status words that read well before «İndirme gerekli»: «… · Çevrimdışı · İndirme gerekli».
- MODIFIED «AI ses hizmeti»: «AI» is the file's AI word on all seven AI surfaces (`service_llm_badge` «AI», `ask_no_llm_title` «… AI modeli …»), before a head noun and never suffixed. It is in sentence case like the old value. It works as a header, as the Anki audio picker's section title (same `settings_group_header`) and as the selection label it falls back to (`OnlineTtsAudioSource.selectionLabel`). It does not say «Çevrimiçi». The other `voice_service_*` strings keep the generic «ses hizmeti» (`voice_service_connect_title`, `_failed_title`, `_remove_confirm_title`, `anki_added_voice_fell_back`), as English does. No string cites the header by name.

**Widths** (Measure.java, Android's Roboto; each render read in code):

| widget | text | width | room |
|---|---|---|---|
| menu row, 15 sp medium, one line | Orijinal metni göster / gizle | 136.2 / 124.9 dp (177.1 / 162.4 at 1.3×) | 208 dp |
| menu row | Çeviriyi göster / gizle | 96.2 / 84.9 dp | 208 dp |
| menu row | Küçült / Yakala | 42.8 / 45.2 dp | 208 dp |
| menu heading, 12 sp medium, one line | Ekran yakalama / Bu sonuç / Metin | 85.0 / 49.9 / 30.7 dp (Ekran yakalama 110.5 at 1.3×) | 248 dp |
| toolbar title, 22 sp regular, one line | AI ses hizmeti | 137.5 dp (178.7 at 1.3×; English 157.7) | 296 dp |
| bar pill label, 14 sp | Yakala, beside Otomatik / Duraklat | 42.2 dp, pill 91.2 (English Capture 49.5, pill 98.5); Otomatik 57.6, pill 106.6; Duraklat 52.6, pill 101.6 | none fixed (see below) |
| group header, 11 sp medium caps (+1.32 dp per char) | OTOMATİK SESLİ OKUMA / AI SES HİZMETİ | 154.6 / 97.1 dp | wraps |
| quick-settings row | Pencere olarak ayır | 127.2 dp | sibling «PlayTranslate uygulamasını aç» 203.3 dp |

The pill label is `sans-serif-medium` (`DetachedWindowBar.iconAndLabel`, line 309), not regular as CONTEXT.md says, so the pill numbers above are measured in medium. The regular face differs by under 1 dp. From `DetachedWindowBar.applyFit` and `HeaderFit.plan`: the pills keep their names while 40 + 40 + both pills + 4 × 4 dp fit the bar's content (window width less 8 dp of padding). That is a window about 302 dp wide in Turkish against about 281 dp in English. «Yakala» is 7 dp narrower than "Capture". The 28 dp more come from the existing «Otomatik» (outside this delta). Narrower than that, both pills drop their names and nothing clips. Arithmetic from the code, not rendered.

**Register and terms.** siz in every instruction and the picker title («seçin», «dokunun», «sürükleyin»). Bare imperatives appear only on rows, bar labels and the screen-reader label. «sözcük», «orijinal metin», «yakalama», «Otomatik çeviri», «AI» are each the file's existing term.

### Source-side notes

- `TtsVoiceLabels.subtitle` (tts/TtsVoiceLabels.kt:66-72) hard-codes the quality in English, so a Turkish voice row reads «High quality · Çevrimiçi · İndirme gerekli». Known (CONTEXT.md), and no string can fix it.
- `detached_status_idle` names the Capture button by its bar label. In a narrow window the pill drops its name, and the button's spoken name is the icon menu's «Ekranı Yakala» / «Bölgeyi Yakala» (`DetachedWindow.refreshActions`, `captureAction.contentDescription`), not «Yakala». It still contains the word, as English "Capture Screen" contains "Capture". The same holds in every locale, and copy or code would have to change it, not a translation.

### Turkish appendix

- **Suffix coverage.** One placeholder in the delta, `translation_pick_failed_generic`. It is a bare subject followed by a space («%1$s bu metni çeviremedi.»), with no suffix. No brand takes a suffix in the delta, and «AI» stands before «ses hizmeti».
- **Casing.** Two delta strings render in caps: `tts_auto_play_header` and `audio_source_voice_service_name`. Both go through the locale-aware `Text.PT.GroupHeader`, so they show «OTOMATİK SESLİ OKUMA» and «AI SES HİZMETİ». The ⋯ menu's headings and rows apply no transform. Nothing is pre-uppercased. The only capital I in the delta is the acronym «AI», which no transform changes.
- **-ma/-me readings.** «Ekran yakalama» and «Otomatik sesli okuma» are compound nouns and do not read as prohibitions. «Bir yakalamadan sonra» is noun + ablative + «sonra»; «bir» before it rules out the converb «yakala-madan» ("without capturing"). The file already has the shape: «Denemeden sonra» (`pt_cloud_after_trial_title`).
- **The translator's notes.** Every judgment call in `translate/tr.md` checks out against the file and the AOSP copies it cites. Its width table matches these measurements, apart from the pill face (above), which changes nothing.

### Verdict (round 1)

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. All 28 keys are as they should be, and the orphan is gone. Nothing outside the delta changed.

### Disposition (round 1, 2026-11-23)

No findings, nothing applied. The file stands as translated.

### Round 2 (2026-11-23), final review after applying round 1

Mechanical layer, run again on the file as it stands: `mech_check.py tr` -> "tr: 28 keys checked, 0 problems, 0 warnings"; `l10n_diff.py --english-base en-base.xml` -> `values-tr   missing=0  orphan=0  modified=1`, the one being `audio_source_voice_service_name` (base "Voice service", now "AI Voice Service", loc «AI ses hizmeti»), listed by design. `git diff --stat`: 55 insertions, 2 deletions. The insertions are the 27 new keys with their blank lines. The deletions are the orphan `tts_voices_section_header` and the old «Ses hizmeti». Nothing outside the delta changed. The one `<xliff:g>` is byte-identical to English, the hint's "⋯" is U+22EF in both files, and the delta holds no apostrophe, straight quote, en dash or em dash. **No 🛑 issues.**

Round-1 fixes: none were applied (round 1 found nothing), so there is no fix to re-check and no neighbour a fix could have broken. The whole delta was read again from scratch.

#### Findings (round 2)

None.

#### Clean areas (round 2)

- **Picker, read as one dialog** (TranslationPicker.populate). The title «Çeviri hizmetini seçin» has the structure of «OCR aracını seçin». The gear's label «Çeviri hizmetini seç» relates to it as «OCR aracını seç» does, and TalkBack reads it after «DeepL tarafından çevrildi». In the message «Seçtiğiniz hizmet bu metni yeniden çevirir. Ayarlarınız değişmez.», the service is the subject. «bu metni» carries "only this text", and the second sentence carries "no setting changes". It cannot be read as describing the outlined footer button «Çeviri hizmetleri», which follows the «Çevrimiçi çeviriler» / «Çevrimdışı çeviriler» lists after `beginFooter`, with «İptal» beside it. Register is siz throughout.
- **Failure alert.** The title «Çevrilemedi» is the file's wording for the same English (`anki_translation_error`, `hold_translation_failed`). The message «%1$s bu metni çeviremedi.» takes the placeholder as a bare subject with no suffix. It reads correctly with Firefox Translations, DeepL, Gemini, ML Kit, Hunyuan-MT 7B and a typed name, followed by «Tamam».
- **Bar and idle text.** The pills read «Otomatik» / «Duraklat» and «Yakala». «Yakala» is the file's capture verb («Ekranı yakala», «Ekranı\nYakala») and one word. The pill face is sans-serif-medium (DetachedWindowBar.iconAndLabel). Measured at 14 sp: «Yakala» is 42.2 dp against English "Capture" at 49.5. The idle text «Oyun ekranını çevirmek için Yakala düğmesine dokunun» names the button byte-exact. It mirrors the existing `status_idle` («Oyun ekranını yakalamak için Çevir düğmesine dokunun»). In the hint, the three siz sentences keep the glyph and put the suffix on «menü». «Diğer tüm işlemler» agrees with the ⋯ button's own label «Diğer işlemler» (`cd_more_actions`). «Yeniden boyutlandır» and «Küçült» are AOSP WM Shell's words, re-checked in the fetched `tr-aosp/wmshell-tr.xml`: `accessibility_action_pip_resize` (line 31) and `minimize_button_text` (line 115). Minimize always stays on the bar (DetachedWindowBar line 184), so «Küçült» is a screen-reader label only.
- **The ⋯ menu as a set** (DetachedWindow.Menu.menuGroups). The headings are «Bu sonuç», «Metin», «Ekran yakalama» and «PlayTranslate». The rows are «Anki'ye ekle» and «Sesli oku»; «Furigana», «Orijinal metni gizle/göster», «Çeviriyi gizle/göster» and «Metin boyutu»; the folded «Otomatik» / «Yakala», «Bölgeyi düzenle», the languages, OCR, MangaOCR and «Yer paylaşımları»; then «PlayTranslate uygulamasını aç» and the turn-off row. Each heading is a noun phrase. The capture heading is the file's countable noun («ekran yakalaması», «ekran yakalamaları»), kept apart from the command «Yakala» under it. The eye rows use one gizle/göster pair the same way in both pairs, as the existing «Sözcüğü gizle / göster» does. buildHeading and buildRow apply no case transform.
- **Gestures page and quick-settings panel.** «Sonuç penceresini çekip aç» is a verb phrase like its siblings («Üzerine gelinen sözcüğün tanımını göster», «Hızlı menüyü aç»). «çekip aç» is the drawer and curtain collocation. This row names the window, and the hint calls it «bu pencere». The panel row «Pencere olarak ayır» (with its detach icon) sits under the longer «PlayTranslate uygulamasını aç». I weighed it again: AOSP's Turkish WM Shell has no "detach" or "pop out" word to match (searched for «pencere» and «ayır»), so I have no new evidence against round 1's choice, and it is understandable.
- **Overlay group** (CaptureOverlaySettingsActivity, last row under «Kenar göstergesi»). «Panoya otomatik kopyala» is an imperative row title like «OCR sonucundaki furiganayı filtrele» and «Dikey metni genişlet». It has the file's switch precedent «Otomatik güncelle». It is in sentence case. «Pano» and «panoya kopyala» are Android's words (`systemui-tr.xml`: `clipboard` «Pano» line 932, «… panoya kopyalandı.» line 1233). The subtitle «Bir yakalamadan sonra orijinal metni kopyalar. Otomatik çeviri sırasında kopyalamaz.» follows `tts_auto_play_original_subtitle` frame for frame. «Otomatik çeviri» is `settings_header_auto_translate`, and «orijinal metin» is `tts_auto_play_original_title`. Bare «yakalama» rightly also covers the Camera snapshot, which the file calls «kamera yakalaması».
- **Text-to-speech page** (TtsVoiceActivity.onCreate). The headers, uppercased by the locale-aware GroupHeader, are «İÇE AKTARILAN KAYITLAR», «AI SES HİZMETİ», the device voices (the engine's name once known) and «OTOMATİK SESLİ OKUMA». The new name tells the key-based service apart from the engine's own voices, which was the point of the English change. Under it, «Ses hizmeti bağla» / «… çevrimiçi bir AI sesi kullanın» keep the generic «ses hizmeti», as English does. The auto-play rows are «Sözcükler» (= `section_words`) and «Orijinal metin». Their subtitles are «Bir sözcük aradığınızda sesli okur», where «sözcük arama» is the file's lookup, and «Bir yakalamadan sonra sesli okur. Otomatik çeviri sırasında okumaz.». The voice row's parts give «High quality · Çevrimdışı · İndirme gerekli»; the quality part is the known hard-coded English (TtsVoiceLabels.subtitle). The toolbar title «AI ses hizmeti» (OnlineTtsServiceActivity line 115) is in sentence case like the file's other titles, and «AI» stands before a head noun with no suffix.
- **Widths** (Measure.java, Roboto; re-measured, not copied from round 1). Menu rows at 15 sp medium against 208 dp: «Orijinal metni göster» 136.2 dp (177.1 at 1.3×), «Orijinal metni gizle» 124.9, «Çeviriyi göster» 96.2 (125.1 at 1.3×), «Küçült» 42.8, «Yakala» 45.2. The row's detail view is GONE when empty, so a row with no value has the full 208 dp. Headings at 12 sp medium against 248 dp: «Ekran yakalama» 85.0 dp (110.5 at 1.3×), «Bu sonuç» 49.9, «Metin» 30.7. Toolbar title at 22 sp against 296 dp: «AI ses hizmeti» 137.5 dp (178.7 at 1.3×). Panel row: «Pencere olarak ayır» 129.1 dp, under its sibling at 205.5. Pill labels at 14 sp medium: «Otomatik» 57.6, «Duraklat» 52.6, «Yakala» 42.2.
- **Turkish specifics.** The one placeholder is a bare subject. No brand takes a suffix in the delta. The two caps surfaces go through textAllCaps with the view's locale, so they show dotted İ, and nothing is pre-uppercased. «Ekran yakalama» and «Otomatik sesli okuma» are compound nouns, not prohibitions. In «Bir yakalamadan sonra», «bir» rules out the converb reading.

Outside the delta, for the coordinator (not a finding against these 28 keys): the detached window's menu is a new place for the existing `floating_menu_panel_open_app` (DetachedWindow.Menu, the PlayTranslate group). There, «PlayTranslate uygulamasını aç» measures 205.5 dp against the row's 208 dp of label room at the default font size. At font scale 1.15 it measures 236.3 dp, so it ellipsizes at every font size above the default, to about «PlayTranslate uygulamasın…». English "Open PlayTranslate" is 131.4 dp. The Turkish head-noun form is the placeholder rule's (no suffix on `%1$s`), so no translation shortens it without breaking that rule. The cut text stays readable. I leave it as a note.

#### Verdict (round 2)

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. All 28 keys are correct as they stand, and the orphan is gone. Nothing outside the delta changed.

### Disposition (round 2, 2026-11-23)

Round 2 found nothing. Applied after the final review at the developer's request, by the coordinator, without a further review round: `ocr_picker_message` (outside the delta) gets the final stop its English has, as its new twin `translation_picker_message` does; and `floating_menu_panel_open_app` (outside the delta) «PlayTranslate uygulamasını aç» → «Aç: PlayTranslate», on round 2's note: the old value measured 205.5 dp, which the detached window's menu (208 dp) cut above the default font size and the floating menu's settings panel (about 159 dp: 300 dp card, 219 dp lane, 12 dp padding each side, a 24 dp icon with 12 dp margin) cut at every size. The new value is 118.0 dp (135.7 at 1.15). It is the parameters file's colon form, chosen by a separate Turkish reviewer over «PlayTranslate'ı aç», which would put a suffix on the placeholder; a verb before the colon is new to the file. Analyzer, mechanical check and `:app:processDebugResources` green afterwards.

## Feature-time review 2026-11-23 (voice quality levels, the detached Capture button's spoken name: 7 keys localized with the code change)

Mechanical: `python3 scripts/l10n_diff.py --locale app/src/main/res/values-tr/strings.xml` -> "values-tr   missing=0  orphan=0  modified=0"; each of the 7 keys has English's previous and next key as its neighbours (the two spoken names after `detached_bar_capture`, before `detached_bar_minimize`; the five levels after `tts_voice_needs_download`, before `tts_voice_online`); no raw quote or apostrophe, no em dash, no leading or trailing space, no line break. **No 🛑 issues.**

### Findings

None.

### Checked (no findings)

- **Values:** «Çok yüksek kalite» / «Yüksek kalite» / «Normal kalite» / «Düşük kalite» / «Çok düşük kalite».
- **The five levels as a set:** one noun, «kalite», the word of `note_mlkit_*` («daha düşük kalite») and `offline_backend_quality_label` «Kalite»; yüksek / düşük with «Çok» at both ends, «Normal» in the middle, distinct from `tr_service_quality_okay` «Orta kalite» on the other scale. Adjective before noun throughout, the natural Turkish order.
- **Style against what follows:** sentence case like «Çevrimiçi» / «Çevrimdışı» / «İndirme gerekli»; no runtime uppercasing on this row, so no i/İ concern.
- **The spoken names:** «Ekranı yakala» is `icon_action_capture_screen` byte for byte; «Bölgeyi yakala» uses «bölge» as `floating_menu_btn_capture_region` «Bölgeyi\nYakala» does, in the accusative like «Ekranı». Both hold `detached_bar_capture` «Yakala» as a word (lowercased under the Turkish locale «yakala», no dotted/dotless I in it). The bare imperative is the bar label's own form, which the English comment says the name must contain as a word; a polite «yakalayın» would no longer hold it as one.
- Render, from the code: the subtitle is `TtsVoiceLabels.subtitle` (quality · Online/Offline [· Needs download], joined with " · "), drawn in `settings_row_choice`'s `tvRowSubtitle` (13 sp, wrap_content, no maxLines) by `TtsVoiceActivity.addChoiceRow` and by the Anki audio picker (`AudioSourcePickerView.renderRows`, same layout), so a long subtitle wraps and no width limit applies. The spoken name is set by `DetachedWindow.refreshActions` as the button's contentDescription; the pill keeps `detached_bar_capture`.

### Verdict

**PASS**: 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 0. Not checked: nothing was seen on a device or heard through TalkBack.

## Delta review 2026-12-08 (Ask answer picker, saved questions and the Ask settings page, the Anki page for any Anki app, the audio recording alert, the built-in dictionary row: 46 new keys, 11 changed, 8 orphans removed)

Mechanical layer: `mech.py values-tr` -> "values-tr: 0 problems, 2 notes". The two notes are both expected. The em dash in `llm_prompt_fatal_missing_word` is the one its siblings `_missing_text` and `_missing_strings` use, and locale files are exempt from the em-dash rule. `cd_choose_ask_service` «seç» against `ask_picker_title` «seçin» copies the translation picker's pair (`cd_choose_translation_service` «Çeviri hizmetini seç» / «Çeviri hizmetini seçin»). `widths.py values-tr` -> "HARD rows over budget: 0", with two SOFT rows wide (the prompt editor titles, judged below). `git diff --stat` on the file: 69 insertions, 20 deletions, which is 46 keys added, 11 changed and the 8 orphans removed. Nothing else changed. Every key sits after the key `delta-en.md` names. The plural has one/other. Every `<xliff:g>` span is byte-identical to today's English (`brand_anki` replaces `brand_ankidroid`, and `anki_send_failed_message` has one span). `{word}` is literal Latin. `fast_path_alert_message` has exactly one `\n\n`. Apostrophes are escaped (`DeepL\'e`, `Yomitan\'ın`, `Lapis\'in`). **No 🛑 issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| anki_download_button | 💬 | `İndir: <xliff:g id="anki_app_name" example="AnkiDroid">%1$s</xliff:g>` | `<xliff:g id="anki_app_name" example="AnkiDroid">%1$s</xliff:g> uygulamasını indir` | On a full-width button, «İndir: AnkiDroid» reads as a label, not an action. The file names an app as an object with the head noun: «PlayTranslate uygulamasını» appears 12 times, and the file's Download verb takes its object the same way («Sözlüğü indir», «Çevrimdışı modelleri indir»). The colon form came into the file with «Aç: PlayTranslate» for width only: 205.5 dp did not fit lanes of 159 to 208 dp (Disposition, round 2, 2026-11-23). This button has 284 dp, and «kuma3 Anki uygulamasını indir» measures 217 dp, «AnkiDroid uygulamasını indir» 203 dp (16 sp regular), one line each. The placeholder still takes no suffix. |
| ask_prompt_word_row_subtitle | 💬 | Bir sözcüğün açıklama düğmesine dokunduğunuzda sorulan soru. Yukarıdaki sistem istemi de her soruda olduğu gibi bununla birlikte gönderilir. | Bir sözcüğün açıklama düğmesine dokunduğunuzda sorulan soru. Yukarıdaki sistem istemi, her soruda olduğu gibi bu soruyla da gönderilir. | «bununla birlikte» is the stock connective "however, nevertheless". The reader meets it right before the verb and has to reparse it as "together with this". «sistem istemi de … birlikte» also says "also" twice. «bu soruyla da» says what the English says: the prompt above goes with this question too, as with every question. The subtitle wraps (`settings_row_nav`, no maxLines on these two rows, `AskSettingsActivity.wireNavRow`), and the length is the same. |

### Clean areas (checked, no findings)

**1. The Ask answer picker** (`AskPicker` → `TranslationPicker.populate`, read as one alert).
- Title «Kimin yanıtlayacağını seçin» has the structure of `translation_picker_title` «Çeviri hizmetini seçin» and does not say "service" alone. «kim» for an AI answerer is the English "who".
- Message «Seçtiğiniz hizmet veya model bu soruyu yeniden yanıtlar. Ayarlarınız değişmez.» mirrors the twin «Seçtiğiniz hizmet bu metni yeniden çevirir. Ayarlarınız değişmez.» clause for clause. The second sentence is byte-identical. «hizmet veya model» names both kinds, one for each header below, so no word fits only one. «bu soruyu» carries "only this question".
- Headers «Çevrimiçi AI hizmetleri» / «Cihaz üzerindeki modeller» come from `ask_no_llm_message` («çevrimiçi bir AI hizmeti», «cihaz üzerindeki bir modeli»). They are distinct from the Translation services headers «Çevrimiçi çeviriler» / «Çevrimdışı çeviriler». `OverlayAlert` draws the label at 11 sp with `isAllCaps` (OverlayAlert.kt:640-641), giving «ÇEVRİMİÇİ AI HİZMETLERİ» at 162 dp and «CİHAZ ÜZERİNDEKİ MODELLER» at 187 dp, each one line of 232 dp.
- TalkBack reads the gear «Kimin yanıtlayacağını seç» after «Gemini tarafından yanıtlandı».

**2. Saved questions and the editor page.**
- «kayıtlı soru» is the one noun phrase for "saved question" in all eight keys: `cd_ask_add_question`, both editor titles, `ask_question_delete_message`, `ask_settings_header_saved`, `ask_settings_add_title`, `settings_ask_summary` and `ask_prompt_system_row_subtitle`. «Kayıtlı» is Android's own word for kept items (AOSP Settings `values-tr` `wifi_saved_access_points_label` «Kayıtlı ağlar», fetched from main), and the file uses it already (`tr_service_remove_message` «kayıtlı API anahtarını»). Ask has no voice input, so it cannot read as "recorded".
- «Kayıtlı soru ekle» is the same text in both keys.
- The question hint «Yakalanan metinle ilgili sorulacak soru» uses the file's capture phrase «yakalanan metin» and does not call the text a sentence.
- The delete alert reads as one unit: «Dil bilgisi çözümlemesi silinsin mi?» / «Bu işlem kayıtlı soruyu Soru sor bölümünden kaldırır.» / «Sil» / «İptal».
  - The title has the shape of `yomitan_delete_title` and `settings_ocr_delete_title`, with the user's title as a bare subject. It reads right with «Grammar breakdown», a Japanese title or an emoji.
  - The body has the frame of `tr_service_remove_message` («Bu işlem … kaldırır»). It names the section «Soru sor bölümü», as `cd_toggle_ask_visibility` does.
  - Delete is «Sil» for both the icon label and the button, never «Kaldır».
- Editor titles at 22 sp:
  - «Yeni kayıtlı soru» is 154 dp (296 dp room; 214 dp while typing).
  - «Kayıtlı soruyu düzenle» is 213 dp (232 dp room beside Delete). While typing it has 214 dp, so it fits with 1 dp to spare.
  - Both keep "saved", and both say what the page is. I found no shorter natural wording; «Kayıtlı soru düzenle» drops the accusative a definite object needs.
- «Başlık» is the name-on-the-button hint.

**3. The Ask settings page.**
- «Dil öğrenimi» is the standard noun for the field. It sits between «Yapılandır» and «Araçlar» and caps as «DİL ÖĞRENİMİ».
- «Soru sor» is `section_ask` byte for byte, as the cell and as the toolbar title (82 dp).
- «%d kayıtlı soru» uses the singular noun after the numeral in one and other, which is correct Turkish. It reads right for 0, 1, 2, 3, 5, 11 and 21.
- «Gelişmiş» = `voice_service_advanced_header`.
- «Tüm sorular için sistem istemi» keeps the file's «sistem istemi», and "for all questions" goes with the prompt. It measures 203 dp of the row title's 264 dp.
- The system row subtitle is not calqued. «Her soruyla birlikte gönderilen talimatlar.» has the shape of the existing `llm_prompt_row_system_subtitle` («… gönderilen kişilik ve talimatlar.»). A second sentence with a verb then lists the three kinds. «açıklama düğmesi» takes the verb of `cd_word_explain` «… açıkla», and before «düğmesi» it cannot read as the negative imperative.
- «Sözcük sorusu» is a question about a word, as «matematik sorusu» is a question about maths. It cannot read as "a question's word" («sorunun sözcüğü») or "a spoken question" («sözlü soru»).
- **The two prompt editor titles** (my judgment, as the brief asks). The toolbar room on a 360 dp phone is 222 dp: 296 dp minus «SIFIRLA», which is 49.7 dp at 14 sp caps plus 24 dp of padding. The file's own «Çeviri istemi» is 120 dp. English measures 190 dp ("Ask system prompt") and 182 dp ("Ask word question").
  - «Soru sor: Sistem istemi» (226 dp) shows as «Soru sor: Sistem iste…» on a 360 dp phone and whole from about 365 dp, so on a 384 dp or 411 dp phone.
  - «Soru sor: Sözcük sorusu» (236 dp) shows as «Soru sor: Sözcük sor…» and whole from about 375 dp.
  - The colon makes «Soru sor» read as the name of the page the user came from (its toolbar title is «Soru sor»), not as an order. Neither title is a fragment.
  - No wording that keeps the section's name fits 222 dp. A lowercase «sistem» after the colon is 225 dp. «Sözcük sorusu» alone (144 dp) would fit and would match the row the user tapped. But the English comment asks for the section's name, and dropping it would break the pair. For the system prompt, the section's name is the whole point of the title, since the Translation services page has its own «Sistem istemi».
  - I keep both: the natural title that is whole on wider phones, as the brief's rule says, and legible when cut.

**4. The prompt editor.**
- The reset confirmation reads as one unit: «Bu istem sıfırlansın mı?» uses the verb of the `llm_prompt_reset` button «Sıfırla». «Düzenlemelerinizin yerini yerleşik istem alır.» is idiomatic («X\'in yerini Y alır»), with the file's «yerleşik». The buttons are «Sıfırla» and «İptal».
- The legend lines:
  - The context line starts with `llm_prompt_kw_context_desc` «Bağlam etkinken son satırlar» verbatim.
  - The answer-language line names the three values after a colon. «kendi dilindeki adı» is the autonym.
  - In the word line, «okunuşu» is the pronunciation reading of `anki_content_reading` «Sözcük okunuşu (kana)», and «cümlede aldığı biçimler» are the inflected forms. The instrumental is shared across «okunuşu ve … biçimlerle», a normal Turkish construction.
  - «aranan bir cümle» follows the file's lookup verb («sözcük arama», «Bir sözcük aradığınızda»). It is as compressed as the English "looked-up sentence" (see Source-side notes), and no clearer Turkish of comparable length also covers a card's sentence.
- «İstem {word} içermelidir — aksi takdirde modele hangi sözcüğü sorduğunuz hiç bildirilmez.» is built exactly like its two siblings.

**5. The Anki page and its errors.**
- `anki_page_description` is plain for a first-time reader. It uses «aralıklı tekrar», the reviewed term of the retired `anki_not_installed_message`. «Anki,» takes no suffix. The -ken clause («tam unutmak üzereyken») takes its subject from context, as Turkish does («Tam uyumak üzereyken telefon çaldı»).
- «Anki Uygulaması» is in title case like its siblings «Deste» and «Kart Türü», and also works as the alert title.
- The picker line «PlayTranslate, kartları seçtiğiniz uygulamaya kaydeder.» is a statement, and that is the right call. The file never suffixes the PlayTranslate span: it writes «PlayTranslate uygulaması…» 25 times. So an imperative would need «PlayTranslate uygulamasının … uygulamayı seçin», with "app" twice. The buttons below it make the choice obvious.
- «Erişime izin ver» and «Erişime izin verilmedi» use Android's verb. AOSP PermissionController `values-tr` (fetched from main, base64-decoded) has `grant_dialog_button_allow` «İzin ver» and `app_permissions` «Uygulama izinleri». «PlayTranslate uygulamasının izinlerinden» therefore carries both of Android's words, and it leads to the App info row «İzinler» (AOSP Settings `permissions_label`).
- The audio offer reads as one unit:
  - Title «Oyun sesi kaydedilsin mi?» is the question form of «Oyun sesini kaydet».
  - The body reuses the switch subtitle's «son birkaç dakikasını» and «seslendirme». «seslendirmeden bir kesit» is idiomatic («filmden bir kesit»). «sesin» without «oyun» follows the English, which drops "game" here.
  - The buttons are «Sesi kaydet» (= `record_audio_action`) and «İptal».
- «Sözcük ve cümleleri bilgi kartı yapın» is 205 of 216 dp and keeps the file's «bilgi kartı».
  - Alternatives measured: «… olarak kaydedin» 234 dp, «… bilgi kartına dönüştürün» 254 dp, «Sözcük ve cümlelerden bilgi kartı yapın» 223 dp, «… oluşturun» 247 dp. All are over.
  - «Sözcük ve cümlelerle bilgi kartı yapın» (212 dp) fits. I weighed it and did not raise it: the accusative form says that the words themselves become cards, which is what the feature does.
- "Your Anki app" is one phrase in all four keys. Every ending sits on «uygulamanız» (-da, -ı subject, -da, -a) and never on the brand.
- `anki_card_too_large_prompt` / `_failed` changed only the span. «Anki uygulamasına» / «uygulamasının» puts the suffix on the head noun.
- The toasts each fit two lines of 296 dp. In `anki_send_failed_message`, «emin olun ve» replaces the reviewed «emin olun, ardından» because of width: the reviewed form wraps to three lines at 296 dp (measured), and the new one to two. I do not ask for it back.

**6. The audio recording alert.**
- «Ses kaydı hatası» is the file's «Ses kaydı» (`audio_recording_row_failed`), a game-audio recording.
- The body puts the fix first: «oyununuzu tamamen kapatın», then «PlayTranslate zaten çalışırken oyunu yeniden açın», a state the reader is in. Then comes one plain sentence of why («… yalnızca oyun açılmadan önce kayıt başlamışsa kaydedilebilir»). It is as short as the English and has no audio terms.
- The button is «Tamam».

**7. The Yomitan page.**
- «Yerleşik sözlük» (101 of 182 dp) uses `dictionary_title_builtin` «Yerleşik».
- The subtitle «Kapalıyken yalnızca sözcük başka sözlükte yoksa kullanılır» states the off rule correctly in two lines of 182 dp. Every more explicit form I measured takes three lines («başka hiçbir sözlükte …», «… olmayan sözcükler için kullanılır»).
- The two reworded keys each lost only their clause («Yerleşik sözlük en sona gelir.», «; yerleşik sözlük son seçenektir»). Nothing else changed.

**8. Translation services.**
- «… AI çevirmenlerine ve DeepL\'e …» inserts only "and DeepL". The dative «\'e» fits the name's spoken form (dipel).
- The Bilibili note appends only «Bu metinle ilgili sorduğunuz sorular da oraya gönderilebilir.». «Bu metin» refers back to «Yakalanan metin».

**9. Text-to-speech.**
- «… Hizmet ayarları bölümünde ses kimliklerini yazın.» names the row byte for byte, in the file's way of naming a row (`voice_service_failure_rejected_asked`).
- «ses kimlikleri» = `voice_service_manual_voices_label`.

**10. One label.**
- «Uygulamada aç» is the usual Android wording for "Open in app" and is read by a screen reader only.

### Source-side notes

- `settings_anki_setup_summary`: English itself measures 236 dp in a 216 dp cut line, so it loses its last letters on a 360 dp phone (known, stated in the brief).
- `llm_prompt_kw_context_translation_desc`: "a looked-up sentence" is not what was looked up, since a word in it was, or it is a card's sentence. Each locale carries that compression, because a faithful translation keeps it. Something like "the screen text around a sentence taken from it" would say what the comment says.

### Turkish appendix

- **Suffix coverage.** No placeholder takes a suffix.
  - Colon form: `anki_download_button` (the 💬 above moves it to the head-noun form).
  - Bare subject: `ask_question_delete_title` «%1$s silinsin mi?».
  - Numeral: `settings_ask_summary` «%d kayıtlı soru».
  - Fixed brand spans: «Anki,», «Anki Uygulaması», «Anki uygulamanız…», «Anki uygulamasına/-nın», «PlayTranslate,», «PlayTranslate uygulamasının», «PlayTranslate zaten», «Yomitan\'ın», «Lapis\'in». The plain-text «DeepL\'e» is harmonic.
- **Casing.** Five delta strings are drawn in caps through `isAllCaps` / `Text.PT.GroupHeader` with the view's locale: «Çevrimiçi AI hizmetleri», «Cihaz üzerindeki modeller», «Dil öğrenimi», «Kayıtlı sorular», «Gelişmiş». Each is written in normal case with the right ı / i (KAYITLI with I from ı; DİL, ÇEVRİMİÇİ, GELİŞMİŞ with İ). None is pre-uppercased.
- **-ma/-me readings.** «açıklama düğmesi» is a compound noun («açıklama» + «düğmesi»), not "don't explain". «Dil öğrenimi» and «Ses kaydı» have no such reading.
- **Register.** siz in every instruction («seçin», «ekleyin», «yazın», «verebilirsiniz», «değiştirebilirsiniz», «kapatın», «açın», «yapın»). Bare imperatives appear only on buttons, rows and screen-reader labels («Kayıtlı soru ekle», «Kayıtlı soruyu düzenle», «Erişime izin ver», «Kimin yanıtlayacağını seç», «Uygulamada aç», «Sil»).
- **The translator's notes, tested.** Every call holds:
  - «kayıtlı soru» and «Anki uygulamanız»: one phrase each, endings on the head noun.
  - The colon titles: judged above, kept.
  - seç / seçin: the translation picker's pair.
  - The statement form of the picker line: the file never suffixes PlayTranslate.
  - «bilgi kartı yapın»: measured; nothing better fits.
  - The two-line built-in subtitle: the only form of those measured that fits.
  - «emin olun ve»: measured as width-forced.
  - «uygulamasının izinleri»: now checked against AOSP PermissionController tr.
  - «açıklama düğmesi», «seslendirmeden bir kesit», «aranan bir cümle»: each natural or as exact as the English.

### Verdict (round 1)

**PASS with nits**: 0 🛑 / 0 ❌ / 0 ⚠️ / 2 💬 (`anki_download_button`, `ask_prompt_word_row_subtitle`). The other 55 keys pass as they are, and the 8 orphans are gone. Not checked: nothing was seen on a device or heard through TalkBack. Widths are from Android's fonts at font scale 1 on a 360 dp phone. The caps are from the code (`isAllCaps`, `Text.PT.GroupHeader`) and were not rendered.

### Disposition (round 1, 2026-12-08)

Applied by the coordinator. Both findings applied byte-exact (💬 `anki_download_button` «%1$s uygulamasını indir», 💬 `ask_prompt_word_row_subtitle` «bu soruyla da gönderilir»). Afterwards the analyzer reads missing=0 orphan=0 for the locale, the mechanical check reports 0 problems on the 57 keys, no HARD row of the width check is over, and `:app:processDebugResources` passes. Nothing was looked at on a device.

### Round 2 (2026-12-08), final review after applying round 1

Mechanical layer, run again on the file as it stands: `mech.py values-tr` -> "values-tr: 0 problems, 2 notes". The notes are the em dash in `llm_prompt_fatal_missing_word`, which its siblings `_missing_text` and `_missing_strings` also have, and the seç / seçin pair of the picker title and its gear, copied from the translation picker. The check covers each key's place after the key `delta-en.md` names, every `<xliff:g>` span against today's English, the plural categories (one, other), escapes, and that no key outside the delta changed. `widths.py values-tr` -> "HARD rows over budget: 0". The two prompt editor titles are SOFT `wide` (226 and 236 of 222 dp). `git diff --stat` on the file: 69 insertions, 20 deletions. **No 🛑 issues.**

Round-1 changes: both landed byte for byte as proposed.
- `anki_download_button` reads «AnkiDroid uygulamasını indir» / «kuma3 Anki uygulamasını indir», with no suffix on the placeholder.
  - The button draws sans-serif-medium at 16 sp (`PtAccentButton.kt:35-36`), not the regular face the tool measures. In medium it is 220.2 dp for kuma3 Anki and 205.6 dp for AnkiDroid, one line of 284 dp.
  - It is the same bare imperative as the button's other state, «Erişime izin ver».
- `ask_prompt_word_row_subtitle` now ends «… bu soruyla da gönderilir». It keeps «açıklama düğmesi» and «sistem istemi» as the row above writes them.

Neither change touches another key.

#### Findings

None.

#### Checked

All 57 values, read by screen with their neighbours in the file.

- **Ask answer picker.**
  - The title «Kimin yanıtlayacağını seçin» and the gear «Kimin yanıtlayacağını seç» are read after «Gemini tarafından yanıtlandı».
  - The message's second sentence is the twin's «Ayarlarınız değişmez.» byte for byte. «hizmet veya model» covers both lists.
  - The headers are uppercased by `OverlayAlert` (`isAllCaps`, OverlayAlert.kt:640-641): «ÇEVRİMİÇİ AI HİZMETLERİ» and «CİHAZ ÜZERİNDEKİ MODELLER», each written with the right i. They fit one line each (162 and 187 of 232 dp).
- **Saved questions.**
  - «kayıtlı soru» is the one phrase in all eight keys that have it, and «Sil» is used for both the icon and the button.
  - The title «%1$s silinsin mi?» takes the user's title as a bare subject, so it reads right with «Grammar breakdown» or a Japanese title.
  - The body names the section «Soru sor bölümü», as `cd_toggle_ask_visibility` does.
  - Toolbar titles: «Yeni kayıtlı soru» is 154 of 296 dp and «Kayıtlı soruyu düzenle» is 213 of 232 dp.
  - A state round 1 did not measure: **the same titles in the floating page over a game.**
    - The header title is 16 sp bold, one line, ellipsized (OverlayWorkspace.kt:254-258). Its margin on each side is max(56, end control + 12) dp (`syncTitleClearance`), and the card is inset 12 dp (`pt_workspace_inset`). That gives a 336 dp card on a 360 dp portrait phone.
    - With Delete (48 dp) at the end, the room is 216 dp: «Kayıtlı soruyu düzenle» (158.9 dp) and «Yeni kayıtlı soru» (115.4 dp) fit.
    - While typing, Save takes Delete's place (`nav_save_button.xml`: «Kaydet» 40.5 dp + 32 padding, + 10 margin), so the room drops to about 147 dp. The edit title is then cut by about 12 dp, where English "Edit saved question" (140.8 dp) just fits. The new title fits (English "New saved question" 144.8 dp).
    - This happens only in portrait with the keyboard up. In landscape, the usual way over a game, the card is far wider. These figures are arithmetic from the code, not rendered.
    - No shorter natural title keeps "saved" and the accusative a definite object needs (round 1 measured «Kayıtlı soru düzenle» and rejected it). «Soruyu düzenle» would drop "saved". The brief's rule applies: keep the natural title.
- **Ask settings page.**
  - The headers go through `Text.PT.GroupHeader` (textAllCaps, styles.xml:283-288) and come out as «DİL ÖĞRENİMİ», «KAYITLI SORULAR» and «GELİŞMİŞ».
  - «Soru sor» is `section_ask` byte for byte. «%d kayıtlı soru» reads right for 0, 1, 2, 3, 5, 11 and 21. «Gelişmiş» is `voice_service_advanced_header`.
  - The editor titles, re-measured: «Soru sor: Sistem istemi» 226.4 dp and «Soru sor: Sözcük sorusu» 236.5 dp, against 222 dp of room (296 less «SIFIRLA», 49.7 + 24 dp). A lowercase «sistem» gives 224.7 dp, still over.
    - While typing, Save replaces Reset in the same place (LlmPromptEditorActivity.kt:75-79), and the room is about the same.
    - I find nothing wrong with round 1's choice to keep them. After the colon, the capital reads as the name of the page, «Sistem istemi» (`llm_prompt_row_system_title`), placed after the toolbar title of the page the user came from, «Soru sor». Cut, they stay legible.
- **Prompt editor.**
  - «Bu istem sıfırlansın mı?» uses the button's verb «Sıfırla». «Düzenlemelerinizin yerini yerleşik istem alır.» uses the file's «düzenleme» (`llm_prompt_discard_message`) and «yerleşik».
  - The context line starts with its sibling verbatim. «aranan» is the lookup verb this editor already uses (`llm_prompt_row_translation_subtitle` «Aradığınız her ifadenin …»).
  - «okunuşu» is the reading of `anki_content_reading`. The fatal line is built like its two siblings, with `{word}` literal.
- **Anki page.**
  - The description uses «aralıklı tekrar». «Anki Uygulaması» is in title case like «Deste» and «Kart Türü». The picker line is a statement, and «Erişime izin ver» uses Android's «İzin ver».
  - The audio offer: the title is the question form of the switch. The body reuses «son birkaç dakika» and «seslendirme». The buttons are «Sesi kaydet» and «İptal».
  - «Sözcük ve cümleleri bilgi kartı yapın» is 205 of 216 dp, on the pattern of Android's «Duvar kâğıdı yap».
  - The four "your Anki app" keys all say «Anki uygulamanız…», with the endings on the head noun. The two `too_large` keys changed only the span. The four toasts fit two lines of 296 dp.
- **Audio alert.** The fix comes first, PlayTranslate running is a state the reader is already in, and one plain sentence gives the why. There are no audio terms, and `\n\n` appears once.
- **Yomitan.**
  - «Yerleşik sözlük» is 101 of 182 dp. The subtitle takes two lines of 182 dp.
  - The more explicit forms take three lines: «… başka sözlükte olmayan sözcükler için kullanılır» and «… bulunmayan …», measured.
  - The two reworded keys lost only their clause (per the diff).
- **Translation services, text-to-speech, the label.**
  - Only «ve DeepL\'e» was inserted, and the Bilibili sentence was only appended. The rest is byte-identical.
  - «Hizmet ayarları» names the row byte for byte, and «ses kimlikleri» is the file's term. «Uygulamada aç» is right.
- **Turkish specifics.**
  - No placeholder takes a suffix: it is a bare subject, a head noun or a numeral.
  - Fixed brand spans take an apostrophe suffix only in the reviewed `Yomitan\'ın` / `Lapis\'in`.
  - The file's terms hold throughout: Sil, indir, sistem istemi, yerleşik, yakalanan metin, cihaz üzerindeki, AI.
  - Every instruction uses siz.

#### Source-side notes

- `widths.py` does not measure the saved-question editor's floating header (16 sp bold) while Save sits in it: about 147 dp on a 360 dp portrait phone. English "Edit saved question" has 6 dp to spare there, so locales with longer titles are cut in that state.
- The tool also measures `anki_download_button` in the regular face, while `PtAccentButton` draws medium (+3 dp in Turkish).
- Neither changes a Turkish value.

#### Verdict

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. All 57 values are correct as they stand, both round-1 changes landed byte-exact, and nothing outside the delta changed. Not checked: nothing was seen on a device or heard through TalkBack. Widths are from Android's fonts at font scale 1 on a 360 dp phone. The floating-header room is arithmetic from the code, and the caps come from the code, not a render.

## Delta review 2026-12-15 (the Anki editor's Sentence header, the Yomitan page's Hanzi headers: 2 new keys, 1 existing key on a new screen)

Mechanical layer: `l10n_diff.py --all` -> `values-tr   missing=0  orphan=0  modified=0`. A scratch check (`mech_tr.py values-tr`) parsed the file as XML and found each of the three keys exactly once, no duplicate name in the file, no orphan, no missing translatable key, and no raw apostrophe in any string. The three values hold no placeholder, `<xliff:g>`, markup, escape, quote, em dash or edge space, and neither does English. `git diff` on the file: 2 insertions, 0 deletions, the two new keys, each between the same neighbours as in English (`anki_group_sentence` after `anki_group_notes`, before `anki_notes_hint`; `yomitan_category_hanzi_frequency` after `yomitan_category_kanji_frequency`, before `yomitan_category_pitch_accent`). `word_detail_group_hanzi` «Hanzi» is unchanged, as is its English text (only the comment changed). Nothing else in the file changed. **No 🛑 issues.**

### Findings

None.

### Clean areas (checked, no findings)

**`anki_group_sentence` «Cümle»** (WordAnkiReviewBinder.kt:723, through `ankiGroupHeader`, AnkiUiHelper.kt:106).
- Byte-identical to `anki_mode_sentence` «Cümle», the editor's mode chip (WordAnkiReviewBinder.kt:353, TranslationResultActivity.kt:475, WorkspaceLookupPage.kt:145) and the Sentence page's title (WorkspaceSentencePage.kt:69), as the English comment asks. It stands beside `anki_mode_word` «Sözcük».
- The Word tab, top to bottom: «TANIMLAR», «NOTLAR», «CÜMLE», «DAHA FAZLA ÖRNEK», «EKRAN GÖRÜNTÜSÜ». A bare noun like its siblings. Singular, because the group holds one sentence, where «Tanımlar» and «Notlar» are lists; English draws the same line. «Cümle» then «Daha fazla örnek» reads as "Sentence" then "More examples" does.
- Weighed and not raised: «Örnek cümle» would lead into «Daha fazla örnek» a little more smoothly, but it would no longer be the chip's word, which the comment fixes.

**`yomitan_category_hanzi_frequency` «Hanzi Sıklığı»** (YomitanSettingsActivity.kt:66-68, set on the header at :433-435).
- The character word is `word_detail_group_hanzi` «Hanzi», as the comment asks. Built exactly like its twin `yomitan_category_kanji_frequency` «Kanji Sıklığı»: an indefinite compound with the possessive on «sıklık», so no suffix touches the loanword and vowel harmony never comes up. «Sıklık» is the page's own frequency word (`yomitan_category_frequency`) and the file's (`anki_content_frequency*`). Title case like the page's other two-word headers («Kanji Sıklığı», «Perde Vurgusu»).
- It says how common each character is, which is what the dictionaries under it give.

**`word_detail_group_hanzi` «Hanzi» on both screens.**
- Word page (WordDetailBinder.kt:1421, header at :1439): the per-character group of a Chinese word, sibling of `word_detail_group_kanji` «Kanji». Unchanged from the reviewed value.
- Yomitan page, new (YomitanSettingsActivity.kt:63-64): with a Chinese source the headers read «MADDELER», «HANZİ», «SIKLIK», «HANZİ SIKLIĞI», «PERDE VURGUSU», «TELAFFUZ»; under any other source «KANJİ» and «KANJİ SIKLIĞI» take the second and fourth places. All six are distinct, and the two character headers share one word, as in English. A bare noun works as a section name over a dictionary list, as «Kanji» already does there.
- Weighed and not raised: a native phrase such as «Çince karakterler». The file treats «kanji» as a loanword on both screens, as the parameters ask. A reader with a Chinese source knows the word, and the rows under the header show the characters. The frequency header would grow to «Çince karakter sıklığı» beside a two-word twin.
- No other Turkish string names either header, so no cross-reference can break.

**Casing and width.** All three render only through `Text.PT.GroupHeader` (textAllCaps in the UI language, styles.xml:283-288). `ankiGroupHeader`, `WordDetailBinder.addGroupHeader` and the Yomitan page all set the text as written. So the headers show «CÜMLE», «HANZİ» and «HANZİ SIKLIĞI». The written ı gives the dotless I in «SIKLIĞI» and the written i gives the dotted İ in «HANZİ», matching the existing «KANJİ» / «KANJİ SIKLIĞI». Nothing is pre-uppercased. The title is wrap_content in a full-width row, and «Hanzi Sıklığı» (13 characters) is shorter than English "Hanzi Frequency" (15), so there is no width risk. From the code, not rendered.

### Source-side notes

None.

### Turkish appendix

- **Suffix coverage.** No placeholder. The one suffix in the delta, the possessive in «Sıklığı», sits on the Turkish head noun, never on «Hanzi».
- **Casing.** Each value is written in normal case with the right ı / i, and the caps come from the locale-aware style.
- **Register.** Three nouns and no verb, so siz does not come up.

### Verdict (round 1)

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. `anki_group_sentence` and `yomitan_category_hanzi_frequency` are correct as written, and `word_detail_group_hanzi` holds on the Yomitan page as well as on the word page. Not checked: nothing was seen on a device; the caps are from the code, not a render.

### Round 2 (2026-12-15), final review after applying round 1

Mechanical layer, run again on the file as it stands: a scratch check (`mech.py values-tr`) parsed it as XML against English and found 0 missing translatable keys, 0 extras and no duplicate name. The three values (`anki_group_sentence` «Cümle», `yomitan_category_hanzi_frequency` «Hanzi Sıklığı», `word_detail_group_hanzi` «Hanzi») hold no placeholder, `<xliff:g>`, markup, raw quote or apostrophe, em dash or edge space, and neither does English. Each new key sits between the same neighbours as in English. `git diff` on the file is the same 2 insertions round 1 saw; nothing changed after round 1. **No 🛑 issues.**

#### Findings

None.

#### Checked

- **`anki_group_sentence` «Cümle».** Byte-identical to `anki_mode_sentence` «Cümle», as its comment asks ("keep the two the same word"). «Cümle» is the file's one word for sentence (no «tümce» anywhere). On the Word side the headers read «TANIMLAR», «NOTLAR», «CÜMLE», «DAHA FAZLA ÖRNEK», «EKRAN GÖRÜNTÜSÜ» (`ankiGroupHeader` sets the text as written, `Text.PT.GroupHeader` is textAllCaps). Singular for one sentence, bare noun like its siblings.
- **`yomitan_category_hanzi_frequency` «Hanzi Sıklığı».** Uses the word of `word_detail_group_hanzi`, as its comment asks. Built like its twin «Kanji Sıklığı»: indefinite compound, possessive on «sıklık» (k to ğ), no suffix on the loanword. «Sıklık» matches the page's `yomitan_category_frequency` and the `anki_content_frequency*` family. Caps: «HANZİ SIKLIĞI», correct ı and İ.
- **`word_detail_group_hanzi` «Hanzi» on both screens.** Yomitan page with a Chinese source (`yomitanCategoryTitle`, YomitanSettingsActivity.kt:59-75, set at :433-435): «MADDELER», «HANZİ», «SIKLIK», «HANZİ SIKLIĞI», «PERDE VURGUSU», «TELAFFUZ», all distinct and parallel to the «KANJİ» / «KANJİ SIKLIĞI» set. Word page (WordDetailBinder.kt:1421, `addGroupHeader` as written): sibling of «Kanji», with the «%d karakter» badge.
- **The two extended English comments.** `anki_mode_sentence` «Cümle» works as the chip beside «Sözcük», as the workspace Sentence page's title (WorkspaceSentencePage.kt:69), and equals `anki_group_sentence`. `yomitan_category_kanji_frequency` «Kanji Sıklığı» and its Chinese-source twin «Hanzi Sıklığı» differ only in the character word. Both comments hold as written now.
- **Against round 1.** I agree with every point, including the two options it weighed and left out («Örnek cümle», which would break the same-word rule, and «Çince karakterler», which would break the Kanji/Hanzi parallel). One note on its reasoning: the parameters' loanword rule names only kana and kanji (`misc_kana_only` / `misc_kanji_only`). «Hanzi» is less common in Turkish than «kanji», but English uses the loanword too and the parallel with «Kanji» decides it. Same verdict.

Not checked: nothing seen on a device; the caps come from the code, not a render.

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬.

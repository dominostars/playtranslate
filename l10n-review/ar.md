# Arabic (values-ar) localization review

Reviewed all 1181 lines of `values-ar/strings.xml` against the full English source. **Mechanical rules: no violations found** — all placeholders present and inside intact `<xliff:g>` blocks, `<b>`/`\n`/`\{\{furigana:\}\}`/`&lt;img&gt;` preserved, no unescaped apostrophes (the file uses «» and Arabic prose with none), brand names all in Latin script, plural quantity names valid. No 🛑 findings.

## Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| `enhanced_auto_translate_subtitle_off` | ⚠ | تتطلب الوصول إلى إمكانية الوصول. | تتطلب إذن إمكانية الوصول. | "access to accessibility" doubles وصول; the `a11y_required_*` strings already use إذن إمكانية الوصول — align. |
| `tts_language_unsupported_unknown_engine_message` | ⚠ | محرك تحويل النص إلى كلام النشط لا يدعم | المحرك النشط لتحويل النص إلى كلام لا يدعم | Adjective النشط can't hang off the end of that idafa chain; reads broken. The with-engine variant (line above it) is fine. |
| `live_mode_pause_auto_label` | ⚠ | إيقاف التلقائي | إيقاف التلقائي مؤقتًا | Reads as "turn off auto". Bottom bar correctly uses إيقاف مؤقت for Pause; bare إيقاف is already the Turn Off label (`floating_icon_close_label_turn_off`, `capture_lifecycle_stop`). |
| `qwen_mnn_metered_warning_message`, `qwen35_2b_…`, `gemma_e2b_…`, `hymt_metered_warning_message` | ⚠ | هذه الشبكة محددة كمحدودة الاستخدام. المتابعة؟ | هذه الشبكة مصنَّفة كشبكة محدودة الاستخدام. هل تريد المتابعة؟ | محددة كمحدودة is an ugly jingle and المتابعة؟ is telegraphic for a dialog body. Same fix in all four. The agreed term شبكة محدودة الاستخدام itself is used consistently. |
| `legacy_engines_removed_message` | ⚠ | مترجِماتك القديمة دون اتصال | مترجِماتك القديمة للترجمة دون اتصال | دون اتصال dangles ("removed while offline" reading). |
| `hymt_legal_message` | ⚠ | بالضغط على موافق … أنت لا تقيم أو تتواجد | بالضغط على «أوافق» … لا تقيم ولا تتواجد | The button is أوافق — تفعيل Hunyuan, not موافق — in an attestation the referenced label should match exactly. Negation should distribute with ولا. Optionally تؤكد وتضمن ما يلي: before the list. Substance is faithful: §5(b) kept, EU/UK/South Korea enumerated both times, تؤكد وتضمن preserves "affirm and warrant". |
| `onboarding_a11y_title`, `mp_overlay_permission_title` (+ bodies) | ⚠ | العرض فوق التطبيقات الأخرى | verify vs. system | AOSP/Google Settings labels this special access الظهور فوق التطبيقات الأخرى on the devices I know; if the device string differs, users won't find the toggle. Needs on-device confirmation before changing (OEMs vary). |
| `deprecated_badge_label` | ⚠ | متوقف | مهمل | متوقف says "stopped/not running"; the model still works, it's retired. مهمل is the established rendering of "deprecated". |
| `notif_title`, `update_dialog_message`, `tts_language_unsupported_with_engine_message`, `deepl_settings_about` | ⚠ | e.g. PlayTranslate نشط | prefix RLM (‏) or reword verb-first | All four start with a Latin token, so a firstStrong text view will lay the whole line out LTR (wrong alignment, trailing-punctuation drift). `llm_backend_invalid_key_alert_message_fmt` shows the right pattern (رفض %1$s…). Verify in-app first. |
| `anki_send_failed_title` | 💬 | تعذّر إضافة البطاقة | تعذّرت إضافة البطاقة | Masculine verb with feminine إضافة is permissible but the file itself uses تعذّرت الترجمة and تمت الإضافة — polish for consistency. |
| `anki_deck_not_selected_subtitle` | 💬 | غير محدد | غير محددة | Refers to المجموعة (fem.) on the deck row. |
| `word_anki_in_decks` | 💬 | %1$d مجموعات Anki | مجموعات Anki: %1$d (or make it `<plurals>` upstream) | Count is ≥2 by definition: "2 مجموعات" should be مجموعتان, "11 مجموعات" should be singular. A fixed string can't be right for all counts. |
| `settings_capture_displays_count` | 💬 | %1$d شاشات | عدد الشاشات: %1$d (or `<plurals>`) | Shown for 2+, and 2 is the dominant case — "2 شاشات" misses the dual شاشتان. Telegraphic digit+plural is tolerated in Arabic UI, hence nit. |
| `deepl_settings_about` | 💬 | DeepL هو خدمة ترجمة | DeepL هي خدمة ترجمة | Copula should agree with the feminine predicate noun خدمة. |
| `settings_header_ocr` | 💬 | الصورة إلى نص (OCR) | تحويل الصورة إلى نص (OCR) | Bare calque of "Image-to-text"; the masdar reads naturally as a header. |
| `update_dialog_ask_again_later` | 💬 | السؤال لاحقًا | اسألني لاحقًا | Current form is stiff for a button. |
| `status_hold_hint` | 💬 | على المناطق أو تلقائي | على «المناطق» أو «تلقائي» | These are button names; without quotes "اضغط مطولاً على المناطق" reads as "long-press on the regions" generically. |
| `overlay_hide_controls_message` | 💬 | «الإيقاف» يعطّلها | «إيقاف» يعطّلها | Quoted button label must match the actual button (`floating_icon_close_label_turn_off` = إيقاف, no article). «الإخفاء الآن» matches its button correctly. |
| `live_mode_auto_with_hint` | 💬 | تلقائي %1$s | %1$s تلقائيًا | Composed "تلقائي فوريغانا" puts the modifier first — un-Arabic word order for a mode label. |

Clean areas (checked, no findings): register is uniform formal MSA with no dialect; ؟ used on every question and ← on every nav/direction arrow with no stray `?`/`→`; the "top-left" mirroring in `restricted_settings_message` is the right call for RTL (Android Settings mirrors) and it is the only screen-position string in the file, so it is consistently done; agreed terms إمكانية الوصول / مجموعة (deck) / بطاقة (card) / حزمة اللغة / اختصار (hotkey) / تحويل النص إلى كلام / التقاط الشاشة / تنزيل / حذف are each used consistently; Quick Settings tile matches Android Arabic (مربع الإعدادات السريعة); the Japanese "Example:" samples (聞く, ★★★, noun, Word Audio field names) are correctly left unlocalized; the CC BY 2.0 FR license string is untouched; number+noun agreement after large placeholders (500,000 حرف، 5 نجوم، ثانيتين) is correct.

## Plurals coverage appendix

All three `<plurals>` blocks in the file were checked category-by-category. The bare-noun `one`/`two` forms without a digit are correct, idiomatic Arabic (the digit-less dual/singular is exactly what CLDR-style Arabic UI should do).

- `word_detail_senses_count` ✓ — zero `%d معنى` ok; one معنى واحد ✓; two معنيان ✓ (correct dual); few `%d معانٍ` ✓ (3–10 broken plural, genitive); many `%d معنى` ✓ (11–99 singular accusative); other `%d معنى` ✓ (100+/fractions singular).
- `word_detail_chars_count` ✓ — one حرف واحد ✓; two حرفان ✓; few `%d أحرف` ✓ (plural of paucity, ideal for 3–10); many `%d حرفًا` ✓ (correctly written with tanwīn alif); other `%d حرف` ✓.
- `lang_search_match_count` ✓ — one نتيجة واحدة ✓ (fem. agreement); two نتيجتان ✓; few `%d نتائج` ✓; many/other `%d نتيجة` ✓.

(Related non-plurals count strings `word_anki_in_decks` and `settings_capture_displays_count` have agreement limitations — see their finding rows.)

## Needs in-app RTL verification

- The four Latin-first strings above (`notif_title` in the notification shade especially) — does firstStrong flip them LTR?
- `hymt_legal_message` — the «§5(b)» cluster (ON + digit + Latin) is the highest-risk mixed run in the file; confirm it doesn't render as "(b)5§".
- Byte-progress pairs with only `/` between two number runs: `bergamot_status_downloading`, `bergamot_warmup_downloading`, `bergamot_warmup_downloading_multi`, `tr_service_status_quota_fmt` — confirm so-far appears before total when read RTL.
- Nav-path arrow chains crossing the Latin PlayTranslate token: `accessibility_dialog_message`, `overlay_icon_a11y_required_message`.
- `anki_card_type_row_empty` افتراضي (PlayTranslate) — paren mirroring around a trailing Latin run.
- `capture_display_row_label` — Arabic label + spaced dash + Latin display name.
- `word_detail_numbered_definition` when definitions are English (Latin-script target).
- Truncation at 8–9sp: `live_mode_pause_label` إيقاف مؤقت (two words where English is "Pause"), `floating_menu_btn_capture_region` two-line منطقة\nالالتقاط, and the مفعّل/معطّل state badges (`capture_lifecycle_state_on/off`) in their pill.
- System-wording matches on a real Arabic-locale device: "Display over other apps" title, metered-network phrasing, and that the ⋮ button does sit top-left on the mirrored App-Info page.

## Verdicts

- Register consistency: **pass** — uniform formal MSA, no dialect or register mixing.
- Terminology consistency: **pass with one fix** — only the Pause/إيقاف split (`live_mode_pause_auto_label`).
- Android-settings wording: **mostly pass** — accessibility/Quick Settings/restricted-settings match; overlay-permission title needs device verification.
- Plurals: **pass** — all 3 blocks, all 6 categories each, grammatically correct including the digit-less one/two forms.
- Grammar around placeholders: **pass with minor fixes** — thoughtful restructuring overall (حجم X هو Y, رفض %1$s…); a handful of agreement/idafa slips flagged.
- RTL/mixed-direction: **good with 4 at-risk strings** — arrows, ؟, and top-left mirroring all deliberately and consistently handled; Latin-first strings need RLM or verification.
- Truncation risk: **low** — two candidates to eyeball on device.
- Legal text: **faithful** — §5(b), region list, and affirm-and-warrant force intact; fix the موافق/أوافق button-label mismatch.
- Overall: **fix-then-ship** — no build-breakers, no mistranslations of substance; apply the ⚠ rows and run the RTL verification pass.

---

# Delta review — 2026-06-23 sync (+29 keys)
Scope: Anki pitch/frequency content options, OpenAI custom base URL, Yomitan multi-file import + auto-update, Anki audio picker. Mechanical layer re-verified programmatically (analyzer 0/0; placeholder parity; six-way plural CLDR sets; processDebugResources BUILD SUCCESSFUL) — no 🛑.

## Findings (delta)
| name | severity | current | suggested | note |
|---|---|---|---|---|
| `anki_content_pitch_position_desc`, `anki_content_frequency_values_desc`, `anki_content_frequency_stylized_desc`, `anki_content_frequency_harmonic_desc` | ⚠️ | …“PitchPosition” … “Frequency” … “FreqSort” … (English curly quotes) | …«PitchPosition» … «Frequency» … «FreqSort» … | One recurring fix across all four new desc strings. The English field **names** are correctly kept verbatim — but the *quote glyphs* around them are a localization choice the file already settled: the adjacent, already-reviewed flag descs render English template-field names in Arabic guillemets (`«Is Vocabulary Card»` 553, `«IsSentenceCard»` 556, `«IsTargetedSentenceCard»` 559). The new strings instead keep the source's curly `“ ”`, so two sibling groups of `anki_content_*_desc` (lines 539–548 vs 553–562) quote field names differently. File-wide the convention is `« »` (21 pairs) and these 6 `“ ”` are the only deviation. Switch to `« »`; do **not** touch the field-name text itself. |
| `anki_content_frequency_harmonic_desc` | ⚠️ | …المتوسط التوافقي ل**ترددات** الكلمة في القواميس … الأكثر **تكرارًا** | …المتوسط التوافقي ل**تكرارات** الكلمة في القواميس … الأكثر **تكرارًا** | Term drift: "frequency" is rendered **تكرار** everywhere else in the file (`anki_content_frequency`, `anki_content_frequency_values_desc`, `yomitan_category_frequency`, and twice in this very string: `حسب التكرار`, `الأكثر تكرارًا`), but the genitive plural here switches to **تردد/ترددات** (the acoustic/signal sense). Both are technically valid for a harmonic mean of frequencies, but the one-term-one-translation rule wants تكرار. Internal switch inside a single string makes it the clearest case. |
| `anki_content_frequency_stylized_desc` | 💬 | …مُخرَجة بالتنسيق المنسَّق الخاص بـ JPMN… | …مُخرَجة بتنسيق JPMN المُنمَّق الخاص به… (or drop المنسَّق) | Root-echo jingle: التنسيق + المنسَّق share ن-س-ق back-to-back ("the formatted format"). English is plain "JPMN's own styled format". Polish only. |

## Clean areas (delta)
Scrutinized and passed:

- **The six plural forms — the headline risk — are correct in both `<plurals>`, and crucially the explicit digit is kept in every category** (verified programmatically: all six `yomitan_import_summary_count` items carry both `%1$d` and `%2$d`; all six `yomitan_import_summary_more` items carry `%1$d`). The digit-less `قاموس واحد`/`قاموسان` convention the brief warns against is **not** used — every form is built around the shown numeral.
  - `yomitan_import_summary_count` (agrees with the **total** `%2$d`): the counted noun (تمييز) is correctly inflected per category — `قاموس` (zero/one), dual **قاموسين** (two), plural-genitive **قواميس** (few, 3–10), singular-accusative-with-tanwīn **قاموسًا** (many, 11–99 — the tanwīn alif is written correctly, a frequent MT miss), singular **قاموس** (other, 100+). All six right.
  - `yomitan_import_summary_more` ("+N more", noun elided): `آخر` (one) / `آخران` (dual, two) / `أخرى` (zero, few, many, other). Each form is grammatically valid agreement for the implied masculine singular ملف/اسم ("more files/names" per the EN comment); few/many/other correctly collapse to the fem-sg `أخرى`. Internally consistent; no defect.
- **Terminology reuse is strong.** النبرة الصوتية (pitch accent) matches `yomitan_category_pitch_accent` / `yomitan_page_description`; التكرار (frequency) matches `anki_content_frequency` & friends; الكلمة المميَّزة (highlighted word) matches every sibling `anki_content_*_desc` verbatim; تحويل النص إلى كلام (`audio_source_tts_name`) matches the file-wide TTS term; تنزيل…وتثبيت (`yomitan_auto_update_subtitle`) matches the download (`lang_download`=تنزيل) and install (`settings_ocr_installing`=التثبيت) verbs; جارٍ التحميل…/تعذّر التحميل (`audio_loading`/`audio_error_loading`) match the loading/`تعذّر` error families; لا توجد نتائج (`audio_no_results`) is byte-identical to `lang_search_no_results` and `dictionary_status_no_results`; الصوت (`audio_source_picker_title`) matches `tts_voice_picker_title`/`anki_group_audio`.
- **RTL / mixed-script.** No string in the set starts with a Latin token **except `audio_source_commons_name`** (= "Wikimedia Commons", an untranslated brand with no Arabic around it — firstStrong laying it out LTR is correct/harmless). `llm_backend_base_url_invalid` opens with Arabic (استخدم), so the line base direction is RTL and `https://` / `http://` / `(LAN)` ride as embedded LTR runs — the standard, correct approach. Confirmed file-wide there are **zero** bidi control chars (U+200E/200F/202A-E = 0), so the file's settled convention is to lean on the platform UBA with no manual RLM; the new strings follow it. The prior section's "prefix RLM" suggestion was never adopted anywhere, so I'm not introducing a finding that fights 1181 lines of precedent — flagging RTL render as **in-app verification** instead (see below). The `الخاص بـ JPMN`/`بـ http://` glue-to-Latin pattern matches the established lines 134/268/545.
- **The `Example:` / field-name rule is honored.** `مثال: 0,2` and `مثال: ★★★` keep the sample as-is; the six English field names are left untranslated (only their *quote glyphs* are flagged above, never the names).
- **Short-label truncation: low.** `audio_source_picker_title`=الصوت (one short word for "Audio"), `audio_no_results`, `audio_error_loading` are all tight. `llm_backend_advanced_header`="Advanced" → خيارات متقدمة expands to two words for an ADVANCED-card header (not a tiny bottom-bar label); reads naturally and matches the file's tendency to expand bare headers — acceptable, eyeball on a narrow card if convenient. `yomitan_auto_update_label`=تحديث تلقائي and `llm_backend_base_url_label`=عنوان URL مخصص are normal row labels.
- **Naturalness/register:** uniform formal MSA, no calques. `llm_backend_base_url_invalid` reads idiomatically ("…لا يُسمح بـ http:// إلا لعنوان محلي أو ضمن الشبكة المحلية (LAN)") and helpfully glosses LAN. `yomitan_importing_progress` (جارٍ استيراد N من M…) and the summary titles (اكتمل الاستيراد / تعذّر الاستيراد) are natural. No `؟` needed — none of the 29 is a question.

## Needs in-app RTL verification (delta)
- `llm_backend_base_url_invalid` — the densest mixed run in the set: Arabic + `https://` + `—` + `http://` + `(LAN)` on one line. Confirm the two URL schemes and the parenthesized LAN sit in reading order and the em-dash doesn't drift.
- `anki_content_*_desc` (the four) — quoted English field name immediately followed by `في` + a Latin brand span (`“PitchPosition” في Lapis`); confirm the quote glyph + brand cluster renders RTL-correct (and re-check after the `«»` fix).
- `yomitan_import_summary_*` lines with a trailing `%1$s` file-name list (مستورَدة بالفعل: …, تعذّرت قراءتها: …) — confirm the Latin file-names appear after the Arabic label when read RTL.

---

# Delta review — 2026-07-14 sync (174 keys)

Scope: the 170 new + 4 changed keys (History screen, Advanced LLM prompt editor, in-app updater, game-audio trim editor, single-app capture, OCR picker, the 38 `misc_*` dictionary chips). Mechanical layer re-verified programmatically over the 174: placeholder parity 174/174; every `<xliff:g>` inner content + `id` + `example` byte-identical to EN; the six bare `{text}` `{source}` `{source_code}` `{target}` `{target_code}` `{N}` `{strings}` literals intact and Latin; `\n` preserved in `floating_menu_capture_screen`; no raw `'`/`"`; `<plurals>` carries all six Arabic CLDR categories with no dupes/extras; zero bidi control chars (matches the file's settled no-RLM convention); `:app:processDebugResources` BUILD SUCCESSFUL. **No 🛑.**

The `&amp;` count differs in `update_dialog_download` (EN `Download &amp; install` → AR `تنزيل وتثبيت`) — that is the ampersand correctly becoming the conjunction **و**, not a broken escape. Not a finding.

## Findings (delta)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| `hotkey_auto_hint_title` | ❌ | اضغط لبدء/إيقاف \<hint\> **تلقائيًا** | اضغط لبدء/إيقاف **الوضع التلقائي لـ**\<hint\> | **Meaning inversion.** Renders "اضغط لبدء/إيقاف فوريغانا تلقائيًا" = "press to start/stop furigana **automatically**". تلقائيًا is a free accusative adverb, so inside a verbal sentence it binds to the nearest verbal element — بدء/إيقاف — and the auto-ness lands on the *starting and stopping*. But the hotkey is the **manual** trigger for the **automatic** mode. The sibling row proves the right pattern: `hotkey_auto_translation_title` = "اضغط لبدء/إيقاف **الترجمة التلقائية**" — an *adjective* bound to its noun, which survives embedding. Two rows, same section, same slot, one broken. الوضع التلقائي is the file's own established term (`settings_hide_overlays_during_auto_mode`, `settings_overlay_mode_subtitle`) and is **gender-safe**: the placeholder attaches via لـ, so nothing has to agree with a runtime فوريغانا vs بينيين (an adjective التلقائي/التلقائية would have to guess). Alt, if the exact live-mode label must be preserved: «\<hint\> تلقائيًا» in guillemets — the quotes bound the label so the adverb cannot escape, matching the file's convention of quoting UI labels (`status_hold_hint`, `overlay_hide_controls_message`). **Do NOT also "fix" `hotkey_auto_hint_dialog_title`** — see Clean areas. |
| `ocr_source_label` | ⚠️ | تم التعرف على النص بواسطة %1$s | **تمت القراءة بواسطة** %1$s | Glossary **hard constraint**: this must mirror the *structure* of the committed `translation_source_label` = "**تمت الترجمة بواسطة** %1$s" (line 278), the way ja swaps 翻訳→読み取り and ru swaps Перевод→Распознано. The delta instead translated the English afresh: تمت→تم, and the masdar replaced by a verb phrase (التعرف على النص). The two attribution lines render one under the other on the same result card (source line, translation line), and the new one is ~70% longer (5 words vs 3) on a muted single-line label. تمت القراءة restores the [تمت + masdar + بواسطة] frame and matches ja 読み取り ("reading") exactly. |
| `tr_service_status_usage_today_fmt` | ⚠️ | اليوم: %1$s **رمز** | **التوكنات اليوم:** %1$s | **Two defects, one line.** (a) *Term collision*: the same delta uses **رمز** for *language code* — `llm_prompt_kw_source_code_desc` ("رمز لغة المصدر، مثل ja") and `llm_prompt_kw_target_code_desc`. رمز appears nowhere else in the file, so all three uses are new and one word now carries two terms of art inside the same LLM feature. "اليوم: 12,345 رمز" reads as "12,345 **codes**". (b) *Number agreement*: 12,345 ends in 45 → 11–99 band → tamyīz manṣūb → **رمزًا**, not رمز. Token counts are nearly always in that band, so the **dominant** case is ungrammatical. The suggested label-then-value form fixes both at once: it dodges number agreement entirely (the pattern this report already recommended for `settings_capture_displays_count`) and توكن is the standard Arabic rendering of the LLM sense. Minimal alt, fixing only the collision: "اليوم: %1$s توكن". |
| `misc_colloquial` (+ `misc_slang`) | ⚠️ | عامّي / دارجة | **محكي** / دارجة | **Informality cluster collapses.** The glossary requires these four to stay distinguishable — they render side by side on one word. But **العامية and الدارجة are the two standard Arabic synonyms for the identical thing** (colloquial/vernacular Arabic; the Mashriq says عامية, the Maghreb says دارجة). A reader sees the same tag twice. Keep **دارجة** for slang — it anchors `misc_internet_slang` = دارجة الإنترنت and `misc_manga_slang` = دارجة المانغا, a coherent system worth preserving — and move *colloquial* off it. محكي ("spoken", as in العربية المحكية) is the Arabic-linguistics term for everyday spoken language and is unmistakably distinct from دارجة. Cluster then reads محكي / غير رسمي / … / دارجة. |
| `misc_familiar` | ⚠️ | حميمي | **ودّي** | حميمي is *emotional* intimacy ("intimate, close friend"). The JMdict `fam` tag is a **register** — casual speech used with intimates — not an emotional quality. It also collides in feel with `misc_endearing` = **تحبّبي** (affectionate), which sits in the same chip row. ودّي reads as a tone/register and stays distinct from both تحبّبي and غير رسمي. |
| `update_error_retry` | ⚠️ | حاول مرة أخرى | **إعادة المحاولة** | This is a **button**, and it is the only imperative among them. Every other delta button is a masdar: تجاهل، إزالة، حذف، نسخ، تنزيل وتثبيت، فتح الإعدادات، الحفظ على أي حال، استخدام التحديد، تشغيل التحديد، حذف النموذج، الاحتفاظ بالنموذج، عرض ملاحظات الإصدار. And the file **already ships the noun**: `backend_cooldown_retry_at`/`_on` = "**إعادة المحاولة**" (lines 1516/1518). إعادة المحاولة is also Android's own Arabic for Try again / Retry, so it matches what the user sees system-wide. Note the imperative is *correct* where it already appears — in body prose (`update_error_incomplete`, `update_error_verification`, `anki_send_failed_message`, `yomitan_*`). Only the button is wrong; do not touch the prose. |
| `floating_menu_capture_screen` ↔ `floating_menu_btn_capture_region` | ⚠️ | التقاط\nالشاشة (new) vs **منطقة\nالالتقاط** (existing, line 1045) | keep the new one; align the existing → **التقاط\nالمنطقة** | These are the **two states of one button** (per the EN comment: the label shown "while the region is full screen"). EN keeps one shape — [Capture]\n[object] — for both. Arabic flips the word order between them and shares nothing. Worse, the *existing* label reads as a **noun** ("the capture region") where EN means an **action** ("capture the region"). The new delta string has the right shape; the old one should follow it. The fix lands on the existing string — flagged here because the brief puts delta-vs-existing drift in scope. |
| `game_audio_trim_use_tts` | ⚠️ | استخدام تحويل النص إلى كلام بدلاً منه | **تحويل النص إلى كلام بدلاً منه** | **Truncation.** 37 chars on a *secondary text button* in the trim editor, sitting beside `game_audio_trim_no_audio` = "بدون صوت" (8). EN is "Use TTS instead" (15) — the blow-up comes from correctly expanding the TTS initialism to the file's established تحويل النص إلى كلام (**keep that**; it matches `audio_source_tts_name`). Dropping استخدام recovers ~7 chars and loses nothing: on a button the action is implied. |
| `settings_debug_log_trace` | 💬 | تسجيل تتبُّع سجل الترجمة | تسجيل تتبُّع **لسجل** الترجمة | Four-noun idafa chain (تسجيل → تتبُّع → سجل → الترجمة) with a س-ج-ل root echo (*tasjīl … sijill*). Grammatical, but hard to parse at a glance. Debug-only row, hence 💬. |
| `update_error_no_space` | 💬 | لا توجد مساحة **حرة** كافية… | لا توجد **مساحة كافية**… | حرّ is the wrong sense of "free" (at liberty, not vacant); the vacancy sense is خالية/فارغة, or just drop the adjective. The file's own dominant term for this state is "مساحة **غير كافية**" (`yomitan_no_space_title`, `yomitan_import_summary_no_space`) and مساحة تخزين elsewhere. Only 💬 because `yomitan_no_space_message` already ships "المساحة الحرة" — so this is a file-wide polish item, not delta drift. |
| `history_delete_confirm_title` | 💬 | حذف هذا **المُدخَل**؟ | حذف هذا **السطر**؟ | The surrounding Arabic history strings call these items **سطر**: `history_clear_confirm_message` ("كل **سطر** محفوظ"), `history_empty_none` ("تظهر **الأسطر**"). EN mixes "entry"/"line" too, so the delta is faithful — but السطر reads more naturally and matches the dialog body, which shows the line itself. |
| `settings_ocr_use_manga_subtitle` | 💬 | …**وهو** مكمّل لأداة OCR المحددة… | …**MangaOCR** مكمّل لأداة OCR المحددة… | The brand name is dropped from EN's third sentence ("MangaOCR is a supplement to the selected OCR"). The antecedent is recoverable from the toggle title directly above, so this is safe — noting only that the name is lost where EN repeats it deliberately. |
| `misc_yojijukugo` | 💬 | تعبير رباعي الأحرف | (keep) | Correct call — the glossary says describe it where no native term exists, and Arabic has none. Flagging only as the **longest chip in the set** (18 chars, vs `pos_noun` = اسم at 3): eyeball it in the chip row before shipping. |

## Clean areas (delta)

**The six-way plural is correct in every category — the headline risk, and it passed.** `settings_yomitan_count_summary` carries all six Arabic CLDR categories, and each is grammatically right *for its own count range*, read with a real number:
- **zero** `تم استيراد 0 قاموس` ✓ — digit + singular, matching the four existing AR plurals.
- **one** `تم استيراد قاموس واحد` ✓ — digit-less, exactly as [`l10n-language-parameters.md`](../docs/l10n-language-parameters.md) sanctions for Arabic.
- **two** `تم استيراد قاموسين` ✓ — and this is the subtle one. **قاموسين, not قاموسان**: استيراد is a masdar and the dual is its مضاف إليه, so the **genitive** dual is required. (Contrast the committed `word_detail_senses_count`, where two = **معنيان** — nominative, because there the noun is a standalone label. Both are right in their own frames; the translator got the frame right.)
- **few** (3–10) `تم استيراد 3 قواميس` ✓ — plural genitive; قواميس is a diptote (صيغة منتهى الجموع) so it takes fatḥa with no tanwīn, which is invisible unvocalized.
- **many** (11–99) `تم استيراد 11 قاموسًا` ✓ — singular accusative tamyīz, **and the tanwīn alif is written** (قاموسًا). This is the exact form the brief asked me to verify against the `word_detail_chars_count` precedent (حرفًا), and it matches.
- **other** (100+) `تم استيراد 100 قاموس` ✓ — singular genitive.

The `example=` attributes on the four new xliff:g spans (zero=0, few=3, many=11, other=100) diverge from EN — but EN only *has* one/other, so there is nothing to copy for the other four, and these values match the file-wide convention already set by `word_detail_senses_count`, `word_detail_chars_count`, `lang_search_match_count` and `dictionary_entries_count`. Not a violation.

**RTL / bidi.** Only two delta strings open with a non-Arabic run, and **both are safe**:
- `hotkey_auto_hint_dialog_title` = `%1$s تلقائيًا` — the placeholder is **not Latin at runtime**: `hint_label_furigana_lower` / `_pinyin_lower` are localized to **فوريغانا / بينيين** in this very file (lines 1036–1037), so the line opens Arabic and the base direction is RTL. It is also **byte-identical to the committed, previously-reviewed `live_mode_auto_with_hint`** (line 988) — which is itself the form *this report's own 2026-06-23 round recommended and got applied*. Correct and consistent; **leave it alone.**
- `service_llm_badge` = `LLM` — a bare initialism with no Arabic around it; firstStrong laying it LTR is right, and it matches the `audio_source_commons_name` precedent.

Everything else opens Arabic. I traced the trickiest mixed runs through the UBA by hand and they resolve correctly: `{N}:` in `llm_prompt_advisory_missing_count` (the curly braces are Bidi_Mirrored, and the mirroring + reordering cancel so the reader sees `{N}` with the colon correctly on its left); `إزالة OpenAI؟` in `tr_service_remove_title_fmt` (؟ is U+061F, Bidi class **AL** — strong RTL — so it lands left of the brand, correctly); `المفتاح ••••4f2a` in `tr_service_key_tail_fmt` (the bullets stay right of the hex tail, i.e. *before* it in reading order). Zero bidi control chars, consistent with the file's 1181-line no-RLM precedent.

**The three-way Remove / Delete / Clear split is exactly right** — the thing the glossary most expects to drift. Services are **أزيلَ**: `tr_service_remove_confirm` = إزالة, `tr_service_delete_cd` = إزالة الخدمة. Entries and models are **حُذِفَ**: `history_action_delete` = حذف, `settings_ocr_disable_delete` = حذف النموذج. All history is **مُسِحَ**: `history_clear_menu` = مسح السجل, `history_clear_confirm_title` = مسح كل السجل؟. And `tr_service_remove_message` keeps both verbs apart within one sentence ("**إزالة** الخدمة من القائمة و**حذف** مفتاح API") exactly as EN does.

**Number-noun agreement around the other placeholders.** `settings_ocr_disable_manga_msg` isolates the size in parentheses — "(68 MB)" — so agreement never arises, and the alternative-question أم (not أو) is the correct particle. `update_error_no_space` puts the Arabic word first inside the parens ("المطلوب 230 MB"), making it a nominal sentence and embedding the Latin run safely. `game_audio_trim_duration` abbreviates seconds to **ث**, which looks like drift (the file spells out ثانية / ثانيتين elsewhere) but is in fact a **deliberate dodge**: spelled out, one fixed string would have to produce both "2.4 ثانية" and "147 ثانيةً" — impossible. The abbreviation doesn't inflect. Correct call; noting only that it is the file's first use of it.

**Terminology.** Checked each glossary term against what the **committed** file already uses, not against English: **موجّه** (prompt) is used in all 14 `llm_prompt_*` strings with no drift to طلب/استعلام — and where EN itself says "*request*" in the row subtitles, AR correctly says **الطلب**, preserving EN's own distinction. **الكلمات المفتاحية** (keyword). **المزوّد** (Provider) matches the committed `tr_service_order_footer` ("لكل **مزوّد**"). **خدمة ترجمة** matches the committed page title `settings_cell_translation_services` = خدمات الترجمة. **السجل / سجل النصوص** (History) is one noun throughout. **اقتصاص** (Trim) + **التحديد** (selection) are consistent across all six `game_audio_trim_*`. **صوت اللعبة** (Game audio) reads as a noun phrase in both the pill and the section header. **LLM** stays Latin in all four places. **التراكبات** (`floating_menu_panel_overlays`) matches `settings_overlay_mode_subtitle` and `settings_hide_overlays_during_auto_mode` verbatim. **الترجمة المباشرة** (live translation) vs **الوضع المباشر** (live mode) preserves EN's own distinction. The **"captured"** verb is the established **الملتقَط/الملتقَطة** family in all three places the glossary names (`settings_cell_history_summary_on/off`, `history_toggle_subtitle`) plus `error_single_app_not_fullscreen` — no second verb introduced. The **لـ / بـ glue-with-a-space** before a Latin run (`لـ LLM`, `لـ PlayTranslate`) matches the committed pattern at lines 134/260/268/390/392/417/600.

**Grammar sampled with real values.** `anki_game_audio_permission_denied` — "يبقى تسجيل صوت اللعبة **معطّلًا**" is accusative as the خبر of يبقى, with the tanwīn alif written. `service_account_required` / `_free` / `service_no_account_required` — "يتطلب **حسابًا**" / "لا يتطلب **حسابًا**", accusative, correct and parallel across the trio. `error_single_app_not_fullscreen` — "**ستُستأنف**", feminine, agreeing with الترجمة.

**The other three `misc_*` clusters hold.** *Offensiveness*: تحقيري / مسيء / بذيء / شتيمة — four genuinely distinct words (disparaging / offensive / obscene / insult); شتيمة is a noun where the other three are adjectives, but the family already mixes forms in both languages (لغة الأطفال، تعبير نسائي، محاكاة صوتية are nominal, mirroring EN's "Children's", "Internet slang", "Four-character compound"). *Obsolescence*: مهجور / بائد / قديم الطراز / تاريخي — distinct; مهجور is the classical lexicographic label for an archaic word, and بائد ("extinct") carries the stronger "no longer exists at all" of *obsolete*. *Honorifics*: تعظيمي / تواضعي / مهذب — cleanly map to sonkeigo / kenjougo / teineigo. `misc_kana_only` / `misc_kanji_only` keep kana/kanji as loanwords in Arabic script (كانا / كانجي), consistent with the file's فوريغانا / بينيين. Register and form match the committed `pos_*` siblings (bare classical terms: اسم، فعل، صفة) — nouns there, adjectives here, which is right, since EN does the same.

**Deliberate decisions honored.** `stream_kind_share_one_app` = مشاركة تطبيق واحد and `_entire_screen` = مشاركة الشاشة بأكملها match AOSP SystemUI's Arabic, and `stream_kind_prompt_message` **re-uses both labels byte-for-byte** inside its body — the cross-reference is intact. `llm_prompt_kw_source_desc` / `_target_desc` correctly keep **Japanese** / **English** in Latin. `llm_status_low_memory_badge` untouched.

## Needs in-app RTL verification (delta)

- `tr_service_key_tail_fmt` — "المفتاح ••••4f2a": the bullets are neutrals and the tail is a digit+letter run whose leading digit resolves to AN (Arabic Number) after an AL. Confirm the tail sits *left* of the bullets and the bullets don't jump.
- `llm_prompt_advisory_missing_*` / `_fatal_missing_*` — the `{token}` literals with mirrored curly braces. They should read `{N}` / `{source}` with punctuation on the left; confirm no brace flips visually.
- `game_audio_trim_duration` — "تم تحديد 2.4 ث · تم تسجيل 147 ث": two number runs and a middle dot separator on one line, above the waveform *and* as a card-editor row title.
- `settings_ocr_disable_manga_msg` — paren mirroring around "(68 MB)".
- Chip row width: `misc_yojijukugo` (تعبير رباعي الأحرف), `misc_internet_slang`, `misc_manga_slang`, `misc_onomatopoeia` — the four longest.
- `game_audio_trim_use_tts` on the trim editor's secondary button row (see finding).
- `probe_initializing` = جارٍ التهيئة… in its ~1.5 s chip (consistent with the file's جارٍ + masdar progress pattern, but it is a small chip).

## Verdicts (delta)

- Mechanical: **pass** — 0 🛑; resources build.
- Plurals: **pass** — all six categories, each correct for its range, including the accusative tanwīn on `many` and the genitive dual on `two`.
- RTL / bidi: **pass** — no unsafe Latin-first string; the one that looked unsafe resolves to Arabic at runtime.
- Terminology: **pass with one collision** — رمز doing double duty as *code* and *token*.
- `misc_*` clusters: **fix two** — عامّي/دارجة collapse, and حميمي's wrong sense.
- Register: **pass with one slip** — the `update_error_retry` imperative among masdar buttons.
- Grammar around placeholders: **pass with one inversion** — `hotkey_auto_hint_title`.
- Overall: **fix-then-ship** — 1 ❌, 7 ⚠️, 5 💬; no build-breakers.

---

## Delta review round 2 — 2026-07-14

Fresh, independent re-derivation of all 174 delta keys against EN, with the round-1
corrections in place. **Primary target: regressions introduced by the fixes.**

Mechanical layer re-verified programmatically over the 174: placeholder parity
174/174; every `<xliff:g>` span (inner text, `id`, `example`) byte-identical to EN;
the eight bare `{text} {strings} {source} {source_code} {target} {target_code} {N}
{context}` literals intact and Latin; `\n` preserved in `floating_menu_capture_screen`;
no unescaped `'`; `<plurals>` carries exactly the six Arabic CLDR categories with a
`%d` in every category that needs one; **zero** bidi control chars (matches the file's
1181-line no-RLM convention); all **38 `misc_*` labels byte-distinct** (`renderMisc`
calls `.distinct()`, so a duplicate would silently collapse — none does), none
contains the `" · "` join separator, and none collides with a `pos_*` label;
`:app:processDebugResources` **BUILD SUCCESSFUL**. **No 🛑.**

Of the 13 strings round 1 changed, **11 are correct and 2 regressed.** Both regressions
are below, plus one thing round 1 missed.

## Findings (round 2)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| `hotkey_auto_hint_title` | ❌ | اضغط لبدء/إيقاف الوضع التلقائي **لـ** ⟦%1$s⟧ | اضغط لبدء/إيقاف **«**⟦%1$s⟧ **تلقائيًا»** | **Round-1 regression — two defects.** **(a) The `لـ ` glue is orthographically broken here.** `لـ` is lam + **TATWEEL (U+0640)** + space: a device that exists *only* to carry an Arabic prefix particle onto a **non-joining Latin** token. All 17 other tatweels in the file prove it — every one precedes `PlayTranslate`, `DeepL`, `JPMN`, `LLM`, `http://`, `§5(b)`, or a `%1$s` that is a brand (`llm_backend_get_key_title_fmt`→"OpenAI", `overlay_hide_controls_title`→app name). But **this `%1$s` is Arabic at runtime**: `HotkeysSettingsActivity.kt:116` passes `hintLabel` = `overlay_mode_option_furigana`/`_pinyin` = **فوريغانا / بينيين** (values-ar 1077/1079; the other candidate, `hint_label_*_lower` at 1036/1037, is Arabic too). So the row renders **«الوضع التلقائي لـ فوريغانا»** — a lam with a dangling connector stroke, a space, then the word. Correct Arabic prefixes the lam directly (لفوريغانا). Round 1 justified the لـ by citing "the committed pattern at lines 134/260/268" — but that is the *Latin* pattern; it mis-transferred. **(b) It breaks the mode's cross-reference.** EN names this mode identically in all three places it appears — `hotkey_auto_hint_title` ("Tap to start/stop **Auto {Furigana}**"), `hotkey_auto_hint_dialog_title` ("**Auto {Furigana}**") and the committed floating-menu `live_mode_auto_with_hint` ("**Auto {Furigana}**"). AR now has **three** names: الوضع التلقائي لـ فوريغانا on the row vs **فوريغانا تلقائيًا** in the dialog *and* the menu. The suggested form is **round 1's own stated alternative** and fixes both at once: no tatweel; the quoted span is **byte-identical** to `hotkey_auto_hint_dialog_title` and `live_mode_auto_with_hint`, restoring the 3-way cross-reference; and the guillemets bound the label so `تلقائيًا` still cannot escape and bind to `بدء/إيقاف` — which was round 1's original (correct) objection. Guillemets are the file's own convention for quoting UI labels (27 pairs; `status_hold_hint` quotes two Arabic labels exactly this way) and are Bidi_Mirrored, so they mirror correctly in the RTL paragraph. |
| `game_audio_trim_use_tts` | ⚠️ | تحويل النص إلى كلام بدلاً منه (29) | **استخدام تحويل النص إلى كلام** (27) | **Round-1 regression — it cut the wrong word.** Round 1 dropped `استخدام` for width. But `game_audio_trim_save` — **the button beside it in the same row** (`activity_game_audio_trim.xml` 87–114: `btnTrimUseTts`, `btnTrimNoAudio`, Space, `btnTrimSave`) — is **استخدام التحديد**. EN deliberately parallels the pair: "Use TTS instead" / "Use selection". AR now keeps the verb on the *short* button and strips it from the *long* one, so a bare noun phrase ("text-to-speech instead of it") sits next to a proper action noun. `بدلاً منه` is the droppable half anyway: **منه** ("of **it**") has no on-screen antecedent — and when the sibling button reads `بدون صوت` there is no audio for it to refer to. The suggestion restores the استخدام X parallel, keeps the file's established TTS term (تحويل النص إلى كلام = `audio_source_tts_name` — do **not** shorten to Latin "TTS"; pt-BR's "Usar TTS" is a measured locale-specific exception), and is **2 chars shorter than the current text**, so it is not a width regression. The row is tight either way (29+8+15 Arabic chars across three `wrap_content` buttons) — eyeball on device regardless. |
| `cd_change_source_language`, `cd_change_target_language`, `llm_prompt_kw_source_code_desc`, `llm_prompt_kw_target_code_desc` | ⚠️ | تغيير **لغة المصدر** / تغيير **اللغة الهدف**  ·  رمز **لغة المصدر** / رمز **اللغة الهدف** | **تغيير اللغة المصدر** / تغيير اللغة الهدف  ·  **رمز اللغة المصدر** / رمز اللغة الهدف | **Round 1 missed this.** One English pattern → two Arabic constructions, and they are **paired**: source uses iḍāfa (bare **لغة** المصدر), target uses apposition (definite **اللغة** الهدف). The two `cd_change_*` are the contentDescriptions of the two **adjacent** language chips (TalkBack reads them back to back); the two `kw_*_code_desc` are two **adjacent** rows of the same 8-row keyword legend. EN is perfectly symmetric in both pairs. Worse, "target language" appears in two forms inside that one legend: `llm_prompt_kw_target_desc` = "الاسم الإنجليزي **للغة** الهدف" vs `llm_prompt_kw_target_code_desc` = "رمز **اللغة** الهدف". The committed file already settled the form — **apposition**: `anki_content_sentence_translation_desc` = "إلى **اللغة الهدف** التي اخترتها", `anki_content_sentence` = "**الجملة المصدر**". So align the two *source* strings to it; the two target strings already match. Both constructions are grammatical — this is a one-term-one-translation fix (reviewing rule 3), not a grammar fix. **`llm_prompt_kw_source_desc` / `_target_desc` need no change**: لـ+لغة and لـ+اللغة both surface as **للغة**, so they are already spelled compatibly with either standard. |
| `misc_familiar` | 💬 | ودّي | (keep) | Round 1's حميمي→ودّي is sound and I concur: it is byte-distinct from `misc_endearing` (تحبّبي) and `misc_informal` (غير رسمي), and it reads as a tone rather than emotional intimacy, which was the point. Noting only that modern ودّي is overwhelmingly "amicable/friendly" (مباراة ودية، علاقات ودية) — a *disposition* — where JMdict `fam` is a *register*. No single-word Arabic register label lands closer without re-colliding with تحبّبي, so **keep** unless a native reviewer prefers حميم. |

## Round-1 fixes re-derived and confirmed (no regression)

The other 11 all hold up under fresh derivation:

- **`ocr_source_label`** = تمت القراءة بواسطة ⟦%1$s⟧ ✓ — now mirrors the committed `translation_source_label` (line 278) = "تمت الترجمة بواسطة ⟦%1$s⟧" frame-for-frame ([تمت + masdar + بواسطة]). The two attribution lines stack on the same result card; they now read as a set. Matches ja's 翻訳→読み取り swap.
- **`tr_service_status_usage_today_fmt`** = التوكنات اليوم: ⟦%1$s⟧ ✓ — **both** defects gone. Verified programmatically: **توكن now appears exactly once in the whole file**, and رمز is left to mean *code* in `llm_prompt_kw_source_code_desc`/`_target_code_desc` — collision cleared. And the label-then-value form dodges the tamyīz problem entirely: the old "%1$s رمز" would have needed **رمزًا** for 12,345 (ends 45 → 11–99 band), i.e. the dominant case was ungrammatical. Now no number-noun agreement arises at all. توكن is a transliteration rather than an Academy term, but the Academy-ish alternative (الرموز المميّزة) re-collides with رمز — which is exactly what the fix was for. Keep.
- **`update_error_retry`** = إعادة المحاولة ✓ — byte-matches the committed `backend_cooldown_retry_at`/`_on` (1516/1518) and Android's own Arabic for Retry. The imperative/masdar split is now **systematic**, not accidental: `حاول مرة أخرى` survives in exactly the 9 *body-prose* strings (`update_error_incomplete`, `_verification`, `anki_send_failed_message`, `yomitan_*`, …) and **zero** buttons; every delta button is a masdar (تجاهل، إزالة، حذف، نسخ، تنزيل وتثبيت، فتح الإعدادات، الحفظ على أي حال، استخدام التحديد، تشغيل التحديد، حذف النموذج، الاحتفاظ بالنموذج، عرض ملاحظات الإصدار، إعادة تعيين). Correctly left the prose alone.
- **`error_capture_blocked_secure`** = التطبيق الملتقَط يحظر… ✓ — and this is better than EN, which says "**this** app blocks screen capture" (ambiguous: could read as PlayTranslate itself). AR disambiguates to *the captured app*, matching the string's own comment and its sibling `error_single_app_not_fullscreen`. The الملتقَط/الملتقَطة family is now used in all 6 places it belongs and nowhere else.
- **`history_delete_confirm_title`** = حذف هذا السطر؟ ✓ — and **مُدخَل is now fully gone from the History surface** (verified file-wide: the only surviving مدخل is `anki_content_expression` = "الكلمة / المدخل", the dictionary-*headword* sense — a different domain, no collision). سطر is now the single noun across `history_clear_confirm_message`, `history_empty_none`, and this dialog.
- **`update_error_no_space`** = لا توجد مساحة كافية… ✓ — حرّ (at liberty) correctly dropped; now aligned with `yomitan_no_space_title` (مساحة غير كافية).
- **`settings_debug_log_trace`** = تسجيل تتبُّع لسجل الترجمة ✓ — the لـ breaks the 4-noun iḍāfa chain and it parses cleanly now. (Note this لـ is a *plain* lam on an Arabic word — **no tatweel** — which is exactly what `hotkey_auto_hint_title` should have done. The two fixes were applied inconsistently.)
- **`misc_colloquial`** = محكي, **`misc_slang`** = دارجة ✓ — distinct, and the دارجة / دارجة الإنترنت / دارجة المانغا system is coherent and worth having preserved. Honest caveat: دارجة most literally means *colloquial*, so it is doing "slang" duty; but Arabic has no crisp native slang≠colloquial split, the two labels are unmistakably different words, and محكي (cf. العربية المحكية) reads correctly as colloquial and pairs neatly against `misc_literary` = أدبي. Works.
- **`misc_female_speech` / `misc_male_speech`** = لغة النساء / لغة الرجال ✓ — a shift from "term" to "language", but sanctioned by the upstream JMdict tags themselves ("female **term or language**") and by the Japanese label they render (女性語, literally "women's language"). It also builds a coherent trio with `misc_childrens` = لغة الأطفال. Distinct, correct width. Fine.

## Clean areas (round 2)

**The six-way plural, re-read at every count band with a real number.** `settings_yomitan_count_summary` is correct in all six, and the two subtle ones are genuinely right:
- **two** = `تم استيراد قاموسين` — **قاموسين, not قاموسان**. استيراد is a masdar and the dual is its مضاف إليه → **genitive** dual (-ayn). Contrast the committed `word_detail_senses_count` where two = **معنيان** (nominative) because there the noun is a standalone label. Different frames, both right.
- **many** (11–99) = `تم استيراد 11 قاموسًا` — singular accusative tamyīz **with the tanwīn alif written**. This is the form MT most often misses.
- **few** (3–10) = `3 قواميس` (plural genitive; قواميس is a diptote, so no tanwīn — invisible unvocalized) · **other** (100+) = `100 قاموس` (singular genitive) · **one** = digit-less `قاموس واحد` · **zero** = `0 قاموس` (and per the EN comment the cell only renders once dictionaries exist, so zero never fires).

**Number-noun agreement with real values dropped in, across the whole delta.** Every contact point dodges or satisfies agreement: `game_audio_trim_duration` abbreviates to **ث** (one fixed string cannot produce both "2.4 ثانية" and "147 ثانيةً" — the abbreviation doesn't inflect; correct call); `settings_ocr_disable_manga_msg` isolates the size in parens; `update_error_no_space` fronts the Arabic ("المطلوب 230 MB"); `tr_service_status_usage_today_fmt` now sidesteps it entirely (above). And the **بضع/بضعة polarity is correct in both places it occurs** — `anki_game_audio_row_subtitle` = "آخر **بضع** دقائق" (دقيقة fem → بضع, no ة) and `settings_llm_context_subtitle` = "آخر **بضعة** أسطر" (سطر masc → بضعة, with ة). That is the classic Arabic gender-polarity trap and it is right both times.

**RTL / bidi at the Latin-token seams — the brief's priority.** Programmatic sweep: exactly **two** delta strings open with a non-Arabic run, and both are safe — `hotkey_auto_hint_dialog_title` (`⟦%1$s⟧ تلقائيًا`, where `%1$s` is **فوريغانا/بينيين**, Arabic at runtime, so the paragraph is RTL — round 1's call confirmed by tracing the code) and `service_llm_badge` (bare `LLM`, no Arabic around it; firstStrong LTR is right, matching the `audio_source_commons_name` precedent). Everything else opens Arabic — including `ocr_picker_message`, which deliberately fronts **تقنية** so the line doesn't start on `OCR`. Zero bidi control chars, consistent with the file's no-RLM precedent. The three tatweel seams in the delta that *are* correct (`settings_header_advanced_llm` → `LLM`, `update_unknown_sources_message` and `update_error_wrong_package` → `PlayTranslate`) all precede genuine Latin.

**Cross-references intact.** `stream_kind_prompt_message` re-uses **both** choice-button labels byte-for-byte inside its body (مشاركة تطبيق واحد / مشاركة الشاشة بأكملها) — the AOSP-verbatim wording is preserved on both sides. `settings_ocr_use_manga_subtitle`'s "لا يُنصح به **للترجمة التلقائية**" matches `hotkey_auto_translation_dialog_title` = الترجمة التلقائية. `history_action_anki` and `cd_add_to_anki` are identical by design.

**Terminology.** Re-checked against the *committed* file rather than English: **موجّه** (prompt, 14 strings, no drift to طلب/استعلام — and where EN itself says "*request*" in the row subtitles, AR correctly says **الطلب**, preserving EN's own distinction); **المزوّد**; **الكلمات المفتاحية**; **السجل / سجل النصوص**; **اقتصاص + التحديد**; **التراكبات**; **الملتقَط**; **إمكانية الوصول**. The three-way **إزالة (service) / حذف (entry, model) / مسح (all history)** split holds, and `tr_service_remove_message` still keeps إزالة and حذف apart inside one sentence exactly as EN does.

**Settled decisions honored** (checked, not re-litigated): AOSP share-button wording; `llm_prompt_kw_source_desc`/`_target_desc` keeping "Japanese"/"English" in Latin; `llm_status_low_memory_badge`'s dash; the `misc_*` tags not truncating (they wrap in one `TextView`), so no label was shortened for width.

## Needs in-app RTL verification (round 2)

Unchanged from round 1, plus one new item:
- **`misc_*` chip row is mixed-script by design.** `renderMiscText` joins with `" · "` and `MiscVocabulary.isPassthrough` **passes domain/gazetteer tokens through raw in English**, so an Arabic row can render `محكي · مجازي · medicine`. Neutral separators between an Arabic run and a Latin run — worth one eyeball. Not a string defect (it's the render contract), so not filed.
- `tr_service_key_tail_fmt` — "المفتاح ••••4f2a": bullets are neutrals, and the tail's leading digit resolves to AN after an AL run while `f2a` is L. Densest seam in the delta.
- `game_audio_trim_duration` — two number runs + a middle dot on one line.
- `llm_prompt_advisory_*` / `_fatal_missing_*` — the `{token}` literals; curly braces are Bidi_Mirrored.
- `settings_ocr_disable_manga_msg` / `update_error_no_space` — paren mirroring around "(68 MB)" / "(230 MB)".
- The trim editor's three-button row (see `game_audio_trim_use_tts`).

## Out of delta — informational only, not a finding, do not edit

The committed **`lang_section_offline_models_subtitle`** (line 260) carries the *identical* defect to the `hotkey_auto_hint_title` ❌: `"…دون اتصال لـ ⟦%1$s⟧ ← ⟦%2$s⟧…"`, where `%1$s`/`%2$s` come from `Language.displayName()` → `getDisplayLanguage(Locale.getDefault())`, which returns **Arabic** on an Arabic device ("اليابانية"). So it too renders a dangling `لـ ` before an Arabic word. Flagged only to establish that this is a **real defect class**, not a house convention — the file has no intentional precedent for tatweel-before-Arabic, which is why the delta must not add a second instance.

## Verdicts (round 2)

- Mechanical: **pass** — 0 🛑; resources build.
- Regressions from round 1: **2 of 13 fixes regressed** — `hotkey_auto_hint_title` (❌) and `game_audio_trim_use_tts` (⚠️). The other 11 are correct.
- Plurals: **pass** — six categories, each right for its range, including the genitive dual and the accusative tanwīn.
- Number-noun agreement: **pass** — including both بضع/بضعة polarity calls.
- RTL / bidi: **pass, with one orthography break** — no unsafe Latin-first string; the break is the `لـ ` tatweel above.
- `misc_*` (38 labels): **pass** — all byte-distinct (so `.distinct()` collapses nothing), all four clusters separable after the edits.
- Terminology: **fix one** — the source/target language iḍāfa-vs-apposition split (4 keys, 2 edits).
- Overall: **fix-then-ship** — 1 ❌, 2 ⚠️, 1 💬; no build-breakers.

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
quotes; `<plurals>` categories exactly zero/one/two/few/many/other. `./gradlew :app:processDebugResources`
is green. **No 🛑 build-breaking issues.**

### Findings (delta) — all applied

| name | severity | was | now | why |
|---|---|---|---|---|
| `settings_ocr_note_mlkit` | ⚠️ | "سريع حتى في الشاشات المزدحمة بالنص" | "لا يتباطأ حتى مع كثرة النص على الشاشة" | The English comment forbids reusing the literal Fast tier label; the first pass reused «سريع», the same word as `ocr_label_paddle_fast`, so the two rows read as the same tier sitting side by side in one list. |

### Clean areas (delta) — checked, no findings

All four new `<plurals>` carry the full six categories, with `one` and `two` digit-less as the file requires — سطر واحد / سطران, قاموس واحد / قاموسان — and few/many agreeing (أسطر / سطرًا; قواميس / قاموسًا). The dual is used where Arabic wants it: أداتا الكاميرا واستيراد الملفات in `settings_ocr_delete_camera_import_note`, قاموسان كانا محدّثين in `yomitan_collection_skipped_count`. ← (not →) separates the settings path in `slow_ocr_prompt_message`, matching `overlay_icon_a11y_required_message`. `update_none_message` reorders its two `<xliff:g>` spans so the sentence opens on الإصدار rather than a Latin token. `camera_no_text_hint` uses a comma where English uses an em dash. محرك (engine) stays distinct from أداة (tool) and نموذج (model) — all three meet in one sentence. مجموعة القواميس for the Yomitan collection is spelled out so it cannot be read as مجموعة, which the file already uses for a deck. `settings_support_check_updates_title_available` byte-matches `update_dialog_title` (تحديث متاح). Mixed Arabic + Latin brand + digits appear in `ocr_label_paddle_*`, `image_import_page_chip` and `update_none_message`; all are bidi-isolated by surrounding Arabic or by the numeric run itself. Formal MSA throughout. **RTL render on device still wants a human eye** — the mechanical layer cannot see mirroring.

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

**PASS.** One ⚠️ found and fixed, no ❌. RTL layout remains the one thing this pass cannot certify from source.

## Delta review 2026-08-04 (8 keys: one-tap card toasts, first-field guard, hide-translations toggle, waveform zoom hint)

Scope: `card_words_in_sentence`, `anki_added_sentence_success`, `anki_added_word_success`,
`game_audio_zoom_hint`, `anki_first_field_unmapped`, `anki_first_field_empty`,
`history_hide_translations_toggle_title`, `history_hide_translations_toggle_subtitle`.
Reviewed against the EN source and its translator comments; report only, no edits made.

Mechanical layer verified programmatically over the delta: every `<xliff:g>` span
byte-identical to EN (inner `%1$s`, `id` and `example` all unchanged, none split or
re-indexed); placeholder multisets identical to EN; `<b>`, `\n`, `\{ \}`,
`&lt;/&gt;/&amp;` counts match; no unescaped `'` or `"`; no duplicate `name`s and no
keys absent from EN; the brand `Anki` untranslated in all four strings carrying it.
`« »` remains the file's only quote pair (31 / 31, zero `“ ”`, zero `\"`), so the two
first-field strings convert EN's curly quotes correctly. **No 🛑 build-breaking issues.**

### Findings (delta)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| `anki_first_field_unmapped`, `anki_first_field_empty` | ⚠️ | «…من تحديد **الملاحظة**» / «…لتحديد **الملاحظة**» | **الملحوظة** | These two strings are the file's first and only use of Anki's *note* entity, and the entire reason EN introduces it (the file otherwise says بطاقة throughout) is to hand the reader a word to go find inside AnkiDroid. AnkiDroid's own Arabic calls that entity **الملحوظة** — 50 hits on the ملحوظ- lemma across the ten `values-ar` files sampled (إضافة ملحوظة, تحرير الملحوظة, نوع الملحوظات, حذف الملحوظات المحددة, لا يولِّد نوع الملحوظة الحالية أي بطاقات) — and reserves **ملاحظة** for the discourse marker «ملاحظة:» ("Note:") that opens its warning dialogs. So the chosen word is the one AnkiDroid uses for a *remark*, and تحديد الملاحظة reads to an AnkiDroid user as "identify the remark". Counter-consideration to weigh before applying: this file already diverges from AnkiDroid's Arabic on *deck* (مجموعة here, رزمة there) and that passed full review — but deck is a concept PlayTranslate renders in its own UI, whereas note exists in these strings only to be recognized in AnkiDroid's. |
| `anki_first_field_unmapped`, `anki_first_field_empty` | 💬 | «من **تحديد** الملاحظة» | «من **التعرّف على** الملحوظة» | عيّن and حدّد are thesaurus synonyms, so «عيّن قيمة … ليتمكن Anki من تحديد …» spends both on two different acts inside one eight-word sentence, and تحديد الملاحظة can momentarily parse as *specifying* the note — the act the imperative just asked for — rather than *telling one note from another*, which is what Anki's first-field checksum actually does. التعرّف على carries the recognize sense cleanly. **تمييز is not available**: `anki_words_helper` already spends it on "highlight" (اضغط على كلمة لتمييزها في البطاقة). Stacks with the row above; apply to both strings or neither, so "identify" stays one verb. |

### Clean areas (delta) — checked, no findings

**`card_words_in_sentence`** is not the calque it looks like. الكلمات في الجملة reuses the
file's own header template: `anki_group_words_count` ("Words on card") is already
الكلمات في البطاقة, so the card-back header and the review-sheet group header now read
as a matched pair. The tighter iḍāfa كلمات الجملة would be better isolated Arabic and
worse here, because it would break that pair — the locale file wins over the general
preference.

**`anki_added_sentence_success` / `anki_added_word_success`.** تمت agrees with the
feminine إضافة, and the frame matches the sibling `anki_added_no_audio`
(تمت الإضافة إلى Anki) and `anki_adding_in_progress` (جارٍ الإضافة إلى Anki), so the
one-tap toasts read as one family. The genitive heads بطاقة الجملة / بطاقة الكلمة reuse
`anki_mode_sentence` / `anki_mode_word` verbatim (جملة / كلمة), which is what makes the
toast do its job — EN's comment says the toast is where the silently-applied mode
becomes visible, and the contrasting word lands in the same slot in both strings. The
definite iḍāfa was checked for the competing "the card *of this* sentence" reading; both
readings leave the user with the right idea of what was created, so it is not a finding.

**`game_audio_zoom_hint`.** قرّب إصبعيك أو باعد بينهما is the standard Arabic
pinch instruction, not a rendering of the English verb "pinch" — باعَدَ takes بين, so
باعد بينهما is the more correct MSA government, not a wordier باعدهما. مقدار أكبر أو أقل
is the idiomatic أكبر/أقل pairing (as in بدرجة أكبر أو أقل), not a mismatched comparative
needing أصغر. On length: 58 characters sits mid-pack against the peers already shipped
(de 82, ru 68, tr 67, th 46, en 32), and the caption's `TextView` in
`app/src/main/res/layout/anki_game_audio_panel.xml` is `match_parent` × `wrap_content` at
11sp with **no `maxLines` and no `ellipsize`**, so the worst case is a second line inside
a 24dp-padded panel — never a clip. Length read from the layout, not guessed.

**`anki_first_field_unmapped` against the two-line toast clamp.** 53 Arabic characters
plus the field name, against EN's 50 plus the same name — no headroom was spent, and the
Arabic needs the same two lines the English already needs. The added head noun **للحقل**
before «%1$s» is load-bearing rather than padding: it gives the Latin field name an
Arabic anchor so the clause never runs preposition-straight-into-Latin, and it tells the
reader the quoted token is a field name. It also cannot be dropped for brevity without
reintroducing that bidi seam. «…» matches `anki_content_source_pick_title`, which already
quotes a field name this way, and عيّن matches that string's تعيين, so EN's "map" stays
one Arabic verb across the mapping flow (`anki_card_type_edit_mapping_row_label`
تعديل تعيين الحقول, `anki_card_type_basic_no_mapping` تعيين حقول). كوّن in
`anki_field_mapping_unconfigured` renders a *different* EN verb ("Configure") and is not
an inconsistency.

**`anki_first_field_empty`** mirrors EN's own card/note split faithfully
(بطاقة → الملاحظة → بطاقة), which is the right call: EN deliberately keeps both words,
and flattening them to بطاقة would delete the distinction the alert exists to explain.
The implied subject of يجب أن يحتوي is الحقل الأول (masculine) — agreement holds. Full
alert, so length is not a constraint.

**History block.** The toggle title إخفاء الترجمات is a maṣdar, matching every sibling in
the block (حفظ صور الالتقاط, الاحتفاظ بسجل النصوص) rather than an imperative; الترجمات is
the plural the app already uses (`onboarding_a11y_row_translate_sub`,
`overlay_icon_gesture_hold`). The subtitle reuses the two settled History terms instead
of inventing: **النص الملتقَط** joins الجمل الملتقَطة / التطبيق الملتقَط / النص الملتقَط
(`history_toggle_subtitle`, `settings_cell_history_summary_on|off`,
`error_single_app_not_fullscreen`, `tr_service_order_footer`), honouring the
"captured is the app's established verb" constraint; and **سطر** is the same row noun as
`history_delete_confirm_title`, `history_clear_confirm_message`, `history_empty_none` and
the `history_line_count` plurals. EN's row / line / entry all collapse into one Arabic
word here, which is correct — on screen they are one thing. ترجمته agrees with masculine
سطر. The indefinite object in اضغط على سطر follows the reviewed precedent in
`anki_words_helper` (اضغط على كلمة), and اضغط على is the file's single tap verb
(`status_idle`, `overlay_icon_gesture_hold`).

**Diacritics.** الملتقَط carries the same disambiguating fatḥa the file already uses
everywhere (passive ملتقَط, not active ملتقِط); عيّن and قرّب carry only the shadda. No
new tashkīl habit was introduced by this delta.

### RTL render notes (delta)

1. **No string opens on a Latin token.** Four of the eight embed Latin runs and all four
   keep them off the sentence head: `anki_first_field_unmapped` opens on عيّن,
   `anki_first_field_empty` on الحقل (EN opens on the quoted field name — the translator
   prepended the head noun for exactly this reason), and both `anki_added_*` open on تمت
   with `Anki` last. `anki_first_field_empty`'s second sentence flips to VSO —
   يستخدم Anki الحقل الأول — where EN is "Anki uses the first field…"; that flip is what
   keeps the brand out of the head position. The convention holds across the delta.

2. **Guillemets around an LTR field name.** In «`%1$s`» with a Latin value, both marks are
   bidi-neutral sitting between an Arabic (R) and a Latin (L) strong run, so UBA rule N2
   resolves them to the paragraph level (RTL); both are `Bidi_Mirrored`, so U+00AB renders
   at the **right** edge of the quoted run and U+00BB at the left — marks facing outward,
   the Arabic convention — with the Latin name laid out LTR inside them. Correct by
   construction, but this is the one case in the delta that wants a device eyeball with a
   real AnkiDroid field name, and with an Arabic-named field if the user has one. The
   trailing periods in both first-field strings are paragraph-final neutrals and will park
   at the far **left** of the last line; that is right, and looks wrong to an LTR reviewer.

3. **`card_words_in_sentence` is not rendered by Android.** It is baked into the Anki card
   back as `<div class="gl-section">` (`app/src/main/java/com/playtranslate/ui/PtNoteBuilder.kt:138`,
   fed from `AnkiSendPipeline.kt:192`). That class carries
   `letter-spacing:0.12em; text-transform:uppercase`
   (`app/src/main/java/com/playtranslate/ui/PtCardTemplates.kt:131-132`, mirrored in
   `app/src/main/java/com/playtranslate/ui/AnkiHtmlStylers.kt:163-164`), and its container
   `.pt-words` is `text-align:left` with no `dir` or `lang` anywhere on the emitted
   document. Two consequences on an Arabic UI: `text-transform:uppercase` is a **no-op**
   on Arabic script, so the header loses the size/weight contrast the Latin version buys
   from caps; and WebView applies `letter-spacing` **between the glyphs of a cursive
   script**, so الكلمات في الجملة renders with gaps opened inside each word. Both are
   code-side, in a template outside this review's scope — flagged, not fixed, and *not*
   a reason to shorten or change the translation. Note a `:lang(ar)` / `[dir=rtl]`
   override could not hook it as the template stands: nothing emits a `lang` or `dir`, so
   any fix has to be decided at build time (or `letter-spacing` dropped from
   `.gl-section` / `.gl-pos` unconditionally).

### Verdict (delta)

**PASS with one ⚠️.** Report only — `values-ar/strings.xml` was not edited. Mechanical
layer clean. One ⚠️ (الملاحظة → الملحوظة, spanning `anki_first_field_unmapped` and
`anki_first_field_empty`) and one 💬 stacking on the same two keys; the other six keys are
clean, and three of them are clean specifically because they reused an in-file precedent
rather than translating the English afresh. RTL geometry still wants a device pass — the
guillemet-around-field-name case in the two first-field strings is the thing to look at.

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
| yomitan_update_repair_message | ❌ | «…مرة أخرى **ليعمل** مع هذا الإصدار…» | «…مرة أخرى **لتعمل** مع هذا الإصدار…» | Agreement break. The subject of the purpose clause is بيانات — a non-human sound feminine plural, which takes **feminine singular** verb agreement (تعمل), not masculine يعمل. The masculine form silently re-points the clause at القاموس, which is not what EN says: "The **data** … needs to be downloaded again **to work** with this version of the app." |
| settings_debug_angle_gate | 💬 | «عتبة الزاوية الكلاسيكية (10°)» | «العتبة الكلاسيكية للزاوية (10°)» | Attachment ambiguity: عتبة and الزاوية are both feminine, so الكلاسيكية can read as modifying either — "classic angle" rather than "classic threshold". Breaking the iḍāfa with لـ pins the adjective to العتبة, which is the intended reading (the *threshold* is the legacy one, per the EN comment). The same attachment fix was applied in es / fr / pt-BR this round.

### Clean areas (delta) — checked, no findings

**The device gate mirrors its siblings rather than the English.** `bergamot_device_unsupported`
«غير مدعوم على هذا الجهاز» is `llm_hardware_unsupported_arm64` minus its parenthetical, and
sits exactly parallel to `bergamot_pair_unsupported` «غير مدعوم للزوج اللغوي الحالي» — the
line it outranks. No fresh translation was invented for a sentence the file already owned.

**Update vocabulary reused from the app's own updater.** `yomitan_update_available_title`
«تحديث متاح» and `yomitan_update_check_failed_title` «تعذّر التحقق من التحديثات» are
byte-identical to the existing `update_dialog_title` / `update_check_failed_title`;
`yomitan_update_check_failed_message` closes with `yomitan_download_error_message`'s tail
(«تحقق من اتصالك وحاول مرة أخرى»); `yomitan_update_scan_active_message` closes with
`anki_models_unavailable`'s «حاول مرة أخرى بعد قليل». One flow, one vocabulary.

**No sentence opens with a Latin token.** Every string carrying the dictionary-name
placeholder opens in Arabic, per the RTL rule: «يمكن تحديث «%1$s»…»,
«يلزم تنزيل بيانات «%1$s»…», «القاموس «%1$s» على أحدث إصدار»,
«أصبح القاموس «%1$s» على أحدث إصدار». The head noun القاموس doubles as the agreement
anchor, so an arbitrary title (Jitendex.org, «JMnedict [2026-08-13]») cannot destabilise
the sentence. Guillemets follow `yomitan_duplicate_message` and `yomitan_delete_title`.

**Passive register is internally consistent.** `yomitan_update_skipped_title` «لم يُطبَّق التحديث»
and its `_message`'s «لم يُثبَّت» use the same vocalised مبني للمجهول rather than mixing in
«لم يتم» periphrasis inside one alert.

**Progress title matches the app's progress idiom.** «جارٍ التحقق من التحديثات» extends
`update_progress_verifying` «جارٍ التحقق…» and `yomitan_downloading_title` «جارٍ تنزيل القاموس».

**Terminology.** قاموس (dictionary), التعريفات (definitions), إصدار (version), and
لغة المصدر for "Source Language" — lifted from `llm_prompt_kw_source_desc`'s «للغة المصدر»
rather than invented. MSA formal register; the imperative أوقفه addresses the user as the
rest of the file does. Title Case in the EN alert titles is not replicated (Arabic has no
case), and matches the Yomitan family's own convention anyway (`yomitan_io_error_title`
"Import Failed", `yomitan_downloading_title` "Downloading Dictionary").

### Verdict

**PASS after fixes.** One ❌ — a real agreement break, now corrected — and one 💬. The
delta's hardest spot, an arbitrary Latin-script dictionary title dropped into four Arabic
sentences, is handled by the القاموس head-noun construction and holds for any title.
RTL rendering of the four mixed Arabic + Latin + digit strings still wants a device pass.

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

Three ⚠️, all applied.

| name | severity | current (was) | applied | note |
|---|---|---|---|---|
| anki_card_too_large_prompt | ⚠️ | «بتعريفات نصية عادية» | «تعريفاتها بالنص العادي» | "plain text" is already owned by the file: `yomitan_styling_subtitle` ends «لاستخدام النص العادي دائمًا». The adjectival «نصية عادية» was a fresh coinage for a term that had a committed translation two rows away. The replacement is a nominal relative clause on an indefinite antecedent (no الذي — correct), so it also stops the sentence stacking three adjectives on بطاقة. |
| anki_card_too_large_simplify | ⚠️ | «حفظ نسخة مبسّطة» | «حفظ بطاقة مبسّطة» | The button introduced a second noun for the object — نسخة (copy) — where the app's word throughout is بطاقة, and where the prompt body one line above already says «حفظ بطاقة مبسّطة». Now the button byte-matches the action its own body offers, which is what the translation contract asks for. |
| settings_debug_short_text_routing | ⚠️ | «توجيه النصوص القصيرة دون اتصال» | «توجيه دون اتصال للنصوص القصيرة» | The postposed «دون اتصال» landed on النصوص القصيرة, so the row read "routing of short texts that are offline" rather than "offline routing of short texts". This is the exact multi-locale trap recorded in `l10n-updating-locales.md` after "Classic angle threshold" (es/fr/pt-BR/ar simultaneously) — same shape, two nouns and one modifier, and Arabic fell for it again. Moving the modifier next to توجيه fixes the attachment. |

### Clean areas (delta) — checked, no findings

**The failure body stands alone.** «هذه البطاقة أكبر من أن يقبلها AnkiDroid» names its own
subject, so it survives being shown titleless as a Toast, and reads correctly under
`anki_send_failed_title` «تعذّرت إضافة البطاقة» in the dialog path.

**Elative construction, not a calque.** Both "too big to…" sentences use أكبر من أن +
subjunctive («أكبر من أن تُرسَل», «أكبر من أن يقبلها») rather than a literal كبير جدًا لـ.
The title keeps كبيرة جدًا, which is the idiomatic short form for a heading and matches the
definite-subject/indefinite-predicate shape of `anki_send_failed_title`.

**No sentence opens on a Latin token**, per the ar parameters: the prompt opens تعريفات,
the failure هذه, the toast تمت, the mmap row فرض. AnkiDroid and Anki sit mid-sentence in
all four, and mmap / LLM are trailing inside the debug row.

**Terminology.** بطاقة (card), التعريفات (definitions), القاموس (dictionary),
«على الجهاز» for on-device — the last taken from `llm_prompt_advisory_too_long`'s
«النماذج العاملة على الجهاز» rather than coined. «تبسيط / مبسّطة» is one root across all
four oversize strings.

**Toast shape.** «تمت الإضافة إلى Anki (…)» is byte-identical in its opening to
`anki_added_no_audio` / `_no_screenshot`, so the simplified toast joins that family
instead of starting a second one.

### Verdict

**PASS after fixes.** Three ⚠️, all corrected; no ❌ in the Arabic itself. RTL rendering of
the two strings that mix Arabic with Latin brand names, and of the mmap row's trailing
`mmap` + `LLM` inside parentheses, still wants a device pass.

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

**Siblings, one term swapped.** «تبديل بينيين المضمّن» mirrors «تبديل فوريغانا المضمّنة»,
with masculine agreement for بينيين (a writing system, نظام).

**The ⋯.** «مزيد من الإجراءات» parallels `capture_sliver_expand_hint` «اضغط لمزيد من الخيارات»
(مزيد من + plural), with الإجراءات for actions.

**Row names and RTL.** «قراءة بصوت عالٍ» and «تعديل النص» are the verbal nouns of
`cd_read_original_aloud` and `cd_edit_original`. The row's icon sits at the start (the
right under RTL), before the label; no delta string starts with a Latin token.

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
| settings_overlay_min_text_warning | 💬 | …بشكل متكرر أكثر… | …بوتيرة أعلى… | Clumsy comparative. |
| translation_error_auth … translation_error_unreachable (11 strings) | 💬 (decision) | «خدمة %1$s: …» | — | EN leads with the service name. A Latin first strong character makes the pill's TextView resolve an LTR paragraph (FIRSTSTRONG), left-aligned inside an RTL row; خدمة before the name keeps the paragraph RTL and still shows the name exactly. Kept. |

### Clean areas (delta) — checked, no findings

**Gestures and actions.** Gesture names are verbal nouns (السحب / الضغط المطوّل / الضغط),
matching the file's اسحب / اضغط مطولاً / اضغط and its existing noun «الضغط المطوّل»
(`settings_overlay_mode_subtitle`); actions are masdar like the file's other rows.

**Agreement and quotes.** لإبقائها agrees with القائمة, لا تستجيب with خدمة, لاستبعادها with
الكلمة. « » as in `overlay_hide_controls_message`; the alert's «فتح القائمة السريعة»
byte-matches the action.

**Terms.** Reused: تغيير لغة اللعبة, التقاط الشاشة, بدء/إيقاف الترجمة التلقائية, تعذّرت الترجمة,
مفتاح API غير صالح, الحصة, الرصيد, تجريبي., تجاهل (`llm_prompt_discard_title`), التراكب.

**RTL.** «(HTTP 404)» at the end of an Arabic line resolves correctly under UBA bracket
pairing (both brackets take the Arabic context). The one-line pill «الترجمة الآن من
اليابانية» shapes correctly through Canvas.drawText. A device pass should still confirm
the pills and the gesture cell.

### Verdict (round 1)

1 💬 to apply; 1 💬 recorded as a decision.

### Round 2 (2026-09-29), after applying round 1

Round-1 fix present: «…بوتيرة أعلى…». Mechanical layer re-run after the fixes: 0 problems; analyzer `missing=0 orphan=0 modified=0`; `:app:processDebugResources` BUILD SUCCESSFUL. Every screen of the delta was re-read in full, not only the changed keys.

| name | severity | current | suggested | note |
|---|---|---|---|---|
| translation_error_discard_card_message | 💬 | …وسيتعيّن عليك إنشاؤها من جديد من التقاط جديد. | …وسيتعيّن عليك إنشاؤها مرة أخرى من التقاط جديد. | جديد twice (من جديد … جديد). New in round 2; applied at the user's request. |

**Verdict (round 2):** **PASS.** The one 💬 was applied at the user's request; mechanical layer, analyzer and `:app:processDebugResources` re-run clean after it.

## Delta review 2026-10-07 (41 keys + 2 orphans: bug-report email, Support rows, kill notice, Fix disappearing icon page)

Mechanical layer verified: `mech_check.py keys.txt ar` reports `checked 1 locales x 41 keys;
problems: 0` (all 41 present; every `<xliff:g>` span byte-identical to EN; `%1$s` parity;
`\n` count 4 = 4 in the email body; no `<b>`, `\{ \}` or entities in this delta; no unescaped
`'`/`"`, stray tags, double spaces or edge spaces). `l10n_diff.py --locale
app/src/main/res/values-ar/strings.xml` reports `missing=0 orphan=0 modified=0`, "in sync";
re-run with `--english-base` (the English as of the last sync) it is still `modified=0`, so
`settings_debug_export_logs_subject` changed only its comment. The two orphans
`settings_debug_export_logs_title` / `_subtitle` are gone (0 hits); the file parses as XML and
has no duplicate `name=`. **No 🛑 build-breaking issues.**

**Render code read before reviewing.**
- `MainActivity.maybeShowKillNotice` builds the body as one of the three `kill_notice_body_*`,
  plus `' '` + `kill_notice_restored` only when a floating icon is actually on screen.
  `OverlayAlert` draws the title (17 sp bold) and body (13 sp) with `Gravity.CENTER` and no
  explicit `textDirection`, so each paragraph takes its direction from its first strong
  character. Every one of the 41 strings starts with an Arabic letter (bidi class AL, checked
  by script), so each one resolves RTL in the alert, the toast, the toolbar and the rows.
- `KeepRunningActivity`: the Xiaomi battery card reuses `keep_running_battery_line`. When the
  service is enabled but unbound, `a11y_stuck_title` and the restart line replace the
  accessibility card's title and line. That card opens `ACTION_ACCESSIBILITY_SETTINGS` itself,
  and the Huawei close-after-lock card opens `ACTION_POWER_USAGE_SUMMARY` (the Battery screen).
  The Report a bug row under the cards binds the same two strings as `SettingsRenderer`
  (~1190-1203), whose hub summary is `singleLine` + `ellipsize=end`.
- `BugReport.email` fills `%1$s` with `BuildConfig.VERSION_NAME`, a String, so the version
  keeps Latin digits ("3.3.0") under ar. `LogExporter.emailFiles` shows
  `email_no_app_fallback` (`LENGTH_LONG`, `SUPPORT_EMAIL`) and then `shareFiles` with the
  same subject under the `share_chooser_share_logs` chooser.

### Findings (delta, round 1)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| keep_running_huawei_close_after_lock_line | ⚠️ | `يوجد في إعدادات البطارية ← المزيد من إعدادات البطارية. وبدونه يُغلَق تطبيق <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> كلما قُفلت الشاشة.` | `يوجد في الإعدادات ← البطارية ← إعدادات إضافية. وإلا فسيُغلَق تطبيق <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> كلما قُفلت الشاشة.` | This value has two fixes. (1) **Label (official source):** Huawei's Arabic copy of the article whose English says "More battery settings" (consumer.huawei.com/sa, `ar-eg00428704`, read today) gives the path الإعدادات > البطارية > «إعدادات إضافية». «المزيد من إعدادات البطارية» is the research file's GUESS cell. The card lands on البطارية, so «إعدادات إضافية» is the next word the user scans for. (2) **«وبدونه»:** its pronoun most naturally takes the subject of «يوجد», which is the option itself. The line then reads "without the close-apps option, PlayTranslate closes", which reverses the cause. Only the other cards' «بدون ذلك» pattern rescues the intended "without turning it off". EN's "Otherwise" is «وإلا» (with فـ before the future, as جواب الشرط requires). |
| kill_notice_restored | 💬 | `وقد عاد إلى العمل الآن.` | `وقد عاد التطبيق إلى العمل الآن.` | The agreement is right: masculine «عاد» can only mean the app (تطبيق), never the feminine «الأيقونة» of the sentence before it. Its antecedent, though, is two or three sentences back. After `_body_other` the sentence just before is «تفعل بعض الهواتف ذلك…». After `_body_stopped` the nearest masculine agent is «مدير البطارية أو الذاكرة». In both cases the reader stops to ask what came back. Naming the subject reads cleanly after all three bodies. |
| keep_running_xiaomi_lock_line, keep_running_tile_line | 💬 | lock: `افتح التطبيقات الحديثة، واضغط مطولاً على بطاقة <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> ثم انقر على القفل. عمليات تنظيف الذاكرة تتخطى التطبيقات المقفلة.`<br>tile: `بتمريرة ونقرة فقط، يمكنك تشغيل <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> مجددًا من أي شاشة.` | lock: `افتح التطبيقات الحديثة، واضغط مطولاً على بطاقة <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> ثم اضغط على القفل. عمليات تنظيف الذاكرة تتخطى التطبيقات المقفلة.`<br>tile: `بتمريرة وضغطة فقط، يمكنك تشغيل <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> مجددًا من أي شاشة.` | One English term, one verb. The file's word for tap is اضغط / «الضغط» (`icon_gesture_tap`, `status_idle`, `anki_words_helper_hide`, `history_hide_translations_toggle_subtitle`), paired with «الضغط المطوّل» for hold, across 33 strings. These two are the file's only uses of the root نقر. This is a consistency fix only: انقر is standard Arabic for tap (Samsung's own Arabic page writes «انقر على»). |
| keep_running_oppo_auto_launch_line, keep_running_vivo_autostart_line | 💬 | `بدون ذلك، يغلق الهاتف تطبيق <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> بعد وقت قصير من مغادرته.` | `بدون ذلك، يغلق الهاتف تطبيق <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> بعد وقت قصير من مغادرتك له.` | A motion masdar takes its pronoun as the subject first, so «مغادرته» reads as "its departure" (the app's, or the phone's). The user, who does the leaving in EN ("after you leave it"), drops out. «مغادرتك له» puts the user back. Apply the change to both keys so they stay byte-identical. |
| settings_support_report_bug_email_body | 💬 | `ماذا حدث؟\n\n(صف ما كنت تفعله وما المشكلة التي حدثت.)\n\nمعلومات الجهاز والسجلات الأخيرة مرفقة.` | `ماذا حدث؟\n\n(صف ما كنت تفعله وما المشكلة التي واجهتها.)\n\nمعلومات الجهاز والسجلات الأخيرة مرفقة.` | حدث appears twice in two lines («ماذا حدث؟» / «التي حدثت»). «التي واجهتها» ("that you ran into") is the idiomatic way to say "what went wrong" from the user's side. Optional, since the user edits the body before sending. |

### Clean areas (delta) — checked, no findings

**RTL and mixed runs.** No string starts with a Latin token. The title and the restart line put the verb first («أغلق Android تطبيق…», «أوقف Android الخدمة…»), the same order as the reviewed `a11y_stuck_message`. Xiaomi appears as «نظام Xiaomi».

- **Email address and toast.** The address forms one LTR run, because @ and . sit between Latin letters. The toast wraps to 2 lines at both 296 and 320 dp, with the whole address at the start of line 2 (wrap tool re-run: «…أرسل الملفات إلى» at 267 dp | «support@playtranslate.com بطريقة أخرى.» at 244 dp).
- **Email subject.** In «تقرير خطأ في PlayTranslate – v3.3.0», the spaces and the en dash between the two Latin runs resolve L (UBA N1), and the digits after «v» become L (W7). «PlayTranslate – v3.3.0» therefore renders as one block to the left of the Arabic, the same shape as the reviewed `crash_email_subject`.
- **Punctuation.** A sentence-final period after a Latin name (`keep_running_huawei_app_launch_line`) takes the paragraph direction and lands at the left end. «» and () are mirrored pairs between Arabic letters. ← is not mirrored, so it points along the RTL reading order, as in `overlay_icon_a11y_required_message`. The delta has no Latin `, ? ; :`, no tatweel, bidi controls or NBSP, and its one question ends in ؟.
- **Device pass.** One on an ar device should still confirm the toast wrap and the centered alert.

**Kill notice, read as a set.** The VSO title and the three bodies read naturally. «إن لم تكن أنت من أوقفه، فربما أوقفه مدير البطارية أو الذاكرة في هاتفك» keeps the open attribution of the English. Agreement holds throughout:

- masculine for تطبيق PlayTranslate (كان، أوقفه، عاد);
- feminine for الأيقونة (اختفت) and المشكلة (إليها);
- «تفعل بعض الهواتف» takes the feminine singular of a non-human plural.

«قيد التشغيل» for "on" matches `onboarding_notif_row_status_sub`. «لتوفير البطارية» matches `a11y_stuck_message`. The buttons are «عرض الخيارات» and «ليس الآن», the second byte-identical to `btn_not_now`.

**Support card, five rows in order.** The two new titles are verbal nouns like their neighbours (التحقق من التحديثات، الانضمام إلى…، دعم PlayTranslate). The subtitles are imperatives like the Discord and donate subtitles.

- «امنع هاتفك من إغلاق PlayTranslate» measures 179 dp and is whole even at 216 dp.
- The bug-report subtitle measures 265 dp against 256 dp for English, which is within noise. Its first sentence is 151 dp, so the tap action is whole at both 216 and 249 dp, and only the hold hint clips, as it does in English.
- Dropping "instead" is the right trade at this width: after the email sentence, «للمشاركة» already reads as the alternative. «بالبريد» is clear in a phone row and saves the width «بالبريد الإلكتروني» would cost.

**Fix disappearing icon page.** The toolbar title is byte-identical to the Support row and measures 171 of 272 dp. «إصلاح» + symptom (as in إصلاح بطء الهاتف) is the everyday Arabic heading pattern, and the intro reads naturally.

- **Empty label.** In «إذا استمرت المشكلة، فكرّر ما أدى إليها ثم أبلغ عن خطأ», the فـ correctly opens an imperative جواب الشرط. «أبلغ عن خطأ» is the row's «الإبلاغ عن خطأ» as a verb, so the label points at the row below it in the row's own words.
- **Battery cards.** The shared battery line reads correctly under both «ضبط البطارية على «الاستخدام بلا قيود»» and «ضبط موفّر البطارية على «بدون قيود»». The generic title drops "usage" to avoid «استخدام… «الاستخدام…»». Nothing is lost: the quoted value is AOSP's exact per-app option, and the card opens Android's own per-app dialog.
- **Accessibility line.** The present tense of «يعمل تطبيق PlayTranslate بأولوية…» reads as the effect of the mode named in the card title, which is how Arabic setting descriptions are written.
- **Card titles** are verbal nouns throughout.
- **One term, one word.** «عمليات تنظيف الذاكرة» appears twice, «التشغيل التلقائي» covers autostart and auto-launch on all four ROMs, and «الأيقونة العائمة», «اضغط مطولاً», «السجلات» and «مربع الإعدادات السريعة» are each reused from their precedents.

**Platform and OEM labels.**

- **AOSP.** «الاستخدام بلا قيود» is exactly AOSP's `manager_battery_usage_unrestricted_title`.
- **Samsung (official).** Samsung UAE's Arabic page, re-read today, matches all five labels: «العناية بالجهاز»، «البطارية»، «حدود استخدام الخلفية»، «عدم وضع تطبيقات في سكون تلقائي مطلقاً» (tanween on the alif, as Samsung writes it)، «التطبيقات الساكنة».
- **Huawei.** «تشغيل التطبيقات» and the three switches «التشغيل التلقائي» / «التشغيل الثانوي» / «التشغيل في الخلفية» match the official cells. «يدويًا» describes manual mode instead of quoting an unverified dialog title.
- **Xiaomi.** «التشغيل التلقائي» / «موفّر البطارية» / «بدون قيود» have no Arabic source: they are UNVERIFIED in oem-labels.md, and my two searches found no Xiaomi page in Arabic. They do repeat the reviewed `a11y_stuck_message_xiaomi` word for word, so the app says one thing.
- **OPPO and vivo.** Every Arabic cell is a GUESS. The titles describe the switches without quoting them, which is the honest choice.
- **Recents.** «التطبيقات الحديثة» was not changed. Recents is a button or gesture, not a labelled screen; AOSP's accessibility action calls it «التطبيقات المستخدمة مؤخرًا», and Xiaomi's Arabic label is unverified.

**Accessibility term.** AOSP names the Settings entry «أدوات تسهيل الاستخدام». The app's pre-existing إمكانية الوصول does not matter in this delta, for three reasons:

- the card opens `ACTION_ACCESSIBILITY_SETTINGS` itself;
- «وضع إمكانية الوصول» is the app's own name for the mode;
- the restart line reuses the two sentences of `a11y_stuck_message`.

**Email flow.** «إرسال تقرير التعطل» and «إرسال تقرير الخطأ» follow `crash_dialog_message`, and the subject mirrors `crash_email_subject`. «السجلات الأخيرة» matches «سجلات التطبيق الأخيرة». The toast's «بطريقة أخرى» leads naturally into the «مشاركة السجلات» sheet that opens next.

**Web checks (5 of 8).** Huawei SA's Arabic `ar-eg00428704` and Samsung UAE's Arabic battery page were read through the fetch tool's summary, which quoted the Arabic labels. Three searches for Xiaomi and OPPO Arabic labels found no Xiaomi or OPPO page in Arabic.

### Verdict (round 1)

**1 ⚠️, 4 💬** (5 rows covering 7 keys). No ❌, no 🛑.

1. Apply the ⚠️: `keep_running_huawei_close_after_lock_line` (the official «إعدادات إضافية» label, and «وإلا» in place of the ambiguous «وبدونه»).
2. Recommended 💬: `kill_notice_restored` (name «التطبيق» as the subject); the file's tap verb in `keep_running_xiaomi_lock_line` and `keep_running_tile_line`; «مغادرتك له» in the OPPO and vivo lines (both keys); `settings_support_report_bug_email_body` (optional).

The other 34 keys pass as they are.

### Round 2 (2026-10-07), final review after applying round 1

Mechanical layer re-run: `python3 PKT/../tools/mech_check.py PKT/../keys.txt ar` reports `checked 1 locales x 41 keys; problems: 0` (all 41 present; every `<xliff:g>` span byte-identical to EN; `%1$s` parity; `\n` 4 = 4 in the email body; no unescaped `'`/`"`, stray tags, double spaces or edge spaces). `python3 scripts/l10n_diff.py --locale app/src/main/res/values-ar/strings.xml` reports `missing=0 orphan=0 modified=0`, "in sync". The file parses as XML with no duplicate `name=`; the two orphans `settings_debug_export_logs_title` / `_subtitle` have 0 hits and `settings_debug_export_logs_subject` is still present. `git diff` of `values-ar/strings.xml` holds only the 41 keys, the two banners and the two orphan deletions, so no string outside the delta was touched.
**No 🛑 build-breaking issues.**

**Round-1 fixes:** each value below was compared byte for byte with the round-1 "suggested" cell.
- `keep_running_huawei_close_after_lock_line` (⚠️): **applied** as suggested. I re-checked the label today: Huawei SA's Arabic page `ar-eg00428704` prints «الإعدادات > البطارية > إعدادات إضافية», with «استمرار الاتصال عند انطفاء شاشة الجهاز» under it. «وإلا فسيُغلَق» is grammatical (فـ before سـ in the جواب الشرط).
- `kill_notice_restored` (💬): **applied**. It follows each of the three bodies after the code's one ASCII space, and masculine «عاد» agrees with «التطبيق».
- `keep_running_xiaomi_lock_line`, `keep_running_tile_line` (💬): **applied**. The root نقر now has 0 uses in the file. «بتمريرة وضغطة» matches «بضغطة واحدة» in `onboarding_welcome_learn_body`.
- `keep_running_oppo_auto_launch_line`, `keep_running_vivo_autostart_line` (💬): **applied**. The two are still byte-identical.
- `settings_support_report_bug_email_body` (💬): **applied**. It still has 4 `\n`.

No fix touched a view that clips, so the packet's widths stand: toolbar title 171 of 272 dp, the two hub summaries 179 and 265 dp, toast 2 lines with the address whole at the start of line 2. `keep_running_title` and `settings_support_keep_running_title` are still byte-identical, and so are `kill_notice_not_now` and `btn_not_now`.

#### Findings (round 2)

No new findings.

**Fresh read: checked, no finding.**
- **Kill notice.** I read the title, then each body + " " + restored, then the two buttons. Agreement holds:
  - masculine for تطبيق PlayTranslate (كان، أوقفه، عاد);
  - feminine for الأيقونة (اختفت);
  - feminine singular for the non-human plural (تفعل بعض الهواتف).

  In `_body_memory`, «فأغلق تطبيق» reads correctly whether taken as active (the phone closed it) or passive.
- **Support card.** The five rows read as a set: verbal-noun titles and imperative subtitles. The bug-report subtitle's tap action (151 dp) is whole at 216 dp.
- **Fix disappearing icon page.** I read the page in each ROM's card order. On Xiaomi, two adjacent lines open with «بدون ذلك،», as the English does with "Without this,". In the empty label, «فكرّر ما أدى إليها» ("repeat what led to it") is a natural way to say "reproduce the issue".
- **Email flow.** The chooser titles follow `crash_dialog_message` («تقرير التعطل») and the subject mirrors `crash_email_subject`.
- **RTL.**
  - Rendered with the real values, all 41 start with an Arabic letter (bidi class AL).
  - None has bidi controls, NBSP, zero-width characters or tatweel.
  - The only punctuation used is ( ) . @ « » ، ؟ – ←.
  - «PlayTranslate – v3.3.0» and the address each form one LTR run. «أغلق Android تطبيق PlayTranslate» keeps its two Latin runs separate.
- **Platform labels.**
  - «الاستخدام بلا قيود» is exactly `manager_battery_usage_unrestricted_title` in the android16-qpr2 Settings ar file.
  - Samsung and Huawei are official, as in round 1.
  - Xiaomi stays UNVERIFIED: one more Arabic search today found no Xiaomi page in Arabic. Its labels still repeat `a11y_stuck_message_xiaomi` word for word.
- **Style, no change needed.** The toast says «لم يُعثر على», while the file's five other not-found strings say «لم يتم العثور على». Both are correct MSA, and the shorter form suits a toast capped at two lines.
- **Web checks.** I used 2 of 6: the Huawei SA fetch above and one search for Xiaomi in Arabic.

#### Verdict (round 2)

**PASS.** All five round-1 rows (7 keys) landed exactly as suggested. There are no new findings (0 ❌, 0 ⚠️, 0 💬) and no 🛑. Two items are not blocking, both carried over from round 1: a device pass on an ar device to confirm the toast wrap and the centered alert, and the Xiaomi Arabic labels, which no source confirms. The Huawei close-after-lock card itself is the known English-source issue (packet-common, "Already known" 1).

## Follow-up review 2026-10-07, round 1 (15 keys after the Fix disappearing icon rewrite)

Mechanical layer: `python3 TOOLS/mech_check.py F2/keys2.txt ar` reports `checked 1 locales x 15 keys; problems: 0` (all 15 present; every `<xliff:g>` span byte-identical to EN, including both `app_name` / `app_name2` spans in the Xiaomi autostart, OPPO and vivo lines; `%1$s` parity; `\n` 2 = 2 in `a11y_stuck_message`; no unescaped `'`/`"`, stray tags, double spaces or edge spaces). `python3 scripts/l10n_diff.py --locale app/src/main/res/values-ar/strings.xml` reports `missing=0 orphan=0 modified=0`, "in sync". The file parses as XML with no duplicate `name=`, and the four keys removed from English (`restricted_settings_title`, `restricted_settings_message`, `keep_running_huawei_close_after_lock_title` / `_line`) have 0 hits. Against `HEAD`, the only string-level differences are the 42 keys the first pass and this delta added, the two existing keys this delta changed (`a11y_stuck_message`, `a11y_stuck_message_xiaomi`), and four deletions (`restricted_settings_title` / `_message` and the first pass's two orphans). All 15 keys sit in English order.
**No 🛑 build-breaking issues.**

**Render code read before reviewing.**
- `AccessibilityHelp.withRestrictedSettingsStep` appends the addendum on API 33+ as `message + "\n\n" + step`:
  - in system AlertDialogs after `accessibility_dialog_message` (`MainActivity`) and `overlay_icon_a11y_required_message` (`SettingsRenderer`);
  - in the OverlayAlert after the three `a11y_required_*` (`AccessibilityAlert`: 13 sp, centered, scrolling, 280 dp wide);
  - in the accessibility card's 13 sp line.

  The stuck alert never carries it; on Xiaomi it gets `"\n\n"` + `a11y_stuck_message_xiaomi`. No view sets `textDirection`, so each paragraph takes the direction of its first strong character. All 15 values start with an Arabic letter (bidi AL, checked by script), so every paragraph, the appended ones included, lays out RTL.
- `KeepRunningActivity.openFirst` tries the card's own screens. The Xiaomi battery card goes straight to the per-app battery-saver activity, and the generic battery card to Android's "Let app always run in background?" dialog. When nothing launches, it shows `keep_running_screen_unavailable` as a `LENGTH_LONG` toast and opens App info. Card titles (`Text.PT.RowTitle`, 15 sp medium) and lines (`Text.PT.RowSubtitle`, 13 sp) have no `maxLines`, so the toast is the only width-bound string in the delta.

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|

No findings.

### Clean areas — checked, no findings

**CHANGED keys: nothing lost, nothing added.** Each was compared with its reviewed value: `HEAD` for the two stuck-alert keys, and the first pass's final values for the rest.
- `a11y_stuck_message` is the `HEAD` value minus exactly the cause sentence («يحدث هذا عادةً بعد أن يوقف النظام التطبيق إجباريًا لتوفير البطارية.»), checked byte for byte.
- `a11y_stuck_message_xiaomi` makes the English's three moves and no others:
  - «فعّل أيضًا التشغيل التلقائي» → «اسمح أيضًا بالتشغيل التلقائي»;
  - «واضبط موفّر البطارية» → «واضبط استخدامه للبطارية»;
  - «سيستمر» → «قد يستمر».
- `keep_running_tile_line` drops «بتمريرة وضغطة فقط،» and keeps the rest byte-identical. Under the tile title, «يمكنك تشغيل PlayTranslate مجددًا من أي شاشة.» reads as the card's benefit, which is how Arabic card lines are written.
- `keep_running_xiaomi_lock_line` keeps its first sentence byte-identical, round-1 «اضغط» fix included, and replaces only the memory-cleanup claim.
- `keep_running_xiaomi_battery_title` swaps «موفّر البطارية» for «استخدام البطارية», just as the English swaps the entry's name for "battery use".
- `keep_running_huawei_app_launch_line` keeps the reviewed switch list word for word and adds the search and Manage-automatically steps in front of it.
- The other six are new sentences: the generic battery title and line, and the Xiaomi autostart, OPPO, vivo and Samsung lines. Each says what the new English says. The hedges are «قد», no effect claim is stronger than the English, and Xiaomi stays «نظام Xiaomi».

**Read as sets.**
- **Addendum.** It reads as a closing paragraph after all five messages and after the accessibility card's line.
  - After the two path messages, «مفتاح التبديل» picks up the path's last step, «تفعيل».
  - After the three OverlayAlert messages, it is the permission's switch, as "the switch" is in English.
  - «مفتاح التبديل» is AOSP's own Arabic for a switch (`stylus_handwriting_summary`).
  - In the hotkey alert it follows «المفاتيح التي تضغط عليها» (keyboard keys), so «مفتاح» may read as a key for a moment. «ظهر … باللون الرمادي» settles that at once.
- **Stuck alert.** Title, body and Xiaomi paragraph read in order, and «أيضًا» ties the Xiaomi steps to the re-toggle. The paragraph's two steps repeat the two Xiaomi card titles («السماح بالتشغيل التلقائي», «ضبط استخدام البطارية على «بدون قيود»»). Its «في إعدادات النظام الخاصة بالتطبيق» matches the Xiaomi battery line.
- **Cards.** I read every title + line in each ROM's order. The terms hold across the page:
  - «العودة إلى العمل» in four lines, as in `kill_notice_restored`;
  - «بدون ذلك،» for "Without it/these";
  - «في الإعدادات، ابحث عن «…»» in all four search lines;
  - «الإصدار / الإصدارات» for versions in the two Xiaomi lines.

  The three two-span lines carry both spans. The second mention opens its own sentence («بدون ذلك، قد … تطبيق PlayTranslate …»), so the repetition reads naturally.
- **Toast, then App info.** «الشاشة المطلوبة» cannot be taken for the App info page («معلومات التطبيق») that opens under it. «هذا الإعداد» points back to the card just tapped.

**Toast measured** (wrap tool, 14 sp, Noto Naskh Arabic UI).
- It is 497 dp in all and takes 2 lines at both widths. At 296 dp the lines are «…ابحث عن هذا» (287 dp) and «الإعداد في إعدادات هاتفك بدلًا من ذلك.» (206 dp).
- It stays at 2 lines at 296 dp with a font up to about 15% wider (wrap at 257 dp) and needs 3 from about 21% wider (245 dp).
- English needs 3 lines at 296 dp (known issue 1).

**Grammar and agreement.**
- Masculine for تطبيق PlayTranslate: له، نفسه، استخدامه، يغلقه، يمنعه.
- «به» refers to التشغيل التلقائي.
- Feminine for الخدمة (تشغيلها، شغّلها) and for Samsung as a company (تُدخل، تحدّ).
- Feminine singular for non-human plurals (التطبيقات … يمكنها؛ إعدادات … الخاصة).
- In the addendum, فـ opens the imperative جواب الشرط («فاضغط»). The battery line's present-tense جواب («يتيح») correctly needs none.

**RTL and punctuation.**
- No bidi controls, NBSP, zero-width characters or tatweel.
- The only punctuation is . ، « » ( ) ⋮. There is no question, so no ؟ is needed, and there are no arrow paths, so no ← is needed.
- «Android 13» is one LTR run (EN after L, W7), as in `requires_android_11_message`.
- ⋮ is a neutral (ON) between Arabic letters, so it lands in reading order.
- The Arabic comma after PlayTranslate or Xiaomi is CS and takes the paragraph direction.

**Register and terms.**
- Formal MSA throughout.
- The tap verb is اضغط / اضغط مطولاً; نقر has 0 uses.
- «Android 13 أو أحدث» follows «Android 11 أو أحدث» in `requires_android_11_message`.
- Tanween placement is mixed, but that predates this delta. «مطولاً» (the file's precedent) and Samsung's «مطلقاً» put it on the alif; «بدلًا» and «دائمًا» put it before. The file already mixes the two, 94 to 23.

**Platform labels** (AOSP android16-qpr2 Settings, `ar` file read locally).
- «معلومات التطبيق» is `application_info_label`.
- «السماح بالإعدادات المحظورة» is `app_restricted_settings_lockscreen_title`. AOSP's restricted-settings strings use المحظورة, so the deleted string's «المقيَّدة» is rightly gone.
- The dialog the greyed switch shows is «الإعداد محظور». It shares the root, so the steps read as one flow.
- The battery title repeats AOSP's dialog, «هل أردت السماح بتشغيل التطبيق في الخلفية دائمًا؟», whose body says «السماح بتشغيل تطبيق "…" في الخلفية دائمًا».
- «رمز المزيد ⋮»: the translator's source is Google's Arabic help, which my search did not surface. The phrase is idiomatic, and the glyph itself is printed.

**OEM labels.**
- **Huawei** (official, `ar-eg00414587`): the search word «تشغيل التطبيقات» and «إدارة تلقائية»، «التشغيل التلقائي»، «التشغيل الثانوي»، «التشغيل في الخلفية» all match.
- **Samsung** (official, Samsung UAE Arabic): «البطارية»، «حدود استخدام الخلفية»، «عدم وضع تطبيقات في سكون تلقائي مطلقاً» all match.
- **vivo and OPPO** (unverified; new secondary support). Huawei's Arabic copies of the two articles the English comments cite print:
  - vivo (`ar-eg15850064`): «iManager > التشغيل التلقائي» and «الإعدادات > البطارية > استهلاك الطاقة المرتفع في الخلفية»;
  - OPPO (`ar-eg15850071`): «مدير الهاتف > أذونات الخصوصية > تطبيقات بدء التشغيل التلقائي» and «الإعدادات > البطارية > إدارة البطارية للتطبيقات».

  So the shared search word «التشغيل التلقائي» is vivo's label and part of OPPO's. The vivo line's unquoted «استهلاك مرتفع للطاقة في الخلفية» shares every content word with vivo's entry.
- **Xiaomi** (unverified; one secondary source disagrees). Huawei's Arabic copy of `en-us15850067` (`ar-eg15850067`, Xiaomi on Android 9) prints «تشغيل تلقائي» without the article, «أداة توفير طاقة البطارية», «لا توجد قيود» and «المهام الأخيرة». The English comments cite the same page for "Autostart" and "Battery saver".
  - No change is suggested. The page is Huawei's rendering of another OEM's screen, from Android 9, and Huawei's own vivo copy writes «التشغيل التلقائي».
  - The article does matter for search: neither «التشغيل التلقائي» nor «تشغيل تلقائي» contains the other.
  - The two option labels would still be recognizable from «بدون قيود» and «موفّر البطارية».

**Out of scope, informational (not counted).** The two path messages the addendum follows go through «… ← التطبيقات التي تم تنزيلها ← …». AOSP's Arabic title for that sub-list is «التطبيقات التي نزّلتها» (`user_installed_services_category_title`), and AOSP names the Settings entry «أدوات تسهيل الاستخدام», as round 1 of the 2026-10-07 delta noted. The sub-list is still recognizable; this is for a later full pass.

**Web checks: 6 of 6.**
- Three Huawei SA Arabic pages: `ar-eg15850067`, `-64` and `-71`.
- One Kaspersky ar-AE page, a landing page with no content.
- Two searches, for Arabic Xiaomi labels and for Google's «رمز المزيد». Neither found a usable source.

### Verdict (round 1)

**PASS.** 0 ❌, 0 ⚠️, 0 💬, no 🛑; all 15 keys can stay as they are. Two items are not blocking:
1. A device pass on an ar device still owes the toast wrap and the centered alerts (carried over).
2. On a Xiaomi set to Arabic, check that a Settings search for «التشغيل التلقائي» finds the autostart switch. The only Arabic Xiaomi text found (Huawei-authored, Android 9) writes «تشغيل تلقائي» without the article, which a literal search would miss.

### Follow-up round 2 (2026-10-07), final review after applying round 1

Mechanical layer re-run: `python3 TOOLS/mech_check.py F2/keys2.txt ar` reports `checked 1 locales x 15 keys; problems: 0` (all 15 present; every `<xliff:g>` span byte-identical to EN, both `app_name` / `app_name2` spans included; `%1$s` parity; `\n` 2 = 2 in `a11y_stuck_message`; no unescaped `'`/`"`, stray tags, double spaces or edge spaces). `python3 scripts/l10n_diff.py --locale app/src/main/res/values-ar/strings.xml` reports `missing=0 orphan=0 modified=0`, "in sync". The file parses as XML with 1047 names and no duplicate; the four keys removed from English and the first pass's two orphans have 0 hits; the 15 keys sit in English order. Against `HEAD` the string-level changes are still exactly the 42 added keys, the two changed stuck-alert keys and the four deletions. With the spans filled in, all 15 start with an Arabic letter (bidi AL) and contain no bidi controls, NBSP, zero-width characters or tatweel.
**No 🛑 build-breaking issues.**

**Round-1 fixes:** none to apply. Round 1 reported no findings (0 ❌, 0 ⚠️, 0 💬). `values-ar/strings.xml` was last written at 00:14:48, before the round-1 report, and all 15 values are byte-identical to the translator's source (`F2/frag/ar.src`) and to the regenerated packet, so the file still holds exactly what round 1 passed. Round 1 did not cover the first pass's 41 keys for ar (that pass closed with its own round-2 PASS above).

#### Findings (round 2)

No new findings.

**Fresh read: checked, no finding.**
- **Addendum after each message.** I read it composed (`message + "\n\n" + addendum`) after `accessibility_dialog_message`, `overlay_icon_a11y_required_message`, the three `a11y_required_*` and `keep_running_accessibility_line`. It reads as its own closing paragraph each time; فـ opens the imperative جواب and every later step stays inside it.
  - AOSP, re-read in the local android16-qpr2 `ar` file: «معلومات التطبيق» is `application_info_label`, «السماح بالإعدادات المحظورة» is `app_restricted_settings_lockscreen_title`, and the greyed switch's dialog «الإعداد محظور» shares المحظور.
  - After `a11y_required_displays_message` («يتطلب تبديل الشاشات…»), «مفتاح التبديل» echoes تبديل. It is the set term for a toggle, and «ظهر … باللون الرمادي» fixes the sense, as with the hotkey alert's «المفاتيح» in round 1.
- **Stuck alert.** The body is `HEAD` minus exactly the cause sentence (re-checked by script). In the Xiaomi paragraph, «استخدامه» takes تطبيق PlayTranslate, and its two steps repeat the two Xiaomi card titles.
- **Cards, title + line, in each ROM's order** (Xiaomi, Huawei, OPPO, vivo, Samsung, then the generic battery, accessibility and tile cards). Titles are verbal nouns; lines are imperatives or benefit statements.
  - Agreement: masculine for تطبيق PlayTranslate (له، نفسه، استخدامه، يغلقه، يمنعه); feminine for Samsung (تُدخل، تحدّ) and for the non-human plural (يمكنها). «بضعة أيام» has the right number polarity.
  - The battery line's present-tense جواب after إذا needs no فـ.
- **Labels and search words.**
  - The generic battery title repeats AOSP's dialog «هل أردت السماح بتشغيل التطبيق في الخلفية دائمًا؟» (`high_power_prompt_title`).
  - Huawei's five labels match the official Arabic page recorded in round 1. «تشغيل التطبيقات» is the label itself, so a Settings search finds it.
  - Samsung's labels are official (Samsung UAE Arabic, as recorded in round 1).
  - «التشغيل التلقائي» is vivo's label and a contiguous part of OPPO's «تطبيقات بدء التشغيل التلقائي» (both from Huawei-authored copies), so both searches match.
  - Xiaomi stays unverified (known issue 2).
- **Toast.** Re-measured with the wrap tool (14 sp, Noto Naskh Arabic UI): 497 dp, 2 lines at both 296 and 320 dp.
- **RTL and punctuation.**
  - All 15 start with an Arabic letter, and «Android 13» is one LTR run.
  - ⋮ and the Arabic comma after a Latin name take the paragraph direction, and the Xiaomi battery line's parentheses are mirrored pairs between Arabic text.
  - No string asks a question or gives a path, so none needs ؟ or ←.
  - The tap verb is اضغط throughout; the root نقر has 0 uses in the file.
- **Web checks: 3 of 4.** Two searches for Xiaomi's Arabic autostart label, and one fetch of the Kaspersky ar-AE page they returned, which is the same support landing page round 1 found. Neither found a Xiaomi label in Arabic, so round 1's device check stands.

#### Verdict (round 2)

**PASS.** Round 1 had no findings, so there was nothing to apply, and the file still holds the values round 1 passed. There are no new findings (0 ❌, 0 ⚠️, 0 💬) and no 🛑. Two items carry over from round 1, neither blocking:
1. A device pass on an ar device for the toast wrap and the centered alerts.
2. On a Xiaomi set to Arabic, check that a Settings search for «التشغيل التلقائي» finds the autostart switch. The only Arabic Xiaomi text found (Huawei-authored, Android 9) writes «تشغيل تلقائي», and neither phrase contains the other.

## Delta review 2026-10-14 (Bilibili Index-Translate: 3 keys)

Mechanical layer: `python3 scripts/l10n_diff.py --locale app/src/main/res/values-ar/strings.xml` reports `missing=0 orphan=0 modified=0`, "in sync". The three keys are present once each, beside the same neighbours as in English, and the file parses as XML. This delta has no `<xliff:g>`, placeholder, plural, markup, apostrophe, ASCII quote or dash. "Bilibili" stays in Latin script, twice in the note. **No 🛑 build-breaking issues.**

Render code read before reviewing: the note is `tvProviderNote` (RowSubtitle, wraps, no `maxLines`), shown in place of the API-key section on the service's page under the untranslated title "Bilibili Index-Translate". The picker line is a 13 sp wrapping TextView above the model list, used when the account takes no key. The keyless body appears under `tr_service_remove_title_fmt` for Lingva and Bilibili Index-Translate.

| key | severity | current | suggested | note |
|---|---|---|---|---|
| llm_backend_index_translate_note | 💬 | `تديرها Bilibili، ولا تنشر أي حدود للاستخدام لها.` | `تديرها Bilibili، ولا تنشر أي حدود لاستخدامها.` | «حدود للاستخدام لها» stacks two لـ phrases ("limits for use for it"). «لاستخدامها» ("on its use") says the same with one, closer to the file's construct «حدود استخدام» (`keep_running_samsung_never_sleeping_line`). ـها still points to the service. Optional. |

Clean areas: The note keeps all three English facts: free and keyless; run by Bilibili, with no published limits; the captured text goes to Bilibili. Each of its sentences opens with an Arabic word. Bidi was computed with `java.text.Bidi` on the string, with a right-to-left paragraph: each Latin token (API, Bilibili twice) is its own run, and the period after «API» and the «،» after «Bilibili» resolve to the right-to-left side. Feminine agreement for Bilibili (تديرها، تنشر) matches how the file treats companies («تُدخل Samsung»). «النص الملتقَط» is the captured-text term of `tr_service_order_footer` and `history_hide_translations_toggle_subtitle`. «مفتاح API» is `llm_backend_api_key_label`, and «مجانية» is the file's word for free (`deepl_settings_get_key_subtitle`). The keyless picker line keeps the sibling's first sentence and its «اكتب معرّف نموذج عبر «مخصص…»» clause byte for byte, and «مخصص…» matches `llm_backend_model_custom_entry`. «حاول مرة أخرى» is the file's retry phrase (`hidden_word_save_failed`, `settings_ocr_download_failed`), and «لاحقًا» is its "later". It uses masculine-singular imperatives (حاول، اكتب), as the sibling does. Read as one screen, the delete alert is «إزالة Lingva؟», then «يؤدي هذا إلى إزالة الخدمة من القائمة.», then the button «إزالة». The body is the sibling without its key clause, and it uses إزالة (remove) with no حذف, since nothing is deleted.

### Disposition (2026-10-14)

Applied the 1 💬 («حدود لاستخدامها»).

## Delta review 2026-10-27 (PlayTranslate Cloud: 24 keys; plus the owed review of 15 keys localized outside the sync)

Mechanical layer: `python3 SP/mechcheck.py <the 39 keys>` reports `39 keys x 13 locales: 0 problems` (no ar line: all 39 present; every `<xliff:g>` span byte-identical to EN; `%1$s` / `%1$d` parity; no `<b>`, `\n`, `\{ \}` or entities on either side; the three EN `\'` (`pt_cloud_ocr_toggle_subtitle`, `pt_cloud_status_unreachable`, `keep_running_screen_unavailable`) have no apostrophe to carry in ar; no raw `'`/`"`, no edge or double spaces; the file parses as XML); `python3 scripts/l10n_diff.py --locale app/src/main/res/values-ar/strings.xml` reports `missing=0 orphan=0 modified=0`, "in sync". `git diff` of `values-ar/strings.xml` holds exactly the 24 Part A keys (23 added, `keep_running_screen_unavailable` changed). **No 🛑 build-breaking issues.**

Render code read before reviewing: `TranslationErrorPills.buildRow` (14 sp, `maxLines=2`, ellipsized; on a 360 dp portrait phone the text gets about 174 dp, in landscape far more); `PtCloudSettingsActivity` + `activity_pt_cloud_settings.xml` (switch rows from `settings_row_switch.xml`, subtitles wrap with no `maxLines`; the key hint sits in a `singleLine` 13 sp field about 280 dp wide; the status row is two TextViews, title `weight=1` and value `wrap_content`, so title and value are never one composed string); `settings_row_hub.xml` (summary 13 sp, `singleLine` + `ellipsize=end`, 218 dp on a 360 dp phone after the hub's 14 dp page padding, 178 dp on a 320 dp phone); `CaptureOverlaySettingsActivity.renderCloudOcrRow` and `item_online_service.xml` (both lines wrap); `FloatingIconMenu.updateCloudHeader` (contentDescription only; the visible label is the brand); `KeepRunningActivity` (`LENGTH_LONG` toast); `PillToggle.buildPillToggle` (segments 13 sp, auto-shrink to 10 sp, 8 dp side padding when more than three); `WordDetailBinder.addGroupHeader` (`uppercase(Locale.ROOT)` + `Text.PT.GroupHeader`); `RegionEditorControls.pill` (14 sp, `isSingleLine`, 16 dp margins and padding); `ScreenshotCropPage` (`hidesHeader = true`, so `anki_screenshot_crop` is heard as the button label, not seen as a title); `MagnifierLens.addLoadMoreRow` (13 sp, one line, alternates with `lens_loading`).

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| pt_cloud_status_running | ⚠️ | `تعمل` | `قيد التشغيل` | One English term, one translation. "Running" is «قيد التشغيل» in the file's two other strings that say it (`onboarding_notif_row_status_sub`, `anki_send_failed_message`) and in AOSP (`notification_channel_heavy_weight_app` "App running" = «التطبيق قيد التشغيل»), and AOSP pairs it with «متوقف» for on/off (`roamingText0` / `roamingText1`), the same pair this row then forms with `pt_cloud_status_not_running` «متوقفة». As a lone value, «تعمل» can also be read as second person ("you work"). With the fix the row's server states share one root: «جارٍ بدء التشغيل» → «قيد التشغيل» → «متوقفة». |
| word_detail_group_declension | ⚠️ | `الإعراب` | `تصريف الاسم` | «الإعراب» is Arabic grammar's case-ending system, and to most readers the school exercise of parsing a sentence (إعراب الجملة). The card is a German noun's case-by-number table, and number is not إعراب. «تصريف الاسم» ("the noun's inflection") names the whole table, and Arabic grammars of German call this table «تصريف الأسماء» (from memory). It stays one definite noun phrase like «التعريفات». |
| word_detail_group_conjugation | 💬 | `التصريف` | `تصريف الفعل` | Apply only with the row above. Bare «التصريف» is the generic word for inflection (and the name of morphology). Next to «تصريف الاسم» it should say whose, and «تصريف الفعل» / «تصريف الاسم» then read as a pair when a page shows both kinds of card. On its own «التصريف» is correct. |

3 rows: 2 ⚠️, 1 💬. No ❌, no 🛑. The other 36 keys pass as they are. One code observation that is not a string finding (the segmented control's selected pill in RTL) is in the appendix.

### Clean areas (checked, no findings)

**Translation error pill.** `translation_error_not_running` takes the family's «خدمة %1$s: …» shape (the decision recorded on 2026-09-29), and «متوقفة» agrees with خدمة and byte-matches `pt_cloud_status_not_running`, so the pill and the page it opens say the same word. On a 360 dp portrait phone the text gets about 174 dp, so it takes 2 lines, as the English does: «خدمة PlayTranslate Cloud:» | «متوقفة», breaking after the colon. In landscape it is one line.

**PlayTranslate Cloud page, read top to bottom.**
- **The two switch rows read as a pair.** Both titles are verbal nouns, like the file's other switch titles: «قراءة النص على الشاشة» / «ترجمة النص».
- **OCR subtitle.** «وحدة GPU» follows the file's pattern for a Latin initialism («مفتاح API», «عنوان URL», «نموذج LLM»). «قدرة جهازك» is processing power, the right word here; «طاقة» would suggest the battery.
- **Translate subtitle.** «تتضمن … ويُختار أفضلها لكل مهمة» agrees throughout: feminine for the implied service, and ـها for the non-human plural نماذج.
- **Key card.** «مفتاح العميل» uses the file's «مفتاح» (`llm_backend_api_key_label` «مفتاح API», `tr_service_key_tail_fmt` «المفتاح ••••»). The hint's «الصق» is `hint_deepl_key`'s verb. The hint measures 140 dp in its 280 dp field.
- **Status row, all seven values with the title «الخدمة».**
  - «تعذّر الاتصال» is `translation_error_unreachable`'s status byte for byte.
  - «استجابة غير متوقعة (500)» is `translation_error_bad_response`'s status plus the code. EN's "answer" against "response" is not a distinction worth two words.
  - «متوقفة» is the pill's word (see the pill paragraph above).
  - «جارٍ التحقق» is AOSP's `ext_media_status_checking`, without the ellipsis, which EN also lacks.
  - «جارٍ بدء التشغيل» follows AOSP's «جارٍ بدء تشغيل الهاتف…».
  - «لم يتم التحقق» is only the layout default, which `onResume` replaces with «جارٍ التحقق» before the first frame (from code).
  - Only «تعمل» is a finding.

**Settings hub, Configure card.**
- **«معطّل»** matches the History cell's «معطّل · سجل الجمل الملتقَطة» and `capture_lifecycle_state_off`. Masculine is the unmarked form under a Latin title.
- **«بقوة الخوادم»** renders "Server-grade" as the comment defines it: on the server rather than on the device.
- **Widths.** Measured at 13 sp with Geeza Pro (the tool's Arabic font, about 3% narrower than Noto Naskh Arabic UI by the 2026-10-07 calibration): pitch 152 dp, OCR only 133, translation only 55. Each is one line at 218 dp (360 dp phone) and at 178 dp (320 dp phone), so none ellipsizes; the English pitch already does at 178.

**The OCR term.** All four delta strings that say "OCR" render it as «قراءة النص», where the file elsewhere keeps the Latin token (أداة OCR، نموذج OCR، تقنية OCR). This passes for three reasons:
- The OCR section's header «تحويل الصورة إلى نص (OCR)» names the term, and the engine notes under it already describe OCR as reading («يقرأ النص الصغير»).
- The English itself calls the switch "Read the screen".
- Putting the token first in the hub pitch would start the line with a Latin word.

**Capture & overlay, Translation services, quick menu.**
- **OCR row.** «قراءة النص بقوة الخوادم، دون أي عبء على الجهاز» has the two-clause shape of the engine notes under it («يقرأ النص الصغير، لكنه أبطأ»).
- **Services row.** «أفضل نماذج الترجمة المدفوعة مضمّنة» stands where other rows read «يتطلب حسابًا». «مضمّنة» agrees with the non-human plural نماذج and echoes the switch subtitle's «تتضمن». Both lines wrap.
- **Quick menu.** The two labels take the pill family's shape, and «متاحة / غير متاحة» agree with خدمة. The services row's own `backend_status_unavailable_default` «غير متاح» stands without a noun, so the different gender is right in each place.

**Fix disappearing icon toast.**
- **The new first sentence says what the English now says:** «تعذّر فتح الشاشة المطلوبة.» «الشاشة المطلوبة» cannot be taken for the App info page that opens next. The second sentence is byte-identical to the value passed on 2026-10-07, and «ابحث عن» is the cards' verb.
- **Width.** Measured at 14 sp: 394 dp (Geeza Pro), about 407 dp in Noto. It takes 2 lines at 264, 296 and 320 dp: at 296 the break falls after «في». The reworded English is now 2 lines as well.

**Part B, thinking row and levels.**
- **Same word.** Both titles use التفكير («وضع التفكير», «مستوى التفكير»), as the comments require. Both subtitles keep that root for "reasons" («يفكّر», «تفكير»).
- **Tokens.** «توكنات» matches `tr_service_status_usage_today_fmt` «التوكنات اليوم».
- **«أبطأ،».** The bare comparative mirrors "Slower," and has precedent in `settings_ocr_tier_fast_note` («أسرع بكثير، …»). «كلما ارتفع كان أبطأ» is idiomatic for "Higher is slower".
- **Segments.** They are masculine, agreeing with مستوى. «معطّل» is the file's Off. «أدنى» reads as the step below «منخفض», which is what Google's "Minimal" is. Each label measures 22 to 37 dp at 13 sp, against about 57 dp of label room in a four-segment row (the code comment's 45 dp at 14 dp padding, plus 12), so none needs the auto-shrink.

**Part B, crop, load more, group headers.**
- **Crop button.** «اقتصاص» is the standard crop verb, and «اقتصاص لقطة الشاشة» pairs with the remove button's «إزالة لقطة الشاشة».
- **Crop instruction.** It has `region_overlay_drag_instruction`'s «اسحب الحواف لـ…» shape. At 193 dp in a one-line pill it is far inside its room: at least 272 dp in the workspace card on a 360 dp portrait phone (12 dp inset, 16 dp margins, 16 dp padding), and 296 dp in the sheets' full-screen dialog.
- **Load more.** «تحميل» is the file's "load" and «تنزيل» its "download"; «المزيد» is the file's "more" (`word_detail_more_examples` «المزيد من الأمثلة»). The row measures 74 dp, on one line.
- **Group headers.** «الصيغ» sits with «التعريفات» as a definite noun. «التصريف» is correct alone (see the findings for the pair).

**Register and grammar, all 39.**
- Formal MSA, with masculine-singular imperatives (الصق، ابحث، اسحب) as in the rest of the file.
- Spelling follows the file: «جارٍ» (54 uses, never جاري), «تعذّر» with shadda (33 uses), «معطّل», «مضمّنة».
- Every status word agrees with its subject, as checked above.

### RTL render notes

- **Paragraph direction.** All 39 values start with an Arabic letter (bidi class AL), checked by script with real values filled in («PlayTranslate Cloud», «500», «٢»). So every TextView resolves an RTL paragraph under Android's first-strong heuristic. None contains a bidi control, NBSP, zero-width character or tatweel. The only punctuation is `:` `.` `،` `( )`, and no string asks a question or gives a path, so none needs ؟ or ←.
- **Runs**, computed with `java.text.Bidi` on a default-RTL paragraph:
  - `translation_error_not_running` and both `floating_menu_pt_cloud_*` give `[R «خدمة »] [L «PlayTranslate Cloud»] [R «: متوقفة»]`. The space inside the name stays in the Latin run (N1). The colon resolves to the RTL side (N2), so it reads name, colon, status. When the pill wraps in portrait, the colon closes line 1 at its left end.
  - In `pt_cloud_ocr_toggle_subtitle`, «GPU» is one Latin run inside the Arabic sentence.
  - `pt_cloud_status_other` gives `[R «استجابة غير متوقعة (»] [L «500»] [R «)»]`. N0 counts the digits as R inside the pair, so both brackets resolve RTL and mirror, and the code sits at the left end of the value. `load_more_count` resolves the same way.
- **Digits.** The code passes `status.code.toString()` into `%1$s`, so the HTTP code stays ASCII, as in `translation_error_rejected_code`'s «(HTTP 404)». `load_more_count` is `%1$d`, formatted in the UI locale, so most Arabic regions show «(٢)» (which regions use Latin digits: from memory). Either digit kind pairs correctly.
- **Group headers.** `uppercase(Locale.ROOT)` and `textAllCaps` leave Arabic unchanged. Minikin applies no letter spacing to Arabic script (from memory), so the style's 0.12 spacing does not break the joins. The lemma badge (e.g. «venir») is its own TextView, so it never enters the header's bidi.
- **Segment order.** The row's LinearLayout lays segments out from the right, so the scale runs from «معطّل» or «أدنى» at the right to «مرتفع» at the left. That is the natural RTL order.
- **Code observation, outside the strings** (from code, not run on a device): in RTL, a selected segment other than the first may show as a blank.
  - **Mechanism.** `PillToggle.buildPillToggle` places the accent indicator with `translationX = pillW * index`, both after layout and in the tap animation. In RTL the LinearLayout puts segment 0 at the right edge, and the FrameLayout puts the indicator at START, which is also the right edge. Any index above 0 therefore pushes the indicator further right, off the track, which clips it. The selected label is drawn in `ptSurface`, the track's own colour.
  - **Where it shows.** It affects the new thinking levels (every pick but the first segment). It also predates this delta: the Overlay mode toggle on the Capture & overlay page with Furigana selected, and `RegionPickerSheet`'s display control. No earlier ar section mentions it.
  - **Fix shape.** Negating the translation when the layout is RTL is the shape of a fix. Reported, not fixed.
- **Device pass still owed on an ar device.**
  - Carried over: the toast wrap and the centred alerts.
  - New: the error pill's two-line wrap in portrait, the status row's value at the left edge, and the segmented control above.

### Disposition (2026-10-27)

All three findings applied: `pt_cloud_status_running` «قيد التشغيل» (the file's and AOSP's word, and the row now reads جارٍ بدء التشغيل / قيد التشغيل / متوقفة), `word_detail_group_declension` «تصريف الاسم», and with it `word_detail_group_conjugation` «تصريف الفعل» so the two headers read as a pair. The `PillToggle.buildPillToggle` RTL observation is a code finding, verified in code (`translationX = pillW * index` with no layout-direction handling) but not run on a device; reported to the developer, not fixed in this sync.

### Round 2 (2026-10-27), final review after applying round 1

Mechanical layer: `python3 SP/mechcheck.py <the 39 keys>` reports `39 keys x 13 locales: 0 problems`, with no line for values-ar (all 39 names present; every `<xliff:g>` span byte-identical to EN; placeholder multiset and `<b>`, `\n`, `\{ \}`, `&lt;/&gt;/&amp;` counts match; no raw `'`/`"`; no edge or double spaces; the file parses as XML); `python3 scripts/l10n_diff.py --locale app/src/main/res/values-ar/strings.xml` reports `values-ar missing=0 orphan=0 modified=0`, "in sync". **No 🛑 build-breaking issues.**

Round-1 changes checked (each value compared byte for byte with the round-1 "suggested" cell and with the applied-fix list):
- `pt_cloud_status_running` «تعمل» → «قيد التشغيل»: confirmed. It is the file's "running" (`onboarding_notif_row_status_sub`) and AOSP's (`app_running_notification_title`, `notification_channel_heavy_weight_app`, re-read in the android-36 ar file). AOSP pairs it with «متوقف» (`roamingText0` / `roamingText1`), as the row now pairs it with «متوقفة». It has no gender to agree, and under the title «الخدمة» it can no longer be read as "you work". The value is `wrap_content` beside a `weight=1` title, so it cannot clip.
- `word_detail_group_declension` «الإعراب» → «تصريف الاسم»: confirmed. The only DECLENSION table is built by `GermanParadigm.nominalTable`, which returns null for an adjective (its «dekliniert» forms). The table is therefore always a noun's, and «الاسم» is accurate.
- `word_detail_group_conjugation` «التصريف» → «تصريف الفعل»: confirmed. `RomanceParadigm.table` sends any all-nominal set of readings to `nominalTable`, so a CONJUGATION table is always a verb's. Both headers remain one definite noun phrase, like «التعريفات», and `uppercase(Locale.ROOT)` leaves them unchanged.
- Nothing else moved. Part A equals the sync's drafts except `pt_cloud_status_running`, and `git diff` shows Part B changed only in the two headers.
- The `PillToggle.buildPillToggle` RTL observation stands as the Disposition records it: the code still sets `translationX = pillW * idx` at layout and in the tap animation. Not re-raised.

#### Findings (round 2)

No findings.

**Fresh read of all 39 keys: checked, no finding.**
- **Agreement.**
  - The pill and both quick-menu labels end in a feminine word agreeing with خدمة («متوقفة», «متاحة», «غير متاحة»), as the family's «لا تستجيب» does.
  - Under the title «الخدمة», «متوقفة» agrees with it. The other six values are genderless or agree with their own noun («استجابة غير متوقعة», «جارٍ بدء التشغيل»).
  - The level segments are masculine, agreeing with مستوى.
  - «أفضلها» and «مضمّنة» take the feminine singular of the non-human plural نماذج, and «تتفرغ قدرة جهازك كلها» agrees with قدرة.
- **Pill family.** `translation_error_not_running` keeps the «خدمة %1$s: …» shape (the 2026-09-29 decision), and its status byte-matches `pt_cloud_status_not_running`. `pt_cloud_status_unreachable` and `pt_cloud_status_other` byte-match the status parts of `translation_error_unreachable` and `translation_error_bad_response`.
- **Terms against the file.**
  - «الصق» is `hint_deepl_key`'s verb, «مفتاح» is the key noun of `llm_backend_api_key_label` and `tr_service_key_tail_fmt`, and «معطّل» is the Off of `settings_cell_history_summary_off` and `capture_lifecycle_state_off`.
  - «توكنات» matches `tr_service_status_usage_today_fmt`, and «تحميل المزيد» sits with `word_detail_more_examples` «المزيد من الأمثلة».
  - The toast's «ابحث عن … إعدادات» is the keep-running cards' wording.
  - OCR as «قراءة النص» has the file's own precedent in `ocr_source_label` «تمت القراءة بواسطة» and the section header «تحويل الصورة إلى نص (OCR)». Nothing new argues against round 1's reasoning.
- **Register.** Formal MSA throughout, with masculine-singular imperatives (الصق، ابحث، اسحب) as in the rest of the file.
- **Bidi.** Checked with real values filled in and computed with `java.text.Bidi`.
  - All 39 values open with an Arabic letter, so each resolves RTL under the first-strong rule.
  - The only Latin or digit runs are «PlayTranslate Cloud», «GPU», «500» and «٢». The brackets around the last two resolve RTL.
  - No value has bidi controls, NBSP, zero-width characters or tatweel.
- **Widths, re-measured.** The tool's Arabic font is Geeza Pro, about 3% narrower than Noto; every result below holds with that margin added.
  - **Hub summaries:** 25 to 152 dp, against 178 dp on a 320 dp phone and 216 dp on a 360 dp phone.
  - **Pill:** 195 dp. That is 2 lines in a 174 dp portrait slot, breaking after the colon, and 1 line in landscape.
  - **Toast:** 394 dp, which takes 2 lines at 264, 296 and 320 dp.
  - **Crop pill:** 193 dp of the 270 dp available.
  - **Level segments:** 25 to 44 dp in bold, against about 57 dp.
  - **Key hint:** 140 dp of about 278 dp.
  - **Load more:** 74 dp.

#### Verdict (round 2)

**PASS.** The three round-1 changes landed as the Disposition says, and the fresh read of all 39 keys finds nothing: 0 🛑, 0 ❌, 0 ⚠️, 0 💬. Nothing open is a string issue:
- the recorded `PillToggle` RTL observation;
- the device pass that the round-1 appendix lists (the pill's portrait wrap, the status value at the left edge, the segmented control);
- one code note new to this file (from code and the bidi rules, not seen on a device). The cooldown line under the status row, like every Translation services row's, opens with an English description set in code (`PtCloudErrors` "Not running"; the other backends' "Rate limited", "Server error"). In ar the line therefore starts with a Latin letter, resolves as an LTR paragraph and sits left-aligned under the RTL status row: "Not running · إعادة المحاولة في …". The English text is app-wide, predates this delta and is already noted in the de, fr and ko sections; the RTL effect is the part those sections cannot show.

### After the final review (2026-10-27)

The segmented-control finding from round 1 is fixed in code at the developer's request. Both sliding controls (`buildPillToggle` and the Anki Sentence | Word `buildAnkiModeToggle`) now get the indicator's size and position from the selected segment's laid-out bounds on every layout. Previously they used `pillW * index`, so under RTL a selected segment other than the first drew its indicator off the track. `PillToggleIndicatorTest` reproduced that before the fix (indicator at x=370 and x=443 on a 300 px track) and passes after it, in RTL and LTR, after taps and resizes. The device pass on an ar phone is still owed.

## Delta review 2026-11-16 (Ask and word explain, voice service, imported recordings, PlayTranslate Cloud account, Anki notes, Japanese part-of-speech labels: 206 new keys and 7 changed)

Mechanical layer: `mech_check.py --locale ar --aapt2` -> `ar: 213 keys checked, 0 errors, 5 warnings, aapt2 ok` (the warnings: `pt_cloud_email_hint` identical to English, and `pt_cloud_code_sent_to[one]` / `[two]` without `%2$d`, judged below); `l10n_diff.py` -> `values-ar missing=0 orphan=0 modified=7` (the 7 MODIFIED are this delta's changed keys against the unmoved `l10n-sync` tag; each now carries the new meaning, judged below). **No 🛑 issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| anki_content_glossary_primary_desc | 💬 | تعريفات أول قاموس في ترتيبك يحتوي على الكلمة المميَّزة فقط، مكتوبةً بالطريقة التي يكتبها بها <xliff:g id="brand_yomitan" example="Yomitan">Yomitan</xliff:g>. يأتي القاموس المدمج في آخر الترتيب. لحقل «MainDefinition» في <xliff:g id="brand_lapis" example="Lapis">Lapis</xliff:g>. | تعريفات قاموس واحد فقط، هو أول قاموس في ترتيبك يحتوي على الكلمة المميَّزة، مكتوبةً بالطريقة التي يكتبها بها <xliff:g id="brand_yomitan" example="Yomitan">Yomitan</xliff:g>. يأتي القاموس المدمج في آخر الترتيب. لحقل «MainDefinition» في <xliff:g id="brand_lapis" example="Lapis">Lapis</xliff:g>. | «فقط» sits right after «الكلمة المميَّزة», where Arabic reads it as restricting that word ("a dictionary that contains only the highlighted word"). The English "Only" restricts the dictionary, which is the contrast with the option above it (every dictionary). The sibling label makes the sense recoverable, but «قاموس واحد فقط، هو…» says it outright. |
| local_audio_loaded_digest | 💬 | تم تحميل ملف android.db | ملف android.db مُحمَّل | `ttsCellSummary` (RootSettingsViewModel.kt:101) appends " · engine · voice" to this digest. For a voice service the engine is its host (`api.openai.com`, always Latin), so the Latin-final digest, the separators and the host merge into one LTR run (computed with `java.text.Bidi`: `[R:تم تحميل ملف ] [L:android.db · api.openai.com · Coral]`). On screen «ملف» then sits beside the voice name and «android.db» sits at the far left. Ending on an Arabic word splits it off: `[R:ملف ] [L:android.db] [R: مُحمَّل · ] [L:api.openai.com · Coral]`. A device engine whose label starts with a Latin letter merges the same way. The host and voice pair is a code issue (see the appendix). |
| voice_service_preset_openai | 💬 | متوافق مع <xliff:g id="brand_openai" example="OpenAI">OpenAI</xliff:g> | متوافقة مع <xliff:g id="brand_openai" example="OpenAI">OpenAI</xliff:g> | It is the value of the row titled «الخدمة» (OnlineTtsServiceActivity.kt:219) and an item of that row's menu, so it describes a خدمة, which is feminine. The 2026-10-27 review already holds status values to the gender of «الخدمة» («متوقفة»). |
| voice_service_preset_elevenlabs | 💬 | متوافق مع <xliff:g id="brand_elevenlabs" example="ElevenLabs">ElevenLabs</xliff:g> | متوافقة مع <xliff:g id="brand_elevenlabs" example="ElevenLabs">ElevenLabs</xliff:g> | Same fix as the OpenAI row; the two items sit in one menu and must agree. |

### Clean areas (checked, no findings)

**Ask section and the word page's "In this sentence" group** (`section_ask`, the `ask_*` and `cd_ask_*` keys, `cd_toggle_ask_visibility`, `word_explain_*`, `cd_word_explain`).
- The feature is named «اسأل» everywhere it is referred to: the header, «قسم «اسأل»» in the eye's label (the neighbours say «إظهار/إخفاء الترجمة»), and «ميزة «اسأل»» in the alert.
- «تمت الإجابة بواسطة %1$s» copies `translation_source_label`'s shape, «جارٍ طرح السؤال…» uses the file's «جارٍ …» progress pattern, and «إعادة المحاولة» is `update_error_retry`. An Ask answer is «إجابة», kept apart from a service's reply, «استجابة» (`translation_error_bad_response`, `voice_service_failure_bad_list`).
- The alert reads as one: the title «تتطلب ميزة «اسأل» نموذج ذكاء اصطناعي», then a body that repeats «نموذج ذكاء اصطناعي» and quotes «خدمات الترجمة», then a button «خدمات الترجمة». Both byte-match `settings_cell_translation_services`.
- `ask_out_of_scope` puts خدمة before the name, so it reads with PlayTranslate Cloud or Gemini filled in.
- Widths, with Android's Noto Naskh Arabic UI:
  - `section_ask`: 24 dp at 14 sp, in a one-line ellipsized header.
  - `ask_question_hint`: 125 dp at 16 sp. The English is 172 dp, in a field that loses only 56 dp of padding and the 36 dp send button.
  - `ask_preset_grammar_breakdown`: 53 dp at 12 sp medium on the 26 dp chip («تحليل نحوي», a natural name for a point-by-point grammar explanation).
- The word page's row «شرح استخدام هذه الكلمة» sits under the title «في هذه الجملة», and the cd «شرح الكلمة في هذه الجملة» says the same.

**Word list and definitions.**
- `definitions_need_webview` keeps "Android System WebView", the name Android shows for the app in Arabic (from memory, not checked on a device). It sits in a match_parent TextView with no maxLines (DefinitionDocument.kt:446), so it wraps.
- `dictionary_title_builtin` «القاموس المدمج» is two words, the term `yomitan_single_dict_subtitle` already uses.
- `section_words_count` follows `anki_group_words_count`'s «… · %d». The count is an Arabic-context number and lands on the left.
- The 28 `pos_*` labels:
  - None holds a separator character; the parentheses are the English's.
  - Each Japanese class takes the file's head noun (فعل / صفة / ظرف, beside `pos_verb` / `pos_adjective` / `pos_adverb`) plus an Arabic-script transliteration, as the file writes فوريغانا and كانجي (غ for g, تش for ch).
  - «متعدٍّ» / «لازم» are the standard Arabic grammar terms. «خاص» and «شاذ» keep "special" and "irregular" apart. «رابطة» is the linguistic copula, «غير مصنَّف» means unclassified, and «نعت سابق» (prenominal) stays distinct from `pos_determiner` «محدد».
  - Every label is Arabic-led, so the " · " line stays one RTL paragraph. The labels wrap, so length is not a risk.

**Anki.**
- The notes alert reads as one: «لا يوجد حقل لملاحظتك» / the body / «الحفظ على أي حال» (`llm_prompt_save_anyway`'s words), with the standard Cancel.
  - "set to Notes" is «مُعيَّن لمحتوى «الملاحظات»». That quote byte-matches `anki_content_notes`, which byte-matches `anki_group_notes`, as both comments ask.
  - The closing «حفظ البطاقة بدونها؟» follows the reviewed `anki_card_too_large_prompt` («حفظ بطاقة مبسّطة…؟»).
- The user's note is «ملاحظة», kept apart from «الملحوظة», Anki's note object in `anki_first_field_*`.
- The content rows:
  - «التعريفات (بتنسيق Yomitan)» stays distinct from the existing «التعريف».
  - «بتنسيق» is `anki_content_definition_desc`'s word.
  - «Glossary» and «MainDefinition» are quoted as written, with «حقل» added because the comments say they are Lapis fields.
  - «لـ Yomitan» uses the file's tatweel glue before a Latin brand.
- `anki_added_voice_fell_back` keeps its siblings' frame «تمت الإضافة إلى Anki (…)». «خدمة الصوت» byte-matches `audio_source_voice_service_name`. At 366 dp it takes 2 lines at a 296 dp toast width.

**Capture overlay and icon actions.**
- «التعريفات» and «لا شيء» (`settings_digest_none`) join «الترجمة / فوريغانا / بينيين». The pill sizes its segments from its own measure (OverlayModePill.kt:217, at least 78 dp), and the labels are 47 dp and 35 dp.
- `icon_action_tap_to_lookup` «تفعيل البحث عن الكلمات بالضغط» takes the lookup noun from `onboarding_a11y_row_lookup_title` and the tap from `icon_gesture_tap`. It is clearly not the hover action «عرض تعريف الكلمة عند المرور فوقها», and the same words serve the Hotkeys row and its dialog.

**PlayTranslate Cloud.**
- **Error pills.** They keep the «خدمة %1$s: …» shape (the 2026-09-29 decision).
  - They measure 219 to 317 dp at 14 sp. The two-line pill (TranslationErrorPills.kt:381) breaks after the colon, into a 160 dp line and a line of at most 153 dp, inside the 174 dp portrait slot.
  - «مغلقة نهائيًا» carries "for good" and avoids repeating خدمة.
- **Hub digests.** They measure 87 to 167 dp at 13 sp, against 178 dp on a 320 dp phone. A Levantine month («٣ تشرين الثاني», 190 dp) would ellipsize only at 320 dp.
- **The state families read as sets.**
  - Trial: «فترة تجريبية مجانية حتى …» on the digest and the card, «انتهت الفترة التجريبية (المجانية)» on the pill, the digest and the card. This mirrors the English's "Free trial ended" / "Trial ended".
  - Membership inactive: «العضوية غير نشطة» on the pill, the digest and «… منذ», and «لا توجد عضوية نشطة» with no date, as in the English.
  - Terms not accepted: «لم تتم الموافقة على الشروط» on the pill, the digest and the notice card, with «متوقفة مؤقتًا حتى تتم الموافقة على الشروط.» under the features.
  - Closed: «مغلقة» / «أُغلقت خدمة …» / «لم تعد الخدمة متاحة.».
  - Offline: «غير متاحة حاليًا», the same in the status row and both sign-in notices. It stays apart from «متوقفة», «تعذّر الاتصال» and the closed set, and it does not suggest the device is offline (the comment says it is online). The quick-menu label «غير متاحة» is a broader screen-reader state that contains it.
  - Member: «العضوية سارية (حتى …)».
- **Agreement.** Feminine throughout, with خدمة or the implied الميزات.
- **Brand placement.** The brand follows خدمة where the English sentence starts with it (`pt_cloud_intro`, `_signin_offline_new`, `_verify_offline`, `_closed_title`). It stays bare mid-sentence, and Ko-fi stays Latin.
- **Terms.** «الشروط والخصوصية» is both the toolbar title (148 dp at 20 sp) and the link, so «أوافق على الشروط والخصوصية» reads whole. «أوافق» is the button `hymt_legal_message` quotes.
- **The email hint.** It stays the example address (110 dp in the 13 sp one-line field), which is the mechanical warning, and correct.
- **The MODIFIED feature rows.** «معالجة قوية للصور» and «ترجمات متميزة» replace the old «قراءة النص على الشاشة» and «ترجمة النص». The subtitle drops «وتتفرغ قدرة جهازك كلها للعبة» for «دون استهلاك قدرة جهازك», and «وحدة GPU في الخادم» and «قدرة» stay as reviewed on 2026-10-27.

**Voice service.**
- The failure lines read as one family: «رفضت الخدمة…» / «تم استنفاد…» / «لم تستجب الخدمة…» / «تعذّر…», with the HTTP status in brackets after the sentence.
- Cross-references byte-match. «في «إعدادات الخدمة»» matches `voice_service_settings_row`, and «اضغط على «النموذج»» (twice) matches `voice_service_row_model`.
- Tokens: all 8 tokens of the legend and `{text}` / `{instructions}` are verbatim. `voice_service_issue_text_in_header` is reworded to open with Arabic.
  - Computed with `java.text.Bidi`, the paired-bracket rule resolves every brace pair beside Arabic text to RTL. Mirrored, they show each token as `{text}`, and the comma-separated list reads right to left in order.
- Remove is «إزالة» (row, alert button, title «إزالة خدمة الصوت؟»), and the key is «يُحذف», keeping the file's Remove/Delete split.
- Other terms:
  - «خيارات متقدمة» for the Advanced header.
  - «اختر» (`anki_deck_row_empty`) for Choose.
  - «استخدام» for the Use button.
  - «لم يتم إدخال مفتاح API.» for the no-key line, a statement as the comment asks.
  - «محرك تحويل نص إلى كلام» from `tts_no_engine_dialog_message`.
  - «صوت الجهاز» for the device voice in the toast, the remove alert and the voices alert.

**Imported recordings.**
- No language, website or community name appears, and «عليك الحصول على هذا الملف بنفسك» keeps the "source it yourself" sentence.
- Load is «تحميل», the file's verb for loading («تحميل المزيد», «جارٍ تحميل…»); the file's downloads are «تنزيل», in 64 strings. Import is «المستوردة» in the header, the file's «استيراد».
- The sizes read «تم نسخ %1$s من %2$s» and «حجمه %1$s من أصل %2$s», and the English cause follows a colon.
- Every value opens with an Arabic word («ملف android.db», «إزالة ملف android.db؟», whose ؟ is a strong RTL character).

**The 7 MODIFIED keys.** Each carries the new English meaning, and the old one is gone. The AI term is ruled below. «LLM» is gone from the three prose keys. Only the debug row `settings_debug_force_mmap_weights` keeps «نموذج LLM», as the English does.

### Source-side notes

- `docs/l10n-language-parameters.md`, the **AI** row: "one word per locale" assumes every language has a short form that works inside a sentence. Arabic has none in everyday use (below), so the file uses Latin «AI» on the chip and «الذكاء الاصطناعي» in running text. The row should record that ar exception, so the next sync doesn't "fix" it.

### Arabic appendix

**Ruling 1, the AI term: the file stays as translated. That means Latin «AI» on the chip and «ذكاء اصطناعي / الذكاء الاصطناعي» in running text. No key changes.**
- **The row's own criterion gives this split.** The criterion is "the short form consumer apps in the language show (a local acronym where it is the everyday one, else the Latin AI)".
  - Arabic has no everyday local acronym.
  - In running Arabic text, consumer apps use no short form at all: they write «الذكاء الاصطناعي». Latin "AI" appears only in brand names and compact badges.
  - So the chip takes the badge form, as the row requires ("never the spelled-out phrase there"), and the sentences take the phrase.
- **The link the row protects survives.** "AI" is the abbreviation of الذكاء الاصطناعي itself, not a second term, and the Ask alert sends the user to a page whose "AI" chips are read as exactly that.
- **Latin «AI» inside sentences would break the file's formal MSA register.** That is five sentences («نموذج AI», «مترجِمات AI», «لـ AI»). The file's Latin initialisms (API, URL, GPU, and «LLM» until now) are the ones with no everyday Arabic form; AI has one.
- **The prose is already one term.**
  - The header «للذكاء الاصطناعي».
  - Both subtitles: «مترجِمات الذكاء الاصطناعي».
  - The alert: «نموذج ذكاء اصطناعي» / «خدمة ذكاء اصطناعي».
  - The voice row: «صوت ذكاء اصطناعي».
  - The reviewed legal text `hymt_legal_message`: «نموذج ذكاء اصطناعي».
  - Definiteness changes with the grammar only.
- **If the developer keeps the row's literal "one word" instead, not recommended,** these six values would replace the current ones. The legal text stays as it is.
  - `settings_header_advanced_llm`: التكوين المتقدم لـ AI
  - `settings_llm_context_subtitle`: عبر الإنترنت فقط. امنح مترجِمات AI عبر الإنترنت آخر بضعة أسطر من النص المسجَّل للحصول على ضمائر وأسماء أكثر اتساقًا.
  - `llm_prompt_row_system_subtitle`: الشخصية والتعليمات المُرسَلة إلى مترجِمات AI، السحابية والعاملة على الجهاز.
  - `ask_no_llm_title`: تتطلب ميزة «اسأل» نموذج AI
  - `ask_no_llm_message`: ترسل ميزة «اسأل» سؤالك عن هذه الجملة إلى نموذج AI. أضف خدمة AI عبر الإنترنت، أو فعّل نموذجًا يعمل على الجهاز، من «خدمات الترجمة».
  - `voice_service_connect_subtitle`: استخدم صوت AI عبر الإنترنت بمفتاح API الخاص بك

**Ruling 2, «فعل نو» and «صفة نو»: no fix needed.**
- The head nouns differ, so the two labels never look alike.
- One word should not carry both: the Nu class is a few archaic verbs (死ぬ, 往ぬ), and の adjectives are nouns. This is not checked against the pack.
- Arabic script has no o/u contrast; و writes both (طوكيو، سوشي). So نو is the correct transliteration of ぬ and of の alike.
- Telling them apart would take a diacritic or an invented spelling, which helps no reader.
- The comment's "keep the romanized word" is written for Latin-script languages. Arabic-script transliteration after an Arabic head noun is the file's own precedent (فوريغانا، كانجي، كانا).

**`pt_cloud_code_sent_to`, every category with a real count.** The sentence is «أرسلنا رمزًا إلى you@example.com. الرمز صالح لمدة …».
- zero (0): «0 دقيقة», CLDR's zero form, never sent in practice.
- one (1): «دقيقة واحدة», with no digit, by the file's convention.
- two (2): «دقيقتين», genitive dual after «لمدة».
- few (3 to 10, including the usual 10): «10 دقائق».
- many (11 to 99): «15 دقيقة».
- other (100 and up): «100 دقيقة».

The two warnings for one and two missing `%2$d` are that convention; each quantity matches one number only.

**Placeholder contact points, read with values filled in.**
- «جارٍ طرح السؤال على Gemini…» and «تمت الإجابة بواسطة Qwen 3.5 2B».
- «لا تجيب خدمة PlayTranslate Cloud إلا عن…».
- «حتى ٣ نوفمبر» / «حتى ٣:٤٢ م».
- «انتهت الفترة التجريبية في ٣ نوفمبر ٢٠٢٥».
- «منذ ٣ نوفمبر».
- «تم نسخ 1.2 GB من 5.8 GB». Android formats sizes with Arabic units in ar, which is safer still.
- «لا يمكن للنموذج tts-1 استخدام…» and «حدّد الطلب الصوت Coral والنموذج gpt-4o-mini-tts.».
- «(HTTP 503)».
- «إلى you@example.com.» and «اشترك باستخدام you@example.com ليصل…».
- «فشلت قراءة هذا الملف: database disk image is malformed».

Each one reads grammatically, and each Latin value is an embedded LTR run inside an RTL paragraph.

**RTL.** First-strong sweep over all 213 values, with each `<xliff:g>` replaced by its example:
- 210 open with an Arabic letter, or with ⚠ and then Arabic.
- Three open with Latin:
  - `service_llm_badge`, a lone chip, correctly LTR.
  - `pt_cloud_email_hint`, an address, correctly LTR.
  - `pt_cloud_display_name_alpha`, which lays out as an LTR paragraph, «PlayTranslate Cloud (ألفا)». The tag sits right of the brand, so an RTL reader meets «(ألفا)» first. Its four surfaces hold it in wrap_content views placed at the start (toolbar, hub cell `hubRowTitle`, `item_online_service` `tvRowTitle`, the Capture & overlay row), so alignment is right and only the inner order differs.
  - The file's no-RLM convention was settled in the 2026-07 sections, and `notif_title` («PlayTranslate نشط») stands the same way. So this is an in-app check, not a finding.
- No value has bidi controls, NBSP or zero-width characters. The only tatweel is the «لـ» glue before Yomitan.

**Code note (not a string issue; from the code and `java.text.Bidi`, not seen on a device).**
- `ttsCellSummary` joins the Text-to-speech cell's parts with a bare " · ".
- For a voice service the parts are its host and its voice name, both Latin, so «api.openai.com · Coral» is always one LTR run. An RTL reader meets the voice before the host, whatever the android.db digest says, and the same happens to a device engine and voice that are both Latin.
- Wrapping each part with `BidiFormatter.unicodeWrap` (or FSI/PDI) in `ttsCellSummary` would fix every locale's RTL case at once. The `local_audio_loaded_digest` 💬 above covers only the digest's own seam.

**Still owed:** the device pass the earlier sections list. New here:
- the alpha title's inner order;
- the pill's colon break;
- the legend's token list;
- the Text-to-speech cell with a voice service and a file loaded.

**Verdict:** 0 🛑, 0 ❌, 0 ⚠️, 4 💬. The Arabic of all 213 keys reads as a native's, in the file's register and terms.

### Disposition (2026-11-16)

All 4 findings in the table applied byte-exact (1 applied: `💬`; 3 💬: `local_audio_loaded_digest`, `voice_service_preset_openai`, `voice_service_preset_elevenlabs`). Ruling on the AI term kept as translated (chip Latin "AI", running text ذكاء اصطناعي); the appendix's alternative values were not applied; the source-side request for an ar exception in the parameters doc's AI row is reported to the developer. After applying: `ar: 213 keys checked, 0 errors, 5 warnings, aapt2 ok`; only delta keys changed (scope check).

### Round 2 (2026-11-16), final review after applying round 1

Mechanical layer: `mech_check.py --locale ar --aapt2` -> `ar: 213 keys checked, 0 errors, 5 warnings, aapt2 ok` (the same five warnings round 1 judged: `pt_cloud_email_hint` identical to English, and `pt_cloud_code_sent_to[one]` / `[two]` without `%2$d`, each in placeholders and xliff ids); `l10n_diff.py --english-base <l10n-sync English>` -> `values-ar missing=0 orphan=0 modified=7` (the 7 changed keys, each holding the new meaning); README `readme_l10n_check.py ar` -> `[PASS] ar -> readme/README.ar.md` (the same with `--require-header`).


Round-1 changes checked (each value compared byte for byte with round 1's "suggested" cell; the old value is gone from the file; `scope_check.py ar` -> `ar OK; 213 delta keys differ from HEAD`, so nothing outside the delta moved and the four orphans are gone):
- `anki_content_glossary_primary_desc`: landed. «فقط» now restricts «قاموس واحد», and «هو أول قاموس…» is an appositive. The feminine «مكتوبةً … يكتبها» still agrees with تعريفات, across the inserted clause, and cannot attach to the masculine قاموس. The two content descriptions now contrast as «تعريفات كل القواميس» / «تعريفات قاموس واحد فقط», and «القاموس المدمج» still byte-matches `dictionary_title_builtin`.
- `local_audio_loaded_digest` «ملف android.db مُحمَّل»: landed. It is a nominal sentence (subject, then predicate) and uses the same noun as `audio_source_local_name` «ملف android.db». Computed with `java.text.Bidi` inside `ttsCellSummary`'s join: `[R:ملف ] [L:android.db] [R: مُحمَّل · ] [L:api.openai.com · Coral]`, with a device engine `[R: مُحمَّل · ] [L:Google] [R: · العربية]`. The digest is now its own RTL span, as round 1 intended. Measured: 124 dp at 14 sp, against 135 dp for the English. The host and voice pair is still one LTR run, which is the code note round 1 left to the developer.
- `voice_service_preset_openai` / `voice_service_preset_elevenlabs` «متوافقة مع …»: landed, and the two agree. They are the value of the «الخدمة» row (`OnlineTtsServiceActivity.refreshRows`) and the items of its PopupMenu (`showServiceMenu`). No other string quotes them: the translation-service presets (`llm_backend_preset_custom` and others) are separate keys on another page. Measured: 129 dp at 14 sp.

#### Findings (round 2)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| anki_content_glossary_desc | 💬 | تعريفات كل القواميس للكلمة المميَّزة، مكتوبةً بالطريقة التي يكتبها بها <xliff:g id="brand_yomitan" example="Yomitan">Yomitan</xliff:g>. لأنواع البطاقات المصمَّمة لـ <xliff:g id="brand_yomitan2" example="Yomitan">Yomitan</xliff:g>، مثل حقل «Glossary» في <xliff:g id="brand_lapis" example="Lapis">Lapis</xliff:g>. | تعريفات كل القواميس للكلمة المميَّزة، مكتوبةً بالطريقة التي يكتبها بها <xliff:g id="brand_yomitan" example="Yomitan">Yomitan</xliff:g>. لحقول أنواع البطاقات المصمَّمة لـ <xliff:g id="brand_yomitan2" example="Yomitan">Yomitan</xliff:g>، مثل حقل «Glossary» في <xliff:g id="brand_lapis" example="Lapis">Lapis</xliff:g>. | The sentence «لأنواع البطاقات المصمَّمة لـ Yomitan، مثل حقل «Glossary» في Lapis» gives a field as the example of a card type. Arabic shows this more plainly than the English, because it rightly adds «حقل». «لحقول أنواع البطاقات…» compares a field with a field. It also opens with «لحقل/لحقول», like its siblings (`anki_content_glossary_primary_desc`, `anki_content_frequency_values_desc`, `anki_content_pitch_position_desc`: «لحقل «…» في Lapis»). Optional: the meaning is recoverable as it stands, and the English has the same shape (see the source-side note). The description wraps (`AnkiPickerViews`: `maxLines = Int.MAX_VALUE`, no ellipsize). |

Source-side note:
- `anki_content_glossary_desc` (English): "For card types made for Yomitan, such as Lapis's “Glossary”." gives a field as the example of a card type. "For fields of card types made for Yomitan, such as Lapis's “Glossary”" would match what the picker maps (a field) and its siblings' "For Lapis's “…”".

**Fresh read of all 213 keys by screen: checked, nothing else found.**
- **Ask section and "In this sentence".**
  - The feature is «اسأل» on the header, «قسم «اسأل»» in the eye's label (beside «إظهار/إخفاء الترجمة / الكلمات / النص الأصلي»), and «ميزة «اسأل»» in the alert.
  - The alert reads as one: title, body, then a button whose «خدمات الترجمة» byte-matches `settings_cell_translation_services`, quoted the same way in the body.
  - «تمت الإجابة بواسطة» follows `translation_source_label`, and «إعادة المحاولة» is `update_error_retry`.
  - The cut-answer line is followed by "Answered by" on a new line (`answerFooter`), and both read in that order.
  - `ask_out_of_scope` is produced only by PlayTranslate Cloud (`PtCloudErrors` `out_of_scope`), so «لا تجيب خدمة PlayTranslate Cloud…» always has a service to agree with.
  - Re-measured: `section_ask` 24 dp at 14 sp, `ask_question_hint` 125 dp at 16 sp, chip 53 dp at 12 sp medium.
- **Word list and definitions.**
  - The 28 `pos_*` labels take the file's head nouns (فعل / صفة / ظرف) and contain no separator characters. «متعدٍّ» and «لازم» agree with an implied فعل.
  - «القاموس المدمج» is the term `yomitan_single_dict_subtitle` uses, and `section_words_count` follows `anki_group_words_count`.
- **Anki.**
  - The notes alert reads as one, and «الملاحظات» byte-matches `anki_content_notes` and `anki_group_notes`.
  - «عيّن / مُعيَّن» is `anki_first_field_unmapped`'s verb, and the user's «ملاحظة» stays apart from Anki's «الملحوظة».
  - The voice toast keeps the «تمت الإضافة إلى Anki (…)» frame.
- **Capture overlay.**
  - «التراكبات» is `floating_menu_panel_overlays`, and «التعريفات» / «لا شيء» re-measure at 47 and 35 dp at 14 sp.
  - The tap-to-lookup action reuses «البحث عن الكلمات» and «الضغط».
- **PlayTranslate Cloud.**
  - Each state reads as one state across the pill, the digest and the card: trial, trial ended, membership inactive, terms not accepted, closed and offline. The states stay apart from each other.
  - Agreement is feminine with خدمة or the implied الميزات throughout.
  - «الشروط والخصوصية» is both the toolbar title and the link, so «أوافق على الشروط والخصوصية» reads whole.
  - The sign-in buttons stack vertically: the primary is `match_parent` at 15 sp bold, «تجربة PlayTranslate Cloud مجانًا» 202 dp and «بدء الفترة التجريبية المجانية» 151 dp.
  - The alpha title is 225 dp at 20 sp, against 248 dp for the English.
- **Voice service.**
  - The failures read as one family. «لم تستجب / لم تُرجع / استجابة» keep a service's reply apart from an Ask «إجابة».
  - «في «إعدادات الخدمة»» and «اضغط على «النموذج»» (twice) byte-match their rows.
  - All tokens are verbatim.
  - Remove is «إزالة», and the key «يُحذف».
  - «الصوت» for audio matches `anki_group_audio` and `audio_source_game_name`.
- **Imported recordings.**
  - No language, website or community name appears.
  - Load is «تحميل», kept apart from the file's «تنزيل».
  - «إعدادات تحويل النص إلى كلام الأخرى» puts the feminine «الأخرى» on إعدادات, correctly after the whole construct.
  - Sizes come from `Formatter.formatShortFileSize`, which localizes the unit and wraps the run in RTL.
- **The 7 MODIFIED keys.** Each carries the new meaning, and «LLM» survives only in the debug row, as in English. The applied AI text matches round 1's ruling (chip «AI», prose «الذكاء الاصطناعي / ذكاء اصطناعي», `hymt_legal_message` unchanged). The header measures 130 dp at 11 sp medium, and it wraps.
- **Plurals: `pt_cloud_code_sent_to`, all six categories.**
  - zero «لمدة 0 دقيقة»
  - one «لمدة دقيقة واحدة», with no digit
  - two «لمدة دقيقتين», genitive dual after the construct «لمدة»
  - few (n mod 100 = 3 to 10) «10 دقائق»
  - many (n mod 100 = 11 to 99) «15 دقيقة»
  - other (100 to 102, 200 to 202, …) «100 دقيقة»
  
  Each category keeps the email span. The two digit-less items are the mechanical warnings, and they are correct.
- **RTL and mixed script.** First-strong sweep with each span replaced by its example:
  - 210 of the 213 keys open with an Arabic letter, or with ⚠ and then Arabic. Three open with Latin: the chip «AI», the email hint, and `pt_cloud_display_name_alpha`, as round 1 recorded and left to the device pass.
  - Computed with `java.text.Bidi`, each in its own RTL paragraph:
    - the request legend: every brace pair resolves R, so each token is its own LTR run and the list reads right to left in order;
    - `{text} … {instructions}` in the header issue;
    - «(HTTP 503)» and «(no such table: android)»: brackets R;
    - «…: database disk image is malformed»: the colon stays with the Arabic;
    - «… Qwen 3.5 2B…»: one LTR run, with the ellipsis on the Arabic side;
    - «… PlayTranslate Cloud؟» (؟ is strong AL);
    - the code line with «10 دقائق».
  - Punctuation is Arabic only (، ؛ ؟ « »). The only ASCII commas are in the date examples, which the device formats.
  - The only non-letter character is the existing tatweel of «لـ Yomitan». No value has bidi controls, NBSP or zero-width characters.
- **Register.** Formal MSA, with masculine-singular imperatives throughout (اضغط، أضف، تحقق، اختر، الصقه، ألغِ، حمّله، اشترك، سجّل) and verbal nouns on buttons.

#### Verdict (round 2)

**PASS.** 0 🛑, 0 ❌, 0 ⚠️, 1 💬 (optional, `anki_content_glossary_desc`). All four round-1 fixes landed byte-exact and broke no neighbour. The README bullet passes (see `l10n-review/readme/ar.md`). Still owed and not a string issue: round 1's device pass (the alpha title's inner order, the pill's colon break, the legend's token list, the Text-to-speech cell with a voice service and a file loaded) and its `ttsCellSummary` code note.

**Correction to the round-1 Disposition (2026-11-16):** its list names the first applied finding as "1 applied: `💬`", a slip of the coordinator's script; that finding is 💬 `anki_content_glossary_primary_desc`, applied byte-exact like the others.

#### Disposition (round 2, 2026-11-16)

The optional 💬 applied byte-exact at the developer's request: `anki_content_glossary_desc` («لحقول أنواع البطاقات…»). The English has the same field-versus-card-type mismatch; reported as a source-side note. After applying: mech_check 0 errors, aapt2 ok, only delta keys changed, `:app:processDebugResources` green.

## Delta review 2026-11-23 (translation service picker, detached window, Auto Copy to Clipboard, text-to-speech auto-play, AI Voice Service: 27 new keys, 1 changed, 1 orphan removed)

Mechanical layer: `mech_check.py ar` -> `ar: 28 keys checked, 0 problems, 0 warnings`; `l10n_diff.py --english-base <en-base>` -> `values-ar   missing=0  orphan=0  modified=1` (the one MODIFIED is `audio_source_voice_service_name`, by design, now «خدمة الصوت بالذكاء الاصطناعي»). `git diff` of the locale file holds the 27 added strings at their English positions, the one changed line, and the removal of `tts_voices_section_header`; nothing outside the delta moved. No bidi controls, NBSP, tatweel, raw apostrophes or em dashes in the new values. **No 🛑 issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| detached_status_idle_hint | 💬 | اسحب الشريط العلوي لنقل هذه النافذة. اسحب إحدى الزاويتين السفليتين لتغيير حجمها. كل ما عدا ذلك في القائمة ⋯. | اسحب الشريط العلوي لنقل هذه النافذة. اسحب إحدى الزاويتين السفليتين لتغيير حجمها. بقية الإجراءات في القائمة ⋯. | «كل ما عدا ذلك» calques "Everything else", and its singular «ذلك» reads as pointing back to the resize sentence alone. «بقية الإجراءات» says what the menu holds, in the word of the ⋯ button's own label «مزيد من الإجراءات» (`cd_more_actions`, DetachedWindowBar.kt:149, also the menu's pane title). Optional: the current sentence is grammatical and understood. |

### Clean areas (checked, no findings)

**Translation service picker and its failure alert.**
- The title «اختيار خدمة ترجمة» mirrors `ocr_picker_title` «اختيار أداة OCR» (verbal noun + construct), and `cd_choose_translation_service` is the same text, as `cd_choose_ocr` is in this file. TalkBack reads it after «تمت الترجمة بواسطة DeepL».
- The message «تُعاد ترجمة هذا النص بالخدمة التي تختارها. تبقى إعداداتك كما هي.» carries both facts (this text only; nothing saved). «تُعاد» agrees with the feminine «ترجمة». It speaks of "the service you choose", so it introduces the buttons under it and cannot be read as describing the footer button «خدمات الترجمة» (`settings_cell_translation_services`). The dialog as a set: title, message, «الترجمات عبر الإنترنت» / «الترجمات دون اتصال», then «خدمات الترجمة» and «إلغاء».
- The alert: «تعذّرت الترجمة» byte-matches `anki_translation_error` and `hold_translation_failed`, then «تعذّر على خدمة Firefox Translations ترجمة هذا النص.», then «موافق». «تعذّر على + agent + verbal noun» is the standard construction. «خدمة» before the name keeps the file's error-pill frame («خدمة %1$s: …», the 2026-09-29 decision), which is also what the alert shows for an online service's reason (ChosenServiceTranslation.message), so both messages of this alert name the service the same way. Calling ML Kit or an on-device model a «خدمة» matches the picker, which lists them as translation services.

**Gestures page and the panel row.**
- `icon_action_pull_out_window` «إخراج نافذة النتائج» sits under the gesture «السحب» beside «عرض تعريف الكلمة عند المرور فوقها» (DragAction has these two). The translator's reason for «إخراج» over «سحب» holds: «السحب: سحب نافذة النتائج» would read as moving a window. «إخراج» is the verb for taking something out of a drawer. It names the window «نافذة النتائج» once, and the window's own strings say «هذه النافذة». The row wraps (settings_row_choice, Text.PT.RowTitle, no maxLines).
- `floating_menu_panel_detach` «تحويل إلى نافذة» beside «فتح PlayTranslate», «اللغة», «التراكبات». Avoiding a lone «فصل» (Disconnect in everyday Android Arabic) is right, and «تحويل إلى …» is a common command form.

**Detached window bar, idle text and menu.**
- `detached_bar_capture` «التقاط» is the file's command form (`floating_menu_capture_screen` «التقاط\nالشاشة», `icon_action_capture_screen` «التقاط الشاشة»); `detached_menu_group_capture` «الالتقاط» is the definite noun (`settings_cell_capture_overlay` «الالتقاط والتراكب»). Command and noun differ, as the comment asks.
- `detached_status_idle` «اضغط على «التقاط» لترجمة شاشة اللعبة» follows `status_idle`, and the quoted word byte-matches `detached_bar_capture`.
- The hint's grammar: «إحدى الزاويتين السفليتين» (feminine dual, genitive) is exact, as DetachedWindow has two bottom-corner pads (BOTTOM_LEFT, BOTTOM_RIGHT); «حجمها» refers to «النافذة». "⋯" kept. The one wording note is the 💬 above.
- `detached_bar_minimize` «تصغير» is AOSP's Minimize (the translator's fetch of WMShell `minimize_button_text`; I did not re-fetch).
- The four headings as a set: «هذه النتيجة» / «النص» / «الالتقاط» / «PlayTranslate». Headings, not sentences. The rows under them («إضافة إلى Anki», «قراءة بصوت عالٍ», «إخفاء/إظهار النص الأصلي», «إخفاء/إظهار الترجمة», «حجم النص», «تعديل المنطقة», «تصغير») are all verbal-noun commands.
- Hide/show: one pair of verbs, «إخفاء» / «إظهار», used identically in both pairs and taken from `cd_toggle_original_visibility` «إظهار/إخفاء النص الأصلي» and `cd_toggle_translation_visibility` «إظهار/إخفاء الترجمة»; the objects are the section names `section_original` «النص الأصلي» and `section_translation` «الترجمة».

**Auto Copy to Clipboard.**
- «النسخ التلقائي إلى الحافظة»: «الحافظة» is Android's clipboard word in Arabic (the translator's SystemUI fetch; the file had no clipboard term), and «النسخ» is the file's copy («نسخ», «تم النسخ»).
- The subtitle «يُنسخ النص الأصلي بعد كل التقاط. لا يُنسخ أثناء الترجمة التلقائية.» mirrors `tts_auto_play_original_subtitle` «يُنطق بعد كل التقاط. لا يُنطق أثناء الترجمة التلقائية.» word for word apart from the verb; «النص الأصلي» = `tts_auto_play_original_title`, «الترجمة التلقائية» = `settings_header_auto_translate`. Two full sentences, not a calqued fragment.

**Text-to-speech page.**
- `tts_auto_play_header` «النطق التلقائي» over «الكلمات» (= `section_words`) and «النص الأصلي» (= `section_original`), with «تُنطق الكلمة عند البحث عنها.» and «يُنطق بعد كل التقاط. …» under them. One verb across header and both subtitles; «يُنطق» agrees with the masculine row title; «البحث عن» is the file's lookup («البحث عن الكلمات»). Avoiding «التشغيل التلقائي», the file's OEM Autostart term, is a defensible call; «النطق» is already the file's TTS speech word (`voice_service_model_not_listed_message`, `local_audio_*`).
- `tts_voice_online` «عبر الإنترنت» / `tts_voice_offline` «دون اتصال» are the file's Online/Offline (the picker headers, `degraded_warning_offline`), short standalone status words beside `tts_voice_needs_download` «يتطلب تنزيلاً». The subtitle's order is a code issue (source-side note 1).
- `audio_source_voice_service_name` «خدمة الصوت بالذكاء الاصطناعي»: AI as «الذكاء الاصطناعي» in running text per the 2026-11-16 ruling (Latin «AI» only on the chip), not «عبر الإنترنت». It keeps the generic «خدمة الصوت» as its head, so `anki_added_voice_fell_back`, `voice_service_failed_title` «لم تستجب خدمة الصوت» and `voice_service_remove_confirm_title` «إزالة خدمة الصوت؟», which keep the generic wording as English does, still read as this service. It reads as one noun phrase in all three places (group header, Anki picker section, toolbar title).

**Widths** (Measure.java, Noto Naskh Arabic UI; the tool has only the regular Arabic face, which is what a 500-weight request gets on a system font set of 400 and 700, from memory, not checked on the Thor). Render code read: ActionOverflowMenu rows 15 sp medium, maxLines 1, room 280 − 16 − 24 − 16 − 16 = 208 dp; headings 12 sp medium, maxLines 1, room 248 dp; DetachedWindowBar pill label 14 sp sans-serif-medium (PILL_LABEL_SP, DetachedWindowBar.kt:308-309), maxLines 1; the Arabic face is the same at either weight, so the pill numbers hold.

| widget | room | ar (1.0) | ar (1.3) | English |
|---|---|---|---|---|
| menu row `detached_bar_minimize` | 208 dp | 33.3 | 43.2 | |
| menu rows hide / show original | 208 dp | 101.7 / 101.0 | 132.2 / 131.3 | Hide original 85.1 |
| menu rows hide / show translation | 208 dp | 74.0 / 73.3 | 96.2 | Show translation 113.0 |
| headings result / text / capture | 248 dp | 50.8 / 22.1 / 32.8 | 66.0 / – / 42.7 | This result 56.8 |
| bar pill `detached_bar_capture` beside Auto «تلقائي», 14 sp medium | drops names sooner | 31.1 beside 29.7 | 40.4 beside 38.6 | Capture 49.5, Auto 29.7 (medium) |
| panel row `floating_menu_panel_detach` | | 87.6 | 113.9 | neighbour «فتح PlayTranslate» 117.9 |
| toolbar `audio_source_voice_service_name`, 22 sp | 296 dp (360 dp phone) | 252.4 | 328.0 (290.2 at 1.15) | 157.7 (205.0 at 1.3) |

Everything fits at the default scale with room to spare. The one overflow is the toolbar title at font scale 1.3 on a 360 dp phone, where it ellipsizes (English does not). Not a finding: no natural Arabic for "AI voice service" fits 296 dp at 1.3 («خدمة صوت الذكاء الاصطناعي» 307.1, «خدمة صوت بالذكاء الاصطناعي» 315.4), and the short ones drop "AI" («خدمة الأصوات الذكية», 220.6, "smart voices") or bring Latin «AI» into running text against the 2026-11-16 ruling.

### Source-side notes

1. **`TtsVoiceLabels.subtitle` (TtsVoiceLabels.kt:66-80) hard-codes the voice quality in English** and puts it first, so in ar a voice row's subtitle starts with a Latin letter and lays out as an LTR paragraph. Computed with `java.text.Bidi`: `LTR para: [L:High quality · ] [R:عبر الإنترنت · يتطلب تنزيلاً]`. On an RTL screen it is left-aligned, and an Arabic reader meets the parts as Needs download, Online, High quality from the right. No string can fix it; localizing the five quality labels would (they would then lead with Arabic). Confirms the translator's note 1, from the code, not seen on a device.
2. **Stale English comment on `anki_added_voice_fell_back`**: it says "Voice service" is the name in `audio_source_voice_service_name`, which is now "AI Voice Service". ar is unaffected (the toast's «خدمة الصوت» is the new name's head); other locales may be steered wrong by it.

### Arabic appendix

**RTL, first strong character.** All 28 values open with an Arabic letter (computed: every first strong character is AL, with each `<xliff:g>` replaced by its example). Bidi runs with real values, `java.text.Bidi`, default direction:
- «تعذّر على خدمة Firefox Translations ترجمة هذا النص.» -> `RTL para: [R:تعذّر على خدمة ] [L:Firefox Translations] [R: ترجمة هذا النص.]`; the same shape for «Hunyuan-MT 7B» and «Gemma 3» (a trailing digit stays inside the Latin run), and a user-typed Arabic name («خادمي») is one RTL run.
- The hint, current and suggested: one RTL run, with «⋯.» at its end on the Arabic side (U+22EF is not a mirrored character).
- The alert's other message shape, for comparison: «خدمة DeepL: نفدت الحصة الشهرية» -> `[R:خدمة ] [L:DeepL] [R:: نفدت الحصة الشهرية]`.

**Placeholder grammar.** The one placeholder, `translation_pick_failed_generic`'s service name, is the second term of the construct «خدمة %1$s», where a Latin or typed name needs no case ending and no agreement; the verb «تعذّر» is impersonal, so a feminine or plural-looking name changes nothing.

**Postposed modifiers in bare noun phrases.**
- «النسخ التلقائي إلى الحافظة»: the definite adjective can only agree with «النسخ», and «إلى الحافظة» attaches to the verbal noun (copy to).
- «خدمة الصوت بالذكاء الاصطناعي»: «بالذكاء الاصطناعي» attaches either to «خدمة» (an AI service) or to «الصوت» (a voice made by AI); both readings are "AI voice service", and neither attaches it to anything wrong.
- «النطق التلقائي», «إخراج نافذة النتائج», «تحويل إلى نافذة», «اختيار خدمة ترجمة», «هذه النتيجة»: an agreeing adjective, a construct chain, or a prepositional phrase on a verbal noun; no ambiguous attachment.

**Still owed (device):** the earlier sections' device pass, and, new here, the voice-row subtitle's alignment (source-side note 1) and the toolbar title at font scale 1.3.

### Verdict (round 1)

**PASS.** 0 🛑, 0 ❌, 0 ⚠️, 1 💬 (optional, `detached_status_idle_hint`). The 28 values read as a native's, in the file's register and terms; every cross-reference byte-matches; every one-line widget fits at the default scale.

### Disposition (round 1, 2026-11-23)

Applied by the coordinator: `detached_status_idle_hint`, last sentence «بقية الإجراءات في القائمة ⋯.» (💬; the ⋯ button's own word, where the old sentence copied the English). Noted for the developer, not string-fixable: the voice-row subtitle's quality part is hard-coded English in `TtsVoiceLabels`, which makes the Arabic line left-to-right; the `anki_added_voice_fell_back` comment still names the service "Voice service". Mechanical check after the fix: `ar: 28 keys checked, 0 problems, 0 warnings`.

### Round 2 (2026-11-23), final review after applying round 1

Mechanical layer: `mech_check.py ar` -> `ar: 28 keys checked, 0 problems, 0 warnings`; `l10n_diff.py --english-base <en-base>` -> `values-ar   missing=0  orphan=0  modified=1` (the one MODIFIED is `audio_source_voice_service_name`, by design: base "Voice service", now "AI Voice Service", loc «خدمة الصوت بالذكاء الاصطناعي»). `git diff` of the locale file (read-only) holds exactly the 27 added strings at their English positions, the one changed line and the removal of `tts_voices_section_header`, which is gone from the file; nothing else moved. Swept by script: every one of the 28 values opens with an Arabic letter (first strong character AL, each `<xliff:g>` replaced by its example), and none holds a bidi control, NBSP, tatweel, raw apostrophe or em dash. **No 🛑 issues.**

Round-1 fix checked: `detached_status_idle_hint` now ends «بقية الإجراءات في القائمة ⋯.», byte-identical to round 1's suggested value, and the old «كل ما عدا ذلك» is gone. It is a plain nominal sentence (subject «بقية الإجراءات», predicate «في القائمة ⋯»), its «الإجراءات» is the word of the ⋯ button's label `cd_more_actions` «مزيد من الإجراءات», and the two sentences before it are untouched. `java.text.Bidi`: `RTL para: [R:اسحب الشريط العلوي … بقية الإجراءات في القائمة ⋯.]`, one run, with «⋯.» on the Arabic side. The hint wraps (status hint text), so no width question. The fix broke no neighbour: no other string quotes the hint, and the idle line above it is unchanged.

#### Findings (round 2)

None.

#### Clean areas (round 2)

Read fresh against the code and the on-screen neighbours, as sets.

- **The picker.** Credit «تمت الترجمة بواسطة DeepL», gear read as «اختيار خدمة ترجمة» (= `cd_choose_translation_service`, the same text as the title, as `cd_choose_ocr` = `ocr_picker_title` «اختيار أداة OCR» in this file). Then the title, the message «تُعاد ترجمة هذا النص بالخدمة التي تختارها. تبقى إعداداتك كما هي.» (both facts; it speaks of the service you choose, so it introduces the buttons below and not the footer), the headers «الترجمات عبر الإنترنت» / «الترجمات دون اتصال», and the footer «خدمات الترجمة» (= `settings_cell_translation_services`) and «إلغاء». Formal register, «إعداداتك» as the file's 2nd-person possessive.
- **The failure alert.** «تعذّرت الترجمة» (byte-match `anki_translation_error`, `hold_translation_failed`), message «تعذّر على خدمة %1$s ترجمة هذا النص.», «موافق». Read in `ChosenServiceTranslation.message`: an online service's failure takes the error pill's text instead (`translation_error_*`, all «خدمة %1$s: …»), so both message shapes of this one alert name the service with «خدمة» before it. Bidi with real names: `[R:تعذّر على خدمة ] [L:Firefox Translations] [R: ترجمة هذا النص.]`, the same shape for «Hunyuan-MT 7B» and «ML Kit». The name is the second term of a construct after an impersonal verb, so no case or agreement touches it.
- **The bar and the idle text.** Pills «تلقائي» / «إيقاف مؤقت» (existing) and «التقاط» (`detached_bar_capture`, the command form of `floating_menu_capture_screen` «التقاط\nالشاشة»); the idle line «اضغط على «التقاط» لترجمة شاشة اللعبة» quotes it byte for byte. Read in `DetachedWindow`: the window's own big Capture button (`captureButton`, labelled with `floating_menu_capture_screen`) shows only when the window is too small for the page, so it is never on screen with the idle line.
- **The menu's four headings and rows** (`DetachedWindow.Menu.menuGroups`): «هذه النتيجة» over «إضافة إلى Anki», «قراءة بصوت عالٍ»; «النص» over the ruby switch, «إخفاء/إظهار النص الأصلي», «إخفاء/إظهار الترجمة», «حجم النص»; «الالتقاط» (definite noun) over the folded «تلقائي» / «التقاط» (command), «تعديل المنطقة», the languages, OCR, MangaOCR, «التراكبات»; «PlayTranslate» over «فتح PlayTranslate», «إيقاف» / «إخفاء». Headings are noun phrases, rows verbal-noun commands. Hide/show is one pair of verbs, «إخفاء» / «إظهار», used the same way in both pairs and taken from `cd_toggle_original_visibility` / `cd_toggle_translation_visibility`, with the objects `section_original` «النص الأصلي» and `section_translation` «الترجمة». «تصغير» (`detached_bar_minimize`) is not used elsewhere in the file for anything else.
- **Gestures page and the panel row.** «إخراج نافذة النتائج» under «السحب» beside «عرض تعريف الكلمة عند المرور فوقها» (verbal nouns, as all `icon_action_*`), naming the window once as «نافذة النتائج», which the hint calls «هذه النافذة». «تحويل إلى نافذة» beside «اللغة», «التراكبات», «فتح PlayTranslate». Round 1's reasons (no «سحب» under «السحب», no lone «فصل») stand; nothing new to reopen them.
- **The Overlay group's last rows.** «مؤشر الحواف» / «إظهار توهّج خفيف…» then «النسخ التلقائي إلى الحافظة» («الحافظة», Android's word; «النسخ» = `toast_copied` «تم النسخ») and «يُنسخ النص الأصلي بعد كل التقاط. لا يُنسخ أثناء الترجمة التلقائية.», word for word the TTS subtitle apart from the verb, with «النص الأصلي» = `tts_auto_play_original_title` and «الترجمة التلقائية» = `settings_header_auto_translate`. «التقاط» as a counted noun is the file's own («من التقاط جديد», `translation_error_discard_card_message`).
- **The TTS page** (`TtsVoiceActivity`: headers «التسجيلات المستوردة», «خدمة الصوت بالذكاء الاصطناعي», «تحويل النص إلى كلام», then «السرعة», then «النطق التلقائي»). «النطق التلقائي» over «الكلمات» («تُنطق الكلمة عند البحث عنها.») and «النص الأصلي» («يُنطق بعد كل التقاط. لا يُنطق أثناء الترجمة التلقائية.»): one verb across header and both subtitles, «يُنطق» masculine with the row title, «البحث عن» the file's lookup. Voice-row parts «عبر الإنترنت» / «دون اتصال» are the file's Online/Offline, standalone like «يتطلب تنزيلاً». «خدمة الصوت بالذكاء الاصطناعي» keeps «خدمة الصوت» as its head beside «ربط خدمة صوت», «لم تستجب خدمة الصوت», «إزالة خدمة الصوت؟» and the toast «خدمة الصوت غير متاحة», which keep the generic wording as English does; AI is «الذكاء الاصطناعي» in running text per the 2026-11-16 ruling. Its voices' Anki labels are the voice names (`OnlineTtsAudioSource.selectionLabel`), so the name is never composed with other text.
- **Widths** re-measured with Measure.java (Noto Naskh Arabic UI; render code read in `ActionOverflowMenu`: headings 12 sp medium and rows 15 sp medium, both one line, ellipsized). At 1.0 / 1.3: menu rows «تصغير» 33.3 / 43.2, hide/show original 101.7 / 132.2, hide/show translation 74.0 / 96.2 (room 208 dp); headings 50.8 / 66.0, 22.1 / 28.7, 32.8 / 42.7 (room 248 dp); bar pill «التقاط» 31.1 / 40.4 beside «تلقائي» 29.7 / 38.6 at 14 sp medium; panel row 87.6 / 113.9. All fit. The toolbar title is 252.4 dp at 22 sp, 328.0 at 1.3, so it ellipsizes on a 360 dp phone at 1.3, as round 1 recorded. Not reopened: the shortest form that keeps the ruling's AI, «خدمة صوت بالذكاء الاصطناعي», is 315.4 dp at 1.3 and overflows too.

#### Source-side note (round 2)

- **The menu's fourth heading, "PlayTranslate", lays out left-aligned in Arabic.** From the code, not seen on a device: `ActionOverflowMenu.buildHeading` adds the heading as a `MATCH_PARENT` TextView with the default text alignment, so its alignment follows the text's own paragraph direction. `app_name` opens with a Latin letter (`java.text.Bidi`: `LTR para: [L:PlayTranslate]`), so in an RTL menu that heading sits at the left edge while «هذه النتيجة», «النص» and «الالتقاط» sit at the right. No string can fix it (`app_name` is not translatable). `textAlignment = View.TEXT_ALIGNMENT_VIEW_START` on the heading would. The rows are `WRAP_CONTENT` and placed by the row's layout direction, so «فتح PlayTranslate» is unaffected. Round 1's two source-side notes (the hard-coded English voice quality in `TtsVoiceLabels.subtitle`, the stale `anki_added_voice_fell_back` comment) still stand.

#### Verdict (round 2)

**PASS.** 0 🛑, 0 ❌, 0 ⚠️, 0 💬. The round-1 fix landed byte-exact and broke nothing near it; the 28 values read as a native's, in the file's register and terms, every cross-reference byte-matches, and every one-line widget fits at the default scale. Still owed and not string issues: the device pass (the voice-row subtitle's direction, the toolbar title at 1.3, and now the "PlayTranslate" heading's alignment).

### Disposition (round 2, 2026-11-23)

Round 2 found nothing. Applied after the final review at the developer's request, by the coordinator, without a further review round: `ocr_picker_message` (outside the delta) gets the final stop its English has, as its new twin `translation_picker_message` does. Analyzer, mechanical check and `:app:processDebugResources` green afterwards.

## Feature-time review 2026-11-23 (voice quality levels, the detached Capture button's spoken name: 7 keys localized with the code change)

Mechanical: `scripts/l10n_diff.py` missing=0 orphan=0; the 5 `tts_voice_quality_*` keys sit between `tts_voice_needs_download` and `tts_voice_online`, and the 2 `cd_detached_capture_*` keys between `detached_bar_capture` and `detached_bar_minimize`, as in English; no raw quote or apostrophe, no em dash, no leading or trailing space, no line break; each spoken name contains `detached_bar_capture` (case-insensitive, as `DetachedCaptureSpokenNameTest` checks). **No 🛑.**

### Findings

None.

### Clean areas

- **Scale.** جودة عالية جدًا / جودة عالية / جودة عادية / جودة منخفضة / جودة منخفضة جدًا: جودة is the file's word (`note_mlkit_*` جودة أقل, `offline_backend_quality_label` الجودة). Five distinct values, symmetric around جودة عادية; the adjectives agree with the feminine جودة, and جدًا is spelled as the file spells it in all 9 of its uses (tanween before the alif, as `tr_service_speed_very_slow` بطيء جدًا). Every value opens with an Arabic letter and holds no Latin or digit, so each part, and the subtitle the code joins with neutral " · ", lays out right to left: 「جودة عالية جدًا · عبر الإنترنت · يتطلب تنزيلاً」.
- **Spoken names.** التقاط الشاشة is byte-identical to `icon_action_capture_screen`; التقاط المنطقة uses المنطقة, the word of `floating_menu_btn_capture_region` التقاط\nالمنطقة. Both open with التقاط (`detached_bar_capture`) as its own word, are one line, and use the verbal noun as the file's button names do; the pair differs only in its object.
- **Render.** Both surfaces put the subtitle in `settings_row_choice`'s `tvRowSubtitle` (13 sp, no maxLines, no ellipsize: `TtsVoiceActivity.addChoiceRow`, `AudioSourcePickerView`), so a long level wraps and never clips; no width finding is possible here.

### Verdict

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. Nothing for the coordinator to decide.

## Delta review 2026-12-08 (Ask answer picker, saved questions and the Ask settings page, the Anki page for any Anki app, the audio recording alert, the built-in dictionary row: 46 new keys, 11 changed, 8 orphans removed)

Mechanical layer: `mech.py values-ar` -> `values-ar: 0 problems, 1 notes`. The note is the em dash in `llm_prompt_fatal_missing_word`, which copies its reviewed siblings `llm_prompt_fatal_missing_text` and `_strings` («… {text} — فبدون ذلك، …»); the em-dash rule binds the English file only. `widths.py values-ar` -> `HARD rows over budget: 0`. `git diff` of the locale file holds the 46 new values at their English positions, the 11 changed lines, and the 8 orphans removed (`anki_not_installed_title`, `_message`, `_get`, `anki_permission_rationale_title`, `_message`, `btn_continue`, `settings_anki_get_app_summary`, `settings_anki_grant_summary`; none is left in the file). Nothing else moved. `settings_ask_summary` has the six categories, with `one` and `two` digit-less and per-category `example` values (0, 3, 11, 100), as all of the file's other plurals have them. **No 🛑 issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| llm_prompt_kw_word_desc | ⚠️ | الكلمة المسؤول عنها، مع قراءتها وصيغها الواردة في الجملة | الكلمة التي تسأل عنها، مع قراءتها وصيغها الواردة في الجملة | «المسؤول عنها» is "asked about" only in classical grammar. Today's reader takes «المسؤول عن» as "responsible for", so the legend line reads "the word responsible for it". «التي تسأل عنها» can't be misread, and it is the wording of the key's own save-check line, `llm_prompt_fatal_missing_word` («بالكلمة التي سألت عنها»). Measured at 12 sp, it is 248 dp against 242 dp today: still one line, and the legend wraps anyway (`populateLegend`: no maxLines). |

### Clean areas (checked, no findings)

**The Ask answer picker** (`AskPicker.populate`, the twin of the translation picker).
- The title «اختيار مَن يجيب» is built like `translation_picker_title` «اختيار خدمة ترجمة»: a verbal noun, then its object. It says "who", not "service", so it covers both lists. The fatha on «مَن» rules out the misreading «مِن» ("from"). That is the file's light vocalization, used only to disambiguate («المُرسَلة», «الملتقَط», «مترجِمات»). `cd_choose_ask_service` is the same text, and TalkBack reads it after «تمت الإجابة بواسطة Gemini».
- The message «يُعاد طرح هذا السؤال على ما تختاره. تبقى إعداداتك كما هي.» follows the twin sentence for sentence:
  - the twin's first sentence is «تُعاد ترجمة هذا النص بالخدمة التي تختارها.»;
  - the second sentence matches the twin byte for byte;
  - «يُعاد» agrees with the masculine «طرح», and «طرح السؤال على» is the phrasing of `ask_status_asking`;
  - «ما تختاره» fits a service and a model alike, as the comment asks.
  - The title personifies the AI with «مَن», as English does with "who", and the body uses the neutral «ما». Each is idiomatic where it stands.
- The headers «خدمات الذكاء الاصطناعي عبر الإنترنت» (194 of 232 dp) and «النماذج العاملة على الجهاز» (133 dp) are the wording of `ask_no_llm_message` («خدمة ذكاء اصطناعي عبر الإنترنت», «نموذجًا يعمل على الجهاز») and of `llm_prompt_advisory_too_long` («النماذج العاملة على الجهاز»). AI is the running-text «الذكاء الاصطناعي» of the 2026-11-16 ruling. They differ from the Translation services headers «الترجمات عبر الإنترنت» / «الترجمات دون اتصال».

**Saved questions: the row's plus button and the editor page.**
- One term: «سؤال محفوظ», plural «الأسئلة المحفوظة». It appears in `cd_ask_add_question`, `ask_settings_add_title` (the same text, «إضافة سؤال محفوظ»), both editor titles, the delete message, the header, `settings_ask_summary` and `ask_prompt_system_row_subtitle`. «سؤال» is the file's word in `ask_*`. «محفوظ» is the participle of the file's Save («حفظ»), which is what a kept question is.
- Edit is «تعديل» (`floating_menu_edit_region` «تعديل المنطقة»).
- The title hint «العنوان» (39 of 300 dp) sits above «السؤال المراد طرحه عن النص الملتقَط». «النص الملتقَط» is the capture word of `history_hide_translations_toggle_subtitle`, and the text is not called a sentence. «المراد طرحه» follows the file's «المراد ترجمته».
- The delete alert has the shape of the reviewed Yomitan one:
  - title «حذف «تحليل نحوي»؟», with the same guillemets as `yomitan_delete_title`;
  - message «يؤدي هذا إلى إزالة السؤال المحفوظ من قسم «اسأل».», the pattern of `yomitan_delete_message` / `tr_service_remove_message`, with «قسم «اسأل»» exactly as `cd_toggle_ask_visibility` names the section;
  - button «حذف».
  
  Delete is «حذف» on the icon, the title and the button, never «إزالة». A user-typed title gets no case ending in Arabic, and a Latin one is its own LTR run (appendix).

**The Ask settings page and its editors.**
- The header «تعلّم اللغة» sits between «التكوين» and «الأدوات», over «اسأل», «بطاقات Anki», Yomitan and «تحويل النص إلى كلام». As a header among nouns, «تعلّم» reads as the verbal noun.
- The cell and the toolbar title are «اسأل», which is `section_ask`.
- On the page:
  - The header «الأسئلة المحفوظة» sits over «إضافة سؤال محفوظ».
  - «خيارات متقدمة» is `voice_service_advanced_header`, byte for byte.
  - «موجّه النظام لكل الأسئلة» takes «موجّه النظام» from `llm_prompt_row_system_title`, and «لكل الأسئلة» belongs to the prompt.
  - The subtitle «التعليمات المُرسَلة مع كل سؤال: الأسئلة المحفوظة، والأسئلة التي تكتبها، وزر شرح الكلمة.» is a noun phrase. That is how the file writes this kind of subtitle: compare `llm_prompt_row_system_subtitle` «الشخصية والتعليمات المُرسَلة إلى …». It is not a calque, and «شرح» is the verb of `cd_word_explain`.
  - «سؤال الكلمة» parallels «شرح الكلمة»: the question concerning the word. It cannot read as "a question's word" (that would be «كلمة السؤال») or as a spoken question. Its subtitle «السؤال الذي يُطرَح عند الضغط على زر شرح الكلمة. يُرسَل معه موجّه النظام أعلاه، كما هو الحال مع كل سؤال.» points «أعلاه» at the row above it.
- `settings_ask_summary` read with real counts, against 216 dp (the widest is 90 dp):
  - 0: «0 سؤال محفوظ», the file's zero convention («0 معنى», «0 نتيجة», «0 سطر»).
  - 1: «سؤال محفوظ واحد».
  - 2: «سؤالان محفوظان», nominative dual, which is correct for a standalone line.
  - 3 and 10: «3 أسئلة محفوظة», a broken plural of a non-human noun with a feminine singular adjective.
  - 11 and 99: «11 سؤالًا محفوظًا», accusative singular tamyīz, with the adjective agreeing.
  - 100 and 102: «100 سؤال محفوظ», genitive singular. 102 falls in CLDR's `other` (n mod 100 = 2), and the digit form follows the file's `other` items.

**The four editor titles** (the brief's judgment point; widths from `widths.py`, 360 dp phone, font scale 1).
- `ask_prompt_system_editor_title` «موجّه النظام في «اسأل»», 189 of 215 dp beside «إعادة تعيين» drawn as the Reset action (57 dp). It keeps "system", so it tells this prompt from the Translation services page's «موجّه النظام». It names the section by its exact word, in quotes after a preposition, so it cannot read as an order to ask.
- `ask_prompt_word_editor_title` «سؤال الكلمة في «اسأل»», 186 of 215 dp. It names both the question about a word and the section. The file's own «موجّه الترجمة» in the same toolbar is 109 dp.
- Both are whole on a 360 dp phone at scale 1 with 26 to 29 dp to spare. At 1.15 they would be cut there, as almost any two-part title would.
- I measured «… لميزة «اسأل»», which would match `ask_no_llm_*`'s «ميزة «اسأل»»: 204 and 201 dp. It also fits, but it spends most of the margin to add a head noun that the quotes and the page path (Settings › «اسأل» › …) already make unneeded. So it is not better on the brief's terms, and I am not proposing it.
- `ask_question_editor_new_title` «سؤال محفوظ جديد» is 156 dp, against 296 dp and 231 dp while typing. `ask_question_editor_edit_title` «تعديل السؤال المحفوظ» is 178 dp, against 232 dp beside Delete and 231 dp while typing. Both keep "saved" and are whole in every state, and the floating page's 16 sp bold header is narrower still.

**The prompt editor.**
- The reset dialog: «إعادة تعيين هذا الموجّه؟» uses the verb of the `llm_prompt_reset` button, in the question shape of «تجاهل التغييرات؟».
- «سيحلّ الموجّه المدمج محلّ تعديلاتك.» is active, with «المدمج» the file's built-in word and «تعديلاتك» from `llm_prompt_discard_message`. «يحلّ محلّ» avoids the classical uncertainty of «استبدل X بـY» over which side is given up, so it is the safer choice.
- `llm_prompt_kw_answer_language_desc` «لغة الإجابات: اسمها الإنجليزي واسمها بلغتها ورمزها»: «إجابة» is the file's Ask answer, and the three-item list joins each item with و.
- `llm_prompt_kw_context_translation_desc` «… ونص الشاشة المحيط بالجملة التي تبحث عنها»:
  - It follows the reviewed `llm_prompt_row_translation_subtitle` «الطلب الذي يُحيط بكل عبارة تبحث عنها.» ("each phrase you look up"), for the same prompt. The app's English uses "look up" for the sentence a lookup works on (`WordLookupsRenderer`: "every surface that shows a looked-up sentence").
  - Narrowing it to «… التي تبحث فيها عن كلمة» would drop the other cases the screen text goes with. Those are a card's sentence and, per `DragLookupController.CutSentence`, a Sentence page. So it stays as loose as the English, and the looseness is a source-side note.
- `llm_prompt_fatal_missing_word` «يجب أن يتضمن الموجّه {word} — فبدون ذلك، لن يُبلَّغ النموذج أبدًا بالكلمة التي سألت عنها.» is the siblings' frame, with the advisory's «لن يُبلَّغ النموذج ب…». `{word}` is literal.

**The Anki page and its errors.**
- `anki_page_description`:
  - It opens with «يُعد», which gives the paragraph an Arabic first strong character where «Anki …» would have turned it LTR.
  - «البطاقات التعليمية» is the standard Arabic for flashcards, for a reader who has never heard of Anki, and `settings_anki_setup_summary` uses it too.
  - «التكرار المتباعد» is the reviewed term from the retired `anki_not_installed_message`.
  - «تذكّر» for memorizing keeps «حفظ», the app's Save, out of a page about saving cards.
  - «إذ يعرض عليك كل بطاقة حين توشك على نسيانها، فتراجع المادة الصعبة كثيرًا والسهلة نادرًا» carries the whole "why it works".
- The rows read as a set: «تطبيق Anki» / «المجموعة» / «نوع البطاقة». The alert under «تطبيق Anki» says «اختر التطبيق الذي يحفظ فيه PlayTranslate البطاقات.».
- The buttons:
  - «تنزيل kuma3 Anki» (118 of 284 dp) uses the file's Download, «تنزيل».
  - «السماح بالوصول» (91 dp) uses Android's Allow, «السماح», the root of its «عدم السماح» (from memory, not checked on a device), as `camera_permission_grant` «السماح بالوصول إلى الكاميرا» does.
- `anki_permission_denied` «لم يُسمح بالوصول. يمكنك السماح به في أذونات تطبيق PlayTranslate.» is a full rewrite to the new English. «به» refers to «الوصول». «أذونات» is Android's Permissions word (from memory). It fits in 2 toast lines.
- "Your Anki app" is one phrase, «تطبيق Anki لديك», in all four keys. «لديك» for "your" is the file's own (`local_audio_load_subtitle` «… الأخرى لديك»).
  - In `anki_send_failed_message` «لم يقبل تطبيق Anki لديك البطاقة.» I weighed the momentary «لديك البطاقة» ("you have the card"). The verb's need for an object resolves it at once. «الخاص بك» would break the one-phrase rule, and the line has no width to spare (294.5 of 296 dp), so it stays.
  - «تأكد من أنه قيد التشغيل» is the "it" of the new English.
- In each changed key only the English's change moved:
  - `anki_no_deck_selected`, `anki_card_type_no_models` and `anki_models_unavailable` keep their reviewed frames.
  - `anki_card_too_large_prompt` / `_failed` swapped only the span. «إلى Anki» and «يقبلها Anki» (a masculine verb for the app) read right with the shorter name.
- The audio offer: «تسجيل صوت اللعبة؟» is the question form of `anki_game_audio_row_title`, and its buttons are «تسجيل الصوت» and «إلغاء». The message reuses the switch subtitle's «آخر بضع دقائق» and «الصوت الأصلي للجملة», and «يمكن لـ PlayTranslate» follows the file's glue before a Latin brand.
- «احفظ الكلمات والجمل كبطاقات تعليمية» is 178 of 216 dp, against 236 dp for the English. It is imperative like `settings_yomitan_empty_summary`.

**The audio recording alert.**
- The title «خطأ في تسجيل الصوت» is distinct from `audio_recording_row_failed` «فشل تسجيل الصوت», and «تسجيل الصوت» is the game-audio recording of `audio_recording_row_active`.
- The body keeps the English's order and plainness:
  - the fix first: «أغلق لعبتك تمامًا، ثم افتحها مجددًا»;
  - PlayTranslate's state as a state, not a step: «بينما يعمل PlayTranslate بالفعل»;
  - one `\n\n`, then one plain sentence of why. It uses no audio terms and adds nothing.

**Yomitan.**
- «القاموس المدمج» is `dictionary_title_builtin` byte for byte (86 of 182 dp).
- The subtitle «عند إيقافه، لا يُستخدم إلا للكلمات غير الموجودة في أي قاموس آخر» says what turning the switch off does, and fits 2 of 2 lines at 182 dp.
- `yomitan_single_dict_subtitle` and `anki_content_glossary_primary_desc` each lost exactly the clause («؛ والقاموس المدمج هو الحل البديل الأخير», «يأتي القاموس المدمج في آخر الترتيب.»). The rest is byte-identical to the reviewed text.

**Translation services, the voice page, one label.**
- «… مترجِمات الذكاء الاصطناعي عبر الإنترنت وخدمة DeepL …»: «خدمة» spares a «و» glued to a Latin word, and it is the file's «خدمة %1$s» frame.
- The Bilibili note adds «وقد تُرسَل إليها أيضًا الأسئلة التي تطرحها عنه.». «إليها» keeps the note's feminine Bilibili («تديرها … ولا تنشر»), «عنه» refers to «النص الملتقَط», and «طرح» is the file's verb for asking.
- `voice_service_no_voices_subtitle` reuses `voice_service_model_not_listed_title`'s «تُدرج», `voice_service_manual_voices_label`'s «معرّفات الأصوات» and `voice_service_no_model_list_type_model`'s «اكتب». It names «إعدادات الخدمة» in guillemets, byte for byte, as `voice_service_failure_rejected_asked` does.
- `cd_open_in_app` «فتح في التطبيق» is the common Arabic UI phrase, beside `cd_close` «إغلاق».

### Source-side notes

- `llm_prompt_kw_context_translation_desc` (English): "a looked-up sentence" reads as a sentence that was itself looked up. It also leaves out the card's sentence that its own comment names, which is why a translation can only be as loose as the English (see the prompt editor above). Something like "and the screen text around a sentence translated on its own: a looked-up word's, or a card's" would say when the screen text is there.
- The comment on `ask_question_editor_new_title` says a saved question is asked "about any sentence", while the comment on `ask_question_editor_question_hint` says the captured text "is not called a sentence here". The Arabic is unaffected, but the two comments pull a translator in opposite directions.

### Arabic appendix

**RTL, first strong character.** All 57 values open with an Arabic letter (computed with each `<xliff:g>` replaced by its example). The four `settings_ask_summary` items with a digit start with a weak character, and their first strong character is Arabic. Runs computed with `java.text.Bidi`, default direction:
- `RTL para: [R:لم يقبل تطبيق ] [L:Anki] [R: لديك البطاقة. تأكد من أنه قيد التشغيل، ثم حاول مرة أخرى.]`
- `RTL para: [R:… في أذونات تطبيق ] [L:PlayTranslate] [R:.]`. The final stop stays on the Arabic side.
- `RTL para: [R:… عبر الإنترنت وخدمة ] [L:DeepL] [R: آخر بضعة أسطر …]`
- `RTL para: [R:تنزيل ] [L:kuma3 Anki]`. The digit stays inside the Latin run.
- `RTL para: [R:حذف «] [L:Grammar breakdown] [R:»؟]`. A Latin user title stays one run inside the guillemets.
- `RTL para: [R:يجب أن يتضمن الموجّه {] [L:word] [R:} — …]`. The brace pair resolves R and mirrors, so it shows `{word}`, as in the siblings.
- «يمكن لـ PlayTranslate …», «اختر التطبيق الذي يحفظ فيه PlayTranslate البطاقات.» and «يُعد Anki …» each put one LTR run between Arabic text.

None of the values holds a bidi control, NBSP or zero-width character. The only tatweel is the «لـ» glue before PlayTranslate in `anki_audio_offer_message`, the file's convention (`anki_content_glossary_desc` «لـ Yomitan»).

**The translator's notes, tested.** «سؤال محفوظ» / «الأسئلة المحفوظة»: one term, in every key that has it. «تطبيق Anki لديك»: one phrase, with a file precedent. «البطاقات التعليمية»: right for the reader. «سؤال الكلمة» and «X في «اسأل»»: judged above. «مَن» with fatha: right. «تذكّر» and «يحلّ محلّ»: right. «وخدمة DeepL»: right. إزالة in the message and حذف in the title and button: the Yomitan alert's exact shape. The em dash: the siblings' shape. The zero form: the file's convention. The toast line at 294.5 of 296 dp: confirmed by measurement, and no change is proposed there.

**Still owed (device):** the earlier sections' device pass. New here: the two Ask editor titles beside Reset on a 360 dp phone, and the Anki toasts' two-line wrap.

### Verdict (round 1)

**PASS.** 0 🛑, 0 ❌, 1 ⚠️ (`llm_prompt_kw_word_desc`), 0 💬. All 57 values were read by screen against the code and their neighbours. They read as a native's, in the file's register and terms. Every cross-reference matches byte for byte, and every one-line widget fits at the default scale on a 360 dp phone. Not checked: rendering on a device (the widths come from the tool's font measurement), and Android's Arabic "Allow" and "Permissions" wording, which is from memory.

### Disposition (round 1, 2026-12-08)

Applied by the coordinator. The one finding applied byte-exact (⚠️ `llm_prompt_kw_word_desc` «الكلمة التي تسأل عنها…»). Afterwards the analyzer reads missing=0 orphan=0 for the locale, the mechanical check reports 0 problems on the 57 keys, no HARD row of the width check is over, and `:app:processDebugResources` passes. Nothing was looked at on a device.

### Round 2 (2026-12-08), final review after applying round 1

Mechanical layer: `mech.py values-ar` -> `values-ar: 0 problems, 1 notes`. The note is the em dash in `llm_prompt_fatal_missing_word`, copied from its reviewed siblings `llm_prompt_fatal_missing_text` / `_strings`; the em-dash rule binds the English file only. `widths.py values-ar` -> `HARD rows over budget: 0`. `git diff` of the locale file (read only) holds the 46 new values at their English positions, the 11 changed lines and the 8 orphans removed. The only `AnkiDroid` left in the file is the `example` attribute of `anki_download_button`'s span. A script read all 57 values (62 items, counting the plural's six), with each `<xliff:g>` replaced by its example. Every first strong character is Arabic, and no value holds a bidi control, NBSP or zero-width character. The one tatweel is the «لـ PlayTranslate» glue in `anki_audio_offer_message`, the file's convention before a Latin brand. **No 🛑 issues.**

Round-1 fix checked. `llm_prompt_kw_word_desc` now reads «الكلمة التي تسأل عنها، مع قراءتها وصيغها الواردة في الجملة», byte-identical to round 1's suggested value.
- «قراءتها» is still the pronunciation reading of `anki_content_reading` «قراءة الكلمة (كانا)», and «صيغها الواردة في الجملة» still means the inflected forms.
- The legend uses the present «تسأل» and the save check `llm_prompt_fatal_missing_word` the past «سألت»; each follows its English tense.
- `LlmPromptEditorActivity.populateLegend` adds plain TextViews with no maxLines, so the line wraps and the few dp the fix added cannot cut it.
- Its neighbours `llm_prompt_kw_answer_language_desc` and `_context_translation_desc` are unchanged.

#### Findings

None.

#### Checked

Read by screen, with the English comments, the code named below and each value's on-screen neighbours.

- **Ask answer picker.**
  - The title «اختيار مَن يجيب» is built like «اختيار خدمة ترجمة» and «اختيار نوع البطاقة». `cd_choose_ask_service` has the same text, and TalkBack reads it after «تمت الإجابة بواسطة Gemini».
  - In the message, the second sentence byte-matches `translation_picker_message`'s, the first uses `ask_status_asking`'s «طرح السؤال على», and «ما تختاره» fits a service and a model alike.
  - The headers write AI as «الذكاء الاصطناعي», the running-text form. «النماذج العاملة على الجهاز» is `llm_prompt_advisory_too_long`'s phrase. They measure 194 and 133 of 232 dp.
- **Saved questions.**
  - All 8 keys that name a saved question use «سؤال محفوظ» / «الأسئلة المحفوظة», with no second phrase anywhere.
  - Delete is «حذف» on the icon, the title and the button.
  - The alert has the exact shape of the Yomitan one (`yomitan_delete_title`, and `yomitan_delete_message`'s «يؤدي هذا إلى إزالة…»). «قسم «اسأل»» names the section as `cd_toggle_ask_visibility` does.
  - The question hint uses the capture word «النص الملتقَط» and the file's «المراد …» form.
  - The delete title is one RTL run with an Arabic title («حذف «تحليل نحوي»؟»). For a Latin title, see the source-side note.
- **Ask settings page.**
  - Exact reuses: «اسأل» = `section_ask`, «خيارات متقدمة» = `voice_service_advanced_header`, «موجّه النظام» = `llm_prompt_row_system_title`, and «شرح» is `cd_word_explain`'s verb.
  - The header «تعلّم اللغة» sits between «التكوين» and «الأدوات».
  - I re-read round 1's kept calls («X في «اسأل»», «سؤال الكلمة», «سؤال محفوظ») and found no reason round 1 did not weigh.
  - The prompt-editor titles measure 189 and 186 of 215 dp, whole on a 360 dp phone. The saved-question editor titles measure 156 and 178 dp, whole in every state.
- **`settings_ask_summary`**, read at each count:
  - 0: «0 سؤال محفوظ», the file's zero form.
  - 1: «سؤال محفوظ واحد».
  - 2: «سؤالان محفوظان», the nominative dual of a standalone line.
  - 3 and 10: «3 أسئلة محفوظة», a broken plural of a non-human noun with a feminine singular adjective.
  - 11 and 99: «11 سؤالًا محفوظًا», accusative tamyīz with the adjective agreeing and the tanwīn alif written.
  - 100 and 102: «100 سؤال محفوظ», CLDR `other`, genitive singular.

  The count includes the built-in questions (`RootSettingsViewModel.askDigest`), so 0 shows only after the user deletes them all. The widest form is 90 of 216 dp. The digit forms resolve as `[L2:12] [R1: سؤال محفوظ]`, so the number comes first in reading order.
- **Prompt editor.**
  - The reset title uses the button's verb, «إعادة تعيين».
  - «سيحلّ الموجّه المدمج محلّ تعديلاتك.» uses the file's built-in word «المدمج» and `llm_prompt_discard_message`'s «تعديلاتك».
  - The two legend lines follow their siblings' shapes.
  - The save check follows `_missing_text` / `_strings`, with `{word}` literal.
- **Anki page.**
  - The description opens with «يُعد», so the paragraph is RTL. «التكرار المتباعد» is the retired string's reviewed term.
  - «تطبيق Anki» is both the row title and the alert title (`AnkiAppPicker`). The line under it is «اختر التطبيق الذي يحفظ فيه PlayTranslate البطاقات.».
  - The download button with both real names from `AnkiApp.label`: «تنزيل AnkiDroid» and «تنزيل kuma3 Anki». The digit stays inside the Latin run.
  - Android's wording, checked against the SDK's framework strings (`platforms/android-34/data/res/values-ar`): `allow` is «السماح», and the permission-group descriptions call an app's permissions «أذونات التطبيق». So «السماح بالوصول» and «أذونات تطبيق PlayTranslate» are Android's own words. The runtime prompt itself lives in PermissionController, which the SDK does not include, so its exact buttons were not seen.
  - «تطبيق Anki لديك» appears in all four keys.
  - Compared with the precedent file's part C, each reworded key changed only where English did. «Anki» after «إلى» and «يقبلها» needs no new grammar.
  - The toasts take 1 or 2 of their 2 lines.
  - The audio offer: its title is the switch title as a question; its message reuses the switch subtitle's «آخر بضع دقائق» and «الصوت الأصلي للجملة»; its buttons are «تسجيل الصوت» and «إلغاء».
  - The setup summary measures 178 of 216 dp.
- **Audio recording alert.**
  - The short title is distinct from `audio_recording_row_failed`.
  - The body puts the fix first and gives PlayTranslate's state as a state, not a step («بينما يعمل PlayTranslate بالفعل»). Then one `\n\n` and one plain sentence of why, with no audio terms.
- **Yomitan, Translation services, voice page, one label.**
  - «القاموس المدمج» = `dictionary_title_builtin`. Its subtitle fills 2 of 2 lines.
  - The two keys that lost a clause lost exactly that clause and nothing else.
  - «وخدمة DeepL» reads right. In the Bilibili note's added sentence, «إليها» refers to Bilibili and «عنه» to «النص الملتقَط».
  - «إعدادات الخدمة» is quoted byte for byte.
  - `cd_open_in_app` is «فتح في التطبيق».

#### Source-side notes

- **A Latin saved-question title that ends in punctuation shows that punctuation on the wrong side of the delete alert's title.** Found in the code and by computation, not seen on a device.
  - `AskPresetEditorView.kt:137` passes `preset.title` raw into `ask_question_delete_title`.
  - `java.text.Bidi` on «حذف «What does it mean?»؟» gives `RTL para: [R1:حذف «] [L2:What does it mean] [R1:?»؟]`. The "?" is laid out with the Arabic, to the left of the Latin words, so it reads "?What does it mean".
  - A title ending in a bracket is safe (`[L2:Explain (short)]`: the bracket pair stays in the Latin run), and an Arabic title is one RTL run.
  - No translation can fix it. `BidiFormatter.getInstance().unicodeWrap(preset.title)` would.
  - The existing `yomitan_delete_title` has the same problem.
- Round 1's two notes still stand: the English "a looked-up sentence" in `llm_prompt_kw_context_translation_desc`, and the two comments that pull apart on "any sentence" versus "not called a sentence".

#### Verdict

**PASS.** 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. Round 1's fix landed byte-exact and broke nothing near it. I read all 57 values by screen, and I would ship them as they are. Not checked: rendering on a device (the widths come from the tool's font measurement), and the exact Arabic buttons of Android's runtime permission prompt.

## Delta review 2026-12-15 (the Anki editor's Sentence header, the Yomitan page's Hanzi headers: 2 new keys, 1 existing key on a new screen)

Mechanical layer: `scripts/l10n_diff.py`, run from a scratch script that builds the `values-ar` path, reports `missing=0 orphan=0 modified=0` ("in sync"), and the file parses as XML. `anki_group_sentence`, `yomitan_category_hanzi_frequency` and `word_detail_group_hanzi` are each present exactly once, between the same neighbours as in English (`anki_group_notes` / `anki_notes_hint`, `yomitan_category_kanji_frequency` / `yomitan_category_pitch_accent`, `word_detail_group_kanji` / `word_detail_mt_banner`). `git diff` of the locale file (read only) holds the two new lines and one blank separator line, nothing else; `word_detail_group_hanzi` is unchanged. None of the three values holds a placeholder, markup, quote, apostrophe, dash, line break, leading or trailing space, bidi control, NBSP, zero-width character or tatweel. **No 🛑 issues.**

### Findings

None.

### Clean areas (checked, no findings)

**`anki_group_sentence` «الجملة»** (`WordAnkiReviewBinder.kt:723`, built by `ankiGroupHeader`).
- The Word tab reads «التعريفات» / «الملاحظات» / «الجملة» / «المزيد من الأمثلة» / «لقطة الشاشة». Every group header in the editor takes the article (also «النص الأصلي», «الترجمة»), so «الجملة» matches them.
- The comment asks for the word of `anki_mode_sentence` «جملة». It is the same word. Only the article differs, and that follows the file's split between bare chip labels («جملة» / «كلمة», which are also the Sentence page's title) and headers with the article. A user who sees the header «الجملة» on the Word side and the chip «جملة» beside «كلمة» reads them as one thing.
- «الجملة» is also the file's sentence word in the Anki content sources (`anki_content_sentence` «الجملة المصدر», `anki_added_sentence_success` «بطاقة الجملة»). Above «المزيد من الأمثلة» it reads as the sentence the word came with. English also leaves that to the order of the headers.
- The header style's textAllCaps does nothing to Arabic script.

**`yomitan_category_hanzi_frequency` «تكرار الهانزي»** (`YomitanSettingsActivity.kt`, `yomitanCategoryTitle`).
- It is its twin `yomitan_category_kanji_frequency` «تكرار الكانجي» with only the character word swapped: the same «تكرار» as `yomitan_category_frequency` «التكرار», and the same construct with the article on the second noun.
- It uses `word_detail_group_hanzi`'s word, as the comment asks. «هانزي» takes the article inside the construct exactly as «كانجي» does in «تكرار الكانجي».
- «تكرار الهانزي» (how common each character is) and «التكرار» (word frequency) stay apart in the one list, as «تكرار الكانجي» and «التكرار» already do.

**`word_detail_group_hanzi` «هانزي», on the word page and on the Yomitan page.**
- Word page (`WordDetailBinder.kt:1421`): unchanged, and it parallels `word_detail_group_kanji` «كانجي».
- Yomitan page with a Chinese source: the headers read «المفردات» / «هانزي» / «التكرار» / «تكرار الهانزي» / «النبرة الصوتية» / «النطق». Under any other source they read «المفردات» / «كانجي» / «التكرار» / «تكرار الكانجي» / «النبرة الصوتية» / «النطق». «هانزي» stands where the reviewed `yomitan_category_kanji` «كانجي» stands, in the same bare form, so the second and fourth headers keep one shape under both sources.
- The bare form among headers that take the article («المفردات», «التكرار») is older than this delta: «كانجي» already does it in this slot. Adding the article to «هانزي» alone would break its pairing with «كانجي» on both screens, so I am not proposing it.
- Writing an East Asian term of art in Arabic script is the file's precedent (كانجي، كانا، فوريغانا، بينيين). «هانزي» is a common Arabic spelling of hanzi (from knowledge, not checked against a source). The section can hold a kanji dictionary imported beside a hanzi one (the function's comment). The header names the slot after the source language, as English does, and the Arabic does the same.

### Source-side notes

- `anki_mode_sentence`'s English comment says only "Mode chip on the Anki-card review sheet", but the key is also the Sentence page's title (`WorkspaceSentencePage.kt:69`), and `anki_group_sentence` now ties a header to it. A translator who reads only that comment could pick a form that works only on a chip. Arabic is unaffected: «جملة» reads as a title too.

### Arabic appendix

**RTL.** Each of the three values is one Arabic run: the first strong character is Arabic (AL), and there is no Latin, digit or punctuation, so each header lays out right to left with nothing to reorder. «تكرار الهانزي» has the same 13 characters as its twin «تكرار الكانجي», and «الجملة» is shorter than its neighbour «لقطة الشاشة», so neither header is wider than one already on its screen.

**Not checked:** rendering on a device.

### Verdict

**PASS.** 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. `anki_group_sentence`: pass. `yomitan_category_hanzi_frequency`: pass. `word_detail_group_hanzi`: pass on the word page and on the Yomitan page.

### Round 2 (2026-12-15), final review after applying round 1

Mechanical layer: a scratch script that takes the folder name `values-ar` parsed the file and the English source. It found 1362 translatable English entries and 1362 locale entries, with none missing, no extras, no `translatable="false"` orphans and no duplicate names. `anki_group_sentence` sits between `anki_group_notes` and `anki_notes_hint`, and `yomitan_category_hanzi_frequency` between `yomitan_category_kanji_frequency` and `yomitan_category_pitch_accent`, as in English. `git diff` of the locale file (read only) holds the two new lines and one blank line, and `word_detail_group_hanzi` is unchanged. A per-character dump of the three values shows Arabic letters and one ASCII space (in «تكرار الهانزي»), nothing else. ي is U+064A, ك is U+0643 and ه is U+0647, so there is no Persian or Urdu look-alike. No value has a placeholder, markup, quote, bidi control, NBSP or zero-width character. **No 🛑 issues.**

#### Findings

None.

#### Checked

- **`anki_group_sentence` «الجملة»** (`WordAnkiReviewBinder.kt:723`, `ankiGroupHeader`). The Word tab reads «التعريفات» / «الملاحظات» / «الجملة» / «المزيد من الأمثلة» / «لقطة الشاشة», and all of them take the article. The comment asks for the same word as `anki_mode_sentence` «جملة», and it is the same word. Chips and titles are bare («جملة» / «كلمة»), and headers take the article. textAllCaps does nothing to Arabic.
- **`yomitan_category_hanzi_frequency` «تكرار الهانزي»** (`YomitanSettingsActivity.kt:67`). It is «تكرار الكانجي» with only the character word swapped. It uses the file's one frequency word (`yomitan_category_frequency` «التكرار», the Anki «التكرار» keys) and `word_detail_group_hanzi`'s «هانزي» with the article inside the construct, as the comment asks.
- **`word_detail_group_hanzi` «هانزي»**, on both screens. On the word page (`WordDetailBinder.kt:1421`) it is the sibling of «كانجي». With a Chinese source the Yomitan page reads «المفردات» / «هانزي» / «التكرار» / «تكرار الهانزي» / «النبرة الصوتية» / «النطق», with the same shape as the kanji set. The bare loanword among headers with the article comes from the already-reviewed «كانجي». The Arabic-script spelling follows the file's كانجي / كانا / بينيين / فوريغانا. The locale has no second word for hanzi.
- **The two extended English comments.** `anki_mode_sentence` now names the Sentence page title and `anki_group_sentence`. «جملة» works as a chip and as a title (it is the Word page's «كلمة» counterpart in `WorkspaceAnkiPages.kt:374`), and it is the word of «الجملة». `yomitan_category_kanji_frequency` now names its Chinese twin, and the two values are parallel character for character.
- **Round 1.** I agree with all of it. Its one source-side note, that `anki_mode_sentence`'s comment named only the chip, is now settled by the extended comment. I spot-checked what it cites («الجملة المصدر», «بطاقة الجملة», «النص الأصلي», «الترجمة») and every citation matches. The one thing I add is the codepoint check. I have no point of difference. «هانزي» being the usual Arabic spelling is still from knowledge only, not checked against a source, as round 1 said.
- **Not checked:** rendering on a device.

**PASS.** 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬.

# Korean (values-ko) localization review

## Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| label_region_drag_hint | ❌ | 위쪽 또는 아래쪽 가장자리를 드래그하거나 가운데를 드래그하여 상자 전체를 이동하세요 | 위쪽 또는 아래쪽 가장자리를 드래그하세요. 상자 전체를 이동하려면 가운데를 드래그하세요 | The purpose clause 「~하여 상자 전체를 이동하세요」 scopes over the whole 「~하거나」 disjunction — the dominant parse is "drag the edges OR the middle to move the whole box," merging the three drag targets. EN scopes "move the whole box" to the middle only. This is the exact cross-language merge failure. |
| settings_header_ocr | ⚠ | 이미지를 텍스트로(OCR) | 텍스트 인식(OCR) | Clause-fragment calque of "Image-to-text" — not a natural Korean section header. The app itself already uses the standard term in status_ocr (텍스트 인식 중…); 문자 인식(OCR) also fine. |
| status_idle | ⚠ | 번역을 눌러 | "번역" 버튼을 눌러 | Unmarked button name garden-paths as the common noun ("press translation"). |
| status_hold_hint | ⚠ | 영역 또는 자동을 길게 누르세요 | "영역" 또는 "자동" 버튼을 길게 누르세요 | 자동을 길게 누르세요 reads as "long-press automatically/automatic"; button names need marking. |
| backend_cooldown_status_fmt + backend_cooldown_retry_at/_on | ⚠ | %1$s · 재시도 3:42 PM (composed) | status_fmt → `%1$s · %3$s에 %2$s`, keep 재시도 for both connectors | Current composition yields a dangling label ("재시도 3:42 PM"). Reordering the placeholders gives natural "사용 불가 · 오후 3:42에 재시도"; 에 covers both time and date, so at/on collapsing to one word is fine. |
| a11y_out_of_5_stars | ⚠ | 별 5개 중 | (별 5개 만점) | Code appends this after the number: "품질 4 별 5개 중" is garbled for TalkBack. An appended parenthetical "품질 4 (별 5개 만점)" reads naturally in the fixed slot. |
| translate_button_prefix_translate / translate_button_prefix_reload | ⚠ | 번역 / 새로 고침 | 번역: / 새로고침: | Code composes prefix + space + region label → "번역 전체 화면" reads as two stacked nouns ("translation full screen"). A trailing colon ("번역: 전체 화면") fixes the parse within the composition constraint. Also Android/Chrome UI convention is 새로고침 (no space). |
| qwen_mnn_disable_title, qwen35_2b_mnn_disable_title, gemma_e2b_mnn_disable_title, hymt_disable_title | ⚠ | …사용 중지하시겠습니까? | …사용을 중지하시겠습니까? | Object particle missing in a full -하시겠습니까 sentence ("Qwen (MNN) 사용 중지하시겠습니까?"). Putting 을 on 사용 avoids attaching a particle after the parenthetical. Same fix for all four keys. |
| bergamot_warmup_downloading_multi | ⚠ | 오프라인 모델 다운로드 중 2 중 1… | 오프라인 모델 다운로드 중(2개 중 1번째)… | "다운로드 중 %2$d 중 %1$d" stutters 중 twice in a row and is hard to parse. |
| anki_sort_field_empty | ⚠ | 중복 거부 오류가 발생합니다 | 중복으로 거부되는 오류가 발생합니다 | "중복 거부 오류" is an opaque noun-pile calque of "duplicate-rejection errors"; unpacking it ("rejected as a duplicate") restores the meaning. |
| overlay_icon_a11y_required_message | ⚠ | 플로팅 아이콘이 게임 화면 위에 그리려면 | 플로팅 아이콘을 게임 화면 위에 표시하려면 | 그리다 is transitive; "아이콘이 …위에 그리려면" has the icon drawing an unstated object. |
| enhanced_auto_translate_subtitle_off | ⚠ | 접근성 접근 권한이 필요합니다 | 접근성 권한이 필요합니다 | "접근성 접근" stutters; every other string says 접근성 권한. |
| accessibility_dialog_message, overlay_icon_a11y_required_message | ⚠ | 설정 → 접근성 → 설치된 앱 | 설정 → 접근성 → 다운로드된 앱 | KO faithfully follows EN's "Installed apps", but stock Android Korean labels that accessibility section 다운로드된 앱 — users navigating by the printed path won't find 설치된 앱. (EN has the same known drift.) |
| word_detail_common | ⚠ | 상용 | 자주 쓰임 | As a standalone badge, 상용 is a 商用/常用 homograph and in software context most readily reads "commercial." |
| anki_content_frequency / anki_content_frequency_desc | ⚠ | 빈도 별 / 등급을 별로 표시 | 빈도 별점 / 등급을 별점으로 표시 | "빈도 별" collides with the suffix -별 ("by frequency"); "별로 표시" momentarily reads as colloquial 별로 ("not great"). 별점 dodges both. |
| llm_backend_invalid_key_alert_message_fmt | ⚠ | %1$s에서 입력한 키를 거부했습니다 | 입력하신 키를 %1$s에서 거부했습니다 | First parse is "[the key entered at OpenAI]" — the relative-clause attachment is ambiguous; fronting the object resolves it. |
| settings_overlay_mode_subtitle | ⚠ | 자동 모드 또는 길게 눌러 미리 보기 중에 표시할 오버레이. | 자동 모드나 길게 누르는 동안 표시할 오버레이입니다. | "길게 눌러 미리 보기 중에" forces a verb phrase into a noun slot; hard to parse. |
| onboarding_welcome_tagline | ⚠ | 동반 앱입니다 | 컴패니언 앱입니다 | 동반 앱 is not an established Korean term (동반 evokes 동반자); first-screen copy should read native. |
| deepl_settings_about | 💬 | DeepL은(는) | DeepL은 | DeepL is fixed text in this string, not a runtime variable — the combined form is unnecessary (딥엘 → 은). Convention elsewhere attaches plain particles to fixed Latin names. |
| pack_upgrade_mandatory_message | 💬 | 지금 업데이트하거나 삭제하여 다른 언어를 선택하세요 | 지금 업데이트하거나, 해당 언어 팩을 삭제하고 다른 언어를 선택하세요 | Dropped object for "delete it" is recoverable but the 삭제하여…선택하세요 chaining slightly blurs what gets deleted. |
| crash_dialog_discard | 💬 | 삭제 | 보고서 삭제 | Identical to the generic destructive Delete label (pack_upgrade_button_delete, settings_ocr_delete_confirm). It does delete the report, so it's defensible, but scoping it removes any "deletes my data?" alarm. btn_clear (지우기) is correctly distinct — no issue there. |
| update_dialog_message | 💬 | GitHub에서 사용할 수 있습니다 | GitHub에서 받을 수 있습니다 | "Can be used on GitHub" calque; the action is downloading a release. |
| quick_tile_add_row_subtitle | 💬 | 상태 표시줄에서 PlayTranslate 전환 | 상태 표시줄에서 PlayTranslate 켜기/끄기 | Bare 전환 ("switch") leaves "switch to what?" open. |
| dialog_hotkey_setup_countdown | 💬 | 유지 1.4 (composed) | 계속 누르세요… %1$s | "유지 1.4" reads like a spec label, not a countdown instruction. |
| menu_translations | 💬 | 번역 | 번역 기록 | This menu item opens translation history; bare 번역 collides with the Translate action one menu over. |
| cd_read_original_aloud, tts_no_engine_dialog_message | 💬 | 소리내어 | 소리 내어 | Standard orthography spaces 소리 내다. |
| lang_setup_requires_64bit_msg | 💬 | 필요하지만, 이 기기는 그렇지 않습니다 | 필요하지만, 이 기기는 64비트가 아닙니다 | "그렇지 않습니다" has a fuzzy antecedent ("needs" vs "is 64-bit"). |
| hymt_legal_message | 💬 | (2) 귀하는 …사용하지 않습니다 | (2) 귀하는 …사용하지 않을 것입니다 | Clause (2) is a forward-looking undertaking ("will not use"); present tense reads as a statement of current practice. Everything else in the legal text checks out — see verdicts. |

Clean areas not padded above: plurals (all three use natural counters 개/자), the onboarding body copy, all Anki review-sheet and content-source strings (Examples correctly left unlocalized), the metered-network dialogs, the low-memory gate, and the ML Kit fallback banners are natural, consistent 합니다체.

## Particle coverage appendix

**PlayTranslate (fixed; direct plain particles; reading 플레이트랜슬레이트, vowel-final → 는/가/를/로):**
accessibility_service_description 는 ✓ · accessibility_dialog_message 는, 는 ✓ · status_accessibility_needed 를 ✓ · notif_text 로 ✓ · onboarding_welcome_title 에 ✓ · onboarding_notif_body 가 ✓ · onboarding_a11y_hint 를 ✓ · onboarding_a11y_body 는 ✓ · restricted_settings_message 의 ✓ · settings_capture_display_footer 를 ✓ · mp_overlay_permission_message 에 ✓ · a11y_required_displays_message 가 ✓ · a11y_required_hotkey_message 가 ✓ · a11y_required_enhanced_message 는 ✓ · anki_not_installed_message 는 ✓ · anki_permission_rationale_message 에 ✓ · anki_content_words_table_desc 가 ✓ · crash_dialog_title 가 ✓ · crash_dialog_message 가 ✓ · overlay_turn_off_title (%1$s)를 ✓ · overlay_hide_controls_message (%1$s)를 ✓ · anki_settings_grant_access_subtitle (%1$s)에 ✓

**Other fixed brands, direct particles:**
anki_section_description AnkiDroid로 ✓ (안키드로이드, vowel-final) · anki_send_failed_message AnkiDroid가 ×2 ✓ · anki_no_deck_selected AnkiDroid에서 ✓ · anki_models_unavailable AnkiDroid에 ✓ · anki_not_installed_message AnkiDroid에 ✓ · anki_added_no_audio / anki_added_success / anki_adding_in_progress Anki에 ✓ · anki_sort_field_empty Anki는 ✓ (안키, vowel-final) · hymt_legal_message Tencent의 / Agreement에 / §5(b)에 ✓ · anki_content_flag_vocabulary_desc Migaku의 ✓ · anki_content_flag_targeted_sentence_desc JPMN의 ✓ · legacy_engines_removed_message (…TranslateGemma)가 — attaches to host noun 번역기 ✓ · deepl_settings_about DeepL은(는) → see finding row (works, but combined form on a fixed brand)

**Variable placeholders, combined forms:**
update_dialog_message %1$s을(를) ✓ · target_pack_migration_message %2$s(으)로 ✓ · settings_ocr_delete_title %1$s을(를) ✓ · settings_ocr_delete_shared_msg %1$s은(는) ✓ · tts_language_unsupported_with_engine_message %2$s을(를) ✓ (and (%1$s)은 cleverly restructured so 은 attaches to 엔진) · tts_language_unsupported_unknown_engine_message %1$s을(를) ✓

**Variable placeholders followed by invariant particles/counters (no batchim sensitivity):**
status_no_text "%2$s"에서 ✓ · word_detail_not_found "%1$s"에 ✓ · llm_backend_invalid_key_alert_message_fmt %1$s에서, %2$s에서 ✓ (phrasing flagged separately) · llm_low_memory_message %2$s의, %3$s만 ✓ · word_anki_in_decks %1$d개 ✓ · word_detail_senses_count %d개 ✓ · word_detail_chars_count %d자 ✓ · lang_search_match_count %d개 ✓ · settings_capture_displays_count %1$d개 ✓ · tr_service_status_quota_fmt %2$s자 ✓ · all *_status_downloading "%2$s 중 %1$s" (noun 중) ✓

**Missing-particle sites:** qwen_mnn_disable_title, qwen35_2b_mnn_disable_title, gemma_e2b_mnn_disable_title, hymt_disable_title → see findings row (사용을 중지).

## Verdicts

- **Register consistency:** clean — 합니다체 throughout, noun-form buttons, zero 해요체/반말, 당신 absent (귀하 only in legal, correctly), 내 언어 confirmed.
- **Terminology consistency:** good — 설정/번역/다운로드/삭제/접근성/덱/카드 유형/언어 팩/단축키/텍스트 음성 변환/화면 캡처/종량제 네트워크 all uniform; one stutter (접근성 접근 권한) and one fragment-vs-standard-term gap (settings_header_ocr).
- **Android-settings wording:** "다른 앱 위에 표시" and "빠른 설정 타일" match stock Android Korean exactly; accessibility nav path says 설치된 앱 where stock says 다운로드된 앱 (inherited EN drift — flagged).
- **Particles:** very strong — every PlayTranslate direct particle is correct for the vowel-final reading; combined forms used consistently on variables; only the four disable-dialog titles drop a particle, and DeepL gets an unneeded combined form.
- **Plurals/counters:** clean — `other` only, natural counters (개/자) everywhere.
- **Truncation risk:** none — bottom bar 자동/일시정지/설정/영역 and the two-line 캡처\n영역 are all comfortably short.
- **Legal text:** faithful and conservative — §5(b) kept, EU/UK/South Korea enumeration kept, negation in clause (1) correctly scopes both 거주 and 위치, in-text 동의 matches the 동의 — Hunyuan 사용 button's leading word; only a tense nuance in clause (2) (💬).
- **Overall:** fix-then-ship — one real scoping error (label_region_drag_hint) and a cluster of composed-string and calque awkwardnesses; no build-breaking issues found.

---

# Delta review — 2026-06-23 sync (+29 keys)
Scope: Anki pitch/frequency content options, OpenAI custom base URL, Yomitan multi-file import + auto-update, Anki audio picker. Mechanical layer re-verified programmatically (analyzer 0/0; placeholder parity; plural CLDR set — both `<plurals>` collapsed to Korean's single `other`; processDebugResources BUILD SUCCESSFUL) — no 🛑.

## Findings (delta)
| name | severity | current | suggested | note |
|---|---|---|---|---|
| audio_error_loading | 💬 | 불러올 수 없습니다 | 불러올 수 없음 | Terse status cell, parallel to its own siblings audio_no_results (결과 없음) and audio_loading (불러오는 중…) and to the dictionary-status cell family, where dictionary_status_error uses the noun-form 검색할 수 없음 for the exact same "couldn't X" slot. EN is the equally-terse "Couldn't load". The full 합니다체 sentence is heavier than the cell register; noun-form 없음 matches better. (Defensible as-is — word_detail_more_examples_error is also a full sentence — hence nit only.) |

## Clean areas (delta)
**Particle / counter handling at every placeholder — the Korean-critical axis — is clean, and notably it never attaches a bare particle to a raw runtime variable:**
- `yomitan_importing_progress` — `%2$d개 중 %1$d개 가져오는 중…`: the 개 counter sits between the number and any grammar, so no batchim-sensitive particle ever lands on `%1$d`/`%2$d`. The two `<xliff:g>` spans were reordered (total-first, 개 중, current) — placeholders are positional so this is legitimate, and it matches the established `…%2$s 중 %1$s` download-progress idiom (qwen/hymt/install rows) exactly.
- `yomitan_import_summary_count` (other) — `사전 %2$d개 중 %1$d개를 가져왔습니다.`: the object particle 를 attaches to the counter 개, never to the variable; reads as a natural full 합니다체 sentence. The single `other` form is correct for Korean and the counter makes it read naturally at any count. Mirrors the file's own counter idiom and the committed `bergamot_warmup_downloading_multi` fix (…%2$d개 중 %1$d번째).
- `yomitan_import_summary_more` (other) — `+%1$d개 더`: 개 counter again; clean.
- The four `%1$s` file-name summary lines (`_duplicates` 이미 가져옴:, `_invalid` 읽을 수 없음:, `_no_space` 저장공간 부족:, `_failed` 실패:) all use the `라벨: %1$s` colon-list form, leaving the comma-joined names sentence-final with no particle on the variable — the safe pattern, and consistent label phrasing across the four.
- `llm_backend_base_url_invalid` — `https://를 사용하세요. http://는 …`: particles attach to fixed literal tokens (not variables); by pronunciation HTTPS → …에스 (vowel) → 를 ✓, HTTP → …피 (vowel) → 는 ✓. The EN em-dash was rendered as a sentence break (…사용하세요. http://는…), which reads more naturally in Korean than a dash; the conditional "…에만 허용됩니다" preserves the "only allowed for" force.

**Terminology — reused, not reinvented:** 고저 악센트 (pitch accent) matches `yomitan_category_pitch_accent` and `yomitan_page_description`; 빈도 (frequency), 사전 (dictionary), 가져오기/가져오는 중/가져왔습니다 (import), 다운로드, 저장공간 (no internal space — matches offline_backend_disk_label and the qwen status rows), 자동 업데이트, 텍스트 음성 변환 (TTS — matches audio_source_tts_name itself and anki audio descs), 오디오 (audio) all uniform with the file. 고급 (Advanced header) and 사용자 지정 URL (Custom URL) are the standard Android/MS Korean renderings; 사용자 지정 is the conventional "Custom" and reads fine next to the neighbouring 직접 입력… custom-model affordance. Brand/field names left as-is: Lapis/JPMN, the quoted Anki field names ("PitchPosition", "PAOverride", "Frequency", "FrequenciesStylized", "FreqSort", "FrequencySort"), and Wikimedia Commons all untranslated.

**The `Example:` / quoted-field-name / glyph rule is honored:** `anki_content_pitch_position_desc` keeps `예: 0,2`; `anki_content_frequency_values_desc` keeps the raw `★` glyph (matching EN's `★`, not spelled out as 별/별점) — correct, since here ★ is output shape, whereas the sibling `anki_content_frequency_desc` legitimately uses 별점 because EN there said "★ rating" as prose. No field name or sample was localized.

**Register — consistent with the file's own mixed-but-bounded convention for this family:** the four `anki_content_*_desc` bodies use full 합니다체 (…사용합니다, …표시합니다) and polite imperative (…사용하세요), which is exactly the established split in the existing `anki_content_*_desc` block (definition_desc/picture_desc/word_audio_desc are 합니다체 sentences; flag_*_desc are …사용하세요). Labels are noun phrases (고저 악센트 위치, 빈도 목록, 빈도 목록(JPMN 스타일), 빈도 정렬 번호, 고급, 자동 업데이트, 오디오) or polite imperative-free short forms — all on-register. `yomitan_auto_update_subtitle` (…다운로드하고 설치합니다) and `yomitan_import_summary_title`/`_title_none` (가져오기 완료 / 가져오지 못함) match neighbouring 합니다체 bodies and noun-form titles. No 해요체/반말, no 당신/내 언어 contexts in this batch.

**Truncation:** the short labels (고급, 오디오, 결과 없음, 자동 업데이트, 텍스트 음성 변환) are all comfortably short for their header/cell slots; none risk clipping. 사용자 지정 URL is a normal row label width.

**Plurals:** both `<plurals>` correctly collapse to the single Korean `other`; each reads naturally because a counter (개) carries the quantity, so there is no English "1 dictionary / N dictionaries" singular/plural artifact bleeding through.

**Net:** ship-ready. Zero ❌/⚠️ in the 29 keys; one 💬 cell-register nit (audio_error_loading). The particle-sensitive sites — the whole reason Korean is high-risk — are handled correctly via counters and colon-lists, never a bare particle on a variable.

---

# Delta review — 2026-07-14 sync (174 keys)

Scope: the 170 newly translated + 4 changed-English keys (History screen, Advanced
LLM prompt editor, in-app updater, game-audio trim, single-app capture, OCR picker,
the 38 `misc_*` dictionary tags). Independent reviewer; the rest of the file is in
scope only where a delta string **drifts from a committed one**.

**Mechanical layer verified programmatically over all 174 keys:** every `name=`
present in both files; `%n$s`/`%d` placeholder sets identical; all `<xliff:g>` spans
byte-identical to EN (`id`, `example`, inner text); `\n` preserved
(`floating_menu_capture_screen`); no raw `'`; `<plurals>` collapses to Korean's single
`other` (**`settings_yomitan_count_summary` has `other` only — no invented `one`**);
the bare Latin keyword tokens `{text}` `{source}` `{source_code}` `{target}`
`{target_code}` `{context}` `{N}` `{strings}` survive verbatim in running prose; all 38
`misc_*` labels are mutually distinct (required — `MiscLabels.renderMisc` calls
`.distinct()` on the *localized* strings, so two codes sharing one label would silently
drop a tag). The only diff-flag, `update_dialog_download`, is EN's `&amp;` rendered as
Korean 및 — correct, not an escape bug. **No 🛑 build-breaking issues.**

## Findings (delta)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| floating_menu_capture_screen | ❌ | 캡처\n화면 | 화면\n캡처 | **Noun order inverted.** Korean noun compounds are head-final, so 캡처 화면 = "the captured screen / the capture screen" (a screenshot, or the capture UI) — not the button's action. Per the EN comment this button performs "a single capture-and-translate of the whole screen": verb + object, which in Korean is 화면 캡처. That is also the file's own canonical term, 8× committed (`status_capturing` 화면 캡처 중…, `notif_channel_name` 화면 캡처, `error_screen_capture_denied`, `error_live_mode_unsupported_backend`, `region_overlay_drag_instruction`, `capture_lifecycle_on_title` 화면 캡처 허용됨, `capture_lifecycle_off_title`, and this very delta's `error_capture_blocked_secure` …화면 캡처를 차단합니다). The delta string inverts the app's own term. Same 2+2 two-line shape → no truncation change. |
| misc_onomatopoeia | ⚠️ | 의성·의태어 | 상징어 | **Collides with the tag separator.** `MiscLabels.renderMiscText` joins the misc tags with `" · "` (5 live sites: `WordDetailBottomSheet` ×2, `WordAnkiReviewSheet` ×2, `WordDefinitionsView`). This is the only one of the 38 labels containing a middle dot, so a word tagged onomatopoeia + slang renders **의성·의태어 · 속어** — a phantom third tag. 상징어 is the standard Korean umbrella term covering both 의성어 and 의태어, one word, no separator, and matches the Sino-Korean register of the rest of the set. Conservative alternative if both senses must stay explicit: 의성/의태어. |
| misc_familiar | ⚠️ | 친밀체 | 친밀 표현 | Coinage, and the only label in the set taking **-체** — a suffix that in Korean names the six *speech levels* (합니다체/해요체/해라체…), so it reads as a grammatical claim rather than a register label. Its own cluster siblings deliberately drop it (`misc_colloquial` 구어, `misc_literary` 문어 — not 구어체/문어체). 친밀 표현 parallels `misc_idiomatic` 관용 표현 and `misc_sensitive` 민감한 표현, already in this set. Cluster stays fully distinct: 구어 · 비격식 · 친밀 표현 · 속어. |
| error_capture_blocked_secure | ⚠️ | …— 이 앱은 화면 캡처를 차단합니다. | …— 캡처 중인 앱이 화면 캡처를 차단합니다. | "이 앱" is ambiguous *in Korean specifically*: the message renders inside **PlayTranslate's own** in-app panel, so "this app" most readily attaches to the app the user is looking at — i.e. ours, which is the app doing the capturing, not blocking it. Its own delta sibling `error_single_app_not_fullscreen` already says 캡처 중인 앱 for exactly this referent; reusing it costs nothing and removes the misparse. (EN is equally loose, but Korean pays for it more here.) |
| llm_prompt_discard_title + llm_prompt_discard_confirm | 💬 | 변경사항을 버리시겠습니까? / 버리기 | 저장하지 않고 나가시겠습니까? / 저장 안 함 | 버리다 for "discard" does appear in Korean UI (draft-discard dialogs), so this is defensible. But the EN comment says the dialog fires "when **leaving** the prompt editor with unsaved edits", and the idiomatic Korean for that dialog is 저장하지 않고 나가시겠습니까? / [저장 안 함]. Note the obvious alternative 취소 is unavailable (it is the Cancel button beside it) and 삭제 is the app's Delete — 저장 안 함 is the one clean non-colliding choice. |
| misc_endearing | 💬 | 애칭 | 애정 표현 | 애칭 means specifically *pet name / nickname*; the tag marks affectionate **usage**, which is broader than names. Short and covers the common case, so low priority. |
| update_progress_verifying + update_error_verification | 💬 | 확인 중… / 확인할 수 없습니다 | 검증 중… / 검증할 수 없습니다 | What is being verified is a checksum + signing certificate; Korean's precise verb is 검증. 확인 is also the file's verb for "check usage" (`tr_service_status_check_failed` 사용량을 확인할 수 없음), so the two senses currently share one word. Internally consistent as-is → optional. |
| cd_change_source_language + cd_change_target_language | 💬 | 원본 언어 변경 / 대상 언어 변경 | (게임 언어 변경 / 내 언어 변경) | Faithful to EN, and 대상 언어 has committed precedent (`anki_content_sentence_translation_desc`). But these are TalkBack labels: the user hears 원본 언어, opens the picker, and it says **게임 언어** (`lang_translate_from` / `lang_translate_to` = 게임 언어 / 내 언어). EN carries the identical drift, so **declining is entirely reasonable** — raised only so the choice is deliberate rather than accidental. |
| update_error_install_launch | 💬 | 시스템 설치 프로그램 | 패키지 설치 프로그램 | Android Korean names this component 패키지 설치 프로그램. EN says "the system installer", so the current text is faithful and understandable; nit only. |

## Clean areas (delta)

**Particles — the reason Korean is the highest-risk locale — are clean at every one of
the 17 placeholder sites.** Not one bare batchim-sensitive particle lands on a runtime
variable. Full census:

- **Combined form on a variable (the mandated pattern):** `tr_service_remove_title_fmt`
  `%1$s을(를) 제거하시겠습니까?` — works for both "OpenAI" (vowel-final) and "DeepL"
  (ㄹ-final). Matches the committed `settings_ocr_delete_title` exactly. It is the only
  site that needs a combined form, and it has one.
- **Head noun carries the particle (the best fix):** `llm_prompt_advisory_foreign_token`
  → `%1$s 키워드는 …` — 는 attaches to 키워드, never to the substituted token, and 키워드
  matches `llm_prompt_keywords_header`. `settings_ocr_disable_manga_msg` →
  `다운로드한 %1$s 모델을 …` (particle on 모델; the size sits attributively, mirroring the
  committed `qwen_mnn_disable_message` `%1$s 모델이 설치되어 있습니다`).
- **Counter absorbs the quantity:** `game_audio_trim_duration` `%1$s초 … %2$s초`;
  `settings_yomitan_count_summary` `사전 %d개 가져옴`.
- **No particle at all (deliberate, and the trap correctly dodged):** the three
  reading-hint hotkey strings (`hotkey_show_hint_title` `길게 눌러 %1$s 표시`,
  `hotkey_auto_hint_title`, `hotkey_auto_hint_dialog_title`) — `%1$s` is a *localized*
  guide name (후리가나 vowel-final, 병음 consonant-final), so any bare particle would have
  been wrong for one of them; none was attached. Likewise `ocr_source_label` `%1$s 인식`,
  `floating_menu_panel_open_app` `%1$s 열기`, `tr_service_key_tail_fmt`,
  `tr_service_status_usage_today_fmt`, `update_dialog_size_note`, `update_error_no_space`.
- **Fixed names, direct particles, correct for the Korean reading:** `PlayTranslate가`
  (플레이트랜슬레이트, vowel-final) ×2 · `Android가` (안드로이드, vowel-final) ·
  `GitHub에서` ×3, `Anki에` (invariant) · `업데이트가 아닙니다` (particle on 업데이트, not on
  the brand).
- **Literal keyword tokens, pronunciation-based particles — all four correct:**
  `{N}이` (엔 → ㄴ batchim → 이) · `{source_code}가` / `{target_code}가` (…코드 → 드,
  open syllable → 가) · `{strings}를` (…스) · `{text}를` (…트). This follows the
  convention the committed `llm_backend_base_url_invalid` (`https://를`, `http://는`)
  already established. `llm_backend_base_url_custom_hint` `URL을` is right too (유아르**엘**
  → ㄹ batchim → 을).
- **Checked and deliberately NOT flagged:** `ocr_picker_message` `OCR은`. Under the
  국립국어원 letter name 아르 (open syllable) this would want 는; under the dominant
  colloquial reading 알 (cf. R&D → 알앤디) it wants 은. Real Korean tech prose
  overwhelmingly writes OCR을/OCR이/OCR은, and there is no committed precedent either way
  (this and `URL을` are the file's first two). **Leave it — a round-2 "fix" to OCR는 would
  be a regression.**

**The 38 `misc_*` chips — the four clusters are all internally distinguishable, and the
headline risk passed:**

- **Honorifics (the trio the brief called out): `misc_honorific` 존경어 / `misc_humble`
  겸양어 / `misc_polite` 정중어.** These are exactly the standard Korean terms for
  sonkeigo (尊敬語) / kenjougo (謙讓語) / teineigo (丁寧語) — the precise native
  lexicographic set, not collapsed, and each distinct from `misc_formal` 격식 /
  `misc_informal` 비격식. Nothing to fix.
- **Offensiveness:** 비하 · 모욕 · 비속어 · 멸칭 — four distinct words. (멸칭 for *slur* is
  exactly right. 모욕 leans "an insult (the act)" over a register label, but it is
  unambiguous beside its three siblings — acceptable.)
- **Obsolescence:** 고어 · 폐어 · 구식 · 역사 용어 — distinct; 고어/폐어 are the standard
  dictionary labels. 구식 is the least dictionary-like of the four but Korean has no
  established "dated" tier separate from 옛말, and it is clearly distinct — acceptable.
- **Informality:** 구어 · 비격식 · 친밀체(→see finding) · 속어. Note the deliberate
  oppositions the translator built: 구어/문어 and 격식/비격식. 속어 vs 비속어 differ by one
  character but are the standard Korean pair for slang/vulgar and sit in different
  clusters — collapsing either would be worse.
- `misc_kana_only` 가나 전용 / `misc_kanji_only` 한자 전용 — correct: Korean does not
  transliterate 漢字 as *간지*; 한자 **is** the loanword, and 전용 is the canonical
  "written only in X" suffix (cf. 한글 전용). Matches the committed `yomitan_category_kanji`
  한자.
- `misc_yojijukugo` **사자성어** — exactly the term the glossary specifies for ko, not
  romanized.
- `misc_rare` **드물게 쓰임** is the only non-noun label, and that is deliberate: it is the
  exact antonym of the committed `word_detail_common` **자주 쓰임**, which renders as a pill
  on the same word-detail surface. Good catch by the translator, not drift.
- **Register/brevity vs the committed `pos_*` tags:** pos_* are 2–4-char Sino-Korean nouns
  (명사/동사/형용사/분류사…); the misc_* set is 2–4 chars for 29 of 38, with the longer ones
  (인터넷 속어, 역사 용어, 민감한 표현, 드물게 쓰임) matching EN entries that are themselves
  long. Since the tags render as a `" · "`-joined **text run**, not individual pills, and
  Korean is far more compact than English here ("Colloquial · Vulgar · Slang · Male term"
  → "구어 · 비속어 · 속어 · 남성어"), **truncation risk is strictly lower than EN's.** No
  finding.

**Terminology — reused from the committed file, not reinvented.** Every glossary term was
grepped against the existing locale before judging: **Provider** → 제공업체 (already
committed in `tr_service_order_footer` 각 제공업체의 개인정보처리방침) · **Translation
service** → 번역 서비스, matching the committed page title `settings_cell_translation_services`,
and 온라인 번역 서비스 추가 matching `settings_header_online_translations` 온라인 번역 ·
**prompt** → 프롬프트 as the one noun across every `llm_prompt_*` **title**, with 요청 only in
the two *subtitles*, which is where EN itself says "The request" (faithful, not drift) ·
**keyword** → 키워드, one word, header and advisory · **History** → 기록 (`settings_cell_history`,
`history_screen_title`, `history_toggle_title` 텍스트 기록 유지) · **Remove vs Delete** kept
apart exactly as EN does: services are 제거 (`tr_service_remove_confirm`/`_delete_cd`,
and `tr_service_remove_message` correctly uses **both** — 서비스를 제거하고 … API 키를 삭제합니다),
history entries and models are 삭제 · **Clear** → 기록 전체 삭제, which is what Korean Android/Chrome
actually say for clearing history, and 전체 carries the all-vs-one distinction against
`history_action_delete` 삭제 / `history_delete_confirm_title` 이 항목 · **Trim** → 자르기, its
selection consistently 선택 구간 (재생/사용) · **Game audio** → 게임 오디오, reads as a noun
phrase both as the pill and as the section header · **LLM** kept as the initialism ·
**metered** → 종량제 네트워크, the parameters-doc term, exactly · **Captured** → 캡처, the
app's established verb, in `history_toggle_subtitle` / `settings_cell_history_summary_*` ·
**Custom** → 사용자 지정, matching the committed 사용자 지정 URL · **on-device** → 온디바이스,
which EN also distinguishes from "offline" (오프라인, committed) · **TTS** → the bare
initialism in `game_audio_trim_use_tts`, which is what EN does there too and what the
committed `tts_no_engine_get_google` / `_open_settings` already do, while the source name
stays 텍스트 음성 변환.

**`ocr_source_label` mirrors its sibling's structure, as the glossary requires:** committed
`translation_source_label` = `%1$s 번역` → delta `ocr_source_label` = `%1$s 인식`. Same shape,
no particle, and 인식 is the app's own OCR verb (`status_ocr` 텍스트 인식 중…).

**Android wording — verified against AOSP source, not from memory:**

- `stream_kind_share_one_app` **앱 하나 공유** and `stream_kind_share_entire_screen`
  **전체 화면 공유** are **byte-identical to AOSP SystemUI `values-ko`**
  (`screen_share_permission_dialog_option_single_app` / `_entire_screen`). This is the
  deliberate decision working exactly as intended — the buttons quote the system consent
  dialog the user just tapped. Positively confirmed, not merely left alone.
- `update_unknown_sources_message`: the screen the intent opens shows, in Korean,
  the switch **이 소스에서 가져온 앱 설치 허용** (AOSP Settings `external_source_switch_title`).
  Our copy says "…앱 업데이트를 **설치**하도록 **허용**하세요" — both operative words present,
  so the toggle is findable. EN paraphrases here too; KO matching EN is correct.

**Register:** uniform 합니다체 in bodies; noun / ~하기 / ~하세요 for buttons and titles; no
해요체, no 반말, no 당신. `llm_prompt_invalid_title` **이 프롬프트를 저장할 수 없음** is *not* a
register break — the noun-form 「…할 수 없음」 is the file's established pattern for
impossibility/failure dialog titles (`anki_send_failed_title` 카드를 추가할 수 없음,
`llm_backend_invalid_key_alert_title` API 키를 확인할 수 없음), and it correctly contrasts with
the *bypassable* advisory dialog's imperative title `llm_prompt_warning_title` 이 프롬프트를
확인하세요. `settings_ocr_disable_manga_title` **MangaOCR 사용을 중지하시겠습니까?** matches the
committed 사용을 중지 pattern (qwen/qwen35/gemma/hymt disable titles) and negates its own
toggle label `settings_ocr_use_manga_title` MangaOCR 사용 — coherent.

**띄어쓰기:** clean throughout. Space between a Latin run and the following Korean word
(MangaOCR 사용, 고급 LLM 설정, 잘못된 API 키, 백엔드 URL, 대신 TTS 사용); particle glued directly
to the Latin/token with no space (OCR은, URL을, Anki에, GitHub에서, PlayTranslate가, {text}를);
unit glued to the numeral (2.4초, 3개); no space before an opening parenthesis, consistent
with the committed file (계정 필요(무료 요금제 있음), …부족합니다(230 MB 필요), 최근 문장(문맥 사용 시),
번역할 구문(JSON 배열) — cf. committed 게임 언어(Japanese), 현재 활성 엔진(Google TTS)은).

**Plurals:** `settings_yomitan_count_summary` uses **`other` only** — correct for Korean, no
invented `one`. It reads naturally at every count because the counter 개 carries the quantity
(사전 1개 가져옴 / 사전 3개 가져옴), so EN's singular/plural split leaves no artifact.

**Truncation:** `service_llm_badge` LLM (shortest possible) · `probe_initializing` 초기화 중…
(5 chars vs EN's 13) · `floating_menu_capture_screen` 2+2 chars per line (unchanged by the
suggested fix) · the misc_* run is shorter than EN's. No truncation risk anywhere in the delta.

**Deliberate decisions honored, not flagged:** `llm_status_low_memory_badge` left untouched
(its 줄표 is native punctuation) · `llm_prompt_kw_source_desc` / `_target_desc` keep
**Japanese** / **English** in Latin, because those are the literal runtime expansions of
`{source}` / `{target}` · the `stream_kind_share_*` AOSP wording (verified above).

## Net

**One ❌ to fix before ship — `floating_menu_capture_screen` (캡처\n화면 → 화면\n캡처), a
head-final noun-order inversion that contradicts the app's own 8×-committed term 화면 캡처.**
Three ⚠️: the `misc_onomatopoeia` middle dot colliding with the `" · "` tag separator, the
coined `친밀체`, and the ambiguous 이 앱 in `error_capture_blocked_secure`. Five 💬.

The two axes that make Korean the highest-risk locale both came back clean: **every one of
the 17 placeholder sites is batchim-safe** (combined form where required, head noun or
counter everywhere else, and the reading-hint trap correctly dodged with no particle at
all), and **the four `misc_*` clusters are internally distinguishable**, with the honorific
trio using the precise native terms 존경어 / 겸양어 / 정중어.

### Same bug, outside the delta (FYI, not filed)

`floating_menu_btn_capture_region` = **캡처\n영역** (committed) carries the identical
inversion, and worse: it is byte-identical to `menu_capture_region` = 캡처 영역, which is a
*noun* there ("the capture region") and correctly so. The button should be **영역\n캡처**
— which fixes the verb reading and disambiguates the two at once. It sits in the same
floating-menu slot as the delta key above, so fixing only one leaves the pair inconsistent.

---

## Delta review round 2 — 2026-07-14

Fresh independent reviewer; wrote none of round 1 and reviewed none of it. Every one
of the 174 keys re-derived from scratch against EN, with the eight round-1 fixes
re-litigated on their merits and traced into the code that renders them.

**Mechanical layer re-verified independently (not taken from round 1):** placeholder
sets identical EN↔KO at all 174 keys (the lone diff is `settings_yomitan_count_summary`,
where Korean correctly drops EN's `one` item — CLDR-correct, not a gap); every
`<xliff:g>` span byte-identical in `id`/`example`/inner text; `\n` preserved in
`floating_menu_capture_screen`; zero unescaped `'`, zero raw `&`; all eight literal
`{token}` keywords survive verbatim; **all 38 `misc_*` labels mutually distinct**
(required — `MiscLabels.renderMisc` calls `.distinct()` on the *localized* strings) and
**none of the 38 contains a `·`**, so the `" · "` join in `renderMiscText` can no longer
manufacture a phantom tag. **No 🛑.**

### Verdict on the eight round-1 fixes

| key | round-1 fix | round-2 verdict |
|---|---|---|
| `floating_menu_capture_screen` | 캡처\n화면 → 화면\n캡처 | **LANDED.** Head-final order is right, and it now matches the app's own 8×-committed 화면 캡처. Truncation re-checked *in the layout code*, not by eye: `FloatingIconMenu` gives the label `maxLines = 2` inside a 78dp primary with 6dp side padding (66dp text column) and `fitLabel()` shrinks 11sp→8.5sp only if a run overflows. Two 2-char lines at 11sp never come close. Also confirmed `floating_menu_capture_screen` and `floating_menu_btn_capture_region` occupy **one** button slot (`updateCaptureButton()` swaps them on `activeRegion.isFullScreen`), so they never render side by side — round 1's out-of-delta FYI on 캡처\n영역 stands, but there is no simultaneous inconsistency. `contentDescription` is set from the label, so TalkBack reads 화면 캡처. ✓ |
| `misc_onomatopoeia` | 의성·의태어 → 상징어 | **LANDED.** 상징어(象徵語) is 표준국어대사전's umbrella term, explicitly defined as covering 의성어 + 의태어. One word, no `·`, distinct from all 37 siblings, and shorter than EN. ✓ |
| `misc_familiar` | 친밀체 → 친밀 표현 | **LANDED**, with a side effect — see 💬 below. Dropping -체 was right (it names the six speech levels). |
| `misc_endearing` | 애칭 → 애정 표현 | **LANDED**, same side effect. 애칭 was genuinely too narrow (pet *name*). |
| `error_capture_blocked_secure` | 이 앱 → 캡처 중인 앱 | **DID NOT LAND — see ⚠️ below.** The diagnosis was right; the replacement is ambiguous in the same direction. |
| `llm_prompt_discard_title` / `_confirm` | → 저장하지 않고 나가시겠습니까? / 저장 안 함 | **LANDED.** Traced to `LlmPromptEditorActivity.confirmDiscardOrFinish()` — it fires on leaving with unsaved edits and `finish()`es on confirm, so 나가시겠습니까 is literally what happens. Buttons resolve to **[저장 안 함]** (ptDanger) / **[취소]** (`btn_cancel`); 저장 안 함 collides with nothing (삭제/취소/확인/지우기 all checked). ✓ |
| `update_error_install_launch` | 시스템 설치 프로그램 → 패키지 설치 프로그램 | **LANDED.** That is AOSP PackageInstaller's own Korean `app_name`, so the component the user lands on is the one we named. ✓ |

### Findings (delta, round 2)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| error_single_app_not_fullscreen | ⚠️ | …— **캡처 중인 앱이** 화면을 가득 채우지 않습니다. 앱이 다시 전체 화면이 되면 재개됩니다. | …— **캡처 대상 앱이** 화면을 가득 채우지 않습니다. 앱이 다시 전체 화면이 되면 재개됩니다. | **`N-중인 X` assigns X the agent role of N whenever X *can* perform N** (통화 중인 사람, 공부 중인 학생); the patient reading only wins when it can't (공사 중인 도로, 다운로드 중인 파일). An **앱** can capture — and in *this* app it is the thing that captures. Worse, the committed `status_capturing` = **화면 캡처 중…** ("PlayTranslate is capturing") renders in **the very same TextView**: `emitError()` → `PanelState.Error` → `TranslationResultFragment` wraps it in `status_error` = 오류: %1$s. So one surface uses 캡처 중 for PlayTranslate one moment and for its opposite the next. Here the wrong reading is **not** self-defeating — "the app that is capturing isn't filling the screen" is a perfectly sensible false statement about our floating overlay, and the follow-up 「앱이 다시 전체 화면이 되면」 then points the user at the wrong app. 캡처 대상 앱 (or the explicit passive 캡처되는 앱) is unambiguous. EN's "the captured app" is a passive participle and carries no such ambiguity. |
| error_capture_blocked_secure | ⚠️ | 아무것도 읽을 수 없습니다 — **캡처 중인 앱이** 화면 캡처를 차단합니다. | 아무것도 읽을 수 없습니다 — **캡처 대상 앱이** 화면 캡처를 차단합니다. | **Round 1's fix did not land.** It correctly killed 이 앱 (which, on PlayTranslate's own panel, attaches to PlayTranslate) — but it replaced it by copying 캡처 중인 앱 from the sibling above, and that phrasing was never itself examined. Same agent/patient ambiguity, same surface, plus a 캡처…캡처 stutter. This one *does* self-correct (an app that is capturing cannot also block capture, so the reader flips), which is why it is ⚠️ and not worse — but the same two-word change fixes both strings and costs nothing. |
| misc_familiar + misc_endearing | 💬 | 친밀 표현 / 애정 표현 | 허물없는 말 / 애정 표현 (or 친밀 표현 / 다정한 표현) | **Side effect of round 1 editing both.** Before, the two labels named different *kinds* of thing (친밀체 = a speech style; 애칭 = a name). Now both are "___ 표현" separated only by 친밀 vs 애정 — near-synonyms in Korean, so a user reading the chip run cannot tell what distinguishes them. Not a bug: the strings are distinct (verified — no `.distinct()` collapse), the two codes essentially never co-occur on one entry, and JMdict's own `fam`/`end` are equally blurry in English. Worth noting only that the set now carries **four** `___ 표현` labels (관용/민감한/친밀/애정), which drains the suffix of contrast. |
| misc_sarcastic | 💬 | 반어 | 비꼼 | 반어(反語) is *irony/antiphrasis* — the rhetorical figure taught as 반어법. "Sarcastic" is the mocking *tone*: 비꼼 / 빈정거림. Sitting between 비유 and 완곡어, 반어 will be read as a device, not a usage register. 비꼼 is 2 chars, distinct from all 37 siblings, and adds no fifth 표현. Defensible as-is (반어적 does get used for sarcastic usage), so nit only. Not a round-1 item — this is a fresh look. |

### Clean areas (round 2) — independently re-derived, not inherited

**Particles after `<xliff:g>` spans, read with the real runtime values.** All 17 sites, and
the one that needs a combined form has one:
- `tr_service_remove_title_fmt` `%1$s을(를) 제거하시겠습니까?` — the **only** site where a
  batchim-sensitive particle touches a runtime variable, and the service list spans both
  classes: **OpenAI** (오픈에이아이, vowel-final → 를) and **DeepL** (딥엘, ㄹ-final → 을).
  The combined form is mandatory here and present. ✓
- The reading-hint trap is dodged three times over: `hotkey_show_hint_title` 길게 눌러 %1$s **표시**,
  `hotkey_auto_hint_title` 탭하여 자동 %1$s **시작/중지**, `hotkey_auto_hint_dialog_title` 자동 %1$s —
  `%1$s` is the *localized* guide name (**후리가나** vowel-final vs **병음** ㅇ-final, resolved in
  `HotkeysSettingsActivity.render()` from `HintTextKind`), so any bare particle would be wrong for
  one of them. None is attached. ✓
- Head noun carries the particle: `llm_prompt_advisory_foreign_token` `%1$s 키워드는…`;
  `settings_ocr_disable_manga_msg` `다운로드한 %1$s 모델을…`. Counter absorbs the quantity:
  `game_audio_trim_duration` `%1$s초 … %2$s초`, `settings_yomitan_count_summary` `사전 %d개`.
  No particle at all where none is needed: `ocr_source_label`, `floating_menu_panel_open_app`,
  `tr_service_key_tail_fmt`, `tr_service_status_usage_today_fmt` (…%1$s 토큰), `update_dialog_size_note`,
  `update_error_no_space`.
- Literal keyword tokens, particles by Korean pronunciation, all four right: `{N}`**이** (엔 → ㄴ),
  `{source_code}`/`{target_code}`**가** (…코드, open), `{strings}`**를** (…스), `{text}`**를** (…트).
  `URL을` (유아르엘 → ㄹ) ✓. `OCR은` — **checked and deliberately left** per the settled decision.

**`llm_prompt_advisory_foreign_token` is more precise than EN, not less.** Read
`LlmPromptTemplates.validate()`: a ForeignToken is `allTokens - available` — a **recognized**
keyword that *this* prompt kind never fills (e.g. `{strings}` typed into the translation
prompt). EN's bare "%1$s isn't filled in by this prompt" leaves that unstated; KO's
「%1$s **키워드**는…」 names it correctly, and 키워드 matches `llm_prompt_keywords_header`. ✓

**The 38 `misc_*` chips — every cluster still separable after the edits.**
Honorifics 존경어/겸양어/정중어 are the exact native sonkeigo/kenjougo/teineigo set and stay clear
of 격식/비격식. Offensiveness 비하·모욕·비속어·멸칭: four distinct words. Obsolescence
고어·폐어·구식·역사 용어: distinct. Informality 구어·비격식·친밀 표현·속어: distinct, and the
translator's deliberate 구어/문어 and 격식/비격식 oppositions survive. 속어 vs 비속어 differ by one
character but are the standard Korean pair and sit in different clusters. `misc_rare` **드물게 쓰임**
is the only verb-form label and that is correct: I verified in the committed file that
`word_detail_common` **is** 자주 쓰임 (not the older 상용), so the two render as a true antonym pair
on the same word-detail surface.

**Round 1's declined 💬s re-examined — the declines were right.** `update_progress_verifying`
확인 중… is **byte-identical to the committed `settings_ocr_verifying`** 확인 중…, exactly as EN's
two "Verifying…" are; switching it to 검증 중… would have broken that parallel to fix nothing.
`cd_change_source_language`/`_target_language` carry EN's own picker-vs-label drift and matching EN
is the right call.

**띄어쓰기.** Space between a Latin run and the following Korean word (MangaOCR 사용, 고급 LLM 설정,
OCR 도구 선택, 대신 TTS 사용, 온라인 LLM 번역기, 백엔드 URL, 잘못된 API 키); particle glued with no space
(OCR은, URL을, Anki에, GitHub에서, PlayTranslate가, {text}를); unit glued to the numeral (2.4초, 3개);
no space before `(`. That last one I checked against a committed *predicate*-final case, not just
noun-final ones: `anki_content_frequency_harmonic_desc` 「…조화 평균입니다(낮을수록 더 자주 쓰임)」 —
so `update_error_no_space` 「…부족합니다(230 MB 필요).」 follows the file's own convention. ✓

**Register.** Uniform 합니다체 in bodies; noun / ~하기 / ~하세요 in buttons and titles; no 해요체, no
반말, no 당신. The new **탭하여** (tap) is a third press-verb beside the committed 눌러 / 길게 누르세요 —
and that is correct, not drift: EN contrasts *Tap to…* against *Hold to…* in adjacent hotkey rows,
and Korean 눌러 cannot carry that contrast. `llm_prompt_invalid_title` (noun-form 저장할 수 없음, no
save path) vs `llm_prompt_warning_title` (imperative 확인하세요, bypassable) matches what the two
code paths actually do — `showFatalAlert` offers only OK, `showAdvisoryAlert` offers Save-anyway.

**Plurals.** `settings_yomitan_count_summary` is `other`-only (CLDR-correct for ko) and never has
to read at zero: `RootSettingsViewModel:344` routes `count == 0` to `settings_yomitan_empty_summary`.
The 개 counter carries the quantity, so 사전 1개 가져옴 / 사전 3개 가져옴 both read naturally.

**Duplicate-value sweep across the whole file.** Every exact-duplicate KO value involving a delta
key is a duplicate in EN too (OCR 도구 선택 ×2, 기록 ×2, 삭제/모델 삭제, 설정 열기, 복사됨, 자동 번역,
번역, 확인 중…). No round-1 edit created a new collision.

### Net

**Zero 🛑, zero ❌, two ⚠️, two 💬.** The two ⚠️s are one bug: **캡처 중인 앱** in
`error_capture_blocked_secure` and `error_single_app_not_fullscreen`. Round 1 correctly saw that
이 앱 was ambiguous and then replaced it with a phrase that is ambiguous the same way — Korean
`캡처 중인 X` defaults to *X is capturing*, which is what PlayTranslate does, on the exact TextView
that says 화면 캡처 중… about itself. One term (**캡처 대상 앱**) fixes both strings.

Six of the eight round-1 fixes are clean and two produced only a cosmetic side effect (the
친밀 표현 / 애정 표현 near-synonymy, 💬). The two axes that make Korean the highest-risk locale both
came back clean on a fully independent pass: **every placeholder site is batchim-safe**, and
**all 38 `misc_*` labels are mutually distinct with no `·` anywhere** — the `.distinct()` collapse
and the phantom-tag collision are both structurally impossible now.

**Verdict: SHIP** (the two ⚠️s are a cheap pre-ship polish, not a blocker).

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
quotes; `<plurals>` categories exactly other. `./gradlew :app:processDebugResources`
is green. **No 🛑 build-breaking issues.**

### Findings (delta) — all applied

| name | severity | was | now | why |
|---|---|---|---|---|
| — | — | — | — | No findings. The delta re-derives as correct on every axis below. |

### Clean areas (delta) — checked, no findings

합니다체 in bodies, noun / ~하기 / ~하세요 in buttons and row titles. Combined particles after every variable placeholder: `update_none_message` uses `%1$s`이(가), `settings_ocr_footer_guidance` uses “`%1$s`”(으)로 — never a bare particle after a value the runtime supplies. Bare 는/가/를 appears only after the fixed name PlayTranslate (`a11y_stuck_message`, `camera_permission_rationale`). 접근성 / 캡처 / 오버레이 / 덱 reused from the committed file. 엔진 (engine) stays distinct from 도구 (tool) and 모델 (model), which meet in `settings_ocr_delete_camera_import_note`. 스냅샷 for the camera freeze-frame is kept apart from 스크린샷 (`anki_group_screenshot`). `settings_support_check_updates_title_available` byte-matches `update_dialog_title` (업데이트 사용 가능) so the row and the dialog name the same event. 정밀 / 고속 as the PaddleOCR tier words are parallel and neither collides with 빠름 in `settings_ocr_note_mlkit`. Plurals `other` only. 띄어쓰기 observed throughout.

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

**PASS.** No findings; nothing to apply.

---

## Delta review 2026-08-04 (8 keys: one-tap card toasts, first-field guard, hide-translations toggle, waveform zoom hint)

Mechanical layer verified programmatically over the eight keys: every key present, no
extras, no duplicates, no `translatable="false"` orphans; placeholder multisets identical
to EN (`%1$s` in `anki_first_field_unmapped` / `anki_first_field_empty`, none elsewhere);
all five `<xliff:g>` spans byte-identical to EN including `id` and `example`
(`brand_anki`, `field_name`); `<b>`, `\n`, `\{ \}`, `&lt;/&gt;/&amp;` counts match; no raw
`'` or `"` (the `“ ”` in both first-field strings are the intended typographic quotes and
need no escaping); ordering follows EN. `./gradlew :app:processDebugResources` exits 0.
**No 🛑 build-breaking issues.**

### Findings (delta)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| `game_audio_zoom_hint` | 💬 | 두 손가락을 모으거나 벌려 표시할 오디오 범위를 조절하세요 | 두 손가락을 모으거나 벌려 표시 범위를 조절하세요 | 25 Hangul + 7 spaces ≈ 296dp at the caption's 11sp; the `TextView` in `anki_game_audio_panel.xml` is `match_parent` inside 24dp horizontal padding, so a 360dp-wide sheet leaves ~312dp — one line only at font scale 1.0, two lines at any larger scale or narrower sheet. It is `wrap_content` height so nothing clips, but this is the longest of the twelve locales (ja is 18 chars, zh 15). Dropping 오디오 saves ~47dp and loses nothing: the caption sits directly under the waveform. Keep 표시(할) — it is load-bearing, since the handles on the same view adjust the *selection* and pinch adjusts the *view*, and a bare 오디오 범위를 조절 would collapse the two. |
| `anki_first_field_unmapped` | 💬 | Anki가 노트를 식별할 수 있도록 “%1$s” 필드에 값을 매핑하세요. | Anki가 노트를 식별하려면 “%1$s” 필드에 값을 매핑하세요. | Toast clamps to two lines on Android 12+. Current text with a 3-char field name is ~400dp at 14sp against roughly 560dp of two-line capacity — it fits, but the field name is user-defined and unbounded, so headroom is the whole budget. 식별할 수 있도록 → 식별하려면 returns 3 Hangul + 2 spaces (~50dp, ~12%) at no cost to meaning, and matches the ~하려면 … ~하세요 pattern the file already uses in `a11y_required_hotkey_message` and `overlay_icon_a11y_required_message`. |
| `card_words_in_sentence` | 💬 | 문장의 단어 | 문장 속 단어 | Genitive 의 reads as "the sentence's words" — grammatical but bookish for a card-back section header. 속 is the idiomatic "in" for this construction and matches how ja/zh framed it (文中の単語 / 句子中的单词). Optional polish; no render risk either way. |
| `anki_first_field_unmapped`, `anki_first_field_empty` | 💬 | 노트 (Anki "note") | (keep 노트) | Judged, not a defect. 노트 / 노트 유형 is AnkiDroid's own Korean vocabulary, ja and zh made the same call (ノート / 笔记), and EN deliberately says "note" because the first-field checksum is a *note*-level identity, not a card-level one. Flagging only the inherited asymmetry: the app's picker calls the note type 카드 유형 (`anki_card_type_row_label`, `anki_field_mapping_unconfigured`, `settings_anki_digest`), so a Korean reader of `anki_first_field_empty` meets 카드 and 노트 in adjacent sentences with nothing linking them. That drift is in the English source (Card Type / note), not in this translation — do not "fix" it by flattening 노트 to 카드, which would destroy the note-vs-card distinction the string exists to explain. |

### Clean areas (delta) — checked, no findings

**Particles around the free-form field name.** The translator's head-noun strategy holds
in both first-field strings and is verified, not assumed: `“%1$s” 필드에` and
`“%1$s” 필드가` put every particle on 필드, never on the placeholder, so the 이/가 and
을/를 alternation is decided by 필드 (open syllable 드 → 가 is correct) and is invariant
under whatever AnkiDroid hands back. Dropped in real values — "Key", "Expression",
"단어", "번역문", "Front" — both sentences read identically well; a consonant-final field
name like 번역문 or "Front" never touches a particle. This is the same fix pattern the
Turkish locale uses for vowel harmony, and it is the right one here.

**Brand-name particles.** Anki가 (`anki_first_field_unmapped`) and Anki는
(`anki_first_field_empty`) are both correct — 앙키 ends in a vowel — and match the
file's existing precedent of a bare particle after a fixed brand name
(`anki_send_failed_message`: AnkiDroid가). Anki에 in both new toasts is invariant.

**The two one-tap toasts.** `anki_added_sentence_success` / `anki_added_word_success`
name the card shape with 문장 / 단어, byte-matching `anki_mode_sentence` and
`anki_mode_word` — which is the whole point of these strings, since one-tap applies the
remembered mode with no other UI showing it. Both pattern-match `anki_added_no_audio`'s
`Anki에 추가됨` exactly, and 카드가 takes the correct particle (카드 is open-syllable).
The -됨 ending is the file's established toast style (`history_copied_toast` 복사됨,
`anki_permission_denied` 권한이 거부됨), so these do not need 합니다체.

**Register.** ~하세요 in the two instructional strings (`game_audio_zoom_hint`,
`anki_first_field_unmapped`) and in `history_hide_translations_toggle_subtitle`'s second
sentence; 합니다체 in the declarative bodies (`anki_first_field_empty`,
`history_hide_translations_toggle_subtitle`'s first sentence). This matches the immediate
neighbours — `anki_field_mapping_unconfigured` 구성하세요,
`history_capture_image_toggle_subtitle` 보관합니다 — and the declarative+imperative mix
inside the subtitle mirrors EN and reads naturally in Korean. Row title
`history_hide_translations_toggle_title` uses the ~하기 noun form the parameters
prescribe for row titles.

**Pinch wording.** 두 손가락을 모으거나 벌려 is the standard Korean rendering of a pinch
gesture in Android UI (Google's own Korean strings use 손가락을 모으거나 벌려 for
pinch-zoom); it is not a calque and needed no 핀치 loanword. Only its length is flagged
above.

**History terminology.** 번역 (not 번역문) for the translated output is the file's
established noun — `cd_copy_translation` 번역 복사, `cd_toggle_translation_visibility`
번역 표시 전환, `hotkey_show_translations_title` 번역 표시 — so 번역 숨기기 is the exact
antonym of the shipped 번역 표시 and introducing 번역문 here would have broken the
one-term rule. 캡처한 텍스트 reuses the app's established capture verb and matches
`history_toggle_title` 텍스트 기록 유지 (EN likewise says "captured text" here and
"sentences" in `settings_cell_history_summary_*`, so this is faithful, not drift).
항목 for EN's "row" matches `history_delete_confirm_title` 이 항목 and is what Korean
list UIs actually say — 행 would be wrong. The collision with
`translate_button_subtitle_hold_to_hide_translations` (번역 숨기기 for the in-game
overlay) is inherited from EN's own reuse of "hide translations" and is unambiguous
inside the History settings group.

**Render constraints read, not guessed.** `card_words_in_sentence` is baked into the card
HTML under `gl-section`, which applies `text-transform:uppercase` (a no-op on Hangul) and
`letter-spacing:0.12em` (normal for a Korean header); there is no clipping path, and the
string needs no shortening. `game_audio_zoom_hint`'s TextView is `wrap_content` height, so
the length note above is a two-line aesthetic risk, not truncation.
`anki_first_field_empty` is a full alert with no length budget, which is why its longer
합니다체 phrasing is correct there and the toast is the only string tightened.

**Word order.** `anki_first_field_unmapped` front-loads the purpose clause where EN
front-loads the action. That is the correct Korean order, not an MT artifact, and it is
what ja and zh also did.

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
| yomitan_update_done_title | ⚠️ | 「사전 업데이트됨」 | 「사전 업데이트 완료」 | This file's own idiom for a completion alert is 완료: `yomitan_import_summary_title` 「가져오기 완료」, `label_done` 「완료」. The ~됨 nominalised passive is a status-badge form, not an alert title, and reads flatter than the neighbouring 「업데이트 사용 가능」. |
| yomitan_update_done_message | ⚠️ | 「%1$s이(가) 최신 상태입니다.」 | 「이제 %1$s이(가) 최신 상태입니다.」 | EN is "X is **now** up to date" — the alert fires immediately after a successful install, and the "now" is what separates it from `yomitan_update_none_message` ("X **is on** the latest version"), which fires when nothing happened. Without 이제 the two success/no-op alerts say the same thing in Korean. |

### Clean areas (delta) — checked, no findings

**Particles after variable placeholders are all in combined form.** 「%1$s을(를)」,
「%1$s이(가)」 and 「%2$s(으)로」 in `yomitan_update_available_message`, `_none_message` and
`_done_message`. No bare 을/를/이/가/로 follows a runtime value anywhere in the delta, which
is the file's hard rule — a dictionary title can end in a consonant (JMdict), a vowel
(Jitendex.org 로 reading) or a bracket, and the combined form is the only safe choice.
「%1$s의 데이터를」 in `_repair_message` uses 의, which is invariant.

**Update vocabulary reused wholesale.** 「업데이트 사용 가능」 and
「업데이트를 확인할 수 없습니다」 are byte-identical to `update_dialog_title` /
`update_check_failed_title`; `yomitan_update_check_failed_message` follows
`yomitan_download_error_message`'s 「연결을 확인하고 다시 시도하세요」;
`yomitan_update_scan_active_message` closes with `anki_models_unavailable`'s
「잠시 후 다시 시도하세요」. 「업데이트 확인 중」 matches `update_progress_verifying`
「확인 중…」.

**원본 언어 is the file's existing term.** Taken from `llm_prompt_kw_source_desc`
(「원본 언어의 영어 이름」), not freshly coined, and deliberately not 「게임 언어」 — the row
names the *dictionary's* declared language, not the capture language.

**Register.** 합니다체 in every body; the row/button labels use nouns
(업데이트, 다시 다운로드, 업데이트 확인) and the guidance sentences use 하세요 imperatives —
the split the ko parameters call for. 띄어쓰기 observed throughout; no 당신.

**모든 언어 works in both slots.** Pinned first row of the language picker and muted value
of the Source Language row. It states *all*, not *none*, matching the deliberate EN rename
from "None" to "Any".

### Verdict

**PASS after fixes.** Two ⚠️, no ❌, no 🛑. Both were the same underlying miss: the update
alerts were translated string-by-string rather than as a set, so the success alert lost the
contrast with the no-op alert. Particle handling — the usual Korean risk here — was clean
on the first pass.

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

None. No 🛑/❌/⚠️; one 💬 recorded as a decision rather than a defect.

| name | severity | current | note |
|---|---|---|---|
| settings_debug_short_text_routing | 💬 | 「짧은 텍스트 오프라인 라우팅」 | A bare noun stack with no verb. Kept because the debug block already contains both shapes and the noun form is what the *mode* rows use — `settings_debug_angle_gate` 「기존 각도 임계값(10°)」 — while the verb form (「…표시」, 「…로깅」) belongs to rows that describe a repeated action. Short-text routing is a mode, so it takes the mode shape. |

### Clean areas (delta) — checked, no findings

**Particles after the brand token.** 「AnkiDroid에」 in the prompt and 「AnkiDroid가」 in the
failure body. 에 is invariant, and 가 is safe here for the same reason the committed
`anki_send_failed_message` already writes 「AnkiDroid가 카드를 수락하지 않았습니다」 — AnkiDroid
is a fixed brand name, not a runtime fill, so the combined 이(가) form is not required and
would read worse. No bare particle follows a variable anywhere in the delta.

**Title register.** 「카드가 너무 큼」 uses the -ㅁ nominalisation that `anki_send_failed_title`
「카드를 추가할 수 없음」 established for alert titles, rather than the 합니다체 that the bodies
take. The two titles can appear minutes apart in the same flow and now read as one family.

**Confirm question.** 「저장하시겠습니까?」 matches `llm_prompt_discard_title`
「저장하지 않고 나가시겠습니까?」 and `bergamot_disable_title` 「…끄시겠습니까?」. ASCII `?` is the
file's convention (33 occurrences, zero full-width).

**Terminology.** 카드 / 사전 / 정의 / 「일반 텍스트」 — the last from
`yomitan_styling_subtitle`'s 「항상 일반 텍스트로 표시합니다」. 단어 and 문장 in the failure body
match `anki_mode_word` / `anki_mode_sentence`. 온디바이스 for on-device comes from
`llm_prompt_advisory_too_long` 「온디바이스 모델은」 rather than a fresh 기기 내 coinage.

**Toast shape.** 「Anki에 추가됨(크기에 맞게 정의 간소화)」 keeps the family's no-space-before-paren
spacing from `anki_added_no_audio` 「Anki에 추가됨(오디오 없음)」.

### Verdict

**PASS.** No fixes required. 간소화 is one root across all four oversize strings, so the
prompt, the button, the failure and the toast cannot drift apart on the delta's central
term.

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

**Siblings, one term swapped.** 「인라인 병음 전환」 mirrors 「인라인 후리가나 전환」; 병음 is
`overlay_mode_option_pinyin`.

**The ⋯.** 「작업 더보기」. No particles anywhere in the delta, so the consonant/vowel
rule does not arise.

**Row names.** 「소리 내어 읽기」 is `cd_read_original_aloud` 「원문 소리 내어 읽기」 without its
object; 「텍스트 편집」 follows `cd_edit_original` 「원문 편집」. Longest row: 8 characters.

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
| settings_edge_indicator_subtitle | 💬 | 오버레이가 표시되는 동안 화면 가장자리에 은은한 빛을 표시합니다. | 오버레이가 표시되는 동안 화면 가장자리가 은은하게 빛납니다. | 표시 twice. |

### Clean areas (delta) — checked, no findings

**Particles.** “빠른 메뉴 열기”를 (vowel-final 기, so 를). The pill 「%1$s에서 번역 중」 uses 에서,
which does not alternate, so no combined form is needed. The helper names the icon as
「%1$s 아이콘을」, putting the particle on 아이콘 instead of an 을(를) after an image.

**Terms.** 빠른 메뉴 is the removed tap hint's (not onboarding's 빠른 액세스 메뉴); 드래그 / 길게
누르기 / 탭 are that set's gestures. Reused verbatim: 게임 언어 변경, 화면 캡처, 자동 번역 시작/중지,
번역할 수 없음, 잘못된 API 키; 할당량 and 크레딧 as `degraded_warning_quota` and
`note_mlkit_account_issue` have them; 실험적 기능입니다.

**Register.** 합니다체 in the alert and dialog bodies; noun-form rows; half-width colon in
the pills.

### Verdict (round 1)

1 💬, to apply.

### Round 2 (2026-09-29), after applying round 1

Round-1 fix present: 오버레이가 표시되는 동안 화면 가장자리가 은은하게 빛납니다. Mechanical layer re-run after the fixes: 0 problems; analyzer `missing=0 orphan=0 modified=0`; `:app:processDebugResources` BUILD SUCCESSFUL. Every screen of the delta was re-read in full, not only the changed keys.

No new findings.

**Verdict (round 2):** **PASS.**

## Delta review 2026-10-07 (41 keys + 2 orphans: bug-report email, Support rows, kill notice, Fix disappearing icon page)

Mechanical layer verified: `python3 PKT/../tools/mech_check.py PKT/../keys.txt ko` reports
"checked 1 locales x 41 keys; problems: 0" (every key present; `<xliff:g>` spans and
`%1$s` placeholders byte-identical to EN; `\n`, `<b>`, `\{ \}`, `&amp;/&lt;/&gt;` counts
match; no unescaped `'`/`"`, stray tag, double space or edge whitespace), and
`python3 scripts/l10n_diff.py --locale app/src/main/res/values-ko/strings.xml` reports
`values-ko missing=0 orphan=0 modified=0`, "in sync". Each of the 41 names occurs exactly
once; the two orphans `settings_debug_export_logs_title` / `_subtitle` are gone while
`settings_debug_export_logs_subject` stays; the file parses as XML. **No 🛑 build-breaking
issues.**

**Render code read before reviewing.**
- `MainActivity.maybeShowKillNotice` (l. 2235-2263): the body is one of the three
  `kill_notice_body_*`, then `append(' ').append(kill_notice_restored)` only when an icon is
  on screen; title, accent `kill_notice_see_options` (opens `KeepRunningActivity`), cancel
  `kill_notice_not_now`. So 지금은 다시 켜져 있습니다 was read after all three bodies.
- `SettingsRenderer.setupSupportSection` (l. 1170-1214): Check for updates, Discord, Fix
  disappearing icon, Report a bug (tap `BugReport.email`, hold `BugReport.share`), Donate;
  `settings_row_hub.xml` makes the summary `singleLine` + `ellipsize="end"`.
  `KeepRunningActivity` (l. 57-63, 114-142) binds the same two Report a bug strings under the
  cards, gives the Xiaomi battery card `keep_running_battery_line`, and swaps in
  `a11y_stuck_title` + `keep_running_accessibility_restart_line` when the service is stuck.
- `LogExporter.emailFiles` (l. 112-121): the no-email toast is `LENGTH_LONG` with
  `SUPPORT_EMAIL`, then `shareFiles` opens the plain share sheet titled
  `share_chooser_share_logs` (로그 공유), so the toast's 파일 is followed by a sheet about 로그.

### Findings (delta, round 1)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| kill_notice_body_other | ⚠️ | `휴대전화가 켜져 있던 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g>를 종료했습니다. 플로팅 아이콘이 사라진 것은 이 때문입니다. 일부 휴대전화는 배터리를 절약하려고 이렇게 합니다.` | `켜져 있던 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g>를 휴대전화가 종료했습니다. 플로팅 아이콘이 사라진 것은 이 때문입니다. 일부 휴대전화는 배터리를 절약하려고 이렇게 합니다.` | Garden path: 휴대전화가 켜져 있던 first parses as one relative clause, "the … in which the phone was on" (휴대전화가 켜지다 is the everyday phrase for the phone itself being on), so 휴대전화가 has to be re-read as the subject of 종료했습니다 once PlayTranslate를 arrives. Fronting the object removes the misparse. It also keeps 켜져 있던 PlayTranslate parallel with `_body_stopped` and with the 다시 켜져 있습니다 echo in `kill_notice_restored`, and it stresses 휴대전화가, which the next sentence (일부 휴대전화는…) explains. |
| keep_running_empty | 💬 | `더 이상 권장하는 설정이 없습니다. 문제가 계속되면 문제를 재현한 다음 버그를 신고해 주세요.` | `더 이상 권장하는 설정이 없습니다. 문제가 계속되면 증상을 재현한 다음 버그를 신고해 주세요.` | 문제가 계속되면 문제를 has 문제 twice in three words. 증상을 재현 is the usual Korean bug-report phrase and keeps the meaning. The "report a bug" half (버그를 신고해 주세요) already matches the 버그 신고 row under the label. |

### Clean areas (delta) — checked, no findings

**Particles.** After the fixed name PlayTranslate (vowel-final): 를 in `kill_notice_title`,
`_body_other`, `keep_running_intro`, `_battery_line`, `_accessibility_line`, `_tile_line`,
`_xiaomi_autostart_line`; 가 in `_body_memory`, `_body_stopped`,
`_huawei_close_after_lock_line`; 의 in `_huawei_app_launch_line`; 에서 (no alternation) in the
OPPO and vivo lines; none where the name modifies a noun (PlayTranslate 자동 종료 방지,
PlayTranslate 카드를, PlayTranslate 잠그기, the email subject). After the address placeholder
the toast uses 에, which does not alternate, so no combined form is needed (a (으)로 would
have needed one after …com), and ~에 보내다 reads naturally with a destination. Also right:
Android가, Xiaomi가 (샤오미), “백그라운드에서 실행”을 (consonant-final 행), 제한 없음으로,
배터리 세이버를, 배터리 사용량을, 메일로 (ㄹ-final takes 로), 스와이프와, 기기 정보와 최근 로그가,
우선순위로.

**Register and title forms.** Titles are Sino-Korean verbal nouns (설정, 허용, 추가, 관리,
사용, 신고) or ~기 forms of native verbs (잠그기, 끄기, 보내기, 보기), the file's noun / ~하기
convention; `kill_notice_title` is a sentence title without a period, like
`crash_dialog_title` and `a11y_stuck_title`. Bodies are 합니다체 with requests in ~하세요 /
~해 주세요, as in `a11y_stuck_message` and `crash_email_body`. The email prompt 무슨 일이
있었나요? uses the softer ~나요 question the file already has (`onboarding_welcome_play_title`
언어를 모르시나요?); 무슨 일이 있었습니까? would sound like an interrogation in a fill-in
template. The page and row title 아이콘이 사라질 때 is neither a noun nor ~하기, but it is the
idiomatic Korean heading for a troubleshooting entry (the help-centre "~할 때" form), it
leads with the symptom as the EN comment asks, and it is byte-identical in both keys at
173 dp of the toolbar's 272. In the Support card its summary PlayTranslate 자동 종료 방지
supplies the "fix", and the kill notice's 해결 방법 보기 lands on it naturally. The noun form
아이콘이 사라지는 문제 해결 measures 259 dp, which fits with little margin and is no clearer.
Passed. The Report a bug summary uses 개조식 noun endings (전송. / 공유.), terse but standard
for a one-line Korean summary, and its hold clause follows the file's 길게 눌러 … pattern
(`translate_button_subtitle_hold_*`). The whole is 241 dp: it fits 249 dp and is shorter than
EN's 256. The first clause is 157 dp, so the tap action stays whole even at 216 dp.

**Surfaces read as sets.** The kill notice: title, each body, each body + " 지금은 다시
켜져 있습니다.", 해결 방법 보기 / 나중에. The restored sentence's null subject resolves to
PlayTranslate through the 켜져 있던 echo after all three bodies, including after
`_body_other`'s 일부 휴대전화는 (phones being "back on" makes no sense there), and the
contrastive 지금은 carries "now, unlike before". 해결 방법 보기 names what the page holds;
나중에 = `btn_not_now` / `crash_dialog_later`. The Support card in order: 업데이트 확인 ·
Discord 참여하기 · 아이콘이 사라질 때 · 버그 신고 · PlayTranslate 후원하기. The Fix page as each
ROM gets it: Samsung (never-sleeping, battery, accessibility, tile), Xiaomi (autostart,
battery saver, lock), Huawei (App launch, close-after-lock), OPPO and vivo (one card each),
then the empty label and the Report a bug row. The battery line (설정하지 않으면…) works under
both the 배터리 사용량을… and the 배터리 세이버를… titles; the OPPO and vivo lines are
byte-identical; the restart line under `a11y_stuck_title` reads as one unit. The email flow
in order:
- 충돌 보고서 보내기, the crash precedent of `crash_dialog_message`.
- 버그 신고 보내기 and PlayTranslate 버그 신고 – v3.3.0. 버그 신고 is Android's own Korean
  noun for a bug report (framework `global_action_bug_report` and `bugreport_title`), so the
  two families stay apart as EN's "crash report" and "bug report" do.
- The body, mirroring `crash_email_body` (설명해 주세요, 첨부되어 있습니다, 기기 정보).
- The toast: 2 lines at 296 and at 320 dp, with the address whole at the start of line 2.
  Line 2 measures 286 dp, within the ±10 dp noise of 296, so on a 360 dp phone at worst the
  final 보내세요 could clip, never the address.
- Then the 로그 공유 sheet.

**Terms.** 종료 for every "close" (title, bodies, intro, the battery, OPPO, vivo, Huawei and
Samsung lines, the summary's 자동 종료) and 중지 for every "stop" (`_body_stopped`, the Xiaomi
autostart line, the restart line), mirroring EN's split. 중지 is also the file's own
force-stop word (강제 중지 in `a11y_stuck_message`); EN names no Force stop button here, so
AOSP's 강제 종료 is not a label to match. Also:
- 휴대전화 for "phone" in all 8 places (known issue 3), with 기기 for "Device info" in the
  email body, as in `crash_email_body`.
- 플로팅 아이콘 (`settings_show_overlay_icon`); 메모리 정리 for "memory cleanup" in both
  lines; 로그 (`share_chooser_share_logs`); 지원팀 for "support".
- autostart → 자동 시작 (Xiaomi, vivo) and auto-launch → 자동 실행 (OPPO title, Huawei switch).
- Reused verbatim: the restart line's wording from `a11y_stuck_message`; 빠른 설정 타일 추가
  (`quick_tile_add_row_title`); 자동 시작 and 배터리 세이버를 제한 없음으로 설정
  (`a11y_stuck_message_xiaomi`).
- `keep_running_empty`'s 버그를 신고해 주세요 = the 버그 신고 row title.

**Platform labels.**
- AOSP ko: 제한 없음 (`manager_battery_usage_unrestricted_title`), 배터리 사용량 (the page is
  앱 배터리 사용량, shortened as in EN), 접근성.
- Samsung (OFFICIAL): re-checked today on samsung.com/sec/support/galaxy-battery/optimization,
  which prints 설정 > 디바이스 케어 > 배터리 > 백그라운드 앱 사용 제한 > 자동 절전 예외 앱 and
  절전 상태 앱, and no newer 절전 예외 앱 form. The card title and line match every label.
- Xiaomi (UNVERIFIED in oem-labels.md, though Xiaomi does sell in Korea): 자동 시작 / 배터리
  세이버 / 제한 없음 / 최근 앱 match the reviewed `a11y_stuck_message_xiaomi`. One Korean
  secondary source (a yellowit.co.kr article on a Redmi Note 12 bought abroad; the UI language
  is not stated) prints 자동 시작, 제한 없음 and 최근 앱, but 배터리 절약 / 배터리 사용량 for the
  per-app entry. That source is not official, and EN's entry name itself changes per HyperOS
  version (Battery saver / Battery / Power), so no change is asked. 최근 앱 is also Android's
  own ko label for Recents (framework `accessibility_system_action_recents_label`).
- Huawei, OPPO, vivo (no Korean source; judged as plain Korean): 앱 실행, 자동 실행, 보조 실행,
  백그라운드에서 실행, 추가 배터리 설정, 화면 잠금 후 앱 닫기, 백그라운드 활동, 백그라운드 전력
  사용 are all plain, readable renderings. 보조 실행 is the least self-explanatory, but it
  names a switch shown beside the other two. Known issue 1 is not re-reported.
- Quotes: “ ” wrap the labels that are verb phrases (the three Huawei switches, and 화면 잠금
  후 앱 닫기 before 끄기), where an unquoted label would run into the sentence's own verb. Noun
  labels stay unquoted as in `a11y_stuck_message_xiaomi`, and paths use → as in
  `overlay_icon_a11y_required_message`.

**Typography.** 띄어쓰기 checked on all 41 (해 주세요, 이 때문, 게임 중에, 한 번, 때마다, 직후,
지원팀). There is no NBSP, zero-width character or em dash. The only non-Hangul, non-ASCII
glyphs are the en dash in the subject (as in `crash_email_subject`), “ ” and →.

### Verdict (round 1)

1 ⚠️, 1 💬. To apply: `kill_notice_body_other`, `keep_running_empty`. The other 39 keys pass.

### Round 2 (2026-10-07), final review after applying round 1

Mechanical layer re-run: `python3 PKT/../tools/mech_check.py PKT/../keys.txt ko` reports
"checked 1 locales x 41 keys; problems: 0", and
`python3 scripts/l10n_diff.py --locale app/src/main/res/values-ko/strings.xml` reports
`values-ko missing=0 orphan=0 modified=0`, "in sync". The file parses as XML; each of the 41
names occurs exactly once, in English order (the KILL NOTICE and KEEP RUNNING PAGE banners
sit where English has them, between `settings_support_report_bug_chooser_title` and
`settings_support_check_updates_title`); `settings_debug_export_logs_title` / `_subtitle`
are gone and `settings_debug_export_logs_subject` stays. **No 🛑 build-breaking issues.**

**Round-1 fixes:**
- `kill_notice_body_other` (⚠️): applied, byte-identical to the suggestion (켜져 있던 PlayTranslate를
  휴대전화가 종료했습니다. …). The fronted object removes the misparse, the body now opens like
  `_body_stopped` (켜져 있던 PlayTranslate가 중지되었습니다.), and body + " 지금은 다시 켜져 있습니다."
  still reads as one unit; the 를 after PlayTranslate is unchanged.
- `keep_running_empty` (💬): applied, byte-identical (문제가 계속되면 증상을 재현한 다음 버그를 신고해
  주세요.). 문제 no longer repeats, and 버그를 신고해 주세요 still names the 버그 신고 row beneath it.
- Nothing around the fixes broke: `keep_running_title` = `settings_support_keep_running_title`
  (아이콘이 사라질 때, re-measured at 173 dp of the 272 dp toolbar); the OPPO and vivo lines are
  byte-identical; `kill_notice_not_now` = `btn_not_now`; the hub summaries re-measure at 161 dp
  and 241 dp (tap clause 157 dp); the toast still wraps to 2 lines at 296 and 320 dp with the
  address whole at the start of line 2 (286 dp); `a11y_stuck_message_xiaomi` is unchanged from HEAD.

#### Findings (round 2)

No new findings.

#### Verdict (round 2)

**PASS** (0 ❌, 0 ⚠️, 0 💬). All 41 strings were read again as the four surfaces: the kill
notice with each body alone and with the restored sentence, the Support card in row order, the
Fix disappearing icon page as Samsung, Xiaomi, Huawei, OPPO and vivo users get it (including the
stuck-accessibility card and the empty label over the Report a bug row), and the email flow from
chooser to toast to the 로그 공유 sheet. Every particle contact point was checked again (를/가/의/에서
straight after PlayTranslate, 가 after Android and Xiaomi, 에 after the address, which needs no
combined form), along with 띄어쓰기, the “ ” quotes, the arrows, and the 합니다체 bodies under noun or
~기 titles. Samsung's labels were re-confirmed today on Samsung Korea's own page
(samsung.com/sec/support/galaxy-battery/optimization: 디바이스 케어 > 배터리 > 백그라운드 앱
사용 제한 > 자동 절전 예외 앱, 절전 상태 앱), and a Korean secondary guide uses the same names. A
Korean search for Xiaomi's on-device labels again found no source, so the reviewed
`a11y_stuck_message_xiaomi` wording stands. No round-1 decision is disputed.

## Follow-up review 2026-10-07, round 1 (15 keys after the Fix disappearing icon rewrite)

Mechanical layer: `python3 TOOLS/mech_check.py F2/keys2.txt ko` reports "checked 1 locales x
15 keys; problems: 0" (every key present; `<xliff:g>` spans, including both `app_name` and
`app_name2` in the Xiaomi autostart, OPPO and vivo lines, byte-identical to EN; `\n` count
matches in `a11y_stuck_message`; no unescaped `'`/`"`, stray tag, double space or edge
whitespace), and `python3 scripts/l10n_diff.py --locale app/src/main/res/values-ko/strings.xml`
reports `values-ko missing=0 orphan=0 modified=0`, "in sync". The file parses as XML; each of
the 15 names occurs exactly once, between the same neighbours as in English; the four removed
keys (`restricted_settings_title` / `_message`, `keep_running_huawei_close_after_lock_title` /
`_line`) are gone. The only non-Hangul, non-ASCII glyphs in the 15 are “ ” and ⋮; no NBSP or
zero-width character. **No 🛑 build-breaking issues.**

**Render code read before reviewing.**
- `AccessibilityHelp.withRestrictedSettingsStep` returns `message + "\n\n" + addendum` on API 33+
  and the message alone below it. Callers: `MainActivity.showAccessibilityDialog`
  (`accessibility_dialog_message`), `SettingsRenderer.showOverlayIconA11yAlert`
  (`overlay_icon_a11y_required_message`), `AccessibilityAlert` (the three
  `a11y_required_*_message` in the OverlayAlert card, button 접근성 설정 열기) and
  `KeepRunningActivity.lineOf` (`keep_running_accessibility_line`, not while the service is
  stuck). `SettingsRenderer.showA11yStuckAlert` adds no addendum: `a11y_stuck_message`, plus
  `"\n\n" + a11y_stuck_message_xiaomi` when `Build.MANUFACTURER` is Xiaomi.
- `KeepRunningItems.ids`: Xiaomi gets autostart, its own battery card (title + the new line) and
  the lock card (no action), never the generic battery card; Huawei, OPPO, vivo and Samsung get
  one card each, then the generic battery card while the exemption is missing (its tap opens
  `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, AOSP's 앱이 항상 백그라운드에서 실행되도록
  허용하시겠습니까? dialog), accessibility (API 30+) and the tile (API 33+).
- `KeepRunningActivity.openFirst`: when no candidate screen launches, a `LENGTH_LONG` toast with
  `keep_running_screen_unavailable`, then `startActivity(appDetails)`. So the toast is read on
  top of App info, right after the tap on a card.

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| keep_running_oppo_auto_launch_line, keep_running_vivo_autostart_line (one fix: the second sentence, byte-identical in both values) | ⚠️ | `허용하지 않으면 휴대전화가 백그라운드에서 <xliff:g id="app_name2" example="PlayTranslate">PlayTranslate</xliff:g>를 중지하거나 다시 시작하지 못하게 할 수 있습니다.` | `허용하지 않으면 휴대전화가 백그라운드에서 <xliff:g id="app_name2" example="PlayTranslate">PlayTranslate</xliff:g>를 중지하거나, 앱이 다시 시작하지 못하게 할 수 있습니다.` | Scope garden path. "X를 A하거나 B하지 못하게 하다" is the everyday pattern for "keep from doing A or B" (앱을 삭제하거나 수정하지 못하게 하다), so the default parse is that the phone may keep PlayTranslate from being stopped or restarted. For the stop half that is the opposite of EN, and the reader reaches EN's "may stop it, or keep it from starting again" only on a second pass. With 앱이 the second clause gets its own subject, so 중지하거나 can only coordinate at the top (the phone stops it, or keeps the app from restarting); the comma marks the same boundary. Using 앱이 for PlayTranslate is the translator's own device in the battery line (PlayTranslate를 종료해도 앱이 스스로 다시 시작할 수 있습니다). Replace this sentence in both values; the first sentences stay. Both spans stay; mechanical rules re-checked on the full suggested values. |
| keep_running_xiaomi_autostart_line | 💬 | `설정에서 자동 시작을 검색하여 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g>에 허용하세요. 허용하지 않으면 <xliff:g id="app_name2" example="PlayTranslate">PlayTranslate</xliff:g>가 종료된 뒤 Xiaomi가 다시 시작하지 못하게 할 수 있습니다.` | `설정에서 자동 시작을 검색하여 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g>에 허용하세요. 허용하지 않으면 <xliff:g id="app_name2" example="PlayTranslate">PlayTranslate</xliff:g>가 종료된 뒤 Xiaomi가 앱을 다시 시작하지 못하게 할 수 있습니다.` | The causee is dropped, and its only antecedent is the subject of the subordinate clause (PlayTranslate가 종료된 뒤), so Xiaomi가 sits directly before 다시 시작하지. That locally invites the "phone restarts" reading the translator kept out of the battery line with 앱이. The causative settles it at 할 수 있습니다, so this is polish. 앱을 names what does not restart and matches the OPPO and vivo fix above. Both spans stay. |

### Clean areas — checked, no findings

**Particles.** After the fixed name PlayTranslate (vowel-final): 의 in the addendum, both stuck
messages, the Xiaomi battery line and the Huawei line; 가 in the battery title and the Xiaomi
autostart line's second span; 를 in the battery, tile and Samsung lines and the OPPO and vivo
second spans; 에 (no alternation) in the Xiaomi, OPPO and vivo first spans; none where the name
modifies a noun (PlayTranslate 카드를). Also right: Android가, Xiaomi가 (샤오미), Samsung은
(삼성), “제한된 설정 허용”을 and “백그라운드에서 실행”을 (consonant-final), “자동 관리”를
(vowel-final), 제한 없음으로 / 제한 없음을, 배터리 항목(…)을 (the particle agrees with 항목,
before the parenthesis), 자동 시작을, 자동 실행을, 앱 실행을, 배터리 사용량을, 절전 상태로,
자동 절전 예외 앱에.

**Register and title forms.** Bodies are 합니다체 with requests in ~하세요, as on the rest of the
page. The two changed titles end in verbal nouns (허용, 설정), the file's title convention. The
battery title is AOSP's `high_power_prompt_title` with 앱이 → PlayTranslate가 and the question
ending dropped, so the card names the dialog its tap opens, word for word.

**CHANGED keys: only what English moved.** Compared with the reviewed first-pass values
(`PKT1/packet-ko.md`; HEAD for the two stuck messages):
- `a11y_stuck_message` lost exactly the cause sentence (보통 시스템이 … 발생합니다.) and is
  otherwise byte-identical.
- `a11y_stuck_message_xiaomi` changed 사용 설정하고 → 허용하고 (enable → allow), 배터리 세이버를 →
  배터리 사용량을 (Battery saver → its battery use) and 중지합니다 → 중지할 수 있습니다
  (will → may), and nothing else.
- `keep_running_tile_line` lost 스와이프와 탭 한 번이면 and keeps the rest.
- `keep_running_xiaomi_lock_line` keeps its first sentence and replaces the memory-cleanup
  sentence.
- `keep_running_huawei_app_launch_line` keeps the three quoted switches and adds the search
  step and “자동 관리”.
- `keep_running_xiaomi_battery_title` swaps only the entry noun.
- The rewritten lines (battery, Xiaomi autostart, OPPO, vivo, Samsung) carry every clause of
  their new English: where, what to do, and the hedged effect (할 수 있습니다 for "may").

**Surfaces read as sets.**
- The addendum after each host. `accessibility_dialog_message` and
  `overlay_icon_a11y_required_message` end on the 설정 → 접근성 → 다운로드된 앱 → PlayTranslate →
  사용 설정 path, so 스위치 is the switch that path ends on. After the three
  `a11y_required_*_message` (OverlayAlert card), the switch has no antecedent in the message,
  exactly as in English, and the 접근성 설정 열기 button under it supplies one. After
  `keep_running_accessibility_line` it closes the 접근성 모드 사용 card, whose tap opens
  accessibility settings. The steps read in order (한 번 탭한 다음, … 열고, … 탭한 후, …
  선택하세요), with 다음 / 후 varying the two "then"s. It is not appended to the stuck alert,
  which matches the code.
- Each card, title then line:
  - 자동 시작 허용, then 설정에서 자동 시작을 검색하여….
  - 배터리 사용량을 제한 없음으로 설정, then 배터리 항목(…)을 열고 제한 없음을 선택하세요
    ("battery use" in the title, "battery entry" in the line, as in EN).
  - 최근 앱에서 PlayTranslate 잠그기, then the gesture.
  - 앱 실행을 수동으로 관리, then the 앱 실행 search and “자동 관리” off.
  - 자동 실행 및 백그라운드 활동 허용, then the 자동 실행 search and 백그라운드 활동.
  - 자동 시작 및 백그라운드 전력 사용 허용, then the 자동 시작 search and 백그라운드 고전력
    사용 (EN's own pair, "background power use" / "high background power use").
  - 자동 절전 예외 앱에 추가, then the Samsung path.
  - The battery title, then 허용하면…: 허용하면 picks up the title's 허용, and 앱이 keeps 다시
    시작 on the app, not the phone.
  - 빠른 설정 타일 추가, then 어느 화면에서든….
- The stuck alert: 접근성을 다시 시작해야 합니다, the message, then on Xiaomi the paragraph.
  Its two settings now repeat the two Xiaomi card titles (자동 시작 … 허용, 배터리 사용량을 제한
  없음으로 설정), and its 도 (자동 시작도) ties it to the re-toggle step above.

**Toast.** Measured with `TOOLS/Wrap` (14 sp, Noto Sans CJK KR). It takes 2 lines at 296 dp,
breaking at the sentence boundary (269 dp, then 266 dp), and 2 lines at 320 dp; it is 538 dp in
all. The tool breaks Korean only at spaces, while Android may also break between syllables, so
this is the worst case. The wording uses 해당 화면 for "that screen" and 이 항목 for "the
setting". 이 항목 is read right after the tap that raised the toast, so it points back at the
card the user just tapped. App info has opened under the toast, but nothing on it is singled
out for 이 to point at. 해당 항목 would be the strictly anaphoric choice but repeats the first
sentence's 해당. Passed.

**Two-span lines.** The Xiaomi, OPPO and vivo lines carry both spans: the first as the
recipient (PlayTranslate에 허용…), the second in the consequence sentence (PlayTranslate가
종료된 뒤 / PlayTranslate를 중지하거나). Repeating the name across two sentences reads naturally
in Korean. Only the consequence clauses are in the findings.

**Labels.**
- AOSP ko: 앱 정보 (`application_info_label`) and “제한된 설정 허용”
  (`app_restricted_settings_lockscreen_title`), quoted as the reviewed
  `restricted_settings_message` quoted it. The "Restricted setting" dialog is described, not
  named, as in EN. The battery title mirrors `high_power_prompt_title`, and 제한 없음 matches
  `manager_battery_usage_unrestricted_title` (as Xiaomi's option it is unverified). The ⋮ menu
  keeps the reviewed 점 3개(⋮): the glyph identifies the icon whatever a help page calls it
  (Google's ko help says 더보기), and AOSP shows no text label on that button, so there is
  nothing to mismatch.
- Samsung (official; re-verified on samsung.com/sec/support/galaxy-battery/optimization in both
  first-pass rounds, not re-fetched): 배터리, 백그라운드 앱 사용 제한 and 자동 절전 예외 앱, and
  절전 상태 for "sleep" (절전 상태 앱). All four match.
- Xiaomi (sold in Korea; no official Korean page readable). AdGuard's Korean KB
  (adguard.com/kb/ko/adguard-for-android/solving-problems/background-work, crowd-translated,
  secondary, read today) prints 자동 시작 (MIUI 12) and 백그라운드 자동 시작 (MIUI 13+/HyperOS,
  설정 → 앱 → 권한), 제한 없음, and 잠금 아이콘을 탭합니다. So the search word 자동 시작 matches
  either form as a substring, and 제한 없음 and the lock step agree.
- One open Xiaomi point, not a finding. For the per-app entry, AdGuard prints 배터리 절약
  (MIUI 13+/HyperOS and MIUI 12), with 앱 배터리 세이버 only in an older all-devices section.
  Together with the yellowit.co.kr article the first pass cited, two secondary sources now lean
  to 배터리 절약 for the first name in `keep_running_xiaomi_battery_line`'s parenthesis. Neither
  is official, and the KB disagrees with itself. The line also says 배터리 항목 and lists 배터리,
  so a user finds the entry under either name. No change is asked, but a Korean-UI Xiaomi or an
  official page should settle this first. 전원 for HyperOS 3's "Power" is the usual Korean
  rendering of a "Power" menu (전원 옵션, 전원 버튼); also unverified. Two Korean searches found
  no on-device source.
- Huawei, OPPO, vivo (not sold in Korea; plain-Korean renderings, consistent with the first
  pass): 앱 실행 (the title and the search word agree), “자동 관리”, “자동 실행”, “보조 실행”,
  “백그라운드에서 실행”, 자동 실행 (OPPO), 백그라운드 활동, 자동 시작 (vivo) and 백그라운드
  고전력 사용.
- Search words are unquoted, as in EN (자동 시작, 앱 실행, 자동 실행), and each repeats its card
  title's noun, so it reads as the term to type. “자동 관리” is quoted like the three switches in
  its sentence; unquoted, 자동 관리를 끈 다음 would blur into the prose.

**Terms.**
- 종료 for "close" (the battery line; the Xiaomi line's 종료된) and 중지 for "stop" (OPPO, vivo,
  both stuck messages): the split the first pass set.
- 휴대전화 for "phone" in all 5 places (4 keys; known issue 3), and 기기 where EN says "device"
  (Xiaomi 기기에서는, 기기의 접근성 설정).
- 허용 for every "allow".
- autostart → 자동 시작; auto-launch → 자동 실행 (the OPPO search word and the Huawei switch
  alike); launch → 실행 (앱 실행, 보조 실행).
- 앱 설정 for "app settings" and 앱의 시스템 설정 for "the app's system settings", as EN
  distinguishes them; 최근 앱 for Recents (AOSP's ko label).

**Typography.** 띄어쓰기 checked on all 15 (한 번, 탭한 다음, 탭한 후, 점 3개(⋮), 열 수 없습니다,
종료된 뒤, 끈 다음, 며칠 동안, 할 수 있는). 끌어내리세요 is one word (끌어내리다). Parentheses
attach to the preceding word (항목(…), 3개(⋮)). No NBSP, zero-width character or em dash.

### Verdict (round 1)

1 ⚠️ (one fix in two keys), 1 💬, 0 ❌. To apply: `keep_running_oppo_auto_launch_line` and
`keep_running_vivo_autostart_line` (the shared second sentence, ⚠️), then
`keep_running_xiaomi_autostart_line` (💬). The other 12 keys pass. One open label question, not a
finding: Xiaomi's per-app battery entry, 배터리 세이버 or 배터리 절약 (secondary sources only).

### Follow-up round 2 (2026-10-07), final review after applying round 1

Mechanical layer re-run: `python3 TOOLS/mech_check.py F2/keys2.txt ko` reports "checked 1 locales
x 15 keys; problems: 0", and `python3 scripts/l10n_diff.py --locale
app/src/main/res/values-ko/strings.xml` reports `values-ko missing=0 orphan=0 modified=0`, "in
sync". The file parses as XML; each of the 15 names occurs exactly once; the four removed keys
(`restricted_settings_title` / `_message`, `keep_running_huawei_close_after_lock_title` / `_line`)
are still gone. The only non-Hangul, non-ASCII glyphs in the 15 are “ ” (the addendum, the Huawei
line) and ⋮ (the addendum). **No 🛑 build-breaking issues.**

**Round-1 fixes:**
- `keep_running_oppo_auto_launch_line`, `keep_running_vivo_autostart_line` (⚠️, one fix in two keys):
  applied, byte-identical to the suggestion in both (…PlayTranslate를 중지하거나, 앱이 다시 시작하지
  못하게 할 수 있습니다.). A character diff against the first applied values (`F2/frag/ko.tsv`) shows only
  the inserted ", 앱이" in each. The first sentences are untouched, and the two second sentences are still
  byte-identical. Now that the second clause has its own subject, 중지하거나 can only coordinate at the top
  level: the phone may stop PlayTranslate, or keep the app from starting again, as EN says.
- `keep_running_xiaomi_autostart_line` (💬): applied, byte-identical (…Xiaomi가 앱을 다시 시작하지 못하게
  할 수 있습니다.). The diff shows only the inserted 앱을, the causee of the usual "keep X from" pattern
  (X를 ~지 못하게 하다). It takes 을 where OPPO and vivo take 이, and each is right: this line has no
  coordination for a subject to disambiguate.
- Nothing around the fixes broke. Both spans stay in all three lines, each followed by its right particle
  (에 on the first; 가 or 를 on the second). The other 12 keys are byte-identical to the values round 1
  reviewed. No other ko key moved: `git diff HEAD` shows only the first pass's keys and these 15, and none of
  `F2/keys-extra-f2.txt` changed in ko. Each of the 15 still sits between its English neighbours. The titles
  above the three lines are unchanged (자동 시작 허용, 자동 실행 및 백그라운드 활동 허용, 자동 시작 및
  백그라운드 전력 사용 허용), and 허용하지 않으면 still picks up their 허용. The toast is unchanged and
  re-measures (`TOOLS/Wrap`, 14 sp) at 2 lines at 296 dp, broken at the sentence boundary (269 and 266 dp),
  and 2 lines at 320 dp; it is 538 dp in all.

#### Findings (round 2)

No new findings.

#### Verdict (round 2)

**PASS** (0 ❌, 0 ⚠️, 0 💬). All 15 strings were read again as sets, against the English and its comments:
- The addendum after each of its five hosts. After `accessibility_dialog_message` and
  `overlay_icon_a11y_required_message`, its 스위치 is the 사용 설정 switch their path ends on. After the three
  `a11y_required_*_message` and `keep_running_accessibility_line`, the switch is on the screen that the
  접근성 설정 열기 button or the card opens, as in EN. The steps read in order (한 번 탭한 다음, … 열고,
  … 탭한 후, … 선택하세요).
- Each card, title then line, as Xiaomi, Huawei, OPPO, vivo and Samsung users get them, then the generic
  battery, accessibility and tile cards.
- The stuck alert with and without the Xiaomi paragraph, whose two settings still repeat the two Xiaomi card
  titles.
- The toast, read over App info right after the tap, where 해당 화면 and 이 항목 point back at the card just
  tapped.

Particles: after PlayTranslate (vowel-final), 의, 가, 를 and 에 are right in the 13 keys that carry the name,
with none before 카드. Also right: Android가, Xiaomi가 (샤오미), Samsung은 (삼성), 앱이 / 앱을, “제한된 설정
허용”을, “자동 관리”를, “백그라운드에서 실행”을, 제한 없음으로 / 제한 없음을, 항목(…)을 and 절전 상태로.
Register: 합니다체 statements with ~하세요 steps throughout, and the two changed titles end in 허용 and 설정.
띄어쓰기 re-checked (한 번, 탭한 다음, 열 수 없습니다, 종료된 뒤, 못하게 할 수 있습니다, 며칠 동안).

Labels: AOSP ko 앱 정보, 제한된 설정 허용, 제한 없음 and the `high_power_prompt_title` wording match.
Samsung's official 배터리, 백그라운드 앱 사용 제한, 자동 절전 예외 앱 and 절전 상태 also match; they were not
re-fetched, since two earlier rounds read Samsung Korea's page. Huawei, OPPO and vivo stay plain-Korean
renderings, and each search word repeats its card title's noun.

Xiaomi is still unverified (known issue 2). Two Korean searches today found no Xiaomi Korea page; the only
Korean hit was the yellowit.co.kr article round 1 cited. mi.com/kr's copy of the Background autostart FAQ
(KA-507608) returned 403. So round 1's open question on the per-app battery entry (배터리 세이버 or 배터리
절약) stays open. It is still a label question, not a finding: the line's 배터리 항목, with 배터리 among its
alternatives, leads to the entry under either name.

No round-1 decision is disputed. Samsung은 and Xiaomi가 in Latin letters follow the file's spelling of brand
names (Android, Google Play); 삼성 / 샤오미 would make these two the only transliterated brands.

## Delta review 2026-10-14 (Bilibili Index-Translate: 3 keys)

Mechanical layer: `python3 scripts/l10n_diff.py --locale app/src/main/res/values-ko/strings.xml` reports `values-ko missing=0 orphan=0 modified=0`, "in sync". The three new names are each present once and are the file's only change (`git diff`). The delta has no `<xliff:g>`, placeholders or markup, no unescaped `'`/`"`, no dashes, no odd or double spaces, and is NFC. **No 🛑 build-breaking issues.**

No findings.

Clean areas: Render code read first. The note is `tvProviderNote` (13 sp, no line cap), shown where the key section would be. The picker and the remove alert switch to `_keyless` when `account.requiresKey` is false (Lingva, Index-Translate). **`llm_backend_index_translate_note`** has all four English facts. 「사용 한도는 공개되어 있지 않습니다」 keeps "publishes no usage limits" and does not say there are none. 한도 is the error pill's word (`translation_error_daily_quota` 일일 한도), API 키 is `llm_backend_api_key_label`, and 「캡처된 텍스트」 is `tr_service_order_footer`'s own phrase. Particles after the fixed name are direct, per the rule: Bilibili에서 is the operator as subject, and Bilibili로 takes 로 because 빌리빌리 ends in a vowel. Every sentence is 합니다체, and 띄어쓰기 is right (사용 한도는, 번역을 위해). **`llm_model_picker_fetch_failed_keyless`** matches its sibling except for the middle clause. 「다시 시도하거나」 is `update_error_incomplete`'s construction. 나중에 renders "later" and differs, correctly, from `anki_models_unavailable`'s 잠시 후, whose English is "in a moment". “직접 입력…”으로 is `llm_backend_model_custom_entry` in the same quotes, with 으로 after the consonant-final 력, as in the sibling. **`tr_service_remove_message_keyless`** is its sibling without the key clause. Read with the title 「Bilibili Index-Translate을(를) 제거하시겠습니까?」 and the 제거 button, the alert uses one verb, and remove (제거) stays distinct from delete (삭제), as the sibling keeps it.

### Disposition (2026-10-14)

No findings; nothing to apply.

## Delta review 2026-10-27 (PlayTranslate Cloud: 24 keys; plus the owed review of 15 keys localized outside the sync)

Mechanical layer: `python3 SP/mechcheck.py <the 39 keys>` reports `39 keys x 13 locales: 0 problems`, so no `ko:` line (every name present; `<xliff:g>` spans byte-identical to EN; placeholder, `<b>`/`\n`/`\{ \}`/entity counts match; no raw `'`/`"`, no stray or double space; the file parses); `python3 scripts/l10n_diff.py --locale app/src/main/res/values-ko/strings.xml` reports `values-ko missing=0 orphan=0 modified=0`, "in sync". **No 🛑 build-breaking issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| load_more_count | 💬 | `더 불러오기 (<xliff:g id="count" example="2">%1$d</xliff:g>)` | `더 불러오기(<xliff:g id="count" example="2">%1$d</xliff:g>)` | The file attaches an opening parenthesis to the word before it: this delta's `pt_cloud_status_other` 예기치 않은 응답(500), and `translation_error_rejected_code` 요청 거부됨(HTTP 404) and `service_account_required_free` 계정 필요(무료 요금제 있음). An earlier ko review recorded that convention ("no space before an opening parenthesis, consistent with the committed file"), and it is the 한글 맞춤법 rule. Apart from the Anki marker labels' literal "(x)", this is the only Hangul word followed by a spaced parenthesis. The row (13 sp, one line, centred) fits either way. |

### Clean areas (checked, no findings)

**Render code read first.** The error pill (`TranslationErrorPills`) is 14 sp, `maxLines=2`, ellipsized. On the PlayTranslate Cloud page, both switches are `settings_row_switch` rows (15 sp title, 13 sp subtitle, no line cap), dimmed until a key is saved. The key label sits over a 13 sp monospace single-line EditText whose hint is `pt_cloud_key_hint`. The status row puts the title (weight 1) beside a wrap-content value; the value reads 미확인 from the layout and switches to 확인 중 as soon as `onResume` starts the check. The Settings hub cloud cell's summary is `singleLine` + `ellipsize=end` at 13 sp, about 216 dp of text on a 360 dp phone. The Capture & overlay cloud row's subtitle wraps. On the Translation services page, the cloud row's status line (`tvRowSubtitle2`, wraps) is in the slot where store rows show 계정 필요. The two `floating_menu_pt_cloud_*` keys are only the strip's contentDescription; its visible text is the brand name. The toast is a `LENGTH_LONG` text toast over App info. Part B: `addGroupHeader` uppercases with `Locale.ROOT`, which does nothing to Hangul. `anki_screenshot_crop` is the crop button's contentDescription; the crop page's title sits on a header the page hides. The crop pill is one line (`isSingleLine`, `ellipsize=END`). The thinking switch row and the levels row never show together. The load-more row is 13 sp, `maxLines=1`, and shows 검색 중… while loading.

**Error pill.** 「PlayTranslate Cloud: 중지됨」 has the family's half-width colon and space and its noun-form ending (서버 오류, 요청 거부됨, 연결할 수 없음). 중지됨 is the status row's own word, so the pill and the page its gear opens say the same thing. The same holds for 연결할 수 없음 and 예기치 않은 응답, which byte-match their pill siblings.

**Status row: 서비스 with each of its seven values.** The values are 실행 중 / 시작 중 / 중지됨 / 연결할 수 없음 / 예기치 않은 응답(500) / 확인 중 / 미확인, the usual Korean service-status words. 확인 중 matches the framework (`ext_media_status_checking` 확인 중…) and the file. 중지됨 keeps 중지, the file's word for "stop" (사용 중지, 자동 번역 시작/중지).

**The two switches as a pair.** 「화면 텍스트 인식」 / 「텍스트 번역」 are parallel nouns. 텍스트 인식 is the file's OCR term (`settings_header_ocr` 텍스트 인식(OCR), `status_ocr`), and it avoids 화면 읽기, which suggests a screen reader. Both subtitles are 합니다체 (실행합니다, 쓰입니다, 선택됩니다), and 기기 means "device" here as everywhere in the file.

**Key.** 클라이언트 키 is spaced like API 키 (`llm_backend_api_key_label`). 붙여넣으세요 is `hint_deepl_key`'s verb, and 발급받은 is the usual way to say a key was issued to you.

**Hub digests.** 꺼짐 matches `settings_cell_history_summary_off`. 번역만 사용 and 서버급 OCR만 사용 are parallel, and 서버급 OCR 및 번역 uses 및 as a terse summary should. All three fit far inside 216 dp on one line: the tool gives 60 to 102 dp, and even at one em per syllable none passes 150 dp. 서버급 is an established Korean collocation (서버급 CPU, 서버급 성능), used for "Server-grade" in all three places, and the switch's subtitle spells out the server (서버 GPU에서).

**Marketing lines.** They read as Korean copy. 「서버급 OCR, 기기 부하 없음」 has the clipped noun-ending shape (개조식) of the engine notes under it (게임에 가장 적합, 단어 검색이 가장 정확; 작은 글자도 인식, 속도는 느림). 「최고의 유료 번역 모델 포함」 has the noun ending of 계정 필요, which it replaces, and 포함 renders "bundled in" in both translate lines.

**Floating strip.** 사용 가능 / 사용 불가 pair with `backend_status_unavailable_default` 사용 불가 (the framework's `media_route_status_available` is 사용 가능).

**Toast.** 「해당 화면을 열지 못했습니다. 대신 휴대전화 설정에서 이 항목을 검색하세요.」 says "couldn't open" (열지 못했습니다), as the reworded English does; the old 이 휴대전화에서는 … 열 수 없습니다 said the screen cannot be opened on this phone. It keeps the reviewed 해당 화면, 이 항목 and 휴대전화 설정. It takes 2 lines at 296 and at 320 dp: the tool gives 415 dp in all, and a one-em-per-syllable hand count gives 271 dp, then 195 dp, at 296 dp.

**Rest of Part B.** 활용 and 격변화 are the standard grammar terms (스페인어 동사 활용, 독일어 명사 격변화). 어형 (as in 어형 변화) is a correct header over a list of inflected forms. 스크린샷 자르기 uses the file's ~기 title form. 자르기 is also the file's word for audio trimming (`anki_game_audio_cell_untrimmed`), which Korean uses for both, and the two sit on different cells. The crop pill has `region_overlay_drag_instruction`'s shape (가장자리를 드래그하여 … ~하세요). It measures 241 dp with the tool and about 275 dp at one em per syllable, so it fits the dialog's 296 dp in portrait. In the workspace card on a 360 dp portrait screen (272 dp) it comes within a few dp of the edge, inside measurement noise, so it is not flagged. 추론 모드 and 추론 수준 share 추론, as both comments require. That is the usual Korean word for model reasoning (추론 모델), and the subtitles use the same word, so the page has one term throughout. The segments 꺼짐 / 최소 / 낮음 / 보통 / 높음 are two syllables each, and 꺼짐 is the file's word for Off.

### Korean particle and spacing appendix

- After Latin acronyms: OCR을 (ㄹ-final 오시알, like the file's OCR은 in `ocr_picker_message`), and OCR만 and GPU에서, which do not alternate.
- After placeholders: none. The three service-name keys use 「%1$s: …」, and the HTTP code and the count sit in parentheses with no particle.
- Other contact points: 모델이 (ㄹ-final), 키를, 화면을, 항목을, 스크린샷을 (ㅅ-final), 가장자리를, 성능은, 게임에, 내용도, 작업마다, 번역만, 설정에서, 높을수록.
- 띄어쓰기: the dependent noun 중 is spaced (실행 중, 시작 중, 확인 중); 사용 가능 / 사용 불가; the suffixes in 서버급 and 발급받은 are attached; also 붙여넣으세요, 열지 못했습니다, 답하기 전에, 더 불러오기.
- Parentheses: attached in 예기치 않은 응답(500); spaced in 더 불러오기 (2), the one finding.
- Register: every sentence value is 합니다체 (both cloud subtitles, the toast, both LLM subtitles), and the hint and the crop pill are polite ~하세요 requests. Titles, labels, digests and statuses are nouns or ~기 forms. No 해요체, and no 당신.
- Glyphs: ASCII punctuation only, with no NBSP, zero-width character or dash; all values are NFC, and each key sits between its English neighbours.
- Out of scope (code, not this file): the cooldown line under the status row takes its description from an English constant (`PtCloudErrors` "Not running", through `cooldownLine`), so it can read "Not running · 15:42에 재시도" right under 중지됨. Every service's cooldown line works the same way.

### Disposition (2026-10-27)

The one 💬 is applied: `load_more_count` 「더 불러오기(…)」, with the parenthesis attached as elsewhere in the file. The cooldown line's English description is a code finding outside the delta, verified in code; reported to the developer, not fixed in this sync.

### Round 2 (2026-10-27), final review after applying round 1

Mechanical layer: `python3 SP/mechcheck.py <the 39 keys>` reports `39 keys x 13 locales: 0 problems`, so no `ko:` line; `python3 scripts/l10n_diff.py --locale app/src/main/res/values-ko/strings.xml` reports `values-ko missing=0 orphan=0 modified=0`, "in sync". **No 🛑 build-breaking issues.**

Round-1 changes checked (`git diff` shows exactly this one plus the 24 Part A keys; those 24 are byte-identical to the drafted values round 1 reviewed, and the other 14 Part B values to HEAD):
- `load_more_count` 「더 불러오기(…)」: confirmed, byte-identical to the suggestion. The convention it follows holds: in the file, 63 opening parentheses sit directly after a Hangul word, and the 4 spaced ones are the Anki marker labels' literal "(x)". The value is 79 dp at 13 sp in the single-line, centred row of a lens card about 306 dp wide (min(85% of the screen, 380 dp)). The loading text 검색 중… is unchanged.

#### Findings (round 2)

No findings.

Fresh read of all 39 by surface, against the file:
- Error pill: 「PlayTranslate Cloud: 중지됨」 keeps the family's ASCII colon and space and its noun ending, and uses the status row's word.
- Cloud page: 「화면 텍스트 인식」 / 「텍스트 번역」 pair as nouns, 텍스트 인식 being the file's OCR term. Both subtitles are 합니다체 (실행합니다, 쓰입니다, 선택됩니다). 클라이언트 키 is spaced like API 키, and 「발급받은 키를 붙여넣으세요」 shares `hint_deepl_key`'s verb (150 dp in the 280 dp field). 서비스 takes 실행 중 / 시작 중 / 중지됨 / 연결할 수 없음 / 예기치 않은 응답(500) / 확인 중 / 미확인.
- Hub: 꺼짐, 번역만 사용, 서버급 OCR 및 번역 and 서버급 OCR만 사용 run 24 to 107 dp, each on one line in the ~216 dp summary.
- Capture & overlay: 「서버급 OCR, 기기 부하 없음」 has the engine notes' clipped shape. Floating strip: 사용 가능 / 사용 불가 after ": ".
- Toast: 438 dp, two lines at 296 dp whether Hangul breaks between syllables (295 | 143 dp) or only at spaces (253 | 182 dp), and at 320 dp.
- Part B: 활용 / 격변화 / 어형. 어형 stands: it is a correct one-noun header over inflected forms (as in 어형 변화), and 변화형 would only be an equal alternative, so ja's 語形 → 変化形 change does not carry over. 스크린샷 자르기; the pill has `region_overlay_drag_instruction`'s 가장자리를 드래그하여 … ~하세요 shape. 추론 모드 / 추론 수준 share 추론, which both subtitles use too. Under a settings title, 「…얼마나 추론할지 정합니다」 reads as what the row sets, the usual Korean pattern for a setting's description (cf. …할지 설정합니다), not as "the model decides". The segments 꺼짐 / 최소 / 낮음 / 보통 / 높음 are two syllables each.
- Width correction, with Android's own fonts (Noto Sans CJK KR, the ttc face `fonts.xml` gives ko, and Roboto, both from Robolectric's runtime jar): a Hangul syllable advances 0.92 em, not one em. The crop pill is therefore 255 dp at 14 sp, not round 1's ~275 dp. It fits the 272 dp workspace-card pill on a 360 dp portrait phone with 17 dp to spare, so round 1's "within a few dp" doubt is gone.
- Particles: OCR을 (ㄹ-final 오시알, as the file's OCR은 in `ocr_picker_message`), GPU에서 and OCR만 (invariant), 모델이, 키를, 화면을, 항목을, 스크린샷을, 가장자리를, 성능은, 토큰으로. No particle follows a placeholder: the three service-name keys use ": ", and the code and the count sit in parentheses. 띄어쓰기: 실행 중 / 시작 중 / 확인 중 (the dependent noun spaced), 사용 가능 / 사용 불가 and 연결할 수 없음, with 서버급, 번역만, 발급받은 and 높을수록 attached. Parentheses are attached in 응답(500) and 불러오기(2), as the file does.
- Register and form: 합니다체 statements, ~하세요 requests (the hint, the toast, the crop pill), and nouns for titles and statuses; no 해요체 statement and no 당신. Each key sits between its English neighbours, with no duplicate names.
- Not re-raised: the cooldown line's English description (`PtCloudErrors`), a code finding the Disposition recorded.

#### Verdict (round 2)

**PASS.** 0 ❌, 0 ⚠️, 0 💬. The one round-1 change landed byte-exact, matches the Disposition, and follows the file's parenthesis rule. Nothing is open in the ko translation. Outside it, the cooldown line's English description stays with the developer.

## Delta review 2026-11-16 (Ask and word explain, voice service, imported recordings, PlayTranslate Cloud account, Anki notes, Japanese part-of-speech labels: 206 new keys and 7 changed)

Mechanical layer: `mech_check.py --locale ko --aapt2` -> 213 keys checked, 0 errors, 1 warning (`pt_cloud_email_hint` identical to English: `name@example.com`, a sample address, correct to keep), aapt2 ok; `l10n_diff.py` against `l10n-sync` -> missing=0 orphan=0 modified=7 (the 7 MODIFIED of this delta, each already carrying the new English meaning). **No 🛑 issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| pt_cloud_join_nudge_trial | ⚠️ | 체험 기간이 끝난 후에도 <xliff:g id="service" example="PlayTranslate Cloud">%1$s</xliff:g>을(를) 계속 사용하려면 Ko-fi 멤버십을 추가하세요. | 체험 기간이 끝난 후에도 <xliff:g id="service" example="PlayTranslate Cloud">%1$s</xliff:g>을(를) 계속 사용하려면 Ko-fi 멤버십에 가입하세요. | "Add a membership" calqued: 멤버십을 추가하다 is not how Korean speaks of taking out a paid membership (it is 멤버십에 가입하다, as YouTube's channel memberships say), and in Korea "멤버십 추가" is the wallet action of adding a loyalty card. 가입 also lines the card up with its own button 「… 가입하기」 and 「이미 가입하셨나요?」. |
| pt_cloud_join_nudge_lapsed | ⚠️ | 이 기능들을 다시 켜려면 Ko-fi 멤버십을 추가하세요. | 이 기능들을 다시 켜려면 Ko-fi 멤버십에 가입하세요. | The same calque on the lapsed card, above the same Join button; same fix so both cards say one thing. |
| ask_no_llm_message | 💬 | 질문하면 이 문장에 관한 질문이 AI 모델에 전송됩니다. 번역 서비스에서 온라인 AI 서비스를 추가하거나 온디바이스 모델을 사용 설정하세요. | 질문 기능은 이 문장에 관한 질문을 AI 모델에 보냅니다. 번역 서비스에서 온라인 AI 서비스를 추가하거나 온디바이스 모델을 사용 설정하세요. | 질문하면 … 질문이 says 질문 twice in one clause. English names the section ("Ask sends…"), and 질문 기능 does that with the header's own word 질문; the second sentence and the 번역 서비스 cross-reference stay as they are. |
| pt_cloud_code_invalid | 💬 | 코드가 작동하지 않았습니다. 잘못 입력했거나 만료되었을 수 있습니다. 코드를 확인하거나 새 코드를 보내세요. | 유효하지 않은 코드입니다. 잘못 입력했거나 만료되었을 수 있습니다. 코드를 확인하거나 새 코드를 보내세요. | 코드가 작동하지 않았습니다 is a word-for-word "didn't work". Korean sign-in screens say a code is 유효하지 않다, which is also the word `pt_cloud_code_sent_to` (유효합니다) and `pt_cloud_verify_offline` (아직 유효하니) use for the same code. |
| voice_service_issue_header_not_ascii | 💬 | API 키에 보낼 수 없는 문자가 있습니다. 공백이나 줄바꿈 없이 다시 붙여 넣으세요. | API 키에 보낼 수 없는 문자가 있습니다. 공백이나 줄바꿈 없이 다시 붙여넣으세요. | The file writes "paste" as one word: `hint_deepl_key` 붙여넣으세요 and `image_import_paste_image` 붙여넣기, which is also Android's own Korean menu word. Both spellings are correct; this one is the file's. |
| pos_zuru_verb | 💬 | ずる 동사 | ずる동사 | Consistency on the POS line: every class named by a kana ending is attached (い형용사, な형용사, の형용사, たる형용사, と부사), and ずる is the only one spaced. The spaced ones are those named by a class word (5단 동사, サ변 동사, ク활용 형용사), so either keep that split or leave it; the attached form follows the kana-ending pattern. |

### Clean areas (checked, no findings)

**Ask section and the word page's "In this sentence" group.** The header 질문 sits with the other section names 원문 / 번역 / 단어 as a bare noun, and `cd_toggle_ask_visibility` 질문 표시 전환 follows 번역 표시 전환 / 단어 표시 전환 exactly. `ask_question_hint` 질문을 직접 입력하세요… measures 170.4 dp at 16 sp (Noto Sans CJK, against 172.1 dp for the English); the field gets the card width less 16 + 4 dp padding and the 36 dp send button, so it fits whole at 360 dp. The status family reads as one: 질문하는 중… / Gemini에 질문하는 중… (에 is invariant, and right for an inanimate service), `ask_answered_by` 「%1$s 답변」 built like `translation_source_label` 「%1$s 번역」, `ask_answer_cut` 이 답변은 길이 제한에 도달하여 중간에 잘렸습니다, `ask_out_of_scope` with 은(는), `ask_failed` 답변을 받지 못했습니다 followed by the pill's reason line, `ask_retry` 다시 시도 = `update_error_retry`. The spoiler line keeps ⚠ and says the hidden translation may show (숨겨 둔 번역 내용이 드러날 수 있습니다). The preset chip 문법 분석 is 46.8 dp at 12 sp medium in a one-line chip (the English is 112.9 dp). `cd_word_explain` 이 문장에서의 쓰임 설명, `word_explain_title` 이 문장에서의 쓰임 (row title and group header) and the row `word_explain_ask` 이 단어의 쓰임 설명하기 use one noun, 쓰임; `cd_ask_close` 답변 닫기 also works for the X on a word row's answer and on the group. The alert as a set: the title 질문하려면 AI 모델이 필요합니다 (the file also has sentence titles, e.g. `accessibility_dialog_title`), the body (one 💬 above) and the buttons 번역 서비스 + 취소; 번역 서비스 in the body and on the button byte-match `settings_cell_translation_services`.

**Word list, definitions, POS labels.** `section_words_count` 단어 · 6 and `dictionary_title_builtin` 내장 사전 (the term `yomitan_single_dict_subtitle` already uses for the built-in dictionary) are short, and in the WebView title neither needs the capitals the comment mentions. `definitions_need_webview` keeps the name Android System WebView with 가 (read as 웹뷰, vowel-final); I could not check here whether a Korean device labels the app "Android 시스템 WebView", so this is not raised. POS: no label holds ·, ・ or /; 타동사 / 자동사, 1단 / 5단 / 2단 / 4단 동사, サ변 / カ변 / ナ변 / ラ변 동사 (サ행·カ행 변격, as Korean grammars of Japanese shorten them), 문어 サ변 동사 for the classical す verbs, い / な / の / たる형용사, ク활용 / シク활용 형용사 and ナリ활용 형용동사 (the classical-grammar names: ナリ活用 belongs to the 형용동사, so 형용동사 is right there even beside な형용사), 연체사 (連体詞), と부사, 계사 (繫辭, the copula), 미분류. The (특수) / (불규칙) suffixes attach to the word before them, as the file's parentheses do. These are the terms Korean grammars of Japanese use. Where none is settled (ずる), the kana stays, as the comment allows. Read as a line: 명사 · サ변 동사 · 타동사.

**Anki.** User's own note = 메모, kept apart from Anki's note object 노트 (`anki_first_field_unmapped`). The header `anki_group_notes`, the picker option `anki_content_notes` and the alert body's “메모” are one word, as the comments require. The alert as a set: 메모를 넣을 필드가 없음 / … 메모 없이 카드를 저장하시겠습니까? / 그래도 저장 (= `llm_prompt_save_anyway`) + 취소. The Yomitan rows follow the existing desc style (Lapis의 “PitchPosition”… 에 사용합니다): 정의(Yomitan 형식), 주 사전(Yomitan 형식), Yomitan이 (fixed brand, ㄴ-final), Lapis의, 내 사전 순서 (the file's 내 convention). Field names Glossary / MainDefinition are quoted as written. `anki_added_voice_fell_back` matches the sibling toasts' 「Anki에 추가됨(…)」 shape, and its 음성 서비스 is `audio_source_voice_service_name`.

**Capture overlay and icon actions.** 정의 and 없음 fit the four-segment chooser beside 번역 / 후리가나 / 병음. `capture_overlay_pill_collapsed_cd` 오버레이: %1$s. 탭하여 변경하세요. reads correctly with each mode name dropped in, including 오버레이: 없음. `icon_action_tap_to_lookup` 탭하여 단어 검색 켜기 sits with the other action titles (빠른 메뉴 열기, 화면 캡처, 자동 번역 시작/중지), takes 단어 검색 from `onboarding_a11y_row_lookup_title`, and works as the Hotkeys row and dialog title.

**PlayTranslate Cloud.** Read as state families across the pill, the hub digest and the page:
- trial: 「%s까지 무료 체험」 on the hub and the card.
- trial ended: 무료 체험 종료 on the pill; 체험 기간 종료 on the hub and the card, and 「11월 3일에 체험 기간 종료」. The English differs the same way ("Free trial ended" / "Trial ended").
- inactive: 멤버십 비활성 on the pill and the hub, 「11월 3일부터 멤버십 비활성」 and 활성 멤버십 없음 on the card.
- terms: 약관 미동의 on the pill, the hub and the notice card.
- closed: 서비스 종료 on the pill, 종료됨 as the status, and 「… 서비스가 종료되었습니다」.

Each state reads as one state, and the states stay apart: 체험 기간 종료 and 서비스 종료 have different nouns, and 중지됨 (not running) is distinct from 일시 중지됩니다 (paused for terms). The pills are noun-final like the existing ones (크레딧 소진, 일일 한도 도달). With "PlayTranslate Cloud: " they measure 199 to 215 dp at 14 sp, against 256 to 262 dp for the English, so no pill is longer than its English. The toolbar titles at Material 3 TitleLarge (22 sp, contentInsetStartWithNavigation 0): 이용약관 및 개인정보처리방침 is 273.0 dp and PlayTranslate Cloud(알파) is 251.5 dp. The English alpha title is 272.8 dp, so the terms title is as wide as an English title that already ships, and both fit after the 56 dp navigation button at 360 dp. `pt_cloud_agree_terms` filled in reads 이용약관 및 개인정보처리방침에 동의합니다, the link byte-matching `pt_cloud_terms_title`, in a row that wraps (no maxLines). The other page strings read naturally in 합니다체: sign-in, code, the eleven notices, sign-out (title, message, 로그아웃), join pending (이미 가입하셨나요? 반영되기까지 몇 초 걸릴 수 있습니다), the terms notices, the privacy notes, and the closed card. The Try for Free button 「PlayTranslate Cloud 무료 체험하기」 is 193.7 dp at 13 sp, shorter than the English, on a full-width button. The 7 MODIFIED keys: the old meanings are gone (화면 텍스트 인식 / 텍스트 번역 / 기기 성능은 모두 게임에 쓰입니다), and the new title, subtitle and 프리미엄 번역 match the page's 서버급 / 이미지 처리 vocabulary. "AI" is one Latin word on the chip, in 고급 AI 설정, in the two AI 번역기 subtitles, and in AI 모델 / AI 서비스. Only the debug row keeps LLM.

**Voice service.** Text-to-speech page rows: 음성 서비스 연결 with 내 API 키로 온라인 AI 음성 사용, 서비스 설정, 음성 없음, and 텍스트 음성 변환 엔진 없음 (the engine term of `tts_no_engine_dialog_message`). The group name 음성 서비스 does not collide with the device voices' 온라인 / 오프라인. Service page: 서비스 / OpenAI 호환 / ElevenLabs 호환, 요청 URL, API 키 (= `llm_backend_api_key_label`), 모델 with the value 선택, 음성 지시문 (지시문 as in the system-prompt subtitle), 고급, 요청. The legend keeps all eight tokens byte-exact ({text} {voice} {model} {instructions} {speed} {language} {language_name} {key}), with no particle on {key}. Alerts as sets: the remove title, message and 서비스 제거 button; Can't save yet with the five issue lines; the unchecked, model-not-listed and voices-not-taken alerts, each with 그래도 저장 + 취소; the key-not-stored message. Cross-references byte-match: “모델” (`voice_service_row_model`) in two alerts, 서비스 설정 (`voice_service_settings_row`), 취소 (`btn_cancel`). The failure lines read as one family of past-tense statements about 서비스 (거부했습니다, 응답하지 않았습니다, 연결할 수 없습니다, 오류가 발생했습니다(HTTP 503)), and `_rejected_asked` reads correctly under the HTTP line with Coral and gpt-4o-mini-tts dropped in.

**Imported recordings.** No string names a language, the file's community name or a website. 「이 파일은 직접 구해야 합니다」 carries "source it yourself". Load is 불러오다 (row, progress title, digest, failure title), kept apart from the group header's 가져온 녹음, as English keeps Load apart from Imported. Progress: 「5.8 GB 중 1.2 GB 복사됨」, mapped correctly (%2$s total first, as `install_downloading_definitions_with_bytes` does), then 파일 확인 중…. Remove is 제거 for the button, title and cd, and the file is 삭제 in the message, as English separates remove and delete. Failure lines: not-a-database, invalid format with the English reason in parentheses, 「전체 5.8 GB 중 2.1 GB뿐입니다」 (have and expected mapped correctly), the copy failure, and 「이 파일을 읽지 못했습니다: …」 with the system's English after the colon.

### Source-side notes

- `voice_service_failed_title` "The voice service did not answer" titles every voice-service failure (`showVoiceServiceFailure`, `VoiceServiceUi.kt`), and most of the bodies under it say the service did answer: refused the API key, rate limit used up, a server error with an HTTP status, refused the request, answered with no usable audio. `voice_service_failure_no_request` says no request was even sent. Every locale carries this contradiction faithfully. A neutral title ("The voice service failed" / "Couldn't use the voice service") would fit every body.

### Korean appendix

- **After variable placeholders**, the combined forms are used everywhere a particle depends on the final sound: 은(는) ×2 (`ask_out_of_scope`, `pt_cloud_intro`), 을(를) ×2 (`pt_cloud_terms_pending`, `pt_cloud_join_nudge_trial`), 이(가) ×3 (`pt_cloud_signin_offline_new`, `pt_cloud_verify_offline`, `voice_service_model_not_listed_message`), (으)로 ×2 (`pt_cloud_code_sent_to`, `pt_cloud_join_email_hint`). The other contact points take invariant particles: 에 (`ask_status_asking`, `pt_cloud_signin_unreachable`, `pt_cloud_agree_terms`, `pt_cloud_trial_ended_on`), 에서 (`pt_cloud_sign_out_title`), 까지 ×3, 부터, 뿐입니다 (`local_audio_error_incomplete`), and 입니다 after the model id (copula, either final). Five strings avoid a particle by adding a head noun: 「%1$s 모델은」, 「%1$s 서비스가」, 「%1$s 무료 체험하기」, 「%1$s 가입하기」, 「%1$s 계속 사용하기」.
- **After fixed names**, direct particles: Yomitan이 (ㄴ-final) and Yomitan용으로, Lapis의, Anki에, WebView가 (웹뷰, vowel-final), and PlayTranslate 지원팀에.
- **After literal tokens** (not runtime variables, so fixed particles are right): {text}가 and {text}와 (read 텍스트, vowel-final), {instructions}는 (read 인스트럭션스, vowel-final). {key} takes no particle.
- **Dates and times** dropped in as Korean formats them: 「11월 3일 오후 3:42까지 무료 체험」, 「오후 3:42까지 무료 체험」 (hub, same day), 「2025년 11월 3일에 체험 기간 종료」, 「12월 5일 오후 3:42까지 멤버십 이용」. All read naturally.
- **Plural**: `pt_cloud_code_sent_to` has `other` only, the Korean CLDR set; 「10분 동안 유효합니다」 has no counter problem at 1.
- **Register**: 합니다체 in bodies; -시- appears only in questions to the user (가입하셨나요?, 저장하시겠습니까?, 제거하시겠습니까?, 로그아웃하시겠습니까?), as in the file's existing confirmations. Titles and toasts that are noun-final (~음 / ~됨 / ~없음) follow the file's own split.
- **띄어쓰기**: 질문하는 중, 불러오는 중, 확인 중, 이용 중 (dependent noun spaced); 1분 후에; 한 줄에 하나씩; 서버급 attached. Opening parentheses attach to the word before them (Cloud(알파), 음성 ID(한 줄에 하나씩), 발생했습니다(HTTP 503)), per the file's rule. Two 💬 above cover the only exceptions found: 붙여 넣으세요 and ずる 동사.
- **Correction to this section's mechanical line:** the value of `pt_cloud_email_hint` is `you@example.com` (identical in English and Korean), not `name@example.com` as written above; the warning's judgment stands.

### Disposition (2026-11-16)

All 6 findings applied byte-exact from the table (2 ⚠️: `pt_cloud_join_nudge_trial`, `pt_cloud_join_nudge_lapsed`; 4 💬: `ask_no_llm_message`, `pt_cloud_code_invalid`, `voice_service_issue_header_not_ascii`, `pos_zuru_verb`). After applying: mech_check 213 keys, 0 errors (the email hint warning stands), aapt2 ok; only delta keys changed. The source-side note on `voice_service_failed_title` is reported to the developer, not fixed here.

### Round 2 (2026-11-16), final review after applying round 1

Mechanical layer: `mech_check.py --locale ko --aapt2` -> `ko: 213 keys checked, 0 errors, 1 warnings, aapt2 ok` (the warning is `pt_cloud_email_hint` identical to English, `you@example.com`, correct to keep); `l10n_diff.py` against `git show l10n-sync:…/values/strings.xml` -> `values-ko   missing=0  orphan=0  modified=7` (the 7 changed keys, each already carrying the new English meaning); README `readme_l10n_check.py ko` -> `[PASS] ko -> readme/README.ko.md`.

Round-1 changes checked (each value compared byte for byte with the round-1 table's `suggested` cell by script; all six match, and no old value survives in the file):
- `pt_cloud_join_nudge_trial`: landed. Neighbours agree: the Join button 「%1$s 가입하기」 and `pt_cloud_join_pending` 이미 가입하셨나요? now say the same verb; `pt_cloud_join_email_hint` keeps 구독 for "Subscribe", as English keeps the two words apart.
- `pt_cloud_join_nudge_lapsed`: landed; both nudge cards now say 「Ko-fi 멤버십에 가입하세요」.
- `ask_no_llm_message`: landed; 질문 기능 uses the header's word, 번역 서비스 still byte-matches `settings_cell_translation_services` and the button `ask_no_llm_open_services`. No other string quoted the old body.
- `pt_cloud_code_invalid`: landed; 유효하지 않은 matches 유효합니다 (`pt_cloud_code_sent_to`) and 유효하니 (`pt_cloud_verify_offline`), and 새 코드를 보내세요 still names the 새 코드 보내기 button as prose.
- `voice_service_issue_header_not_ascii`: landed; the file now has one spelling, 붙여넣- (`hint_deepl_key`, `image_import_paste_image`), and no 붙여 넣 remains anywhere.
- `pos_zuru_verb`: landed; ずる동사 now attaches like the other kana-named classes (い형용사, な형용사, の형용사, たる형용사, と부사), while the class-word names (5단 동사, サ변 동사, ク활용 형용사) stay spaced.

#### Findings (round 2)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| icon_action_tap_to_lookup | ⚠️ | 탭하여 단어 검색 켜기 | 탭으로 단어 검색 켜기 | Wrong on screen, though fine on its own. `HoldAction.TAP_TO_LOOKUP` is offered on every language (`IconGestureBindings.kt` :103/:117), and `IconGesturesSettingsActivity.renderSection` draws it as a choice row under the 길게 누르기 header. In this file 탭하여 always means "tap to …" for the gesture being made: all 9 other uses are instructions (`notif_text`, `capture_overlay_pill_collapsed_cd`, `tts_no_engine_row_subtitle`, …), and two are the Hotkeys page's own row titles 탭하여 화면 캡처 / 탭하여 자동 번역 시작/중지 ("Tap to capture screen"). So under Hold the row reads "Tap to turn on word lookup", and none of the other Hold options names a gesture. 탭으로 단어 검색 makes "tap" the means of the mode ("look up words by tapping", as in 음성으로 검색), which is how English uses it in the mode name "tap-to-lookup". It still reads correctly as the Hotkeys row and dialog title, and 단어 검색 (`onboarding_a11y_row_lookup_title`) is kept. Both measure 143.2 dp at 16 sp; the choice row's title has no maxLines. Round 1 cleared this key against the Hotkeys page only. |

Fresh read of all 213 keys by screen, against the strings already on each screen:

**Ask section and the "In this sentence" group.** 질문 sits as a bare noun with 원문 / 번역 / 단어, and its eye toggle follows the sibling toggles. The status family (질문하는 중…, Gemini에 질문하는 중…, 「Gemini 답변」 built like 「%1$s 번역」), the cut-off line, the spoiler line with ⚠, the out-of-scope line with 은(는), 답변을 받지 못했습니다 and 다시 시도 (= `update_error_retry`) all read naturally. I read the alert as one unit: its sentence title, the body as applied, and the buttons 번역 서비스 + 취소. 쓰임 is the one noun across `cd_word_explain`, `word_explain_title` and `word_explain_ask`.

**Word list, definitions, POS.** 단어 · 6 and 내장 사전 fit. I read the POS line with real tags dropped in (명사 · サ변 동사 · 타동사, 5단 동사(특수) · 자동사). No label holds a separator. The labels use the Korean grammar terms for Japanese classes (1단/5단/2단/4단, サ변/カ변/ナ변/ラ변, ク활용/シク활용, ナリ활용 형용동사, 연체사, 계사, 미분류), in the register of the existing `pos_*` labels (명사, 조동사, 분류사).

**Anki.** 메모 (the user's note) stays apart from 노트 (Anki's note object). The header, the picker option and the alert's “메모” are one word. The alert reads as one unit with 그래도 저장 (= `llm_prompt_save_anyway`). The Yomitan option descriptions use the existing desc style with fixed particles after the brands (Yomitan이, Lapis의, Yomitan용으로). `anki_added_voice_fell_back` has the 「Anki에 추가됨(…)」 shape of its five sibling toasts.

**Capture overlay, icon actions, hotkeys.** 정의 / 없음 fit the four-segment chooser with 번역 / 후리가나 / 병음. 「오버레이: 없음. 탭하여 변경하세요.」 reads correctly with each mode name dropped in. The one finding is above.

**PlayTranslate Cloud.** I read each state family as a set across the pill, the hub digest and the card:
- trial: 「11월 3일까지 무료 체험」 / 「11월 3일 오후 3:42까지 무료 체험」;
- trial ended: 무료 체험 종료 / 체험 기간 종료 / 「11월 3일에 체험 기간 종료」;
- inactive: 멤버십 비활성 / 「11월 3일부터 멤버십 비활성」 / 활성 멤버십 없음;
- terms: 약관 미동의 everywhere;
- closed: 서비스 종료 / 종료됨 / 「… 서비스가 종료되었습니다」.

Different states keep different nouns. Particles after the service name and the email are combined forms (은(는), 을(를), 이(가), (으)로). `pt_cloud_agree_terms` with `pt_cloud_terms_link` filled in reads 이용약관 및 개인정보처리방침에 동의합니다, which byte-matches the page title. `pt_cloud_code_sent_to` has `other` only, the Korean CLDR set. The sign-in notices, sign-out confirmation, terms notices and privacy notes are consistent 합니다체, with -시- only in the questions. The 7 MODIFIED keys carry the new meanings. AI is one Latin word on the chip, the header, both AI 번역기 subtitles and the Ask alert, and LLM survives only in the debug row (`settings_debug_force_mmap_weights`) and in section-banner comments.

**Voice service.** The Text-to-speech page rows, the service page fields and 고급 / 요청 read naturally. The legend keeps all eight tokens byte-exact, with no particle on {key}. Fixed particles after literal tokens are correct ({text}가, {text}와, {instructions}는). I read each alert as title + body + buttons. The failure lines read as one family of past-tense statements. Cross-references byte-match: “모델” = `voice_service_row_model`, 서비스 설정 = `voice_service_settings_row`. 「요청에 지정된 음성은 Coral, 모델은 gpt-4o-mini-tts입니다」 reads correctly with real values dropped in. The title/body contradiction on `voice_service_failed_title` is round 1's source-side note, still with the developer.

**Imported recordings.** No string names a language, the file's community name or a website. The terms stay apart: 불러오다 (Load) vs 가져온 (Imported), and 제거 (Remove) vs 삭제 (deleted, in the message). I read the progress and failure lines with sizes dropped in: 「5.8 GB 중 1.2 GB 복사됨」 and 「전체 5.8 GB 중 2.1 GB뿐입니다」, with %1$s and %2$s mapped correctly in both. The cause and reason spans keep the system's English after the colon or inside the parentheses.

**README.** The diff of `readme/README.ko.md` is the one Bilibili Index-Translate line. Its link target is `https://github.com/bilibili/Index-Translate`, byte-identical to `README.md` line 185. The link text is unchanged, and "May be temporary" is carried as 한시적으로만 제공될 수 있음 inside the bullet's existing parenthesis.

#### Verdict (round 2)

**FAIL**: 🛑 0 / ❌ 0 / ⚠️ 1 / 💬 0. The one open ⚠️ is `icon_action_tap_to_lookup`: under the floating icon's Hold header it reads as "Tap to …". The suggested 탭으로 단어 검색 켜기 is a paste-in fix and changes no width. With it applied, the locale passes.

#### Disposition (round 2, 2026-11-16)

The open ⚠️ applied byte-exact at the developer's request: `icon_action_tap_to_lookup` 「탭으로 단어 검색 켜기」. With it no ⚠️ is open, so the locale passes. After applying: mech_check 0 errors, aapt2 ok, only delta keys changed, `:app:processDebugResources` green.

## Delta review 2026-11-23 (translation service picker, detached window, Auto Copy to Clipboard, text-to-speech auto-play, AI Voice Service: 27 new keys, 1 changed, 1 orphan removed)

Mechanical layer: `python3 mech_check.py ko` -> `ko: 28 keys checked, 0 problems, 0 warnings`; `l10n_diff.py --english-base en-base.xml` -> `values-ko   missing=0  orphan=0  modified=1` (the one MODIFIED, `audio_source_voice_service_name`, listed by design; loc 「AI 음성 서비스」 carries the new meaning). `git diff` of the file holds the 27 inserted keys, the changed value and the removed `tts_voices_section_header`, nothing else. The single placeholder span is byte-identical to English; ⋯ is U+22EF in both files; no em or en dash, double space or stray edge space in any delta value. **No 🛑 issues.**

### Findings

None.

### Clean areas (checked, no findings)

**Translation service picker, read as one alert.** Title 번역 서비스 선택 is built as 「OCR 도구 선택」 with 번역 서비스 (= `settings_cell_translation_services`), and `cd_choose_translation_service` repeats it, as `cd_choose_ocr` repeats the OCR title; TalkBack reads 「DeepL 번역」 then 「번역 서비스 선택」. The message 「선택한 서비스로 이 텍스트만 다시 번역합니다. 설정은 그대로 유지됩니다.」 carries both facts (만 for "only this text", and the settings left alone, which tells it apart from the OCR picker whose pick is remembered) and names nothing that could be read as the footer button. Under it the existing headers 온라인 번역 / 오프라인 번역, then the footer 번역 서비스 + 취소. The failure alert as a set: 번역할 수 없음 (byte-matches `anki_translation_error` and `hold_translation_failed`, and the file already titles alerts with noun-final ~수 없음: 아직 저장할 수 없음, 키를 확인할 수 없음), the body 「%1$s이(가) 이 텍스트를 번역하지 못했습니다.」, and 확인. Read with real values: Firefox Translations이(가), DeepL이(가), Gemini이(가), ML Kit이(가), Hunyuan-MT 7B이(가), and a typed Korean name such as 「내 서버이(가)」 all read correctly with the combined form.

**Detached window.** One name for the window, 결과 창, at both ways in: the gesture row 결과 창 꺼내기 under 드래그 beside 단어 위에 올려 정의 보기 (꺼내다 is the drawer verb the comment asks for, and it describes the drag away from the screen edge; noun-final like 빠른 메뉴 열기, 화면 캡처), and the panel row 결과 창으로 전환 beside 「PlayTranslate 열기」, a command that says what happens where a bare 분리 would have nothing visible to separate from. The hint then says 이 창, as English says "this window". Bar: 자동 / 일시정지 and 캡처 are all bare nouns, as the icon menu's 화면\n캡처; 최소화 is AOSP's own `minimize_button_text` (checked in the local AOSP WindowManager Shell ko file). `detached_status_idle` 「“캡처” 버튼을 눌러 게임 화면을 번역하세요」 is built as its sibling `status_idle` 「“번역” 버튼을 눌러 게임 화면을 캡처하세요」 (no final period, as the sibling and English), and the quoted name byte-matches `detached_bar_capture`. The hint follows `label_region_drag_hint` (…하려면 … 드래그하세요), keeps 가장자리 (edge) apart from 모서리 (corner) as that string does, says 아래쪽 as that string does, and 아래쪽 모서리 fits the code (`DetachedWindow`: two pads, bottom left and bottom right; Korean need not mark "a"); 크기 조절 is AOSP's `accessibility_action_pip_resize`. Menu headings as a set: 이 결과 / 텍스트 / 캡처 / PlayTranslate. The capture heading and the folded Capture row are both 캡처: in this register the Korean button is the bare noun too, 캡처하기 would be the only ~하기 on the bar, and a heading such as 캡처 설정 would misname a group that holds Auto, Capture and Edit region; English has the same coincidence. Menu rows: 원문 숨기기 / 원문 표시 / 번역 숨기기 / 번역 표시, one pair of words used identically in both pairs, the file's own pair (`hidden_word_hide_content_description` 단어 숨기기 / `hidden_word_show_content_description` 단어 표시), 번역 숨기기 also matching `history_hide_translations_toggle_title`; they sit with 글자 크기, 소리 내어 읽기, Anki에 추가, 영역 편집 as noun-final rows.

**Auto Copy to Clipboard.** 클립보드 and 복사 are Android's words (AOSP SystemUI ko, fetched: `clipboard` 「클립보드」, `clipboard_overlay_text_copied` 「복사됨」; the file's `history_action_copy` 복사, `toast_copied` 복사됨). Title 클립보드에 자동 복사 follows the Overlay group's noun-final rows (가장자리 표시); Korean has no title case to carry. The subtitle 「캡처 후 원문을 복사합니다. 자동 번역 중에는 복사하지 않습니다.」 mirrors `tts_auto_play_original_subtitle` 「캡처 후 소리 내어 읽습니다. 자동 번역 중에는 읽지 않습니다.」 word for word except the verb; 자동 번역 = `settings_header_auto_translate`, 원문 = `tts_auto_play_original_title` and `section_original`. Both are whole 합니다체 sentences, not a calque of the verbless English.

**Text-to-speech page.** Header 자동 재생 (the everyday Korean "autoplay"), rows 단어 (= `section_words`) and 원문 (= `section_original`), both nouns for the thing played. 「단어를 검색할 때 소리 내어 읽습니다.」 uses the file's lookup word (단어 검색: `onboarding_a11y_row_lookup_title`, `icon_action_tap_to_lookup`, `words_loading`) and its read-aloud phrase (`header_action_read_aloud`). Voice subtitle parts 온라인 / 오프라인 match the headers 온라인 번역 / 오프라인 번역 and stand alone before 다운로드 필요. `audio_source_voice_service_name` 「AI 음성 서비스」 uses the file's Latin AI (`service_llm_badge` AI, `settings_header_advanced_llm` 고급 AI 설정, `ask_no_llm_title` AI 모델) and is not 온라인; the other `voice_service_*` strings and `anki_added_voice_fell_back` keep the generic 음성 서비스, as English keeps "voice service" there. It renders as a group header in `TtsVoiceActivity` and in `AudioSourcePickerView` (settings_group_header, wraps) and as the `OnlineTtsServiceActivity` toolbar title.

**Widths** (Measure.java `--lang ko`, Noto Sans CJK):

| widget | text | width | room |
|---|---|---|---|
| menu rows, 15 sp medium, one line | 원문 숨기기 / 원문 표시 / 번역 숨기기 / 번역 표시 / 최소화 | 72.7 / 58.9 / 72.7 / 58.9 / 41.4 dp | ≤ 208 dp (neighbours 글자 크기 58.9, 소리 내어 읽기 90.3, Anki에 추가 75.1) |
| menu headings, 12 sp medium, one line | 이 결과 / 텍스트 / 캡처 | 36.1 / 33.1 / 22.1 dp | ≤ 248 dp (PlayTranslate 74.0) |
| toolbar title, 22 sp regular, one line | AI 음성 서비스 | 132.4 dp; 172.1 dp at 1.3× | 296 dp on a 360 dp phone |
| bar pill label, 14 sp | 캡처 beside 자동 / 일시정지 | 25.8 dp (pill 74.8 dp) beside 25.8 / 51.5 dp | English Capture 49.1 dp; never clips (the bar drops names first) |
| quick-settings panel row, 15 sp medium, one line ellipsized (`QuickSettingsRows.populate`) | 결과 창으로 전환 | 104.1 dp | narrower than its neighbour 「PlayTranslate 열기」 123.8 dp in the same panel |

### Source-side notes

- `TtsVoiceLabels.subtitle` (`TtsVoiceLabels.kt:67-72`) hard-codes the quality part in English, so a Korean voice row reads 「High quality · 온라인 · 다운로드 필요」. Already known from the brief; no string can fix it.
- Outside the delta, not filed: the translator's hand-back names 7 Korean values that still hold an em dash the English has since dropped. Spot-checked 3 of them, all as stated: `audio_source_game_enable_hint` (EN 「Not recording. Turn on to capture…」, KO 「녹음 중이 아님 — 켜면 …」), `error_capture_blocked_secure`, `llm_status_low_memory_badge`. The analyzer does not list them as MODIFIED (their English changed before the `l10n-sync` baseline). The other 4 were not checked.

### Korean appendix

- **Particles after a variable:** one contact point in the delta, `translation_pick_failed_generic` 「%1$s이(가)」, combined form. No particle follows a fixed brand in the delta.
- **띄어쓰기:** 번역할 수 없음, 번역하지 못했습니다, 소리 내어, 자동 번역 중에는, 결과 창, 상단 바, 아래쪽 모서리, 이 결과 all spaced per the norms; no parenthesis in the delta.
- **Register:** 합니다체 in every sentence (picker message, failure message, the three subtitles, the hint's last sentence), polite imperative ~하세요 in the idle text and hint, nouns or ~기 on titles, rows and headings, as the file does.
- **Quotes:** “캡처” with the file's “ ”.

### Verdict (round 1)

**PASS**: 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 0. Nothing for the coordinator to apply.

### Disposition (round 1, 2026-11-23)

No findings, nothing applied. The file stands as translated.

### Round 2 (2026-11-23), final review after applying round 1

Mechanical layer: `python3 mech_check.py ko` -> `ko: 28 keys checked, 0 problems, 0 warnings`; `l10n_diff.py --english-base en-base.xml` -> `values-ko   missing=0  orphan=0  modified=1` (`audio_source_voice_service_name`, listed by design; loc 「AI 음성 서비스」). `git diff` of the file holds the 27 inserted keys, the one changed value and the removed `tts_voices_section_header`, nothing else; no code or layout still names the removed key. A scripted scan of the 28 values finds no em or en dash, no NBSP or zero-width character, no double or edge space and no raw apostrophe; ⋯ is U+22EF in English and Korean. **No 🛑 issues.**

Round-1 fixes: none were filed, so none were applied. All 28 values compared by script with the translator's hand-back table are byte-identical, so the file stands as translated and this read is of the translator's own text, judged without leaning on round 1's PASS.

#### Findings (round 2)

None.

#### Clean areas (round 2)

Read fresh, screen by screen, against the code that draws each string and the Korean strings beside it.

**Translation service picker** (`TranslationPicker.kt`: title, message, section labels, service buttons, `beginFooter`, outlined button with a gear icon, Cancel). Title 번역 서비스 선택 has the structure of 「OCR 도구 선택」. The message 「선택한 서비스로 이 텍스트만 다시 번역합니다. 설정은 그대로 유지됩니다.」 states both facts (만 for "only this text"; settings left alone, which sets it apart from the OCR picker whose pick is remembered) and describes no button, so the footer's 번역 서비스 cannot be read as what it explains. Considered and not filed: the title and the footer button share 번역 서비스, where English tells "service" from the page name "services" by the plural; Korean has no plural to mark, the footer sits after a rule with a gear icon, and the title mirrors the OCR twin as the comment asks. TalkBack reads the credit 「DeepL 번역」 then the gear's 번역 서비스 선택, as `cd_choose_ocr` follows 「… 인식」.

**Failure alert** (`ChosenServiceTranslation.failureAlert`): title 번역할 수 없음 byte-matches `anki_translation_error` and `hold_translation_failed`; body 「%1$s이(가) 이 텍스트를 번역하지 못했습니다.」; button 확인. Read with real names: Firefox Translations이(가), DeepL이(가), Gemini이(가), ML Kit이(가), Hunyuan-MT 7B이(가), PlayTranslate Cloud이(가), a typed Korean name 「내 서버이(가)」; the combined form reads correctly with each. Noun-final ~수 없음 title over a past-tense ~지 못했습니다 body is the ordinary Korean alert pairing.

**Detached window bar and idle text** (`DetachedWindow.kt`, `DetachedPage.showIdle`). The pills 자동 / 일시정지 and 캡처 are bare nouns, as the icon menu's 화면\n캡처. 「“캡처” 버튼을 눌러 게임 화면을 번역하세요」 quotes `detached_bar_capture` byte for byte, is built as `status_idle` 「“번역” 버튼을 눌러 게임 화면을 캡처하세요」 (눌러 for "Tap", no final period, as English and the sibling). The hint 「이 창을 이동하려면 상단 바를 드래그하세요. 크기를 조절하려면 아래쪽 모서리를 드래그하세요. 나머지 기능은 모두 ⋯ 메뉴에 있습니다.」 puts each purpose first as Korean does, takes the right particles (창을, 바를, 모서리를, 메뉴에), and 상단 바 cannot be taken for Android's status bar (상태 표시줄). 최소화 and 크기 조절 re-checked in the saved AOSP WM Shell ko file (`minimize_button_text` line 115, `accessibility_action_pip_resize` line 31).

**Detached window menu** (`DetachedWindow.Menu.menuGroups`). Headings 이 결과 / 텍스트 / 캡처 / PlayTranslate over the rows Anki에 추가, 소리 내어 읽기 | 후리가나 or 병음, 원문 숨기기 / 원문 표시, 번역 숨기기 / 번역 표시, 글자 크기 | folded 자동 and 캡처, 영역 편집, the language rows, OCR, MangaOCR, 오버레이 | PlayTranslate 열기 and the turn-off row. 숨기기 / 표시 is one pair used identically in both pairs, the file's own (`hidden_word_hide_content_description` / `_show_`), and `TranslationSectionBinder` (:392, :493) shows one of each pair at a time. Considered and not filed: 이 결과 against 현재 결과 (both natural, 이 결과 follows English "This result"); the 텍스트 heading over the 글자 크기 row (글자 크기 is the file's established text-size term); a folded 캡처 row under the 캡처 heading (Korean's bare-noun button cannot differ from the noun, and English has the same coincidence).

**Gestures page and quick-settings panel.** 결과 창 꺼내기 under 드래그 beside 단어 위에 올려 정의 보기 (`DragAction.titleRes`); 꺼내다 is the drawer verb the comment asks for, noun-final as 빠른 메뉴 열기. The panel row 결과 창으로 전환 (one line, ellipsized: `QuickSettingsRows.populate`, maxLines 1, END) says what happens where a literal 분리 would show nothing to separate from, and names the window as the gesture row does; the hint's 이 창 then follows English "this window".

**Overlay group** (`CaptureOverlaySettingsActivity`, rowAutoCopy after rowEdgeIndicator). 클립보드에 자동 복사 is noun-final like 가장자리 표시, 세로 텍스트 넓히기, OCR 결과에서 후리가나 제외. 클립보드 and 복사 re-checked in the saved SystemUI ko file (`clipboard` 「클립보드」 line 932, `clipboard_overlay_text_copied` 「복사됨」 line 1311), and match the file's 복사 / 복사됨. The subtitle 「캡처 후 원문을 복사합니다. 자동 번역 중에는 복사하지 않습니다.」 and `tts_auto_play_original_subtitle` 「캡처 후 소리 내어 읽습니다. 자동 번역 중에는 읽지 않습니다.」 share 캡처 후 and 「자동 번역 중에는 …지 않습니다」 and differ only in the verb (and the object 원문, which the TTS row's title already names); 자동 번역 = `settings_header_auto_translate`, 원문 = `tts_auto_play_original_title` = `section_original`.

**Text-to-speech page** (`activity_tts_voice.xml` order: speed, 자동 재생 with 단어 and 원문, AI 음성 서비스, the engine's voices, 가져온 녹음). Header 자동 재생, row titles 단어 (= `section_words`) and 원문 as nouns for the thing played. 「단어를 검색할 때 소리 내어 읽습니다.」 is a whole sentence where English is a fragment. Considered and not filed: 검색 is also the dictionary search box's word (`dictionary_search_hint`), but the file names the lookup 단어 검색 throughout (`onboarding_a11y_row_lookup_title`, `words_loading`, `icon_action_tap_to_lookup`), so the subtitle follows the file. Voice row subtitle (`TtsVoiceLabels.subtitle`): 「High quality · 온라인」, 「High quality · 오프라인 · 다운로드 필요」; 온라인 / 오프라인 stand alone and match the picker's 온라인 번역 / 오프라인 번역 (the English quality part is code, already known).

**AI Voice Service.** 「AI 음성 서비스」 uses the file's Latin AI (`service_llm_badge`, `settings_header_advanced_llm`, `ask_no_llm_title`), is not 온라인, and renders as the TTS page header, the Anki audio picker section (`OnlineTtsAudioSource.label`) and the `OnlineTtsServiceActivity` toolbar title. The four other strings that say "voice service" in English (`anki_added_voice_fell_back`, `voice_service_connect_title`, `voice_service_failed_title`, `voice_service_remove_confirm_title`) keep the generic 음성 서비스 in Korean, so nothing names the page by its old title.

**Widths**, re-measured with Measure.java `--lang ko`:

| widget | text | width | room |
|---|---|---|---|
| menu rows, 15 sp medium, one line | 원문 숨기기 / 원문 표시 / 번역 숨기기 / 번역 표시 / 최소화 | 72.7 / 58.9 / 72.7 / 58.9 / 41.4 dp | ≤ 208 dp |
| menu headings, 12 sp medium, one line | 이 결과 / 텍스트 / 캡처 | 36.1 / 33.1 / 22.1 dp | ≤ 248 dp |
| quick-settings row, 15 sp medium, one line | 결과 창으로 전환 | 104.1 dp | under its neighbour 「PlayTranslate 열기」 123.8 dp |
| bar pill label, 14 sp medium | 캡처 beside 자동 / 일시정지 | 25.8 dp beside 25.8 / 51.5 dp | never clips (the bar drops names first) |
| toolbar title, 22 sp regular, one line | AI 음성 서비스 | 132.4 dp; 172.1 dp at 1.3× | 296 dp on a 360 dp phone |

**Korean particles, spacing, register.** One particle after a variable, 이(가) in `translation_pick_failed_generic`; every fixed particle agrees with its final sound (창을 / 창으로, 바를, 모서리를, 텍스트를 / 텍스트만, 설정은, 서비스로, 크기를). 띄어쓰기 correct throughout (번역할 수 없음, 소리 내어, 자동 번역 중에는, 캡처 후, 결과 창, 상단 바, 아래쪽 모서리, AI 음성 서비스). 합니다체 in every sentence, polite ~하세요 in the idle text and hint, nouns or ~기 on titles, rows and headings. Quotes “ ”.

#### Verdict (round 2)

**PASS**: 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 0. Nothing for the coordinator to apply or decide.

### Disposition (round 2, 2026-11-23)

Round 2 found nothing. Applied after the final review at the developer's request, by the coordinator, without a further review round: `ocr_picker_message` (outside the delta) gets the final stop its English has, as its new twin `translation_picker_message` does. Analyzer, mechanical check and `:app:processDebugResources` green afterwards.

## Feature-time review 2026-11-23 (voice quality levels, the detached Capture button's spoken name: 7 keys localized with the code change)

Mechanical: `scripts/l10n_diff.py` missing=0 orphan=0; the 5 `tts_voice_quality_*` keys sit between `tts_voice_needs_download` and `tts_voice_online`, and the 2 `cd_detached_capture_*` keys between `detached_bar_capture` and `detached_bar_minimize`, as in English; no raw quote or apostrophe, no em dash, no leading or trailing space, no line break; each spoken name contains `detached_bar_capture` (case-insensitive, as `DetachedCaptureSpokenNameTest` checks). **No 🛑.**

### Findings

None.

### Clean areas

- **Scale.** 매우 높은 품질 / 높은 품질 / 보통 품질 / 낮은 품질 / 매우 낮은 품질: 품질 is the file's word (`note_mlkit_*` 품질 저하, `offline_backend_quality_label`). Five distinct values, symmetric around 보통 품질; 매우 matches `tr_service_speed_very_slow` 매우 느림. 띄어쓰기 correct throughout. As the subtitle reads: 「매우 높은 품질 · 온라인 · 다운로드 필요」, noun phrases throughout. 낮은 품질 and 보통 품질 also stand in the translation service picker's four-step scale (`tr_service_quality_bad` / `_okay`), on another screen and never beside a voice row, so the shared wording collides nowhere.
- **Spoken names.** 화면 캡처 is byte-identical to `icon_action_capture_screen`; 영역 캡처 uses 영역, the word of `floating_menu_btn_capture_region` 영역\n캡처. Both hold 캡처 (`detached_bar_capture`) as its own word, are one line, noun-style button names as the file's buttons are; no particle is involved.
- **Render.** Both surfaces put the subtitle in `settings_row_choice`'s `tvRowSubtitle` (13 sp, no maxLines, no ellipsize: `TtsVoiceActivity.addChoiceRow`, `AudioSourcePickerView`), so a long level wraps and never clips; no width finding is possible here.

### Verdict

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. Nothing for the coordinator to decide.

## Delta review 2026-12-08 (Ask answer picker, saved questions and the Ask settings page, the Anki page for any Anki app, the audio recording alert, the built-in dictionary row: 46 new keys, 11 changed, 8 orphans removed)

Mechanical layer: `mech.py values-ko` -> `values-ko: 0 problems, 1 notes`. The note is that `llm_prompt_fatal_missing_word` contains an em dash. That is a false alarm: it repeats the 「… 합니다 — 없으면 …」 of its two siblings `llm_prompt_fatal_missing_text` / `_missing_strings`, and the no-em-dash rule binds only the English source. `widths.py values-ko` -> `HARD rows over budget: 0`. `git diff` of the file has 46 keys added, 11 changed and the 8 orphans removed (`anki_not_installed_title` / `_message` / `_get`, `anki_permission_rationale_title` / `_message`, `btn_continue`, `settings_anki_get_app_summary`, `settings_anki_grant_summary`), and nothing else. The diff adds no other em or en dash. `settings_ask_summary` has `other` only, indented like the file's other plurals. **No 🛑 issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| fast_path_alert_message | 💬 | 오디오 녹음 문제를 해결하려면 게임을 완전히 종료한 다음, <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g>가 이미 실행 중인 상태에서 게임을 다시 실행하세요.\n\n일부 게임은 게임을 실행하기 전에 녹음이 켜져 있어야만 녹음할 수 있는 방식으로 오디오를 재생합니다. | 오디오 녹음 문제를 해결하려면 게임을 완전히 종료한 다음, <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g>가 이미 실행 중인 상태에서 게임을 다시 실행하세요.\n\n일부 게임은 실행되기 전에 녹음이 켜져 있어야만 녹음할 수 있는 방식으로 오디오를 재생합니다. | Only the why sentence changes. 「일부 게임은 게임을 실행하기 전에」 names the game twice in one clause, with the topic 일부 게임은 and then the object 게임을. A Korean writer drops the second one, and with the game as topic the verb turns passive (실행되기). The sentence gets shorter, which this alert is meant to be, and its meaning does not change. The first paragraph keeps its second 게임을 because the PlayTranslate clause sits between the two verbs, and without it 다시 실행하세요 could be read as being about PlayTranslate. |

### Clean areas (checked, no findings)

**1. Ask answer picker** (`AskPicker.populate` into the translation picker's card: title, message, two headers, buttons, the 번역 서비스 footer). 답변할 AI 선택 is built like its twin 번역 서비스 선택 and says neither 서비스 nor 모델, so it covers both lists. AI is the file's Latin AI (`service_llm_badge`, `ask_no_llm_title`). The message 「선택한 AI에 이 질문만 다시 묻습니다. 설정은 그대로 유지됩니다.」 has a second sentence byte-identical to `translation_picker_message`. Its first sentence keeps the twin's 만 for "only the question on screen". It uses 에, the recipient particle the file puts after an answerer (「Gemini에 질문하는 중…」), and 선택한 AI fits both a service and a model. The headers 온라인 AI 서비스 / 온디바이스 모델 are the wording of `ask_no_llm_message` and differ from the Translation services headers 온라인 번역 / 오프라인 번역. They measure 90 / 84 of 232 dp. `cd_choose_ask_service` repeats the title, so TalkBack reads 「Gemini 답변」 and then 「답변할 AI 선택」. Considered and not filed: 질문만 다시 묻습니다, 물어볼 질문 (`ask_question_editor_question_hint`) and 묻는 질문 (`ask_prompt_word_row_subtitle`) put 질문 and 묻다 together, a pairing careful style guides call redundant. All three are everyday Korean, and none reads as an error.

**2. Saved questions.** One term, 저장된 질문, in all nine keys that have it (`cd_ask_add_question`, both editor titles, the delete message, `ask_settings_header_saved`, `ask_settings_add_title`, `settings_ask_summary`, `ask_prompt_system_row_subtitle`). Its 질문 is `section_ask`'s word. I tested the translator's note: 저장된 질문 is the ordinary Korean UI passive (저장된 비밀번호, 저장된 항목). 「새 저장된 질문」 is clumsy, as the translator says, and a bare 새 질문 would read as asking a new question in the very section the + sits in. So 저장된 질문 추가 is a good page title: Korean apps title an add page with the row that opens it (계정 추가). It equals the + button's label and the Ask page's first row. 저장된 질문 편집 uses the file's Edit word (`label_edit`, `anki_card_type_edit_mapping_row_label`, `custom_region_edit_title`). 제목 is the hint for the button's short name. 「캡처한 텍스트에 관해 물어볼 질문」 uses the capture form of `history_hide_translations_toggle_subtitle` and the 에 관한 of `ask_no_llm_message`, and does not call the text a sentence. 삭제 is the Delete word of `history_action_delete` / `yomitan_delete_confirm`. I read the alert as one unit. The title 「%1$s을(를) 삭제하시겠습니까?」 is built like `yomitan_delete_title`, with the combined particle after a user-typed title: 「문법 분석을(를)」 and 「Grammar breakdown을(를)」 both read correctly. The body 「“질문” 섹션에서 이 저장된 질문을 제거합니다.」 quotes the section's name with the file's “ ”, the way the file quotes UI names in sentences (“모델”, “캡처” 버튼). Its 제거 follows English "removes", while the title and the button say 삭제, as English says Delete there. The buttons are 삭제 + 취소.

**3. Ask settings page.** 언어 학습 sits as a plain noun header between 구성 and 도구, over 질문 / Anki 플래시카드 / Yomitan / 텍스트 음성 변환. The cell and its toolbar title are 질문, exactly `section_ask`. 「저장된 질문 3개」 is built like 「사전 3개 가져옴」 and reads correctly at 0 and 1 (92 of 216 dp at 12). 고급 = `voice_service_advanced_header`. 모든 질문용 시스템 프롬프트 uses `llm_prompt_row_system_title` with 용, as in 모든 기기용. The system row's subtitle is a whole 합니다체 sentence, not a calque of the verbless English: it lists the three kinds and then 「… 모든 질문과 함께 전달되는 지시문입니다」. 지시문 is the noun of `llm_prompt_row_system_subtitle`, 직접 입력한 echoes `ask_question_hint`, and 쓰임 설명 is `cd_word_explain`'s verb. Like the English, it counts the explain button among the questions, and a Korean reader takes that as the button's question. 단어 질문 reads as a question about a word, not as a question's word (that would be 질문 단어) and not as a spoken question. Its subtitle takes 위의 시스템 프롬프트 for the row above.

The editor titles, the brief's main point. 질문 시스템 프롬프트 names the section and the full term, so it tells this editor from the Translation services one titled 시스템 프롬프트. It is built like 번역 프롬프트 and measures 192 of 233 dp, whole on a 360 dp phone. I tested the translator's note on 단어 질문: the section's name is the noun "question" itself, so 「질문 단어 질문」 would say question twice. 단어 질문 still names the page fully, since there is only one word question in the app. It is the row's own title and measures 86 dp. Neither title is a fragment, and both fit at 360 dp.

**4. Prompt editor.** 「이 프롬프트를 초기화하시겠습니까?」 takes `llm_prompt_reset`'s verb 초기화 and is shaped like `llm_prompt_discard_title`. 「편집 내용이 내장 프롬프트로 대체됩니다.」 reuses 편집 내용 from `llm_prompt_discard_message` and the file's 내장 (`settings_ocr_note_builtin`, `dictionary_title_builtin`); the buttons are 초기화 + 취소. The legend lines are built like their siblings. 「최근 문장(문맥 사용 시) 및 검색한 문장 주변의 화면 텍스트」 starts with the sibling's exact text. Its 검색한 문장 sounded like a calque at first, but this line shows only in the Translation prompt editor (`PromptKind.TRANSLATION`), whose row subtitle already says 「검색하는 각 구문을 감싸는 요청입니다」, so it follows the file. 「답변에 사용할 언어의 영어 이름, 그 언어로 된 이름, 언어 코드」 follows 「대상 언어의 영어 이름」. 그 언어로 된 이름 is a plain way to say the language's own name. 「질문한 단어와 그 읽기, 문장에서 쓰인 형태」 uses 읽기, the file's term for a pronunciation reading (`anki_content_reading` 단어 읽기(가나), `anki_content_reading_desc`, `anki_content_words_table_desc`), not the act of reading. 쓰인 형태 is the inflected form. `llm_prompt_fatal_missing_word` follows `_missing_strings` word for word: {word}를 (read 워드, vowel-final) keeps the literal Latin token.

**5. Anki page and its errors.** `anki_page_description` reads as an introduction for someone new to Anki. It opens 「Anki는 … 무료 플래시카드 앱입니다」 (Anki read 앙키, vowel-final, as in `anki_first_field_empty` Anki는). 간격 반복 is the retired reviewed term and what the Korean Anki community calls it, and the method is explained in the same sentence (잊어버리기 직전에 보여 주므로 … 어려운 내용은 자주, 쉬운 내용은 가끔). The rows read Anki 앱 / 덱 / 카드 유형. The picker alert's title is 「Anki 앱」 over 「PlayTranslate가 카드를 저장할 앱을 선택하세요.」. 「AnkiDroid 다운로드」 / 「kuma3 Anki 다운로드」 use the file's Download word (`lang_download`, `cd_yomitan_download`); the longer one measures 147 of 284 dp. 접근 허용 has the verb of Android's prompt and follows the file's own `camera_permission_grant` 카메라 접근 허용. I checked it against AOSP PermissionController ko (android13-release, fetched): `grant_dialog_button_allow` 「허용」, `grant_dialog_button_deny` 「허용 안함」, `app_permissions` 「앱 권한」. So `anki_permission_denied` 「접근이 허용되지 않았습니다. PlayTranslate의 앱 권한에서 허용할 수 있습니다.」 names Android's page as Android names it, and its 허용 is the button's verb. I tested the translator's note: "Your Anki app" is 사용 중인 Anki 앱 in all four keys. 사용 중인 is the idiomatic "your current" (사용 중인 기기, 사용 중인 요금제) and says "whichever one you chose" better than 내 Anki 앱. 「사용 중인 Anki 앱이 … 앱이 실행 중인지 확인한 후」 does not contradict itself: 사용 중 there is the app you use, 실행 중 is running. The reworded keys changed only where English did. In `anki_send_failed_message` the second brand became 앱이. The two too-large keys only swapped the span: Anki에 / Anki가 (vowel-final, as AnkiDroid가 was). The other particles fall on 앱 (앱에서, 앱이, 앱에). All four toasts fit two lines of 296 dp. The audio offer reads as one unit: 「게임 오디오를 녹음하시겠습니까?」 is the question form of 게임 오디오 녹음, its body reuses the subtitle's 최근 몇 분간의 and 음성 대사, and the buttons are 오디오 녹음 + 취소. 「단어와 문장을 플래시카드로 저장」 measures 176 of 216 dp, whole.

**6. Audio recording alert.** 오디오 녹음 오류 stays apart from the row state 오디오 녹음 실패. The body's first paragraph gives the fix first. It says close the game for good (완전히 종료), not just leave it, and puts PlayTranslate already running as a state (이미 실행 중인 상태에서), not a step. Then comes one plain why with no audio terms. `\n\n` is kept once. One 💬 above.

**7. Yomitan page.** 내장 사전 = `dictionary_title_builtin` (59 of 182 dp). 「끄면 다른 사전에 없는 단어에만 사용됩니다」 says what Off does in two lines of 182 dp. Each of the two reworded keys lost only its clause: `yomitan_single_dict_subtitle` has 가져오며 → 가져옵니다, the ending the cut forces, still with no final stop like English, and `anki_content_glossary_primary_desc` lost 「내장 사전은 맨 마지막입니다.」 and nothing else.

**8. Translation services.** `settings_llm_context_subtitle` adds only 「와 DeepL」 (번역기와, vowel-final; DeepL에). `llm_backend_index_translate_note` adds only 「그 텍스트에 관한 질문도 Bilibili로 전송될 수 있습니다.」. That mirrors the sentence before it (Bilibili로 전송됩니다), keeps Bilibili in Latin, and 그 refers back to the captured text.

**9. Voice page.** 반환하지 않았습니다 is the verb of `voice_service_no_model_list_type_model`, and 음성 ID is `voice_service_manual_voices_label`. I tested the translator's note: 서비스 설정 byte-matches `voice_service_settings_row` and is unquoted exactly as in `voice_service_failure_rejected_asked` 「서비스 설정에서 다른 모델을 선택하세요」, the same row named in the same family. (“모델” is quoted because the bare word could be any model.)

**10. `cd_open_in_app`.** 앱에서 열기 is the standard Korean label, a noun phrase like `cd_close` 닫기.

### Source-side notes

- In the Ask prompt editors (`ASK_LANGUAGE_KEYWORDS`), the legend describes {target} as "The language answers are written in", and the line right under it still describes {target_code} with the shared `llm_prompt_kw_target_code_desc` "The target language code". It is the same language (`AskPrompts`: `sentence.targetLang`), but the Ask legend names it two ways, and "target" means nothing on a page with no translation. An Ask-only line ("The answer language's code, e.g. en") would read as one legend. No translation can fix this, because the string is shared with the translation editors.

### Korean appendix

- **Particles after a variable:** one contact point, `ask_question_delete_title` 「%1$s을(를)」, combined form. `anki_download_button` and `settings_ask_summary` take no particle (「%1$s 다운로드」, 「%d개」).
- **After fixed names:** PlayTranslate가 / PlayTranslate는 / PlayTranslate의, Anki는 / Anki가 / Anki에, DeepL에, Bilibili로, and {word}를 after the literal token. Each agrees with how the name is read.
- **띄어쓰기:** 암기하는 데, 보여 주므로, 몇 분간의, 실행 중인, 켜져 있어야만, 녹음할 수 있는, 그 언어로 된, 문맥 사용 시 and 탭할 때 are spaced. 질문용, 3개 and 웹사이트에서 are attached. All follow the norms.
- **Register:** 합니다체 in every body and subtitle sentence. -시- appears only in the three questions to the user (삭제하시겠습니까?, 초기화하시겠습니까?, 녹음하시겠습니까?). The imperatives are polite ~하세요. Titles, rows, headers and the two toasts that were already noun-final (~수 없음) stay noun-final.
- **Quotes:** “질문” uses the file's “ ”.

### Verdict (round 1)

**PASS**: 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 1. The one 💬 (`fast_path_alert_message`, drop the repeated 게임을 in the why sentence) is ready to paste. Not checked: nothing was seen on a device or heard in TalkBack, and widths are the tool's 360 dp font measurements. Android's Korean "Allow" / "앱 권한" were checked against AOSP PermissionController (android13-release), not against an OEM skin's Settings app.

### Disposition (round 1, 2026-12-08)

Applied by the coordinator. The one finding applied byte-exact (💬 `fast_path_alert_message`, the second paragraph's 「일부 게임은 실행되기 전에」). Afterwards the analyzer reads missing=0 orphan=0 for the locale, the mechanical check reports 0 problems on the 57 keys, no HARD row of the width check is over, and `:app:processDebugResources` passes. Nothing was looked at on a device.

### Round 2 (2026-12-08), final review after applying round 1

Mechanical layer: `mech.py values-ko` -> `values-ko: 0 problems, 1 notes`. The note (`llm_prompt_fatal_missing_word` contains an em dash) is a false alarm: the value repeats the 「… 합니다 — 없으면 …」 of its siblings `llm_prompt_fatal_missing_text` / `_missing_strings`, and the no-em-dash rule covers only the English source. `widths.py values-ko` -> `HARD rows over budget: 0`, and no SOFT row is marked `wide`. `git diff` of the file has the 46 inserted keys, the 11 changed values and the 8 removed orphans, and nothing else. Every key sits after the key `delta-en.md` names. A scripted scan of the added lines finds no NBSP, zero-width character, en dash, double space or raw apostrophe. `settings_ask_summary` has `other` only, laid out like `word_detail_senses_count` (「뜻 %d개」). **No 🛑 issues.**

Round-1 change: `fast_path_alert_message` matches the round-1 `suggested` value byte for byte (checked by script against `values-ko-r1.json`). Only the second paragraph changed. The first paragraph, the title 오디오 녹음 오류 and the single `\n\n` are as they were. Read again in place: 「일부 게임은 실행되기 전에 녹음이 켜져 있어야만 녹음할 수 있는 방식으로 오디오를 재생합니다.」 The passive 실행되기 takes the topic 일부 게임은 as its subject, so it cannot be read as being about the recording. The alert body wraps freely, so there is no width to recheck. The change broke nothing around it.

#### Findings

None.

#### Checked

I read all 57 values against `delta-en.md`, the code that draws them and their Korean neighbours. Round 1 kept three calls with reasons (단어 질문, 저장된 질문 추가, 사용 중인 Anki 앱). I tested each one again below and found none of them wrong.

**1. Ask answer picker** (`AskPicker`, inside the translation picker's card). 답변할 AI 선택 is built like 번역 서비스 선택 and covers both lists, because it names neither 서비스 nor 모델. `cd_choose_ask_service` is the same text, so TalkBack reads 「Gemini 답변」 and then 「답변할 AI 선택」. 「선택한 AI에 이 질문만 다시 묻습니다. 설정은 그대로 유지됩니다.」: the second sentence is byte-identical to `translation_picker_message`. The first sentence keeps the twin's 만 and puts 에 after the answerer, as the file's 「Gemini에 질문하는 중…」 does. The headers 온라인 AI 서비스 / 온디바이스 모델 (90 and 84 of 232 dp) are the wording of `ask_no_llm_message`, not the Translation services headers.

**2. Saved questions.** 저장된 질문 is the term in all 8 keys whose English says "saved question" (counted by grep in both files). Its 질문 is `section_ask`'s word. 「저장된 질문 추가」 as the new-question page title is the ordinary Korean add-page title (계정 추가). 「새 저장된 질문」 stacks two modifiers awkwardly, and a bare 새 질문 would read as asking a new question, so round 1's call stands. 저장된 질문 편집 uses the file's Edit word (`label_edit`). The two titles measure 152 of 296 / 232 / 230 dp, whole in every state. The hint 제목 names the button's short title. 「캡처한 텍스트에 관해 물어볼 질문」 uses the capture form of `history_hide_translations_toggle_subtitle` and does not call the text a sentence. I read the delete alert as one unit (`AskPresetEditorView.confirmDelete`). The title 「%1$s을(를) 삭제하시겠습니까?」 is built like `yomitan_delete_title`, and 「문법 분석을(를)」 / 「Grammar breakdown을(를)」 both read correctly with the combined particle. The body 「“질문” 섹션에서 이 저장된 질문을 제거합니다.」 quotes the section's name with the file's “ ”. Its 제거 follows English "removes", and the title and the danger button use 삭제 as English uses Delete. The buttons are 삭제 + 취소, and the trash icon's label is 삭제.

**3. Ask settings page.** 언어 학습 sits between 구성 and 도구 over 질문 / Anki 플래시카드 / Yomitan / 텍스트 음성 변환. The cell and its toolbar title are 질문, exactly `section_ask`. 「저장된 질문 %d개」 reads correctly at 0, 1, 2, 3, 5, 11 and 21, as 「뜻 3개」 does (92 of 216 dp at 12). 고급 = `voice_service_advanced_header`. 모든 질문용 시스템 프롬프트 is 176 of 264 dp. Its subtitle is a whole 합니다체 sentence that ends in `llm_prompt_row_system_subtitle`'s 지시문 and names the button with `cd_word_explain`'s 쓰임 설명. 단어 질문 reads as a question about a word, not as a question's word (질문 단어) or a spoken question. Its subtitle 「… 탭할 때 묻는 질문입니다. 다른 모든 질문과 마찬가지로 위의 시스템 프롬프트가 함께 전달됩니다.」 points at the row above.

The four editor titles, the brief's main point. 질문 시스템 프롬프트 (192 of 233 dp, whole on a 360 dp phone) names the section with its own word and keeps the full term. That tells this editor apart from the Translation services editor titled 시스템 프롬프트, and the title is built like 번역 프롬프트. 단어 질문 (86 of 233 dp) also carries the section's name, because that name is the noun 질문. 「질문 단어 질문」 would say "question" twice, and the app has only one word question, so round 1's call stands. Neither title is an order to ask, and neither is a fragment.

**4. Prompt editor.** 「이 프롬프트를 초기화하시겠습니까?」 takes the verb of `llm_prompt_reset` 초기화. 「편집 내용이 내장 프롬프트로 대체됩니다.」 reuses 편집 내용 (`llm_prompt_discard_message`) and the file's 내장. The legend lines are built like their siblings. 「최근 문장(문맥 사용 시) 및 …」 starts with `llm_prompt_kw_context_desc` verbatim, and its 검색한 문장 follows the same editor's row subtitle 「검색하는 각 구문을 감싸는 요청입니다」. The {target} line 「답변에 사용할 언어의 영어 이름, 그 언어로 된 이름, 언어 코드」 is checked against `LlmPromptTemplates.ASK_LANGUAGE_KEYWORDS`. 「질문한 단어와 그 읽기, 문장에서 쓰인 형태」 uses 읽기, the pronunciation reading of `anki_content_reading` 단어 읽기(가나). `llm_prompt_fatal_missing_word` follows `_missing_strings` word for word, with 「어떤 단어를 질문했는지 모델에 전달되지 않습니다」 shaped like `llm_prompt_advisory_missing_source`. {word}를 is right for the token read 워드.

**5. Anki page and its errors.** `anki_page_description` introduces Anki to someone who has never heard of it. It uses 간격 반복, the retired reviewed term, and explains the method in plain words (잊어버리기 직전에 보여 주므로 …). Anki는 / Anki가 / Anki에 are right for a name read 안키. The row and alert title is Anki 앱, over 「PlayTranslate가 카드를 저장할 앱을 선택하세요.」. 「AnkiDroid 다운로드」 / 「kuma3 Anki 다운로드」 use `lang_download` (147 of 284 dp). 접근 허용 follows `camera_permission_grant` 카메라 접근 허용. I checked 허용 and 앱 권한 in the saved AOSP PermissionController ko file (`grant_dialog_button_allow` 「허용」, `grant_dialog_button_deny` 「허용 안함」, `app_permissions` 「앱 권한」), and `anki_permission_denied` uses both. 사용 중인 Anki 앱 is the one phrase for "your Anki app" in all four keys. It is idiomatic, and in `anki_send_failed_message` 「사용 중인 … 앱이 실행 중인지」 keeps "the app you use" apart from "running", so round 1's call stands. Each reworded key changed only where English changed (compared with part C of the precedent file). All four toasts fit two lines of 296 dp. I read the audio offer as one unit: 「게임 오디오를 녹음하시겠습니까?」 is the question form of 게임 오디오 녹음, its body reuses 최근 몇 분간의 and 음성 대사, and its buttons are 오디오 녹음 (record icon) + 취소. 「단어와 문장을 플래시카드로 저장」 is 176 of 216 dp.

**6. Audio recording alert** (`OverlayUiController.showFastPathAlert`: title, body, 확인). The fix comes first. 완전히 종료 says close the game for good, and 「PlayTranslate가 이미 실행 중인 상태에서」 states something already true, not a step. Then one plain why with no audio terms. 실행 is used throughout for launching and running.

**7. Yomitan page.** 내장 사전 = `dictionary_title_builtin` (59 of 182 dp). 「끄면 다른 사전에 없는 단어에만 사용됩니다」 fills two lines of 182 dp and says what Off does. The two keys that lost a clause lost only that clause: 가져오며, … → 가져옵니다 (still without a final stop, like English), and 「내장 사전은 맨 마지막입니다.」 is gone with one space left between the sentences.

**8. Translation services.** Only 「와 DeepL」 was added (번역기와), and only 「그 텍스트에 관한 질문도 Bilibili로 전송될 수 있습니다.」, which mirrors the sentence before it and keeps Bilibili in Latin script.

**9. Voice page.** 반환하지 않았습니다 is the verb of `voice_service_no_model_list_type_model`. 음성 ID = `voice_service_manual_voices_label`. 서비스 설정 byte-matches `voice_service_settings_row` and is unquoted, as in `voice_service_failure_rejected_asked`.

**10. `cd_open_in_app`.** 앱에서 열기 is a noun-final label like `cd_close` 닫기.

**Korean throughout.** Combined particles appear only after the variable title (을(를)). Plain particles follow fixed names (PlayTranslate가 / 는 / 의, Anki는 / 가 / 에, DeepL에, Bilibili로). 띄어쓰기 is correct (암기하는 데, 보여 주므로, 몇 분간의, 켜져 있어야만, 그 언어로 된, 탭할 때, 질문용, 3개). Body sentences are 합니다체, -시- appears only in the three questions to the user, and titles, rows and headers are noun-final.

**Source side.** Round 1's note still holds. I checked it in code: the Ask legend gives {target} as 「답변에 사용할 언어…」, and right under it `ASK_LANGUAGE_KEYWORDS` reuses the shared `llm_prompt_kw_target_code_desc` 「대상 언어 코드」 for {target_code}, which names the same language two ways. One small comment mismatch, with no effect in Korean: `ask_question_editor_new_title`'s comment says a saved question is asked "about any sentence", while `ask_question_editor_question_hint`'s comment says the text is not called a sentence.

#### Verdict

**PASS**: 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 0. Nothing for the developer to decide in this locale. Not checked: nothing was seen on a device or heard in TalkBack. Widths are the tool's 360 dp font measurements. Android's 허용 / 앱 권한 were checked against AOSP PermissionController, not against an OEM skin's Settings app.

## Delta review 2026-12-15 (the Anki editor's Sentence header, the Yomitan page's Hanzi headers: 2 new keys, 1 existing key on a new screen)

Mechanical layer: a scripted check of `values-ko` finds each of the three names exactly once, the file parses, there are no duplicate names, and none is missing or extra against the English translatable set. `git diff` of the file adds `anki_group_sentence` (between `anki_group_notes` and `anki_notes_hint`) and `yomitan_category_hanzi_frequency` (between `yomitan_category_kanji_frequency` and `yomitan_category_pitch_accent`), the same neighbours as in English, and changes nothing else. `word_detail_group_hanzi` is unchanged. The three values have no placeholder, `<xliff:g>`, markup, quote or apostrophe, no leading or trailing space, and are NFC Hangul with one ASCII space. **No 🛑 issues.**

### Findings

None.

### Clean areas (checked, no findings)

- **`anki_group_sentence` 문장.** Read in `WordAnkiReviewBinder` (the group built through `ankiGroupHeader`, `settings_group_header`; textAllCaps does nothing to Hangul). It is byte-identical to `anki_mode_sentence` 문장, the chip on the editor's other side and the title of `WorkspaceSentencePage`, as the English comment asks. The Word tab reads 정의 / 메모 / 문장 / 더 많은 예문 / 스크린샷, plain nouns like their neighbours. 문장 above 더 많은 예문 follows English "Sentence" above "More examples": the header names the sentence the word was found in, and the list below adds more. It stays apart from 원문 (`anki_group_original`, the Sentence side's source text) and from 예문 (`anki_content_examples`).
- **`word_detail_group_hanzi` 한자, on the word page and the Yomitan page.** Korean has one word for Chinese characters, 漢字 = 한자, whether Japanese kanji or Chinese hanzi, so the key equals `word_detail_group_kanji` and `yomitan_category_kanji`. The two never meet on one screen. `WordDetailBinder` picks one header from the first character detail, and `yomitanCategoryTitle` picks one of the pair from the source language. A Chinese learner reads 한자 as the characters of the Chinese text, and the Yomitan page under Chinese reads 용어 / 한자 / 빈도 / 한자 빈도 / 고저 악센트 / 발음, a natural list. A transliteration such as 한쯔 would be wrong, for the same reason the full review kept 한자 over 간지 for kanji.
- **`yomitan_category_hanzi_frequency` 한자 빈도.** It uses the word of `word_detail_group_hanzi` for the character, as its comment asks, and is built like `yomitan_category_kanji_frequency` 한자 빈도. The spaced compound is correct 띄어쓰기, and it stays apart from the word-frequency header 빈도 two rows above it. It is identical to the kanji twin, which is correct here, because the code shows only one of the two.

### Source-side notes

None.

### Korean appendix

- **Particles:** none of the three values has a particle or placeholder.
- **Register:** all three are bare noun headers, as every header on both screens is.
- **The kanji/hanzi pair:** Korean writes both with the one word 한자, so the two pairs (`word_detail_group_kanji` / `_hanzi`, `yomitan_category_kanji_frequency` / `_hanzi_frequency`) hold identical values on purpose. The code never puts the two values of a pair on one screen.

### Verdict

**PASS**: 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 0. Not checked: nothing was seen on a device.

### Round 2 (2026-12-15), final review after applying round 1

Mechanical layer: a script in my scratch folder takes the folder name `values-ko`. It parses both files and finds no duplicate names, no name missing or extra against the English translatable set, and no `translatable="false"` entry. `git diff` of the file has two inserted lines and nothing else: `anki_group_sentence` after `anki_group_notes` and `yomitan_category_hanzi_frequency` after `yomitan_category_kanji_frequency`, the same places as in English. `word_detail_group_hanzi`, `anki_mode_sentence` and `yomitan_category_kanji_frequency` are unchanged. The values 문장, 한자 빈도 and 한자 have no placeholder, `<xliff:g>`, markup, escape, quote, apostrophe or dash. They are precomposed Hangul syllables with no leading or trailing space, and the one space in 한자 빈도 is U+0020. **No 🛑 issues.**

#### Findings

None.

#### Checked

- **`anki_group_sentence` 문장.** It is drawn by `ankiGroupHeader` (`settings_group_header`, `Text.PT.GroupHeader`, whose textAllCaps does nothing to Hangul) on the editor's Word side. The tab reads 정의 / 메모 / 문장 / 더 많은 예문 / 스크린샷, all bare nouns. It is the same word as the Sentence side's chip `anki_mode_sentence` 문장, as its comment asks. 문장 then 더 많은 예문 keeps English's "Sentence" then "More examples": one sentence, then more of them. The header stays apart from 원문 (`anki_group_original`) and 예문 (`anki_content_examples`). The locale's other sentence strings (원본 문장, 번역된 문장, 문장 카드, 문장 속 단어) use the same 문장.
- **`word_detail_group_hanzi` 한자, on both screens.** Korean calls Japanese kanji and Chinese hanzi alike 한자 (漢字). The locale already uses 한자 for `word_detail_group_kanji`, `yomitan_category_kanji` and `misc_kanji_only` 한자 전용, and the full review rejected 간지 (line 190 of this file). On the word page `WordDetailBinder` shows one header, chosen from the first character detail. On the Yomitan page `yomitanCategoryTitle` picks the Hanzi or the Kanji key from the source language. So the identical pair never shares a screen. Under a Chinese source the page reads 용어 / 한자 / 빈도 / 한자 빈도 / 고저 악센트 / 발음, a natural list of headers.
- **`yomitan_category_hanzi_frequency` 한자 빈도.** It uses the character word of `word_detail_group_hanzi`, as its comment asks, and is built like its kanji twin. 띄어쓰기 is correct, and it is clearly apart from the word-frequency header 빈도 two rows above.
- **The two extended English comments.** `anki_mode_sentence` 문장 works as the chip beside 단어, as the title of `WorkspaceSentencePage` (whose sibling word page takes the word itself as its title), and as the word of `anki_group_sentence`, which holds the same bytes. `yomitan_category_kanji_frequency` 한자 빈도 matches its newly named Chinese-source twin `yomitan_category_hanzi_frequency` 한자 빈도. Identical values are correct here because the code shows only one of the two.
- **Round 1.** I agree with every point of round 1's report and found no point to differ on. I checked its supporting claims and each one holds: 예문 is `anki_content_examples`, the 간지 ruling is in the full review, the Word tab order is as it says, and the neighbours in the diff are as it says.

**PASS**: 🛑 0 / ❌ 0 / ⚠️ 0 / 💬 0. Not checked: nothing was seen on a device.

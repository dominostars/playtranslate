# Simplified Chinese (values-zh-rCN) localization review

## Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| hymt_legal_message | ❌ | 你目前并未在欧盟、英国或韩国境内**居住或所在**。 | 你目前并未**居住于或身处**欧盟、英国或韩国境内。 | "所在" cannot serve as a coordinate predicate with 居住 — clause (1) of the attestation is ungrammatical. Everything else in the legal block is faithful: §5(b) kept, 欧盟/英国/韩国 enumeration kept, "affirm and warrant" rendered with proper force as 声明并保证. Only this grammar slip needs fixing. |
| onboarding_a11y_title | ⚠ | 在其他应用上层显示 | 显示在其他应用的上层 | Stock Android zh-CN names this permission page "显示在其他应用的上层". Match it so users can find the toggle. Same phrase in `mp_overlay_permission_title`, `mp_overlay_permission_message`（"在其他应用上层显示"权限）and `onboarding_a11y_body`（需要在其他应用上层显示）. |
| quick_tile_add_row_title | ⚠ | 添加快捷设置**磁贴** | 添加快捷设置**图块** | AOSP zh-CN calls QS tiles 图块 (e.g. "按住并拖动即可添加图块"); 磁贴 is Windows/OEM vocabulary. Also `settings_hotkeys_tile_add`（添加磁贴 → 添加图块）. 快捷设置 itself is correct. |
| legacy_engines_removed_message | ⚠ | **你旧版的**离线翻译器 | **你的旧版**离线翻译器 / 旧版离线翻译器 | Possessive misplaced; 你旧版的 is not natural Chinese. |
| overlay_mode_option_furigana | ⚠ | 假名 | 振假名 | Terminology split: furigana = 假名 here, in `hint_label_furigana_lower`, `settings_hotkeys_furigana`, `cd_toggle_inline_furigana`（内嵌假名）and `onboarding_welcome_body`（读音指南（假名…）), but = 振假名 in `anki_content_expression_furigana` / `anki_content_sentence_furigana`. 假名 alone means the kana syllabary, and `anki_content_reading`（单词读音（假名））uses it in *that* correct sense — so the same word names two different things. Standardize the ruby-annotation feature on 振假名. |
| status_no_text | ⚠ | 检测到 %1$s 文字 | 检测到%1$s文字 | Systematic: placeholders that expand to *localized Chinese* language names are wrapped in spaces, producing 汉␠汉 spacing at runtime（"检测到 日语 文字"）. Same pattern: `lang_setup_requires_64bit_msg`（%1$s 的文字识别）, `pack_upgrade_progress_format`(_with_bytes)（正在下载 日语…）, `lang_section_offline_models_subtitle`（…英语 的离线翻译）, `anki_section_description`（创建 英语 抽认卡）, `target_pack_migration_title`/`_message`, `custom_region_edit_title`, `tr_service_status_quota_with_reset_fmt`（6月1日 重置）. Inconsistent with the TTS strings, which correctly omit the space（`tts_language_unsupported_with_engine_message` 不支持%2$s, `tts_voices_section_header` %1$s语音）. Keep spaces only where the value is Latin (model names, engine names, byte sizes — those are all correct). |
| accessibility_dialog_message | 💬 | 设置 → 无障碍 → **已安装的应用** | 已下载的应用 | Stock Android's Accessibility screen section is "已下载的应用" (Downloaded apps). The English source also says "Installed apps", so this is faithful — but the nav path is the one place exact system wording pays off. Also `overlay_icon_a11y_required_message`. |
| onboarding_welcome_body | 💬 | 将屏幕上的文字转换为翻译 | 即时翻译屏幕上的文字 | "转换为翻译" is literal MT-flavored phrasing. |
| onboarding_welcome_tagline | 💬 | 畅玩其他语言游戏 | 畅玩外语游戏 | 外语 is the natural word here. |
| lang_setup_preloading_message | 💬 | 请稍候片刻 | 请稍候 / 请稍等片刻 | 稍候 already contains "a moment"; 稍候片刻 is redundant. |
| update_dialog_view_release | 💬 | 查看版本 | 查看新版本 | "查看版本" reads as "view version number"; the button opens the release page. |
| tts_no_engine_dialog_title | 💬 | 无文字转语音 | 无文字转语音引擎 | As a bare dialog title it reads clipped; adding 引擎 matches the body. |
| anki_sort_field_empty | 💬 | 空值会在发送时导致重复拒绝错误 | 空值会在发送时被视为重复而遭拒 | "重复拒绝错误" is an opaque calque of "duplicate-rejection errors". |

Mechanical rules: no violations found — all `<xliff:g>` inner content intact, placeholders present, `<b>`/`\n`/`\{ \}`/`&lt;img&gt;` preserved, full-width quotes used throughout (no unescaped `'`/`"`), plurals are `other`-only, brand names untouched. The Anki "Example:" samples (聞く, ★★★, noun) are correctly left unlocalized. No Traditional characters found.

## Verdicts

- **Register consistency**: clean — casual 你 throughout, zero 您, concise friendly tone (好的 for OK is consistent and fits the register).
- **Terminology consistency**: strong — 设置/翻译/下载/删除/无障碍/牌组/卡片类型/抽认卡/语言包/快捷键/文字转语音/屏幕截取/叠加层/按流量计费的网络 are uniform; one real split (furigana: 假名 vs 振假名).
- **Android-settings wording**: 无障碍, 按流量计费, 快捷设置, 允许受限设置 all match the OS; misses on "显示在其他应用的上层" and QS "图块", plus the 已安装的应用 nav-path nit.
- **Han/Latin spacing**: Latin/number spacing is uniformly correct, including around placeholders and before full-width punctuation; the only defect is extra spaces around placeholders that expand to Chinese language names (inconsistent with the TTS strings, which get it right).
- **Grammar around placeholders**: good — measure words correct (台显示屏, 个牌组, 颗星), byte/RAM compositions read naturally; one grammar error in the legal clause.
- **Truncation risk**: none — bottom bar items are all two characters (自动/暂停/设置/区域), 截取\n区域 fits the two-line button.
- **Legal text**: faithful and conservative — §5(b), the EU/UK/South Korea list, and 声明并保证 all preserved; fix the (1)-clause grammar before shipping.
- **Overall**: **fix-then-ship** — one legal-text grammar error and two Android-wording alignments; everything else is polish.

---

# Delta review — 2026-06-23 sync (+29 keys)
Scope: Anki pitch/frequency content options, OpenAI custom base URL, Yomitan multi-file import + auto-update, Anki audio picker. Mechanical layer re-verified programmatically (analyzer 0/0; placeholder parity; plural CLDR set; processDebugResources BUILD SUCCESSFUL) — no 🛑.

## Findings (delta)
| name | severity | current | suggested | note |
|---|---|---|---|---|
| yomitan_importing_progress | 💬 | 正在导入第 %1$d / %2$d 个… | 正在导入 %1$d / %2$d… | `第 X / Y 个` mixes the ordinal classifier 第…个 ("the Nth") with a current/total slash, which don't pair cleanly; 第 implies a single ordinal, not "current of total". A bare `%1$d / %2$d` (or `第 %1$d 个，共 %2$d 个`) reads more naturally as progress. Placeholders stay positional/byte-identical; the EN noun-omission intent is preserved either way. Minor — current form is still understandable. |

## Clean areas (delta)
- **Pangu spacing — all 29 keys clean.** Every Han↔Latin/number boundary carries exactly one space (`词频列表（JPMN 风格）`, `自定义 URL`, `高亮单词的 ★ 评级`, `本地或局域网地址`); no space before any full-width punctuation (programmatic scan for ` [，。、？！：；）”]` over the new lines: zero hits); no space between Han runs; numeric/`%n$d` placeholders correctly spaced as Latin runs (`第 %1$d / %2$d 个`, `%2$d 部词典中的 %1$d 部`). Brand names against full-width quotes (`Lapis 的“PitchPosition”`) and the em-dash `https://——http://` (no surrounding space, matching the file's `——` convention at lines 277/279) are both correct. The only spacing "hits" in the double-space scan were XML indentation, not content.
- **Terminology reuse — uniform.** 音高重音 (pitch accent) matches `yomitan_category_pitch_accent`/`yomitan_page_description`; 词频 (frequency) matches `yomitan_category_frequency`/`anki_content_frequency`; 词典 (dictionary) and 导入 (import) match the surrounding Yomitan block; 文字转语音 (TTS) and 音频 (audio) match `settings_cell_tts`/`anki_group_audio`; `无结果` is byte-identical to the established `lang_search_no_results`/`dictionary_status_no_results`; `正在加载…` / `无法加载` follow the file-wide loading pattern (`anki_deck_picker_loading`, `word_detail_more_examples_error`); 自定义 URL matches the 自定义 family; 局域网 (LAN) is the correct Simplified term. The 风格 (label) vs 样式格式 (desc) pairing tracks EN's own "JPMN style" vs "styled format" distinction, not a split.
- **Register — casual 你 throughout, zero 您;** concise friendly tone consistent (请使用…, 请仅在…卡片上使用). No formal/informal mixing introduced.
- **Plurals / measure words — both collapsed to a single `other` with the right classifier:** 部 for 词典 in `yomitan_import_summary_count` (`%2$d 部词典中的 %1$d 部`, positionally-reordered placeholders, byte-identical spans), 项 for elided names in `yomitan_import_summary_more` (`+%1$d 项`). Generic 个 in the progress string is acceptable (noun deliberately omitted in EN).
- **Short-label truncation — none.** Anki audio cells (`无结果`, `正在加载…`, `无法加载`), picker title (`音频`), source names (`文字转语音`, `Wikimedia Commons`), and the Advanced header (`高级`) are all short; no overflow risk.
- **The `Example:` / quoted-field-name rule — honored.** `anki_content_pitch_position_desc` renders `示例：0,2` with the `0,2` sample left verbatim (matching the file's `示例：聞く`/`示例：★★★` precedent), and the Anki field names (`“PitchPosition”`, `“PAOverride”`, `“Frequency”`, `“FrequenciesStylized”`, `“FreqSort”`, `“FrequencySort”`) are kept as-is in straight English inside full-width quotes — correctly not flagged.
- **`<xliff:g>` integrity:** all brand spans (Lapis/JPMN) and `%1$d`/`%2$d`/`%1$s` placeholders byte-identical to EN; reordering in `yomitan_import_summary_count` is a legal positional move only.

Net: no 🛑/❌/⚠️ in the delta — one 💬 nit (`yomitan_importing_progress` classifier phrasing). The +29 keys are ship-ready as-is.

---

# Delta review — 2026-07-14 sync (174 keys)

Scope: the 170 newly translated + 4 English-changed keys (History screen, Advanced LLM
configuration + prompt editor, in-app updater, game-audio trim, translation-service
management, single-app capture, 38 `misc_*` dictionary chips).

**Mechanical layer verified programmatically — no 🛑.** All 174 keys present; every
`%n$s`/`%d` placeholder matches EN; all `<xliff:g>` spans byte-identical to EN (inner
content + `id` + `example`); `\n` preserved in `floating_menu_capture_screen`; the bare
Latin keyword tokens `{text} {strings} {N} {source} {source_code} {target} {target_code}`
are byte-identical in all six strings that carry them in running prose; zero raw `'`/`"`;
`settings_yomitan_count_summary` is correctly `other`-only (zh CLDR); `name=` untouched.
The three hits in the automated diff are all expected: the zh plural collapses EN's
`one`+`other` to `other`, `Download &amp; install` correctly becomes 下载并安装 (no
ampersand), and the `\n` escape trips the Han/Latin adjacency scan.

## Findings (delta)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| `llm_prompt_row_system_subtitle`, `llm_prompt_advisory_too_long` | ⚠️ | 发送给云端和**本地** LLM 翻译器…；**本地模型**可能会变慢… | 发送给云端和**设备端** LLM 翻译器…；**设备端模型**可能会变慢… | **本地 is already taken on this exact page.** The committed `llm_backend_base_url_invalid` (line 701) reads “http:// 仅允许用于**本地**或局域网地址” — there 本地 means *localhost/LAN*. A Custom provider legitimately **is** a self-hosted LLM at a local URL (LM Studio), so “本地 LLM 翻译器” is genuinely ambiguous between *on-device (in-app MNN)* and *the server on my PC* — a distinction the sentence exists to draw. 设备端 is unambiguous and gives a clean parallel 云端 ↔ 设备端 (端侧 also works). EN’s own on-device/offline split is fine to mirror; it is 本地 specifically that collides. |
| `misc_honorific`, `misc_humble` | ⚠️ | 尊敬语 / 谦让语 | **敬辞** / **谦辞** | These are Chinese renderings of the *Japanese* grammar terms 尊敬語/謙譲語, not Chinese lexicographic labels. 现代汉语词典 marks these senses 〈敬〉/〈谦〉 → 敬辞/谦辞. The chips also render on **Chinese** source words (zh is a supported source language), where 敬辞/谦辞 is what a dictionary actually says; and both are 1 char shorter, which the width-constrained chip wants. `misc_polite` 礼貌语 can stay — the cluster remains three-way distinct. Counter-argument for the record: for a JA learner reading a Chinese UI, 尊敬语/谦让语 are the textbook terms, and the EN comments do cite sonkeigo/kenjougo. Not wrong, but not the canonical label. |
| `misc_obsolete` | ⚠️ | 废弃 | **废语** (or 已废) | 废弃 is a verb — “to discard / abandon” (废弃的工厂). As a bare chip it reads like *deprecated equipment*, not a dictionary register label. 废语 is the lexicographic term, is 2 chars, and lands parallel to `misc_archaic` 古语 — making the obsolescence cluster read as one family: 古语 / 废语 / 过时 / 历史词. |
| `audio_source_game_enable_hint` | ⚠️ | **未在录制**——开启后即可录制游戏音频，供以后的卡片使用 | **当前未录制**——开启后即可录制游戏音频，供以后的卡片使用 | 未在 + verb is a formal-written construction (未在规定期限内…) and reads stiff/MT-ish as a negative progressive in a casual switch subtitle; natural Chinese negates 正在录制 as 当前未录制 / 尚未录制. Rest of the string is good — 供以后的卡片使用 correctly preserves EN’s “future cards, not the one being edited” nuance. |
| `update_error_signature` | ⚠️ | 此更新**无法覆盖当前版本安装**。请从 GitHub 手动安装。 | **无法在当前版本上覆盖安装此更新。**请从 GitHub 手动安装。 | 覆盖安装 is a fixed compound (“install over”); splitting it as 覆盖…安装 leaves the sentence garden-pathing between “cannot overwrite the current version, [then] install” and “cannot overwrite the current version’s install”. Keeping 覆盖安装 intact fixes it. |
| `misc_offensive`, `misc_nonstandard` | 💬 | 冒犯 / 非标准 | 冒犯语 / 不规范 | 冒犯 is a transitive verb (“to offend”); as a standalone chip 冒犯语 reads as a label. 不规范 is the lexicographic term for a nonstandard form (非标准 is the spec/technical sense). Both are legible as-is — and 非标准 does buy a nice parallel with 非正式 — so this is optional polish, not a defect. |
| `stream_kind_prompt_message` | 💬 | 共享**单个**应用与共享整个屏幕时… | 共享**一个**应用与共享整个屏幕时… | The dialog’s own buttons are 共享一个应用 / 共享整个屏幕 (AOSP wording, correctly used). The body matches the whole-screen button verbatim but says 单个 for the other — so one half cross-references the button and the other doesn’t. Aligning to 一个 lets the user map prose → button on both. |
| `update_unknown_sources_message` | 💬 | …请在即将打开的设置页面中允许 PlayTranslate 安装应用更新。 | …请在即将打开的设置页面中开启“**允许来自此来源的应用**”。 | Android zh-CN calls the screen 安装未知应用 and the per-app switch **允许来自此来源的应用**. Naming the switch is the one place exact system wording pays off. **Note this is an EN-source question, not a zh defect** — the English also declines to name the toggle, so this should be decided for all 12 locales at once (or not at all). |
| `probe_initializing` | 💬 | 正在初始化… | 初始化… | Consistent with the file’s 正在X… family (正在验证…/正在查询…/正在加载…), so keeping it is defensible. Flagged only because the brief calls it a truncation risk: the chip sits beside a checker swatch, and 5 Han glyphs + ellipsis is the widest thing on it. 初始化… drops 2 glyphs with no loss. |
| `settings_debug_log_trace` | 💬 | 记录翻译日志**追踪** | 记录翻译日志**轨迹** | 追踪 is the verb “to trace”; as the object of 记录 it noun-piles. 轨迹 (or 跟踪记录) reads as a thing that gets recorded. Debug-only string, lowest priority; the 记录X pattern matches the committed `settings_debug_log_pinhole`. |
| `misc_manga_slang`, `misc_euphemistic` | 💬 | 漫画用语 / 委婉语 | 漫画俚语 / 婉辞 | Optional. `misc_slang` is 俚语, so “manga **slang**” → 漫画用语 quietly drops the slang nuance (though 网络用语 for internet slang is genuinely the natural Chinese term, so the family is not uniform in EN either). 婉辞 is the 2-char lexicographic label vs 3-char 委婉语. Both current forms are correct and clear — listed for completeness only. |

## The 38 `misc_*` chips — cluster audit

All 38 labels are **distinct** (no two chips share a string), and every one is a real
Chinese term rather than a gloss of the English. Lengths: 20 × 2 chars, 10 × 3, 8 × 4
(the 4s are 仅用假名 / 仅用汉字 / 四字成语 / 女性用语 / 男性用语 / 网络用语 / 漫画用语 /
诗歌用语 — all inherently multi-concept, and shorter than their English source). The
sibling `pos_*` family tops out at 3 (形容词/助动词/缩略形), so the misc set runs one glyph
wider at the extreme; acceptable, and no candidate for shortening is both shorter *and*
as clear.

The four must-stay-distinguishable clusters:

| cluster | rendered | verdict |
|---|---|---|
| offensiveness | 贬义 · 冒犯 · 粗俗 · 蔑称 | **distinct.** 贬义 (derogatory *sense*) vs 蔑称 (a contemptuous *appellation*) vs 粗俗 (crude) vs 冒犯 (offensive) all separate cleanly. Only 冒犯’s verb form is a nit (above). |
| obsolescence | 古语 · 废弃 · 过时 · 历史词 | **distinct**, but 废弃 is off-register (above). 古语 / 过时 / 历史词 are all canonical. |
| informality | 口语 · 非正式 · 亲昵 · 俚语 | **clean — no findings.** All four are canonical lexicographic labels and mutually unmistakable. Note the translator correctly used 俚语 for slang and did **not** reach for 俗语 (which means *proverb/common saying*, not slang) — a trap this set walks straight past. |
| honorifics | 尊敬语 · 谦让语 · 礼貌语 | **distinct**, but the first two are JA-grammar calques (above). |

Correct per the glossary’s explicit hard constraints: `misc_yojijukugo` = **四字成语**
(exactly the prescribed zh term, not romanized); `misc_kana_only` / `misc_kanji_only` =
仅用假名 / 仅用汉字 (kana and kanji kept as the established terms). Also canonical and
worth naming: 拟声词, 贬义, 方言, 口语, 书面语, 惯用语, 比喻, 罕用, 儿语, 爱称, 新词,
诙谐, 敏感, 讽刺 (讽刺 is clearer here than the rhetorical 反语), 蔑称, 历史词.

## Clean areas (delta) — checked, no findings

- **移除 / 删除 / 清空 stay perfectly distinct**, which is the glossary’s headline risk.
  Services are **移除**d (`tr_service_delete_cd` 移除服务, `tr_service_remove_confirm`,
  `tr_service_remove_title_fmt`), history entries and models are **删除**d
  (`history_action_delete`, `history_delete_confirm_title`, `settings_ocr_disable_delete`),
  and clear-all is **清空** (`history_clear_menu`, `history_clear_confirm_title`).
  `tr_service_remove_message` even carries **both** in one sentence exactly as EN does:
  “将该服务从列表中**移除**，并**删除**已保存的 API 密钥”. Note the translator was not
  tricked by the key *name* `tr_service_delete_cd` (EN: “Remove service”) into writing 删除.
- **Homograph trap avoided.** `update_error_downgrade` = 下载的版本**不比**已安装的版本**新**。
  The 不比…新 negative comparative is exactly right, and the 更新 = *update* / *newer*
  ambiguity that would invert this sentence never arises.
- **The Chinese-expanding-placeholder spacing rule is now RIGHT** — and this delta is the
  first batch to get it right. `hotkey_show_hint_title` (长按以显示%1$s),
  `hotkey_auto_hint_title`, `hotkey_auto_hint_dialog_title` all omit the space, because
  `%1$s` fills with 假名/拼音. That is precisely the systematic defect the full review
  filed against the committed file (`status_no_text` et al.). Every Latin/digit-filling
  placeholder in the delta correctly *keeps* its spaces (`由 %1$s 识别`, `下载大小：%1$s`,
  `已选 %1$s 秒`, `还需 %1$s`, `已导入 %d 部词典`). Zero regressions.
- **Pangu / punctuation: programmatically clean.** Zero half-width `,.?!:;` after Han;
  zero spaces before full-width punctuation; zero missing Han↔Latin spaces (`选择 OCR 工具`,
  `LLM 高级配置`, `输入你的后端 URL`, `从 GitHub 获取更新`); full-width （）：？ throughout;
  no double spaces. 破折号 —— used natively in 5 delta strings, correct.
- **`ocr_source_label` mirrors `translation_source_label` structurally**, per the hard
  constraint: committed 由 %1$s **翻译** → delta 由 %1$s **识别**. It also reuses the app’s
  own OCR verb (识别, cf. `lang_setup_requires_64bit_msg` 文字识别) rather than calquing
  “scanned” as 扫描. This is the single best-executed string in the delta.
- **“Captured” = 截取, one verb, no second one introduced.** `history_toggle_subtitle`,
  `settings_cell_history_summary_on/off`, `history_empty_off`, `error_capture_blocked_secure`,
  `error_single_app_not_fullscreen` all use 截取, matching the committed 屏幕截取 /
  截取游戏画面. And `floating_menu_capture_screen` = 截取\n屏幕 is a byte-parallel of the
  committed `floating_menu_btn_capture_region` = 截取\n区域 — same two-line shape, fits.
- **Terminology reuses the committed file rather than inventing.** 提供商
  (`llm_backend_provider_label`) matches `tr_service_order_footer`; 翻译服务 matches
  `settings_cell_translation_services`; 密钥 matches the whole API-key family; 查询用量
  matches the committed `tr_service_status_loading` (正在查询用量…); 查询 for lookup matches
  查询单词/词典查询; 开/关 in `settings_cell_history_summary_*` matches
  `capture_lifecycle_state_on/off`; the ` · ` separator has six committed precedents;
  按流量计费的网络 in `update_dialog_metered_note` is the exact params-doc metered term;
  文字转语音 in `game_audio_trim_use_tts` matches `settings_cell_tts`; 后备方案 in
  `llm_status_low_memory_badge` matches `tr_service_offline_footer`. `settings_ocr_disable_manga_msg`
  reuses the committed `bergamot_disable_message` phrasing almost verbatim (保留已下载的模型，
  …还是删除它以释放空间), and `settings_ocr_disable_delete` is byte-identical to the committed
  `bergamot_disable_delete` (删除模型).
- **One noun for “prompt”: 提示词**, across all 20 `llm_prompt_*` keys, never 请求/查询.
  “keyword” = 关键词, kept distinct. Sibling dialog buttons are uniformly verb-form
  (放弃 / 仍然保存 / 重置 / 保留模型 / 删除模型).
- **Measure words / plurals.** `settings_yomitan_count_summary` is `other`-only with 部
  (已导入 %d 部词典) — matching the committed `yomitan_import_summary_count` (%2$d 部词典中的
  %1$d 部). `tr_service_status_usage_today_fmt` = 今日：%1$s **个** token — 个 is the correct
  and standard classifier for tokens in Chinese LLM copy. `update_error_no_space` needs no
  classifier for a byte size and uses none (还需 230 MB). All three read correctly with a real
  value dropped in.
- **Register: casual 你 throughout, zero 您** (programmatically confirmed across all 174).
  Simplified only; no Traditional characters.
- **The deliberate decisions were respected.** `stream_kind_share_one_app` / `_entire_screen`
  = 共享一个应用 / 共享整个屏幕, which is AOSP SystemUI’s own zh-CN wording (not a fresh
  translation). `llm_prompt_kw_source_desc` / `_target_desc` keep **Japanese** / **English**
  in Latin, correctly, because those are the literal runtime expansions.
  `llm_status_low_memory_badge` left untouched with its native ——.
- **The EN `<!-- comment -->` was actually read**: `settings_ocr_use_manga_subtitle` renders
  “Not recommended for auto” as 不建议用于**自动翻译** — the comment’s clarification, not the
  literal “auto”. `game_audio_trim_save`/`_play` keep EN’s *selection* noun as one term
  (使用/播放**所选片段**). `game_audio_trim_no_audio` = 不使用音频 correctly reads as the
  *action* (send the card with no audio), not a status.
- **`update_dialog_view_release`** — the prior full review’s 💬 (查看版本 “view version
  number”) is resolved by this sync: EN changed to “View release notes” and zh now reads
  查看更新说明. Closed.

**Net: 0 🛑, 0 ❌, 5 ⚠️, 6 💬.** No mistranslation, no inverted logic, no broken
cross-reference, no mechanical defect anywhere in the 174. The ⚠️s are one real
terminology collision (本地), two lexicographic-label register calls in the chip set, and
two prose-naturalness slips. This is the strongest of the deltas reviewed against this
file so far — notably, it *fixes* the placeholder-spacing class of bug rather than
extending it. **Ship after the five ⚠️s.**

---

# Delta review round 2 — 2026-07-14

Fresh independent re-derivation of all 174 delta keys after round 1's twelve corrections
were applied. Primary target: **regressions introduced by the fixes.** Round-1 findings
were read only to know *what changed*; every string below was re-derived from the English
source + its `<!-- comment -->`.

**Mechanical layer re-verified programmatically — no 🛑.** All 174 keys present; every
`%n$s`/`%d` matches EN; all `<xliff:g>` spans byte-identical (inner + `id` + `example`);
`{text} {strings} {N} {source} {source_code} {target} {target_code}` byte-identical in all
six prose strings that carry them; `\n` preserved in `floating_menu_capture_screen`; zero
raw `'`/`"`; zero half-width `()`; zero half-width `,.?!:;` after Han; zero spaces before
full-width punctuation; no double spaces; `settings_yomitan_count_summary` correctly
`other`-only; file parses as valid XML; **zero 您** and **zero Traditional characters**
across all 174. The three automated-diff hits are the expected artifacts (zh plural
collapse, `Download &amp; install` → 下载并安装, the `\n` escape).

## Findings (delta, round 2)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| `llm_prompt_advisory_too_long` | 💬 | 此提示词很长。设备端模型可能会变慢或**耗尽上下文**。 | …可能会变慢或**耗尽上下文窗口**。（或 **超出上下文长度**） | Round 1 fixed the *first* half of this sentence (本地→设备端) and left the second. 上下文 on its own is not obviously a consumable, so bare 耗尽上下文 ("exhaust the context") reads a beat oddly; Chinese LLM copy consumes the 窗口 or exceeds the 长度. Not a regression — a round-1 miss. Clear as-is, so 💬 only. |
| `settings_llm_context_subtitle` | 💬 | …让代词和**名称**的翻译更加一致。 | …让代词和**专有名词**的翻译更加一致。 | 名称 connotes the designation *of a thing* (产品名称/公司名称). What this feature actually stabilises across lines is character names, place names, item names — 专有名词 is the translation-industry term and covers all three. EN's bare "names" is the ambiguous one; zh can be precise for free. |
| `history_clear_confirm_message` | 💬 | 所有已保存的**文本**都将从此设备上删除。 | 所有已保存的**记录**都将从此设备上删除。 | The screen's unit of content is a 记录 (`history_delete_confirm_title` 删除这条**记录**？), but the clear-all body switches to the mass noun 文本, weakening EN's countable "Every saved **line**". Optional: 文本 does tie back to 文本历史记录 (`history_toggle_title`), so the current form is defensible. |

## Regression audit — the twelve strings round 1 changed

Each re-derived from scratch, then checked for a new collision and for an orphaned sibling.

| changed string | verdict |
|---|---|
| `llm_prompt_row_system_subtitle`, `llm_prompt_advisory_too_long` (本地 → 设备端) | **Correct, and complete.** 本地 now appears in **zero** delta strings; its only occurrence file-wide is the committed `llm_backend_base_url_invalid`, where it means *localhost/LAN* — the collision is fully resolved. No orphan: those two were the only delta strings carrying EN "on-device". |
| `misc_honorific` / `misc_humble` (→ 敬辞 / 谦辞) | **Correct.** These are the 现代汉语词典 labels 〈敬〉/〈谦〉, and they are what a *Chinese*-source dictionary entry actually says — which matters, since zh is a supported source language and these chips render on Chinese words. Still three-way distinct against `misc_polite` 礼貌语. |
| `misc_obsolete` (→ 废语) | **Correct.** 废弃 was a verb ("to discard"); 废语 is a register label and lands parallel to `misc_archaic` 古语, so the obsolescence cluster now reads as one family. |
| `misc_offensive` (→ 冒犯语) | **Correct.** 冒犯 alone was a transitive verb. The chips do not truncate, so the extra glyph costs nothing. |
| `misc_nonstandard` (→ 不规范) | **Correct.** 非标准 is the spec/technical sense; 不规范 is the lexicographic one. The lost 非正式/非标准 rhyme is not worth the wrong sense. |
| `audio_source_game_enable_hint` (→ 当前未录制) | **Correct.** Reads as a natural negative progressive; 供以后的卡片使用 still carries EN's "future cards, not this one" nuance. Consistent with the block's 录制 (`anki_game_audio_row_title`, `_permission_denied`). |
| `update_error_signature` (→ 无法在当前版本上覆盖安装此更新。) | **Correct.** 覆盖安装 is intact as one compound, and the garden-path is gone. |
| `stream_kind_prompt_message` (单个 → 一个) | **Correct.** Both halves of the body now byte-match their buttons (共享一个应用 / 共享整个屏幕). The translator's 与 (rather than 和) is load-bearing: "A**与**B…并不相同" forces the contrastive reading, so 一个 does not garden-path into "share one app **and** the whole screen". 单个 survives only in two committed, unrelated strings (`anki_content_frequency_harmonic_desc`, `yomitan_single_dict_title`) where it is correct. |
| `error_capture_blocked_secure` (→ 被截取的应用) | **Correct, and better than EN.** EN's "this app" is genuinely ambiguous with PlayTranslate itself; the `<!-- comment -->` says "the captured app", which is what zh now renders. It also matches its sibling `error_single_app_not_fullscreen` (被截取的应用未占满屏幕). |
| `settings_debug_log_trace` (→ 记录翻译日志跟踪信息) | **Correct — and it improved on round 1's own suggestion.** 跟踪 (not 轨迹) is the file's established noun for *trace*, anchored by the committed `crash_dialog_message` 堆栈跟踪 ("stack trace"); 信息 nominalises it so 记录…跟踪 can't be misread as two verbs. Length matches the sibling debug rows (记录实时模式针孔指标). |

## The 38 `misc_*` chips — post-fix cluster re-audit

**All 38 labels are distinct** (verified programmatically against the string set). Since
`renderMisc` ends in `.distinct()`, this is the load-bearing property, and none of round
1's five label edits collapsed a pair. Lengths are now 21 × 2 chars, 9 × 3, 8 × 4 — the
edits shifted two labels shorter (敬辞/谦辞) and one longer (冒犯语), net-neutral. No label
contains ` · ` or `/`, so neither the misc join (`" · "`) nor the inflection join (`", "`)
can be spoofed.

| cluster | rendered | verdict |
|---|---|---|
| offensiveness | 贬义 · 冒犯语 · 粗俗 · 蔑称 (+ 敏感) | **distinct and separable.** 贬义 (derogatory *sense*) / 冒犯语 (offensive *language*) / 粗俗 (crude) / 蔑称 (contemptuous *appellation*) / 敏感 (sensitive) — five labels, five concepts, no overlap. |
| obsolescence | 古语 · 废语 · 过时 · 历史词 | **distinct and separable.** Now one coherent family; 罕用 (rare) sits adjacent without colliding. |
| informality | 口语 · 非正式 · 亲昵 · 俚语 | **clean.** Unchanged by round 1 and still the best-executed cluster (俚语 for slang, correctly *not* 俗语). 不规范 joins the neighbourhood without colliding with 非正式. |
| honorifics | 敬辞 · 谦辞 · 礼貌语 | **distinct and separable.** 敬辞 elevates the addressee, 谦辞 lowers the speaker, 礼貌语 is the polite register — exactly the 尊敬語/謙譲語/丁寧語 three-way. The suffix set is now mixed (辞/语), but Chinese dictionary labels are natively heterogeneous (〈书〉〈口〉〈敬〉〈谦〉), so this is not a defect. |

## Clean areas (delta, round 2) — checked, no findings

- **云端 ↔ 设备端 reads unambiguously.** The delta now carries a five-way term system with
  **zero overlap**, mirroring EN's own five: cloud = **云端** (`llm_prompt_row_system_subtitle`,
  `llm_prompt_row_batch_subtitle`), on-device = **设备端** (the two fixed strings), online =
  **在线** (`settings_llm_context_subtitle`, `tr_service_add_online`), offline = **离线**
  (committed only — zero delta hits), localhost/LAN = **本地** (committed only — zero delta
  hits). The 端…端 suffix parallel in 发送给**云端**和**设备端** LLM 翻译器 makes the contrast
  crisp in a way 本地 never could. The mapping is one-EN-term-to-one-zh-term throughout.
- **移除 / 删除 / 清空 remain three distinct verbs**, and the committed 清除 is a correctly
  scoped fourth. 移除 = take out of a container (`tr_service_remove_*`, `tr_service_delete_cd`
  移除服务 — the key *name* says "delete" and did not mislead the translator); 删除 = destroy
  (`history_action_delete`, `history_delete_confirm_title`, `settings_ocr_disable_delete`);
  清空 = empty a collection (`history_clear_menu`, `history_clear_confirm_title`); 清除 =
  clear an input field (committed `btn_clear`, `lang_search_clear_cd`, `dictionary_clear_query`).
  `tr_service_remove_message` still carries 移除 **and** 删除 in one sentence exactly as EN does.
  EN "Clear" maps to two zh verbs — but that is correct differentiation (you 清空 a list, you
  清除 a box), not a split.
- **Measure words — every counted noun re-read with a real value.** 部 for dictionaries
  (`settings_yomitan_count_summary`: 已导入 3 部词典; and correct at count = 1); 个 for tokens
  (`tr_service_status_usage_today_fmt`: 今日：12,345 个 token) and for phrases
  (`llm_prompt_advisory_missing_count`: 多少个短语); 条 for history entries
  (`history_delete_confirm_title` 这条记录, `history_empty_none` 逐条出现); 行 for lines of
  context; 秒 / MB used bare as units, correctly taking no classifier
  (`game_audio_trim_duration`, `update_error_no_space`). No missing or wrong classifier.
- **Placeholder spacing survived the fixes intact.** Re-verified all 20 placeholder-bearing
  delta strings with real values dropped in. `hint_label` resolves to **假名注音** or **拼音**
  — both Chinese — so `hotkey_show_hint_title` (长按以显示假名注音), `hotkey_auto_hint_title`
  and `hotkey_auto_hint_dialog_title` are right to omit the space, and the last is
  byte-identical to the committed `live_mode_auto_with_hint` (自动%1$s). Every Latin/digit
  placeholder correctly keeps its spaces (由 PaddleOCR 识别, 下载大小：128 MB, 还需 230 MB,
  移除 OpenAI？, 密钥 ••••4f2a). No space after full-width ：or ，(开启该权限时，Android 可能…),
  none before ）or ？. Zero regressions.
- **Full-width punctuation — programmatically clean.** No half-width `()`, no half-width
  `,.?!:;` after Han. Full-width （）：？，。used throughout; 破折号 —— native and correct in the
  five strings that carry EN's em dash (the locale exemption applies). The half-width `/` in
  点按以启动/停止… matches the committed `inflection_passive` 被动/可能.
- **Truncation — none, including the one row worth measuring.** `activity_game_audio_trim.xml`
  puts three buttons in a single horizontal row; zh (改用文字转语音 / 不使用音频 / 使用所选片段
  = 18 Han glyphs) is **narrower** than the EN it already ships with ("Use TTS instead" /
  "No audio" / "Use selection"). Same for the hotkey rows (点按以启动/停止自动假名注音 < "Tap to
  start/stop Auto Furigana"). The misc chips wrap rather than ellipsize, so length is moot there.
- **Register unchanged by the fixes: casual 你, zero 您, zero Traditional characters** across
  all 174 (programmatic). 开/关 in `settings_cell_history_summary_*` still matches the
  committed `capture_lifecycle_state_on/off`.
- **One noun per concept, still.** 提示词 across all 20 `llm_prompt_*` keys (never 请求/查询);
  关键词 for keyword; 请求 for the wrapped request; 上下文 for context; 短语 for phrase (vs 文本
  for text, mirroring EN's own phrases/text split); 截取 for capture, 截图 for screenshot
  (matching committed `anki_screenshot_remove_content_description`); 查询 for both word lookup
  and usage check (two EN verbs, one zh verb — but in unconfusable contexts, and 查询用量 matches
  the committed `tr_service_status_loading`).
- **No logic inversions.** Re-read every negative/conditional: `update_error_downgrade`
  (不比…新), `settings_ocr_use_manga_subtitle` (不建议用于自动翻译), `settings_llm_context_subtitle`
  (仅限在线), `audio_source_game_enable_hint` (供**以后**的卡片使用), `game_audio_trim_no_audio`
  (不使用音频 — the action, not a status), `history_empty_off`, `update_unknown_sources_message`
  (已下载的更新会被保留). All correct.
- **Out-of-scope FYI, no action:** the delta's 账号 (`service_account_required*`,
  `service_no_account_required`) is the right word for a sign-up account, but the *committed*
  `crash_dialog_message` says 账户信息 for the same EN "account". Committed and outside the
  delta, so not filed — noted only so it isn't rediscovered as a delta defect next round.

**Net round 2: 0 🛑, 0 ❌, 0 ⚠️, 3 💬.** All twelve round-1 fixes are correct; none
introduced a collision, a broken agreement, or an orphaned sibling, and one
(`settings_debug_log_trace`) improved on the suggestion it was given. The 38 misc labels
remain mutually distinct — the property `.distinct()` depends on — and all four clusters
stay separable. The three 💬s are optional polish on strings that are already clear.
**SHIP.**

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
| `settings_ocr_note_mlkit` | ⚠️ | "即使画面文字很多也很快" | "即使画面文字很多也迅速" | The English comment forbids reusing the literal Fast tier label; the first pass reused 快, the same word as `ocr_label_paddle_fast`, so the two rows read as the same tier sitting side by side in one list. |

### Clean areas (delta) — checked, no findings

Pangu spacing audited on every new string that mixes scripts — 「PlayTranslate 需要相机权限」, 「此 PDF 有密码保护」, 「PDF 和漫画压缩包」, 「已导入 <xliff:g>%d</xliff:g> 部词典」, 「<xliff:g>%d</xliff:g> 行」 — and deliberately suppressed around the language placeholder in `image_import_no_text` and `camera_snapshot_no_text`, which fill with Chinese (未在此图像中检测到%1$s文字), matching the committed `status_no_text`. The em dash in `camera_no_text_hint` is written —— per the locale's rule. 你 throughout, no 您. 自启动 and 无限制 in `a11y_stuck_message_xiaomi` are MIUI's own Chinese labels, so the setting is findable. 截取 kept as the capture verb (matching 截取与叠加层 and 正在截取画面); 快照 for the camera freeze-frame stays distinct from 截图, which `anki_group_screenshot` owns. 引擎 (engine) / 工具 (tool) / 模型 (model) stay three separate nouns — all three meet in `settings_ocr_delete_camera_import_note`. Plurals `other` only, with 部 / 行 measure words.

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

Independent review — the reviewer did not write these translations. Scope is the eight
keys added by the working diff: `card_words_in_sentence`, `anki_added_sentence_success`,
`anki_added_word_success`, `game_audio_zoom_hint`, `anki_first_field_unmapped`,
`anki_first_field_empty`, `history_hide_translations_toggle_title`,
`history_hide_translations_toggle_subtitle`. The locale's translator agent was killed
before its own self-verification pass, so the mechanical layer was re-run from scratch
here rather than trusted.

Mechanical layer verified programmatically over the delta: all eight keys present, no
duplicates, no extras; every `<xliff:g>` span byte-identical to EN in inner content, `id`
and `example`, and none re-indexed, split or reordered; placeholder multisets identical
to EN (`%1$s` ×1 in both first-field strings, none elsewhere); `<b>`, `\n`, `\{ \}`,
`&lt;/&gt;/&amp;` counts match; no unescaped `'` or `"`; `name="…"` untouched; brand name
Anki left untranslated and outside the translated run. Anchor positions confirmed against
English document order — each new key sits between the same two neighbours it has in
`values/strings.xml` (`word_detail_common` → `card_words_in_sentence`;
`anki_added_no_audio` → `_sentence_success` → `_word_success` → `anki_adding_in_progress`;
`audio_source_game_enable_hint` → `game_audio_zoom_hint` → `game_audio_trim_duration`;
`anki_field_mapping_unconfigured` → `_unmapped` → `_empty` → `anki_models_unavailable`;
`history_capture_image_toggle_subtitle` → the two `history_hide_translations_*`
→ `history_live_session_title`). The one apparent order divergence at
`card_words_in_sentence` is the file's long-standing placement of the whole `pos_*` block
near the end, not a misplacement of the new key. **No 🛑 build-breaking issues.**

### Findings (delta)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| `game_audio_zoom_hint` | 💬 | 双指张合可显示更多或更少的音频 | 双指张合可查看更多或更少的音频 | The pinch term itself is right — 双指张合 is AOSP/Google's own zh-CN wording, not 捏合 — and the caption fits the cell. Only the verb is a shade off: 显示 makes the app the actor, while Chinese gesture hints put the user there (双指张合可查看更多内容). 显示更多或更少的音频 also tracks the English word-for-word, and "less audio" is looser in Chinese than in English, where the waveform makes it obvious. Optional; the current text is grammatical and clear. |

### Clean areas (delta) — checked, no findings

**The two one-tap toasts pattern-match their family.** `anki_added_sentence_success` /
`anki_added_word_success` reuse `anki_added_no_audio`'s exact tail 已添加到 Anki rather
than inventing a second "added to Anki" phrasing, and they name the card shape with the
same two words the mode switch uses — 句子 from `anki_mode_sentence`, 单词 from
`anki_mode_word` — which is the whole point of these strings (one-tap applies the
remembered mode silently, so the toast is where it becomes visible). 卡片 for "card"
matches `anki_send_failed_title` / `anki_card_type_*`, and stays distinct from 抽认卡,
which `anki_permission_rationale_message` uses for "flashcard".

**笔记 is the right word and is used consistently.** It is Anki/AnkiDroid's own zh-CN term
for a note (against 卡片 for card, 牌组 for deck), so the note-vs-card distinction the two
first-field strings depend on survives: `anki_first_field_empty` keeps 该卡片 / 每张卡片
for the card and 识别笔记 for the note, exactly mirroring English. Both strings use 笔记 —
no drift between them. Worth recording that 笔记 appears nowhere else in this locale,
because the app renders Anki's *note types* as 卡片类型 throughout (mirroring English's own
"card type" choice), so a user meets 笔记 for the first time here. That is inherited from
the English source, not a translation defect, and both strings name Anki as the actor
(Anki 使用第一个字段来识别笔记), which frames 笔记 as Anki's concept rather than the app's.
No change recommended.

**Toast clamp has margin.** `anki_first_field_unmapped` renders 20 Han characters plus
`Anki` and the field name — about 48 half-width columns with the `Key` example, against
English's 52 for the same string. It is *shorter* than the source it was clamped for, so
the Android 12+ two-line ceiling is no tighter here than in English, and no accuracy was
traded for brevity. `anki_first_field_empty` is a full alert, where its 51 characters are
fine.

**Quoting and punctuation follow the file's house style.** The field name is wrapped in
full-width “ ” in both first-field strings — the locale's registered quote pair, and the
same convention already used for inline names in `anki_content_source_pick_title`
(映射“%1$s”), `anki_card_type_basic_no_mapping` (“正面”和“背面”) and
`anki_permission_rationale_message` (点按“继续”). Full-width ，。 throughout; no half-width
punctuation leaked in.

**Pangu spacing audited on every mixed-script string.** 已添加到 Anki and 以便 Anki 识别 take
the single Han↔Latin space; 字段为空。Anki 使用 correctly takes *no* space after the
full-width 。 before the Latin run; and no space is inserted inside “%1$s”, where the
quotes are full-width — correct on both counts. The Han-only strings need none.

**History terminology is the established one, not a second coinage.** 译文 for
"translation" matches `section_translation`, `anki_group_translation`,
`cd_copy_translation` and `cd_toggle_translation_visibility` — and is the right half of
the 译文/翻译 pair, since the toggle hides the translated *text*, not the act. 截取到的 is
the app's committed capture verb in exactly the participle form
`history_toggle_subtitle` (将截取到的句子保存在此设备上) and
`settings_cell_history_summary_on` (截取到的句子记录) already use, so no second capture
verb was introduced. 文字 rather than 文本 is the correct pick of the file's two words for
"text": 文字 is what the OCR reads (`status_no_text` 检测到%1$s文字), which is what a
History row holds. 点按 matches the file's tap verb, and 记录 matches
`history_delete_confirm_title` / `history_clear_confirm_message` for a history entry.

**`card_words_in_sentence` matches the app's own header style.** 句子中的单词 parallels
`anki_group_words_count`'s 卡片内的单词 — the same 「…的单词」 shape — so the baked-in card
header and the editor group header read as one system. The compact 句中单词 (the analogue
of ja 文中の単語) would also work, but breaking the parallel to save two characters is not
worth it on a header with no width constraint; the card CSS's ALL CAPS is a no-op on Han.

**Register and script.** None of the eight strings addresses the user with a pronoun, so
the 你 / never-您 rule is not contacted; no 您 was introduced. Simplified characters only
(单 显 请 为 识 别 笔 记 该 张 须 隐 译 点). Measure word 张 correctly applied to 卡片 in
`anki_first_field_empty`. Grammar re-read with real values substituted for `%1$s` — both
`Key` and a longer free-form name like `Expression (Japanese)` — reads correctly in both
first-field strings, since the placeholder sits inside quotes followed by the classifier
字段 and never carries a bare grammatical attachment.

### Verdict

**PASS.** One 💬 nit, no 🛑 / ❌ / ⚠️. Nothing blocks shipping these eight keys.

## Delta review 2026-08-19 (25 keys: language wildcard, Bergamot device gate, dictionary-styling toggle, Source Language row, manual dictionary-update flow, debug angle rollback)

Mechanical layer verified programmatically across all 12 locales: all 25 delta names
present, no extras, no duplicate `name=`; every `%n$s` present and matching EN; all
`<xliff:g>` spans byte-identical to EN (`id`, `example`, inner placeholder); `<b>`, `\n`,
`\{ \}`, `&lt;/&gt;/&amp;` counts match; no unescaped `'`/`"`. Analyzer reports
`missing=0 orphan=0 modified=0`; `:app:processDebugResources` BUILD SUCCESSFUL. No
`<plurals>` in this delta. **No 🛑 build-breaking issues.**

### Findings (delta)

None applied. No 🛑/❌/⚠️; one 💬 recorded below.

| name | severity | current | note |
|---|---|---|---|
| yomitan_update_skipped_title vs yomitan_update_repair_message | 💬 | 「未应用更新」 / 「…在此版本的应用中使用。」 | 应用 appears as the verb *to apply* in the first and the noun *app* in the second, inside the same feature. Left as is: the two live in different alerts, position disambiguates them in both cases, and 应用 is the file's established word for the app (`yomitan_outdated_label` 「应用更新后需要重新导入」), so replacing either would introduce a second term to fix a collision no reader is likely to hit. Recorded so a future pass does not "discover" it again. |

### Clean areas (delta) — checked, no findings

**Pangu spacing.** One space between Han and every adjacent Latin/digit run —
「%1$s 可更新到版本 %2$s。」, 「需要重新下载 %1$s 的数据」, 「%1$s 已是最新版本。」,
「%1$s 已更新到最新版本。」 — and none before full-width punctuation, including the digits
inside full-width parentheses in 「经典角度阈值（10°）」. No space between Han runs anywhere.

**Update vocabulary reused from the app updater.** 「有可用更新」 and 「无法检查更新」 are
byte-identical to `update_dialog_title` / `update_check_failed_title`;
`yomitan_update_check_failed_message` follows `yomitan_download_error_message`'s
「请检查你的网络连接后重试」; `yomitan_update_scan_active_message` closes with
`anki_models_unavailable`'s 「请稍后重试」; 「正在检查更新」 matches
`update_progress_verifying` 「正在验证…」; 「后台」 matches
`onboarding_notif_row_silent_sub`'s 「在后台完全静默运行」.

**「源语言」 is the file's own term**, from `llm_prompt_kw_source_desc` (「源语言的英文名称」),
and deliberately not 「游戏语言」 (`pack_upgrade_label_source`) — the row names the
dictionary's declared language, not the capture language.

**Terminology.** 词典 (dictionary), 释义 (definitions — matching
`yomitan_single_dict_title`), 版本, 纯文本, 排版和样式. Simplified characters only; casual
你 in 「请检查你的网络连接后重试」, never 您.

**Sentence-final 。 follows the nearest neighbour.** `yomitan_styling_subtitle` ends with 。
like `yomitan_single_dict_subtitle` — the other multi-clause subtitle in the same Terms
section — rather than following `yomitan_auto_update_subtitle`, which is a single clause in
a different card.

**「已更新到最新版本」 carries EN's "now"**, keeping `yomitan_update_done_message` distinct
from `yomitan_update_none_message` (「已是最新版本」). Two other locales lost that contrast
this round.

### Verdict

**PASS.** No 🛑/❌/⚠️, one 💬 recorded as a decision. Chinese has no gender, case or
agreement contact with the dictionary-title placeholder; the only real risk in this delta
was pangu spacing around the Latin-script fills, and it holds throughout.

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

One 💬, applied.

| name | severity | current (was) | applied | note |
|---|---|---|---|---|
| anki_added_simplified | 💬 | 「已添加到 Anki（已简化释义以适应大小）」 | 「已添加到 Anki（释义已简化以适应大小）」 | Two 已 in one short toast, the second immediately after the first clause's own. Moving 释义 to the front makes the parenthetical a topic-comment clause, which is how the sibling toasts read, and drops the stutter without changing meaning. |

### Clean areas (delta) — checked, no findings

**Pangu spacing holds in all four mixed strings.** A space before each Latin run
(「发送到 AnkiDroid」, 「已添加到 Anki」, 「强制使用 mmap 加载权重」, 「设备端 LLM」), **no** space
before full-width punctuation (「AnkiDroid。」, 「Anki（」), and **no** space where a Han run
meets a Han run. In `anki_card_too_large_failed` the span is preceded by 「，」 with no space
and followed by a space — matching `anki_send_failed_message`'s own 「AnkiDroid 未接受该卡片」.

**释义 not 定义.** The Anki and word-detail surfaces both label this field 释义
(`anki_group_definitions`, `word_detail_group_definitions`, `yomitan_single_dict_title`), so
all four oversize strings use 释义. 纯文本 comes from `yomitan_styling_subtitle`'s
「关闭后始终使用纯文本」.

**单词 / 句子** in the advice match `anki_mode_word` and `anki_mode_sentence`.

**Register.** Casual 你 register is not exercised (no second-person in this delta); 请 opens
the advice sentence as it does in `anki_send_failed_message` 「请确保…」. Simplified
characters only; full-width （）、。？ throughout.

**Debug rows.** 「强制使用 mmap 加载权重」 follows `settings_debug_force_single_screen` 「强制单屏」;
设备端 for on-device is `llm_prompt_row_system_subtitle`'s 「云端和设备端 LLM 翻译器」 rather than a
新 coinage. 「短文本离线路由」 is a four-term noun stack, kept because the mode rows in this
block are noun stacks too (「经典角度阈值（10°）」).

### Verdict

**PASS after fix.** One 💬, applied. The spacing rule — this locale's standing hazard —
was verified character by character on every string that mixes scripts.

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

**Siblings, one term swapped.** 「切换内嵌拼音」 mirrors `cd_toggle_inline_furigana`
「切换内嵌假名注音」; 拼音 is the glossary term.

**Actions, not options.** 「更多操作」: the parked sheet's hint says 更多选项 for "more
options", but this English names actions, and 操作 is the word for them.

**Row names.** 「假名注音」「拼音」 are `overlay_mode_option_*`; 「朗读」 is the verb of
`cd_read_original_aloud` 「朗读原文」; 「编辑文字」 uses 文字, the file's dominant word for text
(32 uses against 11 for 文本; `cd_text_size` 「文字大小」). No Latin runs in the delta, so the
Pangu spacing rule does not arise.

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
| translation_error_discard_card_message | ⚠️ | 打开设置后，这张卡片将会丢失，你需要通过新的截取重新生成。 | 打开设置后，这张卡片将会丢失，需要重新截取屏幕后再次生成。 | 通过新的截取 calques "from a new capture"; 截取 reads as a verb, and 重新生成 has no object. |
| settings_filter_furigana_title (not in the delta; same card) | ⚠️ | 从 OCR 结果中过滤振假名 | 从 OCR 结果中过滤假名注音 | The file's only 振假名. The Overlay Mode chooser two rows above says 假名注音 (`overlay_mode_option_furigana`), as do eight other strings and this delta's swap action. The row moved onto this card in aae1925d, which put the two words on one screen. The translation guide's "furigana = 振假名" line disagrees with the file; the file wins (parameters doc). |
| settings_edge_indicator_subtitle | 💬 | 显示叠加层时，在屏幕四周显示柔和的光晕。 | 叠加层显示期间，屏幕四周会出现柔和的光晕。 | 显示 twice in one short line. |

### Clean areas (delta) — checked, no findings

**Terms.** 快捷菜单 matches the removed tap hint and `onboarding_a11y_row_menu_title`;
拖动 / 长按 / 点按 are that hint set's gestures. Reused verbatim: 更改游戏语言
(`cd_change_source_language`), 截取屏幕, 启动/停止自动翻译 (the hotkey), 无法翻译
(`anki_translation_error`), API 密钥无效, 实验性功能。, 叠加层 (the screen title and 叠加层模式).
The swap names the overlay modes as `overlay_mode_option_*` do (翻译 / 假名注音 / 拼音).

**Spacing.** A Latin service name meets the full-width colon with no space (Gemini：…);
API 密钥 keeps its space; （HTTP 404） in full-width parentheses; no space around the pill's
placeholder, which fills with Chinese (正在从日语翻译). 你 register.

**Pills as a set.** 连接错误 (the device) and 无法连接 (one service) stay distinct; 余额不足
(credits) is kept apart from 本月额度已用完 (quota).

### Verdict (round 1)

2 ⚠️ + 1 💬, all to apply (one ⚠️ is the out-of-delta neighbour).

### Round 2 (2026-09-29), after applying round 1

Round-1 fixes present: the discard body (重新截取屏幕后再次生成), the edge-indicator subtitle (叠加层显示期间…), and the out-of-delta furigana row now 从 OCR 结果中过滤假名注音, so the Overlay card uses 假名注音 throughout. Mechanical layer re-run after the fixes: 0 problems; analyzer `missing=0 orphan=0 modified=0`; `:app:processDebugResources` BUILD SUCCESSFUL. Every screen of the delta was re-read in full, not only the changed keys.

No new findings.

**Verdict (round 2):** **PASS.**

## Delta review 2026-10-07 (41 keys + 2 orphans: bug-report email, Support rows, kill notice, Fix disappearing icon page)

Mechanical layer verified: `python3 PKT/../tools/mech_check.py PKT/../keys.txt zh-rCN` reports
`checked 1 locales x 41 keys; problems: 0` (all 41 present; `<xliff:g>` spans and `%1$s`
byte-identical to EN; `\n` counts match in the email body; no unescaped `'`/`"`, stray tags,
double spaces or edge spaces), and `python3 scripts/l10n_diff.py --locale
app/src/main/res/values-zh-rCN/strings.xml` reports `missing=0 orphan=0 modified=0` (in sync).
Also checked: the file parses, no duplicate `name=`, the two orphans
(`settings_debug_export_logs_title` / `_subtitle`) are gone and `settings_debug_export_logs_subject`
stays; every Han character in the delta is in GB2312 (Simplified only); no 您; quotes are “ ”.
**No 🛑 build-breaking issues.**

**Render code read before reviewing.**
- `MainActivity.maybeShowKillNotice` picks one body by exit kind and appends `' '` + `kill_notice_restored`
  only when a floating icon is actually on screen; See options (accent fill) opens `KeepRunningActivity`,
  Not now cancels. After 。 the code's ASCII space shows as a small extra gap in Chinese: harmless, and
  only the code could drop it.
- `KeepRunningActivity`: the Report a bug row under the cards binds the Settings row's two strings; the
  Xiaomi battery card reuses `keep_running_battery_line`; the close-after-lock card opens the system
  Battery screen (`ACTION_POWER_USAGE_SUMMARY`) and the Samsung card the global firmware's Device care
  battery activity (`com.samsung.android.lool`), each falling back to App info.
- `LogExporter`: the no-email toast is `LENGTH_LONG` with the address filled in and is followed at once by
  the share sheet; the hub summary in `settings_row_hub.xml` is `singleLine` + `ellipsize="end"`.

### Findings (delta, round 1)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| keep_running_huawei_close_after_lock_line | ⚠️ | 该选项位于“电池”>“更多电池设置”中。否则每次锁屏时 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> 都会被关闭。 | 该选项位于“电池” → “更多电池设置”中。开启时，每次锁屏都会关闭 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g>。 | 否则 needs a condition to negate. Here it follows the sentence that says where the option is, so it attaches to the location ("if it is not there"); ja (オフにしないと) and ko (끄지 않으면) recast it the same way. Separator: next row. 电池 › 更多电池设置 is confirmed on Huawei's own zh-CN page, read today (zh-cn00428704: 进入设置 > 电池 > 更多电池设置). |
| keep_running_samsung_never_sleeping_line | 💬 | 位于“设备维护”>“电池”>“后台使用限制”中。手机需要内存时，会关闭休眠中的应用程序。 | 位于“设备维护” → “电池” → “后台使用限制”中。手机需要内存时，会关闭休眠中的应用程序。 | Separator only. These two keys hold the file's only bare `>` paths; every other path in the file is a spaced → (设置 → 无障碍 → 已下载的应用), the translator's notes say →, and the other 11 locales use an arrow (ar ←) or prose in both keys. `>` is common in Chinese help pages, so this is consistency, not correctness. |

### Clean areas (delta) — checked, no findings

**Kill notice, read as the user meets it.** Android 关闭了 PlayTranslate; each of the three bodies with
" 现在已重新开启。" appended reads naturally, because PlayTranslate stays the topic, so the subjectless
sentence never attaches to 部分手机 or to 手机的电池或内存管理功能. 已开启的 renders "while it was on" in
all three bodies and pairs with 重新开启, the app's On verb (`capture_lifecycle_start`). The stopped body
leaves the attribution to the user, as English does. 查看解决方法 says more than a literal 查看选项 and
echoes the page's 解决; 暂不 = `btn_not_now`.

**Support card and the page.** 解决图标消失问题 is byte-identical in the row and the toolbar (176 dp of
~272). The five rows read cleanly in order; 支持团队 sits naturally between the 支持 header and the
支持 PlayTranslate donation row, two ordinary senses of one zh-CN word. `keep_running_empty` says 报告错误,
the title of the row beneath it, and 重现 as in `crash_email_body`. Each 否则 line follows an imperative
title (the generic battery card, both Xiaomi uses of the battery line, Xiaomi autostart, OPPO, vivo); the
OPPO and vivo lines are identical, as in English. The tile and restart cards reuse 添加快捷设置图块 and the
`a11y_stuck_message` sentences.

**Email flow.** 发送崩溃报告 / 发送错误报告; the subject mirrors `crash_email_subject`
(PlayTranslate 错误报告 – v3.3.0); the body uses full-width ？（）。 and the precedent's 设备信息 / 近期日志.
The toast wraps to 2 lines at 296 and 320 dp with the address whole on line 2; the hold path keeps
分享日志 / PlayTranslate 日志.

**Widths.** Report a bug subtitle 260 dp (English 256); its first sentence, 169 dp, fits even 216 dp, so
the email action survives the clip on a 360 dp phone. Keep-running subtitle 160 dp.

**Platform labels.** 无限制 is AOSP's; 电池使用 shortens 应用的电池使用情况 in a title whose card opens
Android's own dialog, so nothing has to be found by name. Huawei 应用启动管理 and the three switches match
the official cells, and Huawei's zh-CN page zh-cn00428704, read today, confirms 允许后台活动 and the
电池 › 更多电池设置 path. OPPO (允许应用自启动, 允许完全后台行为) and vivo (自启动, 允许后台高耗电) are
China-ROM labels from Huawei-authored pages: secondary, but the right ROM for this locale. Xiaomi 自启动 /
省电策略 / 无限制 repeat `a11y_stuck_message_xiaomi`. 锁屏清理 is the EMUI 5 name of the only firmware that
had the option (known issue 1) and a better search key than a calque of the English; nothing to add to the
known issue.

**Samsung (global-firmware wording, unverified).** The choice is right: the card deep-links the global
firmware's Device care battery screen (`com.samsung.android.lool`), and a China-market Galaxy
(智能管理器 › 电池 › 后台控制 on samsung.com.cn) has no never-sleeping list for any wording to match.
设备维护 and 后台使用限制 agree with the one Simplified Chinese path found today, a Samsung community reply
quoted in a search summary (设置 → 电池和设备维护 → 电池 → 后台使用限制 → 永不休眠的应用程序; the thread
itself returned 403). That reply names the list without 自动, the newer form that matches the English
"Never sleeping apps"; 永不自动休眠的应用程序 is the older form Samsung Hong Kong's official page prints.
Either is recognisable on screen, so no row; one look at a global Galaxy set to 简体中文 would settle it.

**Language mechanics.** 你 throughout, no 您; Simplified only; Pangu spacing checked programmatically (one
space at each Han/Latin boundary, none at full-width punctuation); “ ” quotes. The ”、“ between the three
Huawei labels: GB/T 15834 usually drops 、 between quoted items, but both are current practice, so not
raised. 手机 for "phone" is known issue 3.

### Verdict (round 1)

1 ⚠️ + 1 💬, both to apply: `keep_running_huawei_close_after_lock_line` (the 否则 sentence and the
separator) and `keep_running_samsung_never_sleeping_line` (the separator).

### Round 2 (2026-10-07), final review after applying round 1

Mechanical layer re-run: `python3 PKT/../tools/mech_check.py PKT/../keys.txt zh-rCN` reports
`checked 1 locales x 41 keys; problems: 0` (the same check on `a11y_stuck_message_xiaomi`: 0), and
`python3 scripts/l10n_diff.py --locale app/src/main/res/values-zh-rCN/strings.xml` reports
`missing=0 orphan=0 modified=0` (in sync). Also re-checked: the file parses, no duplicate `name=`,
the two orphans are gone and `settings_debug_export_logs_subject` stays; every Han character in the
delta is in GB2312; no 您; quotes “ ” only; no bare `>` left; Pangu spacing at every Han/Latin and
Han/placeholder boundary.
**No 🛑 build-breaking issues.**

**Round-1 fixes:**
- `keep_running_huawei_close_after_lock_line` (⚠️): applied, byte-identical to the suggestion. 开启时 takes 该选项
  from the sentence before as its subject, so the line reads correctly under 关闭“锁屏清理”.
- `keep_running_samsung_never_sleeping_line` (💬): applied, byte-identical. No `>` path is left in the file
  (the only `&gt;` is the `&lt;img&gt;` sample in `anki_content_picture_desc`); both keys now use the file's
  spaced → (设置 → 无障碍 → 已下载的应用). zh-rHK writes the same paths unspaced because 「」 carry their own
  side space; each file is consistent with itself.
- Nothing around them moved: `keep_running_title` and `settings_support_keep_running_title` are still both
  解决图标消失问题, the OPPO and vivo lines are still identical, and neither fixed key has a width limit (both
  are card lines, which wrap).

#### Findings (round 2)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| kill_notice_body_other | 💬 | 你的手机关闭了已开启的 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g>。这就是悬浮图标消失的原因。部分手机会为了省电这样做。 | 你的手机关闭了已开启的 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g>。这就是悬浮图标消失的原因。部分手机会为了省电而这样做。 | 为了…而… is the written form in a dialog body. This file already says it that way in the string the delta borrows its wording from (`a11y_stuck_message`: 系统为省电而强行停止应用), and zh-rHK has 為了省電而這樣做. Optional polish; the current sentence is not wrong. |

#### Verdict (round 2)
**PASS.** Both round-1 fixes landed. All 41 strings were re-read as the user meets them: the kill notice
with each body followed by " 现在已重新开启。", the five Support rows in order, the Fix page in each ROM's
card order with the empty label and the Report a bug row, and the email flow with PlayTranslate,
support@playtranslate.com and 3.3.0 filled in. Widths are as measured: the Report a bug subtitle is 260 dp,
and its email sentence (169 dp) is whole even at 216 dp; the Keep-running subtitle is 160 dp; the toolbar
title takes 176 of ~272 dp; the toast is 2 lines at both 296 and 320 dp, with the address whole on line 2.
Open: one optional 💬 (`kill_notice_body_other`). The Samsung global-firmware wording stays unverified, as
round 1 recorded.

## Follow-up review 2026-10-07, round 1 (15 keys after the Fix disappearing icon rewrite)

Mechanical layer: `python3 TOOLS/mech_check.py F2/keys2.txt zh-rCN` reports
`checked 1 locales x 15 keys; problems: 0` (all 15 present; every `<xliff:g>` span, including
`app_name2` in the three two-span lines, byte-identical to EN; `\n` count 2 in `a11y_stuck_message`
as in EN; no unescaped `'`/`"`, stray tags, double spaces or edge spaces), and `python3
scripts/l10n_diff.py --locale app/src/main/res/values-zh-rCN/strings.xml` reports
`missing=0 orphan=0 modified=0` (in sync). Also checked: the file parses, no duplicate `name=`; the
four keys removed from English (`restricted_settings_title` / `_message`,
`keep_running_huawei_close_after_lock_title` / `_line`) are gone; every Han character in the 15 values
is in GB2312 (Simplified only); no 您; quotes “ ” only; Pangu spacing checked programmatically (one
space at every Han/Latin, Han/⋮ and Han/span boundary, none beside full-width punctuation, none between
Han runs).
**No 🛑 build-breaking issues.**

**Render code read before reviewing.**
- `AccessibilityHelp.withRestrictedSettingsStep` appends the addendum on API 33+ only, as `message + "\n\n" + step`,
  in `MainActivity.showAccessibilityDialog` and `SettingsRenderer.showOverlayIconA11yAlert` (system AlertDialogs),
  `showAccessibilityRequiredAlert` (OverlayAlert, the three `a11y_required_*` messages) and
  `KeepRunningActivity.lineOf` (the accessibility card, not in its stuck state). The stuck alert
  (`SettingsRenderer.showA11yStuckAlert`) never takes it, and adds `a11y_stuck_message_xiaomi` after `\n\n`
  when `Build.MANUFACTURER` is Xiaomi.
- `KeepRunningItems.ids`: Xiaomi gets autostart, battery (with its own line now) and lock; the generic battery
  card is skipped on Xiaomi and hidden once the exemption holds; every other ROM gets its one card first.
  `openFirst` tries the ROM's screens (Xiaomi battery: `com.miui.powerkeeper` `HiddenAppsConfigActivity` with
  the package, the app's own battery page; generic battery: `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, the
  AOSP 要允许应用一直在后台运行吗？ dialog) and, when none opens, shows the `LENGTH_LONG` toast and opens App info.
- Titles and lines are the `settings_row_link` title and subtitle inside a card and wrap; the toast is the
  system text toast (2 lines, 14 sp).

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| kill_notice_body_other (outside F, carried from round 2 of the first pass) | 💬 | 你的手机关闭了已开启的 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g>。这就是悬浮图标消失的原因。部分手机会为了省电这样做。 | 你的手机关闭了已开启的 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g>。这就是悬浮图标消失的原因。部分手机会为了省电而这样做。 | Confirmed, still optional. 为了…而… is the written pattern for a purpose clause in a dialog body; without 而 the sentence reads as speech. The precedent round 2 cited (`a11y_stuck_message`'s 为省电而强行停止应用) left with the deleted cause sentence, but zh-rHK's twin says 為了省電而這樣做 and the two files should not differ here. |

No findings in the 15 keys.

### Clean areas — checked, no findings

**Surfaces read as sets.** The addendum closes each of the five messages naturally. After
`accessibility_dialog_message` and `overlay_icon_a11y_required_message` it follows 依次前往：设置 → 无障碍 →
已下载的应用 → PlayTranslate → 启用。, so 开关 is the switch that step names; after the three
`a11y_required_*` messages and the accessibility card's line it has no earlier antecedent, exactly as the
English "the switch" has none, and the user meets the switch one tap later. 先…然后… orders the three steps,
and the one sentence wraps in the 280 dp card. Every card reads as title + line: the generic battery card
(允许 PlayTranslate 一直在后台运行 / 如果手机关闭了…，此设置可让它自行重新启动), the tile card (添加快捷设置图块 /
可在任意界面重新开启…), the three Xiaomi cards, and the Huawei, OPPO, vivo and Samsung cards, whose lines open
with the search word or path, as English does, and close with the 否则 hedge where English has one. The stuck alert reads 无障碍服务需要重启
→ the two paragraphs → the Xiaomi paragraph, whose 允许…自启动 and 将其电池使用设为“无限制” are the two Xiaomi card
titles' own words. The toast then App info: 此手机上无法打开该页面 is what the code means (the launch failed), and
该选项 sends the user back to the card title.

**Measured.** The toast wraps to 2 lines at 296 dp (此手机上无法打开该页面。请改为在手机的设置 | 中搜索该选项。)
and at 320 dp (…的设置中 | 搜索该选项。), so it fits even the 360 dp phone the English does not.

**Labels.** AOSP zh-CN, read in the cached android16-qpr2 Settings strings: 应用信息 (`application_info_label`),
允许受限制的设置 (`app_restricted_settings_lockscreen_title`; AOSP wins over the old reviewed 允许受限设置),
要允许应用一直在后台运行吗？ (`high_power_prompt_title`, which the battery title echoes as 一直在后台运行), 无限制.
Huawei, official: 应用启动管理, the 自动管理 switch, 允许自启动, 允许关联启动, 允许后台活动. OPPO 完全后台行为 and vivo
“电池” / 后台高耗电 are the China-ROM words from Huawei-authored pages, secondary but the right ROM for this
locale, and each line matches its unchanged title. Samsung (unverified for a global Galaxy in 简体中文): “电池”,
“后台使用限制”, “永不自动休眠的应用程序” agree with the title and with the first pass's decision. Xiaomi
(unverified): 省电策略, 无限制, 最近任务; a search today found only a 2026-07 multi-brand guide that still calls the
Xiaomi per-app entry 省电策略, so the “电池” and “电量” offered for HyperOS 2 and 3 have no source either way;
the line's 电池相关的选项 carries the instruction whatever the entry is called.

**Search words.** One per ROM, as the translator said: “自启动” for Xiaomi, OPPO and vivo, since the China ROMs
use that word in all three (自启动管理 on MIUI, from a Xiaomi Q&A; 允许应用自启动 on ColorOS, from Huawei's OPPO
page; 搜索“自启动” on Huawei's vivo page), so a literal second word for "auto-launch" would not be the ROM's. Huawei's
“应用启动管理” is the official label. Each is quoted as the word to type; the second, bare 自启动 is the verb
(允许 PlayTranslate 自启动), which English leaves unquoted too. The Xiaomi title 允许“自启动” (outside F) quotes the
same word the line quotes as the search word, so the card reads as one; the stuck alert's bare 自启动 is the verb.
No change.

**CHANGED keys moved only where English moved** (compared with HEAD and the pre-rewrite values):
`a11y_stuck_message` is the reviewed string minus 这通常发生在系统为省电而强行停止应用之后。, byte for byte;
`a11y_stuck_message_xiaomi` changes only 为…开启“自启动” → 允许…自启动, 省电策略 → 其电池使用 and 会 → 可能会;
`keep_running_xiaomi_lock_line` keeps its first sentence; `keep_running_xiaomi_battery_title` swaps only the entry
name; the tile line drops 只需滑动并点按一次 as English dropped the swipe. The rewritten lines carry every clause of
the new English, the hedges as 可能 and the battery line's verified effect without one.

**Two-span lines.** Xiaomi, OPPO and vivo read naturally with PlayTranslate in both places: the second mention
sits in the 否则 sentence, a sentence after the first, and 它 then refers back to it unambiguously.

**Other.** 系统设置 for "app settings" mirrors 应用的系统设置 in the stuck alert the same Xiaomi user reads; the file
uses 系统设置 only for the phone's Settings (`camera_permission_denied`) and the app's own Settings has no 系统
section, so PlayTranslate 的系统设置 cannot be taken for an in-app page. 在 Android 13 及更高版本中 is the right
conjunction for "and later" beside `requires_android_11_message`'s 或更高版本 for "or newer". 你 only, 点按 /
长按 / 菜单 / 图标 as in the file, full-width （）、。， and Pangu spacing throughout.

### Verdict (round 1)

0 ❌, 0 ⚠️, 0 💬 in the 15 keys: **PASS.** The carried optional 💬 on `kill_notice_body_other` is confirmed
(为了省电而这样做); apply it at discretion. Labels left unverified, as recorded: Xiaomi's names, Samsung in
简体中文 on global firmware, and the OPPO and vivo China-ROM words (secondary).

### Follow-up round 2 (2026-10-07), final review after applying round 1

Mechanical layer re-run: `python3 TOOLS/mech_check.py F2/keys2.txt zh-rCN` reports
`checked 1 locales x 15 keys; problems: 0`; the same check on `kill_notice_body_other` (the round-1
fix, outside the 15), on `F2/keys-extra-f2.txt` and on the five ROM card titles reports 0; and
`python3 scripts/l10n_diff.py --locale app/src/main/res/values-zh-rCN/strings.xml` reports
`missing=0 orphan=0 modified=0` (in sync). Also re-checked: the file parses, no duplicate `name=`; the
four keys removed from English are gone; every Han character in the 15 values and in
`kill_notice_body_other` is in GB2312; no 您 in the file; quotes “ ” only (56 pairs, no 「」); Pangu
spacing checked programmatically (one space at every Han/Latin, Han/⋮ and Han/span boundary, none beside
full-width punctuation, none between Han runs, no half-width punctuation).
**No 🛑 build-breaking issues.**

**Round-1 fixes:**
- `kill_notice_body_other` (💬, outside the 15): applied, byte-identical to the suggestion (部分手机会为了省电而这样做).
  With " 现在已重新开启。" appended it still reads naturally, and the clause now matches zh-rHK's 部分手機會為了省電而這樣做.

#### Findings (round 2)

No new findings.

#### Verdict (round 2)
**PASS.** The round-1 fix landed and nothing else moved: the regenerated packet matches the file in all 53 rows
(the 15 keys and the 38 strings around them), and the working-tree diff touches no key outside the two passes'
sets. The 15 keys were re-read as the user meets them, with PlayTranslate filled in. The addendum closes
`accessibility_dialog_message`, `overlay_icon_a11y_required_message`, the three `a11y_required_*` messages and the
accessibility card's line as a paragraph of its own. After the two Settings paths, 开关 is the switch of the 启用 step;
after the other four it has no earlier antecedent, as in English. Each ROM's cards read title + line in
`KeepRunningItems` order, every search word is its own title's word (“自启动” for Xiaomi, OPPO and vivo; Huawei's
“应用启动管理”), and the two-span lines carry PlayTranslate twice without strain. The stuck alert's Xiaomi paragraph
uses the two Xiaomi card titles' words, and the toast is unchanged (28 characters, 2 lines at 296 and 320 dp).
AOSP labels re-read in the cached android16-qpr2 zh-CN Settings strings: 应用信息, 允许受限制的设置,
要允许应用一直在后台运行吗？, 无限制. 及更高版本 here and 或更高版本 in `requires_android_11_message` each fit their
sentence (a range after 在…中, an alternative after 需要), so zh-rHK's change to 或以上 needs no zh-rCN counterpart.
Labels left unverified, as recorded: Xiaomi's names, Samsung in 简体中文 on global firmware, and the OPPO and vivo
China-ROM words (secondary).

## Delta review 2026-10-14 (Bilibili Index-Translate: 3 keys)

Mechanical layer: `python3 scripts/l10n_diff.py --locale app/src/main/res/values-zh-rCN/strings.xml` reports `values-zh-rCN missing=0 orphan=0 modified=0`, "in sync". The three new names are each present once and are the file's only change (`git diff`). The delta has no `<xliff:g>`, placeholders or markup, no unescaped `'`/`"`, and no dashes. A script checked it for GB2312-only Han, Pangu spacing (no missing space at a Han/Latin seam, none beside full-width punctuation), “ ” only, NFC, and no odd or double spaces. **No 🛑 build-breaking issues.**

| key | severity | current | suggested | note |
|---|---|---|---|---|
| llm_backend_index_translate_note | 💬 | 免费，无需 API 密钥。由 Bilibili 运营，未公布使用限额。截取到的文字会发送给 Bilibili 进行翻译。 | 免费，无需 API 密钥。由 Bilibili 运营，未公布使用上限。截取到的文字会发送给 Bilibili 进行翻译。 | This file says 上限 for a usage limit: `translation_error_daily_quota` 已达到每日上限, the pill whose English comment calls it the service's "daily usage limit". Its word for quota is 额度 (`translation_error_monthly_quota`, `degraded_warning_quota`). 限额 is a third word and appears nowhere else in values-zh-rCN. zh-rHK already says 使用上限, so with this change it is a straight derivation again. Optional. |

Clean areas: Render code read first. The note is `tvProviderNote` (13 sp, no line cap), shown where the key section would be. The picker and the remove alert switch to `_keyless` when `account.requiresKey` is false (Lingva, Index-Translate). **`llm_backend_index_translate_note`** has all four English facts. 未公布 keeps "publishes no usage limits" and does not say there are none. API 密钥 is `llm_backend_api_key_label`, and 「截取到的文字」 is `tr_service_order_footer`'s own phrase. 发送给 is the file's verb (`crash_dialog_message`, `llm_prompt_fatal_missing_text`), and 由 Bilibili 运营 is the natural "run by". **`llm_model_picker_fetch_failed_keyless`** matches its sibling except for the middle clause. 「请稍后重试」 is the file's existing phrase (`anki_models_unavailable`), and “自定义…” is `llm_backend_model_custom_entry` verbatim in the same quotes. **`tr_service_remove_message_keyless`** is its sibling without the key clause. Read with the title 「移除 Bilibili Index-Translate？」 and the 移除 button, the alert uses one verb, and remove (移除) stays distinct from delete (删除), as in the sibling. The register needs no pronoun.

### Disposition (2026-10-14)

Applied the 1 💬 (使用限额 → 使用上限, the file's word for a usage limit and zh-rHK's).

## Delta review 2026-10-27 (PlayTranslate Cloud: 24 keys; plus the owed review of 15 keys localized outside the sync)

Mechanical layer: `python3 SP/mechcheck.py <the 39 keys>` reports `39 keys x 13 locales: 0 problems` (no line for zh-rCN: every key present, `<xliff:g>` spans byte-identical to EN, placeholders and markup counts match, no raw `'`/`"`, no stray or double spaces, XML well-formed); `python3 scripts/l10n_diff.py --locale app/src/main/res/values-zh-rCN/strings.xml` reports `values-zh-rCN missing=0 orphan=0 modified=0`, "in sync". **No 🛑 build-breaking issues.**

**Render code read before reviewing.**
- Error pill (`TranslationErrorPills.kt`): 14 sp, `maxLines = 2`, ellipsized; `TranslationErrorMessages` maps `NOT_RUNNING` to the new key with the service name. For a PlayTranslate Cloud error the pill's gear opens the cloud page (`PtCloudSettingsActivity` header comment), so the pill's word and the status row's word meet one tap apart.
- Cloud page (`activity_pt_cloud_settings.xml`, `settings_row_switch.xml`): two switch rows in one card (title 15 sp, subtitle 13 sp, no `maxLines`, both wrap), the key label over a `singleLine` field whose hint is the key hint, Save, then a status card: `pt_cloud_status_title` (weight 1) with the value at its end (`Text.PT.RowValue`, 13 sp). The value starts as 未检查, becomes 检查中 on every resume and Save, then one of the five answers.
- Hub (`RootSettingsViewModel.cloudDigest`, `settings_row_hub.xml`): the summary is `singleLine` + `ellipsize="end"`, about 216 dp wide on a 360 dp phone (360 − 2×14 section padding − 2×16 row padding − 36 chip − 2×14 text margins − 18 chevron).
- Capture & overlay (`bindCloudOcrRow`): the cloud row's subtitle is set once and shows in every switch state, above the engine rows. Translation services (`PtCloudBackend.status` → `OnlineServicesController.renderBackendStatusLine`): the no-key line sits in `tvRowSubtitle2`, which wraps. Quick menu (`updateCloudHeader`): the two keys are the strip's contentDescription only; the strip shows the brand and a wifi glyph.
- Toast (`KeepRunningActivity.openFirst`): `LENGTH_LONG`, then App info opens.
- Part B: `WordDetailBinder.addGroupHeader` applies `uppercase(Locale.ROOT)`, a no-op on Han. `LlmBackendSettingsActivity.applyReasoningRow` shows either the switch row or the title, subtitle and `buildPillToggle` segments (13 sp shrinking to 10 sp before ellipsizing, narrower padding above three segments). `ScreenshotCropEditor` passes the instruction to the shared editor pill; `WorkspaceAnkiPages` uses `anki_screenshot_crop` as the page title and `AnkiScreenshotCell` as the button's contentDescription. `MagnifierLens.addLoadMoreRow`: 13 sp, link colour, centred, `maxLines = 1`, replaced by `lens_loading` while it loads.

### Findings

No findings in the 39 keys: 0 ❌, 0 ⚠️, 0 💬.

### Clean areas (checked, no findings)

**Error pill.** `translation_error_not_running` (`%1$s：未运行`) has the family's shape: the span, a full-width colon with no space, then a short state, like 无法连接 and 响应异常 above it. With PlayTranslate Cloud filled in it is shorter than the English, well inside the pill's two lines. 未运行 is also the status row's word (`pt_cloud_status_not_running`), so the gear lands on the same word.

**Cloud page.** The switch titles 识别屏幕文字 / 翻译文字 read as a verb-object pair. The first uses the file's OCR verb (`status_ocr` 正在识别文字…, `ocr_source_label` 由 %1$s 识别, `settings_ocr_tier_accurate_note` 能识别小字). Each subtitle is one sentence with one comma and keeps both English facts. The OCR one has the server GPU and the device doing none of the work (设备性能全部留给游戏). The translation one has the several paid models included and the best one per request (每次翻译自动选用最合适的一款; 多款 … 一款 agree). The key label 客户端密钥 and the hint 粘贴你收到的密钥 use the file's 密钥 (`llm_backend_api_key_label` API 密钥, `tr_service_key_tail_fmt` 密钥 ••••) and its paste verb (`hint_deepl_key` 在此粘贴你的…). The hint uses casual 你. The status row is 服务 with one of 运行中 / 启动中 / 未运行 / 无法连接 / 响应异常（500） / 检查中 / 未检查. These are short state words that replace one another in a single slot. 服务 needs no 状态 after it: the value beside it completes the row (服务 … 运行中), as English's Service / Running does. 无法连接 is `translation_error_unreachable`, 响应异常 is `translation_error_bad_response`, and 未运行 is `translation_error_not_running`, byte for byte. AOSP zh-CN writes in-flight states in sentences as 正在检查 / 正在启动 (5 and 6 uses; 检查中 and 启动中, 0). The X中 form suits a value slot and keeps the set parallel, as English's participles do. The file's own 正在检查更新 (the update-check titles) is a phrase, not a value slot, so the two forms do not compete. The HTTP code sits in full-width parentheses with no space, as a protocol digit string.

**Settings hub.** Measured at 13 sp (PingFang SC): 服务器级 OCR 和翻译 is 128 dp, 仅服务器级 OCR 98 dp and 仅翻译 39 dp. All are whole in the ~216 dp single-line summary, and all three still fit at 180 dp. 关 is the file's Off state word (`capture_lifecycle_state_off`, `settings_cell_history_summary_off` 关 · 截取到的句子记录), so the Configure card says Off one way. AOSP's 已关闭 is not the file's choice and is not raised. 仅翻译 / 仅服务器级 OCR mirror the English pair. In a digest slot, 仅翻译 reads as a state, not as an instruction.

**Capture & overlay, OCR section.** 服务器级 OCR，设备零负载 is a two-part comma note like the engine notes under it (最适合游戏，单词查询最精准; 能识别小字，速度较慢; 快得多，可能漏掉小字). The group's header above it, 图像转文字（OCR） (outside the delta), names the same technology and does not clash. 服务器级 is spelled the same in the pitch, the OCR-only digest and this row. It carries the English pun: server-class quality, and run on the server, which the page's subtitle spells out (在服务器 GPU 上).

**Translation services page.** 内置顶尖付费翻译模型 stands where the store rows read 需要账号, and it shares 内置 + 付费翻译模型 with the page's toggle subtitle. Its line wraps (`item_online_service.xml`, no `maxLines`).

**Quick menu (screen reader).** PlayTranslate Cloud：可用 / PlayTranslate Cloud：不可用. 不可用 is `backend_status_unavailable_default` and the file's word in eight other strings. The colon gives TalkBack its pause.

**Fix disappearing icon toast.** 无法打开该页面。请改为在手机的设置中搜索该选项。 drops the old 此手机上. It now says the app could not open the screen, not that the phone lacks one, which is the English change. The second sentence is the reviewed one, unchanged: 搜索 is the cards' verb (在设置中搜索“…”), and 该选项 points back to the card title. Measured at 14 sp: 24 characters, 336 dp, so 2 lines at 296 dp (…搜索该 | 选项。, an ordinary character break) and at 320 dp, with nothing dropped.

**Part B, word detail headers.** 变位 (verb conjugation, as in 动词变位), 变格 (noun declension) and 词形 (word forms, for the label-and-form list) are the standard terms, each one noun like 释义 and 汉字 beside them. Uppercasing does not touch them.

**Part B, crop.** 裁剪截图 works both as the button's label for TalkBack and as the page title. 截图 is the file's screenshot word (`anki_group_screenshot`, `anki_screenshot_remove_content_description` 移除截图). 拖动边缘以裁剪截图 repeats `region_overlay_drag_instruction`'s opening (拖动边缘以…) word for word, the shape the English comment asks for. 裁剪 is also the audio-trim word (`anki_game_audio_cell_untrimmed` 保存时裁剪). Chinese uses it for both, and each names its object, so they never read alike.

**Part B, thinking.** 思考模式 and 思考强度 share 思考, as both English comments require. The subtitles say 推理 for "reasons", just as English uses Thinking for the feature and reasons for the process. token stays Latin as in `tr_service_status_usage_today_fmt` (个 token). 按输出 token 计费 is "billed as output tokens", and 也 adds the "(like the answer)" that the comment implies. 越高越慢 reads off the title's 强度. The segments 关 / 最低 / 低 / 中 / 高 are one or two characters each, well inside the ~45 dp per segment of a four-segment row, so nothing shrinks. 最低 under 低 reads as the bottom of the scale, and 关 is the file's Off. 作答 is a touch more written than 回答 but natural for a model answering; not raised.

**Part B, lens.** 加载更多（2） uses the file's 加载 (10 uses), fits one line at 13 sp, and sits beside the caption 其他匹配 and its own loading text 正在查询….

### Pangu spacing and script audit

Checked by script over all 39 values, with each `<xliff:g>` span counted as one unit:
- Every Han character is in GB2312, so the text is Simplified only. There is no 您: the only pronoun is the casual 你 in `pt_cloud_key_hint`. There are no quotes in the delta, no half-width punctuation beside Han, and everything is NFC.
- Han/Latin seams, each with one space on both sides and none before full-width punctuation: 服务器级 OCR 和翻译, 仅服务器级 OCR, 在服务器 GPU 上运行更强的 OCR，, 服务器级 OCR，设备零负载, 按输出 token 计费 (twice).
- Span seams: `%1$s：` in three keys (the span fills with PlayTranslate Cloud, and a full-width colon takes no space); `（%1$s）` and `（%1$d）` (digits inside full-width parentheses, no space). No span fills with Chinese text, so the no-space rule for language names does not arise.
- Key order and placement match English: the new keys sit after `translation_error_unreachable` and after `settings_yomitan_outdated_summary`, as in `values/strings.xml`.

### Disposition (2026-10-27)

No findings; nothing to apply.

### Round 2 (2026-10-27), final review after applying round 1

Mechanical layer: `python3 SP/mechcheck.py <the 39 keys>` reports `39 keys x 13 locales: 0 problems` (no line for zh-rCN); `python3 scripts/l10n_diff.py --locale app/src/main/res/values-zh-rCN/strings.xml` reports `values-zh-rCN missing=0 orphan=0 modified=0`, "in sync". **No 🛑 build-breaking issues.**

Round-1 changes checked: none to check. Round 1 had no findings and its Disposition applied nothing, and the file is the one round 1 read: its SHA-1 (`dfa8e8e7…`) matches `SP/locale-hashes-after-fixes.txt`, it was last written at 11:33, before round 1's zh scratch work (12:03 to 12:09), no `SP/fixes-*.tsv` row names zh-rCN, every value the round-1 section quotes is the file's value, and `git diff` still shows exactly the 24 Part A keys (23 added, `keep_running_screen_unavailable` reworded).

#### Findings (round 2)

No findings.

#### Verdict (round 2)

**PASS**; nothing is open in the strings. All 39 values were re-read from scratch where they render, with the render code read again (not seen on a device). The pill's `%1$s：未运行` has the family's shape and is the status row's word one gear tap away; 无法连接 and 响应异常 match the pill family byte for byte; 密钥, 粘贴, 识别 and 关 are the file's words; both thinking titles share 思考. Re-measured with the width tool (PingFang SC): the hub summaries are 128 and 98 dp in a ~216 dp single line, and the toast is 336 dp, 2 lines at both 296 and 256 dp. Changes made to other locales after round 1 were weighed for zh and do not carry over. fr and pt-rBR gave the reasoning subtitle a verb, but 模型作答前推理的程度。 is how this file already renders that English shape (`settings_capture_interval_hint` 在自动翻译期间截取游戏画面的频率。). es and pt-rBR swapped Off for None to fit the segment, and 关 is one character. ru dropped a word that also means "switched on", and 内置 has no such sense. Outside the strings (read in code): the cooldown line under the status row takes an English description from `PtCloudErrors`, so a stopped server can show 未运行 above "Not running · 重试于 15:42". That is app-wide, already recorded in the de, fr, es, pt-rBR, ru, tr and ar sections and reported to the developer, so it is not a zh-rCN finding.

## Delta review 2026-11-16 (Ask and word explain, voice service, imported recordings, PlayTranslate Cloud account, Anki notes, Japanese part-of-speech labels: 206 new keys and 7 changed)

Mechanical layer: `mech_check.py --locale zh-rCN --aapt2` -> `zh-rCN: 213 keys checked, 0 errors, 1 warnings, aapt2 ok` (the warning: `pt_cloud_email_hint` identical to English, judged below); `l10n_diff.py` against the `l10n-sync` English -> `values-zh-rCN missing=0 orphan=0 modified=7`, the 7 being exactly the 7 MODIFIED delta keys, each already carrying the new English meaning (the base is the old tag, so the analyzer cannot see that). **No 🛑 issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| pt_cloud_display_name_alpha | ⚠️ | <xliff:g id="service" example="PlayTranslate Cloud">PlayTranslate Cloud</xliff:g>（Alpha 版） | <xliff:g id="service" example="PlayTranslate Cloud">PlayTranslate Cloud</xliff:g> Alpha 版 | The PlayTranslate Cloud page's toolbar title (`activity_pt_cloud_settings.xml:31`). It is a Material3 Toolbar: TitleLarge 22 sp, one line, ellipsized. The title gets 360 − 56 (nav button) − 4 − 4 (title margins) = 296 dp. Current: 323.6 dp. It clips at 360 and 384 dp ("PlayTranslate Cloud（Alpha…") and fits only from 393 dp. English: 272.8 dp. Suggested: 285.1 dp. The two full-width parentheses alone cost 44 dp, and "XX Alpha 版" is a normal Chinese version label. The hub cell's title (15 sp, wraps) is unaffected. **Carry to zh-rHK.** |
| dictionary_title_builtin | 💬 | 内置 | 内置词典 | It stands among imported dictionaries' own names (`DefRowHtml.kt:421`). The comment says it names what Settings calls "the built-in dictionary", which this file calls 内置词典 (`yomitan_single_dict_subtitle`, and 内置词典排在最后 in this delta's `anki_content_glossary_primary_desc`). Bare 内置 reads as a tag, not a dictionary's name. It is an HTML title with no width limit (44 dp at 11 sp). **Carry to zh-rHK** (內置詞典). |
| word_explain_title | 💬 | 在本句中 | 句中用法 | On the word page it is a group header beside 释义 / 变位 / 词形 / 汉字, which are all nouns. A bare prepositional phrase reads as unfinished, and directly above the row 解释这个词在本句中的用法 it repeats 在本句中. 句中用法 is a noun of the same 4 characters (44 dp) and also works as the small title over a word row's answer. **Carry to zh-rHK.** |
| pt_cloud_sign_out_message | 💬 | 此设备将清除它的密钥。你的账号保持不变，之后可以用你的邮箱地址重新登录。 | 此设备上的密钥将被清除。你的账号保持不变，之后可以用你的邮箱地址重新登录。 | 它的 mirrors the English "its", and a device as the agent of 清除它的密钥 reads as translated. **Carry to zh-rHK.** |
| voice_service_remove_confirm_message | 💬 | 它的 API 密钥将被删除，所有使用其语音的语言都会改回使用设备语音。 | 该服务的 API 密钥将被删除，所有使用其语音的语言都会改回使用设备语音。 | A sentence-initial 它的 calques "Its" and sits beside a second pronoun, 其. Naming the service matches `tr_service_remove_message` (该服务). **Carry to zh-rHK.** |
| voice_service_model_none | 💬 | 选择 | 请选择 | This is the Model row's value slot (`tvRowValue`, where the Service row shows 兼容 OpenAI). Bare 选择 reads as a button label. 请选择 is the usual Chinese placeholder for an unset choice and keeps the English call to action; the file's other unset value, 未选择 (`anki_deck_not_selected_subtitle`), would also do. **Carry to zh-rHK.** |

Counts: 0 🛑, 0 ❌, 1 ⚠️, 5 💬.

### Source-side notes

- **The hub digest's date is a fixed English-shaped pattern.** `CooldownTimeLabel.format` (used by `RootSettingsViewModel.cloudStandingDigest`) formats a date more than a day away with `SimpleDateFormat("MMM d", locale)`. In zh that gives 11月 3, with no 日 and a stray space, so `settings_pt_cloud_summary_trial` reads 免费试用至 11月 3. One tap away, the page's `formatDate` / `formatDateTime` use `getBestDateTimePattern` and read 11月3日. Tested with the JDK's `SimpleDateFormat` (11月 3; Android's ICU has the same 11月 for MMM), not on a device. The same function already feeds the cooldown lines (`note_mlkit_service_cooldown` and the others, "· Retry at") for dates more than a day out. A string cannot fix it; the skeleton path `formatDate` uses would.
- **`voice_service_failed_title` ("The voice service did not answer") heads reasons in which the service did answer**: the key was refused, the quota is spent, an HTTP error, audio in the wrong format, a list the app cannot read. Read as one alert, zh shows 语音服务未响应 over 该服务拒绝了 API 密钥。, a contradiction it inherits from the English. A neutral English title ("The voice service failed") would let every locale follow; zh would then become something like 语音服务出错.

### Clean areas (checked, no findings)

All 213 values were read where they render, against their neighbours on screen, with the render code opened from `callsites.txt`. Nothing was seen on a device.

**Ask section and the "In this sentence" group.** The section headers now read 原文 / 译文 / 单词 / 提问: 提问 is a two-character name like its siblings and sits in the ellipsized one-line header with room to spare. 切换提问可见性 follows the family (切换译文可见性, 切换单词可见性). In the status lines, 正在询问 Gemini… follows the file's 正在X… (正在查询…), and 由 Gemini 回答 mirrors `translation_source_label` 由 DeepL 翻译 exactly. 重试 is `update_error_retry`. 无法获取回答。 is followed by the reason from the error-pill family (Gemini：请求过多), which reads well under it. The spoiler line keeps the file's "⚠ " lead. The out-of-scope line reads naturally with PlayTranslate Cloud and with Gemini dropped in. Measured: the hint 输入你自己的问题… is 144 dp at 16 sp, in a field of about 270 dp (beside the 36 dp send button); the chip 语法解析 is 48 dp at 12 sp medium. Read as one alert, title 提问功能需要 AI 模型, body …请在“翻译服务”中添加在线 AI 服务，或开启设备端模型。 and button 翻译服务 hang together. Both the body's quoted page name and the button byte-match `settings_cell_translation_services`, and 设备端模型 is the file's term (`llm_prompt_advisory_too_long`). The word page's row 解释这个词在本句中的用法 and the icon's description 解释在本句中的用法 say the same thing. 关闭回答 serves the Ask card's ✕ and both explain ✕s (`WordExplainGroup`, `DefRowHtml`). The Ask surfaces say 这句话 and the explain surfaces say 本句; both are natural, and they never share a screen line.

**Word list and definitions.** 单词 · 6 is `section_words` plus the count (39 dp). 显示释义需要 Android System WebView。 keeps the app's name in Latin; that Android zh-CN shows it under that name is not checked. Every POS label is the Chinese grammars' term for Japanese where one exists: 他动词 / 自动词, サ变动词, カ变动词, 一段 / 五段 / 二段 / 四段动词, ナ变 / ラ变动词, い / な形容词, ク活用 / シク活用形容词, ナリ活用形容动词, 连体词. Where Chinese has no settled term the kana are kept: 文语サ变动词, ずる动词, の / たる形容词, と副词. The labels match the register of the existing 动词 / 形容词 / 副词 / 助动词. None contains ·, ・ or /, and the full-width parentheses in 一段动词（特殊） and 五段动词（不规则） are not separators. 系词 for the copula was weighed against the textbook 判断助动词 / 断定助动词. It is kept: it renders the comment's 繋辞, and it does not read as a second auxiliary beside `pos_auxiliary` 助动词.

**Anki.** User notes are 备注, kept apart from Anki's note object 笔记 (`anki_first_field_unmapped`). The group header, the picker option and the alert's quoted “备注” byte-match. Read as one alert, title 没有可存放备注的字段, body …是否不带备注直接保存卡片？ and buttons 仍然保存 (`llm_prompt_save_anyway`) / 取消 hang together. The two Yomitan options follow the file's 词频列表（JPMN 风格） shape (释义（Yomitan 格式）, 主词典（Yomitan 格式）) and stay distinct from the existing 释义 option. Their descriptions keep the Lapis field names verbatim in “” and say 用于 / 适用于 like their neighbours. 内置词典排在最后 matches `yomitan_single_dict_subtitle`. The fallback toast 已添加到 Anki（语音服务不可用，已使用设备语音） has the same shape as 已添加到 Anki（音频不可用） and the other toasts beside it. It is 324.5 dp at 14 sp, so two lines in a 296 dp toast, with nothing dropped.

**Capture overlay and icon actions.** The four-segment chooser now reads 翻译 / 假名注音 / 拼音 / 释义 / 无. 无 is `settings_digest_none`, and both new segments are shorter than the existing 假名注音. 叠加层：翻译。点按以更改。 and 隐藏叠加层选项 use the file's 叠加层 and 点按. 启用点按查词 sits naturally among the icon actions (截取屏幕, 更改游戏语言) and works as a Hotkeys row title and as the dialog title the code reuses for it (`HotkeysSettingsActivity:119-121`). 点按 is `icon_gesture_tap`.

**PlayTranslate Cloud: each state family read as a set.**
- Trial: 免费试用至 X on the hub and the page.
- Trial ended: PlayTranslate Cloud：免费试用已结束 on the pill, 试用已结束 on the hub, 试用已于 X结束 or 试用已结束 on the page.
- Membership inactive: 无有效会员 on the pill, the hub and the page, and 会员已于 X到期 when the end date is known. 到期 is "expired", the same state.
- Terms not accepted: 未接受条款 on the pill, the hub and the notice card, and 已暂停，接受条款后恢复。 under the greyed switches.
- Closed: 服务已停止运营 on the pill, 已停止运营 as the status value, PlayTranslate Cloud 已停止运营 on the card, and 该服务已不再提供。. 已停止运营 avoids 关闭, which next to 关 (`settings_pt_cloud_summary_off`) would read as switched off.

Each state reads as one state, and every state stays distinct from 未运行 / 当前离线 / 无法连接 / 响应异常. Measured: the pills are at most 236.8 dp at 14 sp (two lines allowed), and the hub digests at most 119 dp at 13 sp on a single line.

Join is 开通…会员 throughout (button, both nudges, 已经开通了？), and Subscribe is 订阅 in the email hints; the English keeps two words too. The sign-in and code family holds together. 验证码 is the code. The button 发送新验证码 is quoted verbatim in the rate-limited, invalid-code and key-not-stored notices. 邮箱地址 / 邮箱, 账号 (the Translation services page's word, `service_account_required`), 登录 / 退出登录 and 密钥 are each used one way. The checkbox reads 我同意《条款与隐私》. The link is the toolbar title's own words in book-title marks, the usual Chinese form for a linked agreement, and the span takes no space since it fills with Chinese. 条款与隐私 is 110 dp at 22 sp in the terms toolbar. you@example.com (the mech_check warning) is kept as the comment asks. The three toggles carry their new meanings: 强大的图像处理, …不消耗设备的性能。 and 优质翻译 (高级 stays "Advanced"). The old 识别屏幕文字 / 设备性能全部留给游戏 / 翻译文字 are gone.

**Voice service.** On the Text-to-speech page the groups read 日语语音 (the existing header) / 语音服务 / 导入的录音. Each row shows its own words: 连接语音服务 with 通过你自己的 API 密钥使用在线 AI 语音, 服务设置, 没有语音 and 无文字转语音引擎 (the same as `tts_no_engine_dialog_title`). The failure lines are one family of full sentences under 该服务…, with HTTP codes in full-width parentheses. The service page uses the LLM settings' own labels: API 密钥, 模型, 模型 ID, URL. 兼容 OpenAI follows the README's 兼容 OpenAI 的端点. 朗读指令 avoids 语音指令 ("voice commands"). 局域网 is `llm_backend_base_url_invalid`'s word. All eight {tokens} in the request legend and the two issue lines are byte-identical. Every alert was read as title + body + buttons. The quoted row names byte-match: 点按“模型” and 取消并点按“模型” (`voice_service_row_model`), “服务设置” (`voice_service_settings_row`), and the button 仍然保存 / 取消. Remove is 移除 and the key is 删除d, the split the English and `tr_service_remove_message` make.

**Imported recordings.** android.db stays as written. The group says 导入的录音, the row 加载 android.db 文件, and the progress 正在加载 android.db 文件, then 已复制 1.2 GB / 5.8 GB (the `bergamot_warmup_downloading` X / Y shape), then 正在检查文件…. The subtitle names no language, no community name and no website, and keeps "you must source this file yourself" (此文件需要你自行获取). The remove confirmation reads as one alert: 移除 android.db 文件？ with 该文件将从应用中删除… and the red 移除 android.db 文件. The failure lines are full sentences, and the database's English cause follows a full-width colon or sits inside full-width parentheses, with no space either way. The digest 已加载 android.db 文件 is 133 dp at 13 sp.

**The 7 MODIFIED keys and "AI".** "AI" is one Latin word with Pangu spaces: the chip (AI, the same width as English), the header AI 高级配置, 在线 AI 翻译器, 云端和设备端 AI 翻译器, and AI 模型 / AI 服务 in the Ask alert. The voice row's 在线 AI 语音 matches. No user-facing LLM is left except the debug row `settings_debug_force_mmap_weights`, as the glossary allows. (The section banner comment at the file's line 840 still says "ADVANCED LLM CONFIGURATION". It is a comment, not a string.)

**File hygiene.** `git diff` on the file touches exactly the 213 delta keys, plus 4 deletions of keys English no longer has: `lens_also_matches`, `pt_cloud_key_label`, `pt_cloud_key_hint` and `tts_voice_picker_title`. Each has 0 occurrences in `values/strings.xml`, so the deletions are right.

### Simplified Chinese appendix

**Script and register.** A script over all 213 values found that every Han character is in GB2312, so the text is Simplified only. There is no 您: the casual 你 is used throughout. There are no straight quotes, every quote is “ ”, and every value is NFC.

**Pangu spacing.** Checked by script with each `<xliff:g>` span counted as one unit:
- Han/Latin and Han/digit seams all take one space (在线 AI 翻译器, 需要 Android System WebView, 已复制 1.2 GB, HTTP codes inside full-width parentheses).
- No space sits beside full-width punctuation, and none sits between two Han runs.
- No half-width punctuation touches Han.
- The script flagged three seams, and all three are correct: 试用已于 %1$s结束 and 会员已于 %1$s到期 (the date starts with a digit and ends in 日), and 我同意%1$s (it fills with 《条款与隐私》).

**Placeholder contact points**, read with a real value dropped in:
- Service name: 正在询问 Gemini…, 由 Gemini 回答, and PlayTranslate Cloud 只回答…, PlayTranslate Cloud：免费试用已结束 (the colon pill has the family's shape), 无法连接 PlayTranslate Cloud。, 要从 PlayTranslate Cloud 退出登录吗？, 开通 / 继续使用 PlayTranslate Cloud.
- Email: 我们已向 you@example.com 发送验证码，10 分钟内有效。 (the plural keeps `other` only, the CLDR set for zh; with 1 it reads 1 分钟内有效), 订阅时请使用 you@example.com，….
- Dates: 免费试用至 11月3日 15:42, 会员有效期至 12月5日 15:42, 试用已于 11月3日结束 (2025年11月3日结束 in another year), 会员已于 11月3日到期.
- Sizes: 已复制 1.2 GB / 5.8 GB, 只有 2.1 GB，完整文件应为 5.8 GB.
- Model and voice: 该请求指定的语音是 Coral，模型是 gpt-4o-mini-tts。, 模型 tts-1 无法使用下列语音。, 模型列表中没有 tts-1-hd。.
- Overlay mode: 叠加层：释义。 (it fills with Chinese, no spaces).
- Cause: 读取此文件失败：database disk image is malformed.

**One spacing trade, left as is.** The hub digest's time on a 12-hour zh device is 下午3:42, which puts a space between 至 and 下 (Han beside Han). The same slot more often holds a digit-led value (15:42, or a date), which needs the space, so the space is kept. Its date form is a code issue (Source-side notes).

**For zh-rHK, derived in parallel.** All 1 ⚠️ and 5 💬 apply there as written, script-converted:
- PlayTranslate Cloud Alpha 版 (the width is the same in Traditional glyphs)
- 內置詞典
- 句中用法
- 此裝置上的金鑰將被清除。…
- 該服務的 API 金鑰將被刪除，…
- 請選擇

Mainland words in this delta that the HK swap table must catch: 账号→帳戶, 邮箱→電郵, 设备→裝置, 加载→載入, 文件→檔案, 应用→應用程式, 局域网→區域網絡, 隐私→私隱 (so 条款与隐私 becomes 條款與私隱 in both the toolbar title and the link), 密钥→金鑰, 音频→音訊, 网络→網絡, 屏幕→螢幕, 默认→預設, 添加→新增, 获取→取得, 运行→執行, 当前→目前, 文本→文字, 单词→詞語, 点按 stays, 叠加层→疊加層, 假名注音→振假名 (not in this delta's values, but next to 释义 on the chooser). The book-title marks 《》 around the link are standard in Traditional text too; the HK block's corner-quote rule covers quotation, not titles.

### Disposition (2026-11-16)

All 6 findings in the table applied byte-exact (1 applied: `⚠️`; 5 💬: `dictionary_title_builtin`, `word_explain_title`, `pt_cloud_sign_out_message`, `voice_service_remove_confirm_message`, `voice_service_model_none`). The six fixes are carried into zh-rHK with its Hong Kong forms (see the zh-rHK disposition). The CooldownTimeLabel.format date order is a code finding reported to the developer. After applying: `zh-rCN: 213 keys checked, 0 errors, 1 warnings, aapt2 ok`; only delta keys changed (scope check).

### Round 2 (2026-11-16), final review after applying round 1

Mechanical layer: `mech_check.py --locale zh-rCN --aapt2` -> `zh-rCN: 213 keys checked, 0 errors, 1 warnings, aapt2 ok` (the warning: `pt_cloud_email_hint` identical to English, the kept `you@example.com`); `l10n_diff.py` against the `l10n-sync` English -> `values-zh-rCN   missing=0  orphan=0  modified=7`, the 7 being the 7 changed keys, each holding the new meaning; README `readme_l10n_check.py zh-rCN` -> `[PASS] zh-rCN -> readme/README.zh-CN.md` (also PASS with `--require-header`). **No 🛑 issues.**


Round-1 changes checked (each compared by script with the table's suggested value, then read beside its neighbours):
- `pt_cloud_display_name_alpha`: landed byte-exact. I re-measured it with Android's fonts: 285.1 dp at 22 sp. That fits the 296 dp round 1 derived for the toolbar title (a MaterialToolbar with a nav icon, `activity_pt_cloud_settings.xml:24-32`). The key is the only source of the title on its four surfaces, and no other value in the file still says （Alpha 版）.
- `dictionary_title_builtin`: landed. 内置词典 now matches `yomitan_single_dict_subtitle` and `anki_content_glossary_primary_desc`. `settings_ocr_note_builtin` 内置 is a different, OCR-tier label and rightly untouched.
- `word_explain_title`: landed. 句中用法 is read in all three places the code uses it (the word page's group header, the title over the group's answer, the title over a word row's answer, `WordDetailBinder` / `WordExplainGroup` / `WordRowList`). It is only shown, never put into the prompt (`AskQuestion.title`). No string quotes the old 在本句中 as a title, and `cd_word_explain` and `word_explain_ask` still say 在本句中的用法.
- `pt_cloud_sign_out_message`: landed. Read as one alert: 要从 PlayTranslate Cloud 退出登录吗？ / 此设备上的密钥将被清除。… / 退出登录.
- `voice_service_remove_confirm_message`: landed. 其 now points back to 该服务. Read as one alert: 移除语音服务？ / 该服务的 API 密钥将被删除，… / 移除服务.
- `voice_service_model_none`: landed. 请选择 sits in the Model row's value slot (`OnlineTtsServiceActivity:219`, `Text.PT.RowValue` 13 sp), 39.0 dp against English's 44.1 dp. No other string quotes it. `voice_service_issue_no_model` 请选择模型。 is another alert's sentence and does not clash with it.
- Scope: `git diff` on the file touches the 213 delta keys plus the 4 deletions round 1 confirmed (`lens_also_matches`, `pt_cloud_key_label`, `pt_cloud_key_hint`, `tts_voice_picker_title`, none of them in English), and nothing else.

#### Findings (round 2)

No findings.

Fresh read of all 213 values by screen. I read each against its neighbours on screen, opened the render code where a width or a reuse was in question, and dropped real values into every placeholder. Nothing was seen on a device.

- **Ask section and "In this sentence".** 提问 / 输入你自己的问题… / 正在询问 Gemini… / 由 Gemini 回答 / 无法获取回答。 / 重试 read as one card, and keep the file's shapes (`translation_source_label`, `update_error_retry`). The alert hangs together as title + body + button. Its body's “翻译服务” and its button 翻译服务 both byte-match `settings_cell_translation_services`.
  - The word page's header 句中用法 sits over the row 解释这个词在本句中的用法, and the icon's description 解释在本句中的用法 says the same thing. The header no longer echoes the row.
- **Word list and definitions.** 单词 · 6. The 26 new POS labels sit in the register of the existing 名词 / 动词 / 助动词. None holds `·`, `・` or `/`; a script checked them.
- **Anki.**
  - 备注 is one word across the group header, the picker option and the alert's quoted “备注”.
  - The alert reads as one: 没有可存放备注的字段 / …是否不带备注直接保存卡片？ / 仍然保存.
  - The two Yomitan descriptions follow the existing Lapis rows: 高亮单词, and 用于 Lapis 的“…”.
  - 卡片类型 is the file's word, used 13 times, and 笔记类型 appears nowhere.
  - The fallback toast has the shape of its siblings.
- **Capture overlay and icon actions.** 释义 / 无 on the chooser. 叠加层：无。点按以更改。 reads well with every mode name dropped in. 启用点按查词 works as the icon action, the Hotkeys row and the dialog title.
- **PlayTranslate Cloud.** Each state reads as one state on the pill, the hub and the page:
  - trial: 免费试用至
  - trial ended: 免费试用已结束 / 试用已结束 / 试用已于 X结束
  - membership inactive: 无有效会员 / 会员已于 X到期
  - terms not accepted: 未接受条款
  - closed: 服务已停止运营 / 已停止运营

  Every state stays apart from the status values 运行中 / 未运行 / 当前离线 / 无法连接 / 响应异常. Join is 开通…会员 throughout. 发送新验证码 is the same words in the three notices that send the user to it. 我同意 with `pt_cloud_terms_link` dropped in reads 我同意《条款与隐私》, the toolbar title in book-title marks. The Alpha title is 196.4 dp at 15 sp medium (`Text.PT.RowTitle`) on the Translation services row beside the AI chip, against English's 188.2 dp.
- **Voice service.**
  - The failure lines are one family under 该服务…. The {tokens} in `voice_service_request_legend` and the two issue lines are identical to English (script).
  - “模型” and “服务设置” byte-match their rows.
  - The three Save-anyway alerts take `llm_prompt_save_anyway` 仍然保存 in the code.
  - Remove is 移除 and the key is 删除, as on the translation-service page.
- **Imported recordings.** No language, community name or website is named, and 此文件需要你自行获取 keeps the sourcing sentence. The progress, remove and failure strings read as their alerts. The English causes follow a full-width colon or sit in full-width parentheses.
- **The 7 changed keys and "AI".** The new meanings are in, and the old ones (识别屏幕文字, 翻译文字, 全部留给游戏) are gone. "AI" is the one Latin word on the chip, the header, both subtitles and the Ask alert. The file has no 大模型 / 语言模型 / 人工智能. The only user-facing LLM is the debug row the glossary keeps.
- **Script and spacing (script over all 213).**
  - Every Han character is in GB2312.
  - No 您, no straight quotes, every value NFC.
  - No Han/Latin or Han/digit seam lacks its space. No space sits beside full-width punctuation or between two Han characters. No half-width punctuation touches Han.
  - Every placeholder seam is right for what fills it: a space beside a Latin, number or brand value, none before 结束 / 到期 after a date ending in 日, none in 我同意《…》 or after a full-width colon.
- **Plural.** `pt_cloud_code_sent_to` has `other` only, the CLDR set for zh. It reads with 1 and 10.

#### Verdict (round 2)

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. All 6 round-1 fixes landed byte-exact and broke no neighbour. Round 1's two source-side notes (the hub digest's `MMM d` date, `voice_service_failed_title`) remain with the developer and are not string fixes.

**Correction to the round-1 Disposition (2026-11-16):** its list names the first applied finding as "1 applied: `⚠️`", a slip of the coordinator's script; that finding is ⚠️ `pt_cloud_display_name_alpha`, applied byte-exact like the others.

## Delta review 2026-11-23 (translation service picker, detached window, Auto Copy to Clipboard, text-to-speech auto-play, AI Voice Service: 27 new keys, 1 changed, 1 orphan removed)

Mechanical layer: `mech_check.py zh-rCN` -> `zh-rCN: 28 keys checked, 0 problems, 0 warnings`; `l10n_diff.py` against the sync's English base -> `values-zh-rCN   missing=0  orphan=0  modified=1`, the one being `audio_source_voice_service_name` (base "Voice service", now "AI Voice Service", locale AI 语音服务, which carries the new meaning). `git diff` on the file: 28 insertions, 2 deletions, i.e. the 27 new keys, the changed key replaced in place, and the coordinator's deletion of `tts_voices_section_header` (0 occurrences in English and in this file now). Nothing outside the delta changed. **No 🛑 issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| settings_auto_copy_subtitle, tts_auto_play_original_subtitle (2 strings, one fix) | 💬 | 截取后复制原文。自动翻译期间除外。 / 截取后朗读。自动翻译期间除外。 | 截取后复制原文，自动翻译期间除外。 / 截取后朗读，自动翻译期间除外。 | A 除外 clause is an exception to the rule just stated, and Chinese joins the two with a comma (每天营业，节假日除外). After a full stop, 自动翻译期间除外。 stands alone as a sentence, which follows the English's two-sentence break. With the comma both subtitles still match word for word, stay short, and keep 截取后 / 自动翻译期间 (the file's phrase, `settings_capture_interval_hint`). The English comment says "keep the two short sentences"; this keeps both statements and changes only the joint. Optional. **Carry to zh-rHK** if applied: 擷取後複製原文，自動翻譯期間除外。 / 擷取後朗讀，自動翻譯期間除外。 |

Counts: 0 🛑, 0 ❌, 0 ⚠️, 1 💬 (one row, two keys).

### Clean areas (checked, no findings)

Each value was read where it renders, beside its neighbours on screen, with the render code opened (`TranslationPicker`, `ChosenServiceTranslation`, `DetachedWindow`, `DetachedPage`, `TranslationSectionBinder`, `OverlayUiController.quickSettings`, `IconGestureBindings`, `TtsVoiceActivity`, `TtsVoiceLabels`, `OnlineTtsServiceActivity`, `AudioSourcePickerView`). Nothing was seen on a device.

**The picker, read as one alert.** Title 选择翻译服务, message 你选择的服务会重新翻译这段文字。你的设置保持不变。, then the existing headers 在线翻译 / 离线翻译 over the service buttons, then the footer 翻译服务 / 取消. The title has the same shape as `ocr_picker_title` 选择 OCR 工具, and 翻译服务 is `settings_cell_translation_services` exactly. The message has both facts. Its subject is the service the user picks, so it does not describe the footer button under the lists. 保持不变 is the file's wording (`pt_cloud_sign_out_message`). `cd_choose_translation_service` is the same text as the title, as `cd_choose_ocr` is `ocr_picker_title`. TalkBack reads it after the credit: 由 DeepL 翻译, 选择翻译服务.

**The failure alert, read as one alert.** 无法翻译 / Firefox Translations 无法翻译这段文字。 / 好的. The title is `anki_translation_error` and `hold_translation_failed` byte for byte. The title's words come back in the message, as they do in English. The more specific reasons that can take the message's place are the error pill's 服务名：原因 lines (`ChosenServiceTranslation.message` -> `TranslationErrorMessages`). The generic line is a full sentence beside them, the same mix as English.

**The bar and the idle text.** The pills read 自动 (暂停 while running) and 截取. All three are 28.0 dp at 14 sp, so each pill is 11 + 18 + 6 + 28 + 14 = 77 dp, against English Capture 98.1 dp and Pause 87.8 dp. 截取 is the file's capture verb (44 uses: 截取\n屏幕, 截取\n区域, 截取间隔). `detached_status_idle` 点按“截取”以翻译游戏画面 has the same shape as `status_idle` 点按“翻译”以截取游戏画面, and its quoted word byte-matches `detached_bar_capture`. The hint 拖动顶部栏以移动此窗口。拖动底部任一角以调整大小。其他操作都在 ⋯ 菜单中。 has three sentences and keeps ⋯ as is, spaced like the file's 点按 ⋮ 菜单 (`a11y_restricted_settings_addendum`). 拖动 is `icon_gesture_drag`, and 菜单 is the file's word (快捷菜单). 最小化 is AOSP's own word for the window's minimize button (the translator's fetch of WM Shell `minimize_button_text`; I did not fetch it again).

**The ⋯ menu, as a set.** The headings read 当前结果 / 文字 / 屏幕截取 / PlayTranslate. Each is a noun phrase on one line. Measured at 12 sp medium (room 248 dp): 当前结果 48.0, 文字 24.0, 屏幕截取 48.0, PlayTranslate 74.0. 屏幕截取 is the NOUN (`notif_channel_name`, `history_capture_screen_cd`). When the bar folds, the command row 截取 sits under it, so the two differ as the brief asks and the heading does not repeat the row. The rows, measured at 15 sp medium (room ≤ 208 dp):
- 隐藏原文 / 显示原文 / 隐藏译文 / 显示译文: 60.0 each, 78.0 at font scale 1.3.
- 最小化 45.0, 截取 / 自动 / 暂停 30.0.
- Their existing neighbours: 添加到 Anki 78.7, 朗读 30.0, 文字大小 60.0, 编辑区域 60.0, 游戏语言 / 你的语言 60.0.

The hide/show verbs are one pair (隐藏 / 显示), used the same way in both pairs. 原文 / 译文 are `section_original` / `section_translation`, which the eye buttons' labels already pair (切换原文可见性 / 切换译文可见性). 隐藏 is also the icon's Hide row (`floating_icon_close_label_hide`) in the last group, the same verb with no clash. Under the 文字 heading the row 文字大小 shares the word, as English's Text / Text size do.

**The icon's two entry points.** On the gestures page, under 拖动, the action 拉出结果窗口 sits beside 移到单词上查看释义 and reads as the same kind of command. 拉出 is "pull out" as of a drawer, and 结果窗口 names the window. On the quick-settings panel, 转为窗口 (60.0 dp) sits under 打开 PlayTranslate (126.2 dp) and says what the tap does, where a literal 分离 would say nothing. Its head noun 窗口 is the one the gestures page and the hint (此窗口) use, so the window has one name. The English row names no window either. 转为结果窗口 (the translator's alternative) would also fit; I see no reason to prefer it.

**Auto Copy to Clipboard.** 自动复制到剪贴板 uses Android's own 复制到剪贴板 / 剪贴板 (the translator's AOSP SystemUI fetch). The file had no 剪贴板 before, and its copy toasts 已复制 match SystemUI's `clipboard_overlay_text_copied`. Chinese has no title case, and the row sits under 边缘指示器 in the same plain form. The subtitle and `tts_auto_play_original_subtitle` share 截取后 and 自动翻译期间除外 byte for byte. 原文 is `tts_auto_play_original_title` / `section_original`, and 自动翻译 is `settings_header_auto_translate`. Only the joint is a nit (Findings).

**Text-to-speech page.** The headers on the page now read AI 语音服务 / 文字转语音 (or the engine's name) / 导入的录音 / 自动播放. The two rows under 自动播放 read 单词 with 查询单词时播放发音, and 原文 with 截取后朗读。自动翻译期间除外。. The titles are nouns and are `section_words` / `section_original` exactly. The words subtitle gains a verb (播放发音), so it reads as a subtitle rather than the fragment 查询单词时. 查询单词 is the file's phrase (4 uses). Using 播放 for words and 朗读 for the original holds up: `PronunciationPlayer` can play a recording for a word, while the original is always spoken from text, and 朗读 is the file's verb for that (`header_action_read_aloud`, `cd_read_original_aloud`). 在线 / 离线 are short status words, as in 在线翻译 / 离线翻译. They read "… · 在线 · 需要下载" with `tts_voice_needs_download`.

**The changed key.** AI 语音服务 uses the file's one Latin "AI", with a Pangu space (`service_llm_badge` AI, `settings_header_advanced_llm` AI 高级配置, `ask_no_llm_title` …AI 模型, `voice_service_connect_subtitle` 在线 AI 语音), and does not say 在线. As the settings page's toolbar title (22 sp regular, one line, room 296 dp on a 360 dp phone) it is 113.8 dp, 147.9 at font scale 1.3. As the 11 sp group header on the TTS page and in the Anki audio picker (`settings_group_header`, wraps) it is 57.2 dp + 7 × 1.32 ≈ 66.4 dp; textAllCaps changes nothing. The other `voice_service_*` strings keep the generic 语音服务 (连接语音服务, 语音服务未响应, 移除语音服务？, and the Anki toast's 语音服务不可用), as English does. No string quotes the header by name.

### Source-side notes

- **The bar's Capture button is spoken with a space inside a Chinese word.** `DetachedWindow.refreshActions` sets `captureAction.contentDescription` to `floating_menu_capture_screen` / `floating_menu_btn_capture_region` with `replace('\n', ' ')`, so TalkBack hears 截取 屏幕 / 截取 区域. That is a space between two Han runs (ja and zh-rHK have it too). Joining without a space for scripts that do not use spaces, or a dedicated content-description string, would fix it. The translator found it too; I confirmed it in the code. Cosmetic, not run.
- **A voice row's subtitle stays half English in zh.** `TtsVoiceLabels.subtitle` hard-codes the quality ("High quality") and joins the localized 在线 / 离线 / 需要下载 to it, so a zh row reads High quality · 在线 · 需要下载. CONTEXT already names this as known. A string cannot fix it; five quality strings would.

### Simplified Chinese appendix

**Script, register and spacing**, checked by script over the 28 values, each `<xliff:g>` span counted as one unit:
- Every Han character is in GB2312, so the text is Simplified only.
- No 您, no straight quotes, every value NFC, no dashes.
- Han/Latin seams take one space: AI 语音服务, and `%1$s` followed by 无法翻译.
- No space sits between two Han runs or beside full-width punctuation, and no half-width punctuation touches Han.

**Placeholder contact point** (`translation_pick_failed_generic`, the only placeholder in the delta), read with real values:
- Firefox Translations 无法翻译这段文字。, DeepL 无法翻译这段文字。, Gemini 无法翻译这段文字。, ML Kit 无法翻译这段文字。 and Hunyuan-MT 1.5 1.8B 无法翻译这段文字。 all read naturally.
- A Custom service is named 自定义 (`llm_backend_preset_custom`), so in that case the space falls between two Han runs: 自定义 无法翻译这段文字。. This is the file's settled trade for service-name slots: `translation_source_label` 由 %1$s 翻译 and `ask_answered_by` 由 %1$s 回答 space it the same way, and every other name in the slot is Latin. It is also rare: an online service's failure takes the error pill's wording, so only an unclassified failure reaches the generic line (`ChosenServiceTranslation.message`).

**For zh-rHK.** The one 💬 above carries as written, in Traditional script (given in the row).

### Verdict (round 1)

**PASS with one optional nit**: 0 🛑 / 0 ❌ / 0 ⚠️ / 1 💬 (two subtitles, one joint). Every term matches the file (截取, 原文 / 译文, 翻译服务, 自动翻译, 朗读, AI). Every cross-reference byte-matches (“截取”, 翻译服务). Every one-line widget is far under its room. The coordinator decides whether to apply the comma, and if so carries it to zh-rHK.

### Disposition (round 1, 2026-11-23)

Applied by the coordinator: the 💬 on `settings_auto_copy_subtitle` and `tts_auto_play_original_subtitle` (除外 clause joined with a comma). A bare 自动翻译期间除外。 reads as a fragment; the comment's "two short sentences" asks for brevity, and de, fr, es and pt-rBR joined the two in the same way. The same change is carried to zh-rHK. Mechanical check after the fix: `zh-rCN: 28 keys checked, 0 problems, 0 warnings`.

### Round 2 (2026-11-23), final review after applying round 1

Mechanical layer: `mech_check.py zh-rCN` -> `zh-rCN: 28 keys checked, 0 problems, 0 warnings`; `l10n_diff.py` against the sync's English base -> `values-zh-rCN   missing=0  orphan=0  modified=1`, the one being `audio_source_voice_service_name` (base "Voice service", now "AI Voice Service", locale AI 语音服务, which holds the new meaning). `git diff` on the file: 28 insertions, 2 deletions: the 27 new keys, the changed key replaced in place, and the deletion of `tts_voices_section_header` (0 occurrences in English, in this file and in the code). Nothing outside the delta changed. **No 🛑 issues.**

Round-1 changes checked:
- `settings_auto_copy_subtitle` 截取后复制原文，自动翻译期间除外。 and `tts_auto_play_original_subtitle` 截取后朗读，自动翻译期间除外。 landed byte-exact as round 1 suggested.
- The two still match word for word (截取后 … ，自动翻译期间除外。), so the mirror CONTEXT asks for holds.
- 自动翻译期间 is still the file's phrase (`settings_capture_interval_hint` 在自动翻译期间截取游戏画面的频率。), and 自动翻译 is `settings_header_auto_translate`.
- The auto-copy subtitle still ends in 。 like the subtitle above it (`settings_edge_indicator_subtitle` 叠加层显示期间，屏幕四周会出现柔和的光晕。), so the Overlay group's last two rows read alike.
- On the TTS page the fix leaves the pair as it was before: 查询单词时播放发音 (one phrase, no 。) over 截取后朗读，自动翻译期间除外。 (a clause with a comma, 。). That follows the English, which also has a period on one subtitle and none on the other, and the page's own habit (`tts_voice_default_subtitle` 引擎的默认语音 has no 。, `tts_no_engine_row_subtitle` has 。). The fix broke nothing nearby.

#### Findings (round 2)

None.

#### Clean areas (round 2)

A fresh read of all 28 values, each beside its on-screen neighbours, with the render code opened (`TranslationPicker`, `ChosenServiceTranslation`, `DetachedWindow`, `DetachedWindowBar`, `DetachedPage`, `TranslationSectionBinder`, `OverlayUiController`, `IconGestureBindings`, `TtsVoiceActivity`, `TtsVoiceLabels`, `OnlineTtsAudioSource`, `AudioSourcePickerView`). Widths measured with Measure.java and Android's fonts. Nothing was seen on a device.

- **The picker, as one alert** (`TranslationPicker.populate`): 选择翻译服务 / 你选择的服务会重新翻译这段文字。你的设置保持不变。 / 在线翻译 · 离线翻译 over the service buttons / footer 翻译服务 (outlined, gear) and 取消.
  - The title has the shape of `ocr_picker_title` 选择 OCR 工具.
  - The message gives both facts. Its subject is the service the user picks, so it cannot be read as describing the footer button.
  - The footer button is `settings_cell_translation_services` exactly.
  - `cd_choose_translation_service` equals the title, as `cd_choose_ocr` equals `ocr_picker_title`. TalkBack reads 由 DeepL 翻译, then 选择翻译服务.
- **The failure alert** (`ChosenServiceTranslation.failureAlert`): 无法翻译 / Firefox Translations 无法翻译这段文字。 / 好的.
  - The title is `anki_translation_error` and `hold_translation_failed` byte for byte.
  - With DeepL, Gemini, ML Kit or Hunyuan-MT 7B in the slot, the line reads naturally, with one space after the Latin name.
  - The more specific reasons that replace the message are the error pill's lines (`TranslationErrorMessages`).
  - A custom service named 自定义 puts a space between two Han runs. That is the file's settled trade for service-name slots (由 %1$s 翻译), as round 1 recorded.
- **The bar and the idle text.**
  - The pills read 自动 (暂停 while running) and 截取. Each label is 28.0 dp at 14 sp medium, the style CONTEXT now gives (36.4 at font scale 1.3). A pill is 11 + 18 + 6 + 28 + 14 = 77 dp, against English Capture 49.5 dp and Pause 39.1 dp for the label alone.
  - 点按“截取”以翻译游戏画面 has the shape of `status_idle` 点按“翻译”以截取游戏画面, and its quoted word byte-matches `detached_bar_capture`.
  - In the hint, 拖动底部任一角 ("either bottom corner") is accurate: the code gives both bottom corners a resize pad (`DetachedWindow.HandlePad`, BOTTOM_LEFT and bottom right).
  - ⋯ is kept, spaced as the file's 点按 ⋮ 菜单. 拖动 is `icon_gesture_drag`, and 其他操作 echoes `cd_more_actions` 更多操作.
  - 最小化 is the universal window-control word. Minimize never folds into the menu (`DetachedWindowBar`: "Minimize and the menu button always stand"), so it is in practice only the button's spoken name.
- **The ⋯ menu, as a set** (`DetachedWindow.Menu.menuGroups`).
  - Headings 当前结果 / 文字 / 屏幕截取 / PlayTranslate, at 12 sp medium (room 248 dp): 48.0 / 24.0 / 48.0 / 74.0 dp. The CJK ones are 62.4 dp at 1.3.
  - 屏幕截取 is the noun (`notif_channel_name`, `history_capture_screen_cd`). The folded command row under it is 截取 (`captureAction` uses `detached_bar_capture`), so heading and row differ.
  - Rows at 15 sp medium (room ≤ 208 dp): 隐藏原文 / 显示原文 / 隐藏译文 / 显示译文 are 60.0 dp each (78.0 at 1.3), and 截取 is 30.0. They sit beside 假名注音 / 拼音 and 文字大小 (60.0) in the 文字 group.
  - One hide/show pair (隐藏 / 显示) is used the same way in both pairs. 原文 / 译文 are `section_original` / `section_translation`, the nouns of the eye labels 切换原文可见性 / 切换译文可见性.
  - The same labels name the eye in the compact page's menu (`TranslationSectionBinder`), with the same words.
- **The two entry points.**
  - On the gestures page under 拖动, 拉出结果窗口 sits beside 移到单词上查看释义 as the same kind of command.
  - On the quick-settings panel, 转为窗口 sits under 打开 PlayTranslate and says what the tap does.
  - The window has one name across the gestures page (结果窗口), the panel (窗口) and the hint (此窗口).
- **Auto Copy to Clipboard.**
  - 自动复制到剪贴板 uses Android's 复制到剪贴板 / 剪贴板 (the translator's SystemUI fetch; not fetched again). It sits beside the file's copy family 复制 / 已复制 / 链接已复制.
  - No title case applies. The subtitle is checked above.
- **Text-to-speech page** (`TtsVoiceActivity`).
  - Headers: AI 语音服务 / 文字转语音 (or the engine's name) / 导入的录音 / 自动播放.
  - Under 自动播放: 单词 + 查询单词时播放发音, and 原文 + 截取后朗读，自动翻译期间除外。. The titles are nouns and equal `section_words` / `section_original`. 查询单词 is the file's phrase (`onboarding_a11y_row_lookup_title`, `settings_cell_dictionary_summary`). 播放 for words (which may be recordings) and 朗读 for the original (always spoken from text) stays justified.
  - The voice row's subtitle parts 在线 / 离线 are short status words, as in 在线翻译 / 离线翻译, and read "High quality · 在线 · 需要下载" (`TtsVoiceLabels.subtitle`).
- **The changed key.** AI 语音服务 uses the file's one Latin "AI" with a Pangu space (`service_llm_badge` AI, AI 高级配置, AI 模型, and the row under it 通过你自己的 API 密钥使用在线 AI 语音), and does not say 在线.
  - As the toolbar title (22 sp regular, room 296 dp) it is 113.8 dp, 147.9 at 1.3.
  - As the 11 sp group header (wraps) and the Anki audio picker's section header (`AudioSourcePickerView`, the same `settings_group_header`) it is short.
  - It is also the fallback pill name of a picked voice whose name is unknown (`OnlineTtsAudioSource.selectionLabel`), shorter than English there too.
  - The other `voice_service_*` strings keep 语音服务, as English keeps "voice service".
- **Script and spacing**, checked by a script over the 28 values, each `<xliff:g>` span counted as one Latin unit:
  - Every Han character is in GB2312.
  - No 您, no straight quotes, every value NFC, no dashes.
  - Each Han/Latin seam takes one space, no space sits between two Han runs or beside full-width punctuation, and no half-width punctuation touches Han. 0 issues.
- **Outside the delta (not a finding, noted for a later sync):** the OCR twin's `ocr_picker_message` OCR 负责从截图中提取文字。不同的工具可能更适合不同的字体 lacks the final 。 that the English's period and the new picker message both have.

#### Verdict (round 2)

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. Round 1's one fix (the 除外 joint on two subtitles) landed byte-exact, the two subtitles still mirror each other, and nothing nearby broke. Every term matches the file (截取, 原文 / 译文, 翻译服务, 自动翻译, 朗读, 剪贴板, AI). Every cross-reference byte-matches (“截取”, 翻译服务). Every one-line widget is far under its room. Round 1's two source-side notes (the bar Capture button's spoken 截取 屏幕, and the voice row's hard-coded English quality) remain code issues and are not string fixes.

### Disposition (round 2, 2026-11-23)

Round 2 found nothing. Applied after the final review at the developer's request, by the coordinator, without a further review round: `ocr_picker_message` (outside the delta) gets the final stop its English has, as its new twin `translation_picker_message` does. Analyzer, mechanical check and `:app:processDebugResources` green afterwards.

## Feature-time review 2026-11-23 (voice quality levels, the detached Capture button's spoken name: 7 keys localized with the code change)

Mechanical: `scripts/l10n_diff.py` missing=0 orphan=0; the 5 `tts_voice_quality_*` keys sit between `tts_voice_needs_download` and `tts_voice_online`, and the 2 `cd_detached_capture_*` keys between `detached_bar_capture` and `detached_bar_minimize`, as in English; no raw quote or apostrophe, no em dash, no leading or trailing space, no line break; each spoken name contains `detached_bar_capture` (case-insensitive, as `DetachedCaptureSpokenNameTest` checks). **No 🛑.**

### Findings

None.

### Clean areas

- **Scale.** 极高质量 / 高质量 / 标准质量 / 低质量 / 极低质量: 质量 is the file's word (`note_mlkit_*` 质量较低, `offline_backend_quality_label`, `deepl_settings_about` 高质量). Five distinct values, symmetric around 标准质量 ("a standard voice"). 极高 / 极低 are the idiomatic label forms; `tr_service_speed_very_slow` says 非常慢 on another screen, a predicate where 非常 is the natural word, so the two do not need to match. As the subtitle reads: 「极高质量 · 在线 · 需要下载」. Simplified only, no Latin run, so no Pangu space is owed.
- **Spoken names.** 截取屏幕 is byte-identical to `icon_action_capture_screen`; 截取区域 uses 区域, the word of `floating_menu_btn_capture_region` 截取\n区域. Both hold 截取 (`detached_bar_capture`), are one line, verb-object commands, a pair differing only in the object.
- **Render.** Both surfaces put the subtitle in `settings_row_choice`'s `tvRowSubtitle` (13 sp, no maxLines, no ellipsize: `TtsVoiceActivity.addChoiceRow`, `AudioSourcePickerView`), so a long level wraps and never clips; no width finding is possible here.

### Verdict

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. Nothing for the coordinator to decide.

## Delta review 2026-12-08 (Ask answer picker, saved questions and the Ask settings page, the Anki page for any Anki app, the audio recording alert, the built-in dictionary row: 46 new keys, 11 changed, 8 orphans removed)

Mechanical layer: `mech.py values-zh-rCN` -> `values-zh-rCN: 0 problems, 0 notes` (57 keys); `widths.py values-zh-rCN` -> `HARD rows over budget: 0`, and no SOFT row is marked `wide`. `git diff` on the file: the 46 new keys inserted, the 11 changed keys reworked in place, and the 8 orphans gone (`anki_not_installed_title` / `_message` / `_get`, `anki_permission_rationale_title` / `_message`, `btn_continue`, `settings_anki_get_app_summary`, `settings_anki_grant_summary`: 0 occurrences in English, in this file and in the code). Nothing else in the file changed. **No 🛑 issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| ask_prompt_system_row_subtitle | ⚠️ | 随每个问题一起发送的指令，无论是常用问题、你输入的问题，还是单词的解释按钮。 | 随每个问题一起发送的指令，无论是常用问题、你输入的问题，还是通过单词的解释按钮提出的问题。 | Under 无论是 X、Y，还是 Z, all three items must be kinds of 问题. The third item is a button (单词的解释按钮), so the sentence says a question can be a button. The English list has the same shortcut, but Chinese grammar shows it. The fix names the question asked through that button, in the words of the row right under it (`ask_prompt_word_row_subtitle` 点按单词的解释按钮时提出的问题). The subtitle wraps (`settings_row_nav` `tvRowSubtitle` has no maxLines; `AskSettingsActivity.wireNavRow` sets none), so the extra length costs nothing. **Carry to zh-rHK:** 隨每個問題一起傳送的指令，無論是常用問題、你輸入的問題，還是透過詞語的解釋按鈕提出的問題。 |
| fast_path_alert_message | 💬 | 要修复音频录制，请彻底关闭游戏，然后在 PlayTranslate 已经运行的情况下重新打开它。\n\n有些游戏播放音频的方式，只有在游戏打开前就已开启录制，才能被录下来。 | 要修复音频录制，请彻底关闭游戏，然后在 PlayTranslate 已经运行的情况下重新打开游戏。\n\n有些游戏播放的音频，只有在游戏打开前就已开启录制，才能被录下来。 | Two fixes, nothing added. (1) 它 comes right after PlayTranslate, so a quick reader can take it as "reopen PlayTranslate". Naming the game removes that reading, and Chinese repeats a noun more readily than English. zh-rHK already says 重新開啟遊戲. (2) In 播放音频的方式…才能被录下来, what gets recorded is the 方式 ("the way"), but a way cannot be recorded; the audio is what is recorded. 有些游戏播放的音频 keeps "play" and "some games" and stays one plain sentence. The PlayTranslate span is unchanged, as is the one `\n\n`. **Carry to zh-rHK:** 重新開啟遊戲 is already there; the second paragraph becomes 有些遊戲播放的音訊，只有在遊戲啟動前已開啟錄製，才能被錄下來。 |

Counts: 0 🛑, 0 ❌, 1 ⚠️, 1 💬.

### Clean areas (checked, no findings)

All 57 values were read by screen, each beside its existing neighbours, with real values in every placeholder. Nothing was seen on a device.

**1. The Ask answer picker, as one alert.** It reads: title 选择由谁回答, message 你选择的 AI 会重新回答这个问题。你的设置保持不变。, headers 在线 AI 服务 / 设备端模型 over the lists, then 取消.
- The message mirrors `translation_picker_message` (你选择的服务会重新翻译这段文字。你的设置保持不变。) sentence for sentence. Its second sentence is the twin's byte for byte.
- 你选择的 AI fits an online service and an on-device model alike: "AI" is the file's one word for both (`service_llm_badge`, `ask_no_llm_message`). 你选择的服务 would have fit only the first list.
- The headers are the exact wording of `ask_no_llm_message` (在线 AI 服务, 设备端模型), not the Translation services headers 在线翻译 / 离线翻译. They measure 70 and 62 dp of 232.
- 选择由谁回答 is a natural verb-plus-clause title. As the gear's spoken name (`cd_choose_ask_service`, the same text), TalkBack reads 由 Gemini 回答, then 选择由谁回答.

**2. Saved questions.** The translator's 常用问题 holds, tested three ways:
- *The list it names holds the app's own questions too.* `AskPresets.all` puts the built-in questions (语法解析) first, then the user's. So the settings summary on a fresh install reads 1 个常用问题, and the list opens with a question the user never saved. 常用问题 is right for that; 已保存的问题 would not be.
- *The FAQ worry.* The file has no 常见问题 anywhere. 常用问题 is only ever a header over 添加常用问题 or a noun inside a sentence, never where an FAQ link could be. The near-homograph does not mislead.
- *The alternative.* 快捷问题 ("quick questions") was weighed and gives no clear gain.

The term is the same in all eight keys that have it (`cd_ask_add_question` = `ask_settings_add_title` 添加常用问题, 新建 / 编辑常用问题, 此常用问题, the header, the summary, the system row's subtitle).

The editor page:
- Titles 新建常用问题 / 编辑常用问题: 132 dp, against 296 / 232 dp, and 228 dp while typing. Short enough for the 16 sp header over a game.
- Hint 标题 for the button's short name.
- Hint 关于截取到的文字要问的问题 uses the file's capture phrase 截取到的文字 (`history_hide_translations_toggle_subtitle`, `llm_backend_index_translate_note`) and does not say 句子.
- Delete is 删除 on the icon and the red button (`history_action_delete`, `yomitan_delete_confirm`).

The delete alert, read as one: 删除“语法解析”？ / 这会将此常用问题从“提问”部分移除。 / 删除.
- The quotes around the user's title follow the file's “%1$s” for user-named things (`anki_first_field_empty`). They also avoid both bad seams: 删除 语法解析 would put a space between Han runs, and 删除语法解析 runs the title into the verb. With a Latin title it reads 删除“Grammar breakdown”？.
- The body's 移除 for "removes … from" and the button's 删除 follow the English split and the file's own 这会将该服务从列表中移除 (`tr_service_remove_message`).
- “提问” is `section_ask` byte for byte. The file had no earlier way of naming a results section in a sentence; 部分 is the plain word.

**3. The Ask settings page.**
- 语言学习 sits between 配置 and 工具 as a short noun header.
- `settings_cell_ask` 提问 = `section_ask`. As the toolbar title it is 44 dp.
- The summary is `other` only (the CLDR set for zh), with the measure word 个. It reads 0 个常用问题, 1 个常用问题, 3 个常用问题, 21 个常用问题. The 12-question form is 83 dp of 216.
- 高级 is `voice_service_advanced_header`.
- 适用于所有问题的系统提示词 (195 of 264 dp) uses `llm_prompt_row_system_title` 系统提示词, with "for all questions" bound to the prompt.
- 单词问题 under 高级, with its subtitle 点按单词的解释按钮时提出的问题。…, reads as the question asked about a word. Read as a settings row under a system prompt, it cannot read as "a vocabulary problem", "a question's word" or "a spoken question". The subtitle's 上方的系统提示词 points at the row right above it, and its 解释 is `cd_word_explain`'s verb.

**The four editor titles** (the brief's main judgement):
- 提问功能的系统提示词 is 220 dp and 提问功能的单词问题 is 198 dp, against the 244 dp the RESET action (重置, short) leaves on a 360 dp phone. Both are whole titles and both fit, so nothing was cut.
- 提问功能 is how the file already names the section in running text (`ask_no_llm_title` 提问功能需要 AI 模型, `ask_no_llm_message`). It cannot be read as an order to ask, which a bare 提问 in front of 系统提示词 could be.
- The system-prompt title tells the page apart from the Translation services 系统提示词. The word title names the question asked about a word.
- The sibling 翻译提示词 is 110 dp in the same bar.

**4. The prompt editor.**
- 重置此提示词？ takes `llm_prompt_reset` 重置. 你的修改将被替换为内置提示词。 uses 修改 (`llm_prompt_discard_message`) and 内置 (`dictionary_title_builtin`).
- The context legend line extends its sibling word for word: 启用上下文时的最近几行文本，以及所查句子周围的屏幕文字.
- The answer-language line follows the 目标语言的英文名称 pattern: 回答所用的语言：英文名称、该语言自身的名称和代码.
- 所问的单词，及其读音和在句中的词形 uses 读音, the pronunciation reading (`anki_content_reading` 单词读音), not the act of reading. Its 词形 is `word_detail_group_forms`.
- The fatal line is built like `llm_prompt_fatal_missing_strings` (——否则…), with a literal {word}.

**5. The Anki page.**
- The explainer uses the retired string's 间隔重复 and says what Anki is and why its reviews work, plainly.
- The row and alert title are Anki 应用, and the line under it is 选择 PlayTranslate 保存卡片的应用。 (a locative relative clause, like 我存钱的银行), over buttons AnkiDroid / kuma3 Anki / 取消 (`AnkiAppPicker.populate`).
- The download button reads 下载 AnkiDroid / 下载 kuma3 Anki (120 of 284 dp).
- **Android wording, now checked:** I fetched AOSP PermissionController `res/values-zh-rCN/strings.xml` (main). The prompt's buttons are `grant_dialog_button_allow` 允许 / `grant_dialog_button_deny` 不允许, so the button 允许访问 uses the system's verb (and matches the file's 允许访问相机). The per-app permissions page is `app_permissions` 应用权限, so the toast's “应用权限” is Android's name for it. That this string is that page's title is from memory, not seen on a device.
- 访问未获允许 echoes 允许 / 不允许. The toast is 2 lines of 2 at 296 dp.
- 你的 Anki 应用 is one phrase in all four keys. The three 2-line toasts fit: 1, 2 and 2 lines.
- In `anki_send_failed_message`, 请确保它正在运行 replaces the second brand naturally.
- The two too-large keys changed only the span, and 无法发送到 Anki。 / Anki 无法接受 still read right.
- The audio offer, as one alert: 录制游戏音频？ (the switch title `anki_game_audio_row_title` as a question) / PlayTranslate 能保留最近几分钟的音频，让新的句子卡片附带语音台词的片段。你随时可以在设置中更改。 / 录制音频 / 取消. It reuses the switch subtitle's 最近几分钟 and 语音台词, and the file's 你随时可以在设置中… (`slow_ocr_prompt_message`).
- 将单词和句子保存为抽认卡 is 156 of 216 dp, so it is whole where English is cut.

**6. The audio recording alert.** 音频录制出错 sits beside `audio_recording_row_failed` 音频录制失败: game-audio recording, not screen recording. The body is fix first, then one plain why, with no audio terms. 彻底关闭 says "close for good", and 已经运行的情况下 gives a state the reader is already in, not a step. Only 它 and 方式 are findings.

**7. Yomitan.**
- 内置词典 = `dictionary_title_builtin` (60 of 182 dp).
- 关闭后，仅用于其他词典均未收录的单词 says what turning the switch off does, in 2 lines of 2.
- The two reworded keys lost exactly their clause: 内置词典排在最后。 in one, ；内置词典作为最后的后备 in the other, which keeps its final 。. Nothing else moved.

**8. Translation services.** Only 和 DeepL was added, after 在线 AI 翻译器. The added last sentence, 你针对这些文字提出的问题也可能会发送给 Bilibili。, keeps Bilibili in Latin, and the rest is unchanged.

**9. Text-to-speech.** “服务设置” byte-matches `voice_service_settings_row`, and 语音 ID is `voice_service_manual_voices_label`. 账号 is the file's word for an account at an online service (`service_account_required` 需要账号 on the Translation services page). 账户 stays with the billing notices (翻译服务账户).

**10.** 在应用中打开 is the standard spoken label, beside `cd_close` 关闭.

### Source-side notes

- `ask_prompt_system_row_subtitle`: the English lists "a word's explain button" among kinds of question. English tolerates it; languages that require the list items to agree do not, which is how the zh slip in Findings came about. The English could say "questions from a word's explain button".

### Simplified Chinese appendix

**Script, register and spacing**, checked by a script over the 57 values, with each `<xliff:g>` span counted as one unit:
- Every Han character is in GB2312.
- No 您, no straight quotes, every value NFC.
- Every Han/Latin and Han/digit seam has one space: 在线 AI 服务, 下载 kuma3 Anki, X 个, {word}——.
- No space between two Han runs or beside full-width punctuation, and no half-width punctuation next to Han.
- 0 issues. Both suggested values pass the same checks.

**Placeholder contact points**, read with real values:
- 删除“语法解析”？ / 删除“Grammar breakdown”？
- 下载 AnkiDroid / 下载 kuma3 Anki
- 你的 Anki 应用
- 选择 PlayTranslate 保存卡片的应用。
- 在 PlayTranslate 的“应用权限”中
- 0 / 1 / 3 / 21 个常用问题

**For zh-rHK** (written from this file): both rows carry, in the Traditional forms given in the table.

### Verdict (round 1)

**PASS with two fixes**: 0 🛑 / 0 ❌ / 1 ⚠️ / 1 💬.
- The ⚠️ is the system row's subtitle listing a button as a question.
- The 💬 is the audio alert's 它 and 方式.

Every term matches the file (提问, 常用问题, 你的 Anki 应用, 截取到的文字, 删除, 下载, 系统提示词, 内置词典, 设备端模型, AI). Every cross-reference byte-matches (“提问”, “服务设置”, 重置, 录制音频). All 11 reworded keys changed only where the English did. No width row is over or wide.

Not checked: anything on a device, including where Android zh-CN shows the Anki permission inside 应用权限 (it may be under `additional_permissions` 其他权限).

### Disposition (round 1, 2026-12-08)

Applied by the coordinator. Both findings applied byte-exact (⚠️ `ask_prompt_system_row_subtitle`, 💬 `fast_path_alert_message`). One more change was carried here from the zh-rHK review of the same sentence, so the two Chinese files keep one wording: `anki_page_description` 容易的内容 → 易记的内容. Afterwards the analyzer reads missing=0 orphan=0 for the locale, the mechanical check reports 0 problems on the 57 keys, no HARD row of the width check is over, and `:app:processDebugResources` passes. Nothing was looked at on a device.

### Round 2 (2026-12-08), final review after applying round 1

Mechanical layer: `mech.py values-zh-rCN` -> `values-zh-rCN: 0 problems, 0 notes` (57 keys); `widths.py values-zh-rCN` -> `HARD rows over budget: 0`, and no SOFT row is marked `wide`. `git diff` on the file: the 46 new keys at English's anchors, the 11 reworded keys in place, the 8 orphans gone. Nothing else moved. **No 🛑 issues.**

Round-1 changes checked:
- `ask_prompt_system_row_subtitle` …还是通过单词的解释按钮提出的问题。 landed byte-exact. All three items under 无论是…还是 are now kinds of 问题. The third uses the words of the row right under it (`ask_prompt_word_row_subtitle` 点按单词的解释按钮时提出的问题), so the two subtitles name the button and the question the same way. The longer line costs nothing: `settings_row_nav`'s `tvRowSubtitle` uses `Text.PT.RowSubtitle` (13 sp, no maxLines), and `AskSettingsActivity` sets maxLines 1 only on the saved-question rows (`bindSavedQuestions`), not on the two prompt rows.
- `fast_path_alert_message` 重新打开游戏 and 有些游戏播放的音频，… landed byte-exact. The PlayTranslate span is unchanged and `\n\n` occurs once. It still reads fix first, then one plain why.
- `anki_page_description` 易记的内容 landed. 难记 / 易记 now pair, and the value matches zh-rHK's word for word apart from script and 应用 → 應用程式.

#### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| fast_path_alert_message | 💬 | 要修复音频录制，请彻底关闭游戏，然后在 PlayTranslate 已经运行的情况下重新打开游戏。\n\n有些游戏播放的音频，只有在游戏打开前就已开启录制，才能被录下来。 | 要解决音频录制问题，请彻底关闭游戏，然后在 PlayTranslate 已经运行的情况下重新打开游戏。\n\n有些游戏播放的音频，只有在游戏打开前就已开启录制，才能被录下来。 | Only the opener changes; the span, the `\n\n` and the second paragraph stay byte for byte. 修复 means "repair" and takes a broken thing or a fault as its object (修复漏洞, 修复文件). With an activity as its object, 修复音频录制 is the English "fix" carried over word for word. This file's reviewed rendering of "To fix it" is 要解决此问题 (`a11y_stuck_message`), its titles say 解决图标消失问题 (`keep_running_title`), and 修复 appears nowhere else in the file. zh-rHK already opens with 要解決音訊錄製問題, and its round 1 named this exact difference, so the change also gives the two Chinese files one opener, the aim round 1's disposition gave for carrying 易记 over. Repeating 音频录制 after the title 音频录制出错 is right: the English body names "audio recording" too. Optional: the current text is understood. |

Counts: 0 🛑, 0 ❌, 0 ⚠️, 1 💬.

#### Checked

A fresh read of all 57 values by screen, each with its English comment and its on-screen neighbours, with real values in every placeholder. Nothing was seen on a device.

- **1. Ask answer picker.** 选择由谁回答 / 你选择的 AI 会重新回答这个问题。你的设置保持不变。 / 在线 AI 服务 and 设备端模型 over the lists / 取消. The second sentence is `translation_picker_message`'s byte for byte. 你选择的 AI fits a service and a model alike. The headers take `ask_no_llm_message`'s words, not 在线翻译 / 离线翻译 (70 and 62 of 232 dp). The gear's label equals the title, so TalkBack reads 由 Gemini 回答, then 选择由谁回答.
- **2. Saved questions.** 常用问题 is the one phrase in all 8 keys that carry the term (8 hits in the file, all delta keys). Round 1's test of it (the built-in 语法解析 in the same list, no 常见问题 anywhere) stands. The editor titles 新建 / 编辑常用问题 are 132 dp of 296 / 232 (228 while typing). The hints are 标题 and 关于截取到的文字要问的问题 (the file's capture phrase, no 句子). The delete alert, as `AskPresetEditorView.confirmDelete` builds it, reads 删除“语法解析”？ (or 删除“Grammar breakdown”？) / 这会将此常用问题从“提问”部分移除。 / 删除 (danger) and 取消. “提问” is `section_ask`, and 删除 is the file's Delete word.
- **3. Ask settings page.** 语言学习 sits between 配置 and 工具. 提问 = `section_ask` (44 dp as the toolbar title). The summary reads 0 / 1 / 3 / 21 个常用问题 (`other` only, measure word 个; 12 个常用问题 is 83 of 216 dp). 高级 = `voice_service_advanced_header`. 适用于所有问题的系统提示词 is 195 of 264 dp. 单词问题 reads as the question asked about a word, with 上方的系统提示词 pointing at the row above. The editor titles 提问功能的系统提示词 (220 dp) and 提问功能的单词问题 (198 dp) are whole in the 244 dp the 重置 action leaves on a 360 dp phone. Neither reads as an order to ask (提问功能 is the file's form, `ask_no_llm_title`), and the system one is told apart from the Translation services page's 系统提示词. Nothing was dropped to fit.
- **4. Prompt editor.** 重置此提示词？ takes `llm_prompt_reset`'s verb, and 你的修改将被替换为内置提示词。 uses 修改 as `llm_prompt_discard_message` does. The context legend starts with its sibling byte for byte. 回答所用的语言：英文名称、该语言自身的名称和代码 follows the 目标语言的英文名称 pattern. 所问的单词，及其读音和在句中的词形 uses 读音, the pronunciation reading (`anki_content_reading`). The fatal line has the ——否则 frame of `llm_prompt_fatal_missing_strings`, with a literal {word}.
- **5. Anki page.** The explainer is plain for a newcomer, with the retired string's 间隔重复. Anki 应用 works as the row title (value AnkiDroid / kuma3 Anki) and as the alert's title over 选择 PlayTranslate 保存卡片的应用。 (`AnkiAppPicker`). 下载 AnkiDroid / 下载 kuma3 Anki is 120 of 284 dp. 允许访问 and the toast's 允许 / “应用权限” rest on round 1's AOSP fetch (not repeated). 你的 Anki 应用 is the phrase in all four keys. The four toasts take 2 / 1 / 2 / 2 lines of 2. The two too-large keys changed only the span. The audio offer reads 录制游戏音频？ / a body reusing the switch subtitle's 最近几分钟 and 语音台词 / 录制音频 and 取消.
- **6. Audio alert.** 音频录制出错 sits beside `audio_recording_row_failed` 音频录制失败, so it is the game-audio recording. The body is short and plain, with no audio terms; only its opener is raised.
- **7. Yomitan.** 内置词典 = `dictionary_title_builtin` (60 of 182 dp). 关闭后，仅用于其他词典均未收录的单词 says the off state right, in 2 lines of 2. The two reworded keys lost exactly their clause and kept the rest, including the final 。.
- **8. Translation services.** Only 和 DeepL was added in one, and only the last sentence in the other (这些文字 points back to 截取到的文字, Bilibili stays Latin).
- **9. Text-to-speech.** “服务设置” byte-matches `voice_service_settings_row`, 语音 ID is `voice_service_manual_voices_label`'s word, and 账号 is round 1's settled choice.
- **10.** 在应用中打开 is the plain spoken label beside `cd_close` 关闭.
- **Script and spacing**, read by eye over the 57 values in `git diff` (a script that opened the locale file was refused by the repo's locale-file guard, so none was run this round; round 1's scripted check found the same). Each Han/Latin and Han/digit seam has one space (在线 AI 服务, 下载 kuma3 Anki, X 个, {word}——). No space sits between Han runs or beside full-width punctuation. No 您, no straight quotes, Simplified only.

#### Source-side notes

- `values/strings.xml:1333`: the fast-path block's comment still ends "Pending l10n batch." (zh-rHK's round 1 noted it too). It is stale once this sync lands.

#### Verdict

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 1 💬. Round 1's three changes landed byte-exact and broke nothing near them. Every term matches the file (提问, 常用问题, 你的 Anki 应用, 截取到的文字, 删除, 下载, 系统提示词, 内置词典, 设备端模型, AI). Every cross-reference byte-matches (“提问”, “服务设置”, 重置, 录制音频). No width row is over or wide. The one 💬 (`fast_path_alert_message`'s opener 要修复音频录制 → 要解决音频录制问题) is optional; applying it also aligns the opener with zh-rHK. Not checked: anything on a device, including whether AnkiDroid's permission shows on the 应用权限 page itself or under its 其他权限 group. The widths are `widths.py`'s font measurements on a 360 dp phone at font scale 1, not a running layout.

### Disposition (round 2, 2026-12-08)

The one optional finding of round 2 applied byte-exact: `fast_path_alert_message` now opens 要解决音频录制问题, the opener zh-rHK already had. Applied by the coordinator after the final review, at the developer's request, without a further review round. Afterwards the analyzer reads missing=0 orphan=0, the mechanical check reports 0 problems on the 57 keys, no HARD row of the width check is over, and `:app:processDebugResources` passes. Nothing was looked at on a device.

## Delta review 2026-12-15 (the Anki editor's Sentence header, the Yomitan page's Hanzi headers: 2 new keys, 1 existing key on a new screen)

Mechanical layer: a script given the folder name `values-zh-rCN` reports 0 problems, 0 notes. The file parses as XML and each of the three names occurs exactly once. The two new keys sit between the same neighbours as in English (`anki_group_notes` / `anki_notes_hint`; `yomitan_category_kanji_frequency` / `yomitan_category_pitch_accent`). No value in the file has a raw apostrophe or ASCII quote. The three values have no placeholder, markup, em dash, line break or edge space; every character is in GB2312 and NFC, and there is no 您. `scripts/l10n_diff.py --all`: values-zh-rCN missing=0 orphan=0. `git diff` on the file: +3 lines (the two new keys and one blank line), -0 lines; `word_detail_group_hanzi` is untouched. **No 🛑 issues.**

### Findings

None.

Counts: 0 🛑, 0 ❌, 0 ⚠️, 0 💬.

### Clean areas (checked, no findings)

Each header was read where the code renders it, beside its on-screen neighbours. Nothing was seen on a device.

- **`anki_group_sentence` 句子.** The comment asks for the word of `anki_mode_sentence`, and it is 句子 byte for byte: the word on the editor's mode chip (`WordAnkiReviewBinder.kt:353`, `TranslationResultActivity.kt:475`, `WorkspaceLookupPage.kt:145`) and the Sentence page's title (`WorkspaceSentencePage.kt:69`). The Word tab reads 释义 / 备注 / 句子 / 更多例句 / 截图, all short nouns of one form. 例句 was weighed, since it would pair with 更多例句 right below and the sentence goes on the card as its first example. The comment fixes the word, though, and 句子 keeps the captured sentence apart from the Tatoeba sentences the file calls 例句 (`anki_content_examples`, `word_detail_more_examples_loading`). 句子 is also the file's sentence word across Anki (句子卡片, 原文句子, 句子音频). The header style's textAllCaps does nothing to Han.
- **`word_detail_group_hanzi` 汉字, on both screens.** On the word page (`WordDetailBinder.kt:1421`) it heads the per-character breakdown for a Chinese source, as before. Its sibling `word_detail_group_kanji` is also 汉字, which is right: Chinese calls Japanese kanji 汉字 too. On the Yomitan page (`yomitanCategoryTitle`, `YomitanSettingsActivity.kt:59`) it now heads the character-dictionary section under a Chinese source. It pairs with 词语 above it (words, then characters), and it also covers a kanji dictionary imported beside a hanzi one, which the code puts under the same header. Two characters, no width risk.
- **`yomitan_category_hanzi_frequency` 汉字频率.** It uses 汉字, the word of `word_detail_group_hanzi`, as the comment asks, and it is byte-identical to `yomitan_category_kanji_frequency`. 字频 was weighed: it would mirror 词频 two headers up, but it drops the 汉字 the comment asks for and splits the pair with the Kanji twin. 汉字频率 is plain and clear, so changing it gains nothing.
- **The Yomitan page under both sources.** Chinese source: 词语 / 汉字 / 词频 / 汉字频率 / 音高重音 / 发音. Any other source: the same six headers, byte for byte. English tells Kanji from Hanzi; Chinese has one word for both, so a zh-rCN user sees one page under either source. That is correct, not a lost distinction.

### Source-side notes

None. The three comments match the code: `yomitanCategoryTitle` picks `word_detail_group_hanzi` and `yomitan_category_hanzi_frequency` only while `source.packId == SourceLangId.ZH`, and the Word tab's order is the one the binder's comment gives (Definitions, Notes, Sentence, More examples, Screenshot).

### Simplified Chinese appendix

- **Script and spacing.** All three values are Han only, Simplified, with no Latin or digit run, so no Pangu space is owed and none is present.
- **For zh-rHK.** Its file already has `anki_group_sentence` 句子 (= its `anki_mode_sentence`), `yomitan_category_hanzi_frequency` 漢字頻率 (= its `yomitan_category_kanji_frequency`) and `word_detail_group_hanzi` 漢字. Nothing to carry.

### Verdict

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. Nothing for the coordinator to decide.

### Round 2 (2026-12-15), final review after applying round 1

Mechanical layer: a script given the folder name `values-zh-rCN` (path built inside it) parses the file as XML with no duplicate names. Each of `anki_group_sentence`, `yomitan_category_hanzi_frequency` and `word_detail_group_hanzi` occurs exactly once, and the two new keys sit at English's anchors (`anki_group_notes` / `anki_notes_hint`; `yomitan_category_kanji_frequency` / `yomitan_category_pitch_accent`). None of the three English values or locale values has a placeholder, markup, quote, em dash or whitespace; the locale values are Han only and Simplified. `scripts/l10n_diff.py --all`: values-zh-rCN missing=0 orphan=0 modified=0. `git diff` on the file: +3 lines (the two keys and one blank line), -0; `word_detail_group_hanzi` is untouched. Round 1 had no findings, so nothing was applied and the file is as round 1 read it. **No 🛑 issues.**

#### Findings

None.

Counts: 0 🛑, 0 ❌, 0 ⚠️, 0 💬.

#### Checked

My own read came first, then round 1's. Nothing was seen on a device.

- **`anki_group_sentence` 句子.** Rendered by `ankiGroupHeader` (`WordAnkiReviewBinder.kt:723`), so the Word side reads 释义 / 备注 / 句子 / 更多例句 / 截图, five short nouns. It is byte-identical to `anki_mode_sentence`, the chip beside 单词 at the top of the same editor, as its comment requires. 例句 would echo 更多例句 below it, but the comment fixes the word, and 句子 is the file's sentence word across Anki (句子卡片, 原文句子, 句子音频). textAllCaps does nothing to Han.
- **`yomitan_category_hanzi_frequency` 汉字频率.** It uses 汉字, the word of `word_detail_group_hanzi`, as its comment asks, and matches its Kanji twin byte for byte. Under a Chinese source the page reads 词语 / 汉字 / 词频 / 汉字频率 / 音高重音 / 发音 (`yomitanCategoryTitle`, `YomitanSettingsActivity.kt` ~59-75, applied at ~435). 字频 would mirror 词频, but it drops the asked-for 汉字 and splits the pair.
- **`word_detail_group_hanzi` 汉字, both screens.** On the word page (`WordDetailBinder.kt:1421`) it reads 汉字 with the suffix 3 个字 (`word_detail_chars_count`). On the Yomitan page it heads the character section under 词语, and it also covers a kanji dictionary filed there. Chinese has one word for kanji and hanzi, so the zh-rCN page is the same under every source. That is correct.
- **The two extended English comments.** `anki_mode_sentence` now also names the workspace's Sentence page title (`WorkspaceSentencePage.kt:69`) and the word of `anki_group_sentence`. 句子 works as that page's title, and the header uses the same word, so the locale agrees. `yomitan_category_kanji_frequency` now names `yomitan_category_hanzi_frequency` as its Chinese-source twin. Both are 汉字频率, so the twins agree.
- **Round 1 (Delta review 2026-12-15).** I agree with its verdict and with each of its three key notes, including the 例句 and 字频 weighings. Its 例句 citations (`anki_content_examples`, `word_detail_more_examples_loading`) check out. One small difference: round 1 says 句子 keeps the captured sentence apart from the Tatoeba 例句. The English comment says this sentence goes on the card as its first example, so on the card it does sit among the examples. The case for 句子 rests on the comment's same-word rule and the chip match, and that case holds. Round 1's "Source-side notes: None" came before the two comments were extended. Read as written now, they still match the code and the locale.

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬.

# Traditional Chinese, Hong Kong (values-zh-rHK) localization review

Full review, 2026-10-05. The locale arrived complete in PR #37 from an outside contributor
(merged as 7082ab9d): all 1,009 translatable keys, in the same order as `values-zh-rCN`, built
from that reviewed file plus a hand-applied Hong Kong term pass.

Method. Every string was read. To separate the contributor's wording from script conversion,
each value was diffed against an OpenCC `s2hk` conversion of the `zh-rCN` value for the same
key: at merge, 474 keys differed (hand-edited) and 535 were identical (never touched). The
hand-edited half was read against English; the untouched half was scanned for Mainland
vocabulary, which is where almost every finding below came from. Android wording was checked
against AOSP's own `values-zh-rHK` (Settings, SystemUI, framework and SettingsLib on `main`,
plus Settings and SystemUI on the android14, android15 and android16 release branches).

Mechanical layer verified programmatically, before and after the fixes: all string and plurals
names present, no extras (`l10n_diff.py` missing=0 orphan=0 modified=0 against the `l10n-sync`
baseline); every `%n$s`/`%d` placeholder present; `<xliff:g>` spans, `<b>`, `\n`, `\{ \}` and
`&lt;`/`&gt;` counts match English wherever `zh-rCN` matches it (the only differences are the
ones `zh-rCN` already carries: `&amp;` rendered as 及 / 並 / 與 in three keys, the Anki brand
span dropped in `history_action_anki`, an `example` attribute on `dictionary_entries_count`); no
raw `'` or `"`; all 11 `<plurals>` are `other` only; brand names untouched; no Simplified
characters; Han/Latin spacing identical to `zh-rCN` in every key. `aapt2 compile` and
`:app:processDebugResources` pass. **No 🛑 build-breaking issues.**

## Findings

"Current" is the text as merged in 7082ab9d. Everything marked applied is now in the file
(47 keys changed, not yet committed).

| name | severity | current | suggested | note |
|---|---|---|---|---|
| onboarding_a11y_title | ❌ | 顯示在其他應用程式上層 | 在其他應用程式上面顯示 | The English comment says this is the Android system-settings name of the overlay permission and must match the OS translation; it is embedded in `onboarding_a11y_enable_title` as 啟用「%1$s」. Android zh-HK names the setting 在其他應用程式上面顯示 (`system_alert_window_settings`, `draw_overlay`; identical on android14, 15, 16 and main). The merged text was a conversion of the zh-CN name with 應用程式 swapped in. Applied. |
| onboarding_a11y_intro, mp_overlay_permission_title, mp_overlay_permission_message | ⚠️ | …顯示在其他應用程式上層 | …在其他應用程式上面顯示 | Same term in the sibling strings; the message quotes it in 「」 as the permission's name. The closing clause of the message (顯示在遊戲上層) is ordinary prose and was left. Applied. |
| qwen_mnn_, qwen35_2b_mnn_, gemma_e2b_mnn_, hymt2_, hymt_ `metered_warning_title` / `_message`, update_dialog_metered_note | ⚠️ | 按流量計費 | 按用量收費 | 11 keys, one fix. All were untouched conversions of the zh-CN Android term. Android zh-HK labels a metered network 按用量收費 (`data_usage_metered_yes`, `wifi_metered_label`); 流量 in this sense and 計費 are Mainland usage. Applied. |
| stream_kind_share_one_app, stream_kind_share_entire_screen, stream_kind_prompt_message | ⚠️ | 分享單一應用程式 / 分享整個螢幕 | 分享一個應用程式 / 分享整個螢幕畫面 | The parameters doc makes this a hard constraint: the buttons name the option the user just tapped in the system consent dialog. Android 16 zh-HK shows 分享一個應用程式 and 分享整個螢幕畫面; Android 14 and 15 show 單一應用程式 and 整個螢幕畫面. The merged text matched neither. English tracks the Android 16 wording, so the fix does too, in the buttons and in the sentence of the prompt that repeats them. Applied. |
| settings_support_donate_title | ⚠️ | 支援 PlayTranslate | 支持 PlayTranslate | Casualty of the file-wide 支持→支援 swap, which is right in the other twelve places it landed (不支援, 不再受支援, the 支援 group header). 支援 is technical support or compatibility; the donation row means backing the project, which is 支持. Applied. |
| settings_ocr_delete_camera_note, settings_ocr_delete_import_note, settings_ocr_delete_camera_import_note | ⚠️ | 切換回你的預設選擇 | 切換回你的標準選擇 | English says "your standard selection": the engine the user picked on the main OCR page, which the camera or import tool falls back to. `zh-rCN` keeps 标准选择 apart from the 默认 badge (`settings_ocr_default_badge`) that marks the recommended engine on the same screen, and `ja` does the same (標準の選択 / デフォルト). The term pass rewrote 標準 as 預設, the badge's own word, so the note read as "will switch to the 預設 engine", which is false whenever the user's standard pick is a different engine. Found on the post-merge pass. Applied. |
| translation_error_bad_response, translation_error_timeout | ⚠️ | 響應異常 / 無響應 | 回應異常 / 無回應 | Mainland 響應 in two untouched strings; Android zh-HK says 回應 (應用程式無回應). 無回應 keeps the timeout pill at three characters. Applied. |
| llm_prompt_reset, tr_service_status_quota_with_reset_fmt | ⚠️ | 重置 | 重設 | Android zh-HK renders Reset as 重設 throughout and never as 重置. Applied. |
| yomitan_update_skipped_title, overlay_turn_off_message | ⚠️ | 未應用更新 / 在 %1$s 應用中重新開啟 | 未套用更新 / 在 %1$s 應用程式中重新開啟 | The file's only two bare 應用. The first is the verb "apply", which is 套用 in Hong Kong usage; the second is the noun, 應用程式 in the other 25 places. Applied. |
| accessibility_dialog_message, overlay_icon_a11y_required_message | 💬 | 設定 → 無障礙 → 已下載的應用程式 | 設定 → 無障礙設定 → 已下載的應用程式 | The contributor already matched 已下載的應用程式. The step before it is titled 無障礙設定 on the Settings home page in Android zh-HK (`accessibility_settings`, same on 14, 15, 16), and the file's own buttons already say 開啟無障礙設定. Applied. |
| settings_ocr_note_builtin, yomitan_single_dict_subtitle | 💬 | 內建 | 內置 | The term pass changed the converted 內置 to 內建, which is the Taiwan form; Android zh-HK uses 內置 (內置喇叭, 內置顯示屏). Applied. |
| yomitan_update_skipped_message, translation_error_discard_card_message, history_live_session_title, yomitan_update_busy_message, settings_overlay_min_text_example, llm_prompt_row_translation_subtitle, llm_prompt_row_batch_title, update_check_failed_message | 💬 | 匹配, 丟失, 會話, 示例文字, 構建, 批量, 查找 | 相符, 遺失, 工作階段, 範例文字, 建立, 批次, 尋找 | Further Mainland carry-overs in untouched strings. 會話 reads as "conversation" in Hong Kong, which matters on a History card that groups game dialogue; Android zh-HK says 工作階段. The file already uses 建立 and 批次 elsewhere. Applied. |
| anki_models_unavailable, update_check_failed_message | 💬 | 無法連線 AnkiDroid / 無法連線 GitHub | 無法連線至 AnkiDroid / 無法連線至 GitHub | 連接→連線 left two transitive uses; the contributor's own `yomitan_update_check_failed_message` writes 無法連線至…. Applied. |
| yomitan_collection_imported_title | 💬 | 已匯入合集 | 已匯入詞典集合 | "Collection" was 集合 in `yomitan_page_description` (the contributor's edit) and 合集 here (untouched). Unified on the hand-chosen word, with 詞典 so the title stands alone. Applied. |
| update_dialog_view_release, settings_vertical_grow_subtitle, settings_ocr_use_manga_subtitle, history_empty_none, camera_no_text_hint | 💬 | 説, 閲, 裏, 着 | 說, 閱, 裡, 著 | Five converter glyph forms left beside the 啟 the contributor normalised by hand in 34 places. Android zh-HK uses 說, 閱, 裡 and 著 exclusively. Both sets are valid in Hong Kong; this is consistency with the file's own choice and with the system text around it. Applied. |
| icon_gesture_tap and 17 other keys | 💬 | 點按 | 輕按 | Android zh-HK says 輕按 (167 uses to 1). 點按 is nonetheless natural in Hong Kong (it is the iOS term there) and the file uses it uniformly, so it stays. **Left as a decision.** |
| nine `anki_content_*_desc` keys, anki_content_flag_targeted_sentence_desc | 💬 | 醒目標示詞語的… / 含醒目標示目標詞語的句子 | 醒目標示的詞語的… | Without 的 the compound can parse as an instruction ("highlight the word's…"), and the flag string stutters on 目標…目標. The structure mirrors `zh-rCN`'s 高亮单词的…, the contributor is a native reader, and adding 的 produces a double-的 chain. **Left as a decision.** |
| settings_header_configure | 💬 | 設定 | 各項設定 | 配置→設定 makes the Configure group header the same word as the screen it sits on (`settings_title`). `zh-rCN` has 配置 / 设置 and `ja` 各種設定 / 設定. Redundant rather than wrong. **Left as a decision.** |
| a11y_stuck_message_xiaomi | 💬 | 「自啟動」, 省電策略, 「無限制」 | (unverified) | These are a conversion of Xiaomi's zh-CN labels. Xiaomi's own Traditional Chinese labels may differ (Autostart is possibly 自動啟動). No source was available to check, and a web search turned up nothing usable. **Left; needs a Xiaomi device set to zh-HK.** |

## Verdicts

- **Register consistency**: clean. Casual 你 throughout (56 uses), zero 您, the same concise
  tone as `zh-rCN`.
- **Terminology consistency**: strong after the fixes. 設定 / 螢幕 / 擷取 / 儲存 / 開啟 /
  裝置 / 應用程式 / 檔案 / 音訊 / 記憶體 / 質素 / 網絡 / 帳戶 / 金鑰 / 欄位 / 詞語 / 詞典 /
  牌組 / 卡片 / 語言包 / 快捷鍵 / 疊加層 / 即時模式 / 振假名 are uniform, with no Mainland
  form of any of them left.
- **Android-settings wording**: the contributor matched 已下載的應用程式, 允許受限設定,
  快速設定 / 圖塊, 狀態列 and 文字轉語音. The misses were the overlay permission, the
  metered label, the share-scope buttons and the Accessibility entry, all now aligned to
  AOSP zh-HK.
- **Han/Latin spacing**: identical to `zh-rCN` in every key, including no space around
  placeholders that fill with a Chinese language name (偵測到%1$s文字, 不支援%2$s).
- **Grammar around placeholders**: good. Measure words are right (台顯示器, 部詞典, 個牌組,
  個釋義), and the reordered `%2$d 部詞典中的 %1$d 部` survives conversion.
- **Truncation risk**: none. The bottom bar is two characters per item (自動 / 暫停 / 設定 /
  區域), the two-line buttons are 擷取\n區域 and 擷取\n螢幕, and no hand edit lengthened a
  width-constrained label. The longest change, 分享整個螢幕畫面, is an alert button.
- **Legal text** (`hymt_legal_*`): a faithful conversion of the reviewed `zh-rCN` text. §5(b),
  the 歐盟 / 英國 / 韓國 list and 聲明並保證 are intact; the only edits are the quote style
  around 同意 and 啓→啟 on the button.
- **Overall**: ship. One ❌, eight ⚠️ and ten 💬; the ❌, all eight ⚠️ and six 💬 are applied,
  four 💬 are recorded decisions.

## Clean areas (checked, no findings)

- **The hand-edited half.** Apart from the findings above, the 474 hand edits are accurate
  and natural: 64 位元裝置, 全螢幕, 狀態列通知, 堆疊追蹤, JSON 陣列, 上下文視窗,
  漫畫壓縮檔, 瀏覽器擴充功能, 中繼資料, 私隱政策.
- **File versus document.** 文件→檔案 was applied to files (21 uses) while "document" in
  `settings_cell_image_import_summary` and `image_import_landing_title` was deliberately
  turned from 文檔 into 文件, the Hong Kong word for a document. The two remaining 文件 are
  those, and they are correct.
- **Rewritten sentences.** Where the contributor restructured rather than swapped
  (`tr_service_order_footer`, `tr_service_offline_footer`, `yomitan_page_description`,
  `llm_backend_base_url_invalid`, `stream_kind_prompt_message`, `error_single_app_not_fullscreen`)
  the meaning tracks English, including the fallback order and the "be wary for auto
  translation" warning.
- **Quotes.** All 36 quote pairs are 「」; no curly or straight quotes remain. Quoted button
  and field names still match their targets (「翻譯」, 「繼續」, 「暫時隱藏」 / 「關閉」,
  「正面」 / 「背面」, 「自訂…」).
- **Furigana.** 振假名 in all 12 places (`zh-rCN` says 假名注音); bare 假名 is kept for kana
  in `anki_content_reading`, and 讀音 for "reading". The composed hint strings
  (自動%1$s, 長按以顯示%1$s) read correctly with 振假名 and with 拼音.
- **Keyword tokens.** `{text}`, `{strings}`, `{source}`, `{source_code}`, `{target}`,
  `{target_code}` and `{N}` are byte-identical in the bare-prose strings.
- **`Example:` samples.** 聞く, きく, 友達に<b>聞いた</b>, ★★★, noun and 0,2 are left
  unlocalized; the label is 例子：.
- **The `misc_*` and `pos_*` chips.** Pure conversions of the audited `zh-rCN` labels. The
  four clusters stay distinct (貶義 / 冒犯語 / 粗俗 / 蔑稱; 古語 / 廢語 / 過時 / 歷史詞;
  口語 / 非正式 / 親暱 / 俚語; 敬辭 / 謙辭 / 禮貌語), no label contains a separator
  character, and 網絡用語 is the Hong Kong form.
- **Adjacent rows.** 任何語言 (`lang_pick_any`) stays distinct from 全部
  (`lang_section_all`); the update alerts keep 已更新到最新版本 apart from 已是最新版本.
- **Em dashes.** The file keeps `zh-rCN`'s "——", which is native punctuation and exempt from
  the English-only em-dash rule.

## How the file differs from a script conversion of zh-rCN

After the fixes, 494 of 1,009 values differ from OpenCC `s2hk`(`zh-rCN`). The swaps, with the
number of occurrences converted (none of the left-hand forms remain):

| Mainland (converted) | Hong Kong | n | | Mainland (converted) | Hong Kong | n |
|---|---|---|---|---|---|---|
| 單詞 | 詞語 | 46 | | 密鑰 | 金鑰 | 15 |
| 設置 | 設定 | 41 | | 識別 | 辨識 | 12 |
| 截取 | 擷取 | 38 | | 假名注音 | 振假名 | 12 |
| “ ” | 「」 | 36 | | 高亮 | 醒目標示 | 11 |
| 屏幕 | 螢幕 | 36 | | 文本 | 文字 | 11 |
| 啓 | 啟 | 34 | | 按流量計費 | 按用量收費 | 11 |
| 導入 | 匯入 | 30 | | 當前 | 目前 | 10 |
| 打開 | 開啟 | 24 | | 獲取 | 取得 | 10 |
| 設備 | 裝置 | 24 | | 加載 | 載入 | 9 |
| 質量 | 質素 | 24 | | 列表 | 清單 | 9 |
| 保存 | 儲存 | 22 | | 檢測 | 偵測 | 8 |
| 音頻 | 音訊 | 22 | | 默認 | 預設 | 8 |
| 內存 | 記憶體 | 21 | | 拖動 | 拖曳 | 7 |
| 文件 (file) | 檔案 | 21 | | 實時 | 即時 | 7 |
| 添加 | 新增 | 20 | | 運行 | 執行 | 7 |
| 字段 | 欄位 | 17 | | 賬 (賬號, 賬户, 賬單) | 帳 | 7 |
| 禁用 | 停用 | 16 | | 菜單 / 自定義 / 創建 | 選單 / 自訂 / 建立 | 6 each |
| 支持 | 支援 | 12 | | | | |

Smaller ones: 導出→匯出, 字符→字元, 隱私→私隱, 界面→介面, 圖標→圖示, 粘貼→貼上,
搜索→搜尋, 鏈接→連結, 後台→背景, 元數據→中繼資料, 模板→範本, 數組→陣列, 窗口→視窗,
狀態欄→狀態列, 顯示屏→顯示器, 共享→分享, 連接→連線, 發送→傳送. 支持 stays 支持 only on
the donation row.

## Not verified here

- **On-device rendering.** The contributor reports a pass on an Android 16 phone; nothing
  was installed or run for this review, and the 47 post-merge edits have not been seen on a
  device.
- **Taiwan and Macau users.** By Android's script-based matching this file is also what
  zh-TW and zh-MO users receive, since it is the app's only Traditional-script locale. That
  follows from the platform's resolution rules and was not confirmed on a zh-TW device. The
  wording is Hong Kong's (質素, 私隱, 網絡, 圖塊), readable in Taiwan but not Taiwan usage.
- **Xiaomi's labels** in `a11y_stuck_message_xiaomi` (see the last finding).

## Delta review 2026-10-07 (41 keys + 2 orphans: bug-report email, Support rows, kill notice, Fix disappearing icon page)

Mechanical layer verified: `python3 PKT/../tools/mech_check.py PKT/../keys.txt zh-rHK` reports
`checked 1 locales x 41 keys; problems: 0` (all 41 present; `<xliff:g>` spans and `%1$s`
byte-identical to EN; `\n` counts match in the email body; no unescaped `'`/`"`, stray tags,
double spaces or edge spaces), and `python3 scripts/l10n_diff.py --locale
app/src/main/res/values-zh-rHK/strings.xml` reports `missing=0 orphan=0 modified=0` (in sync).
Also checked: the file parses, no duplicate `name=`, the two orphans
(`settings_debug_export_logs_title` / `_subtitle`) are gone and `settings_debug_export_logs_subject`
stays; every Han character in the delta is in Big5 (no Simplified forms) and none of the
converter glyphs 啓 説 閲 裏 着 appears; no 您; quotes are 「」 throughout (nine keys), no “ ”.
**No 🛑 build-breaking issues.**

**Render code read before reviewing.**
- `MainActivity.maybeShowKillNotice` picks one body by exit kind and appends `' '` + `kill_notice_restored`
  only when a floating icon is actually on screen; See options (accent fill) opens `KeepRunningActivity`,
  Not now cancels. After 。 the code's ASCII space shows as a small extra gap in Chinese: harmless, and
  only the code could drop it.
- `KeepRunningActivity`: the Report a bug row under the cards binds the Settings row's two strings; the
  Xiaomi battery card reuses `keep_running_battery_line`; the close-after-lock card opens the system
  Battery screen (`ACTION_POWER_USAGE_SUMMARY`), the Huawei card the App launch list and the Samsung card
  the global firmware's Device care battery activity (`com.samsung.android.lool`), each falling back to
  App info.
- `LogExporter`: the no-email toast is `LENGTH_LONG` with the address filled in and is followed at once by
  the share sheet; the hub summary in `settings_row_hub.xml` is `singleLine` + `ellipsize="end"`.

### Findings (delta, round 1)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| keep_running_huawei_app_launch_line | ⚠️ | 為 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> 開啟「允許自動啟動」、「允許關聯啟動」和「允許在背景執行」。 | 為 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> 開啟「允許自動啟動」、「允許二次啟動」和「允許背景活動」。 | Huawei Hong Kong's own page, read today (consumer.huawei.com/hk, zh-hk00414587): 「…進入應用程式啟動管理，關閉應用程式的自動管理開關，…手動選擇啟用或關閉允許自動啟動、允許二次啟動或允許背景活動」; zh-hk00428704 repeats 允許背景活動. 關聯啟動 is the zh-CN label converted, and 在背景執行 a fresh translation of the English. The card title's 應用程式啟動管理 already matches the page. |
| keep_running_oppo_auto_launch_title | ⚠️ | 允許應用程式自啟動和完全背景行為 | 允許自動啟動和背景活動 | The China-ROM labels (允许应用自启动 / 允许完全后台行为) run through the file's swaps: 自啟動 is the Mainland abbreviation, and 後台→背景 turned a recognisable China-ROM label into 完全背景行為, which no ROM shows. OPPO's Hong Kong and Taiwan models run the international ColorOS, whose English switches are "Allow auto launch" and "Allow background activity"; the suggestion follows those and the English card, worded as Huawei HK words its own equivalent switches. One search found no Traditional Chinese ColorOS source, so the on-screen words stay unverified. |
| keep_running_huawei_close_after_lock_line | ⚠️ | 此選項位於「電池」>「更多電池設定」中。否則每次螢幕鎖定時 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> 都會被關閉。 | 此選項位於「電池」→「更多電池設定」中。開啟時，每次鎖定螢幕都會關閉 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g>。 | 否則 needs a condition to negate. Here it follows the sentence that says where the option is, so it attaches to the location ("if it is not there"); ja (オフにしないと) and ko (끄지 않으면) recast it the same way. Separator: next row. 電池 › 更多電池設定 is confirmed on Huawei HK's page, read today (zh-hk00428704: 前往設定 > 電池 > 更多電池設定). |
| keep_running_samsung_never_sleeping_line | 💬 | 位於「裝置維護」>「電量」>「背景使用量限制」中。手機需要記憶體時，會關閉正在休眠的應用程式。 | 位於「裝置維護」→「電量」→「背景使用量限制」中。手機需要記憶體時，會關閉正在休眠的應用程式。 | Separator only. These two keys hold the file's only bare `>` paths; every other path in the file is → (設定 → 無障礙設定 → 已下載的應用程式), the translator's notes say →, and the other 11 locales use an arrow (ar ←) or prose. No spaces beside 「」, which carry their own (ja does the same). The labels stay: they match Samsung Hong Kong's official page. |
| keep_running_xiaomi_autostart_title; a11y_stuck_message_xiaomi (not in the delta) | 💬 | `keep_running_xiaomi_autostart_title`: 允許「自啟動」<br>`a11y_stuck_message_xiaomi`: 在小米裝置上，你亦需在應用程式的系統設定中為 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> 開啟「自啟動」，並將省電策略設為「無限制」。否則系統會不斷停止該服務。 | `keep_running_xiaomi_autostart_title`: 允許「自動啟動」<br>`a11y_stuck_message_xiaomi`: 在小米裝置上，你亦需在應用程式的系統設定中為 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> 開啟「自動啟動」，並將省電策略設為「無限制」。否則系統會不斷停止該服務。 | 自啟動 is the Mainland 自启动 converted. Search summaries of Xiaomi's Hong Kong and Taiwan FAQs (mi.com/hk KA-499278, mi.com/tw KA-510918; the pages need JavaScript and were not read; Xiaomi marks them machine-translated from English) give the HyperOS switch as 後台自動啟動 (設定 → 應用程式 → 權限). 自動啟動 is inside that label and 自啟動 is not; Huawei HK (允許自動啟動) and this file's vivo card say 自動啟動 too. Secondary evidence on the full review's open item, hence 💬; change both keys or neither. |
| settings_support_report_bug_subtitle | 💬 | 以電郵將日誌傳送給支援團隊。長按改為分享。 | 將日誌電郵給支援團隊。長按改為分享。 | 273 dp against English's 256: the hold hint clips even at 411 dp (267 dp), where English fits whole. 電郵 as a verb is everyday Hong Kong usage (請電郵至…), and the suggestion measures 234 dp, whole from 393 dp up, tap action still first. The Fix disappearing icon page shows the same string wrapped. |

### Clean areas (delta) — checked, no findings

**Conversion audit, key by key against zh-rCN.** Structure and placeholder order follow zh-rCN in all 41
keys, and the hand edits improve on it: 為了省電而, 任何畫面 for 任意界面, 降低…的機會, 優先次序 (as in
`yomitan_single_dict_subtitle`), 此選項. The swaps are all in: 傳送, 電郵, 應用程式 (no bare 應用), 檔案,
透過, 圖示, 裝置資訊, 記憶體, 設定, 新增, 開啟, 執行, 重新啟動, 背景; 支援團隊 takes the technical-support
sense under the 支援 header, while the donation row keeps 支持. Apart from the OEM labels in the rows above
(自啟動, 完全背景行為), no Mainland word survives. Glyphs: 啟 throughout and none of 啓 説 閲 裏 着; 什麼 as
in the file's two existing uses; 「」 only.

**Kill notice, read as the user meets it.** As in zh-rCN: each body with " 現在已重新開啟。" appended reads
naturally, since PlayTranslate stays the topic; 已開啟的 pairs with 重新開啟; 部分手機會為了省電而這樣做 is
the better of the two locales' sentences. 查看解決方法, and 暫不 = `btn_not_now`.

**Support card and the page.** 解決圖示消失問題 is byte-identical in the row and the toolbar (176 dp of
~272). 報告錯誤 in `keep_running_empty` matches the row beneath it, and 重現 matches `crash_email_body`.
Each 否則 line follows an imperative title; the OPPO and vivo lines are identical, as in English. The tile
and restart cards reuse 新增快速設定圖塊 and the `a11y_stuck_message` wording; 無障礙設定 is Android
zh-HK's own entry name.

**Email flow.** 傳送崩潰報告 / 傳送錯誤報告; the subject mirrors `crash_email_subject`; the body is
full-width, with 發生了什麼事？ and the precedent's 裝置資訊 / 近期日誌. 電郵 is Android zh-HK's word. The
toast wraps to 2 lines at 296 and 320 dp with the address whole on line 2; the hold path keeps 分享日誌 /
PlayTranslate 日誌.

**Platform labels.** 電池用量 (from 應用程式電池用量) and 「無限制」 match AOSP zh-HK. Samsung: 裝置維護,
電量, 背景使用量限制, 永不自動休眠的應用程式, 正在休眠的應用程式 and the 加入 verb all match Samsung Hong
Kong's official page. Huawei: 應用程式啟動管理 and 電池 › 更多電池設定 are confirmed on Huawei HK's own
pages; 鎖屏清理 is the historical name (known issue 1), unverifiable in Traditional Chinese and harmless.
vivo 自動啟動 / 背景高耗電 and Xiaomi 省電策略 / 無限制 / 最近任務 have no Hong Kong source; they read
naturally and stay.

**Widths and mechanics.** Keep-running subtitle 160 dp; the Report a bug subtitle's first sentence,
182 dp, is visible even at 216 dp. 你 throughout; Pangu spacing identical to zh-rCN and checked
programmatically.

### Verdict (round 1)

3 ⚠️ + 3 💬. To apply: `keep_running_huawei_app_launch_line`, `keep_running_oppo_auto_launch_title` and
`keep_running_huawei_close_after_lock_line` (⚠️), plus `keep_running_samsung_never_sleeping_line` and
`settings_support_report_bug_subtitle` (💬). The Xiaomi 自動啟動 pair is recommended as well; its evidence
is secondary, so it can wait for a device, but both keys move together.

### Round 2 (2026-10-07), final review after applying round 1

Mechanical layer re-run: `python3 PKT/../tools/mech_check.py PKT/../keys.txt zh-rHK` reports
`checked 1 locales x 41 keys; problems: 0` (the same check on `a11y_stuck_message_xiaomi`, changed
outside the delta in round 1: 0), and `python3 scripts/l10n_diff.py --locale
app/src/main/res/values-zh-rHK/strings.xml` reports `missing=0 orphan=0 modified=0` (in sync). Also
re-checked: the file parses, no duplicate `name=`, the two orphans are gone and
`settings_debug_export_logs_subject` stays; every Han character in the delta and in
`a11y_stuck_message_xiaomi` is in Big5, none of 啓 説 閲 裏 着 appears; no 您; quotes 「」 only; no
bare `>` left; Pangu spacing at every Han/Latin and Han/placeholder boundary.
**No 🛑 build-breaking issues.**

**Round-1 fixes:**
- `keep_running_huawei_app_launch_line` (⚠️): applied, byte-identical: 「允許自動啟動」、「允許二次啟動」和「允許背景活動」,
  Huawei Hong Kong's own labels.
- `keep_running_oppo_auto_launch_title` (⚠️): applied, byte-identical (允許自動啟動和背景活動). It now shares
  自動啟動 and 背景活動 with the Huawei line and the vivo title.
- `keep_running_huawei_close_after_lock_line` (⚠️): applied, byte-identical; 開啟時 takes 此選項 as its subject.
- `keep_running_samsung_never_sleeping_line` (💬): applied, byte-identical. No `>` path is left in the file
  (the only `&gt;` is the `&lt;img&gt;` sample in `anki_content_picture_desc`).
- `keep_running_xiaomi_autostart_title` with `a11y_stuck_message_xiaomi` (💬, the second key outside the
  delta): both applied, byte-identical. The card says 允許「自動啟動」 and the alert says 開啟「自動啟動」; both
  also say 將省電策略設為「無限制」 in the same words. 自啟動 now appears nowhere in the file, and the out-of-delta
  string passes the same mechanical check as the delta.
- `settings_support_report_bug_subtitle` (💬): applied, byte-identical (將日誌電郵給支援團隊。長按改為分享。). It
  measures 234 dp in the regenerated packet, so it shows whole from 249 dp (393 dp phones) up, and its email
  sentence (143 dp) is whole even at 216 dp. The Fix disappearing icon page shows the same string wrapped.
- Nothing around them moved: `keep_running_title` and `settings_support_keep_running_title` are still both
  解決圖示消失問題, and the OPPO and vivo lines are still identical.

#### Findings (round 2)

No new findings.

#### Verdict (round 2)
**PASS.** Every round-1 fix landed. All 41 strings were re-read as the four surfaces with real values filled
in (PlayTranslate, support@playtranslate.com, 3.3.0), and each was compared with its zh-rCN key. No Mainland
word survives: 界面 became 任何畫面, 优先级 became 優先次序, 重启 became 重新啟動, 通过 became 透過, and 后台
became 背景 throughout. 推薦 for "recommended" follows the file's own 推薦 (`lang_section_suggested`,
`yomitan_category_recommended`). The glyphs are 啟 and 什麼, as in AOSP zh-HK; quotes are 「」; and 無障礙設定,
電池用量 and 「無限制」 match AOSP zh-HK. Widths: the Keep-running subtitle is 160 dp, the toolbar title takes
176 of ~272 dp, and the toast is 2 lines at both 296 and 320 dp, with the address whole on line 2.
Unverified, but not open: Xiaomi's 省電策略 and 最近任務, the OPPO switches, and vivo's 背景高耗電 still have no
Traditional Chinese OEM source. Four searches this pass (two for vivo Taiwan/Hong Kong, one for ColorOS in
Traditional Chinese, one for MIUI in Traditional Chinese) returned only English guides and the search engine's
own renderings, so nothing changes.

## Follow-up review 2026-10-07, round 1 (15 keys after the Fix disappearing icon rewrite)

Mechanical layer: `python3 TOOLS/mech_check.py F2/keys2.txt zh-rHK` reports
`checked 1 locales x 15 keys; problems: 0` (all 15 present; every `<xliff:g>` span, including
`app_name2` in the three two-span lines, byte-identical to EN; `\n` count 2 in `a11y_stuck_message`
as in EN; no unescaped `'`/`"`, stray tags, double spaces or edge spaces), and `python3
scripts/l10n_diff.py --locale app/src/main/res/values-zh-rHK/strings.xml` reports
`missing=0 orphan=0 modified=0` (in sync). Also checked: the file parses, no duplicate `name=`; the
four keys removed from English (`restricted_settings_title` / `_message`,
`keep_running_huawei_close_after_lock_title` / `_line`) are gone; every Han character in the 15 values
is in Big5 (no Simplified forms) and none of the converter glyphs 啓 説 閲 裏 着 appears; no 您; quotes
「」 only, no “ ”; Pangu spacing checked programmatically (as zh-rCN: one space at every Han/Latin,
Han/⋮ and Han/span boundary, none beside full-width punctuation or 「」, none between Han runs).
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
  AOSP 允許應用程式一律在背景中執行嗎？ dialog) and, when none opens, shows the `LENGTH_LONG` toast and opens
  App info (應用程式資料).
- Titles and lines are the `settings_row_link` title and subtitle inside a card and wrap; the toast is the
  system text toast (2 lines, 14 sp).

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| a11y_restricted_settings_addendum; requires_android_11_message (outside F) | 💬 | `a11y_restricted_settings_addendum`: 在 Android 13 及更高版本中，如果開關顯示為灰色，請先點按一次，然後開啟 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> 的「應用程式資料」頁面，點按 ⋮ 選單並選擇「允許受限設定」。<br>`requires_android_11_message`: 此功能需要 Android 11 或更高版本。 | `a11y_restricted_settings_addendum`: 在 Android 13 或以上版本中，如果開關顯示為灰色，請先點按一次，然後開啟 <xliff:g id="app_name" example="PlayTranslate">PlayTranslate</xliff:g> 的「應用程式資料」頁面，點按 ⋮ 選單並選擇「允許受限設定」。<br>`requires_android_11_message`: 此功能需要 Android 11 或以上版本。 | The one Mainland phrasing in the 15 keys: 及更高版本 is zh-rCN's wording converted. Hong Kong writes "X and later" as X 或以上版本, and AOSP zh-HK's own idiom for "or more" is 或以上 (快速按開關按鈕 5 次或以上); 更高版本 occurs nowhere in AOSP zh-HK Settings. Understandable as it stands, hence 💬. The sibling outside the delta carries the same conversion (或更高版本, passed in the full review); change both or neither, so the file says it one way. |

### Clean areas — checked, no findings

**Each key against its zh-rCN key.** Structure, clause order and span order follow zh-rCN in all 15, and the
Hong Kong pass reached everything else: 設定, 搜尋, 選單, 開啟, 裝置, 應用程式 (no bare 應用), 背景 (no 後台),
圖示, 任何畫面 for 任意界面, 電池用量 for 电池使用, 加入 for Samsung's add, 你亦需 in the Xiaomi paragraph, and
自動啟動 for 自启动 in every place (自啟動 appears nowhere in the file). The OEM words that differ from zh-rCN differ
on purpose: Huawei HK's 二次啟動 for 关联启动 and OPPO's 背景活動 for 完全后台行为, as round 1 of the first pass
decided. A scripted hunt over the 15 values for the converted forms of the parameters file's Mainland list
(設置, 屏幕, 打開, 設備, 菜單, 界面, 圖標, 搜索, 後台, 響應, 重置 and the rest, plus 自啟動, 關聯啟動, 任意) found
none; the only hit for the extra phrase 更高版本 is the row above. Glyphs: 啟 and 為 throughout, none of 啓 説 閲
裏 着 爲.

**Surfaces read as sets.** The addendum closes each of the five messages naturally: after 前往：設定 → 無障礙設定 →
已下載的應用程式 → PlayTranslate → 啟用。 in the two system dialogs 開關 is that step's switch; after the three
`a11y_required_*` messages and the accessibility card's line it has no earlier antecedent, exactly as English's
"the switch" has none. Every card reads as title + line (允許 PlayTranslate 一律在背景中執行 / 如果手機關閉了…，此設定可讓它
自行重新啟動; 新增快速設定圖塊 / 可在任何畫面重新開啟…; the ROM cards' lines open with the search word or path and
close with the 否則 hedge where English has one). The stuck alert reads 無障礙服務需要重新啟動 → the two paragraphs →
the Xiaomi paragraph, whose 允許…自動啟動 and 將其電池用量設為「無限制」 are the two Xiaomi card titles' own words.
The toast then App info: 此手機上無法開啟該頁面, then 應用程式資料 opens, and 該選項 points back to the card title.

**Measured.** The toast wraps to 2 lines at 296 dp (此手機上無法開啟該頁面。請改為在手機的設定 | 中搜尋該選項。)
and at 320 dp (…的設定中 | 搜尋該選項。).

**Labels.** AOSP zh-HK, read in the cached android16-qpr2 Settings strings: 應用程式資料 (`application_info_label`),
允許受限設定 (`app_restricted_settings_lockscreen_title`, the same words as the deleted reviewed string),
允許應用程式一律在背景中執行嗎？ (`high_power_prompt_title`, which the battery title repeats as 一律在背景中執行),
無限制, and 電池用量 from 應用程式電池用量. Huawei, verified by the first pass on Huawei Hong Kong's own page:
應用程式啟動管理, the 自動管理 開關, 允許自動啟動, 允許二次啟動, 允許背景活動. Samsung, Samsung Hong Kong's official
page: 「電量」, 「背景使用量限制」, 「永不自動休眠的應用程式」 and the 加入 verb. Xiaomi: 自動啟動 sits inside the
HyperOS Hong Kong label 後台自動啟動 (secondary), so a Settings search for it matches; 省電策略, 「電池」, 「電量」 and
最近任務 have no Traditional Chinese source. OPPO 自動啟動 / 背景活動 and vivo 自動啟動 / 「電池」 / 背景高耗電 stay
unverified, as the first pass recorded; each line matches its unchanged title.

**Search words.** One per ROM: 「自動啟動」 for Xiaomi, OPPO and vivo, and Huawei's 「應用程式啟動管理」. The title
允許「自動啟動」 (outside F) quotes the same word the line quotes as the search word, so the card reads as one; the
bare 自動啟動 in the lines and the stuck alert is the verb, which English leaves unquoted too. No change.

**CHANGED keys moved only where English moved** (compared with HEAD and the pre-rewrite values):
`a11y_stuck_message` is the reviewed string minus 這通常發生在系統為省電而強制停止應用程式後。, byte for byte;
`a11y_stuck_message_xiaomi` changes only 為…開啟「自動啟動」 → 允許…自動啟動, 省電策略 → 其電池用量 and 會 → 可能會;
`keep_running_xiaomi_lock_line` keeps its first sentence; `keep_running_xiaomi_battery_title` swaps only the entry
name; the tile line drops 只需滑動並點按一次 as English dropped the swipe. The rewritten lines carry every clause
of the new English, the hedges as 可能 and the battery line's verified effect without one.

**Two-span lines.** Xiaomi, OPPO and vivo read naturally with PlayTranslate in both places; 它 then refers back
to the second mention unambiguously.

**Other.** 系統設定 for "app settings" mirrors 應用程式的系統設定 in the stuck alert the same Xiaomi user reads.
`kill_notice_body_other` (outside F) already says 為了省電而這樣做, which the zh-rCN report's optional 💬 would match.
你 only, 點按 as the file decided, 「」 only, full-width （）、。， and Pangu spacing identical to zh-rCN.

### Verdict (round 1)

0 ❌, 0 ⚠️, 1 💬 (one fix, two keys, one of them outside F). To apply: 或以上版本 in
`a11y_restricted_settings_addendum` and `requires_android_11_message`, both or neither. Otherwise **PASS**.
Labels left unverified, as recorded: Xiaomi's names other than 自動啟動, and the OPPO and vivo words.

### Follow-up round 2 (2026-10-07), final review after applying round 1

Mechanical layer re-run: `python3 TOOLS/mech_check.py F2/keys2.txt zh-rHK` reports
`checked 1 locales x 15 keys; problems: 0`; the same check on `requires_android_11_message` (the round-1
fix outside the 15), on `F2/keys-extra-f2.txt` and on the five ROM card titles reports 0; and
`python3 scripts/l10n_diff.py --locale app/src/main/res/values-zh-rHK/strings.xml` reports
`missing=0 orphan=0 modified=0` (in sync). Also re-checked: the file parses, no duplicate `name=`; the
four keys removed from English are gone; every Han character in the 15 values and in
`requires_android_11_message` is in Big5, and none of 啓 説 閲 裏 着 爲 appears; no 您 in the file; quotes
「」 only (56 pairs, no “ ”); Pangu spacing checked programmatically (as zh-rCN: one space at every
Han/Latin, Han/⋮ and Han/span boundary, none beside full-width punctuation or 「」, none between Han runs,
no half-width punctuation).
**No 🛑 build-breaking issues.**

**Round-1 fixes:**
- `a11y_restricted_settings_addendum` with `requires_android_11_message` (💬, one fix, two keys, the second outside
  the 15): both applied, byte-identical (在 Android 13 或以上版本中 / 此功能需要 Android 11 或以上版本。). 更高版本 and
  及更高 now appear nowhere in the file, so it says "or later" one way. The addendum is the same length (或以上 replaces
  及更高), so it still closes all five messages and the card line as one sentence, and the title 需要 Android 11 over
  此功能需要 Android 11 或以上版本。 reads correctly.

#### Findings (round 2)

No new findings.

#### Verdict (round 2)
**PASS.** The round-1 fix landed in both keys and nothing else moved: the regenerated packet matches the file in
all 53 rows (the 15 keys and the 38 strings around them), and the only key the working-tree diff touches outside
the two passes' sets is `requires_android_11_message`, the fix itself. The 15 keys were re-read as the user meets
them and against zh-rCN key by key. A scripted hunt for converted forms from the parameters block's Mainland list
(設置, 屏幕, 打開, 設備, 菜單, 界面, 圖標, 搜索, 後台, 重啟, 任意, 自啟動, 關聯啟動, 更高 and the rest) finds none. The OEM
words differ from zh-rCN only where Hong Kong sources or the first pass's decisions call for it (二次啟動, 背景活動,
自動啟動, Samsung's 電量 and 加入), and quotes are 「」. AOSP labels re-read in the cached android16-qpr2 zh-HK
Settings strings: 應用程式資料, 允許受限設定, 允許應用程式一律在背景中執行嗎？, 無限制, 應用程式電池用量. The cards, the
stuck alert's Xiaomi paragraph and the toast (28 characters, 2 lines at 296 and 320 dp) read as round 1 recorded.
One new data point, not a finding: vivo Hong Kong's own support site (vivo.com/hk/zh/support, the 耗電 FAQ list,
read today) titles a question 可限制應用程式於背景使用時消耗電量嗎？. vivo HK therefore says 背景 for "background", as the
vivo card's 背景高耗電 does, rather than the converted China-ROM 後台. The answer did not load, so the switch label
itself stays unverified. Labels left unverified, as recorded: Xiaomi's names other than 自動啟動, the OPPO words,
and vivo's 自動啟動 and 背景高耗電.

## Delta review 2026-10-14 (Bilibili Index-Translate: 3 keys)

Mechanical layer: `python3 scripts/l10n_diff.py --locale app/src/main/res/values-zh-rHK/strings.xml` reports `values-zh-rHK missing=0 orphan=0 modified=0`, "in sync". The three new names are each present once, in zh-rCN's key order, and are the file's only change (`git diff`). The delta has no `<xliff:g>`, placeholders or markup, no unescaped `'`/`"`, and no dashes. A script checked it for Big5-only Han, 「」 only, Pangu spacing, NFC, and no odd or double spaces. **No 🛑 build-breaking issues.**

No findings.

Clean areas: Render code read first. The note is `tvProviderNote` (13 sp, no line cap), shown where the key section would be. The picker and the remove alert switch to `_keyless` when `account.requiresKey` is false (Lingva, Index-Translate). **Derivation from zh-rCN.** The three values keep zh-rCN's structure, with the table's swaps applied: 密钥→金鑰, 截取→擷取, 发送→傳送, 获取→取得, 列表→清單, 通过→透過, 自定义→自訂, “ ”→「」. No Mainland term survives. The departures beyond the table are all natural Hong Kong usage. 營運 is the HK/TW order of zh-rCN's 运营. 未有公布 is the common HK written form. 上限 matches this file's `translation_error_daily_quota` 每日上限, and zh-rCN's review proposes the same. 傳送至 sits where the file otherwise maps 发送给 to 傳送給 (`crash_dialog_message`), but it is as natural for a service as `email_no_app_fallback`'s 傳送至. 請稍後再試 replaces the derived 重試, and it is Android's own Hong Kong wording: android-36 `values-zh-rHK` has 稍後再試 four times (`httpErrorIO`, `httpErrorTooManyRequests`, `face_error_lockout`, `restr_pin_try_later`) and 稍後重試 never. **`llm_backend_index_translate_note`** has all four English facts. 未有公布使用上限 keeps "publishes no usage limits" and does not say there are none. API 金鑰 is `llm_backend_api_key_label`, 「擷取到的文字」 is `tr_service_order_footer`'s own phrase, and 無需 is the form of `service_no_account_required` (無需帳戶). **`llm_model_picker_fetch_failed_keyless`** matches its sibling except for the middle clause, and 「自訂…」 is `llm_backend_model_custom_entry` in the same corner quotes. **`tr_service_remove_message_keyless`** is its sibling without the key clause. Read with the title 「移除 Bilibili Index-Translate？」 and the 移除 button, the alert uses one verb, and remove (移除) stays distinct from delete (刪除).

Outside this delta, for the record: `anki_models_unavailable` still says 請稍後重試, the Mainland-derived form. With AOSP's 稍後再試 above, it is now the file's odd one out. This is reported, not reviewed here.

### Disposition (2026-10-14)

No findings in the delta; nothing to apply. The out-of-delta note (`anki_models_unavailable` still says 請稍後重試 where Android's Hong Kong wording is 請稍後再試) is reported to the developer.

## Delta review 2026-10-27 (PlayTranslate Cloud: 24 keys; plus the owed review of 15 keys localized outside the sync)

Mechanical layer: `python3 SP/mechcheck.py <the 39 keys>` reports `39 keys x 13 locales: 0 problems` (no line for zh-rHK: every key present, `<xliff:g>` spans byte-identical to EN, placeholders and markup counts match, no raw `'`/`"`, no stray or double spaces, XML well-formed); `python3 scripts/l10n_diff.py --locale app/src/main/res/values-zh-rHK/strings.xml` reports `values-zh-rHK missing=0 orphan=0 modified=0`, "in sync". **No 🛑 build-breaking issues.**

**Render code read before reviewing** (the same surfaces as zh-rCN's section of this date). The error pill is 14 sp, two lines, ellipsized, and for a PlayTranslate Cloud error its gear opens the cloud page. On the cloud page, the two switch rows wrap (`settings_row_switch.xml`, no `maxLines`); the key label sits over a `singleLine` field whose hint is the key hint; the status card is `pt_cloud_status_title` with the value at its end, 未檢查 until the check that every resume and Save starts (檢查中). The hub summary is `singleLine` + ellipsized, about 216 dp on a 360 dp phone. The Capture & overlay cloud row shows its subtitle in every switch state. The Translation services status line wraps. The quick-menu keys are contentDescription only. The toast is `LENGTH_LONG`, then App info opens. Group headers get `uppercase(Locale.ROOT)`, a no-op on Han. The thinking segments are `buildPillToggle` (13 sp shrinking to 10 sp). The crop page title and the crop button's label are one string. The load-more row is 13 sp with `maxLines = 1`.

### Findings

No findings in the 39 keys: 0 ❌, 0 ⚠️, 0 💬.

### Clean areas (checked, no findings)

**Derivation from zh-rCN, key by key.** All 39 values keep zh-rCN's structure, clause order and span position (`%1$s：…`, `…（%1$s）`, `…（%1$d）`), and the key order of the two files is identical (1,087 names, same sequence). Every swap from the parameters block that the delta touches is in: 服务器→伺服器, 设备→裝置, 识别→辨識, 屏幕→螢幕, 运行→執行, 密钥→金鑰, 粘贴→貼上, 连接→連線, 响应→回應, 打开→開啟, 设置→設定, 搜索→搜尋, 拖动→拖曳, 加载→載入. 内置 stays 內置, as the block says, not Taiwan's 內建. Three hand edits go beyond the table, and each is Hong Kong usage. 性能→效能: AOSP zh-HK has 效能 4 times to 性能 once, including 為達致更佳效能，一次只能開啟其中一個遊戲, and the file says 請留意效能 in `tr_service_offline_footer`. 计费→收費: this matches 按用量收費, and the file has no 計費. 且→而且 is natural either way. Appendix below.

**Error pill and status row.** 未執行 is both the pill's word (`translation_error_not_running`) and the status row's (`pt_cloud_status_not_running`), and it pairs with 執行中. Android zh-HK's own "running" is 執行中 (「%1$s」執行中, 駕駛應用程式執行中). 無法連線 = `translation_error_unreachable` and 回應異常 = `translation_error_bad_response`, byte for byte. AOSP zh-HK has 無法連線 3 times to 無法連接 once. The set 執行中 / 啟動中 / 未執行 / 無法連線 / 回應異常（500） / 檢查中 / 未檢查 holds short, parallel state words for one slot. Out of context, 未執行 could read as "not executed". Here it fills the slot where 執行中 shows, or follows a service name in the pill, so it reads as "not running". 服務 needs no 狀態 after it, since the value beside it completes the row.

**Cloud page.** 辨識螢幕文字 / 翻譯文字 read as a pair. 辨識 is the file's OCR verb (14 uses) and AOSP zh-HK's verb for "recognise" (無法辨識指紋). 客戶端金鑰 and 貼上你收到的金鑰 match `llm_backend_api_key_label` (API 金鑰), `tr_service_key_tail_fmt` (金鑰 ••••) and `hint_deepl_key` (在此貼上你的…). 客戶端 is the Hong Kong form; Taiwan says 用戶端 (from memory; neither appears in the framework strings). The two subtitles keep every English fact, as in zh-rCN.

**Settings hub.** Measured at 13 sp (PingFang HK): 伺服器級 OCR 和翻譯 is 128 dp, 僅伺服器級 OCR 98 dp, 僅翻譯 39 dp. All are whole in the ~216 dp summary, and still at 180 dp. 關 is the file's Off (`capture_lifecycle_state_off`, 關 · 擷取到的句子記錄).

**Other surfaces.** In the OCR section, 伺服器級 OCR，裝置零負載 follows the comma-note shape of the engine notes under it (最適合遊戲，詞語查詢最精準), under the header 文字辨識（OCR）. 內置頂尖付費翻譯模型 stands where the store rows say 需要帳戶. The quick menu reads PlayTranslate Cloud：可用 / ：不可用 (= `backend_status_unavailable_default`). The toast 無法開啟該頁面。請改為在手機的設定中搜尋該選項。 drops 此手機上 as English dropped "on this phone", keeps the reviewed second sentence, and measures 24 characters, 336 dp at 14 sp: 2 lines at 296 dp (…搜尋該 | 選項。) and at 320 dp.

**Part B.** 變位 / 變格 / 詞形 sit beside 釋義 and 漢字 as one-noun headers. 裁剪截圖 serves as both the title and the button label; 截圖 is the file's screenshot word, and 裁剪 is the Hong Kong form (Taiwan 裁切, from memory; the framework strings have no crop label) and the file's audio-trim word (儲存時裁剪). 拖曳邊緣以裁剪截圖 opens like `region_overlay_drag_instruction` (拖曳邊緣，將螢幕擷取範圍限制在此區域). Only the connector differs: 以 suits a short purpose, and the region pill's comma carries a long 將 clause. The two pills never share a screen. 思考模式 / 思考強度 share 思考, and the subtitles keep 推理, token in Latin (as in 個 token) and 按輸出 token 收費. The segments are 關 / 最低 / 低 / 中 / 高, nowhere near the width limit. 載入更多（2） sits beside 其他相符 and 正在查詢….

**Collisions on shared screens: none.** The cloud page holds the toolbar brand, 辨識螢幕文字 / 翻譯文字, 客戶端金鑰, 儲存 and 服務, with no swap landing on a neighbour's word. On the hub, the pitch sits under the Configure header 設定, a recorded decision, and repeats no word of it. In the OCR section, the 預設 badge and the cloud row share no word. The LLM page's 思考 rows sit under the 取得 %1$s API 金鑰 link (`llm_backend_get_key_title_fmt`) without overlap.

### HK-vs-Mainland term audit (the 39 keys)

| keys | zh-rCN | zh-rHK | how it was derived |
|---|---|---|---|
| translation_error_not_running, pt_cloud_status_running, pt_cloud_status_not_running | 未运行 / 运行中 | 未執行 / 執行中 | 运行→執行; Android zh-HK says 執行中 |
| settings_pt_cloud_summary_pitch, settings_pt_cloud_summary_ocr_only, pt_cloud_ocr_row_subtitle, pt_cloud_ocr_toggle_subtitle | 服务器级 / 服务器 GPU / 设备 / 运行 / 性能 | 伺服器級 / 伺服器 GPU / 裝置 / 執行 / 效能 | table swaps, plus 效能 (AOSP zh-HK, the file) |
| pt_cloud_ocr_toggle_title | 识别屏幕文字 | 辨識螢幕文字 | 识别→辨識, 屏幕→螢幕 |
| pt_cloud_translate_toggle_subtitle, pt_cloud_translate_row_subtitle_no_key | 内置 … 付费 | 內置 … 付費 | 內置 kept (not 內建) |
| pt_cloud_key_label, pt_cloud_key_hint | 客户端密钥 / 粘贴 | 客戶端金鑰 / 貼上 | 密钥→金鑰, 粘贴→貼上 |
| pt_cloud_status_unreachable, pt_cloud_status_other | 无法连接 / 响应异常 | 無法連線 / 回應異常 | 连接→連線, 响应→回應; = the pill family |
| pt_cloud_status_starting | 启动中 | 啟動中 | 啟, not 啓 |
| keep_running_screen_unavailable | 打开 / 设置 / 搜索 | 開啟 / 設定 / 搜尋 | three table swaps |
| anki_screenshot_crop_instruction | 拖动 | 拖曳 | 拖动→拖曳 |
| llm_backend_thinking_subtitle, llm_backend_reasoning_subtitle | 且 … 计费 | 而且 … 收費 | 收費 as in 按用量收費 |
| load_more_count | 加载更多 | 載入更多 | 加载→載入 |
| settings_pt_cloud_summary_off, settings_pt_cloud_summary_translation_only, pt_cloud_translate_toggle_title, pt_cloud_status_title, pt_cloud_status_checking, pt_cloud_status_unchecked, floating_menu_pt_cloud_available, floating_menu_pt_cloud_unavailable, anki_screenshot_crop, word_detail_group_*, llm_backend_thinking_title, llm_backend_reasoning_title, the five level segments | 关 / 仅翻译 / 翻译文字 / 服务 / 检查中 / 未检查 / 可用 / 不可用 / 裁剪截图 / 变位 / 变格 / 词形 / 思考模式 / 思考强度 / 关 最低 低 中 高 | the same, script only | each is already Hong Kong usage (see the notes below) |

Script, glyphs and spacing, checked by script over the 39 values: every Han character is in Big5. None of 啓 説 閲 裏 着 爲 appears (啟動中, 請改為). There are no quotes in the delta, so the 「」 rule does not arise. No 您; 你 appears in the key hint. Pangu spacing is identical to zh-rCN: one space at each Han/Latin seam (伺服器級 OCR 和翻譯, 伺服器 GPU 上, 輸出 token 收費), and none beside full-width punctuation or at the span seams. All values are NFC.

Data points, recorded here and not raised:
- **不可用 in the quick-menu label.** Android zh-HK pairs 可用 with 無法使用 (`media_route_status_available` / `_not_available`) and has no 不可用. This file says 不可用 in nine other strings, including `backend_status_unavailable_default` and the contributor's own rewrite of `tr_service_order_footer` (某項服務不可用時). The delta follows the file, and the word is ordinary Hong Kong written usage.
- **檢查中 / 啟動中.** Android zh-HK writes in-flight states as 正在檢查 / 正在啟動 (5 each; the 中 forms do not occur), while its states take 中 (使用中, 執行中). In a value slot that cycles 檢查中 → 執行中, the parallel 中 form reads naturally in Hong Kong and matches zh-rCN's set.
- **金鑰.** Android zh-HK's only two "key" strings say 密鑰 (點對點加密聯絡人密鑰); zh-TW says 金鑰. The file's 金鑰 (18 uses, now including the two new keys) is the full review's recorded swap (密鑰→金鑰), so the delta is right to follow it. This is noted only in case that decision is ever revisited file-wide.
- **辨識.** Android zh-HK uses 辨識 for the verb "recognise" (無法辨識指紋) and 識別 in noun compounds (生物識別). 辨識螢幕文字 is the verb, which fits the table's 识别→辨識.

### Disposition (2026-10-27)

No findings; nothing to apply.

### Round 2 (2026-10-27), final review after applying round 1

Mechanical layer: `python3 SP/mechcheck.py <the 39 keys>` reports `39 keys x 13 locales: 0 problems` (no line for zh-rHK); `python3 scripts/l10n_diff.py --locale app/src/main/res/values-zh-rHK/strings.xml` reports `values-zh-rHK missing=0 orphan=0 modified=0`, "in sync". **No 🛑 build-breaking issues.**

Round-1 changes checked: none to check. Round 1 had no findings and its Disposition applied nothing, and the file is the one round 1 read: its SHA-1 (`ac4a71ff…`) matches `SP/locale-hashes-after-fixes.txt`, it was last written at 11:33, before round 1's zh scratch work (12:03 to 12:09), no `SP/fixes-*.tsv` row names zh-rHK, every value the round-1 section and its term audit quote is the file's value, and `git diff` still shows exactly the 24 Part A keys (23 added, `keep_running_screen_unavailable` reworded).

#### Findings (round 2)

No findings.

#### Verdict (round 2)

**PASS**; nothing is open in the strings. Each of the 39 values was re-derived from zh-rCN's value of the same key. Every table swap these words need is in (伺服器, 裝置, 辨識, 螢幕, 執行, 金鑰, 貼上, 連線, 回應, 開啟, 設定, 搜尋, 拖曳, 載入; 內置 kept), the hand edits 效能, 收費 and 而且 are Hong Kong usage, and the script-only spans (頂尖, 零負載, 多款, 選用, 推理, 作答, 程度, 變位, 變格, 詞形, 裁剪, 該頁面, 該選項, 檢查中, 不可用, 最低 and the rest) hold no Mainland word. The framework's zh-HK strings on disk confirm the Android-facing words: 貼上 (`paste`), 搜尋 (`search_go`), 正在載入 (`loading`), 關 (`capital_off`, exactly the file's Off) and 執行中 for a running app (「%1$s」執行中). Glyphs are Android's (啟動中, 請改為; none of 啓 説 閲 裏 着 爲), every Han character is in Big5, there is no 您, no quote arises, spacing matches zh-rCN, and widths match it (PingFang HK: toast 336 dp, 2 lines at 296 and 256 dp). No swap collides on a shared screen: the cloud page's 執行 (OCR subtitle) and 執行中 (status) agree, and the LLM page's 關 segment and 關閉 close button are different controls. A data point, not raised: zh-HK also uses 運行 for software (停止運行 where zh-TW says 停止執行), so 未執行 is the table's pick between two Hong Kong forms, kept because it pairs with 執行中; round 1's other data points (不可用, 檢查中 / 啟動中, 金鑰) stand. Outside the strings (read in code), the English cooldown description from `PtCloudErrors`, app-wide and already recorded in other locales and reported, can show "Not running · 重試於 15:42" under 未執行.

## Delta review 2026-11-16 (Ask and word explain, voice service, imported recordings, PlayTranslate Cloud account, Anki notes, Japanese part-of-speech labels: 206 new keys and 7 changed)

Mechanical layer: `mech_check.py --locale zh-rHK --aapt2` -> 213 keys checked, 0 errors, 1 warning (`pt_cloud_email_hint` identical to English, judged below), aapt2 ok; `l10n_diff.py` against `l10n-sync` -> missing=0 orphan=0 modified=7 (the 7 MODIFIED keys, each already carrying the new English meaning, read below). (review in progress)

**No 🛑 issues.** The warning is right as it stands: the comment says to keep example.com, and zh-rCN keeps it too.

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| pt_cloud_display_name_alpha | ⚠️ | <xliff:g id="service" example="PlayTranslate Cloud">PlayTranslate Cloud</xliff:g>（Alpha 版） | <xliff:g id="service" example="PlayTranslate Cloud">PlayTranslate Cloud</xliff:g> Alpha 版 | This is the PlayTranslate Cloud page's toolbar title (`activity_pt_cloud_settings.xml:31`). It is a Material3 Toolbar: TitleLarge 22 sp regular, one line, ellipsized. AppCompat 1.7.1 and Material 1.14.0 on disk give the nav button a 56 dp minWidth, a 4 dp titleMargin on each side, contentInsetStartWithNavigation 0, and no end inset or menu. That leaves W − 64 dp: 296 at 360, 320 at 384, 329 at 393. Current: 323.6 dp (Noto Sans CJK and Roboto at 22 sp), so it clips at 360 and 384 to "PlayTranslate Cloud（Alpha…". English: 272.8. Suggested: 285.1, which fits at 360. （Alpha） without 版, at 296.2, misses by a hair. "X Alpha 版" is a normal Chinese version label. It is also the value zh-rCN now holds, so the two files keep one structure. |
| dictionary_title_builtin | 💬 | 內置 | 內置詞典 | The title over the app's own definitions, standing among imported dictionaries' own names (`DefRowHtml.kt:421`, an HTML title that wraps, so width is no limit). Bare 內置 is an adjective and reads as a tag next to a name such as 大辭林. The comment ties it to what Settings calls the built-in dictionary, which this file calls 內置詞典 (`yomitan_single_dict_subtitle`, and 內置詞典排在最後 in this delta's `anki_content_glossary_primary_desc`). zh-rCN made the same change (内置词典). |
| word_explain_title | 💬 | 在本句中 | 句中用法 | On the word page this is a group header beside 釋義 / 變位 / 變格 / 詞形 / 漢字 (`word_detail_group_*`), all nouns. A bare prepositional phrase reads as unfinished there. It also sits right above the row 解釋這個詞語在本句中的用法, so 在本句中 shows twice. 句中用法 is a noun of the same four characters. It also works as the small title over a word row's answer and as the question's title (`WordRowList.kt:379`, `AskQuestion.Word`). zh-rCN made the same change. |
| pt_cloud_sign_out_message | 💬 | 此裝置將清除其金鑰。你的帳戶會保持不變，之後可以用你的電郵地址重新登入。 | 此裝置上的金鑰將被清除。你的帳戶會保持不變，之後可以用你的電郵地址重新登入。 | A device as the agent that clears "its" key mirrors the English "This device forgets its key". Naming what happens to the key on this device reads as written Chinese and keeps the point that only this device is affected. zh-rCN made the same change. |
| voice_service_remove_confirm_message | 💬 | 其 API 金鑰將被刪除，所有使用其語音的語言都會改回使用裝置語音。 | 該服務的 API 金鑰將被刪除，所有使用其語音的語言都會改回使用裝置語音。 | A sentence-initial 其 calques "Its" and is followed by a second 其 in the same sentence. Naming the service matches `tr_service_remove_message` (該服務) and reads cleanly under the title 移除語音服務？. zh-rCN made the same change. |
| voice_service_model_none | 💬 | 選擇 | 請選擇 | This is the Model row's value slot (`OnlineTtsServiceActivity.kt:219`), where the Service row shows 兼容 OpenAI. Bare 選擇 reads as a button label. 請選擇 is the usual placeholder for an unset choice and keeps the English's call to action. The file's other unset value, 未選擇 (`anki_deck_not_selected_subtitle`), would also do. zh-rCN made the same change (请选择). |

These six are also the six fixes zh-rCN took in its own round 1. Since this review began, they were applied to `values-zh-rCN` but not to this file. Each was judged here on Hong Kong grounds (the widths are measured above). Applying them keeps zh-rHK what its parameters block says it is: zh-rCN's structure with the Hong Kong swaps. Nothing else in zh-rCN's delta has changed since the translator's fragment.

### Clean areas (checked, no findings)

**Method.** The 213 keys were read by screen against English, the full comments in `delta_en.xml`, their call sites, the neighbours already in this file, and zh-rCN's value of the same key. Against the translator's source (`frag/zh-rCN.xml`), 104 values differ only by glyph conversion. That is the untouched half, and each of those was read for Mainland survivals; it has none (see the appendix). The other 109 carry swaps or hand edits, and each was read against English.

**Ask section and the word page's group.** 提問 is the header (one ellipsized line, 2 characters). The hint 輸入你自己的問題… measures 144.0 dp at 16 sp against English's 172.1, so the EditText between the 36 dp buttons has more room than English. 切換提問可見性 follows `cd_toggle_translation_visibility` (切換譯文可見性). 正在詢問 Gemini… and 由 Gemini 回答 mirror `translation_source_label` (由 X 翻譯). The cut-off line, the spoiler line (譯文 is the Translation section's own name), the out-of-scope line (PlayTranslate Cloud 只回答…), 無法取得回答。 and 重試 (`update_error_retry`) read naturally. Read as one alert, the no-model alert holds together: the title 提問功能需要 AI 模型; the body naming 「翻譯服務」, 新增線上 AI 服務 and 開啟裝置端模型; and the button 翻譯服務. Both the quoted name and the button byte-match `settings_cell_translation_services`. The preset chip 語法解析 is 56 dp at 14 sp. Apart from the title row above, the word-page row and the screen-reader label read correctly.

**Word list and definitions.** 詞語 · 6 matches `section_words` and the `anki_group_words_count` pattern. 顯示釋義需要 Android System WebView。 keeps the app's name in Latin, as zh-rCN does. The 27 `pos_*` labels are the terms Chinese grammars of Japanese use: 他動詞 / 自動詞, 繫詞 (the right Traditional glyph, not a conversion's 系詞), 未分類, the サ變 / カ變 / ナ變 / ラ變 classes, 一段 / 五段 / 二段 / 四段動詞, い / な / の / たる形容詞, ク活用 / シク活用形容詞, ナリ活用形容動詞, 連體詞 and と副詞. They match the existing 動詞 / 形容詞 / 副詞 / 助動詞. Each is about as short as the English, and none contains a separator: （特殊） and （不規則） are full-width parentheses, not a dot or a slash.

**Anki.** The notes alert reads as one alert: 沒有可存放備註的欄位, then a body quoting 「備註」, then 仍然儲存 (= `llm_prompt_save_anyway`) beside 取消. The quoted word byte-matches `anki_content_notes` and `anki_group_notes`. 備註 (the user's note) stays apart from 筆記 (Anki's note object, `anki_first_field_unmapped`). The new content rows sit correctly beside the existing ones. 釋義（Yomitan 格式） stays distinct from `anki_content_definition` 釋義, and 主詞典（Yomitan 格式） sits beside it. The descriptions open on 醒目標示詞語 as every sibling `_desc` does, take 優先次序 from `yomitan_single_dict_subtitle`, and quote Lapis fields in the `anki_content_pitch_position_desc` shape (Lapis 的「Glossary」). `anki_added_voice_fell_back` has the same frame as the other four "Added to Anki" toasts (已新增到 Anki（…）), and its 語音服務 is `audio_source_voice_service_name`'s word.

**Capture overlay and icon actions.** 釋義 and 無 fit the four-segment control beside 翻譯 and 振假名 / 拼音. 疊加層：%1$s。點按以更改。 uses `settings_overlay_mode_title`'s 疊加層 with no space around a placeholder that fills with Chinese. 啟用點按查詞 sits well among the icon actions, and as the Hotkeys row title it mirrors the English (which is not "Tap to …" either).

**PlayTranslate Cloud.** Each state family was read as a set across the pill, the hub digest and the page:
- Trial ended: 免費試用已結束 / 試用已結束 / 試用已結束 or 試用已於 11月3日結束.
- Membership inactive: 無有效會籍 in all three, with 會籍已於 11月3日到期 when the date is known.
- Terms not accepted: 未接受條款 in all three.
- Closed: 服務已停止營運 / 已停止營運 / PlayTranslate Cloud 已停止營運.

Each state reads as one state, and every one stays distinct from the others and from the last sync's 未執行 / 執行中 / 啟動中 / 無法連線 / 目前離線. On the membership terms: 會籍 (membership), 會員 (member: `pt_cloud_member`, 成為 PlayTranslate Cloud 會員, 已經成為會員？) and 會籍有效至 for "Member until" are Hong Kong usage. They are better than zh-rCN's 开通 / 会员, which a straight swap would have kept. 訂閱 Ko-fi 會籍 matches 訂閱時請使用 in the line under the button. The terms link 《條款與私隱》 fills 我同意%1$s as 我同意《條款與私隱》, with no space, and it is the page title 條款與私隱 in the 《》 Hong Kong uses for a named document. Cross-references hold: 傳送新驗證碼 is echoed in the rate-limit, invalid-code and key-not-stored notices. Sign-in vocabulary is Android zh-HK's and Hong Kong's: 電郵 / 電郵地址, 登入 / 登出, 驗證碼, 今日 / 明日, 連線上網, 聯絡 … 支援團隊, 流動裝置, 伺服器級影像處理 (影像 as in `history_capture_image_toggle_title`), 亦. The plural `pt_cloud_code_sent_to` has `other` only, which is right for zh. Read with real values, it gives 我們已向 you@example.com 傳送驗證碼，10 分鐘內有效。 and 1 分鐘內有效。. The pills are 208.8 to 236.8 dp at 14 sp and wrap to two lines in the two-line pill, as English (261.5) does. 條款與私隱 is 110 dp in its toolbar. The email hint is the English address, as the comment requires.

**Voice service.** The page and its alerts read as sets. The title 語音服務沒有回應 introduces each `voice_service_failure_*` line, and the lines read as one family: 該服務… throughout, 拒絕了 API 金鑰 / 請求, 速率上限 / 配額, 時限內回應, 無法連線至, 發生錯誤（HTTP 503）, 傳回. 傳回 keeps clear of 返回, which is "back" in this file. The quoted names byte-match their rows: 「服務設定」 (`voice_service_settings_row`) and 「模型」 (`voice_service_row_model`) in the type-model and model-not-listed messages, along with 取消 (`btn_cancel`). Save anyway is the file's 仍然儲存. 兼容 OpenAI / 兼容 ElevenLabs is Hong Kong's 兼容 (Taiwan says 相容) and matches the README. 進階 (Advanced), 位址 and 區域網絡 follow `llm_backend_base_url_invalid`. 標頭行 / JSON 主體 replace zh-rCN's Mainland 请求头行 / 正文. 朗讀指令 avoids reading as voice commands. The eight tokens in `voice_service_request_legend`, and those in the two issue lines, are byte-identical. 連接語音服務 is the file's only 連接. That is deliberate and right: it links a service, while every network sense keeps 連線, including this delta's 無法連線至該服務 and 你的網絡連線.

**Imported recordings.** 已匯入的錄音 (匯入 as in 已匯入詞典集合), android.db 檔案, 載入 / 正在載入 / 已載入, 已複製 1.2 GB / 5.8 GB, 讀取此檔案失敗：…, and 移除 for the button with 刪除 for what happens to the file, as the English splits them. The subtitle names no language, no community name and no website. "Source it yourself" is 自行取得, and the fallback is 你的其他 TTS 設定 (TTS as in `tts_no_engine_open_settings`). The digest leads the TTS hub cell at 143.3 dp.

**The 7 MODIFIED keys.** Each carries its new English, and the old meaning is gone. 強大的影像處理 replaces "Read the screen" and matches the headline's 影像處理. 不耗用裝置效能 replaces "all your power goes to the game". 優質翻譯 replaces "Translate the text". "AI" is one word, Latin and Pangu-spaced, across the chip (AI), the header (進階 AI 設定), the two subtitles (線上 AI 翻譯器, 雲端和裝置端 AI 翻譯器), the Ask alert (AI 模型, AI 服務) and the voice subtitle (線上 AI 語音). The debug row keeps 裝置端 LLM, as English does. The two subtitles kept their reviewed Hong Kong sentences and changed only that word.

### Traditional Chinese (Hong Kong) appendix

**HK-vs-Mainland audit.** Each value was compared with the translator's source, zh-rCN's fragment, character by character.
- **Swap-table entries applied wherever their words occur:** 文件→檔案 (18), 密钥→金鑰 (11), 发送→傳送, 设备→裝置, 加载→載入, 保存 / 存储→儲存, 账号→帳戶, 邮箱 / 邮件→電郵 (地址), 单词→詞語, 获取→取得, 添加→新增, 当前→目前, 列表→清單, 在线→線上, 通过→透過, 设置→設定, 返回→傳回 (data a service returns), 字段→欄位, 创建→建立, 高级→進階, 数据库→資料庫, 仅→只, 隐私→私隱, 运营→營運, 图像→影像, 服务器→伺服器, 移动设备→流動裝置, 额度→配額.
- **Hand departures where conversion would have left Mainland usage:** 登录 / 退出登录→登入 / 登出, 开通 (a Mainland app verb)→成為…會員 / 訂閱, 会员 (membership)→會籍, 联系 / 支持团队→聯絡 / 支援團隊, 联网→連線上網, 关联→連結, 请求头 / 正文→標頭 / 主體, 规定时间→時限, 含义→意思, 今天 / 明天→今日 / 明日.
- **The untouched half (104 values):** ordinary Hong Kong text. It includes the 27 POS labels, 提問, 正在詢問, 語法解析, 重新檢查, 查看條款, 驗證碼, 優質翻譯, 朗讀指令, 請求 URL and 兼容. No 質量, 菜單, 屏幕, 默認, 信息, 視頻, 運行, 鏈接, 響應, 重置, 匹配 or 會話 appears anywhere in the 213 values.
- **Glyphs:** 啟 (×3) and 閱 (×3). None of 啓 説 閲 裏 着 爲 appears, and every Han character is in Big5 (only the English's ⚠ is outside it).
- **Typography:** quotes are 「」 throughout and 《》 only around the terms link; no “ ” or straight quotes; no 您.
- **Han/Latin spacing:** identical to zh-rCN's in every key except the six hand edits that changed it (進階 AI 設定 and the like), all correct.
- **Sense-dependent words:** 支援 appears only in 支援團隊 (support), and the donation 支持 is untouched. 連接 appears only for linking a service. 內置 is Hong Kong's form, not Taiwan's 內建.

**Placeholder contact points**, each read with a real value:
- Service names (正在詢問 Gemini…, 由 Gemini 回答, PlayTranslate Cloud 只回答…, PlayTranslate Cloud：無有效會籍) are Latin and Pangu-spaced.
- Dates are formatted by `CooldownTimeLabel` for zh-HK: 試用已於 11月3日結束, and 2025年11月3日 in another year; 會籍已於 11月3日到期; 免費試用至 11月3日 下午3:42; 會籍有效至 12月5日 下午3:42. Each has a space before a digit and none after 日.
- `settings_pt_cloud_summary_trial` keeps a space before a time that starts with 下午 (免費試用至 下午3:42). That follows the file's precedent for a time placeholder (`note_mlkit_service_cooldown`, `degraded_warning_cooldown`: 下午3:42 前), so it is not raised.
- The other placeholders: 我同意《條款與私隱》; HTTP 503 inside （）; 模型 tts-1 無法使用…; 已複製 1.2 GB / 5.8 GB; 只有 2.1 GB，完整檔案應為 5.8 GB; the English database causes after ： and inside （）; 疊加層：振假名。.
- None of these placeholders fills with Chinese text, so none of the no-space rules for Chinese fills applies.

**The translator's term decisions,** judged:
- 會籍 for membership: kept. It is the Hong Kong word, and 會員 is correctly kept for the person.
- 《條款與私隱》 for the link: kept, for the reason above. 條款及私隱 would be the more formal Hong Kong title form, but 與 is not wrong and matches the page title, so it is not raised.
- 標頭行 / 主體: kept.
- 連接 for the service: kept.
- 傳回 over 返回: kept, since 返回 is "back" here.
- 速率上限: kept; it reads better after 達到 than 速率限制 does.
- 不耗用裝置效能: kept.
- The translator's note that the legend's comment lists 4 tokens does not match the comment, which lists none. The 8 tokens in the string are right.

### Source-side notes

- `CooldownTimeLabel.format` builds the hub digest's trial-end date (`settings_pt_cloud_summary_trial`), and every existing cooldown "retry on" date, with a fixed `SimpleDateFormat("MMM d")`. In zh-HK, zh-TW, zh-CN and ja that prints 11月 3, with no 日 and a stray space (checked on a JVM; Android's ICU has the same zh `MMM` = 11月). So the digest reads 免費試用至 11月 3. The account card's dates go through `getBestDateTimePattern` and print 11月3日 correctly. A string cannot fix this; the code would need the same skeleton call (`MMMd`).

### Not verified here

- Nothing was seen on a device.
- The widths are from the Noto Sans CJK and Roboto files Robolectric ships, with the toolbar insets read from the AppCompat and Material resources on disk, not from a running layout.
- Android System WebView's label on a zh-HK device was not checked. It is kept in Latin, as zh-rCN keeps it, and as far as I know Google does not localize that app name.

### Corrections to this section

Two counts in the appendix above are wrong, and the mechanical line's "(review in progress)" marker is stale; the review is complete. 閱 occurs 5 times in the 213 values, not 3. 啟 does occur 3 times. Against the translator's zh-rCN fragment, Han/Latin spacing differs in one key, not six: `settings_header_advanced_llm` (進階 AI 設定 against 高级配置's word order), and it is correct. Neither error changes a finding.

Totals: 0 🛑, 0 ❌, 1 ⚠️, 5 💬.

### Disposition (2026-11-16)

All 6 findings in the table applied byte-exact (1 ⚠️: `pt_cloud_display_name_alpha`; 5 💬: `dictionary_title_builtin`, `word_explain_title`, `pt_cloud_sign_out_message`, `voice_service_remove_confirm_message`, `voice_service_model_none`). These six are also the six fixes zh-rCN took in its round 1, judged here on Hong Kong grounds, so the carry-over from zh-rCN is complete. The CooldownTimeLabel.format date order is a code finding reported to the developer. After applying: `zh-rHK: 213 keys checked, 0 errors, 1 warnings, aapt2 ok`; only delta keys changed (scope check).

### Round 2 (2026-11-16), final review after applying round 1

Mechanical layer: `mech_check.py --locale zh-rHK --aapt2` -> `zh-rHK: 213 keys checked, 0 errors, 1 warnings, aapt2 ok` (the warning is `pt_cloud_email_hint` identical to English, settled in round 1); `l10n_diff.py` against `git show l10n-sync:…` -> `values-zh-rHK   missing=0  orphan=0  modified=7` (the 7 changed keys, each holding its new English meaning); README `readme_l10n_check.py zh-rHK` -> `[PASS] zh-rHK -> readme/README.zh-HK.md`. (review in progress)

Round-1 changes checked (each value compared byte for byte with the table's `suggested` by script, then read on its screen):
- `pt_cloud_display_name_alpha`: landed. The toolbar title measures 285.1 dp at 22 sp (Noto Sans CJK and Roboto), inside the 296 dp a 360 dp phone leaves. The other three places that show it (the Capture & overlay card row, the Translation services cloud row, the hub cell) only got shorter, since the parentheses are gone. It is byte-identical to zh-rCN's value.
- `dictionary_title_builtin`: landed. 內置詞典 matches `yomitan_single_dict_subtitle` and the 內置詞典排在最後 in `anki_content_glossary_primary_desc`. `settings_ocr_note_builtin` stays a bare 內置: it is a badge, a different place.
- `word_explain_title`: landed. 句中用法 sits as a noun header beside 釋義 / 變位 / 變格 / 詞形 / 漢字. It is also the question's title (`WordRowList.kt:379`, `WordDetailBinder.kt:1322`), where a noun title works. `cd_word_explain` (解釋在本句中的用法) and `word_explain_ask` (解釋這個詞語在本句中的用法) quote no part of the old title, so nothing still refers to 在本句中 as a name.
- `pt_cloud_sign_out_message`: landed. It reads under 要登出 PlayTranslate Cloud 嗎？, and 金鑰 / 帳戶 / 電郵地址 / 登入 match the rest of the page.
- `voice_service_remove_confirm_message`: landed. 該服務 matches `tr_service_remove_message` and the voice failure family. One 其 is left (使用其語音), which is natural there.
- `voice_service_model_none`: landed. 請選擇 in the value slot fits with the issue line `voice_service_issue_no_model` 請選擇模型。 and keeps clear of 未選擇 (`anki_deck_not_selected_subtitle`, the Anki deck row).

#### Findings (round 2)

| name | severity | current | suggested | note |
|---|---|---|---|---|
| ask_preset_grammar_breakdown | 💬 | 語法解析 | 文法解析 | Optional, a Hong Kong word choice. 語法 is the Mainland word that came with the script conversion. In Hong Kong it is the linguists' and Chinese-curriculum term. Everyday Hong Kong usage, and the HK and Taiwan software UIs this file follows, say 文法 for "grammar" (英文文法, a spelling-and-grammar check written 拼字及文法; this is from memory and was not checked here, since there is no web access). zh-TW users, who also get this file, say only 文法. The width is the same, 56.0 dp at 14 sp. Round 1 listed 語法解析 among the clean untouched values, so this is a judgment call for the developer, not a defect. If it is taken, take the row below as well, so the chip and the out-of-scope line use one word. |
| ask_out_of_scope | 💬 | <xliff:g id="service_name" example="PlayTranslate Cloud">%1$s</xliff:g> 只回答與這句話有關的問題，例如它的意思、語法或詞彙。 | <xliff:g id="service_name" example="PlayTranslate Cloud">%1$s</xliff:g> 只回答與這句話有關的問題，例如它的意思、文法或詞彙。 | Companion to the row above. It is the only other 語法 in the file. Change both or neither. |

**Fresh read by screen.** All 213 keys were read against English, the comments in `delta_en.xml`, the call sites, this file's neighbours and zh-rCN's final value. Script checks over the 213 values: no Mainland word from the parameters block's swap table (and none of 信息 視頻 軟件 程序 登錄 郵箱 在線 通過 高級 用戶 刷新 緩存 圖像 關聯 聯繫 局域網 額度 運營 開通 性能 移動 默認); no 啓 説 閲 裏 着 爲; every Han character is in Big5 (啟 ×3, 閱 ×5, 為 ×10, 戶 ×7, 內 ×7 in their HK forms); no “ ” or straight quotes, no 您; no ASCII punctuation next to Han; Pangu spacing is the same as zh-rCN's in every key but `settings_header_advanced_llm` (進階 AI 設定, correct). The only places where a fill touches Han with no space are the date fills (試用已於 11月3日結束, 會籍已於 11月3日到期) and 我同意《條款與私隱》, which are all right because those fills are Chinese.
- **Ask and the word page's group.** The alert reads as one unit: 提問功能需要 AI 模型, a body quoting 「翻譯服務」, and the button 翻譯服務. Both byte-match `settings_cell_translation_services`. 重試 = `update_error_retry`. 切換提問可見性 follows 切換譯文可見性. 正在詢問 Gemini… and 由 Gemini 回答 follow 由 X 翻譯. Only 語法 is raised (above).
- **Word list and definitions.** 詞語 · 6 matches `section_words`. The 27 `pos_*` labels keep 動詞 / 形容詞 / 副詞 and the HK glyphs (繫詞, 連體詞, サ變 / カ變 / ナ變 / ラ變), and none contains a separator. Android System WebView stays in Latin.
- **Anki.** The notes alert: title, body quoting 「備註」 (= `anki_content_notes` = `anki_group_notes`), then 仍然儲存 (= `llm_prompt_save_anyway`) beside 取消. 備註 stays apart from 筆記. The voice fallback toast uses the frame of the other four 已新增到 Anki（…） toasts. The two Yomitan rows and their descriptions use 醒目標示詞語 and 優先次序 as their siblings do.
- **Overlay and icon actions.** 釋義 / 無 join 翻譯 / 振假名 / 拼音 in the four-segment control. 疊加層：無。點按以更改。 reads with each fill. 啟用點按查詞 sits among the other icon actions.
- **PlayTranslate Cloud.** I read the state families across the pill, the digest and the page. Trial ended is 免費試用已結束 / 試用已結束. Inactive is 無有效會籍, with 會籍已於…到期. Terms is 未接受條款. Closed is 服務已停止營運 / 已停止營運. Each state is one state everywhere, and each differs from the others and from 未執行 / 執行中 / 啟動中 / 無法連線 / 目前離線. Sign-in uses Hong Kong words throughout: 電郵地址, 登入 / 登出, 驗證碼, 今日 / 明日, 連線上網, 聯絡…支援團隊, 流動裝置, 亦. 傳送新驗證碼 is echoed in the three notices that mention it. The plural has `other` only.
- **Voice service.** 「服務設定」 and 「模型」 byte-match their rows. The failure lines read as one family (該服務…, 傳回, 時限, 速率上限, 配額), with 兼容 / 標頭行 / 主體 / 位址 / 區域網絡 / 字元 / 貼上 throughout. The eight `{…}` tokens are byte-identical.
- **Imported recordings.** 已匯入的錄音, 載入 / 正在載入 / 已載入, 已複製 1.2 GB / 5.8 GB, and 移除 for the button against 刪除 for the file. No language, community name or website is named.
- **The 7 MODIFIED keys.** Against the `l10n-sync` values, the three cloud toggles carry the new meanings. The four AI strings changed only LLM→AI inside their reviewed sentences. The debug row alone keeps 裝置端 LLM, as English does.

**README:** the bullet is checked in `l10n-review/readme/zh-rHK.md` (Round 2): no findings.

#### Verdict (round 2)

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 2 💬. Both 💬 are optional and are one change, 語法→文法, in two keys.

The review is complete. The "(review in progress)" marker on this round's mechanical line above is stale.

#### Disposition (round 2, 2026-11-16)

Not applied: 語法 → 文法 in `ask_preset_grammar_breakdown` and `ask_out_of_scope`. Round 1 passed 語法解析 and the round-2 note on Hong Kong usage is from memory, unchecked, so it is a word choice left to the developer rather than an obvious fix.

## Delta review 2026-11-23 (translation service picker, detached window, Auto Copy to Clipboard, text-to-speech auto-play, AI Voice Service: 27 new keys, 1 changed, 1 orphan removed)

Mechanical layer: `mech_check.py zh-rHK` -> `zh-rHK: 28 keys checked, 0 problems, 0 warnings`; `l10n_diff.py --english-base en-base.xml` -> `values-zh-rHK   missing=0  orphan=0  modified=1` (`audio_source_voice_service_name`, base "Voice service", now "AI Voice Service", loc AI 語音服務: it holds the new meaning, listed by design). `git diff` on the locale file shows exactly the 27 added lines, the one changed line and the removal of `tts_voices_section_header`; nothing else moved. One `<xliff:g>` span in the delta (`translation_pick_failed_generic`), byte-identical to English. **No 🛑 issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| (none) | | | | No finding. Each value was read on its screen against English, the key's comment, its call site, this file's neighbours and zh-rCN's value of the same key. |

### Clean areas (checked, no findings)

**Translation service picker, read as one alert.** 選擇翻譯服務 / 你選擇的服務會重新翻譯這段文字。你的設定保持不變。 / 線上翻譯 and 離線翻譯 (the existing headers) / 翻譯服務 and 取消 in the footer. The title mirrors `ocr_picker_title` (選擇 OCR 工具), and `cd_choose_translation_service` is the same text as the title, as `cd_choose_ocr` is. The message's subject is the service the user picks, so it cannot be read as describing the 翻譯服務 button under the lists, and it carries both facts of the comment (this text again; settings unchanged). The failure alert reads 無法翻譯 / Firefox Translations 無法翻譯這段文字。 / 好的; the title is byte-identical to `anki_translation_error` and `hold_translation_failed`. With every example name (DeepL, Gemini, ML Kit, Hunyuan-MT 7B) the Pangu space after the placeholder is right. A custom service named in Chinese would show one space between two Han runs (我的伺服器 無法翻譯…); that is the file's existing pattern for a service-name fill (`%1$s 目前離線`), and dropping the space would jam every Latin name against Han, so it is not raised.

**Detached window.**
- The window's name: 拉出結果視窗 under 拖曳 on the gestures page (beside 移到詞語上以查看釋義, 擷取螢幕, 開啟快速選單), 轉為視窗 on the panel row beside 開啟 PlayTranslate, and 此視窗 in the hint. One word, 視窗, which is AOSP WM Shell zh-rHK's (新視窗, 管理視窗; fetched) and this file's (上下文視窗).
- The bar: 擷取 beside 自動 / 暫停. 擷取 is the file's capture verb (擷取\n螢幕, 擷取螢幕). `detached_bar_minimize` 最小化 is AOSP WM Shell zh-rHK's `minimize_button_text` (fetched, beside 最大化 / 關閉).
- The idle text 點按「擷取」以翻譯遊戲畫面 mirrors `status_idle` (點按「翻譯」以擷取遊戲畫面), and its quoted word byte-matches `detached_bar_capture`.
- The hint: 拖曳 (drag), 調整大小 (AOSP zh-rHK `accessibility_action_pip_resize`, fetched), 選單, 操作 (as in `cd_more_actions` 更多操作), and the ⋯ kept with spaces as `a11y_restricted_settings_addendum` writes 點按 ⋮ 選單. 頂部列 was weighed: 列 is Android zh-HK's word for a UI bar (狀態列, 導覽列), and in Hong Kong and Taiwan usage 列 is a row, which is what this bar is (a row of buttons). 標題列 would be wrong, since the bar has no title. The translator's 頂部按鈕列 is also fine, but the current text is not unclear, so nothing is raised.
- The menu, read as a set: 目前結果 / 文字 / 螢幕擷取 / PlayTranslate. 目前 follows the swap table (目前版本, 保留目前引擎). 螢幕擷取 is the noun (`notif_channel_name`, `history_capture_screen_cd`), so it stays apart from the command 擷取, which shows as a row under it when the bar folds. 文字 heads a group whose last row is 文字大小. The rows: 新增到 Anki, 朗讀; the reading-hint switch, 隱藏原文 / 顯示原文, 隱藏譯文 / 顯示譯文, 文字大小; 編輯區域 and the rest. One verb pair, 隱藏 / 顯示, used identically in both pairs; 原文 and 譯文 are `section_original` and `section_translation`; 隱藏譯文 is also `history_hide_translations_toggle_title`.

**Auto Copy to Clipboard.** 自動複製到剪貼簿 under 邊緣指示器 and its subtitle. 剪貼簿 is AOSP SystemUI zh-rHK's word (`clipboard` = 剪貼簿, `build_number_copy_toast` = 版本號碼已複製到剪貼簿。; fetched), and 複製 is this file's (`toast_copied` 已複製). No title case problem in Han. The subtitle 擷取後複製原文。自動翻譯期間除外。 shares 擷取後 and 自動翻譯期間除外 byte for byte with `tts_auto_play_original_subtitle`. 原文 is `tts_auto_play_original_title` and `section_original`; 自動翻譯 is `settings_header_auto_translate`. X除外 is a native construction under a switch, not a calque of "Not during".

**Text-to-speech page, read as a page.** The header AI 語音服務 over 連接語音服務 / 透過你自己的 API 金鑰使用線上 AI 語音; the device voices' header 文字轉語音 with subtitles that now read "High quality · 線上" and "High quality · 離線 · 需要下載"; 速度; the header 自動播放 over 詞語 / 查詢詞語時播放發音 and 原文 / 擷取後朗讀。自動翻譯期間除外。.
- 線上 / 離線 are the picker headers' words (線上翻譯 / 離線翻譯) and the file's 目前離線, short standalone status words beside 需要下載.
- The titles are nouns: 詞語 (`section_words`) and 原文 (not 譯文).
- 播放發音 for words against 朗讀 for the original text is a real distinction, not drift: a word can be played from a recording, while the original text is spoken by text-to-speech (朗讀 as in `header_action_read_aloud`, `cd_read_original_aloud` 朗讀原文). 查詢詞語 is `onboarding_a11y_row_lookup_title`; 發音 is `yomitan_category_pronunciation`. Neither subtitle is a fragment.
- AI 語音服務: "AI" is the file's one word (`service_llm_badge` AI, 進階 AI 設定, AI 模型), Pangu-spaced, and not 線上, so it stays apart from the device rows' 線上. The other `voice_service_*` strings and `anki_added_voice_fell_back` keep the generic 語音服務, as English keeps "voice service".

**Widths** (Measure.java, `--lang zh-rHK`, Noto Sans CJK and Roboto; font scale 1, with 1.3 where noted):

| widget | style | room | measured |
|---|---|---|---|
| menu rows `header_action_*` | 15 sp medium, one line | ≤ 208 dp | 隱藏原文 / 顯示原文 / 隱藏譯文 / 顯示譯文 60.0 each (78.0 at 1.3) |
| menu row `detached_bar_minimize` | same | ≤ 208 | 最小化 45.0 (58.5 at 1.3) |
| menu row `detached_bar_capture` (folded) | same | ≤ 208 | 擷取 30.0; neighbours 新增到 Anki 78.7, 文字大小 60.0, 編輯區域 60.0 |
| menu headings | 12 sp medium, one line | ≤ 248 | 目前結果 48.0, 文字 24.0, 螢幕擷取 48.0 (PlayTranslate 74.0) |
| toolbar title `audio_source_voice_service_name` | 22 sp regular, one line | 296 (360 dp phone) | AI 語音服務 113.8 (147.9 at 1.3) |
| bar pill label `detached_bar_capture` | 14 sp medium (`DetachedWindowBar.iconAndLabel`) | drops its name when narrow | 擷取 28.0 = 自動 28.0 = 暫停 28.0 (36.4 at 1.3); pill 77 dp against English Capture 49.5 (98.5 dp) |

Nothing is near a limit. The bar keeps its names longer than English does.

### Traditional Chinese (Hong Kong) appendix

**Against zh-rCN, key by key.** 15 of the 28 values are glyph conversions of zh-rCN's (or identical to it): the picker title, the gear's label, the failure title and message, the message apart from 设置→設定, 最小化, 文字, the four hide/show rows, 離線, 自動播放, 原文 and AI 語音服務. Each of those was read for a surviving Mainland word, and none has one: 選擇, 重新翻譯, 這段文字, 保持不變, 無法翻譯, 隱藏 / 顯示, 播放 are ordinary Hong Kong text. The other 13 carry swaps, each right: 窗口→視窗 (3), 截取→擷取 (5), 屏幕→螢幕, 当前→目前, 拖动→拖曳 (2), 栏→列, 菜单→選單, 剪贴板→剪貼簿, 在线→線上, 单词→詞語 (2), “ ”→「」.

**Script checks over the 28 values.** No 设置 屏幕 截取 保存 打开 设备 菜单 拖动 当前 单词 在线 窗口 剪贴板 质量 网络 信息 视频 默认 栏 響應 重置 or their converted forms; no 啓 説 閲 裏 着 爲 (為 in 轉為 is the Hong Kong form); every Han character is in Big5, the only character outside it being the English's ⋯ (U+22EF), kept as the comment asks; quotes are 「」 only; no 您; no straight quotes; Han/Latin spacing matches zh-rCN's in every key (the only Latin contacts are AI 語音服務 and the placeholder in `translation_pick_failed_generic`).

**Android wording, fetched for this review** (AOSP `main`, frameworks/base, `values-zh-rHK`; 3 fetches): WindowManager Shell `minimize_button_text` 最小化, `new_window_text` 新視窗, `manage_windows_text` 管理視窗, `accessibility_action_pip_resize` 調整大小; SystemUI `clipboard` 剪貼簿, `build_number_copy_toast` 版本號碼已複製到剪貼簿。, `clipboard_overlay_text_copied` 已複製. They agree with the translator's hand-back.

**Settled decisions not reopened.** 點按 over AOSP's 輕按 (decided 2026-10-05). The open 語法 / 文法 word choice from 2026-11-16 is outside this delta.

**zh-TW and zh-MO readers**, who also get this file: 視窗, 剪貼簿, 最小化, 線上 / 離線, 選單, 調整大小 are their words too. Nothing in this delta is Hong Kong-only vocabulary.

### Source-side notes

- `DetachedWindow.kt:750` sets the bar Capture button's screen-reader label to `floating_menu_capture_screen` (or `floating_menu_btn_capture_region`) with `replace('\n', ' ')`. In this file that gives 擷取 螢幕 / 擷取 區域, with a space between two Han runs. TalkBack reads it fine, so it is cosmetic. A string cannot fix it without breaking the two-line icon-menu button; the code would need a CJK-aware join or a label of its own.
- `TtsVoiceLabels.subtitle` hard-codes the quality part in English, so a voice row reads "High quality · 線上 · 需要下載", half English. That is already known (CONTEXT); a string cannot fix it.

### Verdict (round 1)

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. Nothing to apply. Not checked here: nothing was seen on a device; the widths come from the fonts Measure.java ships, not from a running layout.

### Disposition (round 1, 2026-11-23)

No findings. Applied by the coordinator, carried from zh-rCN (zh-rHK follows zh-rCN): `settings_auto_copy_subtitle` and `tts_auto_play_original_subtitle` join the 除外 clause with a comma (擷取後複製原文，自動翻譯期間除外。 / 擷取後朗讀，自動翻譯期間除外。), as the zh-rCN reviewer's 💬 did there. Noted for the developer, not string-fixable: the bar's Capture screen-reader label is built by replacing the icon-menu label's line break with a space (DetachedWindow.kt:750), so it reads 擷取 螢幕. Mechanical check after the change: `zh-rHK: 28 keys checked, 0 problems, 0 warnings`.

### Round 2 (2026-11-23), final review after applying round 1

Mechanical layer: `mech_check.py zh-rHK` -> `zh-rHK: 28 keys checked, 0 problems, 0 warnings`; `l10n_diff.py --english-base en-base.xml` -> `values-zh-rHK   missing=0  orphan=0  modified=1` (`audio_source_voice_service_name`, base "Voice service", now "AI Voice Service", loc AI 語音服務: the new meaning, listed by design). `git diff` on the locale file: the 27 added keys at English's anchors, the changed key replaced in place, and the removal of `tts_voices_section_header` (0 occurrences left in this file, in English and in `app/src/main/java`); nothing else. The one `<xliff:g>` span (`translation_pick_failed_generic`) is byte-identical to English. **No 🛑 issues.**

Round-1 change checked: round 1 had no findings; the coordinator carried zh-rCN's 💬 here, joining the 除外 clause with a comma in `settings_auto_copy_subtitle` (擷取後複製原文，自動翻譯期間除外。) and `tts_auto_play_original_subtitle` (擷取後朗讀，自動翻譯期間除外。). Both landed and are byte-identical to a script conversion of zh-rCN's current values (截取→擷取 aside). The two still mirror each other word for word (擷取後 … ，自動翻譯期間除外。). 自動翻譯期間 is the file's phrase (`settings_capture_interval_hint` 在自動翻譯期間擷取遊戲畫面的頻率。) and 自動翻譯 is `settings_header_auto_translate`. Under 邊緣指示器, whose subtitle also ends in 。 (疊加層顯示期間，螢幕四周會出現柔和的光暈。), the auto-copy row reads alike. On the TTS page 查詢詞語時播放發音 (no 。) sits over 擷取後朗讀，自動翻譯期間除外。, the same mix English has and the page already has (`tts_voice_default_subtitle` without 。, `tts_no_engine_row_subtitle` with it). The fix broke no neighbour.

#### Findings (round 2)

None.

#### Clean areas (round 2)

A fresh read of all 28 values against English and its comments, zh-rCN's value of the same key, this file's neighbours, and the call sites (`DetachedWindow.kt:242/267/334`, `DetachedPage.kt:252-253`).

- **Picker, as one alert:** 選擇翻譯服務 / 你選擇的服務會重新翻譯這段文字。你的設定保持不變。 / 線上翻譯 and 離線翻譯 over the buttons / 翻譯服務 and 取消. The title has `ocr_picker_title`'s shape (選擇 OCR 工具), the gear's label equals it as `cd_choose_ocr` does, and TalkBack reads 由 DeepL 翻譯 then 選擇翻譯服務. The message carries both facts and its subject is the picked service, so it cannot be read as describing the footer button; the footer is `settings_cell_translation_services` exactly.
- **Failure alert:** 無法翻譯 (= `anki_translation_error` = `hold_translation_failed`) / Firefox Translations 無法翻譯這段文字。 / 好的. Read with DeepL, Gemini, ML Kit and Hunyuan-MT 7B: one Pangu space, natural. The space a Chinese custom name would get is the file's settled pattern for service-name slots (由 %1$s 翻譯).
- **Bar and idle text:** 自動 / 暫停 beside 擷取 (the file's capture command, as in 擷取\n螢幕 and 擷取螢幕); 點按「擷取」以翻譯遊戲畫面 mirrors `status_idle` 點按「翻譯」以擷取遊戲畫面 and quotes `detached_bar_capture` byte for byte in 「」. The hint uses 拖曳 (`icon_gesture_drag`), 頂部列 (Android zh-HK's 列 for a bar, as this file's 狀態列; round 1 weighed it, no new evidence), 此視窗, 調整大小, 其他操作 (cf. 更多操作) and keeps ⋯ spaced as 點按 ⋮ 選單. 最小化 is the window-control word.
- **Menu, as a set:** headings 目前結果 / 文字 / 螢幕擷取 / PlayTranslate; 螢幕擷取 is the noun (`notif_channel_name`), apart from the command row 擷取 under it when the bar folds. Rows 隱藏原文 / 顯示原文 / 隱藏譯文 / 顯示譯文: one verb pair used identically, 原文 / 譯文 = `section_original` / `section_translation`, matching the eye labels 切換原文可見性 / 切換譯文可見性 and `history_hide_translations_toggle_title`.
- **Entry points:** 拉出結果視窗 under 拖曳 beside 移到詞語上以查看釋義 and the other `icon_action_*` commands; 轉為視窗 on the panel beside 開啟 PlayTranslate, 語言, 疊加層. One window name, 視窗, across the three strings and the file's 上下文視窗.
- **Auto Copy:** 自動複製到剪貼簿, 剪貼簿 being AOSP zh-rHK's word (round 1 and translator fetched it; not refetched) and 複製 the file's (已複製, 複製).
- **TTS page:** 自動播放 over 詞語 / 查詢詞語時播放發音 and 原文 / 擷取後朗讀，自動翻譯期間除外。; titles are nouns equal to `section_words` / `section_original`; 播放 (words may be recordings) against 朗讀 (spoken text) is a real distinction. 線上 / 離線 are the picker headers' words and short status words before 需要下載. AI 語音服務 uses the file's one Latin "AI" (AI, 進階 AI 設定, AI 模型), Pangu-spaced, not 線上; the other `voice_service_*` keep 語音服務, as English does.
- **Widths** re-measured (Measure.java, `--lang zh-rHK`): menu rows at 15 sp medium 60.0 / 45.0 (最小化) / 30.0 (擷取) against ≤ 208 dp; headings at 12 sp medium 48.0 / 24.0 / 48.0 against 248; toolbar title AI 語音服務 at 22 sp 113.8 against 296; bar pill labels at 14 sp medium 擷取 = 自動 = 暫停 = 28.0 (36.4 at 1.3). Nothing near a limit.
- **Script, by script over the 28 values:** 105 distinct Han characters, all in Big5 (the only non-Big5 character is the English's ⋯ U+22EF); none of 啓 説 閲 裏 着 爲 綫 户 衞 衆 峯 羣 or other OpenCC HK variants (線 in 線上 / 離線, 為 in 轉為); no Mainland word from the parameters block's swap table; 「」 only, no “ ” or straight quotes, no 您, no dash. Every value is zh-rCN's structure with the Hong Kong swaps, and nothing in the delta is Hong Kong-only vocabulary that a zh-TW or zh-MO reader would trip on.

#### Verdict (round 2)

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. The coordinator's carried comma fix landed byte-exact and keeps the two subtitles mirrored. Not checked: nothing was seen on a device; widths are from Measure.java's fonts, not a running layout.

### Disposition (round 2, 2026-11-23)

Round 2 found nothing; nothing applied.

## Feature-time review 2026-11-23 (voice quality levels, the detached Capture button's spoken name: 7 keys localized with the code change)

Mechanical: `scripts/l10n_diff.py` missing=0 orphan=0; the 5 `tts_voice_quality_*` keys sit between `tts_voice_needs_download` and `tts_voice_online`, and the 2 `cd_detached_capture_*` keys between `detached_bar_capture` and `detached_bar_minimize`, as in English; no raw quote or apostrophe, no em dash, no leading or trailing space, no line break; each spoken name contains `detached_bar_capture` (case-insensitive, as `DetachedCaptureSpokenNameTest` checks). **No 🛑.**

### Findings

None.

### Clean areas

- **Scale.** 極高質素 / 高質素 / 標準質素 / 低質素 / 極低質素: 質素 is this file's word (`note_mlkit_*` 質素較低, `offline_backend_quality_label` 質素, `deepl_settings_about` 高質素), the 质量→質素 swap applied; no 質量 or 品質 survives. Five distinct values, symmetric around 標準質素. As the subtitle reads: 「極高質素 · 線上 · 需要下載」. Traditional characters only; no glyph from the 啓 説 閲 裏 着 set occurs.
- **Mainland vocabulary.** Read against the Hong Kong swap list: 擷取 (not 截取), 螢幕 (not 屏幕), 區域; nothing on the list survives in the 7 values.
- **Spoken names.** 擷取螢幕 is byte-identical to `icon_action_capture_screen`; 擷取區域 uses 區域, the word of `floating_menu_btn_capture_region` 擷取\n區域. Both hold 擷取 (`detached_bar_capture`), are one line, verb-object commands.
- **Render.** Both surfaces put the subtitle in `settings_row_choice`'s `tvRowSubtitle` (13 sp, no maxLines, no ellipsize: `TtsVoiceActivity.addChoiceRow`, `AudioSourcePickerView`), so a long level wraps and never clips; no width finding is possible here.

### Verdict

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. Nothing for the coordinator to decide.

## Delta review 2026-12-08 (Ask answer picker, saved questions and the Ask settings page, the Anki page for any Anki app, the audio recording alert, the built-in dictionary row: 46 new keys, 11 changed, 8 orphans removed)

Mechanical layer: `mech.py values-zh-rHK` -> `values-zh-rHK: 0 problems, 0 notes` (57 keys). `widths.py values-zh-rHK` -> `HARD rows over budget: 0`, and no SOFT row is marked `wide`. `git diff` on the locale file shows the 46 insertions at English's anchors, the 11 reworked values replaced in place, and the 8 orphans gone (`anki_not_installed_title` / `_message` / `_get`, `anki_permission_rationale_title` / `_message`, `btn_continue`, `settings_anki_get_app_summary`, `settings_anki_grant_summary`). Nothing else moved. Every `<xliff:g>` span matches today's English (`brand_anki` in the reworded Anki keys, one span in `anki_send_failed_message`). `{word}` is the bare Latin literal, as `{strings}` is in its sibling. `\n\n` occurs once in `fast_path_alert_message`. The plural has `other` only, in the file's format. **No 🛑 issues.**

### Findings

| name | severity | current | suggested | note |
|---|---|---|---|---|
| anki_page_description | 💬 | …因此難記的內容會經常複習，容易的內容則很少複習。 | …因此難記的內容會經常複習，易記的內容則很少複習。 | Only this word changes; the rest of the value stays byte for byte. 難記 ("hard to remember") pairs with 易記 ("easy to remember"). A bare 容易 ("easy") leaves the two halves of the spaced-repetition sentence as a mixed pair. zh-rCN has the same 难记 / 容易 pair, so this is a word change, not a structural one. |

### Clean areas (checked, no findings)

**Method.** I read all 57 values by screen, in the ten groups of the brief. Each was read against the English and its full comment (`delta-en.md`), the precedent file, its neighbours in this file and zh-rCN's value of the same key (`git diff` of `values-zh-rCN`). I also checked the call sites where a reading depended on them (`AskPresetEditorView.kt:137`, `AskPicker.kt:43`, `AnkiAppPicker.kt:29`, `OverlayUiController.kt:3336`, `AskPreset.kt`).

**1. Ask answer picker, read as one alert.**
- The alert reads 選擇由誰回答 / 你選擇的 AI 會重新回答這個問題。你的設定保持不變。 / 線上 AI 服務 and 裝置端模型 over the two lists.
- The second sentence is byte-identical to `translation_picker_message`'s.
- "The one you pick" is 你選擇的 AI, which fits a service and a model alike, and the first sentence mirrors the twin's 你選擇的服務會重新翻譯這段文字.
- The headers take `ask_no_llm_message`'s own words (新增線上 AI 服務, 開啟裝置端模型). They do not reuse 線上翻譯 / 離線翻譯.
- The gear's label equals the title, as `cd_choose_translation_service` does. TalkBack reads 由 Gemini 回答, then 選擇由誰回答.

**2. Saved questions.**
- **The term.** 常用問題 is one noun phrase in all nine keys that carry "saved question", plus the header, the add row, the plural and the system-prompt subtitle. I tested the translator's FAQ worry. `AskPreset.kt` puts the built-in 語法解析 in the same list and orders the list by use (`markAsked`), so "frequently used questions" describes these buttons exactly. 常見問題 is the FAQ term, and nothing on these screens reads as one. A term that left out the built-in presets (自訂問題) would be wrong.
- **Add row and editor titles.** `cd_ask_add_question` = `ask_settings_add_title` = 新增常用問題, with 新增 being the 添加→新增 swap. The editor titles 新建常用問題 / 編輯常用問題 keep "saved" and measure 132 dp, against 296 / 232 dp (228 while typing). 新建 is judged in the appendix.
- **Hints.** 標題 for the button's name. 關於擷取到的文字要問的問題 for the question; 擷取到的文字 is the file's capture phrase (`history_hide_translations_toggle_subtitle`), and it does not say "sentence".
- **Delete alert.** The trash label and the alert's button are 刪除 (`history_action_delete`, `yomitan_delete_confirm`), and the body's 移除 follows the English's own "removes".
- **The title with a user-typed value.** It reads 刪除「Grammar breakdown」？ and 刪除「語法解析」？. The corner quotes settle Pangu spacing for a title in either script, which the spaced `yomitan_delete_title` pattern could not do for a Chinese title, so it is the better form here. It is also the file's form for a user-named item (`anki_first_field_empty` 該卡片的「%1$s」欄位).
- **The section's name.** The body names the section as 「提問」, the `section_ask` word.

**3. Ask settings page.**
- **Header, cell and summary.** 語言學習 is a natural header over Ask, Anki 抽認卡, Yomitan and 文字轉語音. `settings_cell_ask` is 提問 exactly. The summary reads 0 / 1 / 3 / 21 個常用問題, at 83 dp of 216 for "12 個常用問題".
- **Advanced.** 進階 = `voice_service_advanced_header`.
- **System prompt row.** 適用於所有問題的系統提示詞 attaches "for all questions" to the prompt and uses `llm_prompt_row_system_title`'s 系統提示詞. It measures 195 of 264 dp.
- **Its subtitle.** This is a full noun phrase, not a calque of the English's verbless line. It lists the three kinds with 無論是…還是…, and its 解釋按鈕 takes `cd_word_explain`'s verb (解釋在本句中的用法).
- **Word question row.** 詞語問題 is read in place, under 進階, right below a row where 問題 can only mean "question", and over the subtitle 點按詞語的解釋按鈕時提出的問題。. On this screen it does not read as "a vocabulary problem". The subtitle's 上方的系統提示詞也會隨之傳送，所有問題都是如此。 says "as with every question" naturally.
- **The two prompt editor titles.**
  - 提問功能的系統提示詞 measures 220 dp of 244, and 提問功能的詞語問題 198. Both are whole on a 360 dp phone beside 重設.
  - Neither reads as an order to ask. 提問功能 is the file's established form when Ask is named inside a phrase (`ask_no_llm_title` 提問功能需要 AI 模型), since a bare 提問的系統提示詞 would read as "asking's prompt".
  - Nothing was dropped: the system-prompt title tells this prompt apart from the Translation services page's 系統提示詞, and the word title names the question asked about a word.

**4. Prompt editor.**
- **Reset dialog.** 重設此提示詞？ uses the button's verb (`llm_prompt_reset` 重設) in the file's confirm-title form (放棄更改？). 你的修改將被替換為內置提示詞。 uses 修改 as `llm_prompt_discard_message` does and 內置 as the file's built-in word.
- **Context legend.** 啟用上下文時的最近幾行文字，以及所查句子周圍的螢幕文字 starts with `llm_prompt_kw_context_desc` byte for byte.
- **Answer-language legend.** 回答所用的語言：英文名稱、該語言本身的名稱和代碼 uses the 英文名稱 and 代碼 of the `_target` siblings. 本身 is the natural Hong Kong word for zh-rCN's 自身.
- **Word legend.** In 所問的詞語，及其讀音和在句中的詞形, 讀音 is the pronunciation reading (`anki_content_reading` 詞語讀音（假名）), not the act of reading. 詞形 is the word page's own header (`word_detail_group_forms`).
- **Fatal line.** 提示詞必須包含 {word}——否則模型永遠不會知道你問的是哪個詞語。 has the ——否則 frame of `llm_prompt_fatal_missing_strings`.

**5. Anki page and its errors.**
- **Description.** It is plain enough for someone who has never heard of Anki. 間隔重複 is the term of the retired, reviewed `anki_not_installed_message`, and 應用程式 is never a bare 應用. The one word raised is above.
- **Row, picker and buttons.**
  - Anki 應用程式 works as a row title with AnkiDroid or kuma3 Anki as its value, and as the alert's title.
  - 選擇 PlayTranslate 儲存卡片的應用程式。 is a normal Chinese relative clause with a locative gap.
  - 下載 AnkiDroid / 下載 kuma3 Anki uses the file's Download verb. It measures 120 dp of 284.
  - 允許存取 uses 存取, the Hong Kong and Taiwan word for zh-rCN's 访问. Its 允許 is Android's own answer; see the appendix.
- **Denied toast.** 未獲允許存取。你可以在 PlayTranslate 的「應用程式權限」中允許。 fits 2 lines of 296 dp. The quoted name is AOSP zh-HK's page title (appendix). The translator's order 未獲允許存取 reads as naturally as 存取未獲允許.
- **"Your Anki app".** It is one phrase, 你的 Anki 應用程式, in all four keys. 找不到 and 無法連線至 are not departures in effect: they are the words of this file's reviewed values (precedent part C), kept while only the brand phrase changed. `anki_send_failed_message` 請確保它正在執行 replaces the second brand span as the English does. The four toasts fit two lines.
- **Card too large.** `anki_card_too_large_prompt` / `_failed` differ from the reviewed text only in the span, and 傳送到 Anki / Anki 無法接受 read correctly with the shorter name.
- **Audio offer.** 錄製遊戲音訊？ is the question form of the switch title, in the file's bare confirm-title form, over the buttons 錄製音訊 / 取消. The body reuses the subtitle's 最近幾分鐘 and 語音台詞.
- **Setup summary.** 將詞語和句子儲存為抽認卡 measures 156 of 216 dp, so nothing is cut.

**6. Audio recording alert.**
- **Title.** 音訊錄製出錯 is short and sits beside `audio_recording_row_failed` 音訊錄製失敗. Its 音訊錄製 is PlayTranslate's game-audio recording, not a screen recording.
- **Body, first paragraph.** It puts the fix first: 徹底關閉遊戲 (closed for good) and 重新開啟遊戲. The state is phrased 在 PlayTranslate 已在執行的情況下, so the reader is told PlayTranslate is already running, not given an extra step. I tested the translator's departures from zh-rCN:
  - 要解決音訊錄製問題 is how Chinese says "to fix", where zh-rCN's 修复 would read as repairing a feature.
  - 重新開啟遊戲 removes the ambiguity of zh-rCN's 它, which could point at PlayTranslate.
  - 遊戲啟動前 avoids 開啟 twice in one clause (開啟錄製).
- **Body, second paragraph.** It is one plain sentence of why, with no audio terms. Its topic-comment shape (有些遊戲播放音訊的方式，只有…才能被錄下來) is as loose as the English "a way that can only be recorded" and reads normally.

**7. Yomitan page.**
- 內置詞典 = `dictionary_title_builtin`, at 60 dp of 182.
- 關閉後，僅用於其他詞典均未收錄的詞語 fills exactly the 2 lines allowed. It says the off state correctly: used only for words no other dictionary has.
- `yomitan_single_dict_subtitle` lost only "；內置詞典作為最後的後備" and keeps its reviewed 。.
- `anki_content_glossary_primary_desc` lost only 內置詞典排在最後。.

**8. Translation services.**
- `settings_llm_context_subtitle` adds only 和 DeepL, Pangu-spaced.
- `llm_backend_index_translate_note` adds only 你針對這些文字提出的問題也可能會傳送至 Bilibili。. 這些文字 points back to 擷取到的文字, 也可能會 keeps "may", and 傳送至 Bilibili repeats the previous sentence's verb. Naming Bilibili again is clearer than a bare "there".

**9. Text-to-speech.** 該服務沒有為此帳戶列出任何語音。請在該服務的網站上為你的帳戶新增語音，或在「服務設定」中輸入語音 ID。
- 「服務設定」 byte-matches `voice_service_settings_row`, in the file's way of naming a row (as `voice_service_failure_rejected_asked` does).
- 語音 ID is `voice_service_manual_voices_label`'s word.
- 帳戶 and 新增 are the Hong Kong swaps.

**10. One label.** 在應用程式中開啟 is the screen-reader label, with 應用程式 and 開啟 as the swap table has them.

### Traditional Chinese (Hong Kong) appendix

**Against zh-rCN, key by key.**
- **Conversion only.** These values are a glyph conversion of zh-rCN's: 選擇由誰回答, the picker message apart from 设置→設定, 編輯常用問題, 標題, 刪除, 新建常用問題, 適用於所有問題的系統提示詞, the two editor titles, 錄製遊戲音訊？, the audio-offer message apart from 设置/音频, 語言學習, 提問, the plural, 內置詞典, the two lost-clause keys (apart from the reviewed HK text they keep), and 重設此提示詞？ apart from 重置→重設.
- **Swaps, each right, wherever the word occurs.** 在线→線上, 设备端→裝置端, 添加→新增, 截取→擷取, 高级→進階, 发送→傳送, 单词→詞語, 音频→音訊, 应用→應用程式 (never a bare 應用), 保存→儲存, 下载→下載, 访问→存取, 应用权限→應用程式權限, 运行→執行, 连接→連線至, 重置→重設, 文本→文字, 屏幕→螢幕, 自身→本身, 账号→帳戶, 打开→開啟, 设置→設定, and “ ”→「」. In the reworded keys, the reviewed Hong Kong wording stands where zh-rCN differs: 找不到 for 未找到, 優先次序 and 醒目標示詞語 in the Yomitan keys.
- **Meaning.** No departure from zh-rCN changes the meaning.

**Script checks over the 57 values** (by script):
- 291 distinct Han characters, all in Big5.
- None of 啓 説 閲 裏 着 爲 綫 户.
- No Mainland word from the parameters block's swap table, and none of 訪問 默認 運行 信息 屏幕 菜單 響應 重置 在線 高級 創建 獲取 加載 當前 單詞 帳號 自身 內建.
- No “ ” or straight quotes in any text, and no 您.
- No ASCII punctuation next to Han.
- Han/Latin spacing is identical to zh-rCN's in all 57 keys.

**Android wording, fetched for this review** (AOSP `main`, `packages/modules/Permission/PermissionController/res/values-zh-rHK/strings.xml`):
- `grant_dialog_button_allow` 允許 and `grant_dialog_button_deny` 不允許. So `anki_allow_access_button`'s verb is the prompt's own.
- `app_permissions` 應用程式權限, the App permissions page title. So the quoted 「應用程式權限」 in `anki_permission_denied` names it exactly.

This confirms the translator's two from-memory calls.

**新建 (judged, not raised).** AOSP Contacts `values-zh-rHK` (fetched) titles its new-contact editor 建立新聯絡人 and its new-label dialog 建立標籤, and has no 新建 anywhere. 新建 is the Mainland UI form (新建文件夹), where Hong Kong and Taiwan software says 新增 or 建立. It is kept here because the file's reviewed `anki_sheet_title_new_card` (新建 Anki 卡片) is the precedent for a "New X" page title, as the translator said. Changing this key alone would split the file's two "New X" titles. If the developer wants the Hong Kong form, it is one change in two keys: `ask_question_editor_new_title` 新增常用問題 and `anki_sheet_title_new_card` 新增 Anki 卡片. The second is outside this delta.

**zh-TW and zh-MO readers**, who also get this file, use 常用問題, 存取, 允許, 應用程式權限 (Taiwan's own Android has the same page name), 線上, 裝置端, 下載 and 帳戶 too. Nothing in the delta is Hong Kong-only vocabulary.

**Settled, not reopened.** The 語法 / 文法 choice from 2026-11-16 is outside this delta.

### Source-side notes

- `values/strings.xml:1333`: the fast-path block's comment still ends "Pending l10n batch." Once this sync lands, that marker is stale for `fast_path_alert_*`.

### Verdict (round 1)

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 1 💬 (`anki_page_description`, 容易→易記). Not checked here: nothing was seen on a device; the widths are `widths.py`'s font measurements on a 360 dp phone at font scale 1, not a running layout; whether AnkiDroid's custom permission shows directly on the 應用程式權限 page or under its 其他權限 group was not checked.

### Disposition (round 1, 2026-12-08)

Applied by the coordinator. The one finding applied byte-exact (💬 `anki_page_description` 易記的內容). Two more changes were carried here from the zh-rCN review, in the Hong Kong forms that review gave: `ask_prompt_system_row_subtitle` now ends 還是透過詞語的解釋按鈕提出的問題。 and the second paragraph of `fast_path_alert_message` begins 有些遊戲播放的音訊，. The appendix note on 新建 (Mainland form, shared with the reviewed `anki_sheet_title_new_card`) is left as noted, no change. Afterwards the analyzer reads missing=0 orphan=0 for the locale, the mechanical check reports 0 problems on the 57 keys, no HARD row of the width check is over, and `:app:processDebugResources` passes. Nothing was looked at on a device.

### Round 2 (2026-12-08), final review after applying round 1

Mechanical layer: `mech.py values-zh-rHK` -> `values-zh-rHK: 0 problems, 0 notes` (57 keys). `widths.py values-zh-rHK` -> `HARD rows over budget: 0`, and no SOFT row is marked `wide`. `git diff` on the locale file (70 lines in, 20 out) shows the 46 new keys at English's anchors and the 11 reworded values replaced in place. The 8 orphans are gone: each name occurs 0 times. Nothing else moved. A script over the 57 values checked three things:
- Every `<xliff:g>` span is identical to today's English. The plural carries English's `other` span, since zh has no `one`.
- `\n\n` occurs once in `fast_path_alert_message`.
- `{word}` is a bare Latin literal.

**No 🛑 issues.**

**Round-1 changes, each checked in place.**
- `anki_page_description` reads …難記的內容會經常複習，易記的內容則很少複習。, byte for byte as round 1 proposed. zh-rCN now has the same 难记 / 易记 pair, so both Chinese files say the sentence one way. It is a paragraph with no line limit.
- `ask_prompt_system_row_subtitle` is the zh-rCN review's Hong Kong text, byte for byte. Under 無論是…還是, all three items are now kinds of 問題. The third uses the row below's own words (點按詞語的解釋按鈕時提出的問題), with 透過 and 詞語 as this file writes them. The subtitle wraps: `Text.PT.RowSubtitle` in `settings_row_nav.xml` has no maxLines, and `AskSettingsActivity.wireNavRow` sets none. So the added length costs nothing.
- `fast_path_alert_message`: the second paragraph is the carried text, byte for byte. The first paragraph and its span are unchanged, and it still names the game (重新開啟遊戲). The title 音訊錄製出錯 still matches the body's 音訊錄製問題.

None of the three changes touches a term that another key shares. The one exception is the subtitle's 詞語的解釋按鈕, which now matches the row under it.

#### Findings

None.

#### Checked

I read all 57 values by screen. Each was read against the English and its comment, the precedent file, its neighbours in this file and zh-rCN's value of the same key (printed side by side). Where a reading depended on the code, I read the call site (`AskSettingsActivity.kt`, `AskPresetEditorView.kt:22`, `AskPreset.kt:77-91`).

- **Ask answer picker.**
  - The title is 選擇由誰回答, and the gear's label is the same text.
  - The message is 你選擇的 AI 會重新回答這個問題。你的設定保持不變。 Its second sentence is `translation_picker_message`'s, and 你選擇的 AI fits a service and a model alike.
  - The headers are 線上 AI 服務 and 裝置端模型, the words of `ask_no_llm_message`.
- **Saved questions.**
  - **The term.** 常用問題 is used in every key that carries "saved question". The list holds the built-in presets and puts recently used ones first (`AskPreset.ordered` / `order`), so "questions you use often" fits. It is not the FAQ word 常見問題.
  - **Labels.** The + button and the add row are both 新增常用問題. The editor is titled 新建常用問題 / 編輯常用問題. The hints are 標題 and 關於擷取到的文字要問的問題 (the file's 擷取到的文字).
  - **Delete alert.** The trash label and the button are 刪除. The title reads 刪除「Grammar breakdown」？ and 刪除「語法解析」？. The body is 這會將此常用問題從「提問」部分移除。: 「提問」 is `section_ask`'s word, and 部分 is a plain word for a section.
- **新建.** I agree with round 1. It is the Mainland UI form, but it is not wrong:
  - every Hong Kong reader understands it;
  - the file's reviewed `anki_sheet_title_new_card` (新建 Anki 卡片) uses it for the other "New X" title.

  Switching to the Hong Kong form is the two-key change round 1 described. I do not raise it again.
- **Ask settings page.**
  - 語言學習 sits over 提問, Anki 抽認卡, Yomitan and 文字轉語音.
  - 提問 is `section_ask`.
  - %d 個常用問題 reads correctly with 0, 1, 3 and 21.
  - 進階 is `voice_service_advanced_header`.
  - The rows are 適用於所有問題的系統提示詞, and 詞語問題 under it. The word row's subtitle is 點按詞語的解釋按鈕時提出的問題。上方的系統提示詞也會隨之傳送，所有問題都是如此。 In that place 詞語問題 reads as the question asked about a word.
- **The four editor titles.**
  - 提問功能的系統提示詞 measures 220 of 244 dp, and 提問功能的詞語問題 198. Both are whole on a 360 dp phone beside 重設.
  - Neither reads as an order to ask, and neither dropped a part of the title.
  - 新建常用問題 and 編輯常用問題 measure 132 dp, against 296 and 232 (228 while typing). Both keep "saved".
- **Prompt editor.**
  - **Reset dialog.** 重設此提示詞？ / 你的修改將被替換為內置提示詞。 uses `llm_prompt_reset`'s verb and the file's 修改 and 內置.
  - **Legend lines.** They are built on their siblings (啟用上下文時的最近幾行文字…; 英文名稱 / 代碼). 讀音 is the pronunciation reading (`anki_content_reading`), and 詞形 is `word_detail_group_forms`.
  - **Fatal line.** It has the ——否則 frame of `llm_prompt_fatal_missing_strings`.
- **Anki page.**
  - **Description.** It is plain enough for someone who has never heard of Anki. 間隔重複 is the term of the retired, reviewed `anki_not_installed_message`.
  - **Row, picker and buttons.** Anki 應用程式 / 選擇 PlayTranslate 儲存卡片的應用程式。 / 下載 kuma3 Anki (120 of 284 dp) / 允許存取 (AOSP zh-HK's 允許, as fetched in round 1).
  - **Denied toast.** 未獲允許存取。你可以在 PlayTranslate 的「應用程式權限」中允許。 echoes the button's words and fits 2 lines.
  - **"Your Anki app".** 你的 Anki 應用程式 is one phrase in all four keys, and those toasts fit 2 lines.
  - **Card too large.** The two keys changed only the span.
  - **Audio offer.** 錄製遊戲音訊？ sits over 錄製音訊 / 取消. The body reuses 最近幾分鐘 and 語音台詞, and 你隨時可以在設定中… is `slow_ocr_prompt_message`'s phrase.
  - **Setup summary.** 將詞語和句子儲存為抽認卡 measures 156 of 216 dp.
- **Audio alert.** The fix comes first: 徹底關閉遊戲, then 重新開啟遊戲. PlayTranslate is 已在執行, a state the reader is in, not a step. Then comes one plain sentence of why, with no audio terms.
- **Yomitan.**
  - 內置詞典 is `dictionary_title_builtin`.
  - The subtitle fills its 2 lines exactly.
  - The two lost-clause keys lost only that clause.
- **Translation services.** The only additions are 和 DeepL and the Bilibili questions sentence.
- **Text-to-speech.** 「服務設定」 byte-matches its row, and 語音 ID, 帳戶 and 新增 are the file's words.
- **One label.** `cd_open_in_app` is 在應用程式中開啟.
- **Against zh-rCN.** Every value keeps zh-rCN's structure, with these Hong Kong swaps:
  - 在线→線上, 设备端→裝置端, 添加→新增, 截取→擷取, 高级→進階, 发送→傳送, 单词→詞語;
  - 音频→音訊, 应用→應用程式, 保存→儲存, 访问→存取, 运行→執行, 连接→連線至, 重置→重設;
  - 文本→文字, 屏幕→螢幕, 账号→帳戶, 打开→開啟, 设置→設定, 通过→透過, “ ”→「」.

  The other departures:
  - the word order of 未獲允許存取;
  - 找不到, and the reworded keys' reviewed Hong Kong text;
  - 本身 for 自身;
  - in the alert, 要解決…問題, 已在執行 and 遊戲啟動前已.

  None of them changes the meaning.
- **Script.**
  - 292 distinct Han characters, all in Big5.
  - None of 啓 説 閲 裏 着 爲 綫 户.
  - No word from the swap table except 新建 (above).
  - 「」 only, no 您, and no ASCII punctuation next to Han.
  - Han/Latin spacing is identical to zh-rCN's in all 57 values.

#### Source-side notes

- `values/strings.xml:1333`: the fast-path block's comment still ends "Pending l10n batch." This is round 1's note, and it still stands.

#### Verdict

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. All three round-1 changes landed byte-exact and broke nothing on their screens. Not checked:
- Nothing was seen on a device.
- The widths are `widths.py`'s font measurements on a 360 dp phone at font scale 1.
- The AOSP wording was not fetched again; this section relies on round 1's fetch.

## Delta review 2026-12-15 (the Anki editor's Sentence header, the Yomitan page's Hanzi headers: 2 new keys, 1 existing key on a new screen)

Mechanical layer: `l10n_diff.py --all` -> `values-zh-rHK missing=0 orphan=0`. `git diff` on the locale file shows exactly two insertions, each at English's anchor: `anki_group_sentence` between `anki_group_notes` and `anki_notes_hint`, and `yomitan_category_hanzi_frequency` between `yomitan_category_kanji_frequency` and `yomitan_category_pitch_accent`. Nothing else moved, and `word_detail_group_hanzi` is unchanged (漢字). A script over the file found: each of the three names exactly once; 1362 names, no duplicates, none that English lacks; the file parses as XML; no unescaped quote or apostrophe in any value. The three values hold no placeholder, markup, quote, Latin letter or ASCII space, so no `<xliff:g>`, escape or Pangu spacing question arises. **No 🛑 issues.**

### Findings

None.

### Clean areas (checked, no findings)

- **`anki_group_sentence` 句子.** Byte-identical to `anki_mode_sentence` 句子, the editor's Sentence-side chip (`WordAnkiReviewBinder.kt:353`) and the Sentence page's title (`WorkspaceSentencePage.kt:69`), as the English comment asks. The Word tab reads 釋義 / 備註 / 句子 / 更多例句 / 截圖 (`WordAnkiReviewBinder.kt:695-725`): five short nouns. 句子 followed by 更多例句 says "the sentence, then more example sentences", which matches the English, where the sentence is the card's first example. 句子 is the file's sentence word in every Anki key (句子卡片, 原文句子, 句子音訊). zh-rCN has the same two characters, so no conversion question.
- **`yomitan_category_hanzi_frequency` 漢字頻率.** It takes `word_detail_group_hanzi`'s 漢字 for the character, as the comment asks. It is byte-identical to `yomitan_category_kanji_frequency`. That is right: Chinese has one word for kanji and hanzi, and `yomitanCategoryTitle` (`YomitanSettingsActivity.kt:58-72`) shows only one of the two keys, chosen by source language. Under a Chinese source the page reads 詞語 / 漢字 / 詞頻 / 漢字頻率 / 音高重音 / 發音.
  - *Judged, not raised:* 詞頻 and 漢字頻率 are not the same shape; the parallel short form would be 字頻. The comment asks for the 漢字 word, and the reviewed `yomitan_category_kanji_frequency` is 漢字頻率, so this key follows both. Both headers are clear. Changing it would be a two-key change.
- **`word_detail_group_hanzi` 漢字 on the new screen.** On the Yomitan page under a Chinese source it heads the imported character dictionaries. 漢字 is the standard Chinese word for Chinese characters, and it reads as "characters" beside 詞語 ("words") above it. `yomitan_category_kanji` is also 漢字, so in this locale the header is the same under every source language. That matches the code's rule that a kanji dictionary imported beside a hanzi one stands under the same header (`YomitanSettingsActivity.kt:50-57`). On the word page (`WordDetailBinder.kt:1421`) it still sits beside 釋義 / 變位 / 變格 / 詞形, as earlier reviews found. English needs two loanwords here; Chinese needs none.
- **Width.** All three are two- to four-character headers in `settings_group_header` (`Text.PT.GroupHeader`, wrap_content). Nothing can clip, and textAllCaps does nothing to Han text.

### Traditional Chinese (Hong Kong) appendix

- **Against zh-rCN.** 句子 is identical. 汉字频率 → 漢字頻率 and 汉字 → 漢字 are glyph conversions only, and no word from the swap table is involved.
- **Script.** 句 子 漢 字 頻 率 are all Traditional and in Big5. None of 啓 説 閲 裏 着 occurs. There is no Latin, so no spacing question.
- **zh-TW and zh-MO readers** say 句子, 漢字 and 頻率 too. Nothing here is Hong Kong-only vocabulary.

### Source-side notes

- `values/strings.xml:4433`: the comment on `yomitan_category_kanji_frequency` does not say that the header becomes `yomitan_category_hanzi_frequency` under a Chinese source. The comment on `yomitan_category_kanji` (4427-4429) gives that note for its own swap. The next key's comment ("The same header while the source language is Chinese") covers it for a translator reading in order, so this is minor.

### Verdict (round 1)

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. Not checked: nothing was seen on a device.

### Round 2 (2026-12-15), final review after applying round 1

Mechanical layer: a script given the folder name `values-zh-rHK` parsed the file as XML and found 1362 names, no duplicates, none missing against English's translatable set and none that English lacks. Each of the three keys occurs once. None holds a placeholder, tag, quote, Latin letter or space, so there is no `<xliff:g>`, escape or Pangu spacing question. `git diff` on the locale file shows only the two insertions, at English's anchors and at the same places as in zh-rCN's diff. `word_detail_group_hanzi` is untouched (漢字). No 啓 説 閲 裏 着 爲 綫 户 anywhere in the file, and no “ ”. **No 🛑 issues.**

#### Findings

None.

#### Checked

- **`anki_group_sentence` 句子.** It is the same word as `anki_mode_sentence` 句子, as its comment asks. That chip sits beside 詞語 (`WordAnkiReviewBinder.kt:353`, `TranslationResultActivity.kt:475`, `WorkspaceLookupPage.kt:145`). The header is built by `ankiGroupHeader` (`WordAnkiReviewBinder.kt:723`). The Word side reads 釋義 / 備註 / 句子 / 更多例句 / 截圖. 句子 then 更多例句 says the same as English, where the sentence is the card's first example. 句子 is the file's word in the other Anki keys too (句子卡片, 原文句子, 句子音訊). `Text.PT.GroupHeader`'s textAllCaps does nothing to Han text.
- **`yomitan_category_hanzi_frequency` 漢字頻率.** It uses `word_detail_group_hanzi`'s 漢字, as its comment asks, and matches `yomitan_category_kanji_frequency`. `yomitanCategoryTitle` shows only one of the pair, chosen by source language. Under a Chinese source the page reads 詞語 / 漢字 / 詞頻 / 漢字頻率 / 音高重音 / 發音. 頻率 is the ordinary word in Hong Kong and Taiwan.
- **`word_detail_group_hanzi` 漢字 on both screens.** On the Yomitan page it heads the character dictionaries and reads as "characters" beside 詞語. It is the same as `yomitan_category_kanji`, so the header does not change with the source language. That fits the code's rule that every character dictionary stands under one header (`YomitanSettingsActivity.kt:47-57`). On the word page (`WordDetailBinder.kt:1421`) it reads 漢字 with the suffix 3 個字, among 釋義 / 變位 / 變格 / 詞形.
- **The two extended English comments.** `anki_mode_sentence` is now also the workspace Sentence page's title (`WorkspaceSentencePage.kt:69`) and the word of `anki_group_sentence`. 句子 fits as a page title for a sentence and its translation, and it is that word. `yomitan_category_kanji_frequency` now names its Chinese-source twin, and the twin is the same text, 漢字頻率. Both locale strings agree with the comments as written now.
- **Against zh-rCN.** 句子 is the same. 汉字频率 → 漢字頻率 and 汉字 → 漢字 are glyph conversions only. No swap-table word is involved, and zh-TW and zh-MO readers use the same words.
- **Round 1.** I agree with every point. That includes leaving 字頻 unraised: the comment asks for the 漢字 word, and the reviewed kanji key is 漢字頻率. One update: round 1's source-side note (that `yomitan_category_kanji_frequency`'s comment did not name its twin) is now dealt with. The comment, at `values/strings.xml:4435-4438`, names `yomitan_category_hanzi_frequency`.

**PASS**: 0 🛑 / 0 ❌ / 0 ⚠️ / 0 💬. Not checked: nothing was seen on a device.

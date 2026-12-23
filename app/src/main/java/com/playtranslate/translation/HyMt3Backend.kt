package com.playtranslate.translation

import android.content.Context
import com.playtranslate.R
import com.playtranslate.translation.hymt.HyMt3Model
import com.playtranslate.translation.llm.OnDeviceLlmBackend
import com.playtranslate.translation.llm.PromptStyle
import com.playtranslate.translation.llm.StatusStringIds

/**
 * MNN-backed Tencent **Hy-MT3 1.8B** — the translation-specialist on-device
 * tier, replacing [HyMt2Backend]. Same MNN runtime (`:mnn` Gradle module) as
 * every other on-device LLM, and the same prompt envelope as the two Hunyuan
 * generations before it: Hy-MT3's `chat_template.jinja` is identical to
 * Hy-MT2's, its `tokenizer.json` is byte-identical, and its model card's
 * default translation prompt is word for word the same, so this backend
 * reuses [PromptStyle.HyMtChat] and
 * [com.playtranslate.translation.hymt.HyMtChatTemplate] unchanged.
 *
 * **What it is.** Retrained weights in Hy-MT2's skeleton: `config.json`
 * differs from Hy-MT2-1.8B's only in `transformers_version`
 * (`hunyuan_v1_dense`, hidden 2048, 32 layers, tied embeddings), so at the
 * same 4-bit block-64 quantization disk and RAM are Hy-MT2's. Apache-2.0, as
 * Hy-MT2: no region gate, no legal attestation. Its card lists 102 languages,
 * among them the seven app source languages Hy-MT2's card leaves out
 * (Swedish, Danish, Norwegian, Finnish, Hungarian, Romanian, Catalan);
 * neither backend has a language gate.
 *
 * **Why it needed its own export.** No MNN conversion of Hy-MT3 existed, so
 * the bundle is the app's own (see
 * [com.playtranslate.translation.hymt.HyMt3Model]), made with the exporter of
 * the MNN version the app runs (3.6.2). Its graph is that exporter's fused
 * form, which the 3.5.0 runtime the app ran before refuses to load (tried on
 * the Mac harness: `Llm::load()` returns false). This tier arrived together
 * with the MNN 3.6.2 runtime for that reason.
 *
 * Slots into the waterfall at [PRIORITY] = 24, directly below
 * [GemmaE2BMnnBackend] (23) and directly above [HyMt2Backend] (25). Gemma
 * moved 24 -> 23 to open this slot, as it moved 25 -> 24 for Hy-MT2: every
 * relative order in the offline band is unchanged, so a user who keeps Hy-MT2
 * and never installs Hy-MT3 sees exactly the routing they had before, while a
 * user with both installed gets Hy-MT3. Ask takes the same plain order.
 *
 * Catalog entry: `engine-hy-mt3-1-8b-mnn` in
 * `app/src/main/assets/langpack_catalog.json` (MultiFile).
 *
 * **Memory floors and star ratings are Hy-MT2's**, carried over because the
 * tensor shapes are identical. Neither was set from a measurement of this
 * model.
 *
 * **Measured since** (AYN Thor, 2026-12-22, the 500 Persona 5 lines, Japanese
 * to English, run from the shell beside the app on the 3.6.2 runtime;
 * `docs/offline-engines-2026-12-results.md`): decode speed is Hy-MT2's (36.5
 * against 36.7 tokens/s, median 446 against 452 ms a line). A blind judge
 * scoring each line out of 15 put it at 12.44 against Hy-MT2's 12.29 (+0.15,
 * 95% interval -0.06 to +0.35) and Gemma 4 E2B's 12.52 (-0.08, -0.30 to
 * +0.13): not shown better or worse than either. Hy-MT2's retirement rests on
 * that. Other language pairs and Ask answers were not judged.
 */
class HyMt3Backend(
    context: Context,
    enabledProvider: () -> Boolean,
) : OnDeviceLlmBackend(context, enabledProvider) {

    override val id: BackendId = "hymt3_mnn"
    override val displayName: String = context.getString(R.string.hymt3_display_name)
    override val priority: Int = PRIORITY
    override val qualityStars: StarRating = 3.5f
    override val speedStars: StarRating = 3.0f
    override val modelHelper = HyMt3Model
    override val promptStyle = PromptStyle.HyMtChat

    /** Hy-MT2's floor, itself carried from the 1.5 spike's ~2.07 GB peak
     *  resident measurement (same tensor shapes, same quantization): a 2.5 GB
     *  per-call floor leaves ~400 MB above the steady-state working set for
     *  prefill activations and decode buffers. */
    override val availMemFloorBytes: Long = 2_500_000_000L

    /** Device-level gate: 5 GB total RAM minimum, as for Hy-MT2 and 1.5. */
    override val totalMemFloorBytes: Long = 5_000_000_000L

    override val statusStringIds = StatusStringIds(
        notDownloaded = R.string.hymt3_status_not_downloaded,
        disabled = R.string.hymt3_status_downloaded_disabled,
        ready = R.string.hymt3_status_ready,
    )

    companion object {
        /** Specialist-translator slot: below [GemmaE2BMnnBackend.PRIORITY]
         *  (23) and above the retired [HyMt2Backend.PRIORITY] (25). */
        const val PRIORITY = 24
    }
}

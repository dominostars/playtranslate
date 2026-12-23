package com.playtranslate.translation.hymt

/**
 * The MNN-format Tencent **Hy-MT3 1.8B** model, the successor to
 * [HyMt2Model]. Install mechanics are [HyMtMnnModel]'s.
 *
 * Catalog entry: `engine-hy-mt3-1-8b-mnn`. The files are the app's own export
 * of `tencent/Hy-MT3-1.8B` (MNN's `llmexport` at the runtime's version, 4-bit
 * weights in blocks of 64), hosted at `playtranslate/hy-mt3-1.8b-mnn` on
 * Hugging Face: no MNN conversion of this model existed to re-host.
 *
 * **License**: Apache-2.0 (`LICENSE.txt` in `tencent/Hy-MT3-1.8B`, which adds
 * that it "does not impose any additional restrictions"). No region gate and
 * no legal attestation, as for Hy-MT2.
 *
 * **Tokenizer file**: `tokenizer.mtok`, named by the bundle's own
 * `config.json`.
 */
object HyMt3Model : HyMtMnnModel(
    catalogKey = "engine-hy-mt3-1-8b-mnn",
    // Its own folder: a Hy-MT2 a user keeps stays installed beside it.
    dirName = "hy-mt3-1-8b-mnn",
)

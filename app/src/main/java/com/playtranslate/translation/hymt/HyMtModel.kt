package com.playtranslate.translation.hymt

/**
 * The MNN-format Tencent Hunyuan-MT 1.5 1.8B model: retired, kept working
 * for whoever still has it. Install mechanics are [HyMtMnnModel]'s.
 *
 * Catalog entry: `engine-hunyuan-mt1-5-1-8b-mnn` in
 * `app/src/main/assets/langpack_catalog.json`. Its files are wangjazz's
 * Hugging Face conversion, fetched file by file at the user's request and
 * never re-hosted as a bundle of ours: that keeps the "user agent" liability
 * posture under the Tencent HY Community License.
 *
 * **License**: Tencent HY Community License, whose "Territory" excludes the
 * EU, the UK and South Korea. The gates are
 * [com.playtranslate.region.RegionPolicy] (the row hidden, the backend
 * refused) and the legal attestation before a download
 * ([com.playtranslate.ui.OfflineModelInstallController]). The model file
 * itself does not behave differently by region.
 *
 * **Tokenizer file**: the legacy `tokenizer.txt`.
 */
object HyMtModel : HyMtMnnModel(
    catalogKey = "engine-hunyuan-mt1-5-1-8b-mnn",
    dirName = "hunyuan-mt1-5-1-8b-mnn",
)

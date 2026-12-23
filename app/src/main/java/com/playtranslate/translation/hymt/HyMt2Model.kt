package com.playtranslate.translation.hymt

/**
 * The MNN-format Tencent **Hy-MT2 1.8B** model, the successor to [HyMtModel]
 * (Hunyuan-MT 1.5) and the predecessor of [HyMt3Model]. Install mechanics are
 * [HyMtMnnModel]'s.
 *
 * Catalog entry: `engine-hy-mt2-1-8b-mnn`.
 *
 * **License**: Apache-2.0 (`LICENSE.txt` in `tencent/Hy-MT2-1.8B` is the plain
 * Apache text — no Territory clause, unlike the Tencent HY Community License
 * that governs 1.5). So this tier carries **no region gate and no legal
 * attestation**: [com.playtranslate.region.RegionPolicy] is not consulted
 * anywhere on this path, and the model is offered in the EU/UK/KR like any
 * other Apache tier.
 *
 * **Tokenizer file**: `tokenizer.mtok` (the newer MNN tokenizer container),
 * not 1.5's legacy `tokenizer.txt`. The name is carried in the bundle's own
 * `config.json` (`tokenizer_file`), so nothing here hard-codes it.
 */
object HyMt2Model : HyMtMnnModel(
    catalogKey = "engine-hy-mt2-1-8b-mnn",
    // Distinct from 1.5's folder, so a user who keeps the retired 1.5 model
    // keeps a working install of it side by side with this one.
    dirName = "hy-mt2-1-8b-mnn",
)

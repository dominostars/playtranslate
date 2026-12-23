#!/usr/bin/env python3
"""Turns an llmexport output folder into what gets hosted and what the
catalog says about it.

  python3 scripts/mnn-host/package_bundle.py --export <llmexport dst> --source <HF model folder> \
      --repo playtranslate/hy-mt3-1.8b-mnn --base-model tencent/Hy-MT3-1.8B --name "Hy-MT3 1.8B" \
      --recipe "--quant_bit 4 --quant_block 64" --mnn-version 3.6.2 --dest <upload folder>

Writes into --dest the files a Hugging Face model repo of ours holds:
  - the five runtime files (config.json, llm_config.json, llm.mnn,
    llm.mnn.weight, tokenizer.mtok), copied byte for byte;
  - LICENSE.txt, copied byte for byte from the base model's folder;
  - README.md crediting the base model and stating how the export was made;
  - .gitattributes: Hugging Face's default rules plus `*.mnn`, `*.weight`
    and `*.mtok`.
and prints the catalog's `files` list for the entry (URLs minted through
pack_urls.model_url, sizes and SHA-256 of the files in --dest), with their
total, to paste into app/src/main/assets/langpack_catalog.json.

Nothing is uploaded. To upload (the `hf` CLI, logged in):

  hf upload <owner>/<repo> <dest>/.gitattributes .gitattributes --repo-type model
  hf upload <owner>/<repo> <dest> . --repo-type model

The rules file goes FIRST and on its own. The Hub decides which files go to
large-file storage from the rules already in the repo, a new repo's default
rules do not name `*.mtok`, and a commit that carries the tokenizer as a plain
binary is rejected whole ("Your push was rejected because it contains binary
files ... tokenizer.mtok"), after the 1 GB weight file has been sent.

Then add the repo's line to the website's `_redirects`, and hold the live URLs
to this list with verify_catalog_urls.py.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import shutil
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))
import pack_urls  # noqa: E402

RUNTIME_FILES = ("config.json", "llm.mnn", "llm.mnn.weight", "tokenizer.mtok", "llm_config.json")

# Hugging Face's default rules for a new model repo, then the three for the
# files MNN bundles hold. The same file the Hy-MT2 and Hy-MT3 repos carry.
GITATTRIBUTES = """*.7z filter=lfs diff=lfs merge=lfs -text
*.arrow filter=lfs diff=lfs merge=lfs -text
*.bin filter=lfs diff=lfs merge=lfs -text
*.bz2 filter=lfs diff=lfs merge=lfs -text
*.ckpt filter=lfs diff=lfs merge=lfs -text
*.ftz filter=lfs diff=lfs merge=lfs -text
*.gz filter=lfs diff=lfs merge=lfs -text
*.h5 filter=lfs diff=lfs merge=lfs -text
*.joblib filter=lfs diff=lfs merge=lfs -text
*.lfs.* filter=lfs diff=lfs merge=lfs -text
*.mlmodel filter=lfs diff=lfs merge=lfs -text
*.model filter=lfs diff=lfs merge=lfs -text
*.msgpack filter=lfs diff=lfs merge=lfs -text
*.npy filter=lfs diff=lfs merge=lfs -text
*.npz filter=lfs diff=lfs merge=lfs -text
*.onnx filter=lfs diff=lfs merge=lfs -text
*.ot filter=lfs diff=lfs merge=lfs -text
*.parquet filter=lfs diff=lfs merge=lfs -text
*.pb filter=lfs diff=lfs merge=lfs -text
*.pickle filter=lfs diff=lfs merge=lfs -text
*.pkl filter=lfs diff=lfs merge=lfs -text
*.pt filter=lfs diff=lfs merge=lfs -text
*.pth filter=lfs diff=lfs merge=lfs -text
*.rar filter=lfs diff=lfs merge=lfs -text
*.safetensors filter=lfs diff=lfs merge=lfs -text
saved_model/**/* filter=lfs diff=lfs merge=lfs -text
*.tar.* filter=lfs diff=lfs merge=lfs -text
*.tar filter=lfs diff=lfs merge=lfs -text
*.tflite filter=lfs diff=lfs merge=lfs -text
*.tgz filter=lfs diff=lfs merge=lfs -text
*.wasm filter=lfs diff=lfs merge=lfs -text
*.xz filter=lfs diff=lfs merge=lfs -text
*.zip filter=lfs diff=lfs merge=lfs -text
*.zst filter=lfs diff=lfs merge=lfs -text
*tfevents* filter=lfs diff=lfs merge=lfs -text
*.mnn filter=lfs diff=lfs merge=lfs -text
*.mtok filter=lfs diff=lfs merge=lfs -text
*.weight filter=lfs diff=lfs merge=lfs -text
"""

README = """---
license: apache-2.0
base_model: {base_model}
tags:
  - mnn
  - translation
---

# {name} (MNN)

Tencent's [{base_short}](https://huggingface.co/{base_model}) translation
model in Alibaba [MNN](https://github.com/alibaba/MNN) format, 4-bit weights,
quantization block 64. Exported for [PlayTranslate](https://github.com/dominostars/playtranslate)'s
offline model catalog.

| file | purpose |
|---|---|
| `config.json` | runtime config read by `Llm::createLLM` |
| `llm_config.json` | model + chat-template metadata |
| `llm.mnn` | graph |
| `llm.mnn.weight` | 4-bit weights |
| `tokenizer.mtok` | tokenizer |

## How it was made

MNN {mnn_version}'s `llmexport` (`transformers/llm/export/llmexport.py`), converting
through the `MNN=={mnn_version}` Python package:

```
python llmexport.py --path {base_model} --export mnn {recipe}
```

It needs the MNN {mnn_version} runtime or a newer one: the export is that version's
fused graph, and the 3.5.0 runtime fails to load it.

## Attribution

- Base model: {base_short}, © Tencent, Apache License 2.0 (see `LICENSE.txt`,
  copied verbatim from the base model repository).
- MNN itself is Apache 2.0, © Alibaba.

No weights were retrained or fine-tuned here; the export quantized them to 4 bits.
"""


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with open(path, "rb") as f:
        while chunk := f.read(1 << 20):
            digest.update(chunk)
    return digest.hexdigest()


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--export", required=True, help="llmexport's --dst_path")
    parser.add_argument("--source", required=True, help="the base model's Hugging Face folder (for LICENSE.txt)")
    parser.add_argument("--repo", required=True, help="owner/name of the Hugging Face repo that will host it")
    parser.add_argument("--base-model", required=True, help="owner/name of the base model")
    parser.add_argument("--name", required=True, help='display name, e.g. "Hy-MT3 1.8B"')
    parser.add_argument("--recipe", required=True, help="the llmexport options that matter, as typed")
    parser.add_argument("--mnn-version", required=True)
    parser.add_argument("--dest", required=True)
    args = parser.parse_args()

    export, source, dest = Path(args.export), Path(args.source), Path(args.dest)
    missing = [name for name in RUNTIME_FILES if not (export / name).is_file()]
    if missing:
        raise SystemExit(f"{export} lacks {', '.join(missing)}")
    if not (source / "LICENSE.txt").is_file():
        raise SystemExit(f"{source} has no LICENSE.txt")
    dest.mkdir(parents=True, exist_ok=True)
    for name in RUNTIME_FILES:
        shutil.copyfile(export / name, dest / name)
    shutil.copyfile(source / "LICENSE.txt", dest / "LICENSE.txt")
    (dest / ".gitattributes").write_text(GITATTRIBUTES, encoding="utf-8")
    (dest / "README.md").write_text(README.format(
        base_model=args.base_model, base_short=args.base_model.split("/", 1)[1], name=args.name,
        mnn_version=args.mnn_version, recipe=args.recipe,
    ), encoding="utf-8")

    owner, repo = args.repo.split("/", 1)
    files = [
        {
            "path": name,
            "url": pack_urls.model_url(owner, repo, name),
            "size": (dest / name).stat().st_size,
            "sha256": sha256(dest / name),
        }
        for name in RUNTIME_FILES
    ]
    print(json.dumps({"size": sum(f["size"] for f in files), "files": files}, indent=2))
    return 0


if __name__ == "__main__":
    sys.exit(main())

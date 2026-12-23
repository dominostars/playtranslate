#!/usr/bin/env python3
"""Runs a model's ORIGINAL weights (Hugging Face, through transformers) on the
app's prompts, as the reference a quantized MNN export is held against.

  <venv>/bin/python scripts/mnn-host/reference_hf.py --model ~/playtranslate/mnn-host-work/hf/Hy-MT3-1.8B \
      --prompts ~/playtranslate/mnn-host-work/prompts/translate_hymt.jsonl --out out/hymt3.reference.jsonl

Each prompt is the dump's system block followed by its user block, tokenized
as written: the blocks already carry the model's own markers, the way the app
feeds them to MNN with `use_template: false`. Decoding is greedy with no
repetition penalty, the app's decoding, whatever the model's
generation_config.json suggests.

The output has the shape of an `mnn_host chat` output (id, text, status,
generated_tokens), so compare.py and flags.py read it. Resumable: ids already
in --out are skipped.

Needs torch and transformers; run it with the export venv's Python.
"""
from __future__ import annotations

import argparse
import json
import sys
import time
from pathlib import Path


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--model", required=True, help="a local Hugging Face model folder")
    parser.add_argument("--prompts", required=True)
    parser.add_argument("--out", required=True)
    parser.add_argument("--device", default="cpu", help="cpu or mps")
    parser.add_argument("--dtype", default="float32", choices=("float32", "float16", "bfloat16"))
    parser.add_argument("--limit", type=int, default=0)
    args = parser.parse_args()

    import torch
    from transformers import AutoModelForCausalLM, AutoTokenizer

    prompts = [json.loads(line) for line in open(args.prompts, encoding="utf-8") if line.strip()]
    if args.limit:
        prompts = prompts[:args.limit]
    out_path = Path(args.out)
    done = set()
    if out_path.exists():
        done = {json.loads(line)["id"] for line in open(out_path, encoding="utf-8") if line.strip()}

    tokenizer = AutoTokenizer.from_pretrained(args.model)
    model = AutoModelForCausalLM.from_pretrained(args.model, torch_dtype=getattr(torch, args.dtype))
    model.to(args.device).eval()
    eos = model.generation_config.eos_token_id
    print(f"reference: {args.model} on {args.device} as {args.dtype}, eos {eos}, "
          f"{len(prompts) - len(done)} of {len(prompts)} prompts to run", file=sys.stderr)

    started = time.time()
    with open(out_path, "a", encoding="utf-8") as out, torch.no_grad():
        for n, prompt in enumerate(prompts):
            if prompt["id"] in done:
                continue
            # The blocks hold the special markers as text; the tokenizer maps
            # them to their ids, and must add none of its own.
            ids = tokenizer(prompt["system"] + prompt["user"], add_special_tokens=False, return_tensors="pt").input_ids
            generated = model.generate(
                ids.to(args.device),
                max_new_tokens=prompt["max_new_tokens"],
                do_sample=False,
                temperature=None,
                top_p=None,
                top_k=None,
                repetition_penalty=1.0,
                eos_token_id=eos,
                pad_token_id=model.generation_config.pad_token_id,
            )[0][ids.shape[1]:].tolist()
            stopped = bool(generated) and generated[-1] == eos
            text = tokenizer.decode(generated[:-1] if stopped else generated, skip_special_tokens=True)
            out.write(json.dumps({
                "id": prompt["id"],
                "text": text,
                "status": "NORMAL_FINISHED" if stopped else "MAX_TOKENS_FINISHED",
                "prefill_ok": True,
                "prompt_tokens": int(ids.shape[1]),
                "generated_tokens": len(generated),
            }, ensure_ascii=False) + "\n")
            out.flush()
            if (n + 1) % 25 == 0:
                print(f"  {n + 1}/{len(prompts)}  {time.time() - started:.0f} s", file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main())

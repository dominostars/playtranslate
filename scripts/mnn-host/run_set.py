#!/usr/bin/env python3
"""Runs the shipped on-device LLM bundles through one mnn_host build.

  python3 scripts/mnn-host/run_set.py --host ~/playtranslate/mnn-host-work/build-3.5.0/mnn_host --tag 3.5.0
  python3 scripts/mnn-host/run_set.py --host .../build-3.6.2/mnn_host --tag 3.6.2 --kinds reuse,ask,noreuse,unarmed,mmap

Each model runs on the prompts MnnPromptDumpTest wrote for its prompt style,
and each run's output goes to <work>/out/<tag>/<model>.<kind>.jsonl:

  reuse    the 500 translations, the app's flow (system block kept, rewound each line)
  ask      the Ask questions, the app's flow
  noreuse  the 500 translations with a fresh context per line (Qwen 3.5 only:
           the reference its mixed attention is checked against)
  unarmed  the app's flow with the linear-attention snapshot left unarmed
           (Qwen 3.5 only; on MNN 3.6.2 this is upstream's own replay)
  mmap     the first 100 translations with the weights mapped from a fresh
           cache folder (cold), then again from the same folder (warm)

Bundles are fetched on first use (fetch_bundle.py). A run that already has
its output file is skipped; delete the file to run it again.

Hy-MT3's bundle loads on MNN 3.6.2 and later only: on an older build its runs
print FAILED and the script exits 1, so leave it out there with --models.
"""
from __future__ import annotations

import argparse
import shutil
import subprocess
import sys
import time
from pathlib import Path

import mnnhost

# model name -> (catalog key, prompt style name of the dump files)
MODELS = {
    "qwen35": ("engine-qwen-3-5-2b-mnn", "qwen35"),
    "gemma4": ("engine-gemma-4-e2b-mnn", "gemma4"),
    # In the 3.6.2 exporter's graph format: a runtime older than 3.6.2 does
    # not load it, and its runs there are reported FAILED.
    "hymt3": ("engine-hy-mt3-1-8b-mnn", "hymt"),
    "hymt2": ("engine-hy-mt2-1-8b-mnn", "hymt"),
    "qwen25": ("engine-qwen-1-5b-mnn", "qwen25"),
    "hymt15": ("engine-hunyuan-mt1-5-1-8b-mnn", "hymt"),
}
MIXED_ATTENTION = ("qwen35",)
MMAP_LINES = 100


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--host", required=True, help="the mnn_host binary to run")
    parser.add_argument("--tag", required=True, help="names the output folder, e.g. the runtime's version")
    parser.add_argument("--models", default=",".join(MODELS), help="comma-separated, default all")
    parser.add_argument("--kinds", default="reuse,ask,noreuse", help="comma-separated run kinds")
    parser.add_argument("--bundle", action="append", default=[],
                        help="NAME=STYLE=DIR: an extra model that is not in the catalog (a new export)")
    args = parser.parse_args()

    models = {name: MODELS[name] for name in args.models.split(",") if name}
    extra_dirs = {}
    for spec in args.bundle:
        name, style, folder = spec.split("=", 2)
        models[name] = (None, style)
        extra_dirs[name] = Path(folder)
    kinds = args.kinds.split(",")
    prompts = mnnhost.WORK_DIR / "prompts"
    out_dir = mnnhost.WORK_DIR / "out" / args.tag
    out_dir.mkdir(parents=True, exist_ok=True)

    def chat(model_dir: Path, prompt_file: Path, out: Path, *extra: str) -> None:
        if out.exists():
            print(f"  {out.name}: present")
            return
        partial = out.with_name(out.name + ".partial")
        started = time.time()
        done = subprocess.run(
            [args.host, "chat", "--model", str(model_dir), "--prompts", str(prompt_file), "--out", str(partial), *extra],
            capture_output=True, text=True,
        )
        if done.returncode != 0:
            print(f"  {out.name}: FAILED\n    " + "\n    ".join(done.stderr.strip().splitlines()[-5:]))
            failures.append(out.name)
            return
        # One line per prompt, or the run is not what its name says (a full
        # disk has cut one short with a clean exit).
        expected = len(mnnhost.read_jsonl(prompt_file))
        if "--limit" in extra:
            expected = min(expected, int(extra[extra.index("--limit") + 1]))
        written = len(mnnhost.read_jsonl(partial))
        if written != expected:
            print(f"  {out.name}: FAILED: {written} lines written for {expected} prompts")
            failures.append(out.name)
            return
        partial.rename(out)
        print(f"  {out.name}: {time.time() - started:.0f} s")

    failures: list[str] = []
    for name, (key, style) in models.items():
        if key:
            subprocess.run([sys.executable, str(Path(__file__).with_name("fetch_bundle.py")), key],
                           check=True, stdout=subprocess.DEVNULL)
            model_dir = mnnhost.WORK_DIR / "bundles" / key
        else:
            model_dir = extra_dirs[name]
        translate = prompts / f"translate_{style}.jsonl"
        print(name)
        if "reuse" in kinds:
            chat(model_dir, translate, out_dir / f"{name}.reuse.jsonl")
        if "ask" in kinds:
            chat(model_dir, prompts / f"ask_{style}.jsonl", out_dir / f"{name}.ask.jsonl")
        if "noreuse" in kinds and name in MIXED_ATTENTION:
            chat(model_dir, translate, out_dir / f"{name}.noreuse.jsonl", "--mode", "noreuse")
        if "unarmed" in kinds and name in MIXED_ATTENTION:
            chat(model_dir, translate, out_dir / f"{name}.unarmed.jsonl", "--no-snapshot")
        if "mmap" in kinds:
            cache = out_dir / f"{name}.mmap-cache"
            if not (out_dir / f"{name}.mmap-warm.jsonl").exists():
                shutil.rmtree(cache, ignore_errors=True)
                (out_dir / f"{name}.mmap-cold.jsonl").unlink(missing_ok=True)
                cache.mkdir()
            limit = ("--limit", str(MMAP_LINES), "--mmap-dir", str(cache))
            chat(model_dir, translate, out_dir / f"{name}.mmap-cold.jsonl", *limit)
            chat(model_dir, translate, out_dir / f"{name}.mmap-warm.jsonl", *limit)
            shutil.rmtree(cache, ignore_errors=True)
    if failures:
        print(f"FAILED: {', '.join(failures)}")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())

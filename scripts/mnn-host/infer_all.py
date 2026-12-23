#!/usr/bin/env python3
"""Runs every fixed-graph MNN model the app ships through one mnn_host build
and keeps each model's output tensors, to compare two MNN runtimes.

  python3 scripts/mnn-host/infer_all.py --host ~/playtranslate/mnn-host-work/build-3.5.0/mnn_host --out out/infer-3.5.0
  python3 scripts/mnn-host/compare_tensors.py out/infer-3.5.0 out/infer-3.6.2

The models are the ones MnnInterpreter and MnnModule load in the app: the
Meiki detector and two recognizers, the MangaOCR encoder and decoder, the
PaddleOCR detector and its six recognizer packs (each at the two precisions
the app's fast and accurate tiers use), and the Silero voice model. Inputs
have the shapes the app feeds (the constants named beside each below) and
seeded values, the same on every run: this checks that a runtime loads each
graph and computes what the other computes, not that OCR reads text. Reading
text is checked on a device.

Models come from the app's assets and, for the downloadable packs, from the
catalog URLs (fetch_bundle.py).
"""
from __future__ import annotations

import argparse
import subprocess
import sys
from dataclasses import dataclass, field
from pathlib import Path

import mnnhost

ROOT = Path(__file__).resolve().parent.parent.parent
ASSETS = ROOT / "app" / "src" / "main" / "assets"
BUNDLES = mnnhost.WORK_DIR / "bundles"
PADDLE_REC_PACKS = ("unified", "korean", "arabic", "cyrillic", "devanagari", "thai")


@dataclass
class Run:
    name: str
    model: Path
    inputs: list[str]
    precision: int = 0
    pack: str | None = None  # catalog key to fetch the model from, when not an asset
    module_outputs: list[str] = field(default_factory=list)  # non-empty: the Module API path


def runs() -> list[Run]:
    meiki = BUNDLES / "meiki-ja"
    manga = BUNDLES / "manga-ocr-ja"
    out = [
        # MeikiSession: DET_W x DET_H = 960 x 544; REC_H 960 x 32; REC_V 32 x 480.
        Run("meiki-det", meiki / "det.mnn", pack="meiki-ja",
            inputs=["images:float:1x3x544x960", "orig_target_sizes:int32:1x2:values=960,544"]),
        Run("meiki-rec-horizontal", meiki / "rec_horizontal.mnn", pack="meiki-ja",
            inputs=["images:float:1x3x32x960", "orig_target_sizes:int32:1x2:values=960,32"]),
        Run("meiki-rec-vertical", meiki / "rec_vertical.mnn", pack="meiki-ja",
            inputs=["images:float:1x3x480x32", "orig_target_sizes:int32:1x2:values=32,480"]),
        # MangaOcrSession: IMG 224; ENC_SEQ 197 x ENC_DIM 192; START token 2.
        Run("manga-encoder", manga / "encoder.mnn", pack="manga-ocr-ja", inputs=["-:float:1x3x224x224"]),
        Run("manga-decoder", manga / "decoder.mnn", pack="manga-ocr-ja",
            inputs=["input_ids:int32:1x4:values=2,100,200,300", "encoder_hidden_states:float:1x197x192"]),
        # SileroVad: CONTEXT 64 + CHUNK 512 samples, state 2x1x128, 16 kHz.
        Run("silero-vad", ASSETS / "vad" / "silero_vad_16k.mnn",
            inputs=["input:float:1x576", "state:float:2x1x128:const=0", "sr:int32:scalar:const=16000"],
            module_outputs=["output", "stateN"]),
    ]
    # PaddleOcrSession: the detector takes sides that are multiples of 32, the
    # recognizer REC_HEIGHT 48 and a variable width. PaddleOcrBridge's fast
    # tier runs both at precision 2 (low), its accurate tier at 0.
    for precision in (0, 2):
        out.append(Run(f"paddle-det-p{precision}", ASSETS / "ocr" / "paddle_det.mnn",
                       inputs=["-:float:1x3x544x960"], precision=precision))
        for pack in PADDLE_REC_PACKS:
            key = f"paddle-rec-{pack}"
            out.append(Run(f"{key}-p{precision}", BUNDLES / key / "rec.mnn", pack=key,
                           inputs=["-:float:1x3x48x320"], precision=precision))
    return out


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--host", required=True, help="the mnn_host binary to run")
    parser.add_argument("--out", required=True, help="folder for the outputs, one subfolder per model")
    args = parser.parse_args()

    fetched: set[str] = set()
    failures = []
    for run in runs():
        if run.pack and run.pack not in fetched:
            subprocess.run([sys.executable, str(Path(__file__).with_name("fetch_bundle.py")), run.pack],
                           check=True, stdout=subprocess.DEVNULL)
            fetched.add(run.pack)
        out_dir = Path(args.out) / run.name
        out_dir.mkdir(parents=True, exist_ok=True)
        command = [args.host, "infer", "--model", str(run.model), "--out", str(out_dir),
                   "--precision", str(run.precision)]
        for spec in run.inputs:
            command += ["--input", spec]
        if run.module_outputs:
            command += ["--module", "--outputs", ",".join(run.module_outputs)]
        done = subprocess.run(command, capture_output=True, text=True)
        tensors = len(mnnhost.read_jsonl(out_dir / "outputs.jsonl")) if done.returncode == 0 else 0
        print(f"{'ok  ' if done.returncode == 0 else 'FAIL'} {run.name}: {tensors} output tensors")
        if done.returncode != 0:
            failures.append(run.name)
            print("     " + (done.stderr.strip().splitlines() or ["no message"])[-1])
    print(f"{len(runs()) - len(failures)} of {len(runs())} models ran")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())

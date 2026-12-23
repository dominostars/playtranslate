#!/usr/bin/env python3
"""Summarises how fast an on-device model ran: from a harness output, or from
a device's logcat.

  python3 scripts/mnn-host/timing.py OUT.jsonl
  python3 scripts/mnn-host/timing.py --logcat thor-hymt2.txt

Decode speed is tokens per second over all generations (total generated
tokens over total decode time), which does not move with how long the
outputs happen to be; the per-line wall time does, so compare it only between
runs of the same lines.

From a logcat, the lines read are the two the app writes per generation:
  mnn-chat:      MNN-TIMING tokens: prompt=.. prefill=..ms generated=.. decode=..ms
  MnnTranslator: MNN-TIMING inference: firstAfterLoad=.. style=.. elapsed=..ms chars=..
and its load line (MNN-TIMING load: mmap=.. cache=.. total=..ms). Save one
logcat per model: the tokens line does not name the model that wrote it.
"""
from __future__ import annotations

import argparse
import re
import sys

import mnnhost

TOKENS = re.compile(r"MNN-TIMING tokens: prompt=(\d+) prefill=(\d+)ms generated=(\d+) decode=(\d+)ms")
INFERENCE = re.compile(r"MNN-TIMING inference: firstAfterLoad=(\w+) style=(\S+) elapsed=(\d+)ms chars=(\d+)")
LOAD = re.compile(r"MNN-TIMING load: mmap=(\w+) cache=(\w+) createLLM=(\d+)ms prepare=(\d+)ms total=(\d+)ms")


def report(prompt_tokens, prefill_ms, generated, decode_ms, wall_ms) -> None:
    n = len(generated)
    print(f"{n} generations")
    if not n:
        return
    total_decode_s = sum(decode_ms) / 1000
    total_prefill_s = sum(prefill_ms) / 1000
    print(f"  decode   {sum(generated) / total_decode_s:7.1f} tok/s  "
          f"({sum(generated)} tokens in {total_decode_s:.1f} s; median {mnnhost.median(generated):.0f} tokens a line)")
    if total_prefill_s > 0:
        print(f"  prefill  {sum(prompt_tokens) / total_prefill_s:7.1f} tok/s  "
              f"(median {mnnhost.median(prompt_tokens):.0f} prompt tokens, {mnnhost.median(prefill_ms):.0f} ms a line)")
    if wall_ms:
        print(f"  per line {mnnhost.median(wall_ms):7.0f} ms median, {mnnhost.percentile(wall_ms, 0.9):.0f} ms p90 "
              f"({len(wall_ms)} lines)")


def from_harness(path: str) -> None:
    records = mnnhost.read_jsonl(path)
    report(
        prompt_tokens=[r["prompt_tokens"] for r in records],
        prefill_ms=[r["prefill_us"] / 1000 for r in records],
        generated=[r["generated_tokens"] for r in records],
        decode_ms=[r["decode_us"] / 1000 for r in records],
        wall_ms=[r["wall_us"] / 1000 for r in records],
    )


def from_logcat(path: str) -> None:
    prompt_tokens, prefill_ms, generated, decode_ms, wall_ms = [], [], [], [], []
    styles: dict[str, int] = {}
    with open(path, encoding="utf-8", errors="replace") as f:
        for line in f:
            if m := TOKENS.search(line):
                prompt_tokens.append(int(m[1]))
                prefill_ms.append(int(m[2]))
                generated.append(int(m[3]))
                decode_ms.append(int(m[4]))
            elif m := INFERENCE.search(line):
                style = m[2].rsplit("$", 1)[-1].split("@", 1)[0]
                styles[style] = styles.get(style, 0) + 1
                # The first generation after a load carries the system prefill.
                if m[1] == "false":
                    wall_ms.append(int(m[3]))
            elif m := LOAD.search(line):
                print(f"load: mmap={m[1]} cache={m[2]} total={m[5]} ms")
    if len(styles) > 1:
        print(f"WARNING: this logcat mixes prompt styles {styles}; save one logcat per model")
    elif styles:
        print(f"prompt style {next(iter(styles))}")
    report(prompt_tokens, prefill_ms, generated, decode_ms, wall_ms)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("out", nargs="?", help="an mnn_host chat output")
    parser.add_argument("--logcat", help="a logcat text file from the device")
    args = parser.parse_args()
    if bool(args.out) == bool(args.logcat):
        parser.error("give a harness output or --logcat, one of the two")
    if args.logcat:
        from_logcat(args.logcat)
    else:
        from_harness(args.out)
    return 0


if __name__ == "__main__":
    sys.exit(main())

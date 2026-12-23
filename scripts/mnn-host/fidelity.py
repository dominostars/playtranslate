#!/usr/bin/env python3
"""How closely do quantized runs follow the unquantized model?

  python3 scripts/mnn-host/fidelity.py out/hymt3.reference.jsonl NAME=out/a.jsonl NAME=out/b.jsonl

For each run, against the reference run of the model's original weights
(reference_hf.py) on the same prompts:
  - how many lines come out the same as the reference, as shown text;
  - the mean chrF of the run's line against the reference's line (character
    n-grams of 1 to 6, recall weighted double), a 0-100 measure of how close
    the lines that differ still are;
and, for each pair of runs, the lines where exactly one of them equals the
reference: the direct count of which follows the model more often.

This measures faithfulness to the model, not translation quality: a line
that differs from the reference can be as good or better. It answers "did
this quantization, or this runtime, move the model's output more than that
one", which is what picking an export or judging a runtime change needs
before any judge is run.
"""
from __future__ import annotations

import argparse
import itertools
import sys
from collections import Counter

import mnnhost

CHRF_ORDER = 6
CHRF_BETA = 2.0


def chrf(hypothesis: str, reference: str) -> float:
    """Sentence chrF on whitespace-stripped characters, 0 to 100."""
    if hypothesis == reference:
        return 100.0
    hyp, ref = hypothesis.replace(" ", ""), reference.replace(" ", "")
    precisions, recalls = [], []
    for n in range(1, CHRF_ORDER + 1):
        h = Counter(hyp[i:i + n] for i in range(len(hyp) - n + 1))
        r = Counter(ref[i:i + n] for i in range(len(ref) - n + 1))
        if not h or not r:
            continue
        overlap = sum((h & r).values())
        precisions.append(overlap / sum(h.values()))
        recalls.append(overlap / sum(r.values()))
    if not precisions:
        return 0.0
    p, r = sum(precisions) / len(precisions), sum(recalls) / len(recalls)
    if p + r == 0:
        return 0.0
    return 100 * (1 + CHRF_BETA ** 2) * p * r / (CHRF_BETA ** 2 * p + r)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("reference")
    parser.add_argument("runs", nargs="+", metavar="NAME=OUT.jsonl")
    parser.add_argument("--meta", default=str(mnnhost.DEFAULT_META))
    args = parser.parse_args()

    markers = mnnhost.stop_markers(args.meta)
    load = lambda path: {r["id"]: mnnhost.shown(r["text"], markers) for r in mnnhost.read_jsonl(path)}  # noqa: E731
    reference = load(args.reference)
    runs = {}
    for spec in args.runs:
        name, path = spec.split("=", 1)
        runs[name] = load(path)
        if runs[name].keys() != reference.keys():
            raise SystemExit(f"{name}: its ids are not the reference's ({len(runs[name])} vs {len(reference)})")
    ids = sorted(reference)

    print(f"{len(ids)} lines against the reference")
    for name, lines in runs.items():
        same = sum(lines[i] == reference[i] for i in ids)
        mean_chrf = sum(chrf(lines[i], reference[i]) for i in ids) / len(ids)
        print(f"  {name:<16} same as the reference on {same:3d} lines ({100 * same / len(ids):.1f}%), mean chrF {mean_chrf:.1f}")
    for a, b in itertools.combinations(runs, 2):
        only_a = sum(runs[a][i] == reference[i] != runs[b][i] for i in ids)
        only_b = sum(runs[b][i] == reference[i] != runs[a][i] for i in ids)
        print(f"  only {a} equals the reference on {only_a} lines, only {b} on {only_b}")
    return 0


if __name__ == "__main__":
    sys.exit(main())

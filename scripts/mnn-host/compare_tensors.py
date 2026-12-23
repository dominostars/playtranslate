#!/usr/bin/env python3
"""Compares the output tensors two infer_all.py runs wrote.

  python3 scripts/mnn-host/compare_tensors.py out/infer-3.5.0 out/infer-3.6.2 [--tolerance 1e-3]

Per model and output tensor: the shapes must be equal, int32 tensors equal
element for element, and float tensors equal within the tolerance, taken as
the largest |a - b| / max(1, |a|) over the tensor. Exit status 0 when every
tensor passes, 1 otherwise.
"""
from __future__ import annotations

import argparse
import array
import sys
from pathlib import Path

import mnnhost


def load(folder: Path) -> dict[str, tuple[dict, array.array]]:
    tensors = {}
    for record in mnnhost.read_jsonl(folder / "outputs.jsonl"):
        values = array.array("f" if record["dtype"] == "float" else "i")
        values.frombytes((folder / record["file"]).read_bytes())
        tensors[record["name"]] = (record, values)
    return tensors


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("a")
    parser.add_argument("b")
    parser.add_argument("--tolerance", type=float, default=1e-3)
    args = parser.parse_args()

    a_root, b_root = Path(args.a), Path(args.b)
    models = sorted(p.name for p in a_root.iterdir() if p.is_dir())
    missing = sorted(set(models) ^ {p.name for p in b_root.iterdir() if p.is_dir()})
    failed = len(missing)
    for name in missing:
        print(f"FAIL {name}: not in both runs")
    for model in models:
        if model in missing:
            continue
        a, b = load(a_root / model), load(b_root / model)
        if a.keys() != b.keys():
            print(f"FAIL {model}: output names differ: {sorted(a)} vs {sorted(b)}")
            failed += 1
            continue
        for name in sorted(a):
            (ra, va), (rb, vb) = a[name], b[name]
            if ra["shape"] != rb["shape"] or ra["dtype"] != rb["dtype"]:
                print(f"FAIL {model}/{name}: {ra['dtype']}{ra['shape']} vs {rb['dtype']}{rb['shape']}")
                failed += 1
                continue
            if ra["dtype"] == "int32":
                different = sum(1 for x, y in zip(va, vb) if x != y)
                ok = different == 0
                detail = f"{different} of {len(va)} elements differ"
            else:
                worst = max((abs(x - y) / max(1.0, abs(x)) for x, y in zip(va, vb)), default=0.0)
                # A NaN on either side compares false everywhere, so name it.
                nan = sum(1 for x, y in zip(va, vb) if x != x or y != y)
                ok = worst <= args.tolerance and nan == 0
                detail = f"largest difference {worst:.2e}" + (f", {nan} NaN" if nan else "")
            print(f"{'ok  ' if ok else 'FAIL'} {model}/{name} {ra['dtype']}{ra['shape']}: {detail}")
            failed += not ok
    print("all tensors match" if not failed else f"{failed} failed")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())

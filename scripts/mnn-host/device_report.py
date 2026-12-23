#!/usr/bin/env python3
"""Reads what device_run.py pulled from a device and prints the comparisons.

  python3 scripts/mnn-host/device_report.py --device ayn-thor [--old 3.5.0 --new 3.6.2]

From <work>/out/<device>/<tag>/<model>.<kind>.r<repeat>.jsonl and the job logs
beside them:

  Speed       decode and prefill tokens per second and the time per line, per
              run, then old runtime against new on the same lines of the same
              repeat.
  Conditions  each run's battery temperature, thermal status and screen state
              at its start, whether it was on power at its start and end, each
              readable CPU group's top frequency (and whether it changed under
              the run), and whether the device stopped the clock under it.
  Outputs     how many lines differ (as shown text) between: a run and its
              repeat, the two runtimes, the device and the Mac run of the same
              name and runtime, the mmap runs and the ordinary run, and for a
              mixed-attention model its reuse, no-reuse and unarmed runs.
  Flags       per first-repeat translation run.

A speed here is a shell program's on an idle device (see README.md).
"""
from __future__ import annotations

import argparse
import re
import sys
from pathlib import Path

import flags
import mnnhost

RUN_NAME = re.compile(r"^(?P<model>.+?)\.(?P<kind>[a-z-]+)\.r(?P<repeat>\d+)\.jsonl$")
LOG_LINE = re.compile(r"^(START|END) (\S+) t=(\d+) battery=(\d*) thermal=(\d*) wake=(\S*)"
                      r"(?: power=(\S*) maxfreq=(\S*) fullfreq=(\S*))?")


def speed(records: list[dict]) -> dict:
    decode_s = sum(r["decode_us"] for r in records) / 1e6
    prefill_s = sum(r["prefill_us"] for r in records) / 1e6
    wall = [r["wall_us"] / 1000 for r in records]
    return {
        "lines": len(records),
        "decode": sum(r["generated_tokens"] for r in records) / decode_s if decode_s else float("nan"),
        "prefill": sum(r["prompt_tokens"] for r in records) / prefill_s if prefill_s else float("nan"),
        "median": mnnhost.median(wall),
        "p90": mnnhost.percentile(wall, 0.9),
        "wall_s": sum(wall) / 1000,
    }


def differing(a: dict[int, dict], b: dict[int, dict], markers: list[str]) -> tuple[int, int]:
    """(lines both hold, lines whose shown text differs)."""
    common = sorted(a.keys() & b.keys())
    return len(common), sum(mnnhost.shown(a[i]["text"], markers) != mnnhost.shown(b[i]["text"], markers) for i in common)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--device", required=True, help="the folder under <work>/out, e.g. ayn-thor")
    parser.add_argument("--old", default="3.5.0")
    parser.add_argument("--new", default="3.6.2")
    parser.add_argument("--mac-name", action="append", default=[], metavar="DEVICE=MAC",
                        help="a device run's name on the Mac, where the two differ (repeatable)")
    args = parser.parse_args()
    mac_names = dict(pair.split("=", 1) for pair in args.mac_name)

    root = mnnhost.WORK_DIR / "out" / args.device
    markers = mnnhost.stop_markers()
    runs: dict[tuple[str, str, str, int], dict[int, dict]] = {}  # (model, tag, kind, repeat) -> id -> record
    for tag in (args.old, args.new):
        for path in sorted((root / tag).glob("*.jsonl")):
            found = RUN_NAME.match(path.name)
            if found:
                runs[(found["model"], tag, found["kind"], int(found["repeat"]))] = mnnhost.by_id(mnnhost.read_jsonl(path))
    if not runs:
        raise SystemExit(f"no runs under {root}")
    models = list(dict.fromkeys(key[0] for key in runs))

    conditions: dict[str, dict] = {}  # "<tag>/<file>" -> its START and END notes
    device_facts: list[str] = []
    for log in sorted(root.glob("job-*.log")):
        for line in log.read_text(encoding="utf-8", errors="replace").splitlines():
            if line.startswith(("JOB ", "The device supports")) and line not in device_facts:
                device_facts.append(line)
            found = LOG_LINE.match(line)
            if found:
                which, name, t, battery, thermal, wake, power, cap, full = found.groups()
                conditions.setdefault(name, {})[which] = {
                    "t": int(t), "battery": battery, "thermal": thermal, "wake": wake,
                    # Jobs written before the power flip of 12-22 did not note these.
                    "power": power, "maxfreq": cap, "fullfreq": full}
    for fact in device_facts:
        print(fact)

    print("\n## Speed\n")
    print("| model | runtime | run | lines | decode tok/s | prefill tok/s | per line median | p90 |")
    print("|---|---|---|---|---|---|---|---|")
    for (model, tag, kind, repeat), records in sorted(runs.items()):
        s = speed(list(records.values()))
        print(f"| {model} | {tag} | {kind} r{repeat} | {s['lines']} | {s['decode']:.1f} | {s['prefill']:.1f} "
              f"| {s['median']:.0f} ms | {s['p90']:.0f} ms |")

    print(f"\n## {args.old} against {args.new}, translation runs, same lines\n")
    print(f"| model | repeat | lines | decode {args.old} | decode {args.new} | change | per line {args.old} | per line {args.new} |")
    print("|---|---|---|---|---|---|---|---|")
    for model in models:
        for repeat in sorted({key[3] for key in runs if key[0] == model and key[2] == "reuse"}):
            old, new = runs.get((model, args.old, "reuse", repeat)), runs.get((model, args.new, "reuse", repeat))
            if not old or not new:
                continue
            common = sorted(old.keys() & new.keys())
            a, b = speed([old[i] for i in common]), speed([new[i] for i in common])
            print(f"| {model} | r{repeat} | {len(common)} | {a['decode']:.1f} | {b['decode']:.1f} "
                  f"| {100 * (b['decode'] / a['decode'] - 1):+.1f}% | {a['median']:.0f} ms | {b['median']:.0f} ms |")

    print("\n## Conditions\n")
    print("| run | battery at start | thermal status | screen | power, start to end | CPU top frequencies (hardware top) | log seconds beyond the run's own |")
    print("|---|---|---|---|---|---|---|")
    for (model, tag, kind, repeat), records in sorted(runs.items()):
        note = conditions.get(f"{tag}/{model}.{kind}.r{repeat}.jsonl", {})
        start, end = note.get("START"), note.get("END")
        if not start:
            continue
        battery = f"{int(start['battery']) / 10:.1f} C" if start["battery"] else "?"
        # The log's clock is the wall clock; the run's own times are not. A
        # gap far beyond the model's load says the device slept under the run.
        beyond = f"{end['t'] - start['t'] - speed(list(records.values()))['wall_s']:.0f}" if end else "?"
        notes = [n for n in (start, end) if n]
        if start["power"] is None:
            power = cap = "not noted"
        else:
            power = " to ".join(n["power"] or "?" for n in notes)
            cap = " CHANGED TO ".join(dict.fromkeys(n["maxfreq"].rstrip("/") for n in notes))
            cap += f" ({start['fullfreq'].rstrip('/')})"
        print(f"| {tag} {model}.{kind} r{repeat} | {battery} | {start['thermal'] or '?'} | {start['wake'] or '?'} "
              f"| {power} | {cap} | {beyond} |")

    print("\n## Outputs: lines whose shown text differs\n")
    print("| model | compared | lines | differ |")
    print("|---|---|---|---|")

    def row(model: str, label: str, a, b) -> None:
        if a and b:
            n, d = differing(a, b, markers)
            print(f"| {model} | {label} | {n} | {d} |")

    for model in models:
        for tag in (args.old, args.new):
            first = runs.get((model, tag, "reuse", 1))
            for repeat in sorted({key[3] for key in runs if key[:3] == (model, tag, "reuse") and key[3] > 1}):
                row(model, f"{tag}: repeat {repeat} against repeat 1", first, runs[(model, tag, "reuse", repeat)])
            for kind in ("mmap-cold", "mmap-warm", "noreuse", "unarmed"):
                row(model, f"{tag}: {kind} against the ordinary run", first, runs.get((model, tag, kind, 1)))
            for kind in ("reuse", "ask"):
                mac = mnnhost.WORK_DIR / "out" / tag / f"{mac_names.get(model, model)}.{kind}.jsonl"
                if mac.exists():
                    row(model, f"{tag}: {'translations' if kind == 'reuse' else 'Ask answers'}, device against the Mac",
                        runs.get((model, tag, kind, 1)), mnnhost.by_id(mnnhost.read_jsonl(mac)))
        for kind in ("reuse", "ask"):
            row(model, f"{'translations' if kind == 'reuse' else 'Ask answers'}: {args.old} against {args.new}, on the device",
                runs.get((model, args.old, kind, 1)), runs.get((model, args.new, kind, 1)))

    print("\n## Flags, first translation run\n")
    print("| model | runtime | lines | catastrophic | kana or kanji left | token limit | engine failed |")
    print("|---|---|---|---|---|---|---|")
    sources: dict[int, str] = {}
    for prompts in sorted((mnnhost.WORK_DIR / "prompts").glob("translate_*.jsonl")):
        sources.update({r["id"]: r["source"] for r in mnnhost.read_jsonl(prompts)})  # the same lines in every style
    for (model, tag, kind, repeat), records in sorted(runs.items()):
        if kind != "reuse" or repeat != 1:
            continue
        found = [flags.flags_of(mnnhost.shown(r["text"], markers), sources[i]) for i, r in records.items()]
        print(f"| {model} | {tag} | {len(records)} "
              f"| {sum(any(f in flags.CATASTROPHIC for f in line) for line in found)} "
              f"| {sum('cjk_echo' in line for line in found)} "
              f"| {sum(r['status'] == 'MAX_TOKENS_FINISHED' for r in records.values())} "
              f"| {sum(r['status'] == 'INTERNAL_ERROR' or not r.get('prefill_ok', True) for r in records.values())} |")
    return 0


if __name__ == "__main__":
    sys.exit(main())

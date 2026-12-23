#!/usr/bin/env python3
"""Reads judge.py's judgments into the tables a decision is made from.

  python3 scripts/mnn-host/judge_report.py out/judge/judgments.jsonl --prompts prompts/translate_hymt.jsonl \
      --candidate hymt3=out/3.6.2/hymt3.reuse.jsonl --candidate hymt2=... \
      --new hymt3 --old hymt2 --match gemma4 [--md report.md]

Prints, as Markdown:
  - per engine: lines scored, the mean of the three scores and of their sum
    (of 15), and the flags.py counts (catastrophic, kana or kanji left in);
  - per pair of engines: wins, ties and losses on the sum, the mean per-line
    difference and its 95% bootstrap interval (lines resampled, fixed seed);
  - how far the judge agreed with itself on the lines it scored twice;
  - the two criteria written before the run, for --new against --old and
    against --match (the retirement of --old, and whether --new matches
    --match), each with the numbers it was decided on;
  - the lines where --new did worst against the best other engine, with
    every engine's text and scores, for a human to read.

A (line, round) the judge left without scores is counted and left out.
"""
from __future__ import annotations

import argparse
import itertools
import random
import sys

import flags as flag_rules
import mnnhost

BOOTSTRAP_SAMPLES = 10_000
SEED = 20261215
WORST_LINES = 20
# The criteria, as written in the plan before any run.
FLAG_SLACK_LINES = 2
MATCH_MARGIN = 0.3


def bootstrap_interval(differences: list[float]) -> tuple[float, float]:
    rng = random.Random(SEED)
    n = len(differences)
    means = sorted(sum(rng.choices(differences, k=n)) / n for _ in range(BOOTSTRAP_SAMPLES))
    return means[int(0.025 * BOOTSTRAP_SAMPLES)], means[int(0.975 * BOOTSTRAP_SAMPLES) - 1]


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("judgments")
    parser.add_argument("--prompts", required=True)
    parser.add_argument("--candidate", action="append", required=True, metavar="NAME=OUT.jsonl")
    parser.add_argument("--new", required=True, help="the engine the criteria are about")
    parser.add_argument("--old", required=True, help="the engine --new would retire")
    parser.add_argument("--match", required=True, help="the engine --new is asked to match")
    parser.add_argument("--meta", default=str(mnnhost.DEFAULT_META))
    parser.add_argument("--md", help="also write the report here")
    args = parser.parse_args()

    markers = mnnhost.stop_markers(args.meta)
    sources = {r["id"]: r["source"] for r in mnnhost.read_jsonl(args.prompts)}
    shown: dict[str, dict[int, str]] = {}
    for spec in args.candidate:
        name, path = spec.split("=", 1)
        shown[name] = {r["id"]: mnnhost.shown(r["text"], markers) for r in mnnhost.read_jsonl(path)}
    engines = list(shown)

    # scores[round][line][engine] = [accuracy, naturalness, completeness]; the last scored row wins.
    scores: dict[int, dict[int, dict[str, list[int]]]] = {0: {}, 1: {}}
    unscored = set()
    models: dict[str, int] = {}
    for record in mnnhost.read_jsonl(args.judgments):
        key = (record["id"], record["round"])
        if not record.get("scores"):
            unscored.add(key)
            continue
        unscored.discard(key)
        models[record["model"]] = models.get(record["model"], 0) + 1
        scores[record["round"]][record["id"]] = {
            engine: record["scores"][label] for label, names in record["labels"].items() for engine in names
        }
    first = scores[0]
    lines = sorted(i for i in first if all(e in first[i] for e in engines))
    total = lambda i, e, r=0: sum(scores[r][i][e])  # noqa: E731

    out: list[str] = []
    out.append(f"Judged lines: {len(lines)} of {len(sources)}; left without scores: {len(unscored)}. "
               f"Judge model as served: {', '.join(f'{m} ({n})' for m, n in sorted(models.items()))}.")

    # ---- per engine
    flag_counts = {}
    for e in engines:
        found = [flag_rules.flags_of(shown[e][i], sources[i]) for i in sorted(sources)]
        flag_counts[e] = (
            sum(any(f in flag_rules.CATASTROPHIC for f in line) for line in found),
            sum("cjk_echo" in line for line in found),
        )
    out.append("\n| Engine | Sum of 15 | Accuracy | Naturalness | Completeness | Catastrophic | Kana or kanji left |")
    out.append("|---|---|---|---|---|---|---|")
    for e in engines:
        means = [sum(first[i][e][k] for i in lines) / len(lines) for k in range(3)]
        out.append(f"| {e} | {sum(means):.2f} | {means[0]:.2f} | {means[1]:.2f} | {means[2]:.2f} | "
                   f"{flag_counts[e][0]} | {flag_counts[e][1]} |")
    out.append(f"\nFlags are over all {len(sources)} lines; scores over the {len(lines)} judged.")

    # ---- pairs
    intervals = {}
    out.append("\n| Pair | Wins | Ties | Losses | Mean difference | 95% interval |")
    out.append("|---|---|---|---|---|---|")
    for a, b in itertools.combinations(engines, 2):
        diffs = [float(total(i, a) - total(i, b)) for i in lines]
        low, high = bootstrap_interval(diffs)
        intervals[(a, b)] = (sum(diffs) / len(diffs), low, high)
        intervals[(b, a)] = (-sum(diffs) / len(diffs), -high, -low)
        out.append(f"| {a} against {b} | {sum(d > 0 for d in diffs)} | {sum(d == 0 for d in diffs)} | "
                   f"{sum(d < 0 for d in diffs)} | {sum(diffs) / len(diffs):+.2f} | {low:+.2f} to {high:+.2f} |")

    # ---- the judge against itself
    twice = sorted(i for i in scores[1] if i in first and all(e in scores[1][i] and e in first[i] for e in engines))
    if twice:
        gaps = [abs(total(i, e) - total(i, e, 1)) for i in twice for e in engines]
        out.append(f"\nJudge against itself, {len(twice)} lines scored twice in a different order: the sum was the same "
                   f"{100 * sum(g == 0 for g in gaps) / len(gaps):.0f}% of the time, within 1 point "
                   f"{100 * sum(g <= 1 for g in gaps) / len(gaps):.0f}%, and differed by {sum(gaps) / len(gaps):.2f} on average.")

    # ---- the criteria
    new, old, match = args.new, args.old, args.match
    mean_old, low_old, high_old = intervals[(new, old)]
    worse = high_old < 0
    more_catastrophic = flag_counts[new][0] > flag_counts[old][0] + FLAG_SLACK_LINES
    more_echo = flag_counts[new][1] > flag_counts[old][1] + FLAG_SLACK_LINES
    stands = not (worse or more_catastrophic or more_echo)
    out.append(f"\n**Retiring {old} for {new}: {'stands' if stands else 'does NOT stand'}.** "
               f"{new} minus {old} is {mean_old:+.2f} ({low_old:+.2f} to {high_old:+.2f}); the interval "
               f"{'lies wholly below zero' if worse else 'does not lie wholly below zero'}. "
               f"Catastrophic lines {flag_counts[new][0]} against {flag_counts[old][0]}, "
               f"kana or kanji left {flag_counts[new][1]} against {flag_counts[old][1]} "
               f"(each allowed {FLAG_SLACK_LINES} over).")
    mean_m, low_m, high_m = intervals[(new, match)]
    matches = low_m >= -MATCH_MARGIN and flag_counts[new][0] <= flag_counts[match][0] + FLAG_SLACK_LINES
    out.append(f"\n**{new} matches {match}: {'yes' if matches else 'no'}.** "
               f"{new} minus {match} is {mean_m:+.2f} ({low_m:+.2f} to {high_m:+.2f}); the lower bound is "
               f"{'at or above' if low_m >= -MATCH_MARGIN else 'below'} -{MATCH_MARGIN}. "
               f"Catastrophic lines {flag_counts[new][0]} against {flag_counts[match][0]}.")

    # ---- where the new engine did worst
    others = [e for e in engines if e != new]
    worst = sorted(lines, key=lambda i: (total(i, new) - max(total(i, e) for e in others), i))[:WORST_LINES]
    out.append(f"\nThe {len(worst)} lines where {new} did worst against the best other engine:")
    for i in worst:
        out.append(f"\n{i}. {sources[i]}")
        for e in engines:
            out.append(f"   - {e} ({'/'.join(map(str, first[i][e]))}): {shown[e][i]}")

    report = "\n".join(out) + "\n"
    print(report)
    if args.md:
        with open(args.md, "w", encoding="utf-8") as f:
            f.write(report)
    return 0


if __name__ == "__main__":
    sys.exit(main())

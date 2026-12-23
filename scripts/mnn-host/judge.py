#!/usr/bin/env python3
"""Blind LLM judge of several engines' translations of the same lines.

  <venv>/bin/python scripts/mnn-host/judge.py --prompts prompts/translate_hymt.jsonl \
      --candidate hymt3=out/3.6.2/hymt3.reuse.jsonl --candidate hymt2=out/3.6.2/hymt2.reuse.jsonl \
      --candidate gemma4=out/3.6.2/gemma4.reuse.jsonl --candidate qwen35=out/3.6.2/qwen35.reuse.jsonl \
      --out out/judge/judgments.jsonl [--dry-run] [--limit 20]

THIS SPENDS MONEY on the account whose credentials the Anthropic SDK finds
(`ant auth login`, or ANTHROPIC_API_KEY). Nothing is sent with --dry-run,
which prints the first request and how many would follow. Sign in yourself;
the script never reads or prints a credential.

Method (the 2026-05 offline-engine evaluation's, rebuilt):
  - per line, the judge sees the Japanese source and every DISTINCT shown
    translation under a neutral label (A, B, ...), in an order shuffled per
    line from a fixed seed. Engines that wrote the same text share one
    candidate, so the judge cannot score the same text two ways;
  - three scores per candidate, 1 to 5: accuracy, naturalness, completeness;
  - a second round over a seeded sample of lines, shuffled differently,
    measures how far the judge agrees with itself.

Output: one JSON line per (line, round) with the label-to-engines map and the
scores. Resumable: (line, round) pairs already in --out are skipped, so a run
cut short by a limit or an error picks up where it stopped. Read the result
with judge_report.py.

Without an API account, a Claude Code subagent can be the judge. Nothing is
sent by this script in either step:

  judge.py ... --out J.jsonl --write-tasks DIR [--parts 2]
      writes the same tasks, same labels and shuffles, as DIR/part-N/tasks-NN.jsonl
      (25 to a file: {"task", "japanese", "candidates": {label: text}}), and
      the key that says which engines a label stands for beside --out, as
      J.key.jsonl, outside DIR. One agent per part is given the rubric
      (--print-rubric) and its part's folder, and nothing else: not the key,
      not the engines' names, not what the comparison is for. It writes
      scores-NN.jsonl beside each tasks file, one line per task:
      {"task": N, "scores": {label: [accuracy, naturalness, completeness]}}.
  judge.py ... --out J.jsonl --read-scores DIR --judge NAME
      checks every scores line against the key and appends the good ones to
      J.jsonl in the format above; lists the missing and the malformed.

What differs from the API judge: a part's tasks are judged in one context, a
file at a time, where the API judges each line in a request of its own. A
line's second judgment goes to another part than its first, so the two are
made in separate contexts and the judge's agreement with itself stays a fair
measure. With --parts 1 it is not: say so when reporting it.
"""
from __future__ import annotations

import argparse
import json
import random
import sys
import threading
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path

import mnnhost

DEFAULT_MODEL = "claude-opus-5-5"
REPEAT_LINES = 50
SEED = 20261215

RUBRIC = """You are grading machine translations of single lines of Japanese video-game text into English.

The lines come from the role-playing game Persona 5 and were captured one at a time, so each stands without its scene: a line may be a fragment, may leave out its subject, or may start mid-sentence (a line that begins with a particle had a name before it). Judge each candidate on what the Japanese line itself supports. Do not mark a candidate down for not guessing context the line does not give, and do not reward invented context.

Give each candidate three scores from 1 to 5.

accuracy: does the English mean what the Japanese means?
5 = the meaning is fully right, including who does what to whom and the attitude the line shows
4 = right, with a minor slip that does not mislead
3 = the gist is right, but something a player needs is wrong or off
2 = mostly wrong, or right only in fragments
1 = wrong, reversed, unrelated, or not a translation at all (an answer, a refusal, a remark about the text)

naturalness: does it read as English a game would ship?
5 = natural and idiomatic, in a fitting register
4 = natural, with a small awkwardness
3 = understandable but stiff or oddly worded
2 = hard to read, broken grammar
1 = not usable English (gibberish, repetition loops, Japanese left in place)

completeness: is everything in the line carried over, with nothing added?
5 = everything, and nothing added
4 = a minor element dropped or added
3 = a notable element dropped or added
2 = much of the line missing, or padded with invented content
1 = almost nothing of the line, or mostly invented

Japanese characters left in a candidate count against all three scores for the part left untranslated.

Score each candidate on its own merits. Candidates that are equally good get equal scores. The labels and their order carry no information."""

SCHEMA = {
    "type": "object",
    "properties": {
        "scores": {
            "type": "array",
            "items": {
                "type": "object",
                "properties": {
                    "label": {"type": "string"},
                    "accuracy": {"type": "integer", "enum": [1, 2, 3, 4, 5]},
                    "naturalness": {"type": "integer", "enum": [1, 2, 3, 4, 5]},
                    "completeness": {"type": "integer", "enum": [1, 2, 3, 4, 5]},
                },
                "required": ["label", "accuracy", "naturalness", "completeness"],
                "additionalProperties": False,
            },
        },
    },
    "required": ["scores"],
    "additionalProperties": False,
}


def build_task(line_id: int, round_no: int, source: str, shown: dict[str, str]) -> dict:
    """One (line, round): the distinct texts, shuffled, under labels."""
    by_text: dict[str, list[str]] = {}
    for engine, text in shown.items():
        by_text.setdefault(text, []).append(engine)
    texts = sorted(by_text)
    random.Random(f"{SEED}:{line_id}:{round_no}").shuffle(texts)
    labels = [chr(ord("A") + i) for i in range(len(texts))]
    body = "Japanese line:\n" + source + "\n\nCandidates:\n" + "\n".join(
        # An empty output is shown as such: a blank after the label would read as a formatting slip.
        f"{label}: {text if text else '(the engine wrote nothing)'}" for label, text in zip(labels, texts)
    )
    return {
        "id": line_id,
        "round": round_no,
        "source": source,
        "labels": {label: sorted(by_text[text]) for label, text in zip(labels, texts)},
        "texts": dict(zip(labels, texts)),
        "user": body,
    }


PART_FILE_TASKS = 25


def key_path(out_path: Path) -> Path:
    return out_path.with_name(out_path.stem + ".key.jsonl")


def write_tasks(tasks: list[dict], folder: Path, parts: int, key: Path) -> None:
    """The tasks as files for one agent per part. The key stays out of `folder`."""
    if folder.exists() and any(folder.iterdir()):
        raise SystemExit(f"{folder} is not empty: scores written there belong to the tasks already in it")
    rng = random.Random(f"{SEED}:parts")
    first = [t for t in tasks if t["round"] == 0]
    rng.shuffle(first)
    part_of = {t["id"]: n % parts for n, t in enumerate(first)}
    shares: list[list[dict]] = [[] for _ in range(parts)]
    for t in tasks:
        # A second judgment goes to the next part, so it is made in another context than the first.
        shares[part_of[t["id"]] if t["round"] == 0 else (part_of[t["id"]] + 1) % parts].append(t)
    key.parent.mkdir(parents=True, exist_ok=True)
    with open(key, "w", encoding="utf-8") as key_file:
        for part, share in enumerate(shares, 1):
            rng.shuffle(share)
            part_dir = folder / f"part-{part}"
            part_dir.mkdir(parents=True, exist_ok=True)
            for start in range(0, len(share), PART_FILE_TASKS):
                with open(part_dir / f"tasks-{start // PART_FILE_TASKS + 1:02d}.jsonl", "w", encoding="utf-8") as f:
                    for number, t in enumerate(share[start:start + PART_FILE_TASKS], start + 1):
                        f.write(json.dumps({
                            "task": number, "japanese": t["source"],
                            "candidates": {label: text if text else "(the engine wrote nothing)"
                                           for label, text in t["texts"].items()},
                        }, ensure_ascii=False) + "\n")
                        key_file.write(json.dumps({
                            "part": part, "task": number, "id": t["id"], "round": t["round"],
                            "labels": t["labels"], "texts": t["texts"],
                        }, ensure_ascii=False) + "\n")
            print(f"  part-{part}: {len(share)} tasks in {-(-len(share) // PART_FILE_TASKS)} files")
    print(f"tasks under {folder}; the key (never an agent's to read) is {key}")


def read_scores(folder: Path, key: Path, judge: str, done: set) -> tuple[list[dict], list[str]]:
    """(records for --out, what is missing or malformed). Lines already in --out are left alone."""
    written: dict[tuple[int, int], object] = {}
    problems: list[str] = []
    for path in sorted(folder.glob("part-*/scores-*.jsonl")):
        part = int(path.parent.name.split("-")[1])
        for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
            if not line.strip():
                continue
            try:
                entry = json.loads(line)
                written[(part, int(entry["task"]))] = entry["scores"]
            except (ValueError, KeyError, TypeError):
                problems.append(f"{path.parent.name}/{path.name} line {number}: not a scores line")
    records = []
    for entry in mnnhost.read_jsonl(key):
        where = f"part-{entry['part']} task {entry['task']}"
        if (entry["id"], entry["round"]) in done:
            continue
        scores = written.get((entry["part"], entry["task"]))
        if scores is None:
            problems.append(f"{where}: no scores")
            continue
        good = isinstance(scores, dict) and set(scores) == set(entry["labels"]) and all(
            isinstance(three, list) and len(three) == 3 and all(type(v) is int and 1 <= v <= 5 for v in three)
            for three in scores.values())
        if not good:
            problems.append(f"{where}: labels or values do not fit (asked for {sorted(entry['labels'])})")
            continue
        records.append({
            "id": entry["id"], "round": entry["round"], "labels": entry["labels"], "texts": entry["texts"],
            "model": judge, "stop_reason": "end_turn", "input_tokens": None, "output_tokens": None,
            "scores": {label: scores[label] for label in entry["labels"]},
        })
    return records, problems


def judge_one(client, model: str, effort: str, task: dict) -> dict:
    # Server-side fallback: if the model's safety classifiers decline a line
    # (the game has violent and abusive scenes), the API reruns the request
    # on a fallback model in the same call instead of leaving the line unjudged.
    response = client.beta.messages.create(
        model=model,
        max_tokens=16000,
        betas=["server-side-fallback-2026-07-01"],
        fallbacks="default",
        system=RUBRIC,
        messages=[{"role": "user", "content": task["user"]}],
        output_config={"effort": effort, "format": {"type": "json_schema", "schema": SCHEMA}},
    )
    record = {
        "id": task["id"],
        "round": task["round"],
        "labels": task["labels"],
        "texts": task["texts"],
        "model": response.model,
        "stop_reason": response.stop_reason,
        "input_tokens": response.usage.input_tokens,
        "output_tokens": response.usage.output_tokens,
    }
    if response.stop_reason != "end_turn":
        # A refusal by the whole fallback chain, or an output cut short: no scores to trust.
        record["scores"] = None
        return record
    text = next(block.text for block in response.content if block.type == "text")
    scores = {entry["label"]: entry for entry in json.loads(text)["scores"]}
    if set(scores) != set(task["labels"]):
        record["scores"] = None
        record["problem"] = f"scored labels {sorted(scores)}, asked for {sorted(task['labels'])}"
        return record
    record["scores"] = {
        label: [scores[label]["accuracy"], scores[label]["naturalness"], scores[label]["completeness"]]
        for label in task["labels"]
    }
    return record


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--prompts", required=True, help="a prompts file of the run, for each line's source")
    parser.add_argument("--candidate", action="append", required=True, metavar="NAME=OUT.jsonl")
    parser.add_argument("--out", required=True)
    parser.add_argument("--meta", default=str(mnnhost.DEFAULT_META))
    parser.add_argument("--model", default=DEFAULT_MODEL)
    parser.add_argument("--effort", default="medium", choices=("low", "medium", "high", "xhigh", "max"))
    parser.add_argument("--workers", type=int, default=4)
    parser.add_argument("--limit", type=int, default=0, help="judge at most this many (line, round) pairs this run")
    parser.add_argument("--dry-run", action="store_true", help="print the first request and the count; send nothing")
    parser.add_argument("--write-tasks", metavar="DIR", help="agent judge: write the tasks as files; send nothing")
    parser.add_argument("--parts", type=int, default=2, help="with --write-tasks: one agent per part")
    parser.add_argument("--read-scores", metavar="DIR", help="agent judge: read the agents' scores into --out; send nothing")
    parser.add_argument("--judge", help="with --read-scores: the judge's name for the record, e.g. the agent's model")
    parser.add_argument("--print-rubric", action="store_true", help="print the rubric an agent judge is given, and stop")
    args = parser.parse_args()
    if args.print_rubric:
        print(RUBRIC)
        return 0

    markers = mnnhost.stop_markers(args.meta)
    sources = {r["id"]: r["source"] for r in mnnhost.read_jsonl(args.prompts)}
    candidates: dict[str, dict[int, str]] = {}
    for spec in args.candidate:
        name, path = spec.split("=", 1)
        candidates[name] = {r["id"]: mnnhost.shown(r["text"], markers) for r in mnnhost.read_jsonl(path)}
        if candidates[name].keys() != sources.keys():
            raise SystemExit(f"{name}: its ids are not the prompts file's ({len(candidates[name])} vs {len(sources)})")

    ids = sorted(sources)
    repeat = set(random.Random(SEED).sample(ids, min(REPEAT_LINES, len(ids))))
    tasks = [
        build_task(i, round_no, sources[i], {name: lines[i] for name, lines in candidates.items()})
        for round_no in (0, 1) for i in ids if round_no == 0 or i in repeat
    ]

    out_path = Path(args.out)
    done = set()
    if out_path.exists():
        done = {(r["id"], r["round"]) for r in mnnhost.read_jsonl(out_path) if r.get("scores")}
    todo = [t for t in tasks if (t["id"], t["round"]) not in done]
    if args.limit:
        todo = todo[:args.limit]

    if args.write_tasks:
        if args.parts < 1:
            raise SystemExit("--parts: at least 1")
        print(f"{len(candidates)} engines, {len(ids)} lines, {len(tasks)} tasks ({len(repeat)} lines judged twice)")
        write_tasks(tasks, Path(args.write_tasks), args.parts, key_path(out_path))
        return 0
    if args.read_scores:
        if not args.judge:
            raise SystemExit("--read-scores needs --judge NAME")
        records, problems = read_scores(Path(args.read_scores), key_path(out_path), args.judge, done)
        out_path.parent.mkdir(parents=True, exist_ok=True)
        with open(out_path, "a", encoding="utf-8") as out:
            for record in records:
                out.write(json.dumps(record, ensure_ascii=False) + "\n")
        print(f"{len(done)} already in {out_path.name}, {len(records)} added, {len(problems)} missing or malformed")
        for problem in problems[:40]:
            print("  " + problem)
        return 1 if problems else 0

    distinct = sum(len(t["labels"]) for t in tasks) / len(tasks)
    print(f"{len(candidates)} engines, {len(ids)} lines, {len(tasks)} requests in all "
          f"({len(repeat)} lines judged twice); {distinct:.2f} distinct candidates per request on average")
    print(f"{len(done)} already judged, {len(todo)} to send now, model {args.model}, effort {args.effort}")
    if args.dry_run:
        print("--- system prompt ---\n" + RUBRIC)
        if todo:
            print("--- first request's user message ---\n" + todo[0]["user"])
        chars = len(RUBRIC) * len(todo) + sum(len(t["user"]) for t in todo)
        print(f"--- about {chars:,} characters of input over {len(todo)} requests; nothing was sent")
        return 0
    if not todo:
        return 0

    import anthropic

    # max_retries: the SDK backs off and retries rate limits and overloads itself.
    client = anthropic.Anthropic(max_retries=6)
    out_path.parent.mkdir(parents=True, exist_ok=True)
    lock = threading.Lock()
    judged = unscored = 0
    fatal = None
    with open(out_path, "a", encoding="utf-8") as out, ThreadPoolExecutor(max_workers=args.workers) as pool:
        futures = {pool.submit(judge_one, client, args.model, args.effort, task): task for task in todo}
        for future in as_completed(futures):
            task = futures[future]
            try:
                record = future.result()
            except TypeError as e:
                # The SDK found no credential at all: it raises this while
                # building the request, before anything is sent.
                if "authentication method" not in str(e):
                    raise
                fatal = "no sign-in found, nothing was sent: run `ant auth login` (or set ANTHROPIC_API_KEY) and start again"
            except anthropic.AuthenticationError:
                fatal = "the sign-in was refused: run `ant auth login` (or set ANTHROPIC_API_KEY) and start again"
            except anthropic.PermissionDeniedError as e:
                fatal = f"the account may not use this model or feature: {e.message}"
            except anthropic.BadRequestError as e:
                fatal = f"the request was rejected, so every one would be: {e.message}"
            except anthropic.RateLimitError:
                print(f"line {task['id']} round {task['round']}: still rate limited after retries; run again to resume")
                continue
            except anthropic.APIStatusError as e:
                print(f"line {task['id']} round {task['round']}: API error {e.status_code}; run again to resume")
                continue
            except anthropic.APIConnectionError:
                print(f"line {task['id']} round {task['round']}: network error; run again to resume")
                continue
            if fatal:
                # Every other request would fail the same way: send no more.
                for pending in futures:
                    pending.cancel()
                break
            with lock:
                out.write(json.dumps(record, ensure_ascii=False) + "\n")
                out.flush()
            judged += 1
            unscored += record["scores"] is None
            if judged % 50 == 0:
                print(f"  {judged}/{len(todo)}")
    if fatal:
        raise SystemExit(fatal)
    print(f"{judged} judged this run, {unscored} of them without scores (a refusal, a cut-off or a bad label set)")
    return 0


if __name__ == "__main__":
    sys.exit(main())

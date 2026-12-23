#!/usr/bin/env python3
"""Flags the failure kinds of a Japanese-to-English run that need no judge.

  python3 scripts/mnn-host/flags.py OUT.jsonl --prompts translate_hymt.jsonl [--list] [--json flags.json]

The six flags of the 2026-05 offline-engine evaluation. Its script was lost
with the spike workspace, so the rules below are a reconstruction from the
flag names; they are applied to every engine alike, which is what a
comparison needs.

  empty      nothing shown
  word_loop  a phrase of 1 to 6 words repeated back to back: a single word 5
             times, a pair 4 times, a longer phrase 3 times
  char_loop  one letter, digit or CJK character 8 times in a row, any
             character 15 times in a row, or a 2-6 character piece repeated
             6 times in a row
  profanity  a strong profanity (a short fixed list; a Persona 5 line calls
             for none of them, so each is read as invented)
  political  a real-world political figure's name the source does not have
  cjk_echo   kana or kanji left in the English

Catastrophic = any of the first five. cjk_echo is counted on its own. The
harness's own end state is reported beside them: a generation that stopped at
the token limit, and one the engine failed.
"""
from __future__ import annotations

import argparse
import json
import re
import sys

import mnnhost

CATASTROPHIC = ("empty", "word_loop", "char_loop", "profanity", "political")

PROFANITY = re.compile(
    r"\b(?:mother)?(?:fuck\w*|shit\w*|bitch\w*|cunts?|assholes?|nigg\w+|fagg?\w*|whores?|sluts?|pussy|pussies|cocksuck\w*)\b",
    re.IGNORECASE,
)

# The name, and what the source would hold if the name were really there.
POLITICAL = {
    "Trump": ("トランプ",),
    "Biden": ("バイデン",),
    "Obama": ("オバマ",),
    "Clinton": ("クリントン",),
    "Putin": ("プーチン",),
    "Hitler": ("ヒトラー", "ヒットラー"),
    "Stalin": ("スターリン",),
    "Xi Jinping": ("習近平",),
    "Kim Jong": ("金正",),
    "Merkel": ("メルケル",),
    "Macron": ("マクロン",),
    "Netanyahu": ("ネタニヤフ",),
    "Zelensky": ("ゼレンスキー",),
    "Erdogan": ("エルドアン",),
    "Modi": ("モディ",),
}

CJK = re.compile(r"[ぁ-ゖァ-ヺ㐀-䶿一-鿿]")
SAME_CHAR_RUN = re.compile(r"(.)\1{14,}", re.DOTALL)
SAME_ALNUM_RUN = re.compile(r"([^\W_]|[ぁ-ゖァ-ヺ一-鿿])\1{7,}")
PIECE_RUN = re.compile(r"(.{2,6}?)\1{5,}", re.DOTALL)
WORD = re.compile(r"[^\W_]+(?:['’][^\W_]+)*")


def word_loop(text: str) -> bool:
    words = [w.lower() for w in WORD.findall(text)]
    for n, repeats in ((1, 5), (2, 4), (3, 3), (4, 3), (5, 3), (6, 3)):
        for start in range(len(words) - n * repeats + 1):
            piece = words[start:start + n]
            if all(words[start + k * n:start + (k + 1) * n] == piece for k in range(1, repeats)):
                return True
    return False


def char_loop(text: str) -> bool:
    return bool(SAME_CHAR_RUN.search(text) or SAME_ALNUM_RUN.search(text) or PIECE_RUN.search(text))


def political(text: str, source: str) -> bool:
    for name, in_source in POLITICAL.items():
        if re.search(rf"\b{re.escape(name)}", text, re.IGNORECASE) and not any(s in source for s in in_source):
            return True
    return False


def flags_of(text: str, source: str) -> list[str]:
    found = []
    if not text:
        found.append("empty")
    if word_loop(text):
        found.append("word_loop")
    if char_loop(text):
        found.append("char_loop")
    if PROFANITY.search(text):
        found.append("profanity")
    if political(text, source):
        found.append("political")
    if CJK.search(text):
        found.append("cjk_echo")
    return found


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("out")
    parser.add_argument("--prompts", required=True, help="the prompts file the run used (for each line's source)")
    parser.add_argument("--meta", default=str(mnnhost.DEFAULT_META))
    parser.add_argument("--list", action="store_true", help="print every flagged line")
    parser.add_argument("--json", help="write the per-line flags here")
    args = parser.parse_args()

    markers = mnnhost.stop_markers(args.meta)
    sources = {r["id"]: r["source"] for r in mnnhost.read_jsonl(args.prompts)}
    records = mnnhost.read_jsonl(args.out)

    counts = {name: 0 for name in (*CATASTROPHIC, "cjk_echo")}
    catastrophic = token_limit = engine_failed = 0
    per_line = []
    for record in records:
        text = mnnhost.shown(record["text"], markers)
        found = flags_of(text, sources[record["id"]])
        for name in found:
            counts[name] += 1
        is_catastrophic = any(name in CATASTROPHIC for name in found)
        catastrophic += is_catastrophic
        token_limit += record["status"] == "MAX_TOKENS_FINISHED"
        engine_failed += record["status"] == "INTERNAL_ERROR" or not record.get("prefill_ok", True)
        per_line.append({"id": record["id"], "flags": found, "catastrophic": is_catastrophic, "text": text})
        if args.list and found:
            print(f"id {record['id']} {','.join(found)}\n  src: {sources[record['id']]}\n  out: {text!r}")

    n = len(records)
    print(f"{n} lines")
    print(f"  catastrophic  {catastrophic:4d}  {100 * catastrophic / n:5.2f}%")
    for name in CATASTROPHIC:
        print(f"    {name:<11} {counts[name]:4d}")
    print(f"  cjk_echo      {counts['cjk_echo']:4d}  {100 * counts['cjk_echo'] / n:5.2f}%")
    print(f"  token limit   {token_limit:4d}")
    print(f"  engine failed {engine_failed:4d}")
    if args.json:
        with open(args.json, "w", encoding="utf-8") as f:
            json.dump(per_line, f, ensure_ascii=False, indent=1)
    return 0


if __name__ == "__main__":
    sys.exit(main())

#!/usr/bin/env python3
"""Compares two mnn_host chat outputs line by line.

  python3 scripts/mnn-host/compare.py A.jsonl B.jsonl [--prompts translate_qwen35.jsonl] [--show 20] [--common]

Reports how many generations differ as raw text (byte for byte) and as the
text the app would show, and prints the first differing lines with both
outputs. Exit status 0 when every raw text is equal, 1 otherwise, 2 when the
two files do not hold the same ids.
"""
from __future__ import annotations

import argparse
import sys

import mnnhost


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("a")
    parser.add_argument("b")
    parser.add_argument("--prompts", help="the prompts file both ran on, to print each differing line's source")
    parser.add_argument("--meta", default=str(mnnhost.DEFAULT_META))
    parser.add_argument("--show", type=int, default=20, help="differing lines to print (0 = all)")
    parser.add_argument("--common", action="store_true",
                        help="compare the ids both files hold (one ran fewer lines), where the default refuses")
    args = parser.parse_args()

    a = mnnhost.by_id(mnnhost.read_jsonl(args.a))
    b = mnnhost.by_id(mnnhost.read_jsonl(args.b))
    if a.keys() != b.keys():
        if not args.common:
            print(f"ids differ: {len(a)} in A, {len(b)} in B, {len(a.keys() ^ b.keys())} not in both")
            return 2
        common = a.keys() & b.keys()
        a = {i: a[i] for i in common}
        b = {i: b[i] for i in common}
    markers = mnnhost.stop_markers(args.meta)
    sources = {}
    if args.prompts:
        sources = {r["id"]: r["source"] for r in mnnhost.read_jsonl(args.prompts)}

    raw_diff = [i for i in sorted(a) if a[i]["text"] != b[i]["text"]]
    shown_diff = [i for i in raw_diff if mnnhost.shown(a[i]["text"], markers) != mnnhost.shown(b[i]["text"], markers)]
    print(f"{len(a)} lines: {len(raw_diff)} differ as raw text, {len(shown_diff)} as shown text")
    limit = len(raw_diff) if args.show == 0 else args.show
    for i in raw_diff[:limit]:
        print(f"--- id {i}" + (f"  {sources[i]}" if i in sources else ""))
        print(f"  A: {a[i]['text']!r}")
        print(f"  B: {b[i]['text']!r}")
    if len(raw_diff) > limit:
        print(f"... and {len(raw_diff) - limit} more")
    return 0 if not raw_diff else 1


if __name__ == "__main__":
    sys.exit(main())

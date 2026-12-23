"""Shared helpers for the mnn-host scripts: reading the harness's JSON lines
and showing a generation the way the app shows it."""
from __future__ import annotations

import json
from pathlib import Path

WORK_DIR = Path.home() / "playtranslate" / "mnn-host-work"
DEFAULT_META = WORK_DIR / "prompts" / "meta.json"


def read_jsonl(path: str | Path) -> list[dict]:
    with open(path, encoding="utf-8") as f:
        return [json.loads(line) for line in f if line.strip()]


def by_id(records: list[dict]) -> dict[int, dict]:
    out: dict[int, dict] = {}
    for record in records:
        if record["id"] in out:
            raise SystemExit(f"duplicate id {record['id']}")
        out[record["id"]] = record
    return out


def stop_markers(meta_path: str | Path = DEFAULT_META) -> list[str]:
    """The markers MnnTranslator.shownText cuts at, as MnnPromptDumpTest wrote
    them to meta.json. Read from the dump, never listed here, so these scripts
    show what the app's own code would."""
    with open(meta_path, encoding="utf-8") as f:
        return json.load(f)["stop_markers"]


def shown(raw: str, markers: list[str]) -> str:
    """MnnTranslator.shownText: the text before the first of each marker, in
    order, then trimmed."""
    text = raw
    for marker in markers:
        cut = text.find(marker)
        if cut >= 0:
            text = text[:cut]
    return text.strip()


def median(values: list[float]) -> float:
    if not values:
        return float("nan")
    ordered = sorted(values)
    mid = len(ordered) // 2
    return ordered[mid] if len(ordered) % 2 else (ordered[mid - 1] + ordered[mid]) / 2


def percentile(values: list[float], fraction: float) -> float:
    if not values:
        return float("nan")
    ordered = sorted(values)
    return ordered[min(len(ordered) - 1, int(round(fraction * (len(ordered) - 1))))]

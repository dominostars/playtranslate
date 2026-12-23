#!/usr/bin/env python3
"""Fetches a catalog entry's model files for the Mac harness.

  python3 scripts/mnn-host/fetch_bundle.py engine-qwen-3-5-2b-mnn [--dest DIR] [--skip visual.mnn ...]

Reads the entry from app/src/main/assets/langpack_catalog.json and downloads
what an install of it holds, from the same URLs the app uses:

  - an entry with `files` (Hy-MT, the OCR packs): every file, each checked
    against its catalog SHA-256;
  - an entry with one zip (`extract: true`: Gemma 4 E2B, Qwen): the zip's
    members, each fetched by its own byte range and checked against the CRC
    the zip records for it. The zip is never stored, and members named with
    --skip are never downloaded. The multimodal encoder files the runtime
    config keeps the app from loading (visual.mnn, audio.mnn and their
    weights) are skipped unless --all is given; skipping them saves about
    0.8 GB on Gemma 4 E2B.

Files land in <dest>/<catalog key>/ (default dest: ~/playtranslate/mnn-host-work/bundles).
Files already there with the right size are kept.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import struct
import sys
import time
import urllib.error
import urllib.request
import zipfile
import zlib
from pathlib import Path

import mnnhost

ROOT = Path(__file__).resolve().parent.parent.parent
CATALOG = ROOT / "app" / "src" / "main" / "assets" / "langpack_catalog.json"
USER_AGENT = "playtranslate-mnn-host/1"
CHUNK = 1 << 20
RETRY_DELAYS_S = (2, 5, 10, 30)

# Encoder files of taobao's multimodal exports. mnn_chat_core.hpp pins
# is_visual / is_audio false, so the engine never opens them.
UNLOADED_ENCODERS = ("visual.mnn", "visual.mnn.weight", "audio.mnn", "audio.mnn.weight")


def open_url(url: str, start: int | None = None, end: int | None = None):
    """GET [url], optionally a byte range (end inclusive). Follows the packs
    host's redirect; retries what a busy host answers."""
    headers = {"User-Agent": USER_AGENT}
    if start is not None:
        headers["Range"] = f"bytes={start}-{'' if end is None else end}"
    last: Exception | None = None
    for delay in (0, *RETRY_DELAYS_S):
        if delay:
            time.sleep(delay)
        try:
            return urllib.request.urlopen(urllib.request.Request(url, headers=headers), timeout=120)
        except urllib.error.HTTPError as e:
            if e.code not in (429, 500, 502, 503, 504):
                raise
            last = e
        except (urllib.error.URLError, TimeoutError) as e:
            last = e
    raise SystemExit(f"giving up on {url}: {last}")


def total_size(url: str) -> int:
    with open_url(url, 0, 0) as response:
        return int(response.headers["Content-Range"].rsplit("/", 1)[1])


class RangeReader:
    """A read-only seekable view of a URL, enough for zipfile to read a zip's
    directory without the zip."""

    def __init__(self, url: str):
        self.url = url
        self.size = total_size(url)
        self.position = 0

    def seekable(self) -> bool:
        return True

    def tell(self) -> int:
        return self.position

    def seek(self, offset: int, whence: int = 0) -> int:
        self.position = offset if whence == 0 else (self.position + offset if whence == 1 else self.size + offset)
        return self.position

    def read(self, n: int = -1) -> bytes:
        if n < 0:
            n = self.size - self.position
        if n <= 0 or self.position >= self.size:
            return b""
        end = min(self.size, self.position + n) - 1
        with open_url(self.url, self.position, end) as response:
            data = response.read()
        self.position += len(data)
        return data


def progress(name: str, done: int, total: int, started: float) -> None:
    rate = done / max(time.time() - started, 0.001) / 1e6
    print(f"\r  {name}: {done / 1e6:8.1f} / {total / 1e6:.1f} MB  {rate:5.1f} MB/s", end="", flush=True)


def fetch_file(url: str, dest: Path, size: int, sha256: str) -> None:
    if dest.exists() and dest.stat().st_size == size:
        print(f"  {dest.name}: present")
        return
    digest = hashlib.sha256()
    done = 0
    started = time.time()
    partial = dest.with_name(dest.name + ".partial")
    with open_url(url) as response, open(partial, "wb") as out:
        while chunk := response.read(CHUNK):
            out.write(chunk)
            digest.update(chunk)
            done += len(chunk)
            progress(dest.name, done, size, started)
    print()
    if done != size or digest.hexdigest() != sha256.lower():
        raise SystemExit(f"{dest.name}: got {done} bytes sha {digest.hexdigest()}, catalog says {size} bytes sha {sha256}")
    partial.rename(dest)


def fetch_zip_member(url: str, info: zipfile.ZipInfo, dest: Path) -> None:
    if dest.exists() and dest.stat().st_size == info.file_size:
        print(f"  {info.filename}: present")
        return
    # The member's bytes start after its local header: 30 fixed bytes, then
    # the name and the extra field, whose lengths the header itself gives.
    with open_url(url, info.header_offset, info.header_offset + 29) as response:
        header = response.read()
    if header[:4] != b"PK\x03\x04":
        raise SystemExit(f"{info.filename}: no local header at {info.header_offset}")
    name_len, extra_len = struct.unpack("<HH", header[26:30])
    start = info.header_offset + 30 + name_len + extra_len
    if info.compress_type == zipfile.ZIP_STORED:
        inflate = None
    elif info.compress_type == zipfile.ZIP_DEFLATED:
        inflate = zlib.decompressobj(-15)
    else:
        raise SystemExit(f"{info.filename}: compression method {info.compress_type} not handled")

    dest.parent.mkdir(parents=True, exist_ok=True)
    partial = dest.with_name(dest.name + ".partial")
    crc = 0
    written = 0
    started = time.time()
    with open_url(url, start, start + info.compress_size - 1) as response, open(partial, "wb") as out:
        while chunk := response.read(CHUNK):
            data = inflate.decompress(chunk) if inflate else chunk
            out.write(data)
            crc = zlib.crc32(data, crc)
            written += len(data)
            progress(info.filename, written, info.file_size, started)
        if inflate:
            data = inflate.flush()
            out.write(data)
            crc = zlib.crc32(data, crc)
            written += len(data)
    print()
    if written != info.file_size or crc != info.CRC:
        raise SystemExit(f"{info.filename}: got {written} bytes crc {crc:08x}, zip says {info.file_size} bytes crc {info.CRC:08x}")
    partial.rename(dest)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("key", help="catalog key, e.g. engine-hy-mt2-1-8b-mnn")
    parser.add_argument("--dest", default=str(mnnhost.WORK_DIR / "bundles"))
    parser.add_argument("--skip", action="append", default=[], help="a zip member (by file name) to leave out")
    parser.add_argument("--all", action="store_true", help="also fetch the encoder files the app never loads")
    parser.add_argument("--list", action="store_true", help="print what the entry holds and stop")
    args = parser.parse_args()

    packs = json.loads(CATALOG.read_text(encoding="utf-8"))["packs"]
    if args.key not in packs:
        raise SystemExit(f"no catalog entry {args.key}")
    entry = packs[args.key]
    dest = Path(args.dest) / args.key

    if entry.get("files"):
        if args.list:
            for f in entry["files"]:
                print(f"{f['size']:>12}  {f['path']}")
            return 0
        dest.mkdir(parents=True, exist_ok=True)
        for f in entry["files"]:
            if f.get("gzip"):
                raise SystemExit(f"{f['path']}: gzip catalog files are not handled here")
            target = dest / f["path"]
            target.parent.mkdir(parents=True, exist_ok=True)
            fetch_file(f["url"], target, f["size"], f["sha256"])
        print(f"{args.key}: {len(entry['files'])} files in {dest}")
        return 0

    url = entry.get("url")
    if not url or not entry.get("extract"):
        raise SystemExit(f"{args.key} is neither a files entry nor an extracted zip")
    skip = set(args.skip) | (set() if args.all else set(UNLOADED_ENCODERS))
    members = [i for i in zipfile.ZipFile(RangeReader(url)).infolist() if not i.is_dir()]
    if args.list:
        for info in members:
            mark = "skip" if Path(info.filename).name in skip else "    "
            print(f"{info.file_size:>12}  {mark}  {info.filename}")
        return 0
    kept = 0
    for info in members:
        if Path(info.filename).name in skip:
            print(f"  {info.filename}: skipped ({info.file_size / 1e6:.1f} MB)")
            continue
        fetch_zip_member(url, info, dest / info.filename)
        kept += 1
    print(f"{args.key}: {kept} of {len(members)} members in {dest}")
    return 0


if __name__ == "__main__":
    sys.exit(main())

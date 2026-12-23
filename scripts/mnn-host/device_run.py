#!/usr/bin/env python3
"""Runs the harness on an Android device, as a shell program beside the app.

  python3 scripts/mnn-host/device_run.py setup
  python3 scripts/mnn-host/device_run.py run --models hymt2 \\
      --bundle hymt3=hymt=~/playtranslate/mnn-host-work/upload/hy-mt3-1.8b-mnn --repeats 2
  python3 scripts/mnn-host/device_run.py collect
  python3 scripts/mnn-host/device_run.py clean

Everything it puts on the device is under /data/local/tmp/pt-mnn-host: the
builds build_android.py made, the prompts, one model copy at a time, and the
outputs. It does not install, start, stop or read the app, and `clean`
removes that one folder and nothing else.

  setup    pushes every build-android-<tag>/device folder and the prompts, and
           runs `mnn_host config` on the device for each: the runtime config it
           prints must equal the Mac build's.
  run      per model: pushes the model, starts one detached job on the device
           (it outlives a dropped cable), waits, pulls the outputs, removes the
           device's model copy. Outputs go to <work>/out/<device>/<tag>/ as
           <model>.<kind>.r<repeat>.jsonl, in the format of the Mac runs, so
           compare.py, flags.py and timing.py read them.
  infer    runs infer_all.py's fixed-graph models (OCR, voice) through each
           runtime on the device and pulls their output tensors to
           <work>/out/<device>/infer-<tag>/, for compare_tensors.py.
  collect  pulls the device's outputs and job logs as they are, after a run
           whose Mac side was interrupted.
  clean    removes /data/local/tmp/pt-mnn-host from the device.

A repeat runs every runtime once; the order of the runtimes turns round on
each repeat, and a pause follows each run, so one runtime is not always the
one measured on a warm device. Each run's start and end are logged with the
battery temperature, the thermal status and whether the screen was on.

The numbers are a shell program's on an otherwise idle device. They compare
two runtimes or two models on that device's CPU; they are not what the app
reaches in the foreground with a game running.
"""
from __future__ import annotations

import argparse
import hashlib
import re
import shlex
import subprocess
import sys
import time
from pathlib import Path

import mnnhost
import run_set

ROOT = "/data/local/tmp/pt-mnn-host"
# Files an export leaves beside a bundle that the runtime never reads.
NOT_BUNDLE_FILES = {"export_args.json", "llm.mnn.json", "README.md", "LICENSE.txt"}
MMAP_LINES = run_set.MMAP_LINES
SAFE_NAME = re.compile(r"^[a-z0-9][a-z0-9.-]*$")


class Device:
    def __init__(self, serial: str | None):
        self.prefix = ["adb"] + (["-s", serial] if serial else [])

    def adb(self, *args: str, timeout: int = 120, check: bool = True) -> str:
        done = subprocess.run([*self.prefix, *args], capture_output=True, text=True, timeout=timeout)
        if check and done.returncode != 0:
            raise SystemExit(f"adb {' '.join(args)[:200]} failed:\n  {(done.stderr or done.stdout).strip()[:600]}")
        return done.stdout

    def sh(self, command: str, timeout: int = 120, check: bool = True) -> str:
        return self.adb("shell", command, timeout=timeout, check=check)

    def push(self, local: Path, remote: str) -> None:
        self.adb("push", str(local), remote, timeout=3600)

    def label(self) -> str:
        model = self.sh("getprop ro.product.model").strip()
        return re.sub(r"[^a-z0-9]+", "-", model.lower()).strip("-") or "device"

    def free_kb(self) -> int:
        return int(self.sh(f"df -k {ROOT} | tail -1").split()[3])


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with open(path, "rb") as f:
        while chunk := f.read(1 << 20):
            digest.update(chunk)
    return digest.hexdigest()


def local_tags() -> dict[str, Path]:
    found = {}
    for folder in sorted(mnnhost.WORK_DIR.glob("build-android-*/device")):
        found[folder.parent.name[len("build-android-"):]] = folder
    return found


def setup(device: Device, args) -> int:
    tags = local_tags()
    if not tags:
        raise SystemExit("no build-android-<tag>/device folder: run build_android.py first")
    print(f"device: {device.sh('getprop ro.product.model').strip()}, "
          f"Android {device.sh('getprop ro.build.version.release').strip()}")
    device.sh(f"mkdir -p {ROOT}/prompts {ROOT}/models {ROOT}/out")
    print(f"free at {ROOT}: {device.free_kb() / 1e6:.1f} GB")
    for prompt_file in sorted((mnnhost.WORK_DIR / "prompts").glob("*.jsonl")):
        device.push(prompt_file, f"{ROOT}/prompts/{prompt_file.name}")
    failed = False
    for tag, folder in tags.items():
        device.sh(f"mkdir -p {ROOT}/bin/{tag}")
        for item in sorted(folder.iterdir()):
            device.push(item, f"{ROOT}/bin/{tag}/{item.name}")
        device.sh(f"chmod 755 {ROOT}/bin/{tag}/mnn_host")
        # The program runs here, and pins the config the Mac build pins.
        mac_host = mnnhost.WORK_DIR / f"build-{tag}" / "mnn_host"
        for extra in ([], ["--mmap-dir", "/x"]):
            on_device = device.sh(f"LD_LIBRARY_PATH={ROOT}/bin/{tag} {ROOT}/bin/{tag}/mnn_host config {' '.join(extra)}",
                                  check=False).strip()
            if not on_device.startswith("{"):
                print(f"  {tag}: FAILED to run on the device: {on_device[:300]!r}")
                failed = True
                break
            if mac_host.exists():
                on_mac = subprocess.run([str(mac_host), "config", *extra], capture_output=True, text=True).stdout.strip()
                if on_mac != on_device:
                    print(f"  {tag}: FAILED: config differs from the Mac build's\n    device {on_device}\n    mac    {on_mac}")
                    failed = True
                    break
        else:
            print(f"  {tag}: runs, config equal to the Mac build's" if mac_host.exists()
                  else f"  {tag}: runs (no Mac build of {tag} to compare its config with)")
    return 1 if failed else 0


def planned_runs(name: str, style: str, tags: list[str], kinds: list[str], repeats: int, limit: int):
    """(tag, output file name, prompt file name, extra arguments, lines expected), in run order."""
    lines = {kind: len(mnnhost.read_jsonl(mnnhost.WORK_DIR / "prompts" / f"{kind}_{style}.jsonl"))
             for kind in ("translate", "ask")}
    cap = lambda count: min(count, limit) if limit else count
    limited = ["--limit", str(limit)] if limit else []
    runs = []
    for repeat in range(1, repeats + 1):
        for tag in (tags if repeat % 2 else list(reversed(tags))):
            def add(kind: str, prompts: str, extra: list[str], expected: int) -> None:
                runs.append((tag, f"{name}.{kind}.r{repeat}.jsonl", f"{prompts}_{style}.jsonl", extra, expected))
            if "reuse" in kinds:
                add("reuse", "translate", limited, cap(lines["translate"]))
            if "ask" in kinds:
                add("ask", "ask", [], lines["ask"])
            if "noreuse" in kinds and name in run_set.MIXED_ATTENTION:
                add("noreuse", "translate", ["--mode", "noreuse", *limited], cap(lines["translate"]))
            if "unarmed" in kinds and name in run_set.MIXED_ATTENTION:
                add("unarmed", "translate", ["--no-snapshot", *limited], cap(lines["translate"]))
            if "mmap" in kinds:
                cache = f"{ROOT}/mmap/{tag}-{name}-r{repeat}"
                mmap = ["--limit", str(MMAP_LINES), "--mmap-dir", cache]
                add("mmap-cold", "translate", mmap, min(lines["translate"], MMAP_LINES))
                add("mmap-warm", "translate", mmap, min(lines["translate"], MMAP_LINES))
    return runs


def job_script(name: str, job: str, runs, cooldown: int) -> str:
    """The device's side of one model's runs. `job` is unique to the launch and
    names the job's files, so neither the job nor the Mac side waiting on it
    can meet a file an earlier job left."""
    out = [
        "#!/system/bin/sh",
        f"LOG={ROOT}/{job}.log",
        f"echo $$ > {ROOT}/{job}.pid",
        # What a timing depends on besides the engine: whether the device is on
        # power, and each CPU group's top frequency now against its hardware
        # top (a group the shell may not read is left out of both lists).
        "power() { cat /sys/class/power_supply/battery/status 2>/dev/null | tr -d ' '; }",
        "freqs() { for d in /sys/devices/system/cpu/cpufreq/policy*; do"
        ' m=$(cat $d/scaling_max_freq 2>/dev/null) || continue; printf %s/ "$m"; done; }',
        "full() { for d in /sys/devices/system/cpu/cpufreq/policy*; do"
        ' cat $d/scaling_max_freq > /dev/null 2>&1 || continue; printf %s/ "$(cat $d/cpuinfo_max_freq)"; done; }',
        # A run starts only on power: on battery the device runs slower (the
        # Thor: 14% in decode, 29% in prefill) and, with its screen off and no
        # host on the cable, far slower still. A cap alone is no reason to
        # wait: the Thor's standing limit is below its hardware top.
        'steady() { [ "$(power)" != Discharging ]; }',
        'gate() { steady && return; echo "WAIT $1 t=$(date +%s) power=$(power) maxfreq=$(freqs) fullfreq=$(full)" >> $LOG;'
        ' until steady; do sleep 15; done; echo "GO $1 t=$(date +%s)" >> $LOG; sleep 30; }',
        'note() { echo "$1 t=$(date +%s)'
        ' battery=$(dumpsys battery | grep -m1 temperature | tr -dc 0-9)'
        " thermal=$(dumpsys thermalservice | grep -m1 'Thermal Status' | tr -dc 0-9)"
        ' wake=$(dumpsys power | grep -m1 mWakefulness= | cut -d= -f2)'
        ' power=$(power) maxfreq=$(freqs) fullfreq=$(full)" >> $LOG; }',
        'echo "JOB model=$(getprop ro.product.model) cpuset=$(cat /proc/self/cpuset)'
        ' cpus=$(grep Cpus_allowed_list /proc/self/status | cut -f2)" >> $LOG',
    ]
    caches = set()
    for tag, file_name, prompts, extra, _ in runs:
        cache = extra[extra.index("--mmap-dir") + 1] if "--mmap-dir" in extra else None
        cold = cache is not None and cache not in caches
        if cold:
            # The cold run starts from an empty folder of its own. A job that
            # was stopped between its cold and its warm run leaves the folder
            # behind with a finished cache in it, and a cold run that met it
            # would load warm under a cold run's name.
            caches.add(cache)
            out.append(f"rm -rf {cache}")
            out.append(f"mkdir -p {cache}")
        out += [
            f"mkdir -p {ROOT}/out/{tag}",
            f"gate {tag}/{file_name}",
            f'note "START {tag}/{file_name}"',
            f"LD_LIBRARY_PATH={ROOT}/bin/{tag} {ROOT}/bin/{tag}/mnn_host chat --model {ROOT}/models/{name}"
            f" --prompts {ROOT}/prompts/{prompts} --out {ROOT}/out/{tag}/{file_name} {' '.join(extra)} >> $LOG 2>&1",
            f'echo "EXIT {tag}/{file_name} $?" >> $LOG',
            f'note "END {tag}/{file_name}"',
        ]
        if cache is not None and not cold:  # the warm run was the folder's last use
            out.append(f"rm -r {cache}")
        out.append(f"sleep {cooldown}")
    out.append(f"touch {ROOT}/{job}.done")
    return "\n".join(out) + "\n"


CONDITION = re.compile(r"^(START|END) (\S+) .*\bpower=(\S*) maxfreq=(\S*) fullfreq=(\S*)", re.M)


def poor_conditions(log: str, run: str) -> str:
    """Why a run's timings do not count: it began or ended on battery, or the
    CPU groups' top frequencies changed under it. Empty when neither."""
    notes = {which: (power, cap) for which, name, power, cap, _ in CONDITION.findall(log) if name == run}
    reasons = [f"on battery at its {which.lower()}" for which, (power, _) in notes.items() if power == "Discharging"]
    if len(notes) == 2 and notes["START"][1] != notes["END"][1]:
        reasons.append(f"CPU top frequencies changed under it ({notes['START'][1]} to {notes['END'][1]})")
    return "; ".join(reasons)


def wait_for_job(device: Device, job: str) -> None:
    shown = ""
    while True:
        try:
            state = device.sh(f"echo answering; ls {ROOT}/{job}.done 2>/dev/null; "
                              f"grep -E '^(START|EXIT|WAIT|GO)' {ROOT}/{job}.log 2>/dev/null | tail -1", timeout=60, check=False)
        except subprocess.TimeoutExpired:
            state = ""
        if f"{job}.done" in state:
            return
        if "answering" not in state:
            last = "(device not answering; the job runs on without the cable)"
        else:
            last = state.strip().splitlines()[-1].replace("answering", "(starting)")
        if last != shown:
            print(f"    {time.strftime('%H:%M:%S')} {last}")
            shown = last
        time.sleep(20)


def refuse_beside_a_job(device: Device) -> None:
    """One job at a time: a second would share the CPU with the first and
    write over its outputs."""
    running = device.sh(
        f'for p in {ROOT}/job-*.pid; do [ -f "$p" ] || continue; [ -f "${{p%.pid}}.done" ] && continue; '
        f'kill -0 "$(cat "$p")" 2>/dev/null && echo "$p"; done', check=False).split()
    if running:
        raise SystemExit(f"a job is still running on the device ({running[0]}): wait for it, then `collect`")


def run(device: Device, args) -> int:
    tags = [t for t in args.tags.split(",") if t] if args.tags else list(local_tags())
    kinds = args.kinds.split(",")
    models: dict[str, tuple[Path | None, str]] = {}
    for name in [n for n in args.models.split(",") if n]:
        key, style = run_set.MODELS[name]
        models[name] = (None, style)
    for spec in args.bundle:
        name, style, folder = spec.split("=", 2)
        models[name] = (Path(folder).expanduser(), style)
    if not models:
        raise SystemExit("name at least one model (--models or --bundle)")
    for name in models:
        if not SAFE_NAME.match(name):
            raise SystemExit(f"model name {name!r}: lower-case letters, digits, dots and dashes only")
    present = device.sh(f"ls {ROOT}/bin 2>/dev/null", check=False).split()
    for tag in tags:
        if tag not in present:
            raise SystemExit(f"runtime {tag} is not on the device: run `device_run.py setup` first")

    refuse_beside_a_job(device)

    out_root = mnnhost.WORK_DIR / "out" / device.label()
    failures: list[str] = []
    for name, (folder, style) in models.items():
        runs = planned_runs(name, style, tags, kinds, args.repeats, args.limit)
        todo = [r for r in runs if not (out_root / r[0] / r[1]).exists()]
        # A warm mmap run needs its cold run before it in the same job: with
        # one of the pair missing, both run again.
        redo = {r[3][r[3].index("--mmap-dir") + 1] for r in todo if "--mmap-dir" in r[3]}
        todo = [r for r in runs if r in todo or ("--mmap-dir" in r[3] and r[3][r[3].index("--mmap-dir") + 1] in redo)]
        print(f"{name}: {len(runs)} runs, {len(runs) - len(todo)} already here")
        if not todo:
            continue
        if folder is None:
            key = run_set.MODELS[name][0]
            subprocess.run([sys.executable, str(Path(__file__).with_name("fetch_bundle.py")), key],
                           check=True, stdout=subprocess.DEVNULL)
            folder = mnnhost.WORK_DIR / "bundles" / key
        files = sorted(f for f in folder.iterdir()
                       if f.is_file() and not f.name.startswith(".") and f.name not in NOT_BUNDLE_FILES)
        size_kb = sum(f.stat().st_size for f in files) // 1024
        # Room for the model, and for each mmap run's cache (as large as the model).
        need_kb = size_kb * (2 if "mmap" in kinds else 1) + 1_000_000
        free_kb = device.free_kb()
        if free_kb < need_kb:
            print(f"  FAILED: the device has {free_kb / 1e6:.1f} GB free, this model needs {need_kb / 1e6:.1f} GB")
            failures.append(name)
            continue
        device.sh(f"mkdir -p {ROOT}/models/{name}")
        # A copy an earlier run left (--keep-model) is used again only when it
        # is this file, by its hash.
        there = dict(line.split()[::-1] for line in
                     device.sh(f"cd {ROOT}/models/{name} && sha256sum * 2>/dev/null", timeout=600, check=False).splitlines()
                     if len(line.split()) == 2)
        to_push = [f for f in files if there.get(f.name) != sha256(f)]
        print(f"  pushing {len(to_push)} of {len(files)} files ({size_kb / 1e6:.2f} GB in all)")
        for f in to_push:
            device.push(f, f"{ROOT}/models/{name}/{f.name}")

        job = f"job-{name}-{time.strftime('%m%d-%H%M%S')}"
        script = out_root / f"{job}.sh"
        script.parent.mkdir(parents=True, exist_ok=True)
        script.write_text(job_script(name, job, todo, args.cooldown), encoding="utf-8")
        device.push(script, f"{ROOT}/{job}.sh")
        # Detached, with no stream left on the adb session, so it outlives the
        # session and the cable. The pid file is the job's first act.
        try:
            device.sh(f"cd {ROOT} && (nohup sh {ROOT}/{job}.sh < /dev/null > /dev/null 2>&1 &)", timeout=30, check=False)
        except subprocess.TimeoutExpired:
            pass
        for _ in range(10):
            if device.sh(f"ls {ROOT}/{job}.pid 2>/dev/null", check=False).strip():
                break
            time.sleep(2)
        else:
            raise SystemExit(f"the job did not start on the device ({ROOT}/{job}.sh); its model copy is still there")
        wait_for_job(device, job)

        log_file = out_root / f"{job}.log"
        device.adb("pull", f"{ROOT}/{job}.log", str(log_file))
        log = log_file.read_text(encoding="utf-8", errors="replace")
        for tag, file_name, _, _, expected in todo:
            target = out_root / tag / file_name
            target.parent.mkdir(parents=True, exist_ok=True)
            pulled = target.with_name(target.name + ".pulled")
            device.adb("pull", f"{ROOT}/out/{tag}/{file_name}", str(pulled), check=False)
            exit_ok = f"EXIT {tag}/{file_name} 0" in log
            written = len(mnnhost.read_jsonl(pulled)) if pulled.exists() else 0
            poor = poor_conditions(log, f"{tag}/{file_name}")
            if exit_ok and written == expected and not poor:
                pulled.rename(target)
                print(f"  {tag}/{file_name}: {written} lines")
            elif exit_ok and written == expected:
                # Complete, but timed on a device in another state: kept under a name no
                # report reads, so the next launch runs it again.
                aside = target.with_name(f"{target.name}.{job}.poor")
                pulled.rename(aside)
                print(f"  {tag}/{file_name}: SET ASIDE as {aside.name}: {poor}")
                failures.append(f"{tag}/{file_name}")
            else:
                print(f"  {tag}/{file_name}: FAILED: exit {'0' if exit_ok else 'not 0'}, "
                      f"{written} lines for {expected} prompts (see {log_file})")
                failures.append(f"{tag}/{file_name}")
        if not args.keep_model:
            device.sh(f"rm -r {ROOT}/models/{name}")
    if failures:
        print(f"FAILED: {', '.join(failures)}")
    return 1 if failures else 0


def infer(device: Device, args) -> int:
    """infer_all.py's runs, on the device: every fixed-graph model the app
    ships (OCR, voice) through each runtime, output tensors pulled to
    <work>/out/<device>/infer-<tag>/ for compare_tensors.py."""
    import infer_all
    refuse_beside_a_job(device)
    tags = [t for t in args.tags.split(",") if t] if args.tags else list(local_tags())
    out_root = mnnhost.WORK_DIR / "out" / device.label()
    device.sh(f"mkdir -p {ROOT}/infer-models")
    fetched: set[str] = set()
    pushed: set[str] = set()
    failures = []
    for item in infer_all.runs():
        if item.pack and item.pack not in fetched:
            subprocess.run([sys.executable, str(Path(__file__).with_name("fetch_bundle.py")), item.pack],
                           check=True, stdout=subprocess.DEVNULL)
            fetched.add(item.pack)
        model = f"{ROOT}/infer-models/{item.model.parent.name}-{item.model.name}"
        if model not in pushed:
            device.push(item.model, model)
            pushed.add(model)
        for tag in tags:
            remote = f"{ROOT}/infer-out/{tag}/{item.name}"
            command = [f"{ROOT}/bin/{tag}/mnn_host", "infer", "--model", model, "--out", remote,
                       "--precision", str(item.precision)]
            for spec in item.inputs:
                command += ["--input", spec]
            if item.module_outputs:
                command += ["--module", "--outputs", ",".join(item.module_outputs)]
            said = device.sh(f"mkdir -p {remote} && LD_LIBRARY_PATH={ROOT}/bin/{tag} {shlex.join(command)} 2>&1; echo EXIT=$?",
                             timeout=600, check=False)
            local = out_root / f"infer-{tag}"
            local.mkdir(parents=True, exist_ok=True)
            ok = said.strip().endswith("EXIT=0")
            if ok:
                device.adb("pull", remote, str(local), check=False)
                ok = (local / item.name / "outputs.jsonl").exists()
            tensors = len(mnnhost.read_jsonl(local / item.name / "outputs.jsonl")) if ok else 0
            print(f"{'ok  ' if ok else 'FAIL'} {tag} {item.name}: {tensors} output tensors")
            if not ok:
                failures.append(f"{tag} {item.name}")
                print("     " + " | ".join(said.strip().splitlines()[-3:])[:300])
    print(f"FAILED: {', '.join(failures)}" if failures else f"every model ran on {', '.join(tags)}")
    return 1 if failures else 0


def collect(device: Device, args) -> int:
    target = mnnhost.WORK_DIR / "out" / device.label() / "collected"
    target.mkdir(parents=True, exist_ok=True)
    device.adb("pull", f"{ROOT}/out", str(target), timeout=3600)
    for log in device.sh(f"ls {ROOT}/job-*.log 2>/dev/null", check=False).split():
        device.adb("pull", log, str(target / Path(log).name))
    print(f"pulled into {target}")
    return 0


def clean(device: Device, args) -> int:
    device.sh(f"rm -r {ROOT}")
    print(f"removed {ROOT} from the device")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--serial", help="adb serial, when more than one device is attached")
    sub = parser.add_subparsers(dest="command", required=True)
    sub.add_parser("setup")
    runner = sub.add_parser("run")
    runner.add_argument("--models", default="", help=f"comma-separated, of: {', '.join(run_set.MODELS)}")
    runner.add_argument("--bundle", action="append", default=[], help="NAME=STYLE=DIR: a model that is not in the catalog")
    runner.add_argument("--tags", default="", help="comma-separated runtimes, default every build pushed by setup")
    runner.add_argument("--kinds", default="reuse", help="comma-separated: reuse, ask, noreuse, unarmed, mmap")
    runner.add_argument("--repeats", type=int, default=1)
    runner.add_argument("--limit", type=int, default=0, help="the first N translation lines only")
    runner.add_argument("--cooldown", type=int, default=60, help="seconds of pause after each run")
    runner.add_argument("--keep-model", action="store_true", help="leave the model copy on the device")
    inferrer = sub.add_parser("infer")
    inferrer.add_argument("--tags", default="", help="comma-separated runtimes, default every build pushed by setup")
    sub.add_parser("collect")
    sub.add_parser("clean")
    args = parser.parse_args()
    device = Device(args.serial)
    return {"setup": setup, "run": run, "infer": infer, "collect": collect, "clean": clean}[args.command](device, args)


if __name__ == "__main__":
    sys.exit(main())

#!/usr/bin/env python3
"""Cross-compiles the harness for an Android device (arm64-v8a).

  python3 scripts/mnn-host/build_android.py --tag 3.6.2
  python3 scripts/mnn-host/build_android.py --tag 3.5.0 \\
      --mnn-src ~/playtranslate/mnn-host-work/MNN-3.5.0-fork -D MNN_CPU_WEIGHT_DEQUANT_GEMM=ON

It configures with what the app's own :mnn build configures with, read from
the app's files and not copied here:

  - the SDK from local.properties, and the NDK, CMake and minSdk that
    mnn/build.gradle.kts names;
  - every `arguments += "-D..."` of mnn/build.gradle.kts, except
    MNN_USE_LOGCAT (the harness prints to its own log; see CMakeLists.txt);
  - the toolchain arguments the Android Gradle plugin adds (system name and
    version, ABI, toolchain file).

`-D NAME=VALUE` adds an argument the app's build no longer passes, for a
runtime it was built with then: the 3.5.0 runtime shipped with
MNN_CPU_WEIGHT_DEQUANT_GEMM=ON, an option 3.6.2 does not have.

The build lands in <work>/build-android-<tag>/, and the four files to push to
a device (mnn_host, libMNN.so, libMNN_Express.so, libllm.so) in its device/
folder; on the device the program runs with LD_LIBRARY_PATH naming that
folder. --tag must start with the version the MNN tree names, so that a
folder cannot be labelled with a runtime it was not built from.
"""
from __future__ import annotations

import argparse
import hashlib
import re
import shutil
import subprocess
import sys
from pathlib import Path

import mnnhost

REPO = Path(__file__).resolve().parents[2]
ABI = "arm64-v8a"
DEVICE_FILES = ("mnn_host", "libMNN.so", "libMNN_Express.so", "libllm.so")


def app_build_settings() -> dict:
    """What mnn/build.gradle.kts and local.properties say the app builds with."""
    gradle = (REPO / "mnn" / "build.gradle.kts").read_text(encoding="utf-8")
    local = (REPO / "local.properties").read_text(encoding="utf-8")

    def one(pattern: str, text: str, what: str) -> str:
        found = re.search(pattern, text, re.MULTILINE)
        if not found:
            raise SystemExit(f"cannot read {what}")
        return found.group(1)

    sdk = Path(one(r"^sdk\.dir=(.+)$", local, "sdk.dir from local.properties"))
    arguments = re.findall(r'^\s*arguments \+= "(-D[^"]+)"', gradle, re.MULTILINE)
    if not arguments:
        raise SystemExit("cannot read the cmake arguments from mnn/build.gradle.kts")
    return {
        "sdk": sdk,
        "ndk": sdk / "ndk" / one(r'ndkVersion = "([^"]+)"', gradle, "ndkVersion"),
        "cmake": sdk / "cmake" / one(r'version = "([^"]+)"', gradle, "the cmake version") / "bin",
        "min_sdk": one(r"minSdk = (\d+)", gradle, "minSdk"),
        "arguments": [a for a in arguments if not a.startswith("-DMNN_USE_LOGCAT=")],
    }


def mnn_version(mnn_src: Path) -> str:
    define = (mnn_src / "include" / "MNN" / "MNNDefine.h").read_text(encoding="utf-8")
    parts = [re.search(rf"#define MNN_VERSION_{name} (\d+)", define) for name in ("MAJOR", "MINOR", "PATCH")]
    if not all(parts):
        raise SystemExit(f"cannot read MNN's version from {mnn_src}")
    return ".".join(p.group(1) for p in parts)


def run(command: list[str], log: Path) -> None:
    with open(log, "w", encoding="utf-8") as out:
        done = subprocess.run(command, stdout=out, stderr=subprocess.STDOUT)
    if done.returncode != 0:
        tail = log.read_text(encoding="utf-8", errors="replace").strip().splitlines()[-25:]
        raise SystemExit(f"FAILED ({log}):\n  " + "\n  ".join(tail))


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--tag", required=True, help="the runtime's version, names the build folder")
    parser.add_argument("--mnn-src", default=str(REPO / "mnn" / "third-party" / "MNN"),
                        help="the MNN tree to build, default the app's submodule")
    parser.add_argument("-D", dest="defines", action="append", default=[],
                        help="NAME=VALUE: an extra cmake argument for this runtime")
    args = parser.parse_args()

    mnn_src = Path(args.mnn_src).expanduser().resolve()
    version = mnn_version(mnn_src)
    if not args.tag.startswith(version):
        raise SystemExit(f"--tag {args.tag} does not name the tree at {mnn_src}, which is MNN {version}")

    app = app_build_settings()
    for needed in (app["ndk"] / "build" / "cmake" / "android.toolchain.cmake", app["cmake"] / "cmake"):
        if not needed.exists():
            raise SystemExit(f"missing {needed}")

    build = mnnhost.WORK_DIR / f"build-android-{args.tag}"
    device = build / "device"
    build.mkdir(parents=True, exist_ok=True)
    configure = [
        str(app["cmake"] / "cmake"),
        f"-S{Path(__file__).resolve().parent}", f"-B{build}", "-GNinja",
        # What the Android Gradle plugin passes for an externalNativeBuild.
        "-DCMAKE_SYSTEM_NAME=Android",
        f"-DCMAKE_SYSTEM_VERSION={app['min_sdk']}",
        f"-DANDROID_PLATFORM=android-{app['min_sdk']}",
        f"-DANDROID_ABI={ABI}",
        f"-DCMAKE_ANDROID_ARCH_ABI={ABI}",
        f"-DANDROID_NDK={app['ndk']}",
        f"-DCMAKE_ANDROID_NDK={app['ndk']}",
        f"-DCMAKE_TOOLCHAIN_FILE={app['ndk'] / 'build' / 'cmake' / 'android.toolchain.cmake'}",
        f"-DCMAKE_MAKE_PROGRAM={app['cmake'] / 'ninja'}",
        f"-DCMAKE_RUNTIME_OUTPUT_DIRECTORY={device}",
        # The app's own arguments, then this runtime's.
        *app["arguments"],
        f"-DMNN_SRC={mnn_src}",
        *(f"-D{define}" for define in args.defines),
    ]
    print(f"MNN {version} at {mnn_src}")
    print("configure: " + " ".join(a for a in configure[4:] if a.startswith("-DMNN") or a.startswith("-DCMAKE_BUILD")
                                    or a.startswith("-DBUILD") or a.startswith("-DCMAKE_SHARED")))
    run(configure, build.with_name(build.name + ".configure.log"))
    run([str(app["cmake"] / "ninja"), "-C", str(build), "mnn_host"], build.with_name(build.name + ".build.log"))

    # The program is linked straight into device/. MNN's Android build puts
    # each library in a folder of its own choosing: gather the three, each
    # built exactly once, beside the program.
    problems = []
    for name in DEVICE_FILES:
        if not name.endswith(".so"):
            continue
        built = [path for path in build.rglob(name) if path.is_file() and path.parent != device]
        if len(built) != 1:
            problems.append(f"{name}: built {len(built)} times in {build}")
            continue
        shutil.copy2(built[0], device / name)

    readelf = next((app["ndk"] / "toolchains" / "llvm" / "prebuilt").glob("*/bin/llvm-readelf"))
    for name in DEVICE_FILES:
        path = device / name
        if not path.exists():
            if not any(problem.startswith(name + ":") for problem in problems):
                problems.append(f"{name}: not in {device}")
            continue
        header = subprocess.run([str(readelf), "-h", "-l", "-d", str(path)], capture_output=True, text=True).stdout
        machine = re.search(r"Machine:\s+(.+)", header).group(1).strip()
        needed = re.findall(r"\(NEEDED\)\s+Shared library: \[([^\]]+)\]", header)
        digest = hashlib.sha256(path.read_bytes()).hexdigest()[:16]
        print(f"  {name}: {path.stat().st_size:,} bytes, {machine}, sha256 {digest}, needs {', '.join(needed)}")
        if "AArch64" not in machine:
            problems.append(f"{name}: built for {machine}")
        # The engine's libraries are held to what the app's packaging check
        # holds its own to (VerifyNoArmElfTlsTask in app/build.gradle.kts): no
        # PT_TLS segment, which is what -femulated-tls leaves. Not the program:
        # an Android executable's startup object always carries an empty one.
        if name.endswith(".so") and re.search(r"^\s*TLS\s", header, re.MULTILINE):
            problems.append(f"{name}: has an ELF thread-local segment, so it was not compiled as the app's is")
    if problems:
        raise SystemExit("FAILED:\n  " + "\n  ".join(problems))
    print(f"device files: {device}")
    return 0


if __name__ == "__main__":
    sys.exit(main())

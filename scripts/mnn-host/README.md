# mnn-host: the app's MNN engine on a Mac, or beside the app on a device

Runs the on-device LLM bundles, the OCR models and the voice model the app
ships, off the device, through the same engine build options, runtime config
and call order as the app. It exists to answer three questions without a
device in hand:

- does a change to the MNN runtime (a submodule bump, a patch) change what a
  shipped model outputs?
- does a new model export behave before it is uploaded or wired in?
- how do the models compare on the same lines (the input to a judge)?

A Mac pass never stands in for a device pass. The Mac's CPU takes different
kernels from a phone's (an M1 has no i8mm, no SVE2, no SME2), so numbers and
even outputs can differ from the Thor's. What the harness holds constant is
everything else.

The same program also builds for Android and runs on a device as a shell
program, on the device's own CPU, without touching the app: see "On an Android
device" below.

## What keeps it the app's engine

| The app | The harness |
|---|---|
| MNN build options: `mnn/src/main/cpp/mnn_engine_options.cmake` | includes the same file |
| Runtime config, system prefill, rewind, generation: `mnn/src/main/cpp/mnn_chat_core.hpp` | includes the same header |
| Prompts: `MnnTranslator.translationPrompt` / `answerPrompt` | reads them from `MnnPromptDumpTest`'s dump |
| Stop markers of the shown text: `MnnTranslator.STOP_MARKERS` | reads them from the dump's `meta.json` |
| OCR and voice sessions: `mnn_infer.cpp` | `mnn_host infer` sets the same session config (four values, restated there) |

## Build

```
cmake -S scripts/mnn-host -B ~/playtranslate/mnn-host-work/build-<tag> -G Ninja
ninja -C ~/playtranslate/mnn-host-work/build-<tag> mnn_host
```

It builds the app's submodule, `mnn/third-party/MNN`, as checked out. Pass
`-DMNN_SRC=<another checkout>` to build the same harness against another
runtime. Keep one build folder per runtime: comparing two runtimes means
running both binaries.

## Prompts

```
PLAYTRANSLATE_MNN_PROMPT_DUMP_DIR=$HOME/playtranslate/mnn-host-work/prompts \
  ./gradlew :app:testDebugUnitTest --tests 'com.playtranslate.translation.mnn.MnnPromptDumpTest' --rerun
```

Writes `translate_<style>.jsonl` (the 500 Persona 5 lines of
`app/src/androidTest/assets/p5_500_ja.json`, Japanese to English) and
`ask_<style>.jsonl` for each prompt style, and `meta.json`. Run it again after
any change to a prompt template.

## Runs

Work files live in `~/playtranslate/mnn-host-work/` (`bundles/`, `prompts/`,
`out/`), outside the repo.

| Script | What it does |
|---|---|
| `fetch_bundle.py <catalog key>` | downloads a catalog entry's model files from the app's own URLs, checked against the catalog hashes; skips the encoder files the app never loads |
| `run_set.py --host <mnn_host> --tag <name>` | runs the shipped LLM bundles (`--kinds reuse,ask,noreuse,unarmed,mmap`) into `out/<tag>/` |
| `compare.py A.jsonl B.jsonl` | line-by-line equality of two runs, raw and as shown |
| `flags.py OUT.jsonl --prompts ...` | the failure flags that need no judge (loops, empties, kana left in the English) |
| `timing.py OUT.jsonl` / `timing.py --logcat FILE` | tokens per second and per-line times, from a harness run or a device's logcat |
| `infer_all.py --host <mnn_host> --out <dir>` | runs every OCR model and the voice model on seeded inputs |
| `compare_tensors.py A B` | compares two `infer_all.py` runs tensor by tensor |
| `reference_hf.py --model <HF folder> ...` | runs a model's original weights through transformers on the same prompts (needs torch; use the export venv) |
| `fidelity.py REF.jsonl NAME=OUT.jsonl ...` | how often each run equals the reference run, and which of two runs follows it more often |
| `judge.py` / `judge_report.py` | the blind LLM judge over several engines' outputs, and its tables and criteria. Through the API it **spends money** (`--dry-run` sends nothing); with `--write-tasks` and `--read-scores` a Claude Code subagent is the judge and the script sends nothing |
| `package_bundle.py` | turns an `llmexport` output into the folder to host and the catalog's `files` list |

`mnn_host` itself (`chat`, `infer`, `config`) is documented at the top of
`mnn_host.cpp`.

## Comparing two runtimes

```
python3 scripts/mnn-host/run_set.py --host .../build-old/mnn_host --tag old
python3 scripts/mnn-host/run_set.py --host .../build-new/mnn_host --tag new
python3 scripts/mnn-host/compare.py out/old/qwen35.reuse.jsonl out/new/qwen35.reuse.jsonl \
    --prompts prompts/translate_qwen35.jsonl
python3 scripts/mnn-host/infer_all.py --host .../build-old/mnn_host --out out/infer-old
python3 scripts/mnn-host/infer_all.py --host .../build-new/mnn_host --out out/infer-new
python3 scripts/mnn-host/compare_tensors.py out/infer-old out/infer-new
```

`run_set.py` runs every bundle in its list by default, Hy-MT3 among them. Hy-MT3's
bundle is in the 3.6.2 exporter's format and a runtime older than 3.6.2 does
not load it: name the others with `--models` on such a build.

For Qwen 3.5 (mixed attention), three outputs must be equal byte for byte on
any runtime that carries the linear-attention snapshot patch: `reuse`,
`noreuse`, and, from MNN 3.6.2 on, `unarmed` (upstream's own replay).

## A new export

```
python3.11 -m venv ~/playtranslate/mnn-host-work/venv-export
~/playtranslate/mnn-host-work/venv-export/bin/pip install "MNN==<the runtime's version>" "transformers==<the model's>" torch onnx
cd mnn/third-party/MNN/transformers/llm/export
~/playtranslate/mnn-host-work/venv-export/bin/python llmexport.py --path <HF model folder> --export mnn \
    --quant_bit 4 --quant_block 64 --dst_path <export folder>
```

The exporter is the submodule's own, and the `MNN` package it converts
through is pinned to the runtime's version: a converter newer than the
runtime can write a model the device fails to load. Hold the export against
the original weights before anything else (`reference_hf.py`, then
`fidelity.py`), run it through `run_set.py --bundle NAME=STYLE=<export folder>`,
and only then `package_bundle.py`.

## On an Android device

The harness cross-compiled with the app's NDK, run from `adb shell` on its
own copies of the models. It never installs, starts, stops or reads the app;
all it puts on the device is `/data/local/tmp/pt-mnn-host`.

```
python3 scripts/mnn-host/build_android.py --tag 3.6.2
python3 scripts/mnn-host/build_android.py --tag 3.5.0 \
    --mnn-src ~/playtranslate/mnn-host-work/MNN-3.5.0-fork -D MNN_CPU_WEIGHT_DEQUANT_GEMM=ON

python3 scripts/mnn-host/device_run.py setup
python3 scripts/mnn-host/device_run.py run --models hymt2,qwen35 --repeats 2
python3 scripts/mnn-host/device_run.py infer
python3 scripts/mnn-host/device_report.py --device ayn-thor
python3 scripts/mnn-host/device_run.py clean
```

`build_android.py` reads the SDK, NDK, CMake, minSdk and cmake arguments from
`local.properties` and `mnn/build.gradle.kts`, so the build follows the app's.
Held against the app's own build of MNN 3.6.2 (the two builds' compile
commands, 2026-12-17): the same 493 engine sources, compiled with the same
flags but one, `MNN_USE_LOGCAT`, which the harness leaves off so that the
engine's messages land in the run's log. A runtime the app no longer builds
takes the arguments it shipped with through `-D`.

`device_run.py run` pushes one model at a time, starts a detached job on the
device, waits, pulls the outputs to `<work>/out/<device>/<tag>/` and removes
the device's model copy (`--keep-model` leaves it for the next run, which
uses it again only if its files hash the same). The outputs are in the Mac
runs' format. Runtimes take turns going first across repeats and each run is
followed by a pause; the job log has the battery temperature, the thermal
status, the screen state, the power state and each CPU group's top frequency
at each run's start and end. `infer` does `infer_all.py`'s OCR and voice
model runs on the device.

Power decides the numbers. A run starts only when the device is on power (the
job waits, and says `WAIT` in its log), and a run that began or ended on
battery, or whose CPU top frequencies changed under it, is set aside as
`*.poor` and run again by the next launch. Both machines need wall power: a
Mac on battery that runs flat stops feeding the device, the USB-C link
reverses, and the device then feeds the Mac from its own battery (met on the
Thor, 2026-12-22: decode fell from 34 to 4 tokens/s inside one run, and 30
lines on battery with the screen on still ran 14% slower in decode and 29% in
prefill). Plugging the Mac in afterwards does not reverse it back; replug the
cable. A frequency cap alone says nothing: the Thor's big cores stand at
2.05 of 2.80 GHz and its prime core at 2.09 of 3.19 GHz in the state every
run here was made in, and a 30-line Hy-MT2 run is the check that the device
is at that state's speed (36.7 decode tokens/s on 3.6.2).

`device_report.py` prints the comparisons: speed per run, old runtime against
new on the same lines, each run's conditions, and how many lines differ
between repeats, runtimes, the mmap and ordinary runs, and the device and the
Mac. It lines a device run up with the Mac run of the same model name, so
give a `--bundle` the name its Mac run has, or tell the report the Mac's name
(`--mac-name hymt3=hymt3-plain`).

What these numbers are: a shell program on an idle device. They compare two
runtimes, or two models, on that device's CPU. They are not the app's speed in
the foreground with a game running, and a shell program may be scheduled on
other cores than a foreground app is (the job log's first line has the cores
it was allowed). The app's screens, its downloads and switches, and its Kotlin
layer are not exercised at all.

Three things the build has to know, each found the hard way:

- CMake's Android platform drops run paths, so the program finds its
  libraries through `LD_LIBRARY_PATH`.
- MNN's Android build writes its libraries to `build-mnn/OFF/arm64-v8a/`
  (`NATIVE_LIBRARY_OUTPUT` unset), wherever the build was told to put them.
- An Android executable always carries an empty thread-local segment from its
  startup object; the no-ELF-thread-locals check applies to the libraries.

## A device's timing lines

Per generation the app logs, with counts only and never text:

```
mnn-chat:      MNN-TIMING tokens: prompt=30 prefill=139ms generated=8 decode=171ms
MnnTranslator: MNN-TIMING inference: firstAfterLoad=false style=... elapsed=331ms chars=15
```

To compare two builds on a device: network off, one offline model switched
on, play the same scene on each build, and save each logcat to a file
(`adb logcat -d > thor-hymt2-old.txt`). `timing.py --logcat` summarises one
file. Save one file per model, since the tokens line does not name its model.

## Known gaps

Found in a review on 2026-12-22 and not fixed. None of them touched the runs
of December 2026 (every stored bundle file was hashed against the catalog,
every device output has the line count its name promises, and every tensor
file has the length its shape needs), but each can mislead a later run:

- `fetch_bundle.py` takes a file that is already there on its size alone. A
  catalog entry whose hash changed at the same size would run on the old
  bytes, and that is no rare case: the Hy-MT weight files of three
  generations are the same size to the byte. Delete the bundle's folder to
  fetch it again.
- `device_run.py run` skips a run whose output file exists, whatever its
  length. After a run with `--limit 30`, a run without the limit finds the
  30-line file and does nothing. Keep a trial under another name, or move its
  file away first.
- `compare_tensors.py` compares two payloads over their shared length, so a
  `.bin` that was cut short can pass. Check the file sizes after a run that
  was interrupted.

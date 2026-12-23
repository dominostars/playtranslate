#pragma once

// The JNI-free core of mnn_chat.cpp: the runtime config the app pins on every
// on-device LLM, and the three engine sequences built on it (system prefill,
// rewind, generation).
//
// Two callers: mnn_chat.cpp (the app's JNI layer) and scripts/mnn-host (the Mac
// harness that runs shipped bundles off the device). They share this header so
// that a harness run IS the app's configuration and call order; a harness with
// its own copy of either measures something the app does not run. Nothing here
// may depend on JNI or on Android: no logging, no globals. Callers log.

#include <cstdint>
#include <sstream>
#include <string>

#include "llm/llm.hpp"

namespace ptmnn {

using MNN::Transformer::Llm;
using MNN::Transformer::LlmContext;
using MNN::Transformer::LlmStatus;

// Escape a string for safe embedding as a JSON string value. Android file
// paths under noBackupFilesDir never contain quotes/backslashes in practice,
// but we escape defensively so the dynamically-built runtime config handed to
// Llm::set_config() can never be malformed JSON (the path is the only
// runtime-variable substring).
inline std::string jsonEscapeString(const std::string &s) {
    std::string out;
    out.reserve(s.size() + 8);
    for (char c : s) {
        if (c == '"' || c == '\\') out.push_back('\\');
        out.push_back(c);
    }
    return out;
}

// The runtime config applied with Llm::set_config() before Llm::load().
// `mmapDir` is the per-model mmap weight-cache dir; empty = mmap disabled (the
// anonymous-weights path).
//
// KV reuse + raw prompt feed + greedy sampling + normal precision.
//
// reuse_kv=true: `generate_init` won't wipe the KV between calls, so
//   `eraseHistory(sys_pos, current)` in `rewindToSystem` actually preserves
//   the system-prompt prefill across translations.
//
// use_template=false: skip MNN's `apply_chat_template`. The taobao-mnn
//   Qwen2.5-1.5B ships without a jinja `chat_template`; the fallback in
//   `Tokenizer::apply_chat_template` bare-concatenates message contents and
//   strips role markers (`<|im_start|>` etc.) — degenerate output. We build
//   the full envelope in Kotlin (`QwenChatTemplate.systemBlock` /
//   `userBlock` add `<|im_start|>system\n…<|im_end|>\n` /
//   `<|im_start|>user\n…<|im_end|>\n<|im_start|>assistant\n`) and feed the
//   engine the raw token stream via `Llm::response(string, ...)`.
//
// sampler_type=greedy: deterministic max-likelihood selection. Matches
//   :llama's `DEFAULT_SAMPLER_TEMP=0.0f` in ai_chat.cpp and the spike's
//   `config_reuse.json` recipe. MNN's default sampler is temperature/top-p
//   which adds non-determinism the translation pipeline doesn't want and
//   runs slower per token.
//
// precision=normal: full-precision accumulation. The taobao-mnn bundles
//   default to `precision: low` (aggressive fp16 throughout), which on the
//   2B-class CJK->EN models flips enough logits to yield short, clipped,
//   sometimes meaning-reversed translations — the quality "trap" the
//   Gemma 4 E2B spike isolated (mnn-spike/SPIKE_REPORT.md, "`precision: low`
//   is a TRAP"). The validated `config_reuse.json` recipe uses `normal`;
//   without pinning it here the bundle's `low` default silently wins and
//   the on-device translations regress even though the prompt is correct.
//
// Each shipped model's `config.json` typically carries these values, but
// the canonical source for some entries (e.g. the Hunyuan-MT 1.5 bundle
// fetched directly from wangjazz/Hunyuan-MT1.5-1.8B-MNN via the
// MultiFile downloader strategy) is upstream, not us — so the local
// config.json reflects upstream choices, not ours. set_config() is
// a belt-and-suspenders override that pins our preferred runtime config
// regardless of what the upstream `config.json` happens to contain.
//
// MUST be set BEFORE load(): MNN constructs the sampler AND configures the
// backend precision during load() from whatever config is set then, so
// setting `sampler_type` / `precision` afterwards leaves the defaults
// (mixed/temperature sampler, the bundle's precision) in place. reuse_kv /
// use_template are read per-call and tolerate either order, but pinning
// all four pre-load keeps the contract uniform.
//
// When an mmap dir is supplied, add `use_mmap` + `tmp_path` so MNN maps the
// (rearranged) weights from disk as reclaimable file-backed pages instead of
// holding them in anonymous RAM — the kernel can then page them out under
// pressure instead of OOM-killing us.
//
// `mmap_size: 4096` (~4 GiB) is load-bearing, not a tuning knob. The default
// 1024 (1 GiB) splits the ~3 GB model across 3 `.static` chunks, and the warm
// restore then SIGSEGV'd (SEGV_ACCERR) in createExecutionWithExternal reading
// an external-weight offset across a chunk boundary. A single chunk large
// enough to hold the whole model removes the boundary entirely — a structural
// fix, not a device-specific workaround. Validated cold→warm with no crash
// across Gemma E2B, Hunyuan-MT and Qwen 3.5 on an SD 8 Gen 2 on 2026-06-05,
// i.e. at the bundles' `precision: low` (before the pin above) and with the
// multimodal encoders still being loaded — the combination the `is_visual`
// / `is_audio` note below retires. Warm reloads run ~0.2–0.3 s vs ~3–4 s
// cold. `use_cached_mmap: true` keeps the rearranged cache on disk so warm
// reloads reuse it; `kvcache_mmap` stays false (KV cache in RAM).
//
// Caveat: a native warm-restore crash can't fall through in-process, and the
// cache persists across launches, so a regression would re-crash on the next
// launch's first load too. Treated as structural (single-device validation
// above) — re-validate warm loads on new SoC / precision classes before a
// wide rollout.
//
// is_visual=false / is_audio=false: never load the multimodal encoders.
//   The Gemma 4 E2B and Qwen 3.5 2B bundles are taobao's multimodal exports
//   (`llm_config.json` sets `is_visual` / `is_audio`; `visual.mnn` and, for
//   E2B, `audio.mnn` ship alongside), so `Llm::createLLM` builds an `Omni`
//   whose `load()` also loads the vision (and audio) encoders through a
//   SECOND RuntimeManager. Translation is text-only and those encoders never
//   run; on the anon path they only cost RAM (E2B: ~816 MB of encoder
//   weights, Qwen 3.5: ~196 MB), on the mmap path they are harmful. MNN keys
//   the weight cache solely by `<precision>_<memory>_<power>` (the model-UUID
//   part of the prefix is commented out upstream) and validates it by the
//   mere presence of a `sync.static` marker; the bundles' `mllm` block says
//   `precision: normal`, which the pin above makes the LLM's precision too,
//   so both runtimes opened the SAME `.static` chunk and shared the SAME
//   marker. A cold load had the encoders overwrite the LLM's cached weights
//   from offset 0 (MAP_SHARED); a warm load had the audio encoder trust the
//   LLM's marker, take MNN's cached-mmap path and hand raw externalized ops
//   to CPU creators that cannot cope — fp16 convs with the bias externalized
//   make `Convolution1x1Strassen` log "Alloc Bias" and bail, and
//   `CPUConvolutionDepthwiseCreator` dereferences the missing bias: the
//   SIGSEGV in `Omni::load` seen in the field on 3.1.1. With both flags
//   false `Omni::load` skips the encoder loads entirely; the processor
//   RuntimeManager it still creates opens no cache file (chunk files are
//   created on the first static allocation, which needs a loaded module).
//   Caches those versions left behind are retired by the layout stamp in
//   `MmapWeightCache` on the Kotlin side. `set_config` merges over
//   `llm_config.json` (scalars overwrite), so this override wins.
//
// Built by concatenation; the object's closing brace is appended by the
// `+= "}"` below, so the first literal deliberately ends with an OPEN object
// (…false, no `}`) — every value IS closed. Final JSON:
//   no mmap: {"reuse_kv": true, "use_template": false, "sampler_type": "greedy", "precision": "normal", "is_visual": false, "is_audio": false}
//   w/ mmap: {…, "use_mmap": true, "use_cached_mmap": true, "mmap_size": 4096, "tmp_path": "<dir>"}
inline std::string runtimeConfigJson(const std::string &mmapDir) {
    std::string runtime_config =
        R"({"reuse_kv": true, "use_template": false, "sampler_type": "greedy", "precision": "normal", "is_visual": false, "is_audio": false)";
    if (!mmapDir.empty()) {
        runtime_config += R"(, "use_mmap": true, "use_cached_mmap": true, "mmap_size": 4096, "tmp_path": ")" + jsonEscapeString(mmapDir) + R"(")";
    }
    runtime_config += "}";
    return runtime_config;
}

// What a system prefill left behind.
struct SystemPrefill {
    // History length after the block: the boundary `rewindToSystem` rewinds to.
    size_t boundary = 0;
    // False when the engine reported INTERNAL_ERROR after the prefill.
    bool ok = false;
};

// Prefill `block` as a context of its own and pin its end as the rewind
// boundary.
//
// A system prompt starts a context of its own. Under reuse_kv the engine
// keeps its history from call to call (`generate_init` clears nothing), so
// without the reset a block that replaces another (a changed language pair, an
// edited template, an Ask answer's prompt after a translation's) would be
// prefilled AFTER the old block and the last turn, and the boundary
// recorded below would pin all of it under every later turn until the
// model is unloaded: translations conditioned on a question and its
// answer, and a context that grows with every change. `Llm::reset()`
// marks the whole history for removal by this prefill; for a
// mixed-attention model (Qwen 3.5) it also drops the pending restore of
// the old boundary's snapshot, and the linear layers zero their state on
// a prefill that removes everything (`previous == remove`,
// CPULinearAttention). On the first prefill after a load there is nothing
// to remove.
inline SystemPrefill prefillSystem(Llm &llm, const std::string &block) {
    llm.reset();

    // Prefill only — max_new_tokens=0 stops generation immediately after the
    // forward pass ingests the prompt tokens. The post-prefill KV position is
    // the rewind boundary for subsequent `eraseHistory` calls (analogous to
    // llama.cpp's `system_prompt_position`).
    std::ostringstream sink;
    llm.response(block, &sink, nullptr, /*max_new_tokens=*/0);

    SystemPrefill result;
    result.boundary = llm.getCurrentHistory();
    // Snapshot the linear-attention (gated delta rule) recurrent state at this
    // system boundary so each rewind's eraseHistory rewinds the SSM state here
    // too — eraseHistory only rewinds the positional KV cache, which is enough
    // for full-attention models but leaves a mixed-attention model (Qwen 3.5)
    // polluted across turns. No-op for non-linear models (Qwen 2.5 / Gemma /
    // HyMt): no snapshot buffers are ever allocated.
    llm.snapshotLinearState();

    // RUNNING and *_FINISHED are both benign here (max_new_tokens=0 makes the
    // engine transition to MAX_TOKENS_FINISHED right after the prefill).
    const LlmContext *ctx = llm.getContext();
    result.ok = !(ctx && ctx->status == LlmStatus::INTERNAL_ERROR);
    return result;
}

// What `rewindToSystem` did, for the caller's log line.
struct Rewind {
    enum Kind {
        // No boundary pinned: the whole context was reset. Equivalent to
        // llama.cpp's `llama_memory_clear` + `chat_msgs.clear()` fallback path.
        FullReset,
        // History [boundary, current) was erased.
        Erased,
        // Already at the boundary.
        Nothing,
    };
    Kind kind = Nothing;
    size_t current = 0;
};

// Drop everything after the system block, keeping its prefill: the MNN
// equivalent of llama.cpp's `llama_memory_seq_rm`.
inline Rewind rewindToSystem(Llm &llm, size_t boundary) {
    Rewind result;
    if (boundary == 0) {
        llm.reset();
        result.kind = Rewind::FullReset;
        return result;
    }
    result.current = llm.getCurrentHistory();
    if (result.current > boundary) {
        llm.eraseHistory(boundary, result.current);
        result.kind = Rewind::Erased;
    }
    return result;
}

// One generation's text and what it cost. The token counts and times are the
// engine's own (`LlmContext`, reset at the start of every `response`), so two
// runs can be compared per token even when their outputs differ in length.
struct Generation {
    std::string text;
    LlmStatus status = LlmStatus::NOT_LOADED;
    int promptTokens = 0;
    int64_t prefillUs = 0;
    int generatedTokens = 0;
    int64_t decodeUs = 0;
};

// Run `prompt` as the next turn to at most `maxNewTokens`.
//
// Unlike llama.cpp's per-token `generateNextToken` surface, MNN's public
// `Llm::response` API is blocking — it runs prefill + the entire generation
// loop synchronously and writes the decoded text to the supplied
// `std::ostream`.
inline Generation generate(Llm &llm, const std::string &prompt, int maxNewTokens) {
    std::ostringstream sink;
    llm.response(prompt, &sink, nullptr, maxNewTokens);

    Generation result;
    result.text = sink.str();
    if (const LlmContext *ctx = llm.getContext()) {
        result.status = ctx->status;
        result.promptTokens = ctx->prompt_len;
        result.prefillUs = ctx->prefill_us;
        result.generatedTokens = ctx->gen_seq_len;
        result.decodeUs = ctx->decode_us;
    }
    return result;
}

} // namespace ptmnn

#include <jni.h>
#include <android/log.h>
#include <string>
#include <sstream>
#include <memory>

#include "logging.h"
#include "llm/llm.hpp"
#include "mnn_chat_core.hpp"

using MNN::Transformer::Llm;
using MNN::Transformer::LlmStatus;

// Process-wide singleton state. Mirrors the global pattern :llama/ai_chat.cpp
// uses for llama.cpp's `g_model / g_context / g_batch`; the Kotlin side
// (`MnnChatImpl`) is a process-singleton too and serializes all JNI calls
// through `mnnDispatcher`, so cross-thread access here is not a concern.
//
// `g_llm` owns the underlying engine; resetting it triggers `Llm`'s
// destructor which frees the loaded model + KV cache. `g_system_prompt_position`
// is the post-prefill KV index recorded by `processSystemPrompt`; the
// `nativeResetForNextPrompt` path rewinds to this boundary via
// `Llm::eraseHistory(begin, end)`, the MNN equivalent of llama.cpp's
// `llama_memory_seq_rm`. Spike: mnn-spike/SPIKE_REPORT.md.
//
// The runtime config and the engine sequences themselves (system prefill,
// rewind, generation) live in mnn_chat_core.hpp, which the Mac harness
// (scripts/mnn-host) shares; this file is the JNI surface over them.
static std::unique_ptr<Llm> g_llm;
static size_t g_system_prompt_position = 0;

// ----------------------------------------------------------------------------
// Lifecycle
// ----------------------------------------------------------------------------

extern "C"
JNIEXPORT void JNICALL
Java_com_playtranslate_mnn_internal_MnnChatImpl_init(
        JNIEnv * /*env*/, jobject /*unused*/, jstring /*nativeLibDir*/) {
    // MNN built with MNN_USE_LOGCAT=ON wires `MNN_PRINT` straight to
    // __android_log_print under MNN's own tag. Unlike llama.cpp (which needs
    // `ggml_backend_load_all_from_path` to dlopen the CPU variant .so's),
    // MNN's backends are in-process — nothing to load here.
    LOGi("MNN JNI initialized");
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_playtranslate_mnn_internal_MnnChatImpl_load(
        JNIEnv *env, jobject /*unused*/, jstring jconfig_path) {
    const char *config_path = env->GetStringUTFChars(jconfig_path, nullptr);
    LOGi("Llm::createLLM from %s", config_path);
    Llm *llm = Llm::createLLM(std::string(config_path));
    env->ReleaseStringUTFChars(jconfig_path, config_path);
    if (!llm) {
        LOGe("Llm::createLLM returned null");
        return 1;
    }
    g_llm.reset(llm);
    g_system_prompt_position = 0;
    return 0;
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_playtranslate_mnn_internal_MnnChatImpl_prepare(
        JNIEnv *env, jobject /*unused*/, jstring jmmap_dir) {
    if (!g_llm) {
        LOGe("prepare(): no llm loaded");
        return 1;
    }
    // Per-model mmap weight-cache dir supplied by MnnChatImpl.loadModel.
    // Empty string = mmap disabled (the legacy anonymous-weights path).
    const char *mmap_dir_c = env->GetStringUTFChars(jmmap_dir, nullptr);
    std::string mmap_dir(mmap_dir_c ? mmap_dir_c : "");
    if (mmap_dir_c) env->ReleaseStringUTFChars(jmmap_dir, mmap_dir_c);
    // The pinned runtime config (KV reuse, raw prompt feed, greedy sampling,
    // normal precision, no multimodal encoders, and the mmap keys when a dir
    // is supplied): what each key is for is documented on runtimeConfigJson.
    // It MUST be set before load().
    const std::string runtime_config = ptmnn::runtimeConfigJson(mmap_dir);
    if (!g_llm->set_config(runtime_config)) {
        if (!mmap_dir.empty()) {
            // mmap was requested because the device is below the resident-memory
            // floor, where the caller deliberately avoids the anonymous-weights
            // load (it can OOM-kill us). If set_config didn't apply, use_mmap /
            // tmp_path never took effect and load() would silently load anon —
            // exactly that OOM path, with no chance to fall through. Fail instead,
            // so MnnChatImpl throws and the waterfall drops to a lighter backend.
            LOGe("Llm::set_config failed with mmap requested; refusing anonymous fallback");
            return 3;
        }
        LOGw("Llm::set_config failed; relying on bundled config.json values");
    }
    LOGi("Llm::load() (weights + module init), mmap=%s", mmap_dir.empty() ? "off" : "on");
    if (!g_llm->load()) {
        LOGe("Llm::load() returned false");
        return 2;
    }
    return 0;
}

extern "C"
JNIEXPORT void JNICALL
Java_com_playtranslate_mnn_internal_MnnChatImpl_unload(
        JNIEnv * /*env*/, jobject /*unused*/) {
    if (g_llm) {
        LOGi("Llm unload (destructor)");
        g_llm.reset();
        g_system_prompt_position = 0;
    }
}

extern "C"
JNIEXPORT void JNICALL
Java_com_playtranslate_mnn_internal_MnnChatImpl_shutdown(
        JNIEnv * /*env*/, jobject /*unused*/) {
    // MNN has no global backend-free analog to llama_backend_free(); per-Llm
    // destruction (via the unique_ptr's reset in unload()) covers everything.
    // Kept symmetric with :llama's `shutdown` JNI entry so the Kotlin facade
    // can mirror the lifecycle methods 1:1.
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_playtranslate_mnn_internal_MnnChatImpl_systemInfo(
        JNIEnv *env, jobject /*unused*/) {
    return env->NewStringUTF("MNN (Module API, Express runtime)");
}

// ----------------------------------------------------------------------------
// Prompt processing
// ----------------------------------------------------------------------------

extern "C"
JNIEXPORT jint JNICALL
Java_com_playtranslate_mnn_internal_MnnChatImpl_processSystemPrompt(
        JNIEnv *env, jobject /*unused*/, jstring jsystem_prompt) {
    if (!g_llm) {
        LOGe("processSystemPrompt: no llm loaded");
        return 1;
    }
    const char *sys = env->GetStringUTFChars(jsystem_prompt, nullptr);
    std::string sys_str(sys);
    env->ReleaseStringUTFChars(jsystem_prompt, sys);

    // A system prompt starts a context of its own: reset, prefill, pin the
    // boundary, snapshot the linear-attention state (ptmnn::prefillSystem).
    const ptmnn::SystemPrefill prefill = ptmnn::prefillSystem(*g_llm, sys_str);
    g_system_prompt_position = prefill.boundary;
    LOGi("processSystemPrompt: prefill complete, history=%zu", g_system_prompt_position);

    if (!prefill.ok) {
        LOGe("processSystemPrompt: INTERNAL_ERROR after prefill");
        return 2;
    }
    return 0;
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_playtranslate_mnn_internal_MnnChatImpl_nativeProcessRawPrefix(
        JNIEnv *env, jobject /*unused*/, jstring jprefix) {
    // With use_template:false the engine accepts pre-formatted text directly.
    // For MNN we don't need a separate `processRawPrefix` vs.
    // `processSystemPrompt` code path (llama.cpp needed it because its chat
    // template was layered on top of `setSystemPrompt`); both routes do the
    // same thing here. Kept for InferenceEngine parity with :llama so the
    // Gemma3Prefix path can compile, even though the migration plan currently
    // only routes Qwen-MNN through the StandardChat path (gemma-3 on MNN is
    // blocked by alibaba/MNN#4463).
    return Java_com_playtranslate_mnn_internal_MnnChatImpl_processSystemPrompt(env, nullptr, jprefix);
}

extern "C"
JNIEXPORT jint JNICALL
Java_com_playtranslate_mnn_internal_MnnChatImpl_nativeResetForNextPrompt(
        JNIEnv * /*env*/, jobject /*unused*/) {
    if (!g_llm) {
        LOGe("nativeResetForNextPrompt: no llm loaded");
        return 1;
    }
    const ptmnn::Rewind rewind = ptmnn::rewindToSystem(*g_llm, g_system_prompt_position);
    switch (rewind.kind) {
        case ptmnn::Rewind::FullReset:
            LOGv("resetForNextPrompt: full Llm::reset() (no system prompt)");
            break;
        case ptmnn::Rewind::Erased:
            LOGv("resetForNextPrompt: erase KV [%zu, %zu)",
                 g_system_prompt_position, rewind.current);
            break;
        case ptmnn::Rewind::Nothing:
            break;
    }
    return 0;
}

// ----------------------------------------------------------------------------
// User-prompt generation
//
// Unlike llama.cpp's per-token `generateNextToken` JNI surface, MNN's public
// `Llm::response` API is blocking — it runs prefill + the entire generation
// loop synchronously and writes the decoded text to the supplied
// `std::ostream`. We mirror that here as a single blocking JNI call that
// returns the full assistant text; the Kotlin facade emits it as one Flow
// item so callers see the same `Flow<String>` shape as the llama path. For
// translation the difference is invisible (the translator concatenates
// everything into one StringBuilder anyway), and we avoid having to
// reimplement sampling + tokenization on the Kotlin side.
// ----------------------------------------------------------------------------

static jstring blocking_response(
        JNIEnv *env, const std::string &prompt, jint n_predict) {
    if (!g_llm) {
        LOGe("blocking_response: no llm loaded");
        return env->NewStringUTF("");
    }

    const ptmnn::Generation gen = ptmnn::generate(*g_llm, prompt, n_predict);

    // Token counts and times for this generation, the engine's own. The
    // Kotlin side's "MNN-TIMING inference" line has wall time and source
    // characters only, which cannot compare two builds whose outputs differ in
    // length; tokens per second can. Counts only, never text.
    LOGi("MNN-TIMING tokens: prompt=%d prefill=%lldms generated=%d decode=%lldms",
         gen.promptTokens, static_cast<long long>(gen.prefillUs / 1000),
         gen.generatedTokens, static_cast<long long>(gen.decodeUs / 1000));

    if (gen.status == LlmStatus::INTERNAL_ERROR) {
        LOGe("response: INTERNAL_ERROR");
        // Surface as a Java RuntimeException so the Flow rejects rather
        // than completing with a partial / empty result, matching the
        // recovery pattern in :llama's generateNextToken.
        jclass rte = env->FindClass("java/lang/RuntimeException");
        if (rte) env->ThrowNew(rte, "MNN Llm response failed (INTERNAL_ERROR)");
        return nullptr;
    } else if (gen.status == LlmStatus::TIMEOUT) {
        LOGw("response: TIMEOUT (returning partial result)");
    }

    return env->NewStringUTF(gen.text.c_str());
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_playtranslate_mnn_internal_MnnChatImpl_processUserPromptBlocking(
        JNIEnv *env, jobject /*unused*/, jstring juser_prompt, jint n_predict) {
    const char *user = env->GetStringUTFChars(juser_prompt, nullptr);
    std::string prompt_str(user);
    env->ReleaseStringUTFChars(juser_prompt, user);
    return blocking_response(env, prompt_str, n_predict);
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_playtranslate_mnn_internal_MnnChatImpl_nativeProcessRawSuffixBlocking(
        JNIEnv *env, jobject /*unused*/, jstring jsuffix, jint n_predict) {
    // Same code path as processUserPromptBlocking — with use_template:false the
    // distinction (templated user prompt vs. raw suffix) collapses on the
    // engine side. The Kotlin facade keeps the two methods separate to mirror
    // :llama's InferenceEngine surface and let the LlamaTranslator's
    // Gemma3Prefix path port unchanged.
    const char *suffix = env->GetStringUTFChars(jsuffix, nullptr);
    std::string suffix_str(suffix);
    env->ReleaseStringUTFChars(jsuffix, suffix);
    return blocking_response(env, suffix_str, n_predict);
}

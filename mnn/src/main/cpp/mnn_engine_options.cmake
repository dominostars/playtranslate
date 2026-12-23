# Which parts of MNN the app's on-device engine is built from.
#
# Included by two builds: the Android library (mnn/src/main/cpp/CMakeLists.txt)
# and the Mac harness (scripts/mnn-host/CMakeLists.txt), so that the harness
# runs the engine the app ships, option for option. Android packaging choices
# (logcat, shared libs, emulated TLS, page size) are not engine options and
# stay in the Android CMakeLists.
#
# Every line is a cache default, not FORCE: a -D on the command line (Gradle
# passes the user-facing ones from mnn/build.gradle.kts) wins.
#
# Qwen-only build: no vision/audio/diffusion (those require additional
# MNN sub-trees, and the TG-on-MNN multimodal path is blocked upstream
# by alibaba/MNN#4463 anyway).
set(MNN_BUILD_LLM               ON  CACHE BOOL "")
set(MNN_LOW_MEMORY              ON  CACHE BOOL "")
set(MNN_ARM82                   ON  CACHE BOOL "")
# OpenCL backend dropped after a Thor benchmark (Adreno 740, SD 8 Gen 2,
# Qwen 2.5 1.5B Q4): with a warm kernel cache OpenCL was 2.23× slower at
# prefill (80 vs 178 tok/s) and 2.67× slower at decode (14.6 vs 39 tok/s);
# cold runs paid an extra 12 s of kernel JIT. Decode is bandwidth-bound on
# mobile (shared DRAM with the CPU), so the GPU's compute headroom doesn't
# help, and the OpenCL Q4 path is less tuned than MNN's NEON/i8mm CPU path.
# Re-enable by flipping back to ON + a clean :mnn rebuild — no other code
# changes needed.
set(MNN_OPENCL                  OFF CACHE BOOL "")
set(MNN_SUPPORT_TRANSFORMER_FUSE ON CACHE BOOL "")
set(MNN_BUILD_LLM_OMNI          OFF CACHE BOOL "")
set(MNN_BUILD_OPENCV            OFF CACHE BOOL "")
set(MNN_BUILD_AUDIO             OFF CACHE BOOL "")
set(MNN_IMGCODECS               OFF CACHE BOOL "")
set(MNN_BUILD_DIFFUSION         OFF CACHE BOOL "")
set(MNN_LLM_BUILD_DEMO          OFF CACHE BOOL "")
set(LLM_SUPPORT_HTTP_RESOURCE   OFF CACHE BOOL "")
# KleidiAI's CMake setup resolves source paths via CMAKE_SOURCE_DIR which,
# inside our add_subdirectory'd build, points at :mnn/src/main/cpp/ rather
# than MNN's third-party root — so it tries to load
# `mnn/src/main/cpp/source/backend/cpu/kleidiai/*.cpp` and fails. We don't
# need KleidiAI (Arm's specialized matmul accelerator) for the Qwen / E2B
# CPU path; explicit OFF.
set(MNN_KLEIDIAI                OFF CACHE BOOL "")

# Every key mnn_chat_core.hpp pins through Llm::set_config must be a key this
# MNN reads. set_config merges whatever it is given and ignores a key nothing
# reads, so a key upstream renamed would drop its pin (the precision, the
# single mmap chunk, the encoder switches) with no error anywhere: translations
# would get worse, or a warm mmap load would crash, on a build that looks fine.
# A build error here instead. The keys are read out of the header's own
# literals, so a key added there is checked without a second list to keep.
# Both including builds set MNN_SRC before the include.
set(_pt_chat_core ${CMAKE_CURRENT_LIST_DIR}/mnn_chat_core.hpp)
set(_pt_llmconfig ${MNN_SRC}/transformers/llm/engine/src/llmconfig.hpp)
file(STRINGS ${_pt_chat_core} _pt_config_literals REGEX "R\"\\(")
string(REGEX MATCHALL "\"[a-z_]+\": " _pt_config_keys "${_pt_config_literals}")
list(REMOVE_DUPLICATES _pt_config_keys)
list(LENGTH _pt_config_keys _pt_config_key_count)
if(_pt_config_key_count LESS 10)
    message(FATAL_ERROR
            "Found ${_pt_config_key_count} runtime-config keys in ${_pt_chat_core}, expected at least 10: "
            "the key check in mnn_engine_options.cmake no longer reads runtimeConfigJson's literals.")
endif()
file(READ ${_pt_llmconfig} _pt_llmconfig_text)
foreach(_pt_key IN LISTS _pt_config_keys)
    string(REGEX REPLACE ": $" "" _pt_key_name "${_pt_key}")
    string(FIND "${_pt_llmconfig_text}" "config_.value(${_pt_key_name}," _pt_key_at)
    if(_pt_key_at EQUAL -1)
        message(FATAL_ERROR
                "MNN at ${MNN_SRC} does not read the config key ${_pt_key_name} "
                "(no config_.value(${_pt_key_name}, ...) in llmconfig.hpp), which mnn_chat_core.hpp pins. "
                "Find what upstream renamed it to, or how it reads it now, before building.")
    endif()
endforeach()
message(STATUS "MNN reads all ${_pt_config_key_count} runtime-config keys mnn_chat_core.hpp pins")

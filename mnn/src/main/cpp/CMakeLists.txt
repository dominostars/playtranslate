cmake_minimum_required(VERSION 3.22.1)

project("mnn-chat" VERSION 1.0.0 LANGUAGES C CXX ASM)

set(CMAKE_C_STANDARD 11)
set(CMAKE_C_STANDARD_REQUIRED true)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED true)

# --------------------------------------------------------------------------
# Vendored MNN at <project-root>/mnn/third-party/MNN
# Path from this CMakeLists: cpp/ -> ../../../ (mnn module root) -> third-party/MNN
# --------------------------------------------------------------------------
set(MNN_SRC ${CMAKE_CURRENT_LIST_DIR}/../../../third-party/MNN)

# MNN's CMakeLists reads many options from cache variables. The
# :mnn/build.gradle.kts passes the user-facing ones via -D (which CMake
# treats as the initial cache value). The set(... CACHE BOOL "" ) lines
# here and in mnn_engine_options.cmake default the options when -D isn't
# passed (e.g. a fresh Android Studio CMake refresh outside Gradle). They're
# NOT set with FORCE, so Gradle's -D values win on the normal path.
#
# Which parts of MNN are compiled (the LLM engine, the CPU kernels, what is
# left out) is in mnn_engine_options.cmake, shared with the Mac harness in
# scripts/mnn-host so that a harness build is this build's engine. What
# follows it here is Android packaging only.
include(${CMAKE_CURRENT_LIST_DIR}/mnn_engine_options.cmake)
set(MNN_USE_LOGCAT              ON  CACHE BOOL "")
# Build MNN as a set of shared libs (AGP packages each .so into the AAR).
# Matches the official MnnLlmChat layout: libMNN.so / libllm.so /
# libMNN_Express.so / libMNN_CL.so.
set(MNN_BUILD_SHARED_LIBS       ON  CACHE BOOL "")
set(MNN_SEP_BUILD               ON  CACHE BOOL "")

# Emulated TLS: every thread_local compiles to a pthread-key lookup
# (__emutls_get_address) instead of an ELF TLS descriptor. x86 hosts run this
# arm64 slice through a binary translator, and translators resolve the TLS
# descriptors of a dlopen'ed library to a null address: on BlueStacks
# (Houdini 11) the first ExecutorScope access in MNN_Express SIGSEGVs, which
# takes down every LLM tier and Silero VAD on first use (reproduced
# 2026-09-22; MNN's session-API OCR has no thread_locals and was unaffected).
# Emulated TLS is what the NDK generates for any app whose minSdk is below 29,
# so it runs on every Android version; the cost is one call per access, and
# MNN reads its thread_locals only while setting up Express graphs and
# modules, never inside a kernel. app/build.gradle.kts refuses to package an
# ARM library that still defines ELF thread-locals, so an MNN update can't
# bring descriptors back unnoticed.
add_compile_options($<$<COMPILE_LANGUAGE:C,CXX>:-femulated-tls>)

add_subdirectory(${MNN_SRC} build-mnn)

# --------------------------------------------------------------------------
# JNI wrapper library
# --------------------------------------------------------------------------
add_library(${CMAKE_PROJECT_NAME} SHARED
        mnn_chat.cpp
        mnn_infer.cpp)

target_include_directories(${CMAKE_PROJECT_NAME} PRIVATE
        ${MNN_SRC}/include
        ${MNN_SRC}/transformers/llm/engine/include)

target_link_libraries(${CMAKE_PROJECT_NAME}
        llm
        MNN
        MNN_Express
        android
        log)

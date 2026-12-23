cmake_minimum_required(VERSION 3.22.1)

# The harness for the app's MNN engine: builds an MNN checkout with the
# options the Android library builds it with, and a CLI (mnn_host) that drives
# it through the same config and call order as the app. It builds for the Mac
# as it stands, and for an Android device through the NDK (build_android.py,
# which passes the toolchain and the arguments the app's :mnn build passes).
# See README.md.

project(mnn_host VERSION 1.0.0 LANGUAGES C CXX ASM)

set(CMAKE_C_STANDARD 11)
set(CMAKE_C_STANDARD_REQUIRED true)
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED true)
if(NOT CMAKE_BUILD_TYPE)
    # Release, as mnn/build.gradle.kts passes for the Android library.
    set(CMAKE_BUILD_TYPE Release CACHE STRING "" FORCE)
endif()

set(PT_ROOT ${CMAKE_CURRENT_LIST_DIR}/../..)
set(PT_MNN_CPP ${PT_ROOT}/mnn/src/main/cpp)

# The MNN checkout to build. Defaults to the app's submodule; point it at
# another checkout (-DMNN_SRC=...) to run the same harness on another runtime.
set(MNN_SRC ${PT_ROOT}/mnn/third-party/MNN CACHE PATH "MNN source tree to build against")

# The engine options, from the file the Android library includes.
include(${PT_MNN_CPP}/mnn_engine_options.cmake)
# Shared libraries, split as on Android (libMNN / libMNN_Express / libllm), so
# the linking structure matches as well.
set(MNN_BUILD_SHARED_LIBS ON  CACHE BOOL "")
set(MNN_SEP_BUILD         ON  CACHE BOOL "")
# CPU only, as on the device: no Metal.
set(MNN_METAL             OFF CACHE BOOL "")

if(ANDROID)
    # The engine's messages go to the run's own output and not to logcat: on a
    # device the harness is a shell program, and its log is pulled with its
    # results. The app's build has this ON.
    set(MNN_USE_LOGCAT OFF CACHE BOOL "")
    # Emulated TLS, as mnn/src/main/cpp/CMakeLists.txt compiles the app's
    # engine (the reason is told there), so the code generated here is the
    # app's.
    add_compile_options($<$<COMPILE_LANGUAGE:C,CXX>:-femulated-tls>)
    # No run path: CMake's Android platform drops the flag. The program is run
    # with LD_LIBRARY_PATH naming the folder its three libraries were pushed to.
endif()

add_subdirectory(${MNN_SRC} build-mnn)

add_executable(mnn_host mnn_host.cpp)
target_include_directories(mnn_host PRIVATE
        ${PT_MNN_CPP}
        ${MNN_SRC}/include
        ${MNN_SRC}/transformers/llm/engine/include
        # MNN's bundled rapidjson, included as "rapidjson/document.h".
        ${MNN_SRC}/3rd_party)
target_link_libraries(mnn_host PRIVATE llm MNN MNN_Express)

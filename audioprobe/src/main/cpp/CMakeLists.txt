cmake_minimum_required(VERSION 3.22.1)

project("audioprobe" VERSION 1.0.0 LANGUAGES C)

# The file defines no thread-locals, so the library carries no PT_TLS segment
# either way; the flag is here so one added later cannot bring one in. Same
# rule as :mnn and :bergamot, and the same app/build.gradle.kts check
# (VerifyNoArmElfTlsTask) reads the result.
add_compile_options(-femulated-tls)

# Module-relative source paths in the binary, as :bergamot: nothing here keeps
# __FILE__ today, and an assert added later must not name the build machine.
get_filename_component(MODULE_ROOT ${CMAKE_CURRENT_LIST_DIR}/../../.. ABSOLUTE)
add_compile_options(-ffile-prefix-map=${MODULE_ROOT}/=)

add_library(audioprobe SHARED fast_path_probe.c)

# AAudio is an NDK library since API 26; the module's floor is 29.
target_link_libraries(audioprobe aaudio)

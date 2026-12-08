plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.playtranslate.audioprobe"
    compileSdk = 36

    ndkVersion = "28.2.13676358"

    defaultConfig {
        minSdk = 29

        consumerProguardFiles("consumer-rules.pro")

        ndk {
            // Both slices the app ships (app/build.gradle.kts). Unlike :mnn
            // and :bergamot this is one plain C file with no 64-bit-only
            // kernels, so nothing gates it to arm64.
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
        externalNativeBuild {
            cmake {
                arguments += "-DCMAKE_BUILD_TYPE=Release"
                // Plain C: no C++ runtime to link or to share with :mnn's.
                arguments += "-DANDROID_STL=none"
                // 16K page-size alignment for Android 15+ devices (matches :mnn).
                arguments += "-DCMAKE_SHARED_LINKER_FLAGS=-Wl,-z,max-page-size=16384"
            }
        }
    }
    externalNativeBuild {
        cmake {
            path("src/main/cpp/CMakeLists.txt")
            // 3.22.1 ships with the Android SDK CMake (same as :mnn).
            version = "3.22.1"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlin {
        jvmToolchain(17)
    }
}

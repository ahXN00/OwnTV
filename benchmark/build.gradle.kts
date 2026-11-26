plugins {
    alias(libs.plugins.android.test)
}

// Which :app flavor this module measures. Real TV boxes are arm, so the default is `standard`;
// pass -Powntv.benchmarkAbi=x86_64 to measure on an x86_64 emulator instead.
val benchmarkAbi = providers.gradleProperty("owntv.benchmarkAbi").orNull ?: "standard"

android {
    namespace = "tv.own.owntv.benchmark"
    compileSdk {
        version = release(37)
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        jniLibs {
            keepDebugSymbols += "**/*.so"
        }
    }

    defaultConfig {
        // Frame timing and the trace-section metric read the system trace (API 29+).
        minSdk = 29
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        missingDimensionStrategy("abi", benchmarkAbi)
    }

    // Measures :app's `benchmarkRelease` build type (created by the baseline-profile plugin): R8 and
    // the shipped baseline profile like release, but debug-signed and profileable.
    buildTypes {
        create("benchmarkRelease") {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
        }
    }

    targetProjectPath = ":app"
    experimentalProperties["android.experimental.self-instrumenting"] = true
}

androidComponents {
    beforeVariants(selector().all()) { it.enable = it.buildType == "benchmarkRelease" }
}

dependencies {
    implementation(libs.androidx.junit)
    implementation(libs.androidx.espresso.core)
    implementation(libs.androidx.test.uiautomator)
    implementation(libs.androidx.benchmark.macro.junit4)
}

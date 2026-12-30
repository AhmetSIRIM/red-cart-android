plugins {
    alias(libs.plugins.android.test)
}

android {
    namespace = "com.redcart.android.devicetests"
    compileSdk = 37
    targetProjectPath = ":app"
    // The tests run in a process of their own, so that they can stop the app and start it again.
    experimentalProperties["android.experimental.self-instrumenting"] = true

    defaultConfig {
        minSdk = 28
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // "-Ptest=Lifecycle" runs LifecycleTest alone.
        providers.gradleProperty("test").orNull?.let {
            testInstrumentationRunnerArguments["class"] = "com.redcart.android.devicetests.${it}Test"
        }
        // "-Pskip=FrameBenchmark" runs everything but FrameBenchmarkTest.
        providers.gradleProperty("skip").orNull?.let {
            testInstrumentationRunnerArguments["notClass"] = "com.redcart.android.devicetests.${it}Test"
        }
        // "-Papp=CoolMall" uses the app we compare ours with, which has to be on the device already.
        providers.gradleProperty("app").orNull?.let { testInstrumentationRunnerArguments["app"] = it }
        // "-Pserver=computer" lets our app ask the server on the computer, as CoolMall does. Without it, the test brings one.
        providers.gradleProperty("server").orNull?.let { testInstrumentationRunnerArguments["server"] = it }
        // "-Ppatience=4" gives a slow device four times as long, wherever the tests wait for the app.
        providers.gradleProperty("patience").orNull?.let { testInstrumentationRunnerArguments["patience"] = it }
    }

    buildTypes {
        create("deviceTest") {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    // Gradle creates these emulators, starts them for the tests and shuts them down.
    // The emulators of Android 9 lack the Vulkan functions Blood draws with, so the app stays empty there.
    testOptions.managedDevices {
        localDevices {
            create("android11SmallPhone") {
                device = "Small Phone"
                apiLevel = 30
                systemImageSource = "google"
                // The app has only arm64 code, which an emulator on another processor translates.
                require64Bit = true
                testedAbi = "arm64-v8a"
            }
            create("android13Tablet") {
                device = "Nexus 7"
                apiLevel = 33
                systemImageSource = "google"
                require64Bit = true
                testedAbi = "arm64-v8a"
            }
        }
        groups {
            create("compatibility") {
                targetDevices.addAll(localDevices)
            }
        }
    }
}

androidComponents {
    // The tests use the app as users get it, never its debug build.
    beforeVariants { it.enable = it.buildType == "deviceTest" }
}

dependencies {
    implementation(libs.accessibility.test.framework)
    implementation(libs.androidx.test.junit)
    implementation(libs.androidx.test.runner)
    // The accessibility checks return collections of Guava, but do not bring it along for the compiler.
    implementation(libs.guava)
    implementation(libs.uiautomator)
}

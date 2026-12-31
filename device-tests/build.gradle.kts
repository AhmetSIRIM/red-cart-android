import com.android.build.api.dsl.ManagedVirtualDevice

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
        fun testClasses(names: String) = names.split(",").joinToString(",") { "com.redcart.android.devicetests.${it}Test" }
        // "-Ptest=Lifecycle,Loading" runs LifecycleTest and LoadingTest alone.
        providers.gradleProperty("test").orNull?.let { testInstrumentationRunnerArguments["class"] = testClasses(it) }
        // "-Pskip=FrameBenchmark" runs everything but FrameBenchmarkTest.
        providers.gradleProperty("skip").orNull?.let { testInstrumentationRunnerArguments["notClass"] = testClasses(it) }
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
    // The emulators of Android 9 lack the Vulkan functions Blood draws with, so the app stays empty there. Those of
    // Android 10 and 13 cannot translate our arm64 code, so they need a computer with an ARM processor.
    testOptions.managedDevices {
        localDevices {
            create("android10Phone") { device = "Pixel 4"; apiLevel = 29 }
            create("android11SmallPhone") { device = "Small Phone"; apiLevel = 30 }
            create("android12Phone") { device = "Pixel 5"; apiLevel = 31 }
            create("android12LTablet") { device = "Medium Tablet"; apiLevel = 32 }
            create("android13Tablet") { device = "Nexus 7"; apiLevel = 33 }
            create("android14Phone") { device = "Medium Phone"; apiLevel = 34 }
            create("android14Foldable") { device = "Pixel Fold"; apiLevel = 34 }
            create("android15Phone") { device = "Medium Phone"; apiLevel = 35 }
            create("android15PhoneLargePages") {
                device = "Medium Phone"
                apiLevel = 35
                // Native code has to be built for memory pages of 16 KB, which new phones may use. They take more memory
                // than Gradle gives the emulator when it also has to translate our code.
                pageAlignment = ManagedVirtualDevice.PageAlignment.FORCE_16KB_PAGES
            }
            create("android16Tablet") { device = "Pixel Tablet"; apiLevel = 36 }
            create("android17Phone") { device = "Pixel 9"; apiLevel = 37 }
            configureEach {
                systemImageSource = "google"
                // The app has only arm64 code, which an emulator on another processor translates.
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

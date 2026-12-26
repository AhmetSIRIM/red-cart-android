plugins {
    alias(libs.plugins.android.test)
}

android {
    namespace = "com.redcart.android.devicetests"
    compileSdk = 36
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
        // "-Papp=CoolMall" uses the app we compare ours with, which has to be on the device already.
        providers.gradleProperty("app").orNull?.let { testInstrumentationRunnerArguments["app"] = it }
    }

    buildTypes {
        create("deviceTest") {
            isDebuggable = true
            signingConfig = signingConfigs.getByName("debug")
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

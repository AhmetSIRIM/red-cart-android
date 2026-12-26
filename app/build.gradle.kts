plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.redcart.android"
    compileSdk = 36
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "com.redcart.android"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        ndk { abiFilters += "arm64-v8a" }
        // "-PserverAddress=http://10.0.0.5:8001" asks another server for the products. Only an address that begins with
        // "http://" is asked without encryption.
        buildConfigField("String", "SERVER_ADDRESS", "\"${providers.gradleProperty("serverAddress").getOrElse("http://127.0.0.1:8001")}\"")
    }

    buildFeatures { buildConfig = true }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        // What users get, but the device tests may read its memory and replace its saved cart.
        create("deviceTest") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            isProfileable = true
            // The tests bring their own server. On another port it is never mistaken for the one of `serveProducts`.
            buildConfigField("String", "SERVER_ADDRESS", "\"http://127.0.0.1:8002\"")
        }
    }
}

/** Runs one Blood build at a time: parallel builds of the same workspace cancel each other. */
abstract class BloodCompilerLock : BuildService<BuildServiceParameters.None>

/** Cross-compiles the Blood package into the shared library the Activity loads. */
abstract class BuildBloodLibrary @Inject constructor(private val exec: ExecOperations) : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @get:Internal
    abstract val workspaceDirectory: DirectoryProperty

    @get:Input
    abstract val bloodExecutable: Property<String>

    @get:Internal
    abstract val ndkDirectory: DirectoryProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun build() {
        val library = outputDirectory.file("arm64-v8a/libshop.so").get().asFile
        library.parentFile.mkdirs()
        exec.exec {
            workingDir(workspaceDirectory)
            environment("ANDROID_NDK_HOME", ndkDirectory.get().asFile.path)
            commandLine(
                bloodExecutable.get(), "build", "shop.android",
                "--emit", "cdylib", "--target", "android-arm64", "-o", library.path,
            )
        }
    }
}

val bloodCompilerLock = gradle.sharedServices.registerIfAbsent("bloodCompilerLock", BloodCompilerLock::class) {
    maxParallelUsages = 1
}

val bloodWorkspace = rootProject.layout.projectDirectory.dir("blood")
val bloodCompiler = providers.gradleProperty("blood.executable")
    .orElse(providers.systemProperty("user.home").map { "$it/.blood/bin/blood" })

tasks.register<Exec>("testBlood") {
    description = "Runs the unit tests written in Blood."
    group = "verification"
    usesService(bloodCompilerLock)
    workingDir(bloodWorkspace)
    commandLine(bloodCompiler.get(), "test", "shop/", "shop-api/", "dummy-data/", "product-server/")
}

tasks.register<Exec>("serveProducts") {
    description = "Gives Red Cart and CoolMall their products until it is stopped."
    group = "verification"
    workingDir(bloodWorkspace)
    commandLine(bloodCompiler.get(), "run", "product-server/", "--release")
}

tasks.register<Exec>("recordAnswers") {
    description = "Writes down what the product server answers, for the device tests."
    group = "verification"
    workingDir(bloodWorkspace)
    commandLine(bloodCompiler.get(), "run", "product-server/", "--release", "--", "record")
}

androidComponents {
    onVariants { variant ->
        val buildBlood = tasks.register<BuildBloodLibrary>("build${variant.name.replaceFirstChar(Char::uppercase)}BloodLibrary") {
            usesService(bloodCompilerLock)
            workspaceDirectory = bloodWorkspace
            sources.from(bloodWorkspace.asFileTree.matching { exclude(".blood/**") })
            bloodExecutable = bloodCompiler
            ndkDirectory = sdkComponents.ndkDirectory
        }
        variant.sources.jniLibs?.addGeneratedSourceDirectory(buildBlood, BuildBloodLibrary::outputDirectory)
    }
}

dependencies {
    implementation(libs.androidx.core)
}

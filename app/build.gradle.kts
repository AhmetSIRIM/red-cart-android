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
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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

androidComponents {
    onVariants { variant ->
        val blood = rootProject.layout.projectDirectory.dir("blood")
        val buildBlood = tasks.register<BuildBloodLibrary>("build${variant.name.replaceFirstChar(Char::uppercase)}BloodLibrary") {
            usesService(bloodCompilerLock)
            workspaceDirectory = blood
            sources.from(blood.asFileTree.matching { exclude(".blood/**") })
            bloodExecutable = providers.gradleProperty("blood.executable")
                .orElse(providers.systemProperty("user.home").map { "$it/.blood/bin/blood" })
            ndkDirectory = sdkComponents.ndkDirectory
        }
        variant.sources.jniLibs?.addGeneratedSourceDirectory(buildBlood, BuildBloodLibrary::outputDirectory)
    }
}

dependencies {
    compileOnly(libs.androidx.annotation)
}

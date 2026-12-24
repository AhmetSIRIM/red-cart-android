# Red Cart

An experimental e-commerce app for Android, written in [Blood](https://github.com/anomalyco/blood).

This is a personal experiment, not a real shop and not a production template.

## Run it

You need an arm64 device or emulator with Vulkan, the Android SDK, the NDK version named in
`app/build.gradle.kts`, and the Blood version named in `blood/workspace.blood`.

```sh
(cd blood && blood pkg fetch)
./gradlew :app:installDebug
```

Gradle looks for Blood at `~/.blood/bin/blood`. To use another path, pass
`-Pblood.executable=/path/to/blood`.

## Layout

| Path | Role |
|---|---|
| `blood/shop` | The app: state, screens and their tests. Knows nothing about Android. |
| `blood/android` | The bridge between the shop and Android's `BloodView`. |
| `app` | The Android project that builds the library and hosts it in an Activity. |

The files in `blood/android/native` and `app/src/main/java/org/bloodlang` are copied from Blood and
keep its MIT license. The Java files carry small local fixes; the native files are unmodified.

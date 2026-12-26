package com.redcart.android.devicetests

import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.Locale

/** The value that [share] of the numbers do not exceed. */
fun List<Double>.percentile(share: Double): Double = sorted()[((size - 1) * share).toInt()]

/** Keeps [numbers] in a file that Gradle copies to `device-tests/build/outputs/connected_android_test_additional_output`. */
fun report(name: String, numbers: Map<String, Double>) {
    val folder = checkNotNull(InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")) { "no folder for results" }
    val lines = numbers.map { (key, value) -> "  \"$key\": ${"%.1f".format(Locale.ROOT, value)}" }
    File(folder, "$name.json").writeText(lines.joinToString(",\n", "{\n", "\n}\n"))
}

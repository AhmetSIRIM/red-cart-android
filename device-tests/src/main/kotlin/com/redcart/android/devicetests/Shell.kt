package com.redcart.android.devicetests

import android.util.Base64
import androidx.test.uiautomator.UiDevice

/**
 * Runs [script] on the device as `adb shell` would, quotes and pipes included, and returns what it prints.
 *
 * Android splits a command at its spaces and knows no quotes, so the script travels as one word.
 */
fun UiDevice.shell(script: String): String =
    executeShellCommand("sh -c echo\${IFS}${script.toByteArray().inBase64()}|base64\${IFS}-d|sh").trim()

fun ByteArray.inBase64(): String = Base64.encodeToString(this, Base64.NO_WRAP)

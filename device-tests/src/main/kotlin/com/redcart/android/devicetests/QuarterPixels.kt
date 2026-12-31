package com.redcart.android.devicetests

import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.runner.Description
import org.junit.runner.Result
import org.junit.runner.notification.RunListener

/**
 * Halves the pixels in both directions for the whole run, and the density with them, so that everything on the screen
 * keeps its place and its size in dp.
 *
 * Drawing takes the most time on an emulator without a graphics card, and a quarter of the pixels takes far less of it.
 * A small screen has few enough and stays as it is.
 */
class QuarterPixels : RunListener() {
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    override fun testRunStarted(description: Description) {
        // A run that broke off leaves its pixels behind.
        reset()
        val (width, height) = device.shell("wm size").substringAfterLast(' ').split('x').map(String::toInt)
        if (width * height <= ENOUGH) return
        isOn = true
        val density = device.shell("wm density").substringAfterLast(' ').toInt()
        device.shell("wm size ${width / 2}x${height / 2}")
        device.shell("wm density ${density / 2}")
        // Android gives every open screen its new size.
        SystemClock.sleep(SETTLE)
    }

    override fun testRunFinished(result: Result) {
        if (isOn) reset()
    }

    private fun reset() {
        device.shell("wm size reset")
        device.shell("wm density reset")
    }

    companion object {
        /** Whether this run draws with fewer pixels than the device has. */
        var isOn = false
            private set

        /** The pixels of a small phone. */
        private const val ENOUGH = 1280 * 720
        private const val SETTLE = 5_000L
    }
}

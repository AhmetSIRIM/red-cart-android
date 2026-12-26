package com.redcart.android.devicetests

import androidx.test.uiautomator.UiDevice

/**
 * The frames of the app that reached the screen, as Android's compositor saw them.
 *
 * Both apps are measured the same way. Blood draws with Vulkan on a surface of its own. Tools that watch
 * Android's own drawing, such as Macrobenchmark and `dumpsys gfxinfo`, do not see those frames.
 */
class FrameTimes(private val device: UiDevice, private val app: TestedApp) {
    /**
     * When the frames after [start] were shown, in the nanoseconds of [System.nanoTime], the oldest first.
     *
     * An app has several layers, and those of a stopped process may stay for a while. The one the user
     * looks at is the one that got the frames.
     */
    fun shownSince(start: Long): List<Long> =
        layers().map { shownSince(start, it) }.maxByOrNull { it.size }.orEmpty()

    private fun shownSince(start: Long, layer: String): List<Long> =
        device.shell("dumpsys SurfaceFlinger --latency '$layer'").lines()
            .map { it.trim().split('\t', ' ') }
            // Asked, shown and ready. A frame that is still on its way has no time yet.
            .filter { it.size == 3 }
            .map { it[1].toLong() }
            .filter { it > start && it < Long.MAX_VALUE }

    private fun layers(): List<String> =
        device.shell("dumpsys SurfaceFlinger --list").lines()
            .map { it.trim().removePrefix("RequestedLayerState{").substringBefore(" parentId") }
            .filter { app.id in it }
            .distinct()
}

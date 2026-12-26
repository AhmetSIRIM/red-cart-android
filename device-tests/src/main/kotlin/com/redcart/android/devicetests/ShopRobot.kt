package com.redcart.android.devicetests

import android.graphics.Rect
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.rules.ExternalResource

/**
 * Uses [app] as a reader would, and finds everything by what a screen reader says.
 *
 * Every test starts with an empty app and leaves the device's settings as it found them.
 */
class ShopRobot(val app: TestedApp = TestedApp.current) : ExternalResource() {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private lateinit var fontScale: String
    private lateinit var nightMode: String

    override fun before() {
        fontScale = device.shell("settings get system font_scale").takeUnless { it == "null" } ?: "1.0"
        nightMode = device.shell("cmd uimode night").substringAfterLast(' ')
        device.wakeUp()
        device.setOrientationPortrait()
        device.shell("pm clear ${app.id}")
        if (app == TestedApp.CoolMall) passIntroduction()
    }

    override fun after() {
        device.shell("settings put system font_scale $fontScale")
        device.shell("cmd uimode night $nightMode")
        // While the app is still in front. A home screen that is always upright, as Samsung's, hides that the phone
        // is set to landscape, and the next test would start that way.
        device.setOrientationPortrait()
        device.unfreezeRotation()
        device.shell("am force-stop ${app.id}")
    }

    /** CoolMall speaks Chinese at first, and introduces itself on the first start. */
    private fun passIntroduction() {
        device.shell("cmd locale set-app-locales ${app.id} --locales en")
        start()
        // The introduction ignores a tap that comes while it still moves in.
        repeat(3) { if (find("Skip", 1_500) != null) tap("Skip") }
        waitFor("All Products")
        kill()
    }

    fun start() {
        val answer = device.shell("am start -W -n ${app.id}/.MainActivity")
        check("Status: ok" in answer) { answer }
        check(device.wait(Until.hasObject(By.pkg(app.id)), TIMEOUT)) { "${app.id} did not start" }
    }

    /** Stops the app and forgets its screens, as a user can do in the settings. */
    fun kill() = device.shell("am force-stop ${app.id}")

    fun waitFor(label: String): UiObject2 =
        checkNotNull(find(label, TIMEOUT)) { "\"$label\" is not on the screen, which has: ${labels()}" }

    fun tap(label: String) {
        waitFor(label)
        device.waitForIdle()
        waitUntilStill(label).click()
    }

    /** A page that still moves takes a tap as a wish to stop, and a screen that slides in puts the button elsewhere. */
    private fun waitUntilStill(label: String): UiObject2 {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT
        var last: Rect? = null
        while (SystemClock.uptimeMillis() < deadline) {
            try {
                val item = waitFor(label)
                val place = item.visibleBounds
                if (place == last) return item
                last = place
            } catch (_: StaleObjectException) {
                // The item was drawn anew. The next look finds the new one.
            }
            SystemClock.sleep(STILL)
        }
        error("\"$label\" does not come to rest")
    }

    // Only within the app, since the system's bars have a "Back" as well.
    private fun described(label: String) = By.pkg(app.id).desc(label)

    private fun written(label: String) = By.pkg(app.id).text(label)

    /** Everything a screen reader finds now. */
    fun labels(): List<String> = device.findObjects(By.pkg(app.id)).mapNotNull { it.contentDescription ?: it.text }

    private fun find(label: String, timeout: Long): UiObject2? {
        val deadline = System.currentTimeMillis() + timeout
        do {
            // Android reports a button with a value under its text, and everything else under its description.
            (device.findObject(described(label)) ?: device.findObject(written(label)))?.let { return it }
            Thread.sleep(POLL)
        } while (System.currentTimeMillis() < deadline)
        return null
    }

    private companion object {
        const val TIMEOUT = 5_000L
        const val POLL = 50L
        const val STILL = 100L
    }
}

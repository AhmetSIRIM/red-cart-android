package com.redcart.android.devicetests

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Point
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.io.ByteArrayOutputStream
import java.util.regex.Pattern
import kotlin.random.Random
import org.json.JSONArray
import org.junit.Assume.assumeTrue
import org.junit.rules.ExternalResource

/**
 * Uses [app] as a reader would, and finds everything by what a screen reader says.
 *
 * Every test starts with an empty app and leaves the device's settings as it found them.
 */
class ShopRobot(val app: TestedApp = TestedApp.current) : ExternalResource() {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private val frames = FrameTimes(device, app)
    /** Where our own app gets its products, unless [asksComputer]. CoolMall always asks the server on the computer. */
    lateinit var server: StubServer
        private set
    /** Set by `-Pserver=computer`, so that both apps of a comparison wait for the same server. */
    private val asksComputer = InstrumentationRegistry.getArguments().getString("server") == "computer"
    private var lastTap = 0L
    private lateinit var fontScale: String
    private lateinit var nightMode: String
    private lateinit var turnsByItself: String

    override fun before() {
        fontScale = device.shell("settings get system font_scale").takeUnless { it == "null" } ?: "1.0"
        nightMode = device.shell("cmd uimode night").substringAfterLast(' ')
        turnsByItself = device.shell("settings get system accelerometer_rotation").takeUnless { it == "null" } ?: "1"
        device.wakeUp()
        useNightMode("no")
        standUpright()
        device.shell("pm clear ${app.id}")
        // The tests look for English words. Older Android versions, which lack this command, have to be in English.
        device.shell("cmd locale set-app-locales ${app.id} --locales en")
        if (app == TestedApp.RedCart) {
            if (!asksComputer) server = StubServer()
            replaceSavedGuide(seen = true)
        }
        if (app == TestedApp.CoolMall) passIntroduction()
    }

    override fun after() {
        if (::server.isInitialized) server.close()
        device.shell("settings put system font_scale $fontScale")
        useNightMode(nightMode)
        // While the app is still in front. A home screen that is always upright, as Samsung's, hides that the phone
        // is set to landscape, and the next test would start that way.
        device.setOrientationPortrait()
        device.unfreezeRotation()
        device.shell("settings put system accelerometer_rotation $turnsByItself")
        device.shell("am force-stop ${app.id}")
    }

    /** CoolMall introduces itself on the first start. */
    private fun passIntroduction() {
        start()
        // The introduction ignores a tap that comes while it still moves in.
        repeat(3) { if (find("Skip", APPEARS) != null) tap("Skip") }
        waitFor("All Products")
        kill()
    }

    fun start() {
        val answer = device.shell("am start -W $AS_LAUNCHER -n ${app.id}/.MainActivity")
        check("Status: ok" in answer) { answer }
        check(device.wait(Until.hasObject(By.pkg(app.id)), TIMEOUT)) { "${app.id} did not start, ${whoSeesWhat()}" }
    }

    /** Stops the app and forgets its screens, as a user can do in the settings. */
    fun kill() = device.shell("am force-stop ${app.id}")

    /** Leaves the app and ends its process, as Android does when it needs the memory. The next start brings the screens back. */
    fun killInBackground() {
        device.pressHome()
        waitUntilLeft()
        repeat(20) {
            device.shell("am kill ${app.id}")
            if (process().isEmpty()) return
            // Android first has to notice that the app is out of use.
            SystemClock.sleep(250)
        }
        error("${app.id} still runs")
    }

    fun waitUntilLeft() = check(device.wait(Until.gone(By.pkg(app.id)), TIMEOUT)) { "${app.id} is still in front" }

    /** Puts [bytes] in place of the saved cart. */
    fun replaceSavedCart(bytes: ByteArray) = prepareStorage("--es cart ${bytes.inBase64()}")

    /** Puts [bytes] in place of the saved search history. */
    fun replaceSavedSearches(bytes: ByteArray) = prepareStorage("--es searches ${bytes.inBase64()}")

    /** Lets the next start begin as the first one does, or as the ones after it. */
    fun replaceSavedGuide(seen: Boolean) = prepareStorage("--es guide ${savedGuide(seen).inBase64()}")

    /** Lets every attempt to save the cart fail, as on a phone without free space. */
    fun refuseToSave() = prepareStorage("--ez read_only true")

    /** Lets the running app save again. */
    fun allowToSave() = changeStorage("--ez read_only false")

    private fun prepareStorage(extras: String) {
        changeStorage(extras)
        kill()
    }

    private fun changeStorage(extras: String) {
        assumeTrue("only our own app lets the tests prepare its storage", app == TestedApp.RedCart)
        val answer = device.shell("am broadcast --include-stopped-packages -n ${app.id}/.StorageReceiver $extras")
        check("result=1" in answer) { answer }
    }

    /** The id of the app's process, which changes when the app crashes, or nothing while it does not run. */
    fun process(): String = device.shell("pidof ${app.id}")

    /** Starts the app from nothing, and returns the milliseconds until [label] could be used. */
    fun timeUntilUsable(label: String): Double {
        kill()
        val configurator = Configurator.getInstance()
        val patience = configurator.waitForIdleTimeout
        // Asked for in one way only, since every question takes time.
        val title = if (app == TestedApp.RedCart) described(label) else written(label)
        // Waiting for a quiet screen would take longer than the start itself.
        configurator.waitForIdleTimeout = 0
        try {
            val asked = System.nanoTime()
            device.shell("am start $AS_LAUNCHER -n ${app.id}/.MainActivity")
            while (System.nanoTime() - asked < TIMEOUT * 1_000_000) {
                if (device.hasObject(title)) return (System.nanoTime() - asked) / 1e6
            }
        } finally {
            configurator.waitForIdleTimeout = patience
        }
        error("\"$label\" did not come up")
    }

    /** Waits until no new frame has come for a while. */
    fun waitForPhotos() {
        // Each photo draws a frame when it comes, and a page may have many.
        val deadline = SystemClock.uptimeMillis() + 4 * TIMEOUT
        do {
            val start = System.nanoTime()
            SystemClock.sleep(SETTLE)
            check(SystemClock.uptimeMillis() < deadline) { "the page does not come to rest" }
        } while (frames.shownSince(start).isNotEmpty())
    }

    /** Flings the page once, and returns the milliseconds between the frames that follow. */
    fun frameGapsOfAFling(): List<Double> {
        val start = System.nanoTime()
        fling(device.displayWidth / 2f)
        SystemClock.sleep(SETTLE)
        return frames.shownSince(start).zipWithNext { one, next -> (next - one) / 1e6 }
    }

    /** Makes Android close the screen and build it again, [times] times. */
    fun recreate(times: Int) = repeat(times) { turn ->
        rebuildScreen { useNightMode(if (turn % 2 == 0) "yes" else "no") }
        SystemClock.sleep(SETTLE)
    }

    /** Waits until only the open screen is left in memory, which never happens when something still refers to a closed one. */
    fun waitForClosedScreensToGo() {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT
        while (screensInMemory() > 1) {
            check(SystemClock.uptimeMillis() < deadline) { "${screensInMemory()} screens stay in memory" }
            SystemClock.sleep(STILL)
        }
    }

    /** The memory in kilobytes that native code, such as Blood's, holds now. */
    fun nativeMemory(): Int = memoryReport("""Native Heap:\s+(\d+)""")

    /** How many screens the app holds in memory, the closed ones that something still refers to included. */
    private fun screensInMemory(): Int = memoryReport("""Activities:\s+(\d+)""")

    /**
     * Lets Android's monkey tool do [count] random things, in an order that [seed] repeats.
     *
     * It would also stop when another app is in trouble, such as Android's own notification panel, so it
     * is told to go on. Its report still names every app that crashed or did not respond.
     */
    fun letMonkeyLoose(seed: Long, count: Int): String {
        // Pinned, the app stays in front. Else the monkey soon leaves it, plays with the phone's settings and
        // leaves windows open that cover the app in every later test.
        val task = checkNotNull(Regex("""${Regex.escape(app.id)}/\.MainActivity\}? t(\d+)""").find(device.shell("dumpsys activity activities"))) { "${app.id} has no task" }.groupValues[1]
        device.shell("am task lock $task")
        try {
            return device.shell("monkey -p ${app.id} -s $seed --pct-syskeys 0 --pct-anyevent 0 --pct-flip 0 --throttle 10 --ignore-crashes --ignore-timeouts $count 2>&1")
        } finally {
            device.shell("am task lock stop")
            // A pull on the panel that pinning held back may still open it now.
            SystemClock.sleep(SETTLE)
            device.shell("cmd statusbar collapse")
            waitForAndroidsMessages()
        }
    }

    /** Android says when it pins and unpins an app, one message after the other, and they would cover the next test's screen. */
    private fun waitForAndroidsMessages() {
        // Several of them may wait in line.
        val deadline = SystemClock.uptimeMillis() + 3 * TIMEOUT
        var lastSeen = SystemClock.uptimeMillis()
        while (SystemClock.uptimeMillis() - lastSeen < SETTLE) {
            check(SystemClock.uptimeMillis() < deadline) { "a message of Android stays on the screen" }
            if (" Toast}" in device.shell("dumpsys window windows")) lastSeen = SystemClock.uptimeMillis()
            SystemClock.sleep(100)
        }
    }

    /** Taps one of the buttons on the screen, which [random] picks, or now and then scrolls or goes back. */
    fun doSomething(random: Random) {
        when (random.nextInt(12)) {
            0 -> back()
            1, 2 -> tapWhileScrolling()
            else -> {
                val buttons = device.findObjects(By.pkg(app.id).clickable(true))
                try {
                    buttons.randomOrNull(random)?.visibleCenter?.let { device.click(it.x, it.y) }
                } catch (_: StaleObjectException) {
                    // The screen changed after its buttons were listed. The next step sees the new one.
                }
            }
        }
        if (!device.hasObject(By.pkg(app.id))) start()
    }

    fun waitFor(label: String, timeout: Long = TIMEOUT): UiObject2 =
        checkNotNull(find(label, timeout)) { "\"$label\" is not on the screen, which has: ${labels()}" }

    fun waitForOneOf(vararg labels: String) {
        check(device.wait({ labels.any(::shows) }, TIMEOUT)) { "none of ${labels.toList()} is on the screen, which has: ${labels()}" }
    }

    fun waitUntilGone(label: String) {
        check(device.wait({ !shows(label) }, TIMEOUT)) { "\"$label\" is still on the screen" }
    }

    /** Waits for an item whose label has all of [parts]. */
    fun waitForAll(vararg parts: String) {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT
        var seen = labels()
        while (seen.none { label -> parts.all { it in label } }) {
            check(SystemClock.uptimeMillis() < deadline) { "nothing has all of ${parts.toList()} on the screen, which has: $seen" }
            SystemClock.sleep(POLL)
            seen = labels()
        }
    }

    fun shows(label: String): Boolean = find(label, 0) != null

    /** Waits until a screen reader says that the button called [label] is selected, or that it is not. */
    fun waitUntilSelected(label: String, selected: Boolean = true) {
        val button = described(label).clickable(true).selected(selected)
        check(device.wait(Until.hasObject(button), TIMEOUT)) { "no button \"$label\" says selected: $selected" }
    }

    /** Whether at least a line of the item called [label] can be seen. */
    fun showsALine(label: String): Boolean {
        val density = instrumentation.context.resources.displayMetrics.density
        return waitFor(label).visibleBounds.height() >= LINE_DP * density
    }

    /** Whether [label] turns up although it should not, given the time that a screen needs to slide in. */
    fun turnsUp(label: String): Boolean = find(label, APPEARS) != null

    fun tap(label: String) {
        waitFor(label)
        device.waitForIdle()
        onceStill(label) {
            // Red Cart ignores the second tap of a double tap on an order.
            SystemClock.sleep((lastTap + DOUBLE_TAP - SystemClock.uptimeMillis()).coerceAtLeast(0))
            it.click()
            lastTap = SystemClock.uptimeMillis()
        }
    }

    /** A page that still moves takes a tap as a wish to stop, and a screen that slides in puts the button elsewhere. */
    private fun <T> onceStill(label: String, look: () -> UiObject2 = { waitFor(label) }, action: (UiObject2) -> T): T {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT
        var last: Rect? = null
        while (SystemClock.uptimeMillis() < deadline) {
            try {
                val item = look()
                val place = item.visibleBounds
                if (place == last && !slides()) return action(item)
                last = place
            } catch (_: StaleObjectException) {
                // The item was drawn anew. The next look finds the new one.
            }
            SystemClock.sleep(STILL)
        }
        error("\"$label\" does not come to rest")
    }

    /**
     * Whether a screen or a sheet of our own app is on its way in or out. When the app draws no frame for a moment, one that
     * is halfway seems to stand still, but what scrolls on it reaches beyond the window.
     */
    private fun slides(): Boolean {
        if (app != TestedApp.RedCart) return false
        val root = instrumentation.uiAutomation.rootInActiveWindow ?: return true
        val window = Rect().also(root::getBoundsInScreen)
        return root.outermostScrolling().any { !window.contains(Rect().also(it::getBoundsInScreen)) }
    }

    /** What scrolls inside of these may reach beyond the window at rest. */
    private fun AccessibilityNodeInfo.outermostScrolling(): List<AccessibilityNodeInfo> =
        if (isScrollable) listOf(this) else (0 until childCount).mapNotNull(::getChild).flatMap { it.outermostScrolling() }

    /** Types [text] into the field called [label], does [meanwhile], and puts the keyboard away. */
    fun write(label: String, text: String, meanwhile: () -> Unit = {}) {
        val end = type(label, text)
        meanwhile()
        device.pressBack()
        waitForKeyboard(shown = false)
        // The page takes the room of the keyboard back a moment later, and what is at its bottom moves with it.
        waitForEnd(end)
    }

    /**
     * Types [text] behind what the field called [label] holds, and presses the keyboard's special key, which has to put the
     * keyboard away. A field with a text goes by that text, and holds [whole] in the end.
     */
    fun submit(label: String, text: String, whole: String = text) {
        type(label, text, whole)
        device.pressEnter()
        waitForKeyboard(shown = false)
    }

    /** Types [text] into the field called [label], which then holds [whole], and leaves the keyboard open. Returns where the page ended before. */
    fun type(label: String, text: String, whole: String = text): Int {
        // The title above the field may read the same.
        val field = By.pkg(app.id).text(label).clickable(true)
        // A page that still slides in has no field yet, and must not be scrolled for that.
        repeat(MAX_SCROLLS) { if (device.wait(Until.findObject(field), APPEARS)?.isInReach() != true) scrollDown() }
        return typeHere(label, text, whole)
    }

    /** The same for a field that needs no scrolling. */
    fun typeHere(label: String, text: String, whole: String = text): Int {
        val field = By.pkg(app.id).text(label).clickable(true)
        val look = { checkNotNull(device.wait(Until.findObject(field), TIMEOUT)) { "no field is called \"$label\" among ${labels()}" } }
        val end = onceStill(label, look) { item -> pageEnd().also { item.click() } }
        waitForKeyboard(shown = true)
        // The tap may have put the caret between two letters.
        device.pressKeyCode(KeyEvent.KEYCODE_MOVE_END)
        // Else the caret stands in another field, and what that one holds is no correction.
        val isEmpty = text == whole && heldText() == label
        val correction = if (isEmpty) typeUnlessCorrected(label, text) else {
            typePieces(text, held = whole.removeSuffix(text))
            null
        }
        if (correction != null) {
            Log.w("ShopRobot", "The keyboard has made \"$correction\" of \"$text\", so the test types it again.")
            // Letters may still be on their way.
            SystemClock.sleep(SETTLE)
            device.pressKeyCode(KeyEvent.KEYCODE_A, KeyEvent.META_CTRL_ON)
            device.pressKeyCode(KeyEvent.KEYCODE_DEL)
            check(device.wait({ heldText() == label }, TIMEOUT)) { "\"$label\" cannot be emptied, and holds \"${heldText()}\"" }
            typePieces(text)
        }
        // The page may still move out of the keyboard's way.
        onceStill(whole) {}
        return end
    }

    /** Types [text] behind [held], which the open field has already. */
    private inline fun typePieces(text: String, held: String = "", waitUntilTyped: (String) -> Unit = { waitFor(it) }) {
        // Android drops keys that wait too long for a slow device, so each piece waits for the one before.
        text.chunked(PIECE).fold(held) { written, piece ->
            device.shell("input text ${piece.replace(" ", "%s")}")
            (written + piece).also(waitUntilTyped)
        }
    }

    /**
     * Types [text] into the empty field called [label]. Returns what the field holds instead when Android's keyboard has
     * corrected a word into another one. Only that brings letters nobody typed; letters that got lost are a fault.
     */
    private fun typeUnlessCorrected(label: String, text: String): String? {
        typePieces(text) { typed ->
            var correction: String? = null
            val isOver = device.wait({
                val isTyped = shows(typed)
                if (!isTyped) correction = heldText()?.takeIf { it != label && it.any { letter -> letter.isLetter() && letter !in typed } }
                isTyped || correction != null
            }, TIMEOUT)
            if (correction != null) return correction
            if (!isOver) waitFor(typed)
        }
        return null
    }

    /** What the field with the caret holds, or its name while it is empty. */
    private fun heldText(): String? =
        try {
            device.findObject(By.pkg(app.id).clazz("android.widget.EditText").focused(true))?.text
        } catch (_: StaleObjectException) {
            null // It is drawn anew.
        }

    /** The lowest edge of what scrolls on the screen. */
    private fun pageEnd(): Int =
        instrumentation.uiAutomation.rootInActiveWindow?.outermostScrolling().orEmpty()
            .maxOfOrNull { Rect().also(it::getBoundsInScreen).bottom } ?: 0

    private fun waitForEnd(end: Int) {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT
        while (pageEnd() < end) {
            check(SystemClock.uptimeMillis() < deadline) { "the page ends at ${pageEnd()} and not at $end" }
            SystemClock.sleep(POLL)
        }
    }

    /** Waits for a field that holds [text], which other items on the screen may say as well. */
    fun waitForField(text: String) {
        val field = By.pkg(app.id).clazz("android.widget.EditText").text(text)
        check(device.wait(Until.hasObject(field), TIMEOUT)) { "no field holds \"$text\" among ${labels()}" }
    }

    private fun waitForKeyboard(shown: Boolean) {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT
        while ("mInputShown=$shown" !in device.shell("dumpsys input_method")) {
            check(SystemClock.uptimeMillis() < deadline) { "the keyboard does not ${if (shown) "open" else "close"}" }
            SystemClock.sleep(POLL)
        }
    }

    /** Moves the row in which [neighbor] stands to the left until [label] is in it. */
    fun slideRowTo(label: String, neighbor: String) {
        val y = onceStill(neighbor) { it.visibleCenter.y }
        repeat(MOST_SLIDES) {
            if (shows(label)) return
            device.swipe(device.displayWidth * 3 / 4, y, device.displayWidth / 4, y, SLIDE_STEPS)
            device.waitForIdle()
        }
        waitFor(label)
    }

    /** Drags the page on which [label] stands to the left, far enough for the next one to take its place. */
    fun turnPage(label: String) {
        val y = onceStill(label) { it.visibleCenter.y }
        device.swipe(device.displayWidth * 7 / 8, y, device.displayWidth / 8, y, SLIDE_STEPS)
    }

    /** Presses the button called [label] as a screen reader does, without touching the screen. */
    fun press(label: String) {
        waitFor(label)
        device.waitForIdle()
        ask(AccessibilityNodeInfo.ACTION_CLICK) { it.isClickable && it.speaks(label) }
    }

    /** Sets the text of the field called [label] through Android's accessibility services. */
    fun setText(label: String, text: String) {
        val arguments = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text) }
        ask(AccessibilityNodeInfo.ACTION_SET_TEXT, arguments) { it.isEditable && it.speaks(label) }
    }

    /** Sends [action] to the first item on the screen that [fits]. */
    fun ask(action: Int, arguments: Bundle? = null, fits: (AccessibilityNodeInfo) -> Boolean) {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT
        // An item that was just drawn anew refuses, so this looks it up again.
        while (instrumentation.uiAutomation.rootInActiveWindow?.find(fits)?.performAction(action, arguments) != true) {
            check(SystemClock.uptimeMillis() < deadline) { "no item takes action $action among ${labels()}" }
            SystemClock.sleep(POLL)
        }
        device.waitForIdle()
    }

    /** Chooses [action] from the ones that a screen reader offers on some item. */
    fun choose(action: String) {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT
        while (true) {
            val item = instrumentation.uiAutomation.rootInActiveWindow?.find { it.offers(action) != null }
            if (item?.offers(action)?.let(item::performAction) == true) break
            check(SystemClock.uptimeMillis() < deadline) { "nothing offers \"$action\" among ${labels()}" }
            SystemClock.sleep(POLL)
        }
        device.waitForIdle()
    }

    private fun AccessibilityNodeInfo.offers(action: String): Int? = actionList.firstOrNull { it.label?.toString() == action }?.id

    /** A screen reader says the texts inside a button as part of the button. */
    private fun AccessibilityNodeInfo.speaks(label: String): Boolean =
        (contentDescription ?: text)?.toString() == label ||
            (0 until childCount).any { place -> getChild(place)?.let { !it.isClickable && it.speaks(label) } == true }

    private fun AccessibilityNodeInfo.find(fits: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? =
        if (fits(this)) this else (0 until childCount).firstNotNullOfOrNull { getChild(it)?.find(fits) }

    /** What Google's checks for accessibility find wrong with the screen. */
    fun accessibilityProblems(): List<String> {
        // The checks judge contrast from a screenshot, which is wrong while the page slides in or a photo sharpens.
        pictureAtRest(REST_SCALE)
        return instrumentation.accessibilityProblems()
    }

    fun back() = device.pressBack()

    /** Presses the Menu key that some keyboards have. */
    fun pressMenuKey() = device.pressMenu()

    /**
     * Turns the screen upright and sees that it stays so. After the last test a tablet turns back to landscape on its own,
     * and while it still does, Android loses the request.
     */
    private fun standUpright() {
        turnUpright()
        val (width, height) = device.shell("wm size").substringAfterLast(' ').split('x').map(String::toInt)
        if (width < height) return
        val deadline = SystemClock.uptimeMillis() + TIMEOUT
        while (device.wait({ it.displayWidth > it.displayHeight }, SETTLE)) {
            check(SystemClock.uptimeMillis() < deadline) { "the screen does not stay upright" }
            // Asking again helps only after another direction.
            device.setOrientationLandscape()
            SystemClock.sleep(SETTLE)
            turnUpright()
        }
    }

    private fun turnUpright() {
        device.setOrientationPortrait()
        // A slow device turns later.
        device.wait({ it.displayWidth < it.displayHeight }, SETTLE)
    }

    fun turnToLandscape() = rebuildScreen { device.setOrientationLandscape() }

    fun turnToPortrait() = rebuildScreen { device.setOrientationPortrait() }

    fun useDarkMode() = rebuildScreen { useNightMode("yes") }

    /** The emulator of Android 10 keeps this from everyone but root. */
    private fun useNightMode(mode: String) {
        if (!device.shell("cmd uimode night $mode").endsWith(mode)) device.shell("su 0 cmd uimode night $mode")
    }

    /** What the reader can do in the settings of the phone. */
    fun speakTurkish() = rebuildScreen { device.shell("cmd locale set-app-locales ${app.id} --locales tr") }

    /** Makes a [change] for which Android builds an open screen anew, and waits until the old one is gone. */
    private fun rebuildScreen(change: () -> Unit) {
        if (process().isEmpty()) return change()
        val old = waitForWindow(other = null)
        change()
        waitForWindow(other = old)
        // Until the new screen says something, everything on it would count as gone.
        check(device.wait({ labels().isNotEmpty() }, TIMEOUT)) { "the new screen stays empty, ${whoSeesWhat()}" }
    }

    /** Tells an app that shows nothing from a test that no longer sees what is on the screen, as happens on slow emulators. */
    private fun whoSeesWhat(): String {
        val seen = instrumentation.uiAutomation.windows.map { window ->
            val root = window.root
            "${window.title} (${root?.packageName}, children: ${root?.childCount})"
        }
        return "Android has ${window() ?: "no window of ${app.id}"} in front, and the test sees $seen"
    }

    private fun waitForWindow(other: String?): String {
        val deadline = SystemClock.uptimeMillis() + TIMEOUT
        while (true) {
            window()?.let { if (it != other) return it }
            check(SystemClock.uptimeMillis() < deadline) { "${app.id} shows no new window" }
            SystemClock.sleep(POLL)
        }
    }

    /** The app's window that takes the input, or nothing while it has none. Every new screen gets a window of its own. */
    private fun window(): String? =
        Regex("""mCurrentFocus=(Window\{\w+ \w+ ${Regex.escape(app.id)}/\S+)""").find(device.shell("dumpsys window"))?.groupValues?.get(1)

    fun useLargestText() { device.shell("settings put system font_scale 2.0") }

    /** The size of the screen in its natural position, its density and the Android version. */
    fun deviceShape(): String {
        val size = device.shell("wm size").substringAfterLast(' ')
        val density = device.shell("wm density").substringAfterLast(' ')
        return "$size, $density dpi, API ${Build.VERSION.SDK_INT}"
    }

    /** The app without the system's bars, [scale] times smaller, once nothing moves on it any more. */
    fun picture(scale: Int): Bitmap {
        assumeTrue("the saved pictures show our own app", app == TestedApp.RedCart)
        return pictureAtRest(scale)
    }

    /** From 0 for a black screen to 1 for a white one. */
    fun brightness(): Double {
        val picture = pictureAtRest(8)
        val pixels = IntArray(picture.width * picture.height).also { picture.getPixels(it, 0, picture.width, 0, 0, picture.width, picture.height) }
        return pixels.map { (Color.red(it) + Color.green(it) + Color.blue(it)) / 765.0 }.average()
    }

    private fun pictureAtRest(scale: Int): Bitmap {
        device.waitForIdle()
        var last = screenshot(scale)
        repeat(20) {
            SystemClock.sleep(200)
            val next = screenshot(scale)
            // While Android turns the screen it is black for a moment.
            if (next.sameAs(last) && !next.isOfOneColor()) return next
            last = next
        }
        error("the screen does not come to rest")
    }

    private fun Bitmap.isOfOneColor(): Boolean {
        val pixels = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }
        return pixels.all { it == pixels[0] }
    }

    private fun screenshot(scale: Int): Bitmap {
        val full = instrumentation.uiAutomation.takeScreenshot().copy(Bitmap.Config.ARGB_8888, false)
        val density = instrumentation.context.resources.displayMetrics.density
        val top = (STATUS_BAR_DP * density).toInt()
        val app = Bitmap.createBitmap(full, 0, top, full.width, full.height - top - (NAVIGATION_BAR_DP * density).toInt())
        return Bitmap.createScaledBitmap(app, app.width / scale, app.height / scale, true)
    }

    /** Scrolls fast and puts the finger down again at once, on a product of the first column, while the page still moves. */
    fun tapWhileScrolling() {
        val x = device.displayWidth / 4f
        fling(x)
        SystemClock.sleep(50)
        val tap = SystemClock.uptimeMillis()
        touch(MotionEvent.ACTION_DOWN, x, device.displayHeight * 0.5f, tap, tap)
        SystemClock.sleep(50)
        touch(MotionEvent.ACTION_UP, x, device.displayHeight * 0.5f, tap, SystemClock.uptimeMillis())
    }

    /** Scrolls fast and goes Back at once, while the page still moves. `back` would first wait until nothing moves. */
    fun backWhileScrolling() {
        fling(device.displayWidth / 2f)
        // The page has to move on its own before it goes.
        SystemClock.sleep(50 * PATIENCE)
        val press = SystemClock.uptimeMillis()
        for (action in listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) {
            instrumentation.uiAutomation.injectInputEvent(KeyEvent(press, SystemClock.uptimeMillis(), action, KeyEvent.KEYCODE_BACK, 0), false)
        }
    }

    /** How far down the screen [label] is, once it stands still. */
    fun heightOf(label: String): Int = onceStill(label) { it.visibleCenter.y }

    /**
     * Moves a finger up fast and lifts it, so that the page keeps moving.
     *
     * The events carry the times of an even movement. On a busy device a real delay before the finger
     * leaves would read as a finger that stopped, and the page would stand still.
     */
    private fun fling(x: Float) {
        val height = device.displayHeight
        val start = SystemClock.uptimeMillis()
        touch(MotionEvent.ACTION_DOWN, x, height * 0.7f, start, start)
        for (step in 1..SWIPE_STEPS) {
            val time = start + step * SWIPE_STEP_MILLIS
            SystemClock.sleep((time - SystemClock.uptimeMillis()).coerceAtLeast(0))
            touch(MotionEvent.ACTION_MOVE, x, height * (0.7f - 0.4f * step / SWIPE_STEPS), start, time)
        }
        touch(MotionEvent.ACTION_UP, x, height * 0.3f, start, start + SWIPE_STEPS * SWIPE_STEP_MILLIS)
    }

    /**
     * Drags the page up, and rests before the finger leaves. A page that was flung goes on ever more slowly, seems to stand
     * still when the app draws few frames, and then takes the next tap as a wish to stop.
     */
    fun scrollDown() {
        val x = device.displayWidth / 2
        // From above the bar at the bottom of a page, which takes a third of a low screen.
        val from = Point(x, device.displayHeight * 6 / 10)
        val to = Point(x, device.displayHeight * 2 / 10)
        drag(from, to)
    }

    /**
     * Drags the page and waits until it has moved and rests. A slow device draws it much later than the finger moves, and
     * until then everything seems to be where it was. At its end a page does not move.
     */
    private fun drag(from: Point, to: Point) {
        val before = layout()
        device.swipe(arrayOf(from, to, to), 30)
        device.wait({ layout() != before }, APPEARS)
        var last = layout()
        device.wait({
            SystemClock.sleep(STILL)
            val now = layout()
            (now == last).also { last = now }
        }, APPEARS)
    }

    /** Where everything is that a screen reader finds now. */
    private fun layout(): List<Rect> = device.findObjects(By.pkg(app.id)).mapNotNull {
        try {
            it.visibleBounds
        } catch (_: StaleObjectException) {
            null // It has left the screen since.
        }
    }

    /** Scrolls down until [label] is in reach, which it may already be on a large screen. */
    fun scrollTo(label: String) {
        repeat(MAX_SCROLLS) { if (!isInReach(label)) scrollDown() }
        waitFor(label)
    }

    /** Scrolls up until [label] is in reach. */
    fun scrollBackTo(label: String) {
        val x = device.displayWidth / 2
        val from = Point(x, device.displayHeight * 3 / 10)
        val to = Point(x, device.displayHeight * 6 / 10)
        repeat(MAX_SCROLLS) { if (!isInReach(label)) drag(from, to) }
        waitFor(label)
    }

    /** Android also finds what lies behind the bar at the bottom of a page, where a tap would hit the bar. */
    private fun isInReach(label: String): Boolean {
        repeat(3) {
            try {
                return find(label, APPEARS)?.isInReach() ?: false
            } catch (_: StaleObjectException) {
                // The item was drawn anew. The next look finds the new one.
            }
        }
        return false
    }

    private fun UiObject2.isInReach(): Boolean = visibleCenter.y < device.displayHeight * REACH

    /** Moves a finger from the middle of [label] down by [share] of the screen. */
    fun pullDown(label: String, share: Double) {
        val from = onceStill(label) { it.visibleCenter }
        device.swipe(from.x, from.y, from.x, from.y + (device.displayHeight * share).toInt(), 20)
    }

    // Only within the app, since the system's bars have a "Back" as well.
    private fun described(label: String) = By.pkg(app.id).desc(label)

    private fun written(label: String) = By.pkg(app.id).text(label)

    /** Everything a screen reader finds now. */
    fun labels(): List<String> = device.findObjects(By.pkg(app.id)).mapNotNull {
        try {
            it.contentDescription ?: it.text
        } catch (_: StaleObjectException) {
            null // It has left the screen since.
        }
    }

    private fun memoryReport(line: String): Int {
        val report = device.shell("dumpsys meminfo ${app.id}")
        return checkNotNull(Regex(line).find(report)) { report }.groupValues[1].toInt()
    }

    private fun find(label: String, timeout: Long): UiObject2? {
        val deadline = System.currentTimeMillis() + timeout
        do {
            // Android reports a button with a value under its text, and everything else under its description.
            (device.findObject(described(label)) ?: device.findObject(written(label)) ?: describedWithValue(label))?.let { return it }
            Thread.sleep(POLL)
        } while (System.currentTimeMillis() < deadline)
        return null
    }

    /** Before Android 11 a value had no place of its own, and Blood says it after the label. A product has more than one comma. */
    private fun describedWithValue(label: String): UiObject2? =
        if (Build.VERSION.SDK_INT >= 30) null else device.findObject(By.pkg(app.id).desc(Pattern.compile("${Pattern.quote(label)}, [^,]*")))

    private fun touch(action: Int, x: Float, y: Float, downTime: Long, eventTime: Long) {
        val event = MotionEvent.obtain(downTime, eventTime, action, x, y, 0)
        event.source = InputDevice.SOURCE_TOUCHSCREEN
        instrumentation.uiAutomation.injectInputEvent(event, false)
        event.recycle()
    }

    private companion object {
        /** How many times slower than usual the device may be, set with "-Ppatience". */
        val PATIENCE = InstrumentationRegistry.getArguments().getString("patience")?.toLong() ?: 1L
        val TIMEOUT = 5_000L * PATIENCE
        const val POLL = 50L

        /** Opens the app as the home screen does. Without this, Android puts a second screen on the first when something else opens it. */
        const val AS_LAUNCHER = "-a android.intent.action.MAIN -c android.intent.category.LAUNCHER"

        /** Longer than the time between two frames, or a page that moves seems to stand still. */
        val STILL = 100L * PATIENCE
        val SETTLE = 700L * PATIENCE

        /** Two taps with less time between them may count as a double tap. */
        const val DOUBLE_TAP = 500L

        /** Time enough for a screen to slide in. */
        val APPEARS = 1_500L * PATIENCE

        /** Each step takes 5 milliseconds. */
        const val SLIDE_STEPS = 60
        const val MOST_SLIDES = 5

        /** The letters that are typed at once. */
        const val PIECE = 10

        /** Small enough to compare quickly, and still shows whether anything moves. */
        const val REST_SCALE = 3
        const val MAX_SCROLLS = 5
        const val REACH = 0.8
        const val LINE_DP = 40
        const val STATUS_BAR_DP = 52
        const val NAVIGATION_BAR_DP = 24
        const val SWIPE_STEPS = 10
        const val SWIPE_STEP_MILLIS = 10L
    }
}

/** Opens the third product of the feed. */
fun ShopRobot.openJug() {
    waitForOneOf(app.jug, "All Products", "Retry")
    // A slow device that has just started may not get the products before the app gives up.
    if (shows("Retry")) {
        Log.w("ShopRobot", "The first products came too late, so the test asks for them again.")
        tap("Retry")
    }
    // On the way back to a feed that is scrolled down, its title is out of sight.
    waitForOneOf(app.jug, "All Products")
    // CoolMall has a banner above its products.
    scrollTo(app.jug)
    tap(app.jug)
    waitFor("Add to Cart")
}

/** From a product to the sheet with its versions. The button lies below the edge of a small screen. */
fun ShopRobot.openSheet() {
    scrollTo("Select Spec")
    tap("Select Spec")
    waitFor("Select Specification")
}

/** On the sheet. Its buttons do nothing until the app has taken in the choice. */
fun ShopRobot.chooseSmallJug() {
    tap(app.smallJug)
    waitFor(app.smallJugChosen)
}

/** From a product to all of its reviews. */
fun ShopRobot.openReviews() {
    scrollTo(app.allReviews)
    tap(app.allReviews)
    waitFor("Product Reviews")
}

/** From a product to an order of one small version of it. CoolMall asks to log in before it takes an order. */
fun ShopRobot.startOrder() {
    assumeTrue("needs no account", app == TestedApp.RedCart)
    openSheet()
    chooseSmallJug()
    tap("Buy Now")
    waitFor("Confirm Order")
}

/** From any tab to the top of the one about the reader, which stays where it was scrolled to. */
fun ShopRobot.openMe() {
    tap("Me")
    scrollBackTo("My Orders: View All")
}

/** From the feed to the coupon of a product called [title], and back. */
fun ShopRobot.receiveCoupon(title: String) {
    openJug()
    tap(app.coupons)
    tap("Receive: $title")
    back()
    waitUntilGone("Receive Coupons")
    // The page takes the next Back only once the sheet has slid out.
    waitFor("Add to Cart")
    back()
    waitUntilGone("Add to Cart")
    waitFor(app.jug)
}

/** From any tab to the settings. */
fun ShopRobot.openSettings() {
    openMe()
    scrollTo("Settings")
    tap("Settings")
    waitFor("Privacy & Agreement")
}

/** From any tab to the customer service. */
fun ShopRobot.openChat() {
    openMe()
    scrollTo("Customer Service")
    tap("Customer Service")
    waitFor("Send")
}

/** From any tab to a new note about the app with everything filled in, which is not submitted. */
fun ShopRobot.writeFeedback() {
    openMe()
    scrollTo("Feedback")
    tap("Feedback")
    tap("Submit Feedback")
    waitFor("Suggestion")
    tap("Problem")
    write("Feedback Content", "The red door is hard to find")
    write("Contact (Optional)", "555 0177")
}

/** From any tab to the addresses of the reader. */
fun ShopRobot.openAddresses() {
    openMe()
    scrollTo("Shipping Address")
    tap("Shipping Address")
    waitFor("New Address")
}

/** From the addresses to a new one with everything filled in, which is not saved. */
fun ShopRobot.writeAddress() {
    tap("New Address")
    waitFor("Add Address")
    write("Contact Person", "Ada Fox")
    write("Phone Number", "555 0177")
    write("Detail Address", "7 Mill Road, the red door on the other side of the yard")
    scrollTo("Region: Please select region")
    tap("Region: Please select region")
    listOf("Eastvale", "Tarrow", "Windmill Lane").forEach(::tap)
    waitFor("Region: Windmill Lane, Tarrow, Eastvale")
}

/** From the feed to the page to search on. */
fun ShopRobot.openSearch() {
    tap("Search Products")
    waitFor("Recommended")
}

/** Opens the cart over a product. */
fun ShopRobot.openCart() {
    openJug()
    tap("Cart")
    waitUntilGone("Add to Cart")
}

/**
 * A file as `pack_saved` in `saved.blood` writes it. After a name and a version, Blood's `bind.Pack` puts the values one
 * after another: numbers as varints, texts behind their length.
 */
private class SavedFile(name: String) {
    private val content = ByteArrayOutputStream()

    init {
        content.write(name.toByteArray())
        content.write(SAVED_VERSION)
    }

    fun put(number: Int) = varint(number).forEach { content.write(it.toInt()) }

    fun put(text: String) = text.toByteArray().let { put(it.size); content.write(it) }

    fun toByteArray(): ByteArray = content.toByteArray()
}

/** Whether the reader has seen the guide, as `Guide.saved` in `guide.blood` writes it. */
fun savedGuide(seen: Boolean): ByteArray = SavedFile("guide").run {
    put(if (seen) 1 else 0)
    toByteArray()
}

/** The search history as `SearchHistory.saved` in `search.blood` writes it, the latest of the [keywords] first. */
fun savedSearches(vararg keywords: String): ByteArray = SavedFile("searches").run {
    put(keywords.size)
    keywords.forEach(::put)
    toByteArray()
}

/**
 * A cart as `Cart.saved` in `cart.blood` writes it, from the places of products in the feed, the places of their
 * versions, and quantities. A product that is not among the recorded answers gets a name and a version that do not exist.
 */
fun savedCart(vararg lines: Triple<Int, Int, Int>): ByteArray = SavedFile("cart").run {
    put(lines.size)
    for ((place, version, quantity) in lines) {
        val id = place + 1
        val product = RecordedAnswers.product(id)
        val spec = product?.getJSONArray("specs")?.getJSONObject(version)
        put(id)
        put(product?.getString("title") ?: "Forgotten Mug")
        put(spec?.getInt("id") ?: (id * 10))
        put(spec?.getString("name") ?: "Standard")
        put(spec?.getInt("price") ?: 100)
        put(spec?.getInt("stock") ?: 5)
        val photos = checkNotNull(product ?: RecordedAnswers.product(1)).getJSONArray("photos").objects()
        val photo = photos.firstOrNull { it.getString("url") == spec?.getJSONArray("images")?.getString(0) } ?: photos.first()
        put(photo.getString("url").substringAfterLast('/').removeSuffix(".jpg").toInt())
        put(photo.getInt("width"))
        put(photo.getInt("height"))
        put(photo.getInt("color"))
        put(quantity)
        val isSelected = 0
        val isLeaving = 0
        put(isSelected)
        put(isLeaving)
    }
    toByteArray()
}

private fun JSONArray.objects() = List(length(), ::getJSONObject)

private const val SAVED_VERSION = 2

/** Seven bits a byte, the lowest first, and the highest bit says that more follow. */
private fun varint(number: Int): List<Byte> =
    if (number < 0x80) listOf(number.toByte()) else listOf((number and 0x7F or 0x80).toByte()) + varint(number ushr 7)

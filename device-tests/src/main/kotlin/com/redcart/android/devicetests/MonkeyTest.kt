package com.redcart.android.devicetests

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Every run takes another way. The message of a failure names the seed that repeats it. */
class MonkeyTest {
    @get:Rule
    val shop = ShopRobot()

    private val seed = System.currentTimeMillis()
    private val inTrouble = Regex("(CRASH|NOT RESPONDING): ${Regex.escape(shop.app.id)} ")

    /** Fast and blind: Android's monkey tool sends touches and keys without looking at the screen. */
    @Test
    fun aStormOfTouchesDoesNotCrashTheApp() {
        shop.start()
        shop.waitFor("All Products")
        val process = shop.process()
        val report = shop.letMonkeyLoose(seed, EVENTS)
        assertEquals("the app crashed, seed $seed\n$report", process, shop.process())
        assertFalse("the app was in trouble, seed $seed\n$report", inTrouble.containsMatchIn(report))
        assertTrue("the monkey stopped early, seed $seed\n$report", "Events injected: $EVENTS" in report)
    }

    /** Slow and deep: it presses only real buttons, and so gets to places that blind touches rarely find. */
    @Test
    fun aRandomWalkThroughTheButtonsDoesNotCrashTheApp() {
        shop.start()
        shop.waitFor("All Products")
        val process = shop.process()
        val random = Random(seed)
        repeat(STEPS) { step ->
            shop.doSomething(random)
            assertEquals("the app crashed at step $step, seed $seed", process, shop.process())
        }
    }

    private companion object {
        const val EVENTS = 3_000
        const val STEPS = 120
    }
}

package com.redcart.android.devicetests

import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Reports numbers and sets no limit, since they depend on the machine. Compare them with those of an earlier run. */
class FrameBenchmarkTest {
    @get:Rule
    val shop = ShopRobot()

    @Test
    fun theFeed() {
        report("frames-feed") {
            // From the top every time, over the same products in both apps. Further down, CoolMall waits for more.
            shop.kill()
            shop.start()
            shop.waitFor("All Products")
            // A photo that comes in late draws a frame of its own, long before the first one of the fling.
            shop.waitForPhotos()
            shop.frameGapsOfAFling()
        }
    }

    @Test
    fun aLongCart() {
        shop.replaceSavedCart(savedCart(*Array(100) { Triple(it, 0, 1) }))
        shop.start()
        shop.openCart()
        report("frames-cart") { shop.frameGapsOfAFling() }
    }

    private fun report(name: String, fling: () -> List<Double>) {
        val flings = List(10) { fling() }
        val gaps = flings.flatten()
        assertTrue("too few frames: ${flings.map { it.size }}", gaps.size > 100)
        report(name, mapOf(
            "median_ms" to gaps.percentile(0.5),
            "p90_ms" to gaps.percentile(0.9),
            "p99_ms" to gaps.percentile(0.99),
            // At 60 frames a second, a frame that comes this late was missed.
            "over_25_ms_percent" to 100.0 * gaps.count { it > 25 } / gaps.size,
        ))
    }
}

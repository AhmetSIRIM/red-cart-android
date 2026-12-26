package com.redcart.android.devicetests

import org.junit.Rule
import org.junit.Test

/** Reports numbers and sets no limit, since they depend on the machine. Compare them with those of an earlier run. */
class StartupBenchmarkTest {
    @get:Rule
    val shop = ShopRobot()

    @Test
    fun theFeedCanBeUsed() {
        shop.timeUntilUsable("All Products") // The first start after an install does extra work.
        val times = List(10) { shop.timeUntilUsable("All Products") }
        report("startup", mapOf("median_ms" to times.percentile(0.5), "fastest_ms" to times.min(), "slowest_ms" to times.max()))
    }
}

package com.redcart.android.devicetests

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MemoryLeakTest {
    @get:Rule
    val shop = ShopRobot()

    @Test
    fun aClosedScreenGivesItsMemoryBack() {
        shop.start()
        shop.waitFor("All Products")
        shop.recreate(WARM_UP)
        shop.waitForClosedScreensToGo()
        val before = shop.nativeMemory()
        shop.recreate(TIMES)
        shop.waitForClosedScreensToGo()
        val kept = (shop.nativeMemory() - before) / TIMES
        report("memory", mapOf("kept_kb_per_screen" to kept.toDouble()))
        assertTrue("every closed screen keeps $kept KB", kept < LIMIT)
        assertEquals("screens in memory", 1, shop.screensInMemory())
    }

    private companion object {
        /** The first screens fill caches that stay. */
        const val WARM_UP = 4
        const val TIMES = 10

        /**
         * In kilobytes. The emulator's own Vulkan driver, `vulkan.ranchu.so`, keeps between four and
         * five megabytes for every screen, and a Blood session that is not closed keeps far more.
         */
        const val LIMIT = 7_000
    }
}

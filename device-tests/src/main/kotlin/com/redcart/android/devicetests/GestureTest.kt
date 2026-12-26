package com.redcart.android.devicetests

import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class GestureTest {
    @get:Rule
    val shop = ShopRobot()

    @Test
    fun backClosesOneScreenAtATime() {
        shop.start()
        shop.openJug()
        shop.tap("Select Spec")
        shop.waitFor("Select Specification")
        shop.back()
        shop.waitUntilGone("Select Specification")
        shop.tap(shop.app.coupons)
        shop.waitFor("Receive Coupons")
        shop.back()
        shop.waitUntilGone("Receive Coupons")
        shop.tap("Cart")
        shop.waitFor("Cart is Empty")
        shop.back()
        shop.waitFor("Select Spec")
        shop.openReviews()
        shop.back()
        shop.waitUntilGone("Product Reviews")
        shop.waitFor(shop.app.allReviews)
        shop.back()
        // The feed is still scrolled to the product, so its title may be out of sight.
        shop.waitFor(shop.app.jug)
        shop.waitUntilGone("Add to Cart")
    }

    @Test
    fun aPullOnItsTopClosesTheSheet() {
        shop.start()
        shop.openJug()
        shop.tap("Select Spec")
        shop.pullDown("Select Specification", share = 0.3)
        shop.waitUntilGone("Select Specification")
        shop.waitFor("Select Spec")
    }

    @Test
    fun aTapOnAMovingFeedOnlyStopsIt() {
        repeat(5) { turn ->
            // From the top every time. At the end of the loaded products the page would stand still.
            shop.kill()
            shop.start()
            shop.waitFor("All Products")
            shop.tapWhileScrolling()
            assertFalse("a product opened at turn $turn", shop.turnsUp("Select Spec"))
        }
    }
}

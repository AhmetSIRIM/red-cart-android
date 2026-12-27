package com.redcart.android.devicetests

import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** The tab about the reader, and the orders it leads to. */
class MeTest {
    @get:Rule
    val shop = ShopRobot()

    @Before
    fun needsOurOwnApp() = assumeTrue("CoolMall asks to log in before it shows any of this", shop.app == TestedApp.RedCart)

    @Test
    fun anOrderCanBePaidAfterTheAppWasKilled() {
        orderAJug()
        shop.kill()
        shop.start()
        shop.openMe()
        shop.tap("Pending Payment")
        shop.waitFor("Order List")
        shop.waitForAll("Order 2", "Pending Payment", "Copper Amber Jug")
        shop.tap("Pay Now")
        shop.tap("Pay ¥200")
        shop.waitUntilGone("Pay ¥200")
        shop.waitForAll("Shipping to")
        shop.back()
        shop.waitUntilSelected("Pending Payment")
        shop.waitFor("No Orders Here")
        shop.back()
        shop.waitUntilGone("Order List")
        shop.tap("Pending Shipment")
        shop.waitFor("Order List")
        shop.waitForAll("Order 2", "Pending Shipment", "Copper Amber Jug")
    }

    @Test
    fun theTabsOfTheOrdersFollowAFingerAndTakeATap() {
        shop.start()
        shop.openMe()
        shop.tap("My Orders: View All")
        shop.waitFor("No Orders Here")
        shop.waitUntilSelected("All")
        shop.slideRowTo("Refund/After-sale", neighbor = "Pending Payment")
        shop.waitUntilGone("All")
        shop.tap("Refund/After-sale")
        shop.waitUntilSelected("Refund/After-sale")
    }

    @Test
    fun aProductThatWasLookedAtIsStillThereAfterTheAppWasKilled() {
        shop.start()
        shop.openJug()
        shop.kill()
        shop.start()
        shop.openMe()
        shop.scrollTo("Copper Amber Jug")
        shop.tap("Copper Amber Jug")
        shop.waitFor("Add to Cart")
        shop.back()
        shop.waitFor("My Orders: View All")
    }

    /** From nothing to an order that is not paid. */
    private fun orderAJug() {
        shop.start()
        shop.openJug()
        shop.startOrder()
        shop.tap("Submit Order")
        shop.waitFor("Pay ¥200")
    }
}

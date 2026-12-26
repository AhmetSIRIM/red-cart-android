package com.redcart.android.devicetests

import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class LifecycleTest {
    @get:Rule
    val shop = ShopRobot()

    @Test
    fun whatIsAddedIsStillThereAfterTheAppWasKilled() {
        shop.start()
        shop.openJug()
        shop.tap("Select Spec")
        shop.tap(shop.app.smallJug)
        shop.app.oneMore?.let {
            shop.scrollTo(it)
            shop.tap(it)
        }
        shop.tap("Add to Cart")
        shop.waitUntilGone("Select Specification")
        shop.kill()
        shop.start()
        shop.openCart()
        shop.waitFor(shop.app.jugInCart)
        if (shop.app == TestedApp.RedCart) {
            shop.tap("Select All")
            shop.waitFor("Total: ¥400.00")
        }
    }

    /** CoolMall asks to log in before it gives out a coupon. */
    @Test
    fun aReceivedCouponIsStillThereAfterTheAppWasKilled() {
        assumeTrue("needs no account", shop.app == TestedApp.RedCart)
        shop.start()
        shop.openJug()
        shop.tap(shop.app.coupons)
        shop.tap("Receive: Welcome to the shop")
        shop.waitFor("Received: Welcome to the shop")
        shop.kill()
        shop.start()
        shop.openJug()
        shop.tap(shop.app.coupons)
        shop.waitFor("Received: Welcome to the shop")
        shop.waitFor("Receive: For the whole table")
    }

    @Test
    fun theProductIsStillOpenAfterAndroidStoppedTheAppInTheBackground() {
        shop.start()
        shop.openJug()
        shop.killInBackground()
        shop.start()
        shop.waitFor("Select Spec")
        shop.waitFor("Copper Amber Jug")
    }

    @Test
    fun theSheetAndItsChoiceSurviveARotation() {
        shop.start()
        shop.openJug()
        shop.tap("Select Spec")
        shop.tap(shop.app.smallJug)
        shop.waitFor(shop.app.smallJugChosen)
        shop.turnToLandscape()
        shop.waitFor(shop.app.smallJugChosen)
        shop.turnToPortrait()
        shop.waitFor(shop.app.smallJugChosen)
    }

    @Test
    fun theReviewsAreStillOpenAfterAndroidStoppedTheAppInTheBackground() {
        shop.start()
        shop.openJug()
        shop.openReviews()
        shop.killInBackground()
        shop.start()
        shop.waitFor("Product Reviews")
        shop.back()
        shop.waitUntilGone("Product Reviews")
        shop.waitFor("Add to Cart")
    }

    @Test
    fun anOrderAndItsRemarkSurviveWhenAndroidStopsTheAppInTheBackground() {
        shop.start()
        shop.openJug()
        shop.startOrder()
        shop.write("Order Remark", "Ring twice")
        shop.killInBackground()
        shop.start()
        shop.waitFor("Ring twice")
        shop.tap("Submit Order")
        shop.waitFor("Pay ¥200")
        shop.killInBackground()
        shop.start()
        shop.tap("Pay ¥200")
        shop.waitFor("Pending Shipment")
        shop.scrollTo("Order Remark: Ring twice")
    }

    @Test
    fun aRemarkSurvivesARotation() {
        shop.start()
        shop.openJug()
        shop.startOrder()
        shop.write("Order Remark", "Ring twice")
        shop.turnToLandscape()
        shop.scrollTo("Ring twice")
        shop.turnToPortrait()
        shop.waitFor("Ring twice")
        shop.waitFor("Submit Order")
    }

    @Test
    fun theCartKeepsItsModeAndSelectionThroughAThemeChange() {
        shop.start()
        shop.openJug()
        shop.tap("Select Spec")
        shop.tap(shop.app.smallJug)
        shop.tap("Add to Cart")
        shop.waitUntilGone("Select Specification")
        shop.tap("Cart")
        shop.tap("Edit")
        shop.tap(shop.app.jugSelector)
        shop.waitFor("Delete(1)")
        shop.useDarkMode()
        shop.waitFor("Delete(1)")
    }
}

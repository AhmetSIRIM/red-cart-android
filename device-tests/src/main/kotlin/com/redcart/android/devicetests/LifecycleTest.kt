package com.redcart.android.devicetests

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

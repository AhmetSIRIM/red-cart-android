package com.redcart.android.devicetests

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class GestureTest {
    @get:Rule
    val shop = ShopRobot()

    @Test
    fun backClosesOneScreenAtATime() {
        shop.start()
        shop.openJug()
        shop.openSheet()
        shop.back()
        shop.waitUntilGone("Select Specification")
        shop.tap(shop.app.coupons)
        shop.waitFor("Receive Coupons")
        shop.back()
        shop.waitUntilGone("Receive Coupons")
        shop.tap("Cart")
        shop.waitFor("Cart is Empty")
        shop.back()
        shop.waitFor("Add to Cart")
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
    fun backLeavesTheAppFromEveryTab() {
        shop.start()
        shop.waitFor("All Products")
        shop.tap("Cart")
        shop.waitFor("Cart is Empty")
        shop.back()
        shop.waitUntilLeft()
        assertTrue("the app crashed", shop.process().isNotEmpty())
        shop.start()
        shop.openCategories()
        shop.back()
        shop.waitUntilLeft()
        assertTrue("the app crashed", shop.process().isNotEmpty())
        shop.start()
        shop.tap("Home")
        shop.waitFor("All Products")
        shop.back()
        shop.waitUntilLeft()
        assertTrue("the app crashed", shop.process().isNotEmpty())
    }

    @Test
    fun backLeavesAnOrderForWhereItBegan() {
        shop.start()
        shop.openJug()
        shop.startOrder()
        shop.back()
        shop.waitFor("Add to Cart")
        // The sheet still has the choice.
        shop.tap("Buy Now")
        shop.waitFor(shop.app.smallJugChosen)
        shop.tap("Buy Now")
        shop.tap("Submit Order")
        shop.waitFor("Checkout")
        shop.back()
        shop.waitFor("Pending Payment")
        shop.back()
        shop.waitFor("Add to Cart")
    }

    @Test
    fun theSearchKeyOfTheKeyboardSearches() {
        assumeTrue("asks for what only our app calls so", shop.app == TestedApp.RedCart)
        shop.start()
        shop.openSearch()
        // None of the suggestions, so that the text can only be found in the field.
        shop.submit("Search Products", "Copper")
        shop.waitUntilGone("Recommended")
        shop.waitFor(LAMP)
        shop.back()
        shop.waitFor("Search History")
    }

    /** The keyboard takes most of a low screen. */
    @Test
    fun aRemarkCanBeSeenWhileItIsWrittenInLandscape() {
        shop.start()
        shop.openJug()
        shop.startOrder()
        shop.turnToLandscape()
        shop.write("Order Remark", "Ring twice") {
            assertTrue("the remark lies behind something", shop.showsALine("Ring twice"))
        }
        shop.waitFor("Ring twice")
    }

    /** Android may shrink the window for the keyboard, and Blood tells its height. Only one of them may count. */
    @Test
    fun thePageMakesRoomForTheKeyboardOnlyOnce() {
        shop.start()
        shop.openJug()
        shop.startOrder()
        shop.write("Order Remark", "Ring twice") {
            // The title leaves the screen when the page makes too much room.
            shop.waitFor("Confirm Order")
            assertTrue("the remark lies behind something", shop.showsALine("Ring twice"))
        }
    }

    @Test
    fun theMenuKeyOfAKeyboardDoesNotStopTheOtherKeys() {
        shop.start()
        shop.openJug()
        // At the second press Android 10 would open an empty menu of its own.
        shop.pressMenuKey()
        shop.pressMenuKey()
        shop.back()
        shop.waitUntilGone("Add to Cart")
        shop.waitFor(shop.app.jug)
    }

    @Test
    fun aPullOnItsTopClosesTheSheet() {
        shop.start()
        shop.openJug()
        shop.openSheet()
        shop.pullDown("Select Specification", share = 0.3)
        shop.waitUntilGone("Select Specification")
        shop.waitFor("Add to Cart")
    }

    @Test
    fun aTapOnAMovingFeedOnlyStopsIt() {
        repeat(5) { turn ->
            // From the top every time. At the end of the loaded products the page would stand still.
            shop.kill()
            shop.start()
            shop.waitFor("All Products")
            shop.tapWhileScrolling()
            assertFalse("a product opened at turn $turn", shop.turnsUp("Add to Cart"))
        }
    }

    @Test
    fun aFlingEndsWithItsPage() {
        shop.start()
        shop.waitFor("All Products")
        shop.scrollTo(shop.app.jug)
        val height = shop.heightOf(shop.app.jug)
        repeat(3) { turn ->
            shop.openJug()
            // A page that is still sliding in would leave the finger to the feed.
            shop.heightOf("Add to Cart")
            shop.backWhileScrolling()
            shop.waitUntilGone("Add to Cart")
            assertEquals("the feed moved at turn $turn", height, shop.heightOf(shop.app.jug))
        }
    }
}

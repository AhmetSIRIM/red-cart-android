package com.redcart.android.devicetests

import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class DataRobustnessTest {
    @get:Rule
    val shop = ShopRobot()

    @Test
    fun aDamagedCartStartsEmpty() {
        shop.replaceSavedCart("garbage".toByteArray())
        shop.start()
        shop.openCart()
        shop.waitFor("Cart is Empty")
    }

    @Test
    fun aDamagedSearchHistoryStartsEmpty() {
        shop.replaceSavedSearches(savedSearches("Lamp", "Jug").dropLast(1).toByteArray())
        shop.start()
        shop.openSearch()
        assertFalse(shop.turnsUp("Search History"))
        shop.tap("Teapot")
        shop.waitUntilGone("Recommended")
        shop.kill()
        shop.start()
        shop.openSearch()
        shop.waitFor("Search History")
    }

    @Test
    fun linesTheShopNoLongerSellsAreLeftOut() {
        shop.replaceSavedCart(savedCart(Triple(2, 1, 1), Triple(9_999_999, 0, 1)))
        shop.start()
        shop.openCart()
        shop.tap("Select All")
        shop.waitFor("Checkout(1)")
    }

    @Test
    fun theCartWorksWhenItCannotBeSaved() {
        shop.refuseToSave()
        shop.start()
        shop.openJug()
        shop.openSheet()
        shop.chooseSmallJug()
        shop.tap("Add to Cart")
        shop.waitFor("Added to cart successfully")
        shop.tap("Cart")
        shop.waitFor("Copper Amber Jug, Small")
    }

    @Test
    fun aCartThatCouldNotBeSavedIsSavedWhenTheReaderLeaves() {
        shop.refuseToSave()
        shop.start()
        shop.openJug()
        shop.openSheet()
        shop.chooseSmallJug()
        shop.tap("Add to Cart")
        shop.waitFor("Added to cart successfully")
        shop.allowToSave()
        shop.killInBackground()
        // Else Android brings back the page of the jug.
        shop.kill()
        shop.start()
        shop.openCart()
        shop.waitFor("Copper Amber Jug, Small")
    }

    @Test
    fun aLongCartScrollsAndDeletes() {
        shop.replaceSavedCart(savedCart(*Array(60) { Triple(it, 1, 1) }))
        shop.start()
        shop.openCart()
        shop.scrollTo("Copper Amber Jug, Small")
        repeat(4) { shop.scrollDown() }
        assertFalse(shop.shows("Copper Amber Jug, Small"))
        shop.tap("Edit")
        shop.tap("Select All")
        // The cart drops the one that is sold out.
        shop.tap("Delete(59)")
        shop.waitFor("Cart is Empty")
    }
}

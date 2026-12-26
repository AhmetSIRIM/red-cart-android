package com.redcart.android.devicetests

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
        shop.tap("Select Spec")
        shop.tap("Small, ¥200.00")
        shop.tap("Add to Cart")
        shop.waitFor("Added to cart successfully")
        shop.tap("Cart")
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
        assertTrue(shop.labels().any { it.startsWith("Delete(") })
        shop.tap(shop.labels().first { it.startsWith("Delete(") })
        shop.waitFor("Cart is Empty")
    }
}

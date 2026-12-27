package com.redcart.android.devicetests

import org.junit.Assert.assertFalse
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** From a word to the products with it in their names. */
class SearchTest {
    @get:Rule
    val shop = ShopRobot()

    @Before
    fun needsOurOwnApp() = assumeTrue("the labels are those of our own app", shop.app == TestedApp.RedCart)

    @Test
    fun anotherSearchAmongTheResultsStaysOutOfTheHistory() {
        shop.start()
        shop.openSearch()
        shop.submit("Search Products", "Copper")
        shop.waitFor(shop.app.jug)
        shop.submit("Copper", " Lily", whole = "Copper Lily")
        shop.waitUntilGone(shop.app.jug)
        shop.waitFor(LAMP)
        shop.back()
        shop.waitFor("Search History")
        shop.waitForField("Copper")
        // The results slide out with their own text still in the field.
        shop.waitUntilGone("Copper Lily")
        assertFalse("the page below has another text now", shop.turnsUp("Copper Lily"))
        shop.back()
        shop.waitFor("All Products")
    }

    @Test
    fun theRetryOfTheResultsIsNotBehindTheKeyboard() {
        shop.start()
        shop.openCategories()
        shop.server.behave(StubServer.Behavior.FAILS, "info/page")
        shop.tap("Lamps")
        shop.waitFor("Network Error")
        shop.type("Search Products", "studio")
        shop.server.behave(StubServer.Behavior.ANSWERS)
        // Behind the keyboard the tap would only write a letter.
        shop.tap("Retry")
        shop.waitFor(LAMP)
    }
}

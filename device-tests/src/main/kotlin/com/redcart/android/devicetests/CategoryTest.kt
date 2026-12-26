package com.redcart.android.devicetests

import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** From the types of products to the products of one type. */
class CategoryTest {
    @get:Rule
    val shop = ShopRobot()

    @Before
    fun needsOurOwnApp() = assumeTrue("the labels are those of our own app", shop.app == TestedApp.RedCart)

    @Test
    fun theTypesAndTheirGroupsStayInStep() {
        shop.start()
        shop.openCategories()
        shop.waitUntilSelected("Kitchen and Dining")
        shop.tap("Jewelry")
        shop.waitUntilSelected("Jewelry")
        shop.waitFor("Rings")
        shop.waitUntilGone("Teapots")
        shop.tap("Kitchen and Dining")
        shop.waitFor("Teapots")
        shop.waitUntilSelected("Kitchen and Dining")
        // A swipe while the types still move would only stop them.
        shop.waitForPhotos()
        repeat(3) { if (shop.shows("Teapots")) shop.scrollDown() }
        shop.waitUntilGone("Teapots")
        shop.waitUntilSelected("Kitchen and Dining", selected = false)
    }

    @Test
    fun aTypeLeadsToItsProductsAndBack() {
        shop.start()
        shop.openLamps()
        shop.tap(LAMP)
        shop.waitFor("Add to Cart")
        shop.back()
        shop.waitUntilGone("Add to Cart")
        shop.waitFor(LAMP)
        shop.back()
        shop.waitUntilGone(LAMP)
        shop.waitUntilSelected("Category")
    }

    @Test
    fun aWordFindsProductsByTheirName() {
        shop.start()
        shop.openLamps()
        shop.write("Search Products", "studio")
        shop.tap("Search")
        shop.waitUntilGone(LAMP)
        shop.waitFor(CHEAP_LAMP)
    }

    @Test
    fun typesThatDidNotComeAreThereAfterARetry() {
        shop.server.behave(StubServer.Behavior.FAILS, "type/list")
        shop.start()
        shop.tap("Category")
        shop.waitFor("Network Error")
        shop.server.behave(StubServer.Behavior.ANSWERS)
        shop.tap("Retry")
        shop.waitFor("Teapots")
    }

    /** The keyboard takes most of a low screen. */
    @Test
    fun aPriceCanBeSeenWhileItIsWrittenInLandscape() {
        shop.start()
        shop.openLamps()
        shop.tap("Filter")
        shop.waitFor("Lowest price")
        shop.turnToLandscape()
        // The field has to be there, or the robot would scroll to look for it.
        shop.waitFor("Lowest price")
        shop.write("Lowest price", "4000") { check(shop.showsALine("4000")) { "the price lies behind something" } }
        shop.tap("Confirm")
        shop.waitUntilGone("Confirm")
        shop.turnToPortrait()
        shop.waitFor(DEAR_LAMP)
        shop.waitUntilGone(LAMP)
    }
}

/** The first lamp of the shop. */
const val LAMP = "Copper Lily Lamp, Now in three sizes, ¥3640.00, 5149 Sold"

/** Far below the first lamps, until the reader looks for its name. */
const val CHEAP_LAMP = "Mellow Studio Lamp, ¥640.00, 950 Sold"

/** Far below the first lamps, until those that cost less than 4000 are left out. */
const val DEAR_LAMP = "Quiet Wisteria Lamp, ¥4960.00, 6499 Sold"

fun ShopRobot.openCategories() {
    tap("Category")
    waitFor("Teapots")
}

/** Opens all products of one type. */
fun ShopRobot.openLamps() {
    openCategories()
    tap("Lamps")
    waitFor(LAMP)
}

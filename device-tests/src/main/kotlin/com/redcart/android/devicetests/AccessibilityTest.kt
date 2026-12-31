package com.redcart.android.devicetests

import android.view.accessibility.AccessibilityNodeInfo
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class AccessibilityTest {
    @get:Rule
    val shop = ShopRobot()

    @Test
    fun theFeedPassesGooglesChecks() {
        shop.start()
        shop.waitFor("All Products")
        assertNoProblems()
    }

    @Test
    fun theTabWithTheCartPassesGooglesChecks() {
        shop.replaceSavedCart(savedCart(Triple(2, 0, 1)))
        shop.start()
        shop.waitFor("All Products")
        shop.tap("Cart")
        shop.waitFor("Select All")
        shop.waitForPhotos()
        assertNoProblems()
    }

    @Test
    fun theTabWithTheTypesPassesGooglesChecks() {
        shop.start()
        shop.openCategories()
        shop.waitForPhotos()
        assertNoProblems()
    }

    @Test
    fun theFoundProductsPassGooglesChecks() {
        assumeTrue("the labels are those of our own app", shop.app == TestedApp.RedCart)
        shop.start()
        shop.openLamps()
        shop.waitForPhotos()
        assertNoProblems()
        shop.tap("Show as list")
        shop.waitFor("Show as tiles")
        shop.waitForPhotos()
        assertNoProblems()
        shop.tap("Filter")
        shop.waitFor("Lowest price")
        shop.waitForPhotos()
        assertNoProblems()
    }

    /** CoolMall does not tell. */
    @Test
    fun aScreenReaderHearsWhichTabIsSelected() {
        assumeTrue("CoolMall only shows it by color", shop.app == TestedApp.RedCart)
        shop.start()
        shop.waitFor("All Products")
        shop.waitUntilSelected("Home")
        shop.waitUntilSelected("Cart", selected = false)
        shop.press("Cart")
        shop.waitFor("Cart is Empty")
        shop.waitUntilSelected("Cart")
        shop.waitUntilSelected("Home", selected = false)
    }

    @Test
    fun aFailedFeedPassesGooglesChecks() {
        assumeTrue("CoolMall asks a server that we cannot change", shop.app == TestedApp.RedCart)
        shop.server.behave(StubServer.Behavior.FAILS)
        shop.start()
        shop.waitFor("Network Error")
        assertNoProblems()
    }

    @Test
    fun thePageToSearchOnPassesGooglesChecks() {
        shop.replaceSavedSearches(savedSearches("Copper Amber Jug", "Mug"))
        shop.start()
        shop.openSearch()
        shop.waitFor("Search History")
        assertNoProblems()
    }

    @Test
    fun aProductPassesGooglesChecks() {
        shop.start()
        shop.openJug()
        assertNoProblems()
    }

    @Test
    fun theSheetPassesGooglesChecks() {
        shop.start()
        shop.openJug()
        shop.openSheet()
        assertNoProblems()
    }

    @Test
    fun theCartPassesGooglesChecks() {
        shop.start()
        shop.openJug()
        shop.openSheet()
        shop.chooseSmallJug()
        shop.tap("Add to Cart")
        shop.waitUntilGone("Select Specification")
        shop.tap("Cart")
        shop.waitFor("Select All")
        assertNoProblems()
    }

    @Test
    fun theCouponsPassGooglesChecks() {
        shop.start()
        shop.openJug()
        shop.tap(shop.app.coupons)
        shop.waitFor("Receive Coupons")
        assertNoProblems()
    }

    @Test
    fun theAddressesPassGooglesChecks() {
        assumeTrue("CoolMall asks to log in before it shows any of this", shop.app == TestedApp.RedCart)
        shop.start()
        shop.openAddresses()
        assertNoProblems()
        shop.tap("Delete 12 Lantern Street, second floor")
        shop.waitFor("Cancel")
        assertNoProblems()
        shop.back()
        shop.waitUntilGone("Cancel")
        shop.tap("Edit 12 Lantern Street, second floor")
        shop.waitFor("Edit Address")
        assertNoProblems()
        shop.tap("Region: Harbor Quarter, Port Marlow, Westmark")
        shop.waitFor("Please select region")
        assertNoProblems()
    }

    @Test
    fun theReceivedCouponsAndTheFootprintsPassGooglesChecks() {
        assumeTrue("CoolMall asks to log in before it shows any of this", shop.app == TestedApp.RedCart)
        shop.start()
        shop.receiveCoupon("For the whole table")
        shop.openMe()
        shop.scrollTo("Coupons")
        shop.tap("Coupons")
        shop.waitFor("Use Now: For the whole table")
        assertNoProblems()
        shop.back()
        shop.waitUntilGone("Use Now: For the whole table")
        shop.scrollTo("My Footprint: View All")
        shop.tap("My Footprint: View All")
        shop.waitFor("Clear (1)")
        shop.waitForPhotos()
        assertNoProblems()
    }

    @Test
    fun theSettingsPassGooglesChecks() {
        assumeTrue("CoolMall has other settings", shop.app == TestedApp.RedCart)
        shop.start()
        shop.openSettings()
        assertNoProblems()
        shop.tap("Theme Color: Aurora Blue")
        shop.waitFor("Sunset Orange")
        assertNoProblems()
        shop.back()
        shop.waitUntilGone("Sunset Orange")
        shop.scrollTo("About App")
        shop.tap("About App")
        shop.waitFor("Source Code: Red Cart on GitHub")
        assertNoProblems()
        shop.scrollTo("Privacy Policy")
        shop.tap("Privacy Policy")
        shop.waitFor("1. What stays on your phone")
        assertNoProblems()
    }

    @Test
    fun theGuidePassesGooglesChecks() {
        assumeTrue("CoolMall has another guide", shop.app == TestedApp.RedCart)
        shop.replaceSavedGuide(seen = false)
        shop.start()
        shop.waitFor("Red Cart, an Experiment")
        assertNoProblems()
        shop.choose("Next page")
        shop.waitFor("Every Pixel by Blood")
        shop.choose("Previous page")
        shop.waitFor("Red Cart, an Experiment")
    }

    @Test
    fun theFeedbackPassesGooglesChecks() {
        assumeTrue("CoolMall asks to log in before it shows any of this", shop.app == TestedApp.RedCart)
        shop.start()
        shop.writeFeedback()
        assertNoProblems()
        shop.tap("Submit")
        shop.waitUntilGone("Suggestion")
        assertNoProblems()
    }

    @Test
    fun theChatPassesGooglesChecks() {
        assumeTrue("CoolMall asks to log in before it shows any of this", shop.app == TestedApp.RedCart)
        shop.start()
        shop.openChat()
        assertNoProblems()
        shop.server.behave(StubServer.Behavior.FAILS, "/cs/ask")
        shop.typeHere("Message", "Hello")
        shop.tap("Send")
        shop.waitFor("Not sent. Try Again: Hello")
        assertNoProblems()
    }

    @Test
    fun theReviewsPassGooglesChecks() {
        shop.start()
        shop.openJug()
        shop.openReviews()
        assertNoProblems()
    }

    @Test
    fun aScreenReaderReachesTheProductsBeyondTheEdge() {
        assumeTrue("CoolMall asks to log in before it shows any of this", shop.app == TestedApp.RedCart)
        shop.start()
        shop.waitFor("All Products")
        val opened = mutableListOf<String>()
        // As many as the row holds. On a tablet, fewer would fit beside each other.
        while (opened.size < 8) {
            shop.waitForPhotos()
            val product = shop.labels().firstOrNull { it.endsWith(" Sold") && it !in opened }
            if (product == null) {
                shop.scrollDown()
                continue
            }
            shop.scrollTo(product)
            shop.tap(product)
            shop.waitFor("Add to Cart")
            shop.back()
            shop.waitUntilGone("Add to Cart")
            opened += product
        }
        shop.openMe()
        val latest = opened.last().substringBefore(',')
        val earliest = opened.first().substringBefore(',')
        shop.waitFor(latest)
        repeat(opened.size) { if (!shop.shows(earliest)) shop.choose("Next products") }
        shop.waitFor(earliest)
        shop.waitUntilGone(latest)
        repeat(opened.size) { if (!shop.shows(latest)) shop.choose("Previous products") }
        shop.waitFor(latest)
    }

    @Test
    fun theReaderAndTheirOrdersPassGooglesChecks() {
        assumeTrue("CoolMall asks to log in before it shows any of this", shop.app == TestedApp.RedCart)
        shop.start()
        shop.openJug()
        shop.startOrder()
        shop.tap("Submit Order")
        shop.waitFor("Pay ¥200")
        shop.kill()
        shop.start()
        shop.openMe()
        shop.scrollTo("Copper Amber Jug")
        shop.waitForPhotos()
        assertNoProblems()
        shop.tap("My Orders: View All")
        shop.waitFor("Pay Now")
        shop.waitForPhotos()
        assertNoProblems()
    }

    @Test
    fun anOrderPassesGooglesChecks() {
        shop.start()
        shop.openJug()
        shop.startOrder()
        assertNoProblems()
        shop.tap("Submit Order")
        shop.waitFor("Checkout")
        assertNoProblems()
        shop.tap("Pay ¥200")
        shop.waitFor("Pending Shipment")
        assertNoProblems()
    }

    @Test
    fun theStepsOfAnOrderPassGooglesChecks() {
        assumeTrue("CoolMall asks to log in before it shows any of this", shop.app == TestedApp.RedCart)
        shop.start()
        shop.openJug()
        shop.startOrder()
        shop.tap("Submit Order")
        shop.waitFor("Checkout")
        shop.back()
        shop.waitUntilGone("Checkout")
        shop.tap("Cancel Order")
        shop.waitFor("Select Cancel Reason")
        assertNoProblems()
        shop.back()
        shop.waitUntilGone("Select Cancel Reason")
        shop.tap("Pay Now")
        shop.tap("Pay ¥200")
        shop.waitFor("Pending Receipt", timeout = 90_000)
        assertNoProblems()
        shop.tap("View Logistics")
        shop.waitFor("Logistics Detail")
        assertNoProblems()
        shop.back()
        shop.waitUntilGone("Logistics Detail")
        shop.tap("Refund")
        shop.waitFor("Refund Request")
        assertNoProblems()
        shop.back()
        shop.waitUntilGone("Refund Request")
        shop.tap("Confirm Receipt")
        shop.waitFor("Cancel")
        assertNoProblems()
        shop.tap("Confirm")
        shop.tap("Review Now")
        shop.waitFor("Submit Review")
        assertNoProblems()
    }

    /** Voice control sends a whole text instead of typing it. */
    @Test
    fun aRemarkCanBeSetByAService() {
        shop.start()
        shop.openJug()
        shop.startOrder()
        shop.scrollTo("Order Remark")
        shop.setText("Order Remark", "Ring twice")
        shop.waitFor("Ring twice")
    }

    /** A screen reader does not touch the screen. It asks Android to press and to scroll. */
    @Test
    fun aProductCanBeBoughtWithAScreenReader() {
        shop.start()
        shop.waitFor("All Products")
        shop.ask(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) { it.isScrollable }
        shop.waitUntilGone("All Products")
        shop.ask(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) { it.isScrollable }
        shop.waitFor("All Products")
        shop.scrollTo(shop.app.jug)
        shop.press(shop.app.jug)
        shop.waitFor("Add to Cart")
        shop.scrollTo("Select Spec")
        shop.press("Select Spec")
        shop.press(shop.app.smallJug)
        shop.waitFor(shop.app.smallJugChosen)
        shop.press("Add to Cart")
        shop.waitUntilGone("Select Specification")
        shop.press("Cart")
        shop.waitFor(shop.app.jugInCart)
        // CoolMall asks to log in before it takes an order.
        if (shop.app == TestedApp.CoolMall) return
        shop.press(shop.app.jugInCart)
        shop.press("Checkout(1)")
        shop.press("Submit Order")
        shop.press("Pay ¥200")
        shop.waitFor("Pending Shipment")
    }

    private fun assertNoProblems() = assertEquals("", shop.accessibilityProblems().joinToString("\n"))
}

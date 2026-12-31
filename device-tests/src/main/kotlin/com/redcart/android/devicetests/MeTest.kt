package com.redcart.android.devicetests

import android.os.Build
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** The tab about the reader, and the pages it leads to. */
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
    fun aPaidOrderIsFollowedReceivedAndReviewed() {
        orderAJug()
        shop.tap("Pay ¥200")
        // The shop packs the order for a minute.
        shop.waitFor("Pending Receipt", timeout = 90_000)
        shop.tap("View Logistics")
        shop.waitFor("Logistics Detail")
        shop.waitForAll("The carrier has picked up the order")
        shop.back()
        shop.waitUntilGone("Logistics Detail")
        shop.tap("Confirm Receipt")
        shop.tap("Confirm")
        shop.tap("Review Now")
        shop.tap("4 stars")
        shop.waitFor("Good")
        shop.write("Product Review", "Holds a lot")
        shop.tap("Submit Review")
        shop.waitFor("Completed")
        shop.kill()
        shop.start()
        shop.openMe()
        shop.tap("My Orders: View All")
        shop.waitForAll("Order 2", "Completed")
        shop.tap(shop.labels().first { it.startsWith("Order 2") })
        shop.scrollTo("Your Reviews")
        shop.waitForAll("Copper Amber Jug", "4 of 5 stars", "Holds a lot")
    }

    @Test
    fun theMoneyIsAskedBackWithAReason() {
        orderAJug()
        shop.tap("Pay ¥200")
        shop.waitFor("Pending Shipment")
        shop.tap("Refund")
        shop.tap("Submit")
        shop.waitFor("Please select a reason")
        shop.tap("Application Reason: Please Select")
        shop.tap("Wrong product")
        shop.waitFor("Application Reason: Wrong product")
        shop.tap("Submit")
        shop.waitFor("Refunding")
        shop.scrollTo("Refund Status: Applying")
    }

    @Test
    fun anOrderThatIsNotPaidCanBeCalledOff() {
        orderAJug()
        shop.back()
        shop.waitUntilGone("Pay ¥200")
        shop.tap("Cancel Order")
        shop.waitFor("Select Cancel Reason")
        shop.back()
        shop.waitUntilGone("Select Cancel Reason")
        shop.tap("Cancel Order")
        shop.tap("Wrong address")
        shop.waitFor("Closed")
        shop.tap("Buy Again")
        shop.waitFor("Add to Cart")
    }

    @Test
    fun theTabsOfTheOrdersFollowAFingerAndTakeATap() {
        shop.start()
        shop.openMe()
        shop.tap("My Orders: View All")
        shop.waitFor("No Orders Here")
        shop.waitUntilSelected("All")
        // A tablet has room for all of them, so there the row stays where it is.
        if (!shop.shows("Refund/After-sale")) {
            shop.slideRowTo("Refund/After-sale", neighbor = "Pending Payment")
            shop.waitUntilGone("All")
        }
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

    @Test
    fun aNewAddressIsStillThereAfterTheAppWasKilledAndTakesAnOrder() {
        shop.start()
        shop.openAddresses()
        shop.writeAddress()
        shop.tap("Save")
        shop.waitUntilGone("Add Address")
        shop.waitForAll("Ada Fox", "7 Mill Road")
        shop.kill()
        shop.start()
        shop.openJug()
        shop.startOrder()
        shop.waitForAll("Shipping to Robin Vale")
        shop.tap(shop.labels().first { it.startsWith("Shipping to Robin Vale") })
        shop.waitFor("New Address")
        shop.waitForAll("Ada Fox", "7 Mill Road")
        shop.tap(shop.labels().first { it.startsWith("Ada Fox") })
        shop.waitUntilGone("New Address")
        shop.waitForAll("Shipping to Ada Fox")
        shop.tap("Submit Order")
        shop.waitFor("Pay ¥200")
    }

    @Test
    fun anAddressGoesOnlyAfterAQuestion() {
        shop.start()
        shop.openAddresses()
        shop.tap(DELETE)
        shop.waitFor("Cancel")
        shop.back()
        shop.waitUntilGone("Cancel")
        shop.tap(DELETE)
        shop.tap("Delete")
        shop.waitFor("No Addresses Here")
        shop.back()
        shop.waitUntilGone("New Address")
        shop.tap("Home")
        shop.openJug()
        shop.startOrder()
        shop.tap("Submit Order")
        shop.waitFor("Please select shipping address")
    }

    @Test
    fun aReceivedCouponLeadsToTheProductsItIsFor() {
        shop.start()
        shop.receiveCoupon("For the whole table")
        shop.openMe()
        shop.scrollTo("Coupons")
        shop.tap("Coupons")
        shop.tap("Use Now: For the whole table")
        shop.waitFor("Show as list")
        shop.tap("Filter")
        shop.waitForField("500")
    }

    @Test
    fun allProductsThatWereLookedAtCanBeOpenedAndForgotten() {
        shop.start()
        shop.openJug()
        shop.back()
        shop.waitUntilGone("Add to Cart")
        shop.openMe()
        shop.scrollTo("My Footprint: View All")
        shop.tap("My Footprint: View All")
        shop.waitFor("Clear (1)")
        shop.tap(shop.labels().first { it.startsWith("Copper Amber Jug,") })
        shop.waitFor("Add to Cart")
        shop.back()
        shop.waitUntilGone("Add to Cart")
        shop.tap("Clear (1)")
        shop.waitFor("No Footprints Here")
        shop.back()
        shop.waitUntilGone("No Footprints Here")
        shop.waitUntilGone("My Footprint: View All")
    }

    @Test
    fun theChosenThemeAndColorAreStillThereAfterTheAppWasKilled() {
        shop.start()
        shop.openSettings()
        val light = shop.brightness()
        shop.tap("Theme: Follow System")
        shop.tap("Dark Mode")
        shop.waitFor("Theme: Dark Mode")
        shop.waitUntilGone("Light Mode")
        shop.tap("Theme Color: Aurora Blue")
        shop.tap("Fresh Green")
        shop.waitFor("Theme Color: Fresh Green")
        assertTrue("the page is not dark", shop.brightness() < light / 2)
        shop.kill()
        shop.start()
        shop.openSettings()
        shop.waitFor("Theme: Dark Mode")
        shop.waitFor("Theme Color: Fresh Green")
        assertTrue("the page is light again", shop.brightness() < light / 2)
    }

    @Test
    fun theChosenLanguageIsStillThereAfterTheAppWasKilled() {
        shop.start()
        shop.openSettings()
        shop.tap("Language: Follow System")
        shop.tap("Türkçe")
        shop.waitFor("Dil: Türkçe")
        shop.kill()
        shop.start()
        shop.waitFor("Tüm Ürünler")
        shop.tap("Hesabım")
        shop.scrollTo("Ayarlar")
        shop.tap("Ayarlar")
        shop.tap("Dil: Türkçe")
        shop.tap("English")
        shop.waitFor("Language: English")
    }

    @Test
    fun theAppSpeaksTheLanguageOfThePhone() {
        assumeTrue("older Android versions cannot change the language of one app", Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        shop.start()
        shop.waitFor("All Products")
        shop.speakTurkish()
        shop.waitFor("Tüm Ürünler")
    }

    @Test
    fun theGuideComesOnTheFirstStartOnlyAndFromTheSettings() {
        shop.replaceSavedGuide(seen = false)
        shop.start()
        shop.waitFor("Red Cart, an Experiment")
        shop.turnPage("Red Cart, an Experiment")
        shop.waitFor("Every Pixel by Blood")
        shop.tap("Continue")
        shop.waitFor("A Whole Order, Step by Step")
        shop.tap("Continue")
        shop.waitFor("Two Apps to Compare")
        shop.tap("Get Started")
        shop.waitFor("All Products")
        shop.kill()
        shop.start()
        shop.waitFor("All Products")
        assertFalse(shop.turnsUp("Skip"))
        shop.openSettings()
        shop.scrollTo("App Guide")
        shop.tap("App Guide")
        shop.waitFor("Red Cart, an Experiment")
        shop.tap("Skip")
        shop.waitFor("Privacy & Agreement")
    }

    @Test
    fun thePageAboutTheAppLeadsToTheLongTexts() {
        shop.start()
        shop.openMe()
        shop.scrollTo("About App")
        shop.tap("About App")
        shop.waitFor("Source Code: Red Cart on GitHub")
        shop.scrollTo("User Agreement")
        shop.tap("User Agreement")
        shop.waitFor("1. What this app is")
        shop.back()
        shop.waitUntilGone("1. What this app is")
        shop.scrollTo("Privacy Policy")
        shop.tap("Privacy Policy")
        shop.waitFor("1. What stays on your phone")
    }

    @Test
    fun aNoteAboutTheAppIsStillThereAfterTheAppWasKilled() {
        shop.start()
        shop.writeFeedback()
        shop.tap("Submit")
        shop.waitUntilGone("Suggestion")
        shop.waitForAll("Problem · Unprocessed", "The red door is hard to find", "555 0177")
        shop.kill()
        shop.start()
        shop.openMe()
        shop.scrollTo("Feedback")
        shop.tap("Feedback")
        shop.waitForAll("Problem · Unprocessed", "The red door is hard to find", "555 0177")
    }

    @Test
    fun theTalkWithTheCustomerServiceIsStillThereAfterTheAppWasKilled() {
        shop.start()
        shop.openChat()
        shop.typeHere("Message", "Hello")
        shop.tap("Send")
        shop.waitFor("Robin Vale: Hello")
        shop.waitFor("Customer Service: Hello! What can I do for you?")
        shop.kill()
        shop.start()
        shop.openChat()
        shop.waitFor("Robin Vale: Hello")
        shop.waitFor("Customer Service: Hello! What can I do for you?")
    }

    /** From nothing to an order that is not paid. */
    private fun orderAJug() {
        shop.start()
        shop.openJug()
        shop.startOrder()
        shop.tap("Submit Order")
        shop.waitFor("Pay ¥200")
    }

    private companion object {
        const val DELETE = "Delete 12 Lantern Street, second floor"
    }
}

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
        shop.openSheet()
        shop.chooseSmallJug()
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
        shop.waitFor("Add to Cart")
        // Its photo may fill a low screen.
        shop.scrollTo("Copper Amber Jug")
    }

    @Test
    fun eachTabKeepsItsPlaceAfterAndroidStoppedTheAppInTheBackground() {
        val lines = List(10) { lineInCart(place = it) }
        shop.replaceSavedCart(savedCart(*Array(lines.size) { Triple(it, 0, 1) }))
        shop.start()
        shop.waitFor("All Products")
        val product = shop.middleOneAfterAScroll { it.endsWith(" Sold") }
        shop.waitUntilGone("All Products")
        shop.tap("Cart")
        shop.waitFor("Select All")
        val firstLine = shop.labels().first { it in lines }
        val line = shop.middleOneAfterAScroll { it in lines }
        shop.waitUntilGone(firstLine)
        shop.killInBackground()
        shop.start()
        shop.waitFor(line)
        shop.waitUntilGone(firstLine)
        shop.tap("Home")
        shop.waitFor(product)
        shop.waitUntilGone("All Products")
        shop.killInBackground()
        shop.start()
        shop.waitFor(product)
        shop.waitUntilGone("All Products")
        shop.tap("Cart")
        shop.waitFor(line)
        shop.waitUntilGone(firstLine)
    }

    @Test
    fun theTypesStayAtTheirGroupAfterAndroidStoppedTheAppInTheBackground() {
        assumeTrue("the labels are those of our own app", shop.app == TestedApp.RedCart)
        shop.start()
        shop.openCategories()
        shop.tap("Jewelry")
        shop.waitFor("Rings")
        shop.waitUntilGone("Teapots")
        shop.killInBackground()
        shop.start()
        shop.waitFor("Rings")
        shop.waitUntilSelected("Jewelry")
        shop.waitUntilGone("Teapots")
    }

    @Test
    fun theFoundProductsAndTheOpenFilterSurviveARotationAndAStop() {
        assumeTrue("the labels are those of our own app", shop.app == TestedApp.RedCart)
        shop.start()
        shop.openLamps()
        shop.tap("Filter")
        shop.write("Lowest price", "4000")
        shop.turnToLandscape()
        shop.waitFor("4000")
        shop.turnToPortrait()
        shop.waitFor("4000")
        shop.killInBackground()
        shop.start()
        shop.waitFor("4000")
        shop.waitUntilSelected("Lamps")
        shop.tap("Confirm")
        shop.waitUntilGone("Confirm")
        shop.waitFor(DEAR_LAMP)
        shop.waitUntilGone(LAMP)
    }

    @Test
    fun theSheetAndItsChoiceSurviveARotation() {
        shop.start()
        shop.openJug()
        shop.openSheet()
        shop.chooseSmallJug()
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
    fun aHalfWrittenAddressSurvivesARotationAndAStop() {
        assumeTrue("CoolMall asks to log in before it shows any of this", shop.app == TestedApp.RedCart)
        shop.start()
        shop.openAddresses()
        shop.writeAddress()
        shop.turnToLandscape()
        shop.turnToPortrait()
        shop.waitForField("Ada Fox")
        shop.killInBackground()
        shop.start()
        shop.waitForField("Ada Fox")
        shop.waitForField("555 0177")
        shop.waitFor("Region: Windmill Lane, Tarrow, Eastvale")
        shop.back()
        shop.waitUntilGone("Add Address")
        shop.waitFor("New Address")
    }

    @Test
    fun aHalfWrittenNoteSurvivesARotationAndAStop() {
        assumeTrue("CoolMall asks to log in before it shows any of this", shop.app == TestedApp.RedCart)
        shop.start()
        shop.writeFeedback()
        shop.turnToLandscape()
        shop.turnToPortrait()
        shop.waitForField("The red door is hard to find")
        shop.killInBackground()
        shop.start()
        shop.waitForField("The red door is hard to find")
        shop.waitForField("555 0177")
    }

    @Test
    fun whatIsTypedAndTheSearchHistorySurviveWhenAndroidStopsTheApp() {
        assumeTrue("asks for what only our app calls so", shop.app == TestedApp.RedCart)
        shop.start()
        shop.openSearch()
        shop.write("Search Products", "Copper")
        shop.turnToLandscape()
        shop.waitFor("Copper")
        shop.turnToPortrait()
        shop.waitFor("Copper")
        shop.killInBackground()
        shop.start()
        shop.waitFor("Recommended")
        shop.waitFor("Copper")
        shop.tap("Search")
        shop.waitUntilGone("Recommended")
        shop.kill()
        shop.start()
        shop.openSearch()
        // The field is empty again, so the text can only come from the history.
        shop.waitFor("Search History")
        shop.waitFor("Copper")
    }

    @Test
    fun theResultsOfASearchLeadBackToItAfterAndroidStoppedTheApp() {
        assumeTrue("asks for what only our app calls so", shop.app == TestedApp.RedCart)
        shop.start()
        shop.openSearch()
        shop.submit("Search Products", "Copper")
        shop.waitFor(LAMP)
        shop.killInBackground()
        shop.start()
        shop.waitFor(LAMP)
        shop.back()
        shop.waitUntilGone(LAMP)
        shop.waitFor("Recommended")
        shop.waitForField("Copper")
        shop.back()
        shop.waitFor("All Products")
    }

    @Test
    fun theCartKeepsItsModeAndSelectionThroughAThemeChange() {
        shop.start()
        shop.openJug()
        shop.openSheet()
        shop.chooseSmallJug()
        shop.tap("Add to Cart")
        shop.waitUntilGone("Select Specification")
        shop.tap("Cart")
        shop.tap("Edit")
        shop.tap(shop.app.jugSelector)
        shop.waitFor("Delete(1)")
        shop.useDarkMode()
        shop.waitFor("Delete(1)")
    }

    /** Scrolls down, and returns the label in the middle of those that [fit]. */
    private fun ShopRobot.middleOneAfterAScroll(fit: (String) -> Boolean): String {
        scrollDown()
        waitForPhotos()
        val fitting = labels().filter(fit)
        return fitting[fitting.size / 2]
    }

    /** What the cart calls the first version of the product at [place] in the feed. */
    private fun lineInCart(place: Int): String {
        val product = checkNotNull(RecordedAnswers.product(place + 1))
        return "${product.getString("title")}, ${product.getJSONArray("specs").getJSONObject(0).getString("name")}"
    }
}

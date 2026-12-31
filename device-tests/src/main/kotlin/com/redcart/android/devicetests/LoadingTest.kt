package com.redcart.android.devicetests

import com.redcart.android.devicetests.StubServer.Behavior
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class LoadingTest {
    @get:Rule
    val shop = ShopRobot()

    @Before
    fun needsAServerThatCanMisbehave() = assumeTrue("CoolMall asks a server that we cannot change", shop.app == TestedApp.RedCart)

    @Test
    fun theFeedComesWithARetryAfterItFailed() {
        shop.server.behave(Behavior.FAILS)
        shop.start()
        shop.waitFor("Network Error")
        shop.waitFor("Please check your connection")
        shop.server.behave(Behavior.ANSWERS)
        shop.tap("Retry")
        shop.waitFor("All Products")
    }

    @Test
    fun aServerThatSaysNothingIsGivenUpInTheEnd() {
        shop.server.behave(Behavior.KEEPS_SILENT)
        shop.start()
        shop.waitFor("Loading...")
        shop.waitFor("Network Error", timeout = 20_000)
    }

    @Test
    fun aLaterPageComesWithARetryAfterItFailed() {
        val laterProducts = RecordedAnswers.productsOnPage(2)
        fun hasArrived() = shop.labels().any { label -> laterProducts.any { label.startsWith("$it, ") } }
        shop.server.behave(Behavior.FAILS, "\"page\":2")
        shop.start()
        shop.waitFor("All Products")
        repeat(10) { if (!shop.shows(RETRY)) shop.scrollDown() }
        shop.waitFor(RETRY)
        assertFalse("a product of the failed page is there", hasArrived())
        shop.server.behave(Behavior.ANSWERS)
        shop.tap(RETRY)
        shop.waitUntilGone(RETRY)
        // The page may still be on its way when the first scroll ends.
        repeat(10) { if (!hasArrived()) shop.scrollDown() }
        assertTrue("none of $laterProducts is there", hasArrived())
    }

    @Test
    fun theReviewsShowThatMoreAreOnTheirWay() {
        shop.start()
        shop.openJug()
        shop.server.behave(Behavior.STALLS, "\"page\":2")
        shop.openReviews()
        // Before the first reviews come, the page also says that it is loading.
        shop.waitFor(FIRST_REVIEW)
        repeat(10) {
            when {
                shop.shows("Loading...") -> return@repeat
                // On a slow device the app gives up before the end of the page is reached.
                shop.shows(RETRY) -> shop.tap(RETRY)
                else -> shop.scrollDown()
            }
        }
        shop.waitFor("Loading...")
        shop.server.behave(Behavior.ANSWERS)
        shop.waitUntilGone("Loading...")
        repeat(10) { if (!shop.shows(LAST_REVIEW)) shop.scrollDown() }
        shop.waitFor(LAST_REVIEW)
    }

    @Test
    fun aMessageThatDidNotArriveCanBeSentAgain() {
        shop.start()
        shop.openJug()
        shop.tap("Customer Service")
        shop.server.behave(Behavior.FAILS, "/cs/ask")
        shop.typeHere("Message", "Hello")
        shop.tap("Send")
        shop.waitFor("Not sent. Try Again: Hello")
        shop.server.behave(Behavior.ANSWERS)
        shop.tap("Not sent. Try Again: Hello")
        shop.waitFor("Customer Service: Hello! What can I do for you?")
        shop.waitUntilGone("Not sent. Try Again: Hello")
    }

    @Test
    fun theCartSurvivesAStartWithoutAServer() {
        shop.replaceSavedCart(savedCart(Triple(2, 1, 2)))
        shop.server.behave(Behavior.FAILS)
        shop.start()
        shop.waitFor("Network Error")
        shop.kill()
        shop.server.behave(Behavior.ANSWERS)
        shop.start()
        shop.openJug()
        // The cart needs no server to show what is in it.
        shop.server.behave(Behavior.FAILS)
        shop.tap("Cart")
        shop.waitFor(shop.app.jugInCart)
        shop.tap("Select All")
        shop.waitFor("Total: ¥400.00")
    }

    @Test
    fun aRotationWhileLoadingLosesNothing() {
        shop.server.behave(Behavior.STALLS)
        shop.start()
        shop.waitFor("Loading...")
        shop.turnToLandscape()
        shop.waitFor("Loading...")
        shop.server.behave(Behavior.ANSWERS)
        shop.waitFor("All Products")
        shop.scrollTo(shop.app.jug)
        // Only the product, because the feed below it may say that it is loading as well.
        shop.server.behave(Behavior.STALLS, "goodsDetail")
        shop.tap(shop.app.jug)
        shop.waitFor("Loading...")
        shop.turnToPortrait()
        shop.waitFor("Loading...")
        shop.server.behave(Behavior.ANSWERS)
        shop.waitFor("Add to Cart")
    }

    private companion object {
        const val FIRST_REVIEW = "Mila, 5 of 5 stars, Exactly as in the photos. It feels solid, and it was well packed., 2026-12-18 19:42"
        const val LAST_REVIEW = "Sam, 5 of 5 stars, Simple and good., 2026-10-28 09:02"
        const val RETRY = "Load Failed, Click to Retry"
    }
}

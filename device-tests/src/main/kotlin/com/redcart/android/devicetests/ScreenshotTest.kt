package com.redcart.android.devicetests

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Compares each screen with a picture of how it should look, from `src/main/assets/screenshots`.
 *
 * A failed test leaves the new picture in `device-tests/build/outputs/connected_android_test_additional_output`.
 * If the change was meant, put that picture in place of the old one.
 */
class ScreenshotTest {
    @get:Rule
    val shop = ShopRobot()

    /** Other screens and fonts give other pictures. */
    @Before
    fun needsTheDeviceOfThePictures() = assumeTrue("pictures are of $DEVICE, this is ${shop.deviceShape()}", shop.deviceShape() == DEVICE)

    @Test fun light() = compareScreens("light") {}

    @Test fun dark() = compareScreens("dark") { shop.useDarkMode() }

    @Test fun largeText() = compareScreens("large-text") { shop.useLargestText() }

    @Test fun landscape() = compareScreens("landscape", turned = true) {}

    /** A few screens are enough to see whether the longer words fit. A unit test finds the ones without a translation. */
    @Test
    fun turkish() {
        shop.replaceSavedCart(savedCart(Triple(1, 0, 1), Triple(2, 1, 2)))
        shop.start()
        shop.waitFor("All Products")
        shop.speakTurkish()
        shop.waitFor("Tüm Ürünler")
        val changed = mutableListOf<String>()
        fun compare(screen: String) { difference("turkish-$screen")?.let { changed += it } }
        shop.waitForPhotos()
        compare("feed")
        shop.tap("Sepet")
        shop.waitFor("Tümünü Seç")
        shop.waitForPhotos()
        compare("cart")
        shop.tap("Hesabım")
        shop.waitFor("Siparişlerim: Tümünü Gör")
        compare("me")
        shop.scrollTo("Ayarlar")
        shop.tap("Ayarlar")
        shop.waitFor("Dil: Sistemle Aynı")
        compare("settings")
        assertEquals("", changed.joinToString("\n"))
    }

    private fun compareScreens(look: String, turned: Boolean = false, prepare: () -> Unit) {
        shop.replaceSavedCart(savedCart(Triple(1, 0, 1), Triple(2, 1, 2), Triple(2, 2, 1), Triple(3, 0, 1)))
        shop.replaceSavedSearches(savedSearches("Copper Amber Jug", "Desk Lamp", "Mug", "A keyword so long that it would not fit into a single line of the screen"))
        prepare()
        shop.start()
        shop.waitFor("All Products")
        val changed = mutableListOf<String>()
        fun compare(screen: String) {
            // Turned only for the picture, since fewer buttons are in reach on a low screen.
            if (turned) shop.turnToLandscape()
            difference("$look-$screen")?.let { changed += it }
            if (turned) shop.turnToPortrait()
        }
        compare("feed")
        shop.openSearch()
        shop.waitFor("Search History")
        compare("search")
        shop.back()
        shop.waitFor("All Products")
        shop.tap("Cart")
        shop.waitFor("Select All")
        shop.waitForPhotos()
        compare("cart-tab")
        shop.openCategories()
        shop.waitForPhotos()
        compare("category")
        shop.openLamps()
        shop.waitForPhotos()
        compare("results")
        shop.tap("Filter")
        shop.waitFor("Lowest price")
        shop.waitForPhotos()
        compare("filter")
        shop.back()
        shop.waitUntilGone("Lowest price")
        shop.back()
        shop.waitUntilGone(LAMP)
        shop.tap("Home")
        shop.openJug()
        compare("product")
        shop.tap(shop.app.coupons)
        shop.tap("Usage Instructions: Welcome to the shop")
        compare("coupons")
        shop.back()
        shop.waitUntilGone("Receive Coupons")
        shop.tap("Select Spec")
        shop.tap("Small, ¥200.00")
        shop.waitFor("¥200.00, Selected: Small, Stock: 27")
        compare("sheet")
        shop.back()
        shop.waitUntilGone("Select Specification")
        shop.tap("Cart")
        shop.tap("Select All")
        compare("cart")
        shop.tap("Checkout(3)")
        shop.waitFor("Confirm Order")
        compare("order")
        shop.tap("Submit Order")
        shop.waitFor("Checkout")
        compare("checkout")
        // The details of the order show the time, which no picture can foresee.
        shop.tap("Pay ¥2240")
        shop.tap("Refund")
        shop.tap("Application Reason: Please Select")
        shop.tap("Wrong product")
        shop.waitUntilGone("Select Refund Reason")
        shop.waitForPhotos()
        compare("refund")
        // From here on the order stays in the same state, whatever the time.
        shop.tap("Submit")
        shop.waitFor("Refunding")
        shop.back()
        shop.waitFor("Cart is Empty")
        shop.back()
        shop.openReviews()
        compare("reviews")
        shop.back()
        shop.waitUntilGone("Product Reviews")
        shop.back()
        shop.waitFor("All Products")
        shop.openMe()
        shop.waitForPhotos()
        compare("me")
        shop.tap("Robin Vale, phone 555 0142")
        shop.waitFor("Account: 1024")
        compare("profile")
        shop.back()
        shop.waitUntilGone("Account: 1024")
        shop.openAddresses()
        compare("addresses")
        shop.writeAddress()
        compare("address")
        shop.tap("Region: Windmill Lane, Tarrow, Eastvale")
        shop.waitFor("Please select region")
        compare("areas")
        shop.back()
        shop.waitUntilGone("Please select region")
        shop.waitFor("Add Address")
        shop.back()
        shop.waitUntilGone("Add Address")
        shop.tap("Delete 12 Lantern Street, second floor")
        shop.waitFor("Cancel")
        compare("question")
        shop.back()
        shop.waitUntilGone("Cancel")
        shop.waitFor("New Address")
        shop.back()
        shop.waitUntilGone("New Address")
        shop.tap("Home")
        shop.receiveCoupon("For the whole table")
        shop.openMe()
        shop.scrollTo("Coupons")
        shop.tap("Coupons")
        shop.waitFor("Use Now: For the whole table")
        compare("my-coupons")
        shop.back()
        shop.waitUntilGone("Use Now: For the whole table")
        shop.scrollBackTo("My Footprint: View All")
        shop.tap("My Footprint: View All")
        shop.waitFor("Clear (1)")
        shop.waitForPhotos()
        compare("footprints")
        shop.back()
        shop.waitUntilGone("Clear (1)")
        shop.openChat()
        compare("chat")
        shop.back()
        shop.waitUntilGone("Send")
        shop.openSettings()
        compare("settings")
        shop.tap("Theme Color: Aurora Blue")
        shop.waitFor("Sunset Orange")
        compare("colors")
        shop.back()
        shop.waitUntilGone("Sunset Orange")
        shop.scrollTo("App Guide")
        shop.tap("App Guide")
        shop.waitFor("Red Cart, an Experiment")
        compare("guide")
        shop.back()
        shop.waitUntilGone("Red Cart, an Experiment")
        shop.scrollTo("About App")
        shop.tap("About App")
        shop.waitFor("Source Code: Red Cart on GitHub")
        compare("about")
        shop.scrollTo("Privacy Policy")
        shop.tap("Privacy Policy")
        shop.waitFor("1. What stays on your phone")
        compare("legal")
        shop.back()
        shop.waitUntilGone("1. What stays on your phone")
        shop.back()
        shop.waitUntilGone("Source Code: Red Cart on GitHub")
        shop.back()
        shop.waitUntilGone("Privacy & Agreement")
        shop.writeFeedback()
        compare("feedback")
        assertEquals("", changed.joinToString("\n"))
    }

    /** What is wrong with the screen, or nothing when it looks like its picture. */
    private fun difference(name: String): String? {
        // Saving a picture changes its shades a little, so both sides of the comparison were saved once.
        val file = ByteArrayOutputStream().also { shop.picture(SCALE).compress(Bitmap.CompressFormat.JPEG, 95, it) }.toByteArray()
        val seen = BitmapFactory.decodeByteArray(file, 0, file.size)
        val expected = runCatching { assets.open("screenshots/$name.jpg").use(BitmapFactory::decodeStream) }.getOrNull()
        val share = expected?.let { changedShare(it, seen) }
        if (share != null && share <= TOLERATED_SHARE) return null
        val folder = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
        File(folder, "$name.jpg").writeBytes(file)
        return if (share == null) "$name has no picture yet" else "$name: %.2f%% of it changed".format(share * 100)
    }

    private fun changedShare(expected: Bitmap, seen: Bitmap): Double {
        if (expected.width != seen.width || expected.height != seen.height) return 1.0
        val one = expected.pixels()
        val other = seen.pixels()
        return one.indices.count { !alike(one[it], other[it]) }.toDouble() / one.size
    }

    private fun alike(one: Int, other: Int) =
        abs(Color.red(one) - Color.red(other)) < TOLERATED_SHADE &&
            abs(Color.green(one) - Color.green(other)) < TOLERATED_SHADE &&
            abs(Color.blue(one) - Color.blue(other)) < TOLERATED_SHADE

    private fun Bitmap.pixels() = IntArray(width * height).also { getPixels(it, 0, width, 0, 0, width, height) }

    private companion object {
        const val DEVICE = "1080x2400, 420 dpi, API 37"
        const val SCALE = 3

        const val TOLERATED_SHADE = 16
        const val TOLERATED_SHARE = 0.0005
        val assets = InstrumentationRegistry.getInstrumentation().context.assets
    }
}

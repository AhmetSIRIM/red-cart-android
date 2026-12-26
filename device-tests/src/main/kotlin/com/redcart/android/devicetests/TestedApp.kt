package com.redcart.android.devicetests

import androidx.test.platform.app.InstrumentationRegistry

/**
 * One of the two apps we compare, and where it differs for someone who uses it by its labels.
 *
 * Both sell the same products. `-Papp=CoolMall` picks the app we rebuild, and without it the tests use ours.
 */
enum class TestedApp(
    val id: String,
    /** The third product of the feed. */
    val jug: String,
    val smallJug: String,
    /** Shown in the sheet while the small jug is chosen. */
    val smallJugChosen: String,
    /** The jug's line in the cart. */
    val jugInCart: String,
    /** What to tap to select that line. */
    val jugSelector: String,
    /** Raises the quantity, where a label says so. */
    val oneMore: String?,
    /** On a product, leads to its coupons. */
    val coupons: String,
    /** On a product, leads to all of its reviews. */
    val allReviews: String,
) {
    RedCart(
        id = "com.redcart.android",
        jug = "Copper Amber Jug, Made to last for years, with parts you can replace at home without any tools, ¥250.00, 25 Sold",
        smallJug = "Small, ¥200.00",
        smallJugChosen = "¥200.00, Selected: Small, Stock: 27",
        jugInCart = "Copper Amber Jug, Small",
        jugSelector = "Copper Amber Jug, Small",
        oneMore = "One more",
        coupons = "Receive Coupons: 20 off when you spend 200, 60 off when you spend 500, 300 off when you spend 2000",
        allReviews = "Reviews, View All",
    ),
    CoolMall(
        id = "com.joker.coolmall",
        jug = "Copper Amber Jug",
        smallJug = "Small",
        smallJugChosen = "Selected：Small",
        jugInCart = "Copper Amber Jug",
        jugSelector = "Unselected",
        oneMore = null,
        // CoolMall mixes up the two numbers.
        coupons = "200 off when you spend 20",
        allReviews = "View All",
    );

    companion object {
        val current: TestedApp = InstrumentationRegistry.getArguments().getString("app")?.let(::valueOf) ?: RedCart
    }
}

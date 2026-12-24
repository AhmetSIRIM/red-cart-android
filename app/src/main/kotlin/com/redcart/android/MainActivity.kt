package com.redcart.android

import android.app.Activity
import android.os.Bundle
import org.bloodlang.ui.BloodView

/** Hosts the shop, which is drawn entirely by the Blood library. */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val shop = BloodView(this).apply {
            // A stable id lets Android hand the saved state back to this view.
            id = R.id.shop_view
            setDarkStatusBarIcons(true)
        }
        setContentView(shop)
    }

    private companion object {
        init {
            System.loadLibrary("shop")
        }
    }
}

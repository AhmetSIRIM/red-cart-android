package com.redcart.android

import android.app.Activity
import android.os.Bundle
import kotlin.concurrent.thread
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
        // The view takes events only once it is attached, which is when posted work runs.
        shop.post { thread(name = "photo-files") { sendPhotos(shop) } }
    }

    /** Hands every photo file to the shop, numbered by its name, and stops when the view is gone. */
    private fun sendPhotos(shop: BloodView) {
        for (name in assets.list(PHOTOS).orEmpty()) {
            val file = assets.open("$PHOTOS/$name").use { it.readBytes() }
            if (!shop.postEvent(name.removeSuffix(".jpg").toInt(), file)) return
        }
    }

    private companion object {
        const val PHOTOS = "photos"

        init {
            System.loadLibrary("shop")
        }
    }
}

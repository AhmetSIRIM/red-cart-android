package com.redcart.android

import android.app.Activity
import android.content.res.Configuration
import android.os.Bundle
import android.view.Menu
import android.view.View
import androidx.core.view.WindowCompat
import kotlin.concurrent.thread
import org.bloodlang.ui.BloodView

/** Hosts the shop, which is drawn entirely by the Blood library. */
class MainActivity : Activity() {
    private lateinit var connection: ServerConnection
    private lateinit var shop: BloodView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Blood says how much the bars and the keyboard cover. Older Android versions would also shrink the
        // window, and the shop would make room for them twice.
        WindowCompat.enableEdgeToEdge(window)
        // A change of the theme or the language recreates the activity, so this is never out of date.
        val darkMode = resources.configuration.isInDarkMode()
        connection = savedInstanceState?.let { ServerConnection.stillOpen(it.getInt(CONNECTION)) } ?: ServerConnection(BuildConfig.SERVER_ADDRESS)
        shop = BloodView(this, BloodView.Blending.SRGB).apply {
            // A stable id lets Android hand the saved state back to this view.
            id = R.id.shop_view
        }
        fitBars(darkMode)
        // The view takes events only once it is attached. Nothing is drawn yet at that moment, so the
        // first frame already has the right colors and the cart.
        shop.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(view: View) {
                ActivityRequests.attach(this@MainActivity)
                shop.postEvent(DARK_MODE_EVENT, byteArrayOf(if (darkMode) 1 else 0))
                shop.postEvent(LANGUAGE_EVENT, resources.configuration.locales[0].language.toByteArray())
                shop.postEvent(CART_FILE_EVENT, filesDir.resolve("cart").path.toByteArray())
                shop.postEvent(WALLET_FILE_EVENT, filesDir.resolve("coupons").path.toByteArray())
                shop.postEvent(HISTORY_FILE_EVENT, filesDir.resolve("searches").path.toByteArray())
                shop.postEvent(ORDERS_FILE_EVENT, filesDir.resolve("orders").path.toByteArray())
                shop.postEvent(FOOTPRINTS_FILE_EVENT, filesDir.resolve("footprints").path.toByteArray())
                shop.postEvent(ADDRESSES_FILE_EVENT, filesDir.resolve("addresses").path.toByteArray())
                shop.postEvent(APPEARANCE_FILE_EVENT, filesDir.resolve("appearance").path.toByteArray())
                shop.postEvent(FEEDBACK_FILE_EVENT, filesDir.resolve("feedback").path.toByteArray())
                shop.postEvent(CHAT_FILE_EVENT, filesDir.resolve("chat").path.toByteArray())
                shop.postEvent(GUIDE_FILE_EVENT, filesDir.resolve("guide").path.toByteArray())
                shop.postEvent(VERSION_EVENT, BuildConfig.VERSION_NAME.toByteArray())
                connection.attach(shop)
                shop.postEvent(CONNECTION_EVENT, connection.number.toString().toByteArray())
                thread(name = "photo-files") { sendPhotos(shop) }
            }

            override fun onViewDetachedFromWindow(view: View) {
                ActivityRequests.detach(this@MainActivity)
                connection.detach(shop)
            }
        })
        setContentView(shop)
    }

    /** Gives the bars icons that can be read on a shop that is [dark]. */
    fun fitBars(dark: Boolean) {
        shop.setDarkStatusBarIcons(!dark)
        // Blood sets the color of the icons in the status bar only.
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = !dark
    }

    /**
     * Says that there is no menu of Android's own. Else the Menu key of a keyboard opens an empty one on Android 10,
     * which nobody sees and which takes all other keys.
     */
    override fun onCreateOptionsMenu(menu: Menu) = false

    override fun onPause() {
        super.onPause()
        shop.postEvent(LEAVE_EVENT, byteArrayOf())
    }

    /** Lets the next activity go on with the requests of this one, for example after a rotation. */
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(CONNECTION, connection.number)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!isChangingConfigurations) connection.close()
    }

    /** Hands every photo file to the shop, numbered by its name, and stops when the view is gone. */
    private fun sendPhotos(shop: BloodView) {
        for (name in assets.list(PHOTOS).orEmpty()) {
            val file = assets.open("$PHOTOS/$name").use { it.readBytes() }
            if (!shop.postEvent(name.removeSuffix(".jpg").toInt(), file)) return
        }
    }

    private fun Configuration.isInDarkMode() =
        uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES

    private companion object {
        /** These must match the constants of the same names in `entry.blood`. */
        const val DARK_MODE_EVENT = -1
        const val CART_FILE_EVENT = -2
        const val WALLET_FILE_EVENT = -3
        const val CONNECTION_EVENT = -4
        const val HISTORY_FILE_EVENT = -6
        const val ORDERS_FILE_EVENT = -7
        const val FOOTPRINTS_FILE_EVENT = -8
        const val ADDRESSES_FILE_EVENT = -9
        const val APPEARANCE_FILE_EVENT = -10
        const val VERSION_EVENT = -11
        const val FEEDBACK_FILE_EVENT = -12
        const val CHAT_FILE_EVENT = -13
        const val LANGUAGE_EVENT = -14
        const val GUIDE_FILE_EVENT = -15
        const val LEAVE_EVENT = -16
        const val CONNECTION = "connection"
        const val PHOTOS = "dummy-data/product-photos"

        init {
            System.loadLibrary("shop")
        }
    }
}

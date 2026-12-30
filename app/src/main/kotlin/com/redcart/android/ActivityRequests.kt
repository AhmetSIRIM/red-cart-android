package com.redcart.android

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.lang.ref.WeakReference

/** What the shop asks of the activity around it. The library knows this object by its name. */
object ActivityRequests {
    /** The activity whose shop is on the screen. */
    private var shown = WeakReference<MainActivity>(null)

    fun attach(activity: MainActivity) {
        shown = WeakReference(activity)
    }

    /** Android may attach the shop of a new activity before it detaches that of the old [activity]. */
    fun detach(activity: MainActivity) {
        if (shown.get() === activity) shown.clear()
    }

    /** Makes the bars of Android fit a shop that is [dark], whatever the rest of the phone looks like. */
    @JvmStatic
    fun fitBars(dark: Boolean) {
        // The shop asks from its own thread. Older Android versions end an app that changes its window there. Another
        // activity may be on the screen by the time the main thread gets to it.
        shown.get()?.runOnUiThread { shown.get()?.fitBars(dark) }
    }

    /** Shows the page with this [address] in a browser, or says [refusal] when there is none. */
    @JvmStatic
    fun openLink(address: ByteArray, refusal: ByteArray) {
        val activity = shown.get() ?: return
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(address.decodeToString())))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(activity, refusal.decodeToString(), Toast.LENGTH_LONG).show()
        }
    }
}

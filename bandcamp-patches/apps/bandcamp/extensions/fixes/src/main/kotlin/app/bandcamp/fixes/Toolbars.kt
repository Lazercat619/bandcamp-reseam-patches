@file:JvmName("Toolbars")

package app.bandcamp.fixes

import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.Toolbar
import app.reseam.runtime.Export

/**
 * Sets up the toolbar when the id the app looks up belongs to another kind of view, which happens while the
 * outgoing screen is still attached. False leaves the app to do it.
 */
@Export
fun setUpToolbar(activity: s8.c, id: Int, showUp: Boolean): Boolean {
    var foreignViewFirst = false
    return try {
        val first = activity.findViewById<View>(id)
        if (first == null || first is Toolbar) {
            false
        } else {
            foreignViewFirst = true
            val toolbar = lastToolbar(activity.window.decorView, id)
            if (toolbar != null) {
                activity.f1(toolbar)
                activity.W0()?.u(showUp)
            }
            true
        }
    } catch (failure: Throwable) {
        logFailure("Setting up the toolbar", failure)
        foreignViewFirst
    }
}

/** Makes a loaded fan profile's own toolbar the action bar again, in place of the hidden loading one. */
@Export
fun useProfileToolbar(profile: y6.l) {
    try {
        val views = profile.D0 ?: return
        if (views.t.b.visibility == View.GONE) profile.H3()?.f1(views.B)
    } catch (failure: Throwable) {
        logFailure("Restoring the profile toolbar", failure)
    }
}

/** The last toolbar with this id in tree order, as the incoming screen is added last. */
private fun lastToolbar(view: View, id: Int): Toolbar? {
    if (view is ViewGroup) {
        for (index in view.childCount - 1 downTo 0) {
            lastToolbar(view.getChildAt(index), id)?.let { return it }
        }
    }
    return if (view is Toolbar && view.id == id) view else null
}

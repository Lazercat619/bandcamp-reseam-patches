@file:JvmName("BlankPages")

package app.bandcamp.fixes

import android.app.Activity
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import app.reseam.runtime.Export

private const val MAX_ATTEMPTS = 3

/** Checks every time the main screen is about to draw, which is after its layout, that no layout request got stuck. */
@Export
fun watch(activity: Activity) {
    try {
        val pages = activity.findViewById<ViewGroup>(viewId(activity, "root_container")) ?: return
        val nowPlaying = activity.findViewById<View>(viewId(activity, "now_playing_view"))
        pages.viewTreeObserver.addOnPreDrawListener(StuckLayoutCheck(pages, nowPlaying))
    } catch (failure: Throwable) {
        logFailure("Watching for blank pages", failure)
    }
}

internal fun viewId(activity: Activity, name: String) =
    activity.resources.getIdentifier(name, "id", activity.packageName)

/**
 * Asking for a layout marks the view and every parent up to the window, and a layout clears the marks. A marked view
 * below an unmarked parent is left over from a lost request. It swallows every later one from inside it, so whatever
 * opens there after that has no size.
 */
private class StuckLayoutCheck(private val pages: ViewGroup, private val nowPlaying: View?) :
    ViewTreeObserver.OnPreDrawListener {
    private var attempts = 0

    override fun onPreDraw(): Boolean {
        try {
            val stuck = findStuck()
            if (stuck == null) {
                attempts = 0
            } else if (attempts < MAX_ATTEMPTS) {
                attempts++
                repair(stuck)
            }
        } catch (failure: Throwable) {
            logFailure("Checking for a stuck layout", failure)
        }
        return true
    }

    private fun findStuck(): View? {
        if (nowPlaying != null && isStuck(nowPlaying)) return nowPlaying
        for (index in 0 until pages.childCount) {
            val page = pages.getChildAt(index)
            if (isStuck(page)) return page
        }
        var view: View? = pages
        while (view != null) {
            if (isStuck(view)) return view
            view = view.parent as? View
        }
        return null
    }

    // A hidden view is skipped by layouts, so it can keep its mark.
    private fun isStuck(view: View): Boolean {
        val parent = view.parent as? View ?: return false
        return view.isLayoutRequested && !parent.isLayoutRequested && view.isShown
    }

    private fun repair(stuck: View) {
        Log.w("BandcampFixes", "Repairing a stuck layout at ${stuck.javaClass.simpleName}")
        var view: View? = stuck
        while (view != null) {
            view.forceLayout()
            view = view.parent as? View
        }
        stuck.rootView.requestLayout()
    }
}

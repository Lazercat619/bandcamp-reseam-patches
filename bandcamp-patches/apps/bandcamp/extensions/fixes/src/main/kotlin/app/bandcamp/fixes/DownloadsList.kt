@file:JvmName("DownloadsList")

package app.bandcamp.fixes

import android.view.View
import android.view.ViewGroup
import app.reseam.runtime.Export

private const val SECOND_CHECK_DELAY_MS = 500L

/** Checks on the next frame, and again once the screen has settled, that the list has drawn its rows. */
@Export
fun redrawIfBlank(list: ViewGroup) {
    try {
        list.postOnAnimation { repairIfBlank(list) }
        list.postDelayed({ repairIfBlank(list) }, SECOND_CHECK_DELAY_MS)
    } catch (failure: Throwable) {
        logFailure("Scheduling the downloads list check", failure)
    }
}

/** The list always has a child after a layout, the empty message included, so none means the layout was lost. */
private fun repairIfBlank(list: ViewGroup) {
    try {
        if (!list.isAttachedToWindow || list.childCount > 0) return
        if (list.isInLayout) {
            list.postOnAnimation { repairIfBlank(list) }
            return
        }
        // A view left marked for layout below unmarked parents swallows later requests, so mark the whole chain.
        var view: View? = list
        while (view != null) {
            view.forceLayout()
            view = view.parent as? View
        }
        list.rootView.requestLayout()
    } catch (failure: Throwable) {
        logFailure("Redrawing the downloads list", failure)
    }
}

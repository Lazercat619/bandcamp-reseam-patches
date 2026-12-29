@file:JvmName("ListBackground")

package app.bandcamp.fixes

import android.os.Build
import android.view.ViewGroup
import app.reseam.runtime.Export

/**
 * The list paints its own dark texture. While it has no rows, force dark takes that for foreground and turns it
 * white. The setting covers the rows too, so it is only off while there are none.
 */
@Export
fun keepTextureDark(list: ViewGroup) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
    try {
        val allowed = list.childCount > 0
        // Setting it invalidates the view, and this runs on every draw.
        if (list.isForceDarkAllowed != allowed) list.isForceDarkAllowed = allowed
    } catch (failure: Throwable) {
        logFailure("Keeping the list background dark", failure)
    }
}

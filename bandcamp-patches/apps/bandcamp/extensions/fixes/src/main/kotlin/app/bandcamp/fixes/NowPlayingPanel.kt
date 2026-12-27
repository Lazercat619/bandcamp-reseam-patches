@file:JvmName("NowPlayingPanel")

package app.bandcamp.fixes

import android.app.Activity
import android.view.View
import app.reseam.runtime.Export
import com.bandcamp.android.nowplaying.NowPlayingView

/** The app opens and closes only the now playing panel it was given last, so hand it this screen's own. */
@Export
fun register(activity: Activity) {
    try {
        // A view inside the panel has the same id, so the first match is checked.
        val panel = activity.findViewById<View>(viewId(activity, "now_playing_view")) as? NowPlayingView ?: return
        ab.c.x().f(panel)
    } catch (failure: Throwable) {
        logFailure("Registering the now playing panel", failure)
    }
}

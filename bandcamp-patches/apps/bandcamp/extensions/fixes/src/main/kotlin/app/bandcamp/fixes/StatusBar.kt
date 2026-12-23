@file:JvmName("StatusBar")

package app.bandcamp.fixes

import android.app.Activity
import android.content.res.Configuration
import android.os.Build
import android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
import app.reseam.runtime.Export

/** Turns the status bar icons dark over a light page. Before Android 15 the app's own bar colour still works. */
@Export
fun darkenStatusIcons(activity: Activity?) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM || activity == null) return
    try {
        val night = activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        if (night == Configuration.UI_MODE_NIGHT_YES) return
        activity.window.insetsController?.setSystemBarsAppearance(
            APPEARANCE_LIGHT_STATUS_BARS,
            APPEARANCE_LIGHT_STATUS_BARS,
        )
    } catch (failure: Throwable) {
        logFailure("Darkening the status bar icons", failure)
    }
}

/** Brings back the white status bar icons the rest of the app uses. */
@Export
fun restoreStatusIcons(activity: Activity?) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM || activity == null) return
    try {
        activity.window.insetsController?.setSystemBarsAppearance(0, APPEARANCE_LIGHT_STATUS_BARS)
    } catch (failure: Throwable) {
        logFailure("Restoring the status bar icons", failure)
    }
}

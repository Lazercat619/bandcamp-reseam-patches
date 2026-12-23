@file:JvmName("SettingsRow")
// The app's settings screen is built from the framework preferences, which are deprecated.
@file:Suppress("DEPRECATION")

package app.bandcamp.fixes

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.preference.Preference
import app.bandcamp.settings.BandcampSettings
import app.reseam.runtime.Export
import app.reseam.runtime.Reseam

// The key the patch gives the row it adds to the app's settings.
private const val SETTINGS_ROW = "bandcampFixes"

/** Opens the settings page if [preference] is our row, and says whether it was. */
@Export
fun openSettingsRow(preference: Preference?): Boolean {
    if (preference?.key != SETTINGS_ROW) return false
    try {
        showSettingsPage(activityOf(preference.context) ?: error("The settings row has no activity"))
    } catch (failure: Throwable) {
        logFailure("Opening the settings page", failure)
        // Reseam's page has the same settings.
        Reseam.bundle(BandcampSettings.darkMode.bundle).openSettings()
    }
    return true
}

private fun activityOf(context: Context?): Activity? =
    generateSequence(context) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()

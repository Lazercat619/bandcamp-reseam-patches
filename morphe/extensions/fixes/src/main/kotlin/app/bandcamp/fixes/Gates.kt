@file:JvmName("Gates")

package app.bandcamp.fixes

import app.bandcamp.settings.BandcampSettings

// Checks patches make in the app. The settings never throw.

fun hideHiddenItems(): Boolean = BandcampSettings.hideHiddenItems.value

/** As it was when the app started. */
fun darkMode(): Boolean = BandcampSettings.darkModeAtStart

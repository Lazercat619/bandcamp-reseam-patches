@file:JvmName("DarkColors")

package app.bandcamp.fixes

import app.bandcamp.settings.BandcampSettings

/** The id of the underline colour the patch adds, which bytecode can't know while patching. */
fun tabUnderline(fallback: Int): Int =
    try {
        val app = BandcampSettings.application
        app?.resources?.getIdentifier("bandcampfixes_tab_black", "color", app.packageName)
            ?.takeIf { it != 0 } ?: fallback
    } catch (failure: Throwable) {
        logFailure("Looking up the tab colour", failure)
        fallback
    }

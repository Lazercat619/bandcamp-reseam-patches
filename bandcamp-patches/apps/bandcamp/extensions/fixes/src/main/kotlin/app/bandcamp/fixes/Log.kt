package app.bandcamp.fixes

import android.util.Log

internal fun logFailure(what: String, error: Throwable) {
    Log.w("BandcampFixes", "$what failed, keeping the app's behaviour", error)
}

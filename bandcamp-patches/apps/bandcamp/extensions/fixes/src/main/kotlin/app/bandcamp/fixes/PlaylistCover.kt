@file:JvmName("PlaylistCover")

package app.bandcamp.fixes

import android.graphics.Bitmap
import android.util.Log
import app.reseam.runtime.Export
import kotlin.math.roundToInt

// The server rejects small covers without saying why. 640 x 480 seems too small and 700 x 525 works, so this leaves a margin.
private const val MIN_SIDE = 900
private const val MAX_SIDE = 2000

/** Scales a cover that is about to be uploaded so its short side is large enough for the server. */
@Export
fun enlarge(cover: Any?): Any? {
    return try {
        val bitmap = cover as? Bitmap ?: return cover
        val shortSide = minOf(bitmap.width, bitmap.height)
        if (shortSide <= 0 || shortSide >= MIN_SIDE) {
            Log.i("BandcampFixes", "Playlist cover left at ${bitmap.width}x${bitmap.height}")
            return cover
        }
        val scale = MIN_SIDE.toDouble() / shortSide
        val width = (bitmap.width * scale).roundToInt()
        val height = (bitmap.height * scale).roundToInt()
        if (maxOf(width, height) > MAX_SIDE) {
            Log.i("BandcampFixes", "Playlist cover left at ${bitmap.width}x${bitmap.height}")
            return cover
        }
        val scaled = Bitmap.createScaledBitmap(bitmap, width, height, true)
        Log.i("BandcampFixes", "Playlist cover enlarged from ${bitmap.width}x${bitmap.height} to ${scaled.width}x${scaled.height}")
        scaled
    } catch (failure: Throwable) {
        logFailure("Enlarging the playlist cover", failure)
        cover
    }
}

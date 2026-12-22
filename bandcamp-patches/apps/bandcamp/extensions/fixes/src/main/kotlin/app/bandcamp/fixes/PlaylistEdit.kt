@file:JvmName("PlaylistEdit")

package app.bandcamp.fixes

import android.text.TextUtils
import android.widget.TextView
import app.reseam.runtime.Export
import java.util.Collections

private const val COVER_ARTS = 5

/** `setText` asks for a new layout even for the same text, and drag moves are ignored while one is pending. */
@Export
fun setTextIfChanged(view: TextView, text: CharSequence?) {
    val unchanged = try {
        TextUtils.equals(view.text, text)
    } catch (failure: Throwable) {
        logFailure("Comparing the track number", failure)
        false
    }
    if (!unchanged) view.text = text
}

/** Stands in for `Collections.swap`: the list is told the row moved, so the tracks have to move the same way. */
@Export
fun moveTrack(tracks: MutableList<Any?>, from: Int, to: Int) {
    try {
        if (from in tracks.indices && to in tracks.indices) {
            tracks.add(to, tracks.removeAt(from))
            return
        }
    } catch (failure: Throwable) {
        logFailure("Moving a track", failure)
    }
    Collections.swap(tracks, from, to)
}

/** Stands in for `before.equals(after)` on the art IDs: the playlist cover only shows the first few. */
@Export
fun sameCoverArt(before: List<Any?>, after: Any?): Boolean =
    try {
        val other = after as List<*>
        before.subList(0, minOf(before.size, COVER_ARTS)) == other.subList(0, minOf(other.size, COVER_ARTS))
    } catch (failure: Throwable) {
        logFailure("Comparing cover art", failure)
        before == after
    }

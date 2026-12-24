@file:JvmName("EmptyProfile")

package app.bandcamp.fixes

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.TextView
import app.bandcamp.settings.BandcampStrings
import app.reseam.runtime.Export
import com.bandcamp.android.fan.model.FanBio

private const val MESSAGE_TAG = "bandcampfixes_empty_profile"

// The empty tab bar still takes 48dp at the top, so the text starts a little below that.
private const val TOP_PADDING_DP = 72
private const val SIDE_PADDING_DP = 16

/** Says why a profile has no tabs, when the fan has no public collection and no public wishlist. */
@Export
fun explainEmptyProfile(profile: y6.l, bio: FanBio) {
    try {
        val container = profile.D0?.H?.parent as? ViewGroup ?: return
        // The same test the app's tabs use.
        val empty = bio.collectionSize <= 0 && (bio.isWishlistPrivate || bio.wishlistSize <= 0)
        // The tabs are set up again on the same view, so an earlier message is reused.
        val message = container.findViewWithTag(MESSAGE_TAG) ?: if (empty) addMessage(container) else return
        message.visibility = if (empty) View.VISIBLE else View.GONE
    } catch (failure: Throwable) {
        logFailure("Explaining an empty profile", failure)
    }
}

/** Left without a text color or size, so it looks like the profile's location line, also in dark mode. */
private fun addMessage(container: ViewGroup): TextView {
    val density = container.resources.displayMetrics.density
    val side = (SIDE_PADDING_DP * density).toInt()
    val message = TextView(container.context).apply {
        tag = MESSAGE_TAG
        text = BandcampStrings.emptyProfile
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(side, (TOP_PADDING_DP * density).toInt(), side, 0)
    }
    container.addView(message, ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    return message
}

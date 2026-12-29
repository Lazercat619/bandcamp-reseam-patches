package app.bandcamp.patches

import app.bandcamp.fixes.bindings.MessagePreload
import app.bandcamp.fixes.bindings.MessageSwipe
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method

private const val VIEW = "Landroid/view/View;"

private fun createView(screen: String) = method("createView $screen") {
    inClass(klass(screen))
    name("f2")
    params("android.view.LayoutInflater", "android.view.ViewGroup", "android.os.Bundle")
    returns(VIEW)
}

private val createArtistMessages = createView("i7.e")

private val createDirectMessage = createView("i7.j")

private val openInboxRow = method("openInboxRow") {
    inClass(klass("g7.p"))
    name("g0")
    params()
    returns(Type.Void)
}

// Fragment.onCreateAnimation(transit, enter, nextAnim).
private val createAnimation = method("createAnimation") {
    inClass(klass("androidx.fragment.app.Fragment"))
    name("c2")
    params(Type.Int, Type.Boolean, Type.Int)
    returns("Landroid/view/animation/Animation;")
}

// The messaging API's request for a page of an artist's messages.
private val fetchArtistMessages = method("fetchArtistMessages") {
    inClass(klass("j7.c"))
    name("f")
    params(Type.Long, "com.bandcamp.shared.data.MessageToken", Type.Long, Type.String)
    returns("com.bandcamp.android.util.Promise")
}

/** A horizontal swipe on a message opens the previous or next one in the inbox. */
internal fun PatchRuntime.swipeBetweenMessages() {
    openInboxRow.before { call(MessageSwipe.rememberOpened, thisObject) }
    createArtistMessages.after { call(MessageSwipe.watchSwipes, thisObject, result) }
    createDirectMessage.after { call(MessageSwipe.watchSwipes, thisObject, result) }
    createAnimation.before {
        val animation = call(MessageSwipe.swipeAnimation, thisObject, param(1))
        whenNotNull(animation) { returnValue(animation) }
    }
    fetchArtistMessages.before {
        val preload = call(MessagePreload.takePreload, thisObject, param(0), param(1), param(2), param(3))
        whenNotNull(preload) { returnValue(preload) }
    }
}

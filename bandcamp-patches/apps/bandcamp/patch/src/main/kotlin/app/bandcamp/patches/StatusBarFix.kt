package app.bandcamp.patches

import app.bandcamp.fixes.bindings.StatusBar
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method

private val playlistPage = klass("x7.x")

private val resumePlaylist = method("resumePlaylist") {
    inClass(playlistPage)
    name("w2")
    params()
    returns(Type.Void)
}

private val pausePlaylist = method("pausePlaylist") {
    inClass(playlistPage)
    name("r2")
    params()
    returns(Type.Void)
}

// Fragment.getActivity, which returns the FragmentActivity.
private val fragmentActivity = method("fragmentActivity") {
    inClass(klass("androidx.fragment.app.Fragment"))
    name("R0")
    params()
    returns("q1.g")
}

/**
 * The playlist page colours the status bar behind its white icons, but Android 15 and later ignore that colour, so the
 * icons disappear into the white page.
 */
internal fun PatchRuntime.darkenPlaylistStatusIcons() {
    resumePlaylist.after { call(StatusBar.darkenStatusIcons, thisObject.call(fragmentActivity)) }
    pausePlaylist.after { call(StatusBar.restoreStatusIcons, thisObject.call(fragmentActivity)) }
}

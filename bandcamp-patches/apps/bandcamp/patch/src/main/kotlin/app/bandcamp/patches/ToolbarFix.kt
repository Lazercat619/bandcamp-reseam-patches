package app.bandcamp.patches

import app.bandcamp.fixes.bindings.Toolbars
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method

private val setupToolbar = method("setupToolbar") {
    inClass(klass("s8.c"))
    name("k1")
    params(Type.Int, Type.Boolean)
    returns(Type.Void)
}

private val resumeFanProfile = method("resumeFanProfile") {
    inClass(klass("y6.l"))
    name("w2")
    params()
    returns(Type.Void)
}

/**
 * The app looks its toolbar up by id across the whole activity. While screens switch, the outgoing playlist has
 * another view with that id, and casting it to a toolbar crashes.
 */
internal fun PatchRuntime.skipForeignToolbar() {
    setupToolbar.before {
        val handled = call(Toolbars.setUpToolbar, thisObject, param(0), param(1))
        whenTrue(handled) { returnVoid() }
    }
}

/**
 * Resuming a fan profile makes its loading toolbar the action bar, even when a cached profile has already hidden it,
 * which leaves the back arrow dead.
 */
internal fun PatchRuntime.keepProfileBackArrow() {
    resumeFanProfile.after { call(Toolbars.useProfileToolbar, thisObject) }
}

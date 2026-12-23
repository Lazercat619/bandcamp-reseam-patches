package app.bandcamp.patches

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method

private const val ROOT_ACTIVITY = "com.bandcamp.android.root.RootActivity"

private val fanApp = klass("com.bandcamp.android.FanApp")

private val currentMainScreen = fanApp.field("p")

private val resumeActivity = method("resumeActivity") {
    inClass(fanApp)
    name("onActivityResumed")
    params("android.app.Activity")
    returns(Type.Void)
}

/**
 * The app opens links through the main screen it created last and forgets it when that one closes. After login there
 * are two, so closing the newer one leaves the older one on screen with every link doing nothing.
 */
internal fun PatchRuntime.keepMainScreen() {
    resumeActivity.before {
        whenInstanceOf(param(0), ROOT_ACTIVITY) {
            thisObject.set(currentMainScreen, param(0).cast(ROOT_ACTIVITY))
        }
    }
}

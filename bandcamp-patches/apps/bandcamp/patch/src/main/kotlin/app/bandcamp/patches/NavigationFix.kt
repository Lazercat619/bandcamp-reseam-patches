package app.bandcamp.patches

import app.bandcamp.fixes.bindings.NowPlayingPanel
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
 * The now playing cover likewise works only the panel created last, so each screen registers its own again.
 */
internal fun PatchRuntime.keepMainScreen() {
    resumeActivity.before {
        whenInstanceOf(param(0), ROOT_ACTIVITY) {
            thisObject.set(currentMainScreen, param(0).cast(ROOT_ACTIVITY))
            call(NowPlayingPanel.register, param(0).cast(ROOT_ACTIVITY))
        }
    }
}

/** Gmail opens each link in a new copy of the main screen. With this every link goes to the open one. */
internal fun PatchRuntime.useOneMainScreen() {
    manifest.edit {
        val activity = findByTag("activity").single { it["android:name"] == ROOT_ACTIVITY }
        activity["android:launchMode"] = "singleTask"
    }
}

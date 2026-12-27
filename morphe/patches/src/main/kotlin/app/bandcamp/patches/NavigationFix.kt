package app.bandcamp.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.patch.resourceXml

private const val ROOT_ACTIVITY = "Lcom/bandcamp/android/root/RootActivity;"

private const val FAN_APP = "Lcom/bandcamp/android/FanApp;"

private object ResumeActivityFingerprint : Fingerprint(
    definingClass = FAN_APP,
    name = "onActivityResumed",
    parameters = listOf("Landroid/app/Activity;"),
    returnType = "V",
)

/**
 * The app opens links through the main screen it created last and forgets it when that one closes. After login there
 * are two, so closing the newer one leaves the older one on screen with every link doing nothing.
 * The now playing cover likewise works only the panel created last, so each screen registers its own again.
 */
internal fun keepMainScreen() {
    val currentMainScreen = fieldOfType(FAN_APP, ROOT_ACTIVITY)
    ResumeActivityFingerprint.method.before(
        """
            instance-of t0, p1, $ROOT_ACTIVITY
            if-eqz t0, :other
            check-cast p1, $ROOT_ACTIVITY
            iput-object p1, p0, $currentMainScreen
            invoke-static { p1 }, $FIXES/NowPlayingPanel;->register(Landroid/app/Activity;)V
            :other
            nop
        """,
    )
}

/** Gmail opens each link in a new copy of the main screen. With this every link goes to the open one. */
internal fun useOneMainScreen() {
    resourceXml("AndroidManifest.xml").use { manifest ->
        // The manifest names the class with dots, unlike ROOT_ACTIVITY.
        manifest.elements("activity")
            .single { it.attribute("android:name") == "com.bandcamp.android.root.RootActivity" }
            .setAttribute("android:launchMode", "singleTask")
    }
}

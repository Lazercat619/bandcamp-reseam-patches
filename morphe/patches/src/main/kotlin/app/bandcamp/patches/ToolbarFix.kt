package app.bandcamp.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.util.cloneParameters

private const val BASE_ACTIVITY = "Ls8/c;"

private const val FAN_PROFILE = "Ly6/l;"

private object SetupToolbarFingerprint : Fingerprint(
    definingClass = BASE_ACTIVITY,
    name = "k1",
    parameters = listOf("I", "Z"),
    returnType = "V",
)

private object ResumeFanProfileFingerprint : Fingerprint(
    definingClass = FAN_PROFILE,
    name = "w2",
    parameters = listOf(),
    returnType = "V",
)

/**
 * The app looks its toolbar up by id across the whole activity. While screens switch, the outgoing playlist has
 * another view with that id, and casting it to a toolbar crashes.
 */
internal fun skipForeignToolbar() {
    SetupToolbarFingerprint.method.before(
        """
            invoke-static { p0, p1, p2 }, $FIXES/Toolbars;->setUpToolbar(${BASE_ACTIVITY}IZ)Z
            move-result t0
            if-eqz t0, :app
            return-void
            :app
            nop
        """,
    )
}

/**
 * Resuming a fan profile makes its loading toolbar the action bar, even when a cached profile has already hidden it,
 * which leaves the back arrow dead.
 */
internal fun keepProfileBackArrow() {
    ResumeFanProfileFingerprint.method.cloneParameters()
        .after("invoke-static { p0 }, $FIXES/Toolbars;->useProfileToolbar($FAN_PROFILE)V")
}

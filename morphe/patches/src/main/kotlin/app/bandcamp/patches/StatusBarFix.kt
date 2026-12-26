package app.bandcamp.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.util.cloneParameters

private const val PLAYLIST_PAGE = "Lx7/x;"

private const val FRAGMENT = "Landroidx/fragment/app/Fragment;"

private const val FRAGMENT_ACTIVITY = "Lq1/g;"

private object ResumePlaylistFingerprint : Fingerprint(
    definingClass = PLAYLIST_PAGE,
    name = "w2",
    parameters = listOf(),
    returnType = "V",
)

private object PausePlaylistFingerprint : Fingerprint(
    definingClass = PLAYLIST_PAGE,
    name = "r2",
    parameters = listOf(),
    returnType = "V",
)

// Fragment.getActivity, which returns the FragmentActivity.
private object FragmentActivityFingerprint : Fingerprint(
    definingClass = FRAGMENT,
    name = "R0",
    parameters = listOf(),
    returnType = FRAGMENT_ACTIVITY,
)

private fun withActivity(call: String) =
    """
        invoke-virtual { p0 }, $FRAGMENT->${FragmentActivityFingerprint.originalMethod.name}()$FRAGMENT_ACTIVITY
        move-result-object t0
        invoke-static { t0 }, $FIXES/StatusBar;->$call(Landroid/app/Activity;)V
    """

/**
 * The playlist page colours the status bar behind its white icons, but Android 15 and later ignore that colour, so the
 * icons disappear into the white page.
 */
internal fun darkenPlaylistStatusIcons() {
    ResumePlaylistFingerprint.method.cloneParameters().after(withActivity("darkenStatusIcons"))
    PausePlaylistFingerprint.method.cloneParameters().after(withActivity("restoreStatusIcons"))
}

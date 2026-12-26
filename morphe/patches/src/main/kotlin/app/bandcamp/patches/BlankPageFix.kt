package app.bandcamp.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.util.cloneParameters

private object CreateMainScreenFingerprint : Fingerprint(
    definingClass = "Lcom/bandcamp/android/root/RootActivity;",
    name = "onCreate",
    parameters = listOf("Landroid/os/Bundle;"),
    returnType = "V",
)

/**
 * Now and then a layout request gets lost while the app starts. Every page opened after that has no size and stays
 * blank until the user leaves the app and returns.
 */
internal fun repairBlankPages() {
    CreateMainScreenFingerprint.method.cloneParameters()
        .after("invoke-static { p0 }, $FIXES/BlankPages;->watch(Landroid/app/Activity;)V")
}

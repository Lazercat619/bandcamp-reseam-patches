package app.bandcamp.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.util.cloneParameters

private const val FAN_BIO = "Lcom/bandcamp/android/fan/model/FanBio;"

private object SetupProfileTabsFingerprint : Fingerprint(
    definingClass = "Ly6/l;",
    name = "i4",
    parameters = listOf(FAN_BIO, "Lcom/bandcamp/fanapp/fan/FanController\$FanProfileTab;", "Ljava/lang/String;"),
    returnType = "V",
)

/** A fan with nothing public in their collection or wishlist gets no tabs, which leaves blank space. */
internal fun explainEmptyProfiles() {
    // The method reuses the register of the profile's bio, so the parameters are copied first.
    SetupProfileTabsFingerprint.method.cloneParameters()
        .after("invoke-static { p0, p1 }, $FIXES/EmptyProfile;->explainEmptyProfile(Ly6/l;$FAN_BIO)V")
}

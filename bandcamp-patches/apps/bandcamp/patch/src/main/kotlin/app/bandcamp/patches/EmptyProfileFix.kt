package app.bandcamp.patches

import app.bandcamp.fixes.bindings.EmptyProfile
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method

private val setupProfileTabs = method("setupProfileTabs") {
    inClass(klass("y6.l"))
    name("i4")
    params(
        "com.bandcamp.android.fan.model.FanBio",
        "com.bandcamp.fanapp.fan.FanController\$FanProfileTab",
        "java.lang.String",
    )
    returns(Type.Void)
}

/** A fan with nothing public in their collection or wishlist gets no tabs, which leaves blank space. */
internal fun PatchRuntime.explainEmptyProfiles() {
    setupProfileTabs.after { call(EmptyProfile.explainEmptyProfile, thisObject, param(0)) }
}

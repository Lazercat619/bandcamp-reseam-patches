package app.bandcamp.patches

import app.bandcamp.fixes.bindings.BlankPages
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.klass
import app.reseam.patch.method

private val createMainScreen = method("createMainScreen") {
    inClass(klass("com.bandcamp.android.root.RootActivity"))
    name("onCreate")
    params("android.os.Bundle")
    returns(Type.Void)
}

/**
 * Now and then a layout request gets lost while the app starts. Every page opened after that has no size and stays
 * blank until the user leaves the app and returns.
 */
internal fun PatchRuntime.repairBlankPages() {
    createMainScreen.after { call(BlankPages.watch, thisObject) }
}

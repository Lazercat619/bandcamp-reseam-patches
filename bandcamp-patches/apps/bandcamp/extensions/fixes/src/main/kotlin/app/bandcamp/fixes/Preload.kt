@file:JvmName("Preload")

package app.bandcamp.fixes

import aa.b
import app.reseam.runtime.Export
import com.bandcamp.fanapp.model.ModelController

/** Makes the calls the collection, wishlist and downloads screens make, so their data is cached beforehand. */
@Export
fun start() {
    try {
        val loader = Thread({ load() }, "BandcampFixesPreload")
        loader.isDaemon = true
        loader.priority = Thread.NORM_PRIORITY - 1
        loader.start()
    } catch (failure: Throwable) {
        logFailure("Starting the preload", failure)
    }
}

private fun load() {
    try {
        // Before the first sync there is nothing to load, and an early read would cache an empty list.
        if (!b.l().p()) return
        val controller = ModelController.Z0()
        controller.l1(controller.N0())
        controller.v1(controller.G1())
        controller.q1(controller.X0())
    } catch (failure: Throwable) {
        logFailure("Preloading the collection", failure)
    }
}

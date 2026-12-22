@file:JvmName("TrackLookup")

package app.bandcamp.fixes

import app.reseam.runtime.Export
import com.bandcamp.fanapp.model.ModelController

/** Stands in for ModelController.O0. The entry is wrapped, because "not in the collection" is null too. */
@Export
fun entry(controller: ModelController, trackId: Long): Array<Any?>? =
    try {
        arrayOf<Any?>(controller.P0(trackId))
    } catch (failure: Throwable) {
        logFailure("Looking up a track", failure)
        null
    }

/** Stands in for ModelController.Q1: 1 if the track is cached, 0 if not, -1 to run the app's own code. */
@Export
fun isCached(controller: ModelController, trackId: Long): Int =
    try {
        if (controller.P0(trackId)?.trackCacheDate != null) 1 else 0
    } catch (failure: Throwable) {
        logFailure("Checking a cached track", failure)
        -1
    }

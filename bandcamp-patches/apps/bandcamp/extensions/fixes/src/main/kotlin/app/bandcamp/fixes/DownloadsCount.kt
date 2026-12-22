@file:JvmName("DownloadsCount")

package app.bandcamp.fixes

import app.reseam.runtime.Export
import com.bandcamp.fanapp.model.ModelController

/** Stands in for ModelController.o1(), where only the size is used. */
@Export
fun downloadedEntries(controller: ModelController): ArrayList<Any?> =
    try {
        ArrayList<Any?>(controller.W0())
    } catch (failure: Throwable) {
        logFailure("Counting downloads", failure)
        ArrayList()
    }

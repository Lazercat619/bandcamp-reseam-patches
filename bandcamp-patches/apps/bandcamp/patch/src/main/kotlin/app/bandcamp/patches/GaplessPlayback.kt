package app.bandcamp.patches

import app.bandcamp.fixes.bindings.Gapless
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.point
import app.reseam.patch.redirectTo

private const val PLAYER = "w7.u"
private const val LOOP_STATE = "com.bandcamp.fanapp.player.a\$c"

// Sets the track's source on ExoPlayer and prepares it: for starting, advancing and swapping sources.
private val startSource = method("startSource") {
    inClass(klass(PLAYER))
    name("t0")
    params("w7.v")
    returns(Type.Void)
}

private val setSource = startSource.point {
    invokeInterface {
        owner("l2.j0")
        name("b")
    }
}

private val onQueueUpdated = method("queueUpdated") {
    inClass(klass(PLAYER))
    name("queueUpdated")
    params()
    returns(Type.Void)
}

private val onLoopChanged = method("setLoop") {
    inClass(klass(PLAYER))
    name("setLoop")
    params(LOOP_STATE)
    returns(Type.Void)
}

private val onPlayerError = method("onPlayerError") {
    inClass(klass(PLAYER))
    name("g0")
    params("androidx.media3.common.PlaybackException")
    returns(Type.Void)
}

/** The app builds the next track only after one ends. This hands the player the following owned tracks too. */
internal fun PatchRuntime.playWithoutGaps() {
    startSource.before { call(Gapless.beginTrack, thisObject, param(0)) }
    setSource.redirectTo(Gapless.setSources)
    onQueueUpdated.before { call(Gapless.queueChanged, thisObject) }
    onLoopChanged.before { call(Gapless.loopChanged, thisObject, param(0)) }
    onPlayerError.before {
        whenTrue(call(Gapless.handledError, thisObject)) {
            returnVoid()
        }
    }
}

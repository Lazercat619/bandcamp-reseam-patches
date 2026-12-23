package app.bandcamp.patches

import app.bandcamp.fixes.bindings.FollowStates
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method

private val followController = klass("y6.m")

private val followLock = followController.fieldOfType("java.lang.Object")

private val followStates = followController.fieldOfType("java.util.Map")

private val storeFollowState = method("storeFollowState") {
    inClass(followController)
    name("h")
    params(Type.Long, Type.Boolean)
    returns(Type.Void)
}

private val artistFollowController = klass("k6.h")

private val artistFollowLock = artistFollowController.fieldOfType("java.lang.Object")

private val artistFollowStates = artistFollowController.fieldOfType("v.h")

private val storeArtistFollowState = method("storeArtistFollowState") {
    inClass(artistFollowController)
    name("j")
    params(Type.Long, Type.Boolean)
    returns(Type.Void)
}

private val showFollowers = method("showFollowers") {
    inClass(klass("y6.p"))
    name("Z3")
    params("com.bandcamp.fanapp.fan.data.FanFollowers")
    returns(Type.Void)
}

/**
 * The app broadcasts a follow change every time it loads a follow state, which empties the profile cache and makes
 * every follow button ask the server again. Only a state that was known and is now different has changed.
 */
internal fun PatchRuntime.stopFalseFollowBroadcasts() {
    storeFollowState.before {
        val changed = call(
            FollowStates.noteState,
            thisObject.field(followLock),
            thisObject.field(followStates),
            param(0),
            param(1),
        )
        whenFalse(changed) { returnVoid() }
    }
}

/** The same as [stopFalseFollowBroadcasts] for artists, where the broadcast empties the profile cache. */
internal fun PatchRuntime.stopFalseArtistBroadcasts() {
    storeArtistFollowState.before {
        val changed = call(
            FollowStates.noteArtistState,
            thisObject.field(artistFollowLock),
            thisObject.field(artistFollowStates),
            param(0),
            param(1),
        )
        whenFalse(changed) { returnVoid() }
    }
}

/**
 * The followers list says which of its fans are followed, but the app drops that and asks the server for each
 * one's profile. The following list already hands its states to the follow controller.
 */
internal fun PatchRuntime.readFollowStatesFromFollowers() {
    showFollowers.before { call(FollowStates.seedFollowers, param(0)) }
}

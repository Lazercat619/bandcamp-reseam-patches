@file:JvmName("FollowStates")

package app.bandcamp.fixes

import app.reseam.runtime.Export
import com.bandcamp.fanapp.fan.data.FanFollowers

/** Notes a fan's follow state. True if a known state changed, which is the only case worth broadcasting. */
@Export
fun noteState(lock: Any, states: MutableMap<Long, Boolean>, fanId: Long, following: Boolean): Boolean =
    noteChange(lock, following) { states.put(fanId, following) }

/** The same as [noteState] for an artist, whose states the app keeps in a sparse array. */
@Export
fun noteArtistState(lock: Any, states: v.h<Boolean>, bandId: Long, following: Boolean): Boolean =
    noteChange(lock, following) { states.e(bandId).also { states.l(bandId, following) } }

/** [store] saves the new state and returns the one it replaced, or null if it wasn't known. */
private inline fun noteChange(lock: Any, following: Boolean, store: () -> Boolean?): Boolean =
    try {
        synchronized(lock) {
            val previous = store()
            previous != null && previous != following
        }
    } catch (failure: Throwable) {
        logFailure("Noting a follow state", failure)
        true
    }

/** Gives the follow controller the states a followers list already holds, so its buttons don't ask for them. */
@Export
fun seedFollowers(followers: FanFollowers?) {
    try {
        val fans = followers?.followedByFans ?: return
        val followed = HashSet<Long>()
        val notFollowed = HashSet<Long>()
        for (fan in fans) {
            if (fan.isFollowedByFan) followed.add(fan.id) else notFollowed.add(fan.id)
        }
        ab.c.l().i(followed, notFollowed)
    } catch (failure: Throwable) {
        logFailure("Reading follow states from followers", failure)
    }
}

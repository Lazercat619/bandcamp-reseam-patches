@file:JvmName("Gapless")

package app.bandcamp.fixes

import android.content.Context
import android.net.Uri
import app.bandcamp.settings.BandcampSettings
import app.reseam.runtime.Export
import com.bandcamp.fanapp.player.PlayerController
import com.bandcamp.fanapp.player.cache.AudioCache
import com.bandcamp.fanapp.player.data.TrackInfo
import com.bandcamp.fanapp.player.a as Player

// Queues can hold thousands of tracks. Past this many, the app's own path takes over for one change.
private const val MAX_UPCOMING = 50

private const val TRANSITION_AUTOMATIC = 1
private const val END_TOLERANCE_MS = 3000L

/** A track handed to the player that it hasn't moved on to yet. */
private class Entry(
    val queueItemId: Long,
    val trackId: Long,
    val path: String?,
    val source: s2.p,
    val factory: LazyTrackFactory,
)

// All of this is only used on the main thread.
private var currentPlayer: w7.u? = null
private var currentTrack: w7.v? = null
private val upcoming = ArrayList<Entry>()
private var listeningTo: l2.j0? = null

/**
 * Builds a track's data source only when the player starts loading it, on the playback thread.
 * Creating a cache data source starts a download, so doing it up front would download the whole queue.
 */
private class LazyTrackFactory(private val context: Context, private val trackId: Long) : j2.d.a {
    @Volatile
    var usesCache = false

    override fun a(): j2.d {
        val cache = AudioCache.Y()
        val cached = cache.g0(trackId) || cache.e0()
        usesCache = cached
        val stream: j2.d.a = j2.i(context, h2.o0.o0(context, w7.v.h))
        return if (cached) w7.a.b(trackId, stream).a() else stream.a()
    }
}

private object TransitionListener : e2.z.d {
    override fun R(item: e2.t?, reason: Int) {
        try {
            if (reason == TRANSITION_AUTOMATIC && upcoming.isNotEmpty()) onTransition()
        } catch (failure: Throwable) {
            logFailure("Following the player to the next track", failure)
        }
    }
}

@Export
fun beginTrack(player: w7.u, track: w7.v) {
    try {
        currentPlayer = player
        currentTrack = track
        upcoming.clear()
    } catch (failure: Throwable) {
        logFailure("Noting the starting track", failure)
    }
}

/** Takes the place of the app's setMediaSource call, so it has to set a source whatever happens. */
@Export
fun setSources(exo: l2.j0, source: s2.p) {
    try {
        val entries = followingTracks()
        if (entries.isNotEmpty()) {
            if (listeningTo !== exo) {
                exo.C(TransitionListener)
                listeningTo = exo
            }
            (exo as l2.q1).s1(listOf(source) + entries.map { it.source })
            upcoming.addAll(entries)
            return
        }
    } catch (failure: Throwable) {
        upcoming.clear()
        logFailure("Handing the following tracks to the player", failure)
    }
    exo.b(source)
}

/** The owned tracks after the starting one that can play on without the app. */
private fun followingTracks(): List<Entry> {
    val player = currentPlayer ?: return emptyList()
    val track = currentTrack ?: return emptyList()
    val controller = PlayerController.G()
    if (!BandcampSettings.gaplessPlayback.value || player.i || controller.T0()) return emptyList()
    val queue = controller.F() ?: return emptyList()
    if (queue.J()) return emptyList()
    val index = queue.k() ?: return emptyList()
    // A list the queue reuses, so it is read here and not kept.
    val tracks = queue.y()
    val current = tracks.getOrNull(index) ?: return emptyList()
    if (!current.isOwned || current.hasChapters() || current.queueItemID != track.c()) return emptyList()
    val context = player.a.get() ?: return emptyList()

    val entries = ArrayList<Entry>()
    for (position in index + 1 until minOf(tracks.size, index + 1 + MAX_UPCOMING)) {
        entries.add(entry(context, tracks[position]) ?: break)
    }
    return entries
}

/** Null for a track the app has to start itself. The address is chosen the way the app chooses it. */
private fun entry(context: Context, info: TrackInfo): Entry? {
    if (!info.isOwned || info.hasChapters()) return null
    val urls = (if (info.isOwnedPlaylist) info.playlistMetadata.getURLs() else info.ownedMetadata.getURLs()) ?: return null
    val highQuality = com.bandcamp.shared.platform.a.h().e() && urls.hasHQAudioURL()
    val uri = Uri.parse(if (highQuality) urls.hqAudioURL else urls.audioURL)
    val factory = LazyTrackFactory(context, info.trackID)
    val source = s2.d0.b(factory, z2.m()).b(e2.t.a(uri))
    return Entry(info.queueItemID, info.trackID, uri.path, source, factory)
}

/** The player moved on by itself, so this does what the app does when it advances, short of setting a source. */
private fun onTransition() {
    val player = currentPlayer ?: return
    val controller = PlayerController.G()
    val queue = controller.F()
    try {
        if (controller.T0()) {
            val index = queue?.k()
            if (queue != null && index != null) {
                dropUpcoming(player, 0)
                queue.Q(index)
                player.E0(queue)
                return
            }
        }
        val next = upcoming.removeAt(0)
        val expected = queue?.q()
        if (queue == null || expected == null || expected.queueItemID != next.queueItemId) {
            upcoming.clear()
            player.Q0()
            return
        }

        val old = player.g
        if (old != null && old.f() && old.d() != next.trackId) AudioCache.Y().A0(old.d())
        player.h = 0f
        if (player.j == Player.e.SEEKING) player.j = Player.e.PLAYING
        player.J0()
        queue.c(next.queueItemId, next.trackId)
        controller.D0()
        val cached = next.factory.usesCache
        player.g = w7.v(queue.u(), next.queueItemId, next.trackId, next.path, next.source, cached, false)
        controller.C0()
    } catch (failure: Throwable) {
        logFailure("Moving on to the next track", failure)
        dropUpcoming(player, 0)
    }
}

/** Removes the player's items after the first [keep] upcoming ones. */
private fun dropUpcoming(player: w7.u, keep: Int) {
    if (upcoming.size <= keep) return
    val exo: e2.z = player.b
    exo.m(exo.w() + 1 + keep, Int.MAX_VALUE)
    upcoming.subList(keep, upcoming.size).clear()
}

/** Keeps the upcoming items that still follow the current track. The player can't be given new ones. */
@Export
fun queueChanged(player: w7.u) {
    try {
        if (upcoming.isEmpty()) return
        val queue = PlayerController.G().F()
        val index = queue?.k()
        var keep = 0
        if (queue != null && index != null) {
            val tracks = queue.y()
            while (keep < upcoming.size) {
                val track = tracks.getOrNull(index + 1 + keep) ?: break
                if (track.queueItemID != upcoming[keep].queueItemId || !track.isOwned) break
                keep++
            }
        }
        dropUpcoming(player, keep)
    } catch (failure: Throwable) {
        logFailure("Updating the upcoming tracks", failure)
    }
}

@Export
fun loopChanged(player: w7.u, state: Player.c?) {
    try {
        if (state == Player.c.ONE) dropUpcoming(player, 0)
    } catch (failure: Throwable) {
        logFailure("Dropping the upcoming tracks for repeat one", failure)
    }
}

/**
 * A following track that fails to load is reported while the app still has the old one as current, and its
 * own handler would purge and retry that one. Returns true if the error was dealt with here.
 */
@Export
fun handledError(player: w7.u): Boolean {
    try {
        if (upcoming.isEmpty()) return false
        upcoming.clear()
        val exo: e2.z = player.b
        // Negative while unknown.
        val duration = exo.z().n(exo.w(), e2.c0.c()).d()
        if (duration > 0 && exo.currentPosition >= duration - END_TOLERANCE_MS) {
            player.Q0()
            return true
        }
    } catch (failure: Throwable) {
        logFailure("Handling a playback error", failure)
    }
    return false
}

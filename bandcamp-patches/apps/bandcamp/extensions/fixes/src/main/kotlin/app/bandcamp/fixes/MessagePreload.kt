@file:JvmName("MessagePreload")

package app.bandcamp.fixes

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import app.reseam.runtime.Export
import com.bandcamp.android.util.Promise

private const val MAX_PRELOADS = 4

private const val VALID_MILLIS = 120_000L

/** The first page of an artist's messages, fetched before the screen asks for it. */
private class FirstPage(val started: Long) {
    lateinit var promise: Promise<Any?>

    fun expired() = SystemClock.elapsedRealtime() - started > VALID_MILLIS
}

/** By band id, oldest first. Guarded by itself, as the app can call from any thread. */
private val preloads = LinkedHashMap<Long, FirstPage>()

/** Set while this file is the one calling the API, so the call isn't answered from the cache. */
private val fetching = ThreadLocal<Boolean>()

private fun fetch(api: j7.b, bandId: Long, imageId: Long, bandName: String?): Promise<Any?> {
    fetching.set(true)
    try {
        return api.f(bandId, null, imageId, bandName)
    } finally {
        fetching.set(false)
    }
}

/**
 * Fetches a band's first page, unless that is already done or under way. This goes to the API, as the app's controller
 * resets the inbox when a request fails.
 */
internal fun preloadMessages(bandId: Long, imageId: Long, bandName: String?) {
    val preload = FirstPage(SystemClock.elapsedRealtime())
    synchronized(preloads) {
        preloads.values.removeAll { it.expired() }
        if (bandId in preloads) return
        preload.promise = fetch(ab.a.i(), bandId, imageId, bandName)
        preloads[bandId] = preload
        while (preloads.size > MAX_PRELOADS) preloads.remove(preloads.keys.first())
    }
    // Runs at once if the request has already failed.
    preload.promise.h(object : Promise.j {
        override fun b(message: String?, failure: Throwable?) {
            synchronized(preloads) {
                if (preloads[bandId] === preload) preloads.remove(bandId)
            }
        }
    })
}

/**
 * The answer to a request for a band's messages, from a preload, or null for the app to make the request. Each preload
 * is used once, so a refresh gets new messages.
 */
@Export
fun takePreload(client: Any?, bandId: Long, before: Any?, imageId: Long, bandName: String?): Promise<Any?>? {
    val api = client as? j7.b ?: return null
    if (before != null || fetching.get() == true) return null
    return try {
        val preload = synchronized(preloads) { preloads.remove(bandId) }
        if (preload == null || preload.expired()) null else answer(preload.promise, api, bandId, imageId, bandName)
    } catch (failure: Throwable) {
        logFailure("Using preloaded messages", failure)
        null
    }
}

/**
 * A new promise that gets the preload's result later, as a request's would. The app's screen doesn't expect an answer
 * before it has finished asking. A preload that fails after this is replaced by a request.
 */
private fun answer(
    preload: Promise<Any?>,
    api: j7.b,
    bandId: Long,
    imageId: Long,
    bandName: String?,
): Promise<Any?> {
    val answer = Promise<Any?>()
    val main = Handler(Looper.getMainLooper())
    val deliver = object : Promise.i<Any?> {
        override fun a(messages: Any?) {
            main.post { answer.m(messages) }
        }
    }
    preload.g(deliver).h(object : Promise.j {
        override fun b(message: String?, failure: Throwable?) {
            main.post {
                try {
                    fetch(api, bandId, imageId, bandName).g(deliver).h(object : Promise.j {
                        override fun b(message: String?, failure: Throwable?) {
                            answer.l(message, failure)
                        }
                    })
                } catch (error: Throwable) {
                    answer.l("Request failed", error)
                }
            }
        }
    })
    return answer
}

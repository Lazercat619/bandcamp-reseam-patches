@file:JvmName("CollectionMap")

package app.bandcamp.fixes

import app.reseam.runtime.Export
import java.util.concurrent.ConcurrentHashMap

/** A copy of the map that can be read while another thread changes it. */
@Export
fun threadSafe(entries: Map<Any?, Any?>?): Map<Any?, Any?>? =
    try {
        entries?.let { NullKeyTolerantMap(it.size).apply { putAll(it) } }
    } catch (failure: Throwable) {
        logFailure("Copying the collection map", failure)
        entries
    }

// The app's HashMap allowed looking up a null key, which ConcurrentHashMap throws on. Nothing is stored under one.
private class NullKeyTolerantMap(size: Int) : ConcurrentHashMap<Any?, Any?>(size) {
    override fun get(key: Any?): Any? = if (key == null) null else super.get(key)

    override fun containsKey(key: Any?): Boolean = key != null && super.containsKey(key)

    override fun remove(key: Any?): Any? = if (key == null) null else super.remove(key)
}

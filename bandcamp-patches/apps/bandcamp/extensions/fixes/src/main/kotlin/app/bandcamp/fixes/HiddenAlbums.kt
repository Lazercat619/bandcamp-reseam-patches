@file:JvmName("HiddenAlbums")

package app.bandcamp.fixes

import app.reseam.runtime.Export
import com.bandcamp.fanapp.collection.data.CollectionItem
import com.bandcamp.fanapp.model.ModelController
import gb.f
import java.util.concurrent.ConcurrentHashMap

// The same form as CollectionEntry.getCollectionID(), such as "a123".
private const val HIDDEN_IDS = "SELECT tralbum_type || tralbum_id FROM collection_items WHERE hidden = 1"

// The ids read from the database, once. Later writes are noted in [writes], which take precedence.
@Volatile
private var loadedIds: Set<String>? = null

private val writes = ConcurrentHashMap<String, Boolean>()

@Export
fun visibleIds(ids: List<Any?>): List<Any?> =
    try {
        val loaded = hiddenIds()
        if (loaded.isEmpty() && writes.isEmpty()) {
            ids
        } else {
            ids.filterTo(ArrayList<Any?>(ids.size)) { !(writes[it] ?: (it in loaded)) }
        }
    } catch (failure: Throwable) {
        logFailure("Filtering the collection", failure)
        ids
    }

@Export
fun visibleItems(items: ArrayList<Any?>): ArrayList<Any?> =
    try {
        items.filterTo(ArrayList<Any?>(items.size)) { (it as? CollectionItem)?.isHidden != true }
    } catch (failure: Throwable) {
        logFailure("Filtering collection items", failure)
        items
    }

// The two record functions run inside a database transaction. They must not lock or query: the loader may be
// waiting for that same connection.
@Export
fun recordItem(item: Any?) {
    try {
        val written = item as CollectionItem
        writes[written.tralbumType + written.tralbumID] = written.isHidden
    } catch (failure: Throwable) {
        logFailure("Noting a stored collection item", failure)
    }
}

@Export
fun recordHidden(type: String?, id: Long, hidden: Boolean) {
    try {
        writes[type + id] = hidden
    } catch (failure: Throwable) {
        logFailure("Noting a hidden album", failure)
    }
}

private fun hiddenIds(): Set<String> {
    loadedIds?.let { return it }
    val ids = HashSet<String>()
    var complete = false
    ModelController.W.b(object : f.a {
        override fun a(database: f.b) {
            val cursor = database.b(HIDDEN_IDS) ?: return
            try {
                while (cursor.next()) cursor.getString(0)?.let { ids.add(it) }
                complete = true
            } finally {
                cursor.close()
            }
        }
    })
    // The app swallows SQL errors inside this call, which could leave the set half read.
    if (!complete) return emptySet()
    loadedIds = ids
    return ids
}

package app.bandcamp.patches

import app.bandcamp.fixes.bindings.CollectionMap
import app.bandcamp.fixes.bindings.DownloadsCount
import app.bandcamp.fixes.bindings.DownloadsList
import app.bandcamp.fixes.bindings.Preload
import app.bandcamp.fixes.bindings.TrackLookup
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.field
import app.reseam.patch.fieldOfType
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.points
import app.reseam.patch.redirectTo

private const val MODEL_CONTROLLER = "Lcom/bandcamp/fanapp/model/ModelController;"

private const val COLLECTION_ENTRY = "Lcom/bandcamp/fanapp/collection/data/CollectionEntry;"

private const val ITEM_KEY_MATCH = "(c.tralbum_type || c.tralbum_id) = ?"

private const val ALBUM_CACHE_JOIN =
    "LEFT JOIN (SELECT album_id, COUNT(*) - COUNT(audio_cache_date) AS uncached_album_tracks FROM tracks t1 " +
        "LEFT JOIN tralbum_stats ts1 ON (t1.id = ts1.tralbum_id AND ts1.tralbum_type = 't') GROUP BY album_id ) " +
        "AS album_cache_stats ON (c.tralbum_type = 'a' AND c.tralbum_id = album_cache_stats.album_id) "

private const val ALBUM_CACHE_COLUMN = "album_cache_stats.uncached_album_tracks AS uncached_album_tracks"

private val collectionStore = klass("o6.d0")

private val collectionCount = method("collectionCount") {
    inClass(collectionStore)
    strings("SELECT count(*) FROM collection_items")
    params()
    returns(Type.Int)
}

private val cachedCount = collectionCount.field { type(Type.Int) }

private val playAllSortControls = klass("com.bandcamp.android.collection.view.PlayAllSortControls")

private val bindSortControls = method("bindSortControls") {
    inClass(playAllSortControls)
    params("android.content.Context", "com.bandcamp.android.collection.view.a\$b")
    returns(Type.Void)
    calls {
        owner(MODEL_CONTROLLER)
        name("o1")
    }
}

private val trackEntry = method("trackEntry") {
    inClass(klass(MODEL_CONTROLLER))
    name("O0")
    params(Type.Long)
    returns(COLLECTION_ENTRY)
}

private val trackIsCached = method("trackIsCached") {
    inClass(klass(MODEL_CONTROLLER))
    name("Q1")
    params(Type.Long)
    returns(Type.Boolean)
}

private val fetchCollectionEntries = method("fetchCollectionEntries") {
    inClass(klass(MODEL_CONTROLLER))
    name("r0")
    strings("fetchCollectionEntries query")
    params("gb.f\$b", "java.util.List")
    returns("Ljava/util/Map;")
}

private val appCreate = method("appCreate") {
    inClass(klass("com.bandcamp.android.FanApp"))
    name("onCreate")
    params()
    returns(Type.Void)
}

private val downloadsScreen = klass("o6.e1")

private val showDownloads = method("showDownloads") {
    inClass(downloadsScreen)
    name("m4")
    params()
    returns(Type.Void)
    calls {
        owner(MODEL_CONTROLLER)
        name("q1")
    }
}

private val downloadsViews = downloadsScreen.fieldOfType("s6.e")

private val downloadsList = klass("s6.e").fieldOfType("androidx.recyclerview.widget.RecyclerView")

/**
 * A count taken before the first sync has stored anything is cached as 0, which shows the "no music" screen until
 * a restart. Treating a cached 0 as not read yet (-1) makes the app count again.
 */
internal fun PatchRuntime.recountEmptyCollection() {
    collectionCount.before {
        whenEqual(thisObject.field(cachedCount), int(0)) {
            thisObject.set(cachedCount, int(-1))
        }
    }
}

/**
 * The shuffle button on the Downloads bar only needs the number of downloads for its accessibility label, but
 * loaded them with a query that froze the main thread for seconds. The Downloads tab's cached list has them.
 */
internal fun PatchRuntime.countDownloadsFromCache() {
    bindSortControls
        .points("downloads") {
            invokeVirtual {
                owner(MODEL_CONTROLLER)
                name("o1")
            }
        }.single()
        .redirectTo(DownloadsCount.downloadedEntries)
}

/**
 * Opening a playlist looks up its tracks in the collection one by one on the main thread, and froze it for seconds.
 * The concatenated key can't use the table's primary key, and the per-album count of uncached tracks covers the
 * whole library but is never read by this caller.
 */
internal fun PatchRuntime.lookUpCollectionItemsByKey() {
    val changed = bytecode.replaceStringsContaining(ITEM_KEY_MATCH) { old ->
        // A page URL lookup matches on the same key; it has no album count and is left as it is.
        if (ALBUM_CACHE_COLUMN !in old) return@replaceStringsContaining null
        check(ALBUM_CACHE_JOIN in old) { "The collection item query no longer has the album count join" }
        old.replace(
            ITEM_KEY_MATCH,
            "c.tralbum_id = CAST(substr(?1, 2) AS INTEGER) AND c.tralbum_type = substr(?1, 1, 1)",
        )
            .replace(ALBUM_CACHE_JOIN, "")
            .replace(ALBUM_CACHE_COLUMN, "NULL AS uncached_album_tracks")
    }
    check(changed == 1) { "Expected one collection item query, changed $changed" }
}

/**
 * These two loaded every track in the library to read one entry, taking seconds while holding the only database
 * connection. The app's single track lookup (P0) returns the same entry. If the extension fails, it returns
 * null or -1 and the original code runs.
 */
internal fun PatchRuntime.lookUpSingleTracks() {
    trackEntry.before {
        val found = call(TrackLookup.entry, thisObject, param(0))
        whenNotNull(found) { returnValue(found[int(0)].cast(COLLECTION_ENTRY)) }
    }
    trackIsCached.before {
        val cached = call(TrackLookup.isCached, thisObject, param(0))
        whenEqual(cached, int(1)) { returnTrue() }
        whenEqual(cached, int(0)) { returnFalse() }
    }
}

/**
 * The first listing of the collection, wishlist or downloads loads it from the database on the main thread.
 * Loading them in the background at launch fills the app's caches before those screens ask.
 */
internal fun PatchRuntime.preloadCollection() {
    appCreate.after { call(Preload.start) }
}

/**
 * The sync thread changes the cached collection while the main thread copies it to list it, which can crash. Every
 * version of that cache comes from this method, so returning a concurrent map covers it without locking.
 */
internal fun PatchRuntime.allowReadsDuringSync() {
    fetchCollectionEntries.after { returnValue(call(CollectionMap.threadSafe, result)) }
}

/**
 * The Downloads tab replaces its list's adapter every time it is shown, which removes every row. The layout that
 * draws them again can be lost, leaving the tab blank until a restart.
 */
internal fun PatchRuntime.redrawBlankDownloads() {
    showDownloads.after { call(DownloadsList.redrawIfBlank, thisObject.field(downloadsViews).field(downloadsList)) }
}

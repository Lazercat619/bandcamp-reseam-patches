package app.bandcamp.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.StringComparisonType
import app.morphe.patcher.methodCall
import app.morphe.patcher.patch.replaceStrings
import app.morphe.patcher.string
import app.morphe.patcher.util.cloneParameters

private const val MODEL_CONTROLLER = "Lcom/bandcamp/fanapp/model/ModelController;"

private const val COLLECTION_ENTRY = "Lcom/bandcamp/fanapp/collection/data/CollectionEntry;"

private const val COLLECTION_STORE = "Lo6/d0;"

private const val DOWNLOADS_SCREEN = "Lo6/e1;"

private const val DOWNLOADS_VIEWS = "Ls6/e;"

private const val RECYCLER_VIEW = "Landroidx/recyclerview/widget/RecyclerView;"

private const val ITEM_KEY_MATCH = "(c.tralbum_type || c.tralbum_id) = ?"

private const val ALBUM_CACHE_JOIN =
    "LEFT JOIN (SELECT album_id, COUNT(*) - COUNT(audio_cache_date) AS uncached_album_tracks FROM tracks t1 " +
        "LEFT JOIN tralbum_stats ts1 ON (t1.id = ts1.tralbum_id AND ts1.tralbum_type = 't') GROUP BY album_id ) " +
        "AS album_cache_stats ON (c.tralbum_type = 'a' AND c.tralbum_id = album_cache_stats.album_id) "

private const val ALBUM_CACHE_COLUMN = "album_cache_stats.uncached_album_tracks AS uncached_album_tracks"

internal object AppCreateFingerprint : Fingerprint(
    definingClass = "Lcom/bandcamp/android/FanApp;",
    name = "onCreate",
    parameters = listOf(),
    returnType = "V",
)

private object CollectionCountFingerprint : Fingerprint(
    definingClass = COLLECTION_STORE,
    parameters = listOf(),
    returnType = "I",
    filters = listOf(string("SELECT count(*) FROM collection_items")),
)

private object BindSortControlsFingerprint : Fingerprint(
    definingClass = "Lcom/bandcamp/android/collection/view/PlayAllSortControls;",
    parameters = listOf("Landroid/content/Context;", "Lcom/bandcamp/android/collection/view/a\$b;"),
    returnType = "V",
    filters = listOf(methodCall(definingClass = MODEL_CONTROLLER, name = "o1")),
)

private object TrackEntryFingerprint : Fingerprint(
    definingClass = MODEL_CONTROLLER,
    name = "O0",
    parameters = listOf("J"),
    returnType = COLLECTION_ENTRY,
)

private object TrackIsCachedFingerprint : Fingerprint(
    definingClass = MODEL_CONTROLLER,
    name = "Q1",
    parameters = listOf("J"),
    returnType = "Z",
)

private object FetchCollectionEntriesFingerprint : Fingerprint(
    definingClass = MODEL_CONTROLLER,
    name = "r0",
    parameters = listOf("Lgb/f\$b;", "Ljava/util/List;"),
    returnType = "Ljava/util/Map;",
    filters = listOf(string("fetchCollectionEntries query")),
)

private object ShowDownloadsFingerprint : Fingerprint(
    definingClass = DOWNLOADS_SCREEN,
    name = "m4",
    parameters = listOf(),
    returnType = "V",
    filters = listOf(methodCall(definingClass = MODEL_CONTROLLER, name = "q1")),
)

/**
 * A count taken before the first sync has stored anything is cached as 0, which shows the "no music" screen until
 * a restart. Treating a cached 0 as not read yet (-1) makes the app count again.
 */
internal fun recountEmptyCollection() {
    val cachedCount = fieldOfType(COLLECTION_STORE, "I")
    CollectionCountFingerprint.method.before(
        """
            iget t0, p0, $cachedCount
            if-nez t0, :counted
            const/4 t0, -1
            iput t0, p0, $cachedCount
            :counted
            nop
        """,
    )
}

/**
 * The shuffle button on the Downloads bar only needs the number of downloads for its accessibility label, but
 * loaded them with a query that froze the main thread for seconds. The Downloads tab's cached list has them.
 */
internal fun countDownloadsFromCache() {
    BindSortControlsFingerprint.method.apply {
        redirect(
            singleCall(MODEL_CONTROLLER, "o1"),
            "$FIXES/DownloadsCount;->downloadedEntries($MODEL_CONTROLLER)Ljava/util/ArrayList;",
        )
    }
}

/**
 * Opening a playlist looks up its tracks in the collection one by one on the main thread, and froze it for seconds.
 * The concatenated key can't use the table's primary key, and the per-album count of uncached tracks covers the
 * whole library but is never read by this caller.
 */
internal fun lookUpCollectionItemsByKey() {
    val changed = replaceStrings(string(ITEM_KEY_MATCH, StringComparisonType.CONTAINS)) { _, _, old ->
        // A page URL lookup matches on the same key; it has no album count and is left as it is.
        if (ALBUM_CACHE_COLUMN !in old) return@replaceStrings null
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
internal fun lookUpSingleTracks() {
    TrackEntryFingerprint.method.before(
        """
            invoke-static { p0, p1, p2 }, $FIXES/TrackLookup;->entry(${MODEL_CONTROLLER}J)[Ljava/lang/Object;
            move-result-object t0
            if-eqz t0, :app
            const/4 t1, 0
            aget-object t0, t0, t1
            check-cast t0, $COLLECTION_ENTRY
            return-object t0
            :app
            nop
        """,
    )
    TrackIsCachedFingerprint.method.before(
        """
            invoke-static { p0, p1, p2 }, $FIXES/TrackLookup;->isCached(${MODEL_CONTROLLER}J)I
            move-result t0
            const/4 t1, 1
            if-ne t0, t1, :uncached
            return t1
            :uncached
            if-nez t0, :app
            return t0
            :app
            nop
        """,
    )
}

/**
 * The first listing of the collection, wishlist or downloads loads it from the database on the main thread.
 * Loading them in the background at launch fills the app's caches before those screens ask.
 */
internal fun preloadCollection() {
    AppCreateFingerprint.method.after("invoke-static {}, $FIXES/Preload;->start()V")
}

/**
 * The sync thread changes the cached collection while the main thread copies it to list it, which can crash. Every
 * version of that cache comes from this method, so returning a concurrent map covers it without locking.
 */
internal fun allowReadsDuringSync() {
    FetchCollectionEntriesFingerprint.method.after { map ->
        """
            invoke-static/range { v$map .. v$map }, $FIXES/CollectionMap;->threadSafe(Ljava/util/Map;)Ljava/util/Map;
            move-result-object v$map
        """
    }
}

/**
 * The Downloads tab replaces its list's adapter every time it is shown, which removes every row. The layout that
 * draws them again can be lost, leaving the tab blank until a restart.
 */
internal fun redrawBlankDownloads() {
    val views = fieldOfType(DOWNLOADS_SCREEN, DOWNLOADS_VIEWS)
    val list = fieldOfType(DOWNLOADS_VIEWS, RECYCLER_VIEW)
    ShowDownloadsFingerprint.method.cloneParameters().after(
        """
            iget-object t0, p0, $views
            if-eqz t0, :done
            iget-object t0, t0, $list
            invoke-static { t0 }, $FIXES/DownloadsList;->redrawIfBlank(Landroid/view/ViewGroup;)V
            :done
            nop
        """,
    )
}

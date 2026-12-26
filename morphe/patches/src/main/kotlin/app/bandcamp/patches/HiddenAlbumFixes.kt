package app.bandcamp.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.StringComparisonType
import app.morphe.patcher.methodCall
import app.morphe.patcher.string
import app.morphe.patcher.util.cloneParameters

private const val MODEL_CONTROLLER = "Lcom/bandcamp/fanapp/model/ModelController;"
private const val SORT = "Lia/b;"
private const val DATABASE = "Lgb/f\$b;"
private const val COLLECTION_ITEM = "Lcom/bandcamp/fanapp/collection/data/CollectionItem;"

private object CollectionIdsFingerprint : Fingerprint(
    definingClass = MODEL_CONTROLLER,
    name = "l1",
    parameters = listOf(SORT),
    returnType = "Ljava/util/List;",
    filters = listOf(methodCall(name = "getCollectionID")),
)

private object CollectionItemsFingerprint : Fingerprint(
    definingClass = MODEL_CONTROLLER,
    name = "n1",
    parameters = listOf(SORT),
    returnType = "Ljava/util/ArrayList;",
    filters = listOf(methodCall(name = "L0")),
)

// The only two writers of collection_items.hidden: the sync, and hiding or unhiding on the album page.
private object StoreCollectionItemFingerprint : Fingerprint(
    parameters = listOf(DATABASE, COLLECTION_ITEM),
    returnType = "Z",
    filters = listOf(string("INSERT OR REPLACE INTO collection_items (", StringComparisonType.STARTS_WITH)),
)

private object WriteHiddenFingerprint : Fingerprint(
    parameters = listOf(DATABASE, "Lgb/f\$d;"),
    returnType = "V",
    filters = listOf(string("UPDATE collection_items SET hidden = ? WHERE tralbum_type = ? AND tralbum_id = ?")),
)

/** Replaces the returned listing with [filter]'s, if the setting is on at the time of the call. */
private fun filterWhenHiding(listing: Int, filter: String, type: String) =
    """
        invoke-static {}, $FIXES/Gates;->hideHiddenItems()Z
        move-result t0
        if-eqz t0, :all
        invoke-static/range { v$listing .. v$listing }, $FIXES/HiddenAlbums;->$filter($type)$type
        move-result-object v$listing
        :all
        nop
    """

// Only the listings: the map behind them also decides whether an album is owned.
internal fun hideHiddenAlbums() {
    CollectionIdsFingerprint.method.after { filterWhenHiding(it, "visibleIds", "Ljava/util/List;") }
    CollectionItemsFingerprint.method.after { filterWhenHiding(it, "visibleItems", "Ljava/util/ArrayList;") }

    // The hidden ids are kept in memory, so every write has to be noted. Whether or not the setting is on, because
    // it can be turned on at any time and the ids must be current by then.
    StoreCollectionItemFingerprint.method.cloneParameters().after { stored ->
        """
            if-eqz v$stored, :failed
            invoke-static { p1 }, $FIXES/HiddenAlbums;->recordItem(Ljava/lang/Object;)V
            :failed
            nop
        """
    }

    val write = WriteHiddenFingerprint.method
    val owner = write.definingClass
    val type = fieldOfType(owner, "Ljava/lang/String;")
    val id = fieldOfType(owner, "J")
    val hidden = fieldOfType(owner, "Z")
    write.cloneParameters().after(
        """
            iget-object t0, p0, $type
            iget-wide t1, p0, $id
            iget-boolean t3, p0, $hidden
            invoke-static { t0, t1, t2, t3 }, $FIXES/HiddenAlbums;->recordHidden(Ljava/lang/String;JZ)V
        """,
    )
}

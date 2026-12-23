package app.bandcamp.patches

import app.bandcamp.fixes.bindings.HiddenAlbums
import app.bandcamp.settings.BandcampSettings
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.settings.gate

private val modelController = klass("com.bandcamp.fanapp.model.ModelController")

private val collectionIds = method("collectionIds") {
    inClass(modelController)
    name("l1")
    params("Lia/b;")
    returns("Ljava/util/List;")
    calls { name("getCollectionID") }
}

private val collectionItems = method("collectionItems") {
    inClass(modelController)
    name("n1")
    params("Lia/b;")
    returns("Ljava/util/ArrayList;")
    calls { name("L0") }
}

// The only two writers of collection_items.hidden: the sync, and hiding or unhiding on the album page.
private val storeCollectionItem = method("storeCollectionItem") {
    stringsStartingWith("INSERT OR REPLACE INTO collection_items (")
    params("gb.f\$b", "com.bandcamp.fanapp.collection.data.CollectionItem")
    returns(Type.Boolean)
}

private val writeHidden = method("writeHidden") {
    strings("UPDATE collection_items SET hidden = ? WHERE tralbum_type = ? AND tralbum_id = ?")
    params("gb.f\$b", "gb.f\$d")
    returns(Type.Void)
}

private val writtenHidden = writeHidden.field { type(Type.Boolean) }
private val writtenType = writeHidden.field { type("Ljava/lang/String;") }
private val writtenId = writeHidden.field { type(Type.Long) }

// Only the listings: the map behind them also decides whether an album is owned.
internal fun PatchRuntime.hideHiddenAlbums() {
    gate(BandcampSettings.hideHiddenItems) {
        collectionIds.after { returnValue(call(HiddenAlbums.visibleIds, result)) }
        collectionItems.after { returnValue(call(HiddenAlbums.visibleItems, result)) }
    }
    // The hidden ids are kept in memory, so every write has to be noted. Outside the gate, because the setting
    // can be turned on at any time and the ids must be current by then.
    storeCollectionItem.after { whenTrue(result) { call(HiddenAlbums.recordItem, param(1)) } }
    writeHidden.after {
        call(
            HiddenAlbums.recordHidden,
            thisObject.field(writtenType),
            thisObject.field(writtenId),
            thisObject.field(writtenHidden),
        )
    }
}

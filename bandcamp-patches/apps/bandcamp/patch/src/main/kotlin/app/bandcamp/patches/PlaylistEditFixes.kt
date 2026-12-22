package app.bandcamp.patches

import app.bandcamp.fixes.bindings.PlaylistEdit
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.method
import app.reseam.patch.points
import app.reseam.patch.redirectTo

private const val PLAYLIST = "Lcom/bandcamp/fanapp/playlist/data/Playlist;"

private val setTrackNumber = method("setTrackNumber") {
    strings("%d.")
    params(Type.Int)
    returns(Type.Void)
    calls {
        owner("Landroid/widget/TextView;")
        name("setText")
    }
}

private val onTrackDragged = method("onTrackDragged") {
    params(Type.Int, Type.Int)
    returns(Type.Void)
    calls {
        owner("Ljava/util/Collections;")
        name("swap")
    }
    calls {
        owner(PLAYLIST)
        name("getTrackArtIDs")
    }
}

internal fun PatchRuntime.lightenPlaylistEditing() {
    setTrackNumber
        .points("setText") {
            invokeVirtual {
                owner("Landroid/widget/TextView;")
                name("setText")
            }
        }.single()
        .redirectTo(PlaylistEdit.setTextIfChanged)

    // Only these two calls change; the unsaved-changes callback and row notifications stay the app's.
    val swap = onTrackDragged.points("swap") {
        invokeStatic {
            owner("Ljava/util/Collections;")
            name("swap")
        }
    }.single()
    val compareArt = onTrackDragged.points("compareArt") {
        invokeInterface {
            owner("Ljava/util/List;")
            name("equals")
        }
    }.single()
    swap.redirectTo(PlaylistEdit.moveTrack)
    compareArt.redirectTo(PlaylistEdit.sameCoverArt)
}

package app.bandcamp.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall
import app.morphe.patcher.string

private const val PLAYLIST = "Lcom/bandcamp/fanapp/playlist/data/Playlist;"
private const val TEXT_VIEW = "Landroid/widget/TextView;"
private const val COLLECTIONS = "Ljava/util/Collections;"
private const val LIST = "Ljava/util/List;"

private object SetTrackNumberFingerprint : Fingerprint(
    parameters = listOf("I"),
    returnType = "V",
    filters = listOf(
        string("%d."),
        methodCall(definingClass = TEXT_VIEW, name = "setText"),
    ),
)

private object TrackDraggedFingerprint : Fingerprint(
    parameters = listOf("I", "I"),
    returnType = "V",
    filters = listOf(
        methodCall(definingClass = PLAYLIST, name = "getTrackArtIDs"),
        methodCall(definingClass = COLLECTIONS, name = "swap"),
    ),
)

internal fun lightenPlaylistEditing() {
    SetTrackNumberFingerprint.method.apply {
        redirect(
            singleCall(TEXT_VIEW, "setText"),
            "$FIXES/PlaylistEdit;->setTextIfChanged(${TEXT_VIEW}Ljava/lang/CharSequence;)V",
        )
    }

    // Only these two calls change; the unsaved-changes callback and row notifications stay the app's.
    TrackDraggedFingerprint.method.apply {
        redirect(singleCall(COLLECTIONS, "swap"), "$FIXES/PlaylistEdit;->moveTrack(${LIST}II)V")
        redirect(singleCall(LIST, "equals"), "$FIXES/PlaylistEdit;->sameCoverArt(${LIST}Ljava/lang/Object;)Z")
    }
}

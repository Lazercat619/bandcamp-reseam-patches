package app.bandcamp.patches

import app.reseam.patch.invoke
import app.reseam.patch.patch

val bandcampFixes = patch(BandcampPatchStrings.bandcampFixes) {
    description(BandcampPatchStrings.bandcampFixesDescription)
    // The targets use obfuscated names, which only hold for this build.
    compatibleWith("com.bandcamp.android"("3.3.6", 220489))
    enabledByDefault(true)

    execute {
        enlargeDefaultCrop()
        showImageUploadError()
        enlargeSmallCovers()
        keepInboxPosition()
        keepArtistMessagesPosition()
        lightenPlaylistEditing()
        hideHiddenAlbums()
        recountEmptyCollection()
        countDownloadsFromCache()
        lookUpCollectionItemsByKey()
        lookUpSingleTracks()
        preloadCollection()
        stopFalseFollowBroadcasts()
        stopFalseArtistBroadcasts()
        readFollowStatesFromFollowers()
        skipForeignToolbar()
        keepProfileBackArrow()
        keepMainScreen()
        addDarkMode()
    }
}

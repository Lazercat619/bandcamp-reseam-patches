package app.bandcamp.patches

import app.bandcamp.settings.BandcampSettings
import app.bandcamp.settings.BandcampStrings
import app.reseam.patch.invoke
import app.reseam.patch.patch
import app.reseam.patch.settings.section

val bandcampFixes = patch(BandcampPatchStrings.bandcampFixes) {
    description(BandcampPatchStrings.bandcampFixesDescription)
    // The targets use obfuscated names, which only hold for this build.
    compatibleWith("com.bandcamp.android"("3.3.6", 220489))
    enabledByDefault(true)
    settings(
        bandcampSettingsHost,
        section(BandcampStrings.sectionAppearance, BandcampSettings.darkMode),
        section(BandcampStrings.sectionCollection, BandcampSettings.hideHiddenItems),
        section(BandcampStrings.sectionLinks, BandcampSettings.openLinks),
        section(BandcampStrings.sectionPlayback, BandcampSettings.gaplessPlayback),
    )

    execute {
        enlargeDefaultCrop()
        showImageUploadError()
        enlargeSmallCovers()
        keepInboxPosition()
        keepArtistMessagesPosition()
        swipeBetweenMessages()
        lightenPlaylistEditing()
        hideHiddenAlbums()
        recountEmptyCollection()
        countDownloadsFromCache()
        lookUpCollectionItemsByKey()
        lookUpSingleTracks()
        preloadCollection()
        allowReadsDuringSync()
        redrawBlankDownloads()
        repairBlankPages()
        stopFalseFollowBroadcasts()
        stopFalseArtistBroadcasts()
        readFollowStatesFromFollowers()
        skipForeignToolbar()
        keepProfileBackArrow()
        explainEmptyProfiles()
        keepMainScreen()
        useOneMainScreen()
        addDarkMode()
        darkenPlaylistStatusIcons()
        saveNotificationSettings()
        openMusicLinks()
        playWithoutGaps()
    }
}

package app.bandcamp.patches

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.patch

private val BANDCAMP = Compatibility(
    name = "Bandcamp",
    packageName = "com.bandcamp.android",
    apkFileType = ApkFileType.APK,
    // The targets use obfuscated names, which only hold for this build.
    targets = listOf(AppTarget(version = "3.3.6", versionCode = 220489, minSdk = 24)),
)

@Suppress("unused")
val bandcampFixes = patch(
    name = "Bandcamp fixes",
    description = "Adds support for dark mode UI, gapless playback, opening Bandcamp links in this app, faster " +
        "collection and playlist loading, and misc bugfixes",
    default = true,
) {
    compatibleWith(BANDCAMP)
    extendWith("extensions/fixes.mpe")

    execute {
        addPatchSettings()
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

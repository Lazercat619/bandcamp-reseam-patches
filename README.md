# Bandcamp patches for Reseam

[![Add to Reseam](.github/assets/add-to-reseam.svg)](https://reseam.app/add/?url=https%3A%2F%2Fgithub.com%2FLazercat619%2Fbandcamp-reseam-patches)

Bug fixes and dark mode for the Bandcamp Android app, as a patch for [Reseam](https://reseam.app).

Works with **Bandcamp 3.3.6 (220489)** only. This is an unofficial project, not affiliated with or endorsed by Bandcamp. It contains no Bandcamp app: you patch your own copy.

## What it fixes

**Faster loading**, most noticeable with a large collection:

- Opening a playlist no longer freezes the app. A 38-track playlist froze for about 3 seconds before.
- The collection, wishlist and downloads no longer wait for the app to reload every track in your library.
- Going back to the collection and opening the Playlists tab no longer freeze.

**Playlists**

- The crop box for a playlist image starts at full size, so fewer images are rejected as too small.
- A failed image upload shows the real reason instead of "Couldn't process this image".
- Reordering tracks does less work.

**Gapless playback** of music you own, in albums and playlists: the next track is loaded ahead, so it starts without a pause. There can still be a short pause after you change the queue or turn on shuffle. Music you don't own plays as before.

**Messages and collection**

- Message lists keep their place when you go back, instead of jumping to the top. They no longer refresh when you return to them: pull down to refresh.
- Albums you have hidden are left out of your collection. You can still find them with search, or turn this off in the settings.
- The collection can no longer crash from being read while it syncs, which was likeliest with a very large one.
- "You haven't bought any music" no longer appears by mistake after logging in.

**Profiles and navigation**

- Fan profiles no longer send a flood of repeated requests.
- The back arrow, links in the app and the Search tab work reliably.
- Pages that come up blank after starting the app, such as Home, are drawn again.
- A fan with no public collection or wishlist gets a short message instead of an empty page.

**Links** to albums and tracks on `bandcamp.com` open in the app instead of the browser. A track from an album you own opens your copy of the album. On Android 12 or newer, allow them first: in Android's settings, open Apps > Bandcamp > Open by default > Add link and tick `*.bandcamp.com`. Check it again after each update, which can turn it off.

**Dark mode** that follows your phone's dark theme. Needs Android 10 or newer.

**Settings:** "Patch settings", below "Bandcamp app help" in the app's settings, has switches for dark mode, hidden items, opening album, track and playlist links in the app, and gapless playback. All are on by default.

Tested on a Pixel 3 with Android 12 and a Pixel 7 with Android 17. The sync crash fix has only been tried on the Pixel 7.

## Patches

<!-- patches:start -->

### `com.bandcamp.android` 3.3.6

| Patch | What it does |
|---|---|
| Bandcamp fixes | Dark mode support, fix playlist thumbnail upload errors, faster loading of collection, wishlist and downloads, faster playlist editor performance, community message lists remember their scroll position, fewer errors when browsing other fans' profiles, gapless playback of music you own, links to albums and tracks open in the app (on Android 12 and later, allow them in Android's settings for the app, under Open by default). |

<!-- patches:end -->

## Install

> [!WARNING]
> A patched app is signed with a different key, so you have to uninstall the official Bandcamp app first. That removes your downloads and logs you out. Save any playlist edits before you start.

1. Get Bandcamp 3.3.6 (220489) as an APK.
2. Open [Add to Reseam](https://reseam.app/add/?url=https%3A%2F%2Fgithub.com%2FLazercat619%2Fbandcamp-reseam-patches) on your phone. Reseam Manager shows the signing key before it adds the patches. It should be:

   ```text
   b34f54c8b030d25fcc4eb39944e6540f106b8e3d826a3244a976f44ed179b958
   ```

3. Patch the APK with "Bandcamp fixes" enabled, uninstall the official app, and install the patched one.

The Play Store can't update a patched app. Google sign-in may not work; it has not been tested. The patch changes the app's manifest, so Reseam leaves it out of mount builds for rooted phones.

### With the command line

Download the `.reseam` file from [Releases](https://github.com/Lazercat619/bandcamp-reseam-patches/releases), then:

```shell
reseam patch bandcamp.apk \
  --bundle bandcamp-patches.reseam \
  --trust b34f54c8b030d25fcc4eb39944e6540f106b8e3d826a3244a976f44ed179b958 \
  --enable "Bandcamp fixes" \
  --output bandcamp-patched.apk
```

## Build

You need JDK 17, the Android SDK (`ANDROID_HOME`), the `reseam` CLI 1.6.2 (on `PATH` or in `RESEAM_BIN`) and your own signing key from `reseam bundle keygen`.

```shell
cd bandcamp-patches
./gradlew bundle
```

The bundle is written to `bandcamp-patches/build/reseam/`. Comments in the [patch sources](bandcamp-patches/apps/bandcamp/patch/src/main/kotlin/app/bandcamp/patches) explain each fix.

## Release

For maintainers. The [release workflow](.github/workflows/release.yml) builds, signs and publishes a release for every `v*` tag.

1. Once: add the signing key, encoded with `base64 -w0`, as the repository secret `BUNDLE_SIGNING_KEY_B64`.
2. To test the setup, run the workflow by hand from the Actions tab. It builds and signs without publishing.
3. Push a tag on `main`: `git tag v0.1.0 && git push origin v0.1.0`.

## License

[AGPL-3.0-or-later](LICENSE)

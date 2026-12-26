# Bandcamp patches for Reseam

[![Add to Reseam](.github/assets/add-to-reseam.svg)](https://reseam.app/add/?url=https%3A%2F%2Fgithub.com%2FLazercat619%2Fbandcamp-reseam-patches)

Bug fixes and UI improvements for the Bandcamp Android app, as a patch for [Reseam](https://reseam.app).

Works with **Bandcamp 3.3.6 (220489)** only. This is an unofficial project, so its not affiliated with or endorsed by Bandcamp.

## What it fixes

**Faster loading**, most noticeable with a large collection:

- Opening very large playlists no longer freezes the app.
- The collection, wishlist and downloads no longer wait for the app to reload every track in your library.

**Playlists**
- Fixes the generic error message that appeared when trying to set a thumbnail image on your playlists.
- If the uploaded image was too small to be processed, it wil be automatically re-scaled.

**Gapless playback** 
- In owned albums and playlists the next track is loaded ahead so it starts without a pause. Music you don't own plays as before.

**Community Messages**
- Message lists keep their place when you go back, instead of jumping to the top. They no longer refresh when you return to them: pull down to refresh.

**User Collection**
- Albums you have hidden are not displayed in your collection. You can still find them with search, or turn this off in the settings.

**Profiles and navigation**
- Fan profiles no longer send a flood of repeated requests which sometimes caused a "Failed to load user profile" error.
- A fan with no public collection or wishlist gets a short message instead of an empty page.

**Open Bandcamp Links in this app** 
- Links to albums and tracks on Bandcamp open in the app instead of the browser.

**Dark mode** 
- This app now follows your phone's dark theme. Needs Android 10 or newer.

**Patch Settings** 
-Below "Bandcamp app help" in the app's settings, has switches for dark mode, hidden items, opening album, track and playlist links in the app, and gapless playback. All are on by default.

Tested on a Pixel 3 with Android 12 and a Pixel 7 with Android 17. 

## Patches

<!-- patches:start -->

### `com.bandcamp.android` 3.3.6

| Patch | What it does |
|---|---|
| Bandcamp fixes | Adds support for dark mode UI, gapless playback, opening Bandcamp links in this app, faster collection and playlist loading, and misc bugfixes |

<!-- patches:end -->

## Installation

> [!WARNING]
> A patched app is signed with a different key, so you have to uninstall the official Bandcamp app first. That removes your downloads and logs you out.

1. Uninstall the official Bandcamp app.
2. Install Reseam Manager on your Android phone: https://reseam.app/download/
3. In Reseam Manager, click the gear icon in the lower left corner, then on "Patch sources", then on "Add patch source".
4. Add this link as a patch source: "https://github.com/Lazercat619/bandcamp-reseam-patches"
5. In the Reseam manager home screen, scroll down and select Bandcamp, click on "Patch" button to install the patched version.
6. In the "Open links in Bandcamp?" prompt, click "Open settings" then on "Add link" and click the two checkboxes that appear.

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
   Add the key for the Morphe bundle, `morphe-signing.key` from `./gradlew :patches:generateSigningKey` in `morphe/`, as `MORPHE_SIGNING_KEY`. Its public half is `morphe/morphe-signing.pub`.
2. To test the setup, run the workflow by hand from the Actions tab. It builds and signs without publishing.
3. Push a tag on `main`: `git tag v0.1.0 && git push origin v0.1.0`.

## License

[AGPL-3.0-or-later](LICENSE)

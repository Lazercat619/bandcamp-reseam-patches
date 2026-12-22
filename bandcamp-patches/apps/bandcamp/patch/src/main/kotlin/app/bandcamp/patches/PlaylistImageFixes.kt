package app.bandcamp.patches

import app.bandcamp.fixes.bindings.PlaylistCover
import app.bandcamp.fixes.bindings.UploadError
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.field
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.points
import app.reseam.patch.redirectTo

private const val CROP_OPTIONS = "Lnc/o;"

// The profile image picker (q8.b.o) loads the same string but takes another parameter list.
private val showPlaylistImageCropper = method("showPlaylistImageCropper") {
    strings("Presenting fragment must provide image cropper")
    params("android.net.Uri")
    returns(Type.Void)
}

private val initialCropPadding = klass(CROP_OPTIONS).field("G")

private val onImageUploadFailed = method("onImageUploadFailed") {
    strings("Playlist image upload failed:")
    params("java.lang.Throwable")
    returns(Type.Void)
}

// The playlist picker's upload step (y7.m.i), the only method that takes the cropped image's Uri and uploads it.
private val uploadPlaylistImage = method("uploadPlaylistImage") {
    params("android.net.Uri")
    returns(Type.Void)
    calls {
        owner("Loa/b;")
        name("j")
        params("Ljava/lang/Object;", "Loa/b\$l;")
    }
}

internal fun PatchRuntime.enlargeDefaultCrop() {
    check(initialCropPadding.type == "F") { "$CROP_OPTIONS G is no longer the crop padding ratio" }

    showPlaylistImageCropper
        .points("newCropOptions") {
            invokeDirect {
                owner(CROP_OPTIONS)
                name("<init>")
            }
        }.single()
        .captureArgumentAs("options", 0)
        .after { capture("options").set(initialCropPadding, float(0f)) }
}

internal fun PatchRuntime.showImageUploadError() {
    onImageUploadFailed
        .points("getMessage") {
            invokeVirtual {
                owner("Ljava/lang/Throwable;")
                name("getMessage")
            }
        }.single()
        .redirectTo(UploadError.errorCode)
}

internal fun PatchRuntime.enlargeSmallCovers() {
    uploadPlaylistImage
        .points("uploadCover") {
            invokeVirtual {
                owner("Loa/b;")
                name("j")
            }
        }.single()
        .captureArgumentAs("cover", 1)
        .before { capture("cover").assign(call(PlaylistCover.enlarge, capture("cover"))) }
}

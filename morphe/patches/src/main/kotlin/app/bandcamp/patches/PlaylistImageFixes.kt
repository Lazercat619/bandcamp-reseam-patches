package app.bandcamp.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.methodCall
import app.morphe.patcher.patch.classDefBy
import app.morphe.patcher.string

private const val CROP_OPTIONS = "Lnc/o;"
private const val UPLOADER = "Loa/b;"

// The profile image picker (q8.b.o) loads the same string but takes another parameter list.
private object ShowPlaylistImageCropperFingerprint : Fingerprint(
    parameters = listOf("Landroid/net/Uri;"),
    returnType = "V",
    filters = listOf(string("Presenting fragment must provide image cropper")),
)

private object ImageUploadFailedFingerprint : Fingerprint(
    parameters = listOf("Ljava/lang/Throwable;"),
    returnType = "V",
    filters = listOf(string("Playlist image upload failed:")),
)

// The playlist picker's upload step (y7.m.i), the only method that takes the cropped image's Uri and uploads it.
private object UploadPlaylistImageFingerprint : Fingerprint(
    parameters = listOf("Landroid/net/Uri;"),
    returnType = "V",
    filters = listOf(
        methodCall(definingClass = UPLOADER, name = "j", parameters = listOf("Ljava/lang/Object;", "Loa/b\$l;")),
    ),
)

internal fun enlargeDefaultCrop() {
    check(classDefBy(CROP_OPTIONS).instanceFields.any { it.name == "G" && it.type == "F" }) {
        "$CROP_OPTIONS G is no longer the crop padding ratio"
    }

    ShowPlaylistImageCropperFingerprint.method.apply {
        val newOptions = singleCall(CROP_OPTIONS, "<init>")
        val options = callRegisters(newOptions).first()
        addInstructions(
            newOptions + 1,
            """
                const/4 t0, 0x0
                iput t0, v$options, $CROP_OPTIONS->G:F
            """,
        )
    }
}

internal fun showImageUploadError() {
    ImageUploadFailedFingerprint.method.apply {
        redirect(
            singleCall("Ljava/lang/Throwable;", "getMessage"),
            "$FIXES/UploadError;->errorCode(Ljava/lang/Throwable;)Ljava/lang/String;",
        )
    }
}

internal fun enlargeSmallCovers() {
    UploadPlaylistImageFingerprint.method.apply {
        val upload = singleCall(UPLOADER, "j")
        val cover = callRegisters(upload)[1]
        addInstructions(
            upload,
            """
                invoke-static/range { v$cover .. v$cover }, $FIXES/PlaylistCover;->enlarge(Ljava/lang/Object;)Ljava/lang/Object;
                move-result-object v$cover
            """,
        )
    }
}

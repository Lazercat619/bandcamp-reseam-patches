@file:JvmName("UploadError")

package app.bandcamp.fixes

import app.reseam.runtime.Export
import com.bandcamp.shared.network.exception.GsonErrorResponseException
import com.bandcamp.shared.network.exception.ResponseCodeException

/** Stands in for `getMessage()`: the server's error code can be a validation error, which the message leaves out. */
@Export
fun errorCode(error: Throwable): String? {
    val message = error.message
    return try {
        val response = when (error) {
            is GsonErrorResponseException -> error.c()
            is ResponseCodeException -> error.b()
            else -> null
        }
        response?.firstValidationError ?: message
    } catch (failure: Throwable) {
        logFailure("Reading the upload error", failure)
        message
    }
}

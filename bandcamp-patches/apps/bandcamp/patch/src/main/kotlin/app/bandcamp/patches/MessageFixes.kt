package app.bandcamp.patches

import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.before
import app.reseam.patch.method
import app.reseam.patch.points

private const val STORY_GROUP = "Lcom/bandcamp/fanapp/home/data/StoryGroup;"
private const val PROMISE = "Lcom/bandcamp/android/util/Promise;"

private val onInboxResume = method("onInboxResume") {
    strings("messages")
    params()
    returns(Type.Void)
    calls {
        name("S")
        params(STORY_GROUP)
        returns(PROMISE)
    }
}

// The success callback of opening a message, i7.k$b. Its only work is the event that reloads an artist's list.
private val onMessageOpened = method("onMessageOpened") {
    params("com.bandcamp.fanapp.messaging.data.DeprecatedMessageDetails")
    returns(Type.Void)
    calls {
        owner("Ll7/h;")
        name("<init>")
    }
}

/** Drops the refresh on resume, which replaced the loaded pages with the first one. */
internal fun PatchRuntime.keepInboxPosition() {
    onInboxResume
        .points("refreshMessages") {
            invokeVirtual {
                name("S")
                params(STORY_GROUP)
            }
        }.single()
        .before { returnVoid() }
}

internal fun PatchRuntime.keepArtistMessagesPosition() {
    onMessageOpened.before { returnVoid() }
}

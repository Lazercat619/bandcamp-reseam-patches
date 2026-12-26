package app.bandcamp.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.methodCall
import app.morphe.patcher.string

private const val STORY_GROUP = "Lcom/bandcamp/fanapp/home/data/StoryGroup;"
private const val PROMISE = "Lcom/bandcamp/android/util/Promise;"

private object InboxResumeFingerprint : Fingerprint(
    parameters = listOf(),
    returnType = "V",
    filters = listOf(
        string("messages"),
        methodCall(name = "S", parameters = listOf(STORY_GROUP), returnType = PROMISE),
    ),
)

// The success callback of opening a message, i7.k$b. Its only work is the event that reloads an artist's list.
private object MessageOpenedFingerprint : Fingerprint(
    parameters = listOf("Lcom/bandcamp/fanapp/messaging/data/DeprecatedMessageDetails;"),
    returnType = "V",
    filters = listOf(methodCall(definingClass = "Ll7/h;", name = "<init>")),
)

/** Drops the refresh on resume, which replaced the loaded pages with the first one. */
internal fun keepInboxPosition() {
    // Returns right before the call that refreshes the messages.
    InboxResumeFingerprint.let {
        it.method.addInstructions(it.instructionMatches.last().index, "return-void")
    }
}

internal fun keepArtistMessagesPosition() {
    MessageOpenedFingerprint.method.before("return-void")
}

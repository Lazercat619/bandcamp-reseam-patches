package app.bandcamp.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.util.cloneParameters

private const val SWIPE = "$FIXES/MessageSwipe;"

private val CREATE_VIEW_PARAMETERS =
    listOf("Landroid/view/LayoutInflater;", "Landroid/view/ViewGroup;", "Landroid/os/Bundle;")

private object CreateArtistMessagesFingerprint : Fingerprint(
    definingClass = "Li7/e;",
    name = "f2",
    parameters = CREATE_VIEW_PARAMETERS,
    returnType = "Landroid/view/View;",
)

private object CreateDirectMessageFingerprint : Fingerprint(
    definingClass = "Li7/j;",
    name = "f2",
    parameters = CREATE_VIEW_PARAMETERS,
    returnType = "Landroid/view/View;",
)

private object OpenInboxRowFingerprint : Fingerprint(
    definingClass = "Lg7/p;",
    name = "g0",
    parameters = listOf(),
    returnType = "V",
)

// Fragment.onCreateAnimation(transit, enter, nextAnim).
private object CreateAnimationFingerprint : Fingerprint(
    definingClass = "Landroidx/fragment/app/Fragment;",
    name = "c2",
    parameters = listOf("I", "Z", "I"),
    returnType = "Landroid/view/animation/Animation;",
)

private const val PROMISE = "Lcom/bandcamp/android/util/Promise;"

// The messaging API's request for a page of an artist's messages.
private object FetchArtistMessagesFingerprint : Fingerprint(
    definingClass = "Lj7/c;",
    name = "f",
    parameters = listOf("J", "Lcom/bandcamp/shared/data/MessageToken;", "J", "Ljava/lang/String;"),
    returnType = PROMISE,
)

/** A horizontal swipe on a message opens the previous or next one in the inbox. */
internal fun swipeBetweenMessages() {
    OpenInboxRowFingerprint.method.before("invoke-static { p0 }, $SWIPE->rememberOpened(Lg7/p;)V")
    listOf(CreateArtistMessagesFingerprint, CreateDirectMessageFingerprint).forEach {
        it.method.cloneParameters().after { view ->
            "invoke-static { p0, v$view }, $SWIPE->watchSwipes(Ls8/d;Landroid/view/View;)V"
        }
    }
    CreateAnimationFingerprint.method.before(
        """
            invoke-static { p0, p2 }, $SWIPE->swipeAnimation(Ljava/lang/Object;Z)Landroid/view/animation/Animation;
            move-result-object t0
            if-eqz t0, :app
            return-object t0
            :app
            nop
        """,
    )
    // p1 and p4 are longs, which take two registers each.
    FetchArtistMessagesFingerprint.method.before(
        """
            invoke-static/range { p0 .. p6 }, $FIXES/MessagePreload;->takePreload(Ljava/lang/Object;JLjava/lang/Object;JLjava/lang/String;)$PROMISE
            move-result-object t0
            if-eqz t0, :app
            return-object t0
            :app
            nop
        """,
    )
}

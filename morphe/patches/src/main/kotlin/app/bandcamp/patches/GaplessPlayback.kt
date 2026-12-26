package app.bandcamp.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall

private const val PLAYER = "Lw7/u;"
private const val TRACK = "Lw7/v;"
private const val EXO_PLAYER = "Ll2/j0;"
private const val SOURCE = "Ls2/p;"
private const val LOOP_STATE = "Lcom/bandcamp/fanapp/player/a\$c;"

// Sets the track's source on ExoPlayer and prepares it: for starting, advancing and swapping sources.
private object StartSourceFingerprint : Fingerprint(
    definingClass = PLAYER,
    name = "t0",
    parameters = listOf(TRACK),
    returnType = "V",
    filters = listOf(methodCall(definingClass = EXO_PLAYER, name = "b")),
)

private object QueueUpdatedFingerprint : Fingerprint(
    definingClass = PLAYER,
    name = "queueUpdated",
    parameters = listOf(),
    returnType = "V",
)

private object LoopChangedFingerprint : Fingerprint(
    definingClass = PLAYER,
    name = "setLoop",
    parameters = listOf(LOOP_STATE),
    returnType = "V",
)

private object PlayerErrorFingerprint : Fingerprint(
    definingClass = PLAYER,
    name = "g0",
    parameters = listOf("Landroidx/media3/common/PlaybackException;"),
    returnType = "V",
)

/** The app builds the next track only after one ends. This hands the player the following owned tracks too. */
internal fun playWithoutGaps() {
    StartSourceFingerprint.method.apply {
        before("invoke-static { p0, p1 }, $FIXES/Gapless;->beginTrack($PLAYER$TRACK)V")
        redirect(singleCall(EXO_PLAYER, "b"), "$FIXES/Gapless;->setSources($EXO_PLAYER$SOURCE)V")
    }
    QueueUpdatedFingerprint.method.before("invoke-static { p0 }, $FIXES/Gapless;->queueChanged($PLAYER)V")
    LoopChangedFingerprint.method.before("invoke-static { p0, p1 }, $FIXES/Gapless;->loopChanged($PLAYER$LOOP_STATE)V")
    PlayerErrorFingerprint.method.before(
        """
            invoke-static { p0 }, $FIXES/Gapless;->handledError($PLAYER)Z
            move-result t0
            if-eqz t0, :app
            return-void
            :app
            nop
        """,
    )
}

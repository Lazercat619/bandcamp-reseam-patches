package app.bandcamp.patches

import app.morphe.patcher.Fingerprint

private const val FOLLOW_CONTROLLER = "Ly6/m;"
private const val ARTIST_FOLLOW_CONTROLLER = "Lk6/h;"
private const val SPARSE_ARRAY = "Lv/h;"
private const val FAN_FOLLOWERS = "Lcom/bandcamp/fanapp/fan/data/FanFollowers;"

private object StoreFollowStateFingerprint : Fingerprint(
    definingClass = FOLLOW_CONTROLLER,
    name = "h",
    parameters = listOf("J", "Z"),
    returnType = "V",
)

private object StoreArtistFollowStateFingerprint : Fingerprint(
    definingClass = ARTIST_FOLLOW_CONTROLLER,
    name = "j",
    parameters = listOf("J", "Z"),
    returnType = "V",
)

private object ShowFollowersFingerprint : Fingerprint(
    definingClass = "Ly6/p;",
    name = "Z3",
    parameters = listOf(FAN_FOLLOWERS),
    returnType = "V",
)

/** Runs the app's method only if the state the extension [note]s is a change to a known one. */
private fun returnUnlessChanged(lock: String, states: String, note: String, statesType: String) =
    """
        iget-object t0, p0, $lock
        iget-object t1, p0, $states
        invoke-static { t0, t1, p1, p2, p3 }, $FIXES/FollowStates;->$note(Ljava/lang/Object;${statesType}JZ)Z
        move-result t0
        if-nez t0, :changed
        return-void
        :changed
        nop
    """

/**
 * The app broadcasts a follow change every time it loads a follow state, which empties the profile cache and makes
 * every follow button ask the server again. Only a state that was known and is now different has changed.
 */
internal fun stopFalseFollowBroadcasts() {
    val lock = fieldOfType(FOLLOW_CONTROLLER, "Ljava/lang/Object;")
    val states = fieldOfType(FOLLOW_CONTROLLER, "Ljava/util/Map;")
    StoreFollowStateFingerprint.method.before(returnUnlessChanged(lock, states, "noteState", "Ljava/util/Map;"))
}

/** The same as [stopFalseFollowBroadcasts] for artists, where the broadcast empties the profile cache. */
internal fun stopFalseArtistBroadcasts() {
    val lock = fieldOfType(ARTIST_FOLLOW_CONTROLLER, "Ljava/lang/Object;")
    val states = fieldOfType(ARTIST_FOLLOW_CONTROLLER, SPARSE_ARRAY)
    StoreArtistFollowStateFingerprint.method.before(
        returnUnlessChanged(lock, states, "noteArtistState", SPARSE_ARRAY),
    )
}

/**
 * The followers list says which of its fans are followed, but the app drops that and asks the server for each
 * one's profile. The following list already hands its states to the follow controller.
 */
internal fun readFollowStatesFromFollowers() {
    ShowFollowersFingerprint.method.before(
        "invoke-static { p1 }, $FIXES/FollowStates;->seedFollowers($FAN_FOLLOWERS)V",
    )
}

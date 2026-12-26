package app.bandcamp.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.string

private const val GSON_REQUEST = "Lcom/bandcamp/shared/network/GsonRequest;"
private const val PUSH_OPTS_BODY = "Lcom/bandcamp/artistapp/network/SyncModule\$f;"

// The fan app's request for the same settings, whose body fields kept their names.
private const val OPT_STATES_API = "Lqa/b;"

private object SetPushOptionsFingerprint : Fingerprint(
    parameters = listOf("Ljava/lang/String;", "Ljava/util/Map;"),
    returnType = GSON_REQUEST,
    filters = listOf(string("set_push_opts")),
)

private object OptStatesApiFingerprint : Fingerprint(
    definingClass = OPT_STATES_API,
    name = "e",
    isStatic = true,
    parameters = listOf(),
    returnType = OPT_STATES_API,
)

private object UpdateOptStatesFingerprint : Fingerprint(
    definingClass = OPT_STATES_API,
    name = "h",
    isStatic = false,
    parameters = listOf("Ljava/lang/String;", "Ljava/util/Map;"),
    returnType = GSON_REQUEST,
)

/**
 * Obfuscation renamed the fields of the set_push_opts body to a and b, so the server finds no token and the
 * notification switches are never saved. Send the same token and options through the fan app's request instead.
 */
internal fun saveNotificationSettings() {
    // Fails the patch if either is gone.
    val api = OptStatesApiFingerprint.originalMethod
    val update = UpdateOptStatesFingerprint.originalMethod

    SetPushOptionsFingerprint.method.apply {
        val newBody = singleCall(PUSH_OPTS_BODY, "<init>")
        // The body being created comes first.
        val (_, token, options) = callRegisters(newBody)
        addInstructions(
            newBody,
            """
                invoke-static {}, $OPT_STATES_API->${api.name}()$OPT_STATES_API
                move-result-object t0
                invoke-virtual { t0, v$token, v$options }, $OPT_STATES_API->${update.name}(Ljava/lang/String;Ljava/util/Map;)$GSON_REQUEST
                move-result-object t0
                return-object t0
            """,
        )
    }
}

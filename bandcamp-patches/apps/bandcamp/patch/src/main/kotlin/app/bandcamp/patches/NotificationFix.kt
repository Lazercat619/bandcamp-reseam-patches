package app.bandcamp.patches

import app.reseam.patch.PatchRuntime
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.points

private const val GSON_REQUEST = "Lcom/bandcamp/shared/network/GsonRequest;"
private const val PUSH_OPTS_BODY = "Lcom/bandcamp/artistapp/network/SyncModule\$f;"

private val setPushOptions = method("setPushOptions") {
    strings("set_push_opts")
    params("java.lang.String", "java.util.Map")
    returns(GSON_REQUEST)
}

// The fan app's request for the same settings, whose body fields kept their names.
private val optStatesApi = klass("qa.b")

private val getOptStatesApi = optStatesApi.method("e") {
    params()
    returns("qa.b")
}

private val updateOptStates = optStatesApi.method("h") {
    params("java.lang.String", "java.util.Map")
    returns(GSON_REQUEST)
}

/**
 * Obfuscation renamed the fields of the set_push_opts body to a and b, so the server finds no token and the
 * notification switches are never saved. Send the same token and options through the fan app's request instead.
 */
internal fun PatchRuntime.saveNotificationSettings() {
    setPushOptions
        .points("newPushOptionsBody") {
            invokeDirect {
                owner(PUSH_OPTS_BODY)
                name("<init>")
            }
        }.single()
        .captureArgumentAs("token", 1)
        .captureArgumentAs("options", 2)
        .before {
            returnValue(call(getOptStatesApi).call(updateOptStates, capture("token"), capture("options")))
        }
}

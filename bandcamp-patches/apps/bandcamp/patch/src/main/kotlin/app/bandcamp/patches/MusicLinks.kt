package app.bandcamp.patches

import app.bandcamp.fixes.bindings.MusicLinks
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.XmlDocument
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method

private const val ROOT_ACTIVITY = "com.bandcamp.android.root.RootActivity"

// The app's handler for https links, which only knows playlists.
private val handleWebLink = method("handleWebLink") {
    inClass(klass("k8.f"))
    name("a")
    params("android.content.Context", "android.content.Intent")
    returns(Type.Boolean)
}

/** Opens links to album and track pages in the app. On Android 12 and later the user has to allow them first. */
internal fun PatchRuntime.openMusicLinks() {
    manifest.edit { addMusicLinkFilter() }
    handleWebLink.before {
        whenTrue(call(MusicLinks.openMusicLink, param(0), param(1))) {
            returnTrue()
        }
    }
}

/** A filter of its own, because the data elements of one filter combine. */
private fun XmlDocument.addMusicLinkFilter() {
    val activity = findByTag("activity").single { it["android:name"] == ROOT_ACTIVITY }
    val filter = createElement("intent-filter")
    activity.appendChild(filter)

    fun add(tag: String, vararg attributes: Pair<String, String>) {
        val element = createElement(tag)
        for ((name, value) in attributes) element["android:$name"] = value
        filter.appendChild(element)
    }
    add("action", "name" to "android.intent.action.VIEW")
    add("category", "name" to "android.intent.category.DEFAULT")
    add("category", "name" to "android.intent.category.BROWSABLE")
    // Android turns an address typed without a scheme, as in messages, into an http link.
    add("data", "scheme" to "http")
    add("data", "scheme" to "https", "host" to "*.bandcamp.com", "pathPrefix" to "/album/")
    add("data", "pathPrefix" to "/track/")
}

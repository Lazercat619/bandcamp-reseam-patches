package app.bandcamp.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.xml.XmlElement

private const val ROOT_ACTIVITY = "com.bandcamp.android.root.RootActivity"

// The app's handler for https links, which only knows playlists.
private object HandleWebLinkFingerprint : Fingerprint(
    definingClass = "Lk8/f;",
    name = "a",
    parameters = listOf("Landroid/content/Context;", "Landroid/content/Intent;"),
    returnType = "Z",
)

/** Opens links to album and track pages in the app. On Android 12 and later the user has to allow them first. */
internal fun openMusicLinks() {
    resourceXml("AndroidManifest.xml").use { manifest ->
        addMusicLinkFilter(manifest.elements("activity").single { it.attribute("android:name") == ROOT_ACTIVITY })
    }
    HandleWebLinkFingerprint.method.before(
        """
            invoke-static { p0, p1 }, $FIXES/MusicLinks;->openMusicLink(Landroid/content/Context;Landroid/content/Intent;)Z
            move-result t0
            if-eqz t0, :app
            return t0
            :app
            nop
        """,
    )
}

/** A filter of its own, because the data elements of one filter combine. */
private fun addMusicLinkFilter(activity: XmlElement) {
    val filter = activity.appendChild("intent-filter")

    fun add(tag: String, vararg attributes: Pair<String, String>) {
        filter.appendChild(tag) {
            for ((name, value) in attributes) setAttribute("android:$name", value)
        }
    }
    add("action", "name" to "android.intent.action.VIEW")
    add("category", "name" to "android.intent.category.DEFAULT")
    add("category", "name" to "android.intent.category.BROWSABLE")
    // Android turns an address typed without a scheme, as in messages, into an http link.
    add("data", "scheme" to "http")
    add("data", "scheme" to "https", "host" to "*.bandcamp.com", "pathPrefix" to "/album/")
    add("data", "pathPrefix" to "/track/")
}

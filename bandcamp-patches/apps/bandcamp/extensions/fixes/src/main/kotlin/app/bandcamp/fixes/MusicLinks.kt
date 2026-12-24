@file:JvmName("MusicLinks")

package app.bandcamp.fixes

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import app.bandcamp.settings.BandcampSettings
import app.reseam.runtime.Export
import com.bandcamp.android.FanApp
import com.bandcamp.fanapp.model.ModelController
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import org.json.JSONObject

private const val TIMEOUT_MILLIS = 8_000
private const val READ_LIMIT = 1024 * 1024

private const val TOO_MANY_REQUESTS = 429
private const val ATTEMPTS = 3
private const val DEFAULT_WAIT_SECONDS = 2L
private const val MAX_WAIT_SECONDS = 4L
private const val MAX_REDIRECTS = 5

// Without "Mobile", Bandcamp and an artist's own web address can redirect to each other forever.
private val userAgent = "Bandcamp/3.3.6 (Android ${Build.VERSION.RELEASE}; Mobile)"

// Strict, because the request goes to whatever host passes here.
private val artistHost = Regex("([a-z0-9_-]+\\.)+bandcamp\\.com", RegexOption.IGNORE_CASE)
private val pageProperties = Regex("<meta\\s+name=\"bc-page-properties\"\\s+content=\"([^\"]*)\"")
private val bandProperties = Regex("data-band=\"([^\"]*)\"")
private val positiveNumber = Regex("[1-9][0-9]*")

/** The key is the app's own: "a" for an album or "t" for a track, then its number. */
private class Tralbum(val key: String, val bandId: Long) {
    /** The owned album a track link leads to, or null to open the item itself. */
    var ownedAlbum: Long? = null
}

/**
 * Opens a link to an album or track page inside the app. The link names the item and the app needs its number
 * and the artist's, which are only on the page, so the page is loaded first. Returns false for what the app should
 * handle itself.
 */
@Export
fun openMusicLink(context: Context?, intent: Intent?): Boolean {
    try {
        if (context == null || intent?.action != Intent.ACTION_VIEW) return false
        val link = intent.data ?: return false
        // The app opens playlist links by itself. Allowing the artists' addresses in Android's settings also allows
        // those, so they have to follow the switch too.
        if (isPlaylistLink(link)) {
            if (BandcampSettings.openLinks.value) return false
            openInBrowser(context, link)
            return true
        }
        if (!isMusicLink(link)) return false
        // Android still sends links here when the user turned this off. The app's own download links come here too,
        // and only the web page can handle them.
        if (!BandcampSettings.openLinks.value || link.getQueryParameter("action") != null) {
            openInBrowser(context, link)
            return true
        }
        // Always https: the app blocks plain http.
        val page = "https://" + link.host + link.encodedPath
        Thread {
            val item = lookUp(page)
            if (item != null) item.ownedAlbum = findOwnedAlbum(item)
            Handler(Looper.getMainLooper()).post { show(link, item) }
        }.start()
        return true
    } catch (failure: Throwable) {
        logLinkFailure("Opening a music link", failure)
        return false
    }
}

private fun isPlaylistLink(link: Uri): Boolean {
    if (link.scheme?.lowercase() != "https" || !link.host.equals("bandcamp.com", ignoreCase = true)) return false
    val parts = link.encodedPath?.split('/') ?: return false
    return parts.size >= 4 && parts[1].isNotEmpty() && parts[2] == "playlist" && parts[3].isNotEmpty()
}

private fun isMusicLink(link: Uri): Boolean {
    if (link.scheme?.lowercase() !in listOf("http", "https")) return false
    val host = link.host ?: return false
    if (!artistHost.matches(host) || link.encodedUserInfo != null || link.port != -1) return false
    val path = link.encodedPath ?: return false
    val parts = path.split('/')
    return parts.size >= 3 && (parts[1] == "album" || parts[1] == "track") && parts[2].isNotEmpty()
}

private fun lookUp(page: String): Tralbum? {
    try {
        val connection = open(page)
        try {
            val status = connection.responseCode
            if (status != 200) {
                Log.w("BandcampFixes", "A linked page answered $status")
                return null
            }
            var key: String? = null
            var length = 0
            // What we look for is plain ASCII, so the page's real encoding doesn't matter.
            connection.inputStream.bufferedReader(Charsets.ISO_8859_1).use { reader ->
                while (length < READ_LIMIT) {
                    val line = reader.readLine() ?: break
                    length += line.length + 1
                    if (key == null) key = pageProperties.find(line)?.let { parseKey(it.groupValues[1]) }
                    val band = bandProperties.find(line)?.let { parseBandId(it.groupValues[1]) }
                    if (key != null && band != null) return Tralbum(key, band)
                }
            }
            error("The page lacks the item or artist number")
        } finally {
            connection.disconnect()
        }
    } catch (failure: Throwable) {
        logLinkFailure("Looking up a music link", failure)
        return null
    }
}

/**
 * Follows a few redirects, such as from a renamed album. Bandcamp refuses pages for a few seconds after many requests,
 * which the app itself makes when it starts, so that is tried again.
 */
private fun open(page: String): HttpsURLConnection {
    var address = URL(page)
    var redirects = 0
    var attempt = 1
    while (true) {
        val connection = address.openConnection() as HttpsURLConnection
        connection.connectTimeout = TIMEOUT_MILLIS
        connection.readTimeout = TIMEOUT_MILLIS
        connection.instanceFollowRedirects = false
        connection.setRequestProperty("User-Agent", userAgent)
        val status = connection.responseCode
        val target = connection.getHeaderField("Location")
        if (status in 300..399 && target != null && redirects < MAX_REDIRECTS) {
            connection.disconnect()
            address = URL(address, target)
            redirects++
        } else if (status == TOO_MANY_REQUESTS && attempt < ATTEMPTS) {
            val seconds = connection.getHeaderField("Retry-After")?.toLongOrNull() ?: DEFAULT_WAIT_SECONDS
            connection.disconnect()
            Log.i("BandcampFixes", "Bandcamp is limiting requests, trying a link again in $seconds s")
            Thread.sleep(seconds.coerceIn(1, MAX_WAIT_SECONDS) * 1000)
            attempt++
        } else {
            return connection
        }
    }
}

/**
 * The app only counts a track as owned if it was bought on its own, and offers to sell one from an owned album.
 * Reads the database, so not for the main thread.
 */
private fun findOwnedAlbum(item: Tralbum): Long? {
    if (!item.key.startsWith("t")) return null
    return try {
        val collection = ModelController.Z0()
        if (collection.L1(item.key)) return null
        collection.P0(item.key.substring(1).toLong())?.albumID?.takeIf { collection.L1("a$it") }
    } catch (failure: Throwable) {
        logLinkFailure("Looking for a track in the collection", failure)
        null
    }
}

/** Only the quotes matter for finding a number, so other escaped characters can stay as they are. */
private fun parseAttribute(content: String) = JSONObject(content.replace("&quot;", "\"").replace("&amp;", "&"))

private fun parseBandId(content: String): Long {
    val id = parseAttribute(content).get("id").toString()
    require(positiveNumber.matches(id)) { "Bad artist id" }
    return id.toLong()
}

private fun parseKey(content: String): String {
    val properties = parseAttribute(content)
    val type = properties.get("item_type")
    require(type == "a" || type == "t") { "Unknown item type" }
    val id = properties.get("item_id").toString()
    require(positiveNumber.matches(id)) { "Bad item id" }
    return type.toString() + id.toLong()
}

private fun show(link: Uri, item: Tralbum?) {
    // Not the screen that got the link: the app forces portrait, so on a sideways phone Android replaces that one
    // during the lookup. Without a main screen the user has left the app.
    val mainScreen = FanApp.d().e() ?: return
    if (mainScreen.isFinishing) return
    if (item != null) {
        try {
            val album = item.ownedAlbum
            if (album != null) {
                FanApp.d().k("a", album).c(item.key.substring(1).toLong()).e()
            } else {
                // Opens the full page for an owned item and the preview page for any other.
                FanApp.d().b0(item.key, item.bandId, null)
            }
            return
        } catch (failure: Throwable) {
            logLinkFailure("Showing an album or track", failure)
        }
    }
    openInBrowser(mainScreen, link)
}

/** The selector only matches web browsers, so the link can't come back to this app. */
private fun openInBrowser(context: Context, link: Uri) {
    try {
        val browser = Intent(Intent.ACTION_VIEW, link).addCategory(Intent.CATEGORY_BROWSABLE)
        browser.selector = Intent(Intent.ACTION_VIEW)
            .addCategory(Intent.CATEGORY_BROWSABLE)
            .setData(Uri.fromParts("https", "", null))
        context.startActivity(browser)
    } catch (failure: Throwable) {
        logLinkFailure("Opening a link in the browser", failure)
        Toast.makeText(context, "Couldn't open this link", Toast.LENGTH_SHORT).show()
    }
}

/** Exception messages can quote the link, so only the kind of failure is logged. */
private fun logLinkFailure(what: String, failure: Throwable) {
    logFailure(what, RuntimeException(failure.javaClass.name).apply { stackTrace = failure.stackTrace })
}

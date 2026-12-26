package app.bandcamp.settings

import android.content.Context
import android.content.SharedPreferences
import android.util.Log

private const val FILE = "bandcampfixes_settings"

/** The patch settings, all on by default. The names match what the shared extension sources use. */
object BandcampSettings {
    @Volatile
    private var preferences: SharedPreferences? = null

    /** The app, or null before [init]. */
    @Volatile
    var application: Context? = null
        private set

    class Toggle internal constructor(private val key: String) {
        var value: Boolean
            get() = try {
                preferences?.getBoolean(key, true) ?: true
            } catch (failure: Throwable) {
                log("Reading a setting", failure)
                true
            }
            set(value) {
                try {
                    preferences?.edit()?.putBoolean(key, value)?.apply()
                } catch (failure: Throwable) {
                    log("Saving a setting", failure)
                }
            }
    }

    val darkMode = Toggle("bandcamp.dark_mode")
    val hideHiddenItems = Toggle("bandcamp.hide_hidden_items")
    val openLinks = Toggle("bandcamp.open_links")
    val gaplessPlayback = Toggle("bandcamp.gapless_playback")

    /** Dark mode only changes when the app starts. */
    @Volatile
    var darkModeAtStart = true
        private set

    @JvmStatic
    fun init(context: Context) {
        try {
            application = context.applicationContext ?: context
            preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            darkModeAtStart = darkMode.value
        } catch (failure: Throwable) {
            log("Loading the settings", failure)
        }
    }

    /** Returns once the writes before it are on disk. */
    fun flush() {
        preferences?.edit()?.commit()
    }

    private fun log(what: String, failure: Throwable) {
        Log.w("BandcampFixes", "$what failed, using the default", failure)
    }
}

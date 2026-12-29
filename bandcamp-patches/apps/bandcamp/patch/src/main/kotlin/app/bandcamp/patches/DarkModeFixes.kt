package app.bandcamp.patches

import app.bandcamp.fixes.bindings.ListBackground
import app.bandcamp.settings.BandcampSettings
import app.reseam.patch.PatchRuntime
import app.reseam.patch.Type
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.klass
import app.reseam.patch.method
import app.reseam.patch.points
import app.reseam.patch.settings.whenEnabled

// v29 is where forceDarkAllowed starts; older versions stay light, so they must not get the night resources.
private const val NIGHT = "night-v29"

private const val TAB_LAYOUT = "Lcom/google/android/material/tabs/TabLayout;"

private val DARK_ICON_COLORS = listOf("#ff000000", "#ff222222", "#ff333333")

// AppCompatDelegate.getDefaultNightMode, which the app never sets itself.
private val defaultNightMode = method("defaultNightMode") {
    inClass(klass("j.e"))
    name("m")
    params()
    returns(Type.Int)
}

private const val MODE_NIGHT_NO = 1

// Feed tab underline, b7.i.M: orange when there is something new, otherwise shared_black.
private val setFeedTabIndicator = method("setFeedTabIndicator") {
    params()
    returns(Type.Void)
    calls {
        owner(TAB_LAYOUT)
        name("setSelectedTabIndicatorColor")
    }
}

// Paints texture_bg behind a list's rows.
private val drawScrollingBackground = method("drawScrollingBackground") {
    inClass(klass("com.bandcamp.android.widget.ScrollingBackgroundRecyclerView"))
    name("dispatchDraw")
    params("android.graphics.Canvas")
    returns(Type.Void)
}

/** Android's automatic dark mode leaves bitmaps and stroke-only vectors alone, so those need dark copies. */
internal fun PatchRuntime.addDarkMode() {
    resources.style("AppTheme") { this["android:forceDarkAllowed"] = "true" }

    for (density in listOf("mdpi", "xhdpi")) {
        val path = "res/bandcampfixes_texture_bg_night_$density.png"
        files.copy("resources/dark/$density/texture_bg.png", path)
        resources.addFile("drawable", "texture_bg", path, "night-$density-v29")
    }

    fixCastIcons()
    lightenDarkIcons()
    recolorTabUnderlines()
    followSystemOnlyWhenEnabled()
    keepListTextureDark()
}

/**
 * With the setting off, AppCompat is told the app is never in night mode. It then gives each activity a non-night
 * configuration, which stops Android's automatic dark mode and our night resources alike.
 */
private fun PatchRuntime.followSystemOnlyWhenEnabled() {
    defaultNightMode.before {
        whenEnabled(BandcampSettings.darkMode) {} otherwise { returnValue(int(MODE_NIGHT_NO)) }
    }
}

/** A list still loading would otherwise flash white. */
private fun PatchRuntime.keepListTextureDark() {
    drawScrollingBackground.before { call(ListBackground.keepTextureDark, thisObject) }
}

/**
 * The cast icon is a view background, which force dark would invert: white on the blue bar would turn black.
 * The dark grey set, for light bars, gets its own night copies instead.
 */
private fun PatchRuntime.fixCastIcons() {
    for (layout in listOf("cast_button_header_dark", "cast_button_header_light")) {
        resources.editXml("layout", layout) {
            findByTag("ImageView").single()["android:forceDarkAllowed"] = "false"
        }
    }
    // The connecting animation refers to the frames by id, so it picks up the night ones.
    for (state in listOf("ready", "connected", "connect_1", "connect_2", "connect_3")) {
        addNightIcon("ic_cast_header_dark_$state")
    }
}

/** Vectors drawn with strokes only are not transformed by force dark and stay dark. */
private fun PatchRuntime.lightenDarkIcons() {
    for (name in listOf("queue_add", "queue_shuffle", "queue_start")) {
        addNightIcon("ic_tralbum_$name")
    }
    addNightIcon("new_playlist_button")
    // The chevron inside texts such as "Make your first playlist".
    addNightIcon("ic_chevron_black_15_dp")
    // Entries in the "More" menus.
    for (name in listOf("queue_add", "queue_shuffle", "queue_start", "artist_profile")) {
        addNightIcon("ic_more_menu_$name")
    }
    addNightIcon("more_menu_add_to_playlist")
    for (name in listOf("add_to", "delete", "share", "wishlist_icon")) {
        addNightIcon("playlist_$name")
    }
    addNightIcon("ic_tralbum_downloading")
    addNightIcon("ic_icclear26dp")
    addNightIcon("close_now_playing_chevron")
}

/** Adds a night copy of the app's own vector, with its black and dark grey fills and strokes made light. */
private fun PatchRuntime.addNightIcon(name: String) {
    val path = "res/bandcampfixes_${name}_night.xml"
    val original = files.read(resources.path("drawable", name)) ?: error("drawable $name has no file")
    files.write(path, original)
    var changed = 0
    files.editXml(path) {
        for (element in findByTag("path")) {
            for (attribute in listOf("android:fillColor", "android:strokeColor")) {
                if (element[attribute]?.lowercase() in DARK_ICON_COLORS) {
                    element[attribute] = "#ffe5e5e5"
                    changed++
                }
            }
        }
    }
    check(changed > 0) { "drawable $name has no dark colour to lighten" }
    resources.addFile("drawable", name, path, NIGHT)
}

/**
 * The selected tab's underline is black or dark grey, which disappears on a dark bar. These colours are only
 * for the underline; the app's own ones are also used for text.
 */
private fun PatchRuntime.recolorTabUnderlines() {
    val black = addTabColor("bandcampfixes_tab_black", "#000000")
    addTabColor("bandcampfixes_tab_grey", "#333333")

    resources.style("FeedTabLayout") { this["tabIndicatorColor"] = "@color/bandcampfixes_tab_black" }

    val layouts = mapOf(
        "collection_pager_fragment" to "bandcampfixes_tab_grey",
        "fan_profile_collection_fragment" to "bandcampfixes_tab_grey",
        "collection_search_fragment" to "bandcampfixes_tab_grey",
        "search_fragment" to "bandcampfixes_tab_grey",
        "collection_following_tabs_holder" to "bandcampfixes_tab_black",
        "fan_artist_tabs_holder" to "bandcampfixes_tab_black",
    )
    for ((layout, color) in layouts) {
        resources.editXml("layout", layout) {
            findByTag("com.google.android.material.tabs.TabLayout").single()["app:tabIndicatorColor"] =
                "@color/$color"
        }
    }

    // The feed also sets the colour from code.
    val sharedBlack = resources.id("color", "shared_black") ?: error("color shared_black not found")
    setFeedTabIndicator
        .points("sharedBlack") { literal(sharedBlack.toLong()) }
        .single()
        .captureAs("color", Type.Int)
        .after { capture("color").assign(int(black.toInt())) }
}

private fun PatchRuntime.addTabColor(name: String, color: String): UInt {
    val id = resources.addColor(name, color) ?: error("could not add color $name")
    resources.addColor(name, "#1da0c3", NIGHT)
    return id
}

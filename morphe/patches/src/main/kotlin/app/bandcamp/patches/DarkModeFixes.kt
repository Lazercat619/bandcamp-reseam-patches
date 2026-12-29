package app.bandcamp.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.methodCall
import app.morphe.patcher.resource.ResourceType
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.listDecodableFiles
import app.morphe.patcher.patch.resourceFile
import app.morphe.patcher.resource.resourceId
import app.morphe.patcher.patch.resourceXml
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import org.w3c.dom.Element

// v29 is where forceDarkAllowed starts; older versions stay light, so they must not get the night resources.
private const val NIGHT = "night-v29"

private const val TAB_LAYOUT = "Lcom/google/android/material/tabs/TabLayout;"

private val DARK_ICON_COLORS = listOf("#ff000000", "#ff222222", "#ff333333")

// AppCompatDelegate.getDefaultNightMode, which the app never sets itself.
private object DefaultNightModeFingerprint : Fingerprint(
    definingClass = "Lj/e;",
    name = "m",
    parameters = listOf(),
    returnType = "I",
)

private const val MODE_NIGHT_NO = 1

// Feed tab underline, b7.i.M: orange when there is something new, otherwise shared_black.
private object SetFeedTabIndicatorFingerprint : Fingerprint(
    parameters = listOf(),
    returnType = "V",
    filters = listOf(methodCall(definingClass = TAB_LAYOUT, name = "setSelectedTabIndicatorColor")),
)

// Paints texture_bg behind a list's rows.
private object DrawScrollingBackgroundFingerprint : Fingerprint(
    definingClass = "Lcom/bandcamp/android/widget/ScrollingBackgroundRecyclerView;",
    name = "dispatchDraw",
    parameters = listOf("Landroid/graphics/Canvas;"),
    returnType = "V",
)

/** Android's automatic dark mode leaves bitmaps and stroke-only vectors alone, so those need dark copies. */
internal fun addDarkMode() {
    editStyle("AppTheme") { style ->
        style.appendChild("item") {
            setAttribute("name", "android:forceDarkAllowed")
            text = "true"
        }
    }

    for (density in listOf("mdpi", "xhdpi")) {
        val texture = "bandcamp/dark/$density/texture_bg.png"
        val bytes = object {}.javaClass.classLoader.getResourceAsStream(texture)?.use { it.readBytes() }
            ?: error("$texture is not in the patches file")
        newFile("res/drawable-night-$density-v29/texture_bg.png").writeBytes(bytes)
    }

    fixCastIcons()
    lightenDarkIcons()
    recolorTabUnderlines()
    followSystemOnlyWhenEnabled()
    keepListTextureDark()
}

private fun newFile(path: String) = resourceFile(path, false).apply { parentFile.mkdirs() }

/** Calls [edit] with the style [name] in every configuration that declares it. */
private fun editStyle(name: String, edit: (app.morphe.patcher.xml.XmlElement) -> Unit) {
    var found = 0
    for (path in listDecodableFiles("res/values*/styles.xml")) {
        resourceXml(path).use { styles ->
            styles.resourceOrNull(name)?.let {
                edit(it)
                found++
            }
        }
    }
    check(found > 0) { "style $name not found" }
}

/**
 * With the setting off, AppCompat is told the app is never in night mode. It then gives each activity a non-night
 * configuration, which stops Android's automatic dark mode and our night resources alike.
 */
private fun followSystemOnlyWhenEnabled() {
    DefaultNightModeFingerprint.method.before(
        """
            invoke-static {}, $FIXES/Gates;->darkMode()Z
            move-result t0
            if-nez t0, :app
            const/4 t0, $MODE_NIGHT_NO
            return t0
            :app
            nop
        """,
    )
}

/** A list still loading would otherwise flash white. */
private fun keepListTextureDark() {
    DrawScrollingBackgroundFingerprint.method.before(
        "invoke-static { p0 }, $FIXES/ListBackground;->keepTextureDark(Landroid/view/ViewGroup;)V",
    )
}

/**
 * The cast icon is a view background, which force dark would invert: white on the blue bar would turn black.
 * The dark grey set, for light bars, gets its own night copies instead.
 */
private fun fixCastIcons() {
    for (layout in listOf("cast_button_header_dark", "cast_button_header_light")) {
        resourceXml("res/layout/$layout.xml").use {
            it.elements("ImageView").single().setAttribute("android:forceDarkAllowed", "false")
        }
    }
    // The connecting animation refers to the frames by id, so it picks up the night ones.
    for (state in listOf("ready", "connected", "connect_1", "connect_2", "connect_3")) {
        addNightIcon("ic_cast_header_dark_$state")
    }
}

/** Vectors drawn with strokes only are not transformed by force dark and stay dark. */
private fun lightenDarkIcons() {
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
private fun addNightIcon(name: String) {
    val path = "res/drawable-$NIGHT/$name.xml"
    newFile(path).writeBytes(resourceFile("res/drawable/$name.xml").readBytes())
    var changed = 0
    document(path).use { vector ->
        val paths = vector.getElementsByTagName("path")
        for (index in 0 until paths.length) {
            val element = paths.item(index) as Element
            for (attribute in listOf("android:fillColor", "android:strokeColor")) {
                val color = element.getAttribute(attribute)
                check(!color.startsWith("@")) { "drawable $name takes $attribute from $color" }
                if (argb(color) in DARK_ICON_COLORS) {
                    element.setAttribute(attribute, "#ffe5e5e5")
                    changed++
                }
            }
        }
    }
    check(changed > 0) { "drawable $name has no dark colour to lighten" }
}

/** The colour as #aarrggbb, from any of the ways XML can write it. */
private fun argb(color: String): String? {
    if (!color.startsWith("#")) return null
    val digits = color.drop(1).lowercase()
    val full = if (digits.length <= 4) digits.map { "$it$it" }.joinToString("") else digits
    return when (full.length) {
        6 -> "#ff$full"
        8 -> "#$full"
        else -> null
    }
}

/**
 * The selected tab's underline is black or dark grey, which disappears on a dark bar. These colours are only
 * for the underline; the app's own ones are also used for text.
 */
private fun recolorTabUnderlines() {
    addTabColors("bandcampfixes_tab_black" to "#000000", "bandcampfixes_tab_grey" to "#333333")

    // Only the hdpi and xhdpi styles have it.
    editStyle("FeedTabLayout") { style ->
        style.children("item").single { it.attribute("name") == "tabIndicatorColor" }.text =
            "@color/bandcampfixes_tab_black"
    }

    val layouts = mapOf(
        "collection_pager_fragment" to "bandcampfixes_tab_grey",
        "fan_profile_collection_fragment" to "bandcampfixes_tab_grey",
        "collection_search_fragment" to "bandcampfixes_tab_grey",
        "search_fragment" to "bandcampfixes_tab_grey",
        "collection_following_tabs_holder" to "bandcampfixes_tab_black",
        "fan_artist_tabs_holder" to "bandcampfixes_tab_black",
    )
    for ((layout, color) in layouts) {
        resourceXml("res/layout/$layout.xml").use {
            it.elements(TAB_LAYOUT.removeSurrounding("L", ";").replace('/', '.')).single()
                .setAttribute("app:tabIndicatorColor", "@color/$color")
        }
    }

    // The feed also sets the colour from code. The new colour has no id yet, so the app looks it up.
    val sharedBlack = resourceId(ResourceType.COLOR, "shared_black")
    SetFeedTabIndicatorFingerprint.method.apply {
        val loads = implementation!!.instructions.withIndex().filter { (_, instruction) ->
            (instruction as? NarrowLiteralInstruction)?.narrowLiteral?.toLong() == sharedBlack
        }
        check(loads.size == 1) { "Expected one load of shared_black, found ${loads.size}" }
        val (index, load) = loads.single()
        val register = (load as OneRegisterInstruction).registerA
        addInstructions(
            index + 1,
            """
                invoke-static/range { v$register .. v$register }, $FIXES/DarkColors;->tabUnderline(I)I
                move-result v$register
            """,
        )
    }
}

private fun addTabColors(vararg colors: Pair<String, String>) {
    fun write(path: String, copy: Boolean, value: (String) -> String) {
        resourceXml(path, copy).use { xml ->
            for ((name, light) in colors) {
                xml.root.appendChild("color") {
                    setAttribute("name", name)
                    text = value(light)
                }
            }
        }
    }
    write("res/values/colors.xml", true) { it }
    write("res/values-$NIGHT/colors.xml", false) { "#1da0c3" }
}

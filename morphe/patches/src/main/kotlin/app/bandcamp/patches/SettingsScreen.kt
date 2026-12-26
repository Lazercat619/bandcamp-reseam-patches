package app.bandcamp.patches

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.util.addMethod
import com.android.tools.smali.dexlib2.AccessFlags

private const val SETTINGS_FRAGMENT = "Lcom/bandcamp/android/settings/SettingsFragment;"
private const val PREFERENCE_FRAGMENT = "Landroid/preference/PreferenceFragment;"
private const val TREE_CLICK = "onPreferenceTreeClick"
private val TREE_CLICK_PARAMETERS = listOf("Landroid/preference/PreferenceScreen;", "Landroid/preference/Preference;")

/** Adds the "Patch settings" row to the app's settings and loads the settings when the app starts. */
internal fun addPatchSettings() {
    // First thing in onCreate, so everything after it sees the user's settings.
    AppCreateFingerprint.method.before(
        "invoke-static { p0 }, Lapp/bandcamp/settings/BandcampSettings;->init(Landroid/content/Context;)V",
    )
    addSettingsRows()
    openSettingsFromRow()
}

/** Below "Bandcamp app help". The app has one settings list for signed-in users and one for signed-out users. */
private fun addSettingsRows() {
    for (list in listOf("preferences", "preferences_logged_out")) {
        resourceXml("res/xml/$list.xml").use { xml ->
            val help = xml.elements("Preference").single { it.attribute("android:key") == "appHelp" }
            val group = help.parent ?: error("$list: the app help row has no parent")
            group.insertChild(help.index + 1, "Preference") {
                setAttribute("android:persistent", "false")
                setAttribute("android:title", "Patch settings")
                setAttribute("android:key", "bandcampFixes")
            }
        }
    }
}

/**
 * These are framework preferences, whose clicks go through framework code, so there is no call of the app's to
 * redirect. The fragment doesn't override the click method, so it gets one.
 */
private fun openSettingsFromRow() {
    val descriptor = "$TREE_CLICK(${TREE_CLICK_PARAMETERS.joinToString("")})Z"
    mutableClassDefBy(SETTINGS_FRAGMENT).addMethod(
        name = TREE_CLICK,
        accessFlags = listOf(AccessFlags.PUBLIC),
        returnType = "Z",
        parameters = TREE_CLICK_PARAMETERS,
        smali = """
            invoke-static { p2 }, $FIXES/SettingsRow;->openSettingsRow(Landroid/preference/Preference;)Z
            move-result v0
            if-eqz v0, :app
            return v0
            :app
            invoke-super { p0, p1, p2 }, $PREFERENCE_FRAGMENT->$descriptor
            move-result v0
            return v0
        """,
    )
}

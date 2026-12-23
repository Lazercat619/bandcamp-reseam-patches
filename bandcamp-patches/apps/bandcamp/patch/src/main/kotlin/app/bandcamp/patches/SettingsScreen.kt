package app.bandcamp.patches

import app.bandcamp.fixes.bindings.SettingsRow
import app.reseam.patch.PatchRuntime
import app.reseam.patch.XmlDocument
import app.reseam.patch.XmlElement
import app.reseam.patch.addMethod
import app.reseam.patch.invoke
import app.reseam.patch.klass
import app.reseam.patch.settings.settingsHost

private val settingsFragment = klass("com.bandcamp.android.settings.SettingsFragment")

private const val PREFERENCE_FRAGMENT = "Landroid/preference/PreferenceFragment;"
private const val TREE_CLICK = "onPreferenceTreeClick"
private const val TREE_CLICK_PROTO = "(Landroid/preference/PreferenceScreen;Landroid/preference/Preference;)Z"

val bandcampSettingsHost = settingsHost("bandcamp") {
    compatibleWith("com.bandcamp.android"("3.3.6", 220489))

    install {
        addSettingsRows()
        openSettingsFromRow()
    }
}

/** Below "Bandcamp app help". The app has one settings list for signed-in users and one for signed-out users. */
private fun PatchRuntime.addSettingsRows() {
    for (list in listOf("preferences", "preferences_logged_out")) {
        resources.editXml("xml", list) {
            val help = findByTag("Preference").single { it["android:key"] == "appHelp" }
            val group = help.parent ?: error("$list: the app help row has no parent")
            val next = group.children.getOrNull(group.children.indexOfFirst { it["android:key"] == "appHelp" } + 1)
            if (next == null) group.appendChild(settingsRow()) else group.insertBefore(settingsRow(), next)
        }
    }
}

private fun XmlDocument.settingsRow(): XmlElement {
    val row = createElement("Preference")
    row["android:persistent"] = "false"
    row["android:title"] = "Patch settings"
    row["android:key"] = "bandcampFixes"
    return row
}

/**
 * These are framework preferences, whose clicks go through framework code, so there is no call of the app's to
 * redirect. The fragment doesn't override the click method, so it gets one.
 */
private fun PatchRuntime.openSettingsFromRow() {
    settingsFragment.addMethod(TREE_CLICK, TREE_CLICK_PROTO) {
        whenTrue(call(SettingsRow.openSettingsRow, param(1))) {
            returnTrue()
        }
        returnValue(thisObject.callSuper(PREFERENCE_FRAGMENT, TREE_CLICK, TREE_CLICK_PROTO, param(0), param(1)))
    }
}

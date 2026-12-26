@file:JvmName("SettingsRow")
// The app's settings screen is built from the framework preferences, which are deprecated.
@file:Suppress("DEPRECATION")

package app.bandcamp.fixes

import android.app.Activity
import android.content.ActivityNotFoundException
import android.app.AlertDialog
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Process
import android.preference.Preference
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import app.bandcamp.settings.BandcampSettings
import app.bandcamp.settings.BandcampStrings

// The key the patch gives the row it adds to the app's settings.
private const val SETTINGS_ROW = "bandcampFixes"

/** Opens the settings dialog if [preference] is our row, and says whether it was. */
fun openSettingsRow(preference: Preference?): Boolean {
    if (preference?.key != SETTINGS_ROW) return false
    try {
        showSettings(activityOf(preference.context) ?: error("The settings row has no activity"))
    } catch (failure: Throwable) {
        logFailure("Opening the settings dialog", failure)
    }
    return true
}

private fun activityOf(context: Context?): Activity? =
    generateSequence(context) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()

private fun dialogBuilder(activity: Activity): AlertDialog.Builder {
    val night = activity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    val theme = if (night == Configuration.UI_MODE_NIGHT_YES) {
        android.R.style.Theme_Material_Dialog_Alert
    } else {
        android.R.style.Theme_Material_Light_Dialog_Alert
    }
    return AlertDialog.Builder(activity, theme)
}

private fun showSettings(activity: Activity) {
    val builder = dialogBuilder(activity)
    val context = builder.context
    val rows = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        addView(row(context, BandcampStrings.darkMode, BandcampStrings.darkModeSummary, BandcampSettings.darkMode))
        addView(
            row(
                context,
                BandcampStrings.hideHiddenItems,
                BandcampStrings.hideHiddenItemsSummary,
                BandcampSettings.hideHiddenItems,
            ),
        )
        addView(row(context, BandcampStrings.openLinks, BandcampStrings.openLinksSummary, BandcampSettings.openLinks))
        if (Build.VERSION.SDK_INT >= 31) addView(allowLinksRow(activity, context))
        addView(
            row(
                context,
                BandcampStrings.gaplessPlayback,
                BandcampStrings.gaplessPlaybackSummary,
                BandcampSettings.gaplessPlayback,
            ),
        )
    }
    val dialog = builder
        .setTitle(BandcampStrings.pageTitle)
        .setView(ScrollView(context).apply { addView(rows) })
        .setPositiveButton(BandcampStrings.close, null)
        .create()

    // Dark mode is only read when the app starts.
    val darkModeOnOpen = BandcampSettings.darkMode.value
    dialog.setOnDismissListener {
        try {
            if (BandcampSettings.darkMode.value != darkModeOnOpen && !activity.isFinishing) offerRestart(activity)
        } catch (failure: Throwable) {
            logFailure("Offering a restart", failure)
        }
    }
    dialog.show()
}

/** A switch with a summary under it. A tap anywhere on the row toggles the switch. */
private fun row(context: Context, title: String, summary: String, setting: BandcampSettings.Toggle): View {
    fun px(dp: Int) =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp.toFloat(), context.resources.displayMetrics).toInt()

    val switch = Switch(context).apply {
        text = title
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        isChecked = setting.value
        setOnCheckedChangeListener { _, checked -> setting.value = checked }
    }
    val description = TextView(context).apply {
        text = summary
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        alpha = 0.7f
        // Keeps the text clear of the switch above it.
        setPadding(0, px(2), px(48), 0)
    }
    return LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(px(24), px(12), px(24), px(12))
        addView(switch, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        addView(description, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        setOnClickListener { switch.toggle() }
        // Screen readers use the switch, which has the title as its text.
        isFocusable = false
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }
}

/** A button to Android's "Open by default" screen for this app, with a summary under it. */
private fun allowLinksRow(activity: Activity, context: Context): View {
    fun px(dp: Int) =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp.toFloat(), context.resources.displayMetrics).toInt()

    val button = Button(context, null, android.R.attr.borderlessButtonStyle).apply {
        text = BandcampStrings.allowLinks
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        isAllCaps = false
        gravity = Gravity.START or Gravity.CENTER_VERTICAL
        // The padding is on the button, so its ripple spans the row.
        setPaddingRelative(px(24), 0, px(24), 0)
        setOnClickListener { openLinkSettings(activity) }
    }
    val description = TextView(context).apply {
        text = BandcampStrings.allowLinksSummary
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
        alpha = 0.7f
        setPaddingRelative(px(24), 0, px(72), 0)
    }
    return LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(0, 0, 0, px(12))
        addView(button, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
        addView(description, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
    }
}

private fun openLinkSettings(activity: Activity) {
    try {
        val app = Uri.fromParts("package", activity.packageName, null)
        try {
            activity.startActivity(Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, app))
        } catch (missing: ActivityNotFoundException) {
            activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app))
        }
    } catch (failure: Throwable) {
        logFailure("Opening the link settings", failure)
    }
}

private fun offerRestart(activity: Activity) {
    dialogBuilder(activity)
        .setTitle(BandcampStrings.restartTitle)
        .setNegativeButton(BandcampStrings.restartLater, null)
        .setPositiveButton(BandcampStrings.restart) { _, _ -> restart(activity) }
        .show()
}

/** Restarts the way Reseam's settings page does. */
private fun restart(context: Context) {
    try {
        // Settings are saved in the background, and killing the process would drop a pending write.
        BandcampSettings.flush()
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: error("The app has no launcher activity")
        context.startActivity(Intent.makeRestartActivityTask(launch.component))
        ProcessBuilder("/system/bin/sh", "-c", "kill -9 " + Process.myPid()).start().waitFor()
    } catch (failure: Throwable) {
        logFailure("Restarting the app", failure)
    }
}

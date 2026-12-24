@file:JvmName("SettingsPage")
// The system bar calls used below Android 11, and the colors Android 15 ignores, are deprecated.
@file:Suppress("DEPRECATION")

package app.bandcamp.fixes

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.LinearLayout
import android.widget.ScrollView
import app.bandcamp.settings.BandcampSettings
import app.bandcamp.settings.BandcampStrings
import app.reseam.runtime.Reseam
import app.reseam.runtime.ToggleValue
import app.reseam.runtime.ui.ListItem
import app.reseam.runtime.ui.Ui

/** Our own page instead of Reseam's, which always has a search field, a backup section and a licence text. */
internal fun showSettingsPage(activity: Activity) {
    val ui = Reseam.bundle(BandcampSettings.darkMode.bundle).ui(activity)
    // A full-screen window theme: the activity's dialog theme would give a floating box.
    val theme = if (ui.theme.dark) {
        android.R.style.Theme_Material_NoActionBar
    } else {
        android.R.style.Theme_Material_Light_NoActionBar
    }
    val dialog = Dialog(activity, theme)

    val content = LinearLayout(ui.context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(ui.px(16f), 0, ui.px(16f), ui.px(24f))
        addView(ui.sectionLabel(BandcampStrings.sectionAppearance))
        addView(
            ui.itemGroup().add(
                toggleRow(ui, BandcampStrings.darkMode, BandcampStrings.darkModeSummary, BandcampSettings.darkMode),
            ),
        )
        addView(ui.sectionLabel(BandcampStrings.sectionCollection))
        addView(
            ui.itemGroup().add(
                toggleRow(
                    ui,
                    BandcampStrings.hideHiddenItems,
                    BandcampStrings.hideHiddenItemsSummary,
                    BandcampSettings.hideHiddenItems,
                ),
            ),
        )
        addView(ui.sectionLabel(BandcampStrings.sectionLinks))
        addView(
            ui.itemGroup().add(
                toggleRow(ui, BandcampStrings.openLinks, BandcampStrings.openLinksSummary, BandcampSettings.openLinks),
            ),
        )
        addView(ui.sectionLabel(BandcampStrings.sectionPlayback))
        addView(
            ui.itemGroup().add(
                toggleRow(
                    ui,
                    BandcampStrings.gaplessPlayback,
                    BandcampStrings.gaplessPlaybackSummary,
                    BandcampSettings.gaplessPlayback,
                ),
            ),
        )
    }
    val page = LinearLayout(ui.context).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(ui.colors.surface)
        addView(ui.topBar(BandcampStrings.pageTitle, Runnable { dialog.dismiss() }), MATCH_PARENT, WRAP_CONTENT)
        addView(ScrollView(ui.context).apply { addView(content) }, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
        keepClearOfSystemBars(this)
    }
    dialog.setContentView(page)

    // Dark mode is only read when the app starts.
    val darkModeOnOpen = BandcampSettings.darkMode.value
    dialog.setOnDismissListener {
        if (BandcampSettings.darkMode.value != darkModeOnOpen && !activity.isFinishing) offerRestart(activity, ui)
    }

    dialog.show()
    dialog.window?.let { styleWindow(it, ui) }
}

private fun toggleRow(ui: Ui, title: String, summary: String, setting: ToggleValue): ListItem {
    val switch = ui.switchView()
    switch.isChecked = setting.value
    val row = ui.listItem(title).supporting(summary).trailing(switch)
    // The row takes the switch's taps and its place in TalkBack, so there is one control with a name and a state.
    switch.isClickable = false
    switch.isFocusable = false
    switch.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    row.onClick {
        val checked = !switch.isChecked
        setting.value = checked
        switch.isChecked = checked
    }
    row.accessibilityDelegate = object : View.AccessibilityDelegate() {
        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
            super.onInitializeAccessibilityNodeInfo(host, info)
            info.className = "android.widget.Switch"
            info.isCheckable = true
            info.isChecked = switch.isChecked
        }

        override fun onInitializeAccessibilityEvent(host: View, event: AccessibilityEvent) {
            super.onInitializeAccessibilityEvent(host, event)
            event.isChecked = switch.isChecked
        }
    }
    return row
}

/** Android 15 draws the window behind the system bars. Before that the insets arrive here as zero. */
private fun keepClearOfSystemBars(page: View) {
    page.setOnApplyWindowInsetsListener { view, insets ->
        if (Build.VERSION.SDK_INT >= 30) {
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
        } else {
            view.setPadding(
                insets.systemWindowInsetLeft,
                insets.systemWindowInsetTop,
                insets.systemWindowInsetRight,
                insets.systemWindowInsetBottom,
            )
        }
        insets
    }
}

/** Gives the system bars the page's color, with icons that show on it. */
private fun styleWindow(window: Window, ui: Ui) {
    window.setLayout(MATCH_PARENT, MATCH_PARENT)
    window.statusBarColor = ui.colors.surface
    window.navigationBarColor = ui.colors.surface
    val light = !ui.theme.dark
    if (Build.VERSION.SDK_INT >= 30) {
        val bars = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
            WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        window.insetsController?.setSystemBarsAppearance(if (light) bars else 0, bars)
    } else if (light) {
        window.decorView.systemUiVisibility = window.decorView.systemUiVisibility or
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
    }
}

private fun offerRestart(activity: Activity, ui: Ui) {
    ui.dialog()
        .title(BandcampStrings.restartTitle)
        .dismissAction(BandcampStrings.restartLater)
        .action(BandcampStrings.restart, Runnable { restart(activity) })
        .show()
}

/** Restarts the way Reseam's settings page does. */
private fun restart(context: Context) {
    try {
        // Settings are saved in the background, and killing the process would drop a pending write.
        // An empty commit() returns once the writes before it are on disk.
        context.getSharedPreferences("reseam." + BandcampSettings.darkMode.bundle, Context.MODE_PRIVATE)
            .edit()
            .commit()
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: error("The app has no launcher activity")
        context.startActivity(Intent.makeRestartActivityTask(launch.component))
        ProcessBuilder("/system/bin/sh", "-c", "kill -9 " + Process.myPid()).start().waitFor()
    } catch (failure: Throwable) {
        logFailure("Restarting the app", failure)
    }
}

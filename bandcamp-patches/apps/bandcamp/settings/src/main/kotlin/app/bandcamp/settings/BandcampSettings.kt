package app.bandcamp.settings

import app.reseam.patch.settings.SettingsGroup
import app.reseam.patch.settings.TakesEffect
import app.reseam.patch.settings.toggle

// Keys are pinned, so renaming a property keeps what the user chose.
object BandcampSettings : SettingsGroup(BandcampStrings) {
    val darkMode by toggle(default = true, key = "bandcamp.dark_mode")
    val hideHiddenItems by toggle(
        default = true,
        key = "bandcamp.hide_hidden_items",
        takesEffect = TakesEffect.IMMEDIATELY,
    )
    val openLinks by toggle(
        default = true,
        key = "bandcamp.open_links",
        takesEffect = TakesEffect.IMMEDIATELY,
    )
    val gaplessPlayback by toggle(
        default = true,
        key = "bandcamp.gapless_playback",
        takesEffect = TakesEffect.IMMEDIATELY,
    )
}

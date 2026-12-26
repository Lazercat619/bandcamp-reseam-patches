import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

extension {
    name = "extensions/fixes.mpe"
}

android {
    namespace = "app.bandcamp.fixes"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    // The Reseam patches' extension code, compiled where it is so both ports share one copy.
    sourceSets.getByName("main").kotlin.srcDir(
        "../../../bandcamp-patches/apps/bandcamp/extensions/fixes/src/main/kotlin",
    )
}

// Built on Reseam's settings page, so this port has its own (SettingsDialog.kt).
tasks.withType<KotlinCompile>().configureEach {
    exclude("**/SettingsPage.kt", "**/SettingsRow.kt")
}

dependencies {
    compileOnly(project(":stubs"))
}

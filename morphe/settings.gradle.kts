rootProject.name = "bandcamp-patches-for-morphe"

pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
    }
}

plugins {
    id("software.morphe.patches") version "2.3.1"
}

configure<app.morphe.patches.gradle.SettingsExtension> {
    extensions {
        proguardFiles(rootProject.projectDir.resolve("extensions/proguard-rules.pro").toString())
    }
}

// Compile-only stubs of the app's classes. Not under extensions/, so the plugin doesn't build them as one.
include(":stubs")

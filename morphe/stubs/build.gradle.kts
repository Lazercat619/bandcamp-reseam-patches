// The app classes the extension calls. Compiled against, never shipped.
plugins {
    `java-library`
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

val sdk = providers.environmentVariable("ANDROID_HOME").orElse(providers.environmentVariable("ANDROID_SDK_ROOT"))

sourceSets.main {
    java.setSrcDirs(listOf("../../bandcamp-patches/apps/bandcamp/extensions/fixes/src/stubs/java"))
}

dependencies {
    compileOnly(files("${sdk.get()}/platforms/android-36/android.jar"))
}

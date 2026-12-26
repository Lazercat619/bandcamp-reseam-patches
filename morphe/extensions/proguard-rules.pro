# R8 rules shared by all extensions (applied in settings.gradle.kts).

-dontoptimize
-keepattributes *

# The app has a few shrunk kotlin.* classes, and the patcher keeps the app's class on a name clash, which
# would leave extension code calling methods that aren't there. The Kotlin library is renamed out of the way.
-repackageclasses app.bandcamp.fixes.kt

# Extension classes are only called by bytecode that patches add, so R8 sees no uses of them.
# app.reseam only holds the source annotation the shared sources use.
-keep class !kotlin.**,!kotlinx.**,!org.jetbrains.**,!org.intellij.**,!app.reseam.**,** {
    *;
}

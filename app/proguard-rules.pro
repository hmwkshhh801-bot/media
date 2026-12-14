# Media - R8 rules.
# R8 is on for release. Hilt, Media3, Compose, DataStore and AndroidX ship their own
# consumer rules, so this file only carries the app's own exceptions.

# Keep line numbers so a crash report stays readable.
-keepattributes SourceFile,LineNumberTable

# The crash handler and the startup provider are named in the manifest; R8 keeps
# manifest classes, but the handler also needs its own frames to survive so the text
# it writes stays readable.
-keep class com.example.wasaeti.CrashLogger { *; }
-keep class com.example.wasaeti.CrashInitProvider { *; }

# Hilt generates code that is reached through the generated component only; nothing
# here is loaded by name, but keeping the annotations avoids stripped generic data.
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault

# Media3 reads some renderer and extractor classes by name.
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# The vault writes JSON with org.json, which is part of the platform.
-dontwarn org.json.**

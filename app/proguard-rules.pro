# Media - R8 rules.
# Minification is off in this phase (app/build.gradle.kts). When it is switched on
# in phase 13, Room, Hilt, Media3 and Coil ship their own consumer rules, so this
# file only needs app-specific additions.

# Keep line numbers so a crash report stays readable.
-keepattributes SourceFile,LineNumberTable

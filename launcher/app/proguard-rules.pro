# Shrink and optimise, but keep class and method names: the size win comes from dropping unused
# AndroidX code, not from renaming, and readable stack traces matter more in a sideloaded app
# where crash reports arrive as screenshots.
-dontobfuscate

# SLF4J selects the no-op provider by its configured class name.
-keep class org.slf4j.nop.** { *; }

# EnumMap reflects values() on Android; retain JmDNS enum factories in release APKs.
-keep enum javax.jmdns.** { *; }

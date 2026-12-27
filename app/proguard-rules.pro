# Nothing Glyph Matrix SDK (com.nothing.ketchum).
# It binds to Nothing OS's Glyph service and ships without consumer keep rules, so keep it intact
# rather than risk renaming something the system service or binder interface depends on.
-keep class com.nothing.ketchum.** { *; }
-keep interface com.nothing.ketchum.** { *; }
-dontwarn com.nothing.ketchum.**

# libadb uses SPAKE2 through JNI; the native library registers these methods by original class and method names.
-keep class io.github.muntashirakon.crypto.spake2.** { *; }

# Keep line numbers in release crash stack traces (file names are still obfuscated).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Gson
-keepattributes Signature
-keepattributes *Annotation*
# Persisted/synced classes: field names ARE the JSON keys, so they must never be renamed.
# They also carry @androidx.annotation.Keep; this package rule stays as a second net.
-keep class com.discgolf.ljubljana.data.** { *; }
-keep class com.google.gson.** { *; }
# TypeToken subclasses (object : TypeToken<List<GameRecord>>() {}) must keep their generic
# signature under R8 full mode, or Gson throws at runtime in release builds only.
-keep,allowobfuscation,allowshrinking class * extends com.google.gson.reflect.TypeToken

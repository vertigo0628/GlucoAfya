# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in defaultProguardFile.

# OkHttp rules
-dontwarn okhttp3.**
-dontwarn okio.**
-keep class okhttp3.** { *; }

# Kotlin Coroutines & JSON
-keepclassmembers class kotlinx.coroutines.** { *; }
-keepclassmembers class org.json.** { *; }

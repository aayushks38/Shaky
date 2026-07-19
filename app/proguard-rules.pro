# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in the Android SDK proguard/proguard-android-optimize.txt

# Keep Timber
-dontwarn org.jetbrains.annotations.**

# Keep all model classes (prevent field stripping)
-keep class com.nova.shaky.model.** { *; }

# Keep service classes
-keep class com.nova.shaky.service.** { *; }

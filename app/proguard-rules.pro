# ArtistryBook ProGuard rules.
# Minification is disabled by default in build.gradle.kts. If you enable it for a
# release build, these rules keep Firebase model classes and Hilt generated code safe.

# Keep Firestore data model classes (reflection-based (de)serialization).
-keepclassmembers class com.shena.mybookings.data.model.** {
  <init>();
  <fields>;
}
-keep class com.shena.mybookings.data.model.** { *; }

# Firebase
-keepattributes Signature
-keepattributes *Annotation*
-keepclassmembers class com.google.firebase.** { *; }

# Kotlin coroutines
-dontwarn kotlinx.coroutines.**

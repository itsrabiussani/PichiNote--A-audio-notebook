# Add project specific ProGuard rules here.

# Keep Room entities
-keep class com.pichipie.pichinote.data.model.** { *; }

# Keep data classes used by Gson/serialization
-keepclassmembers class com.pichipie.pichinote.data.model.** {
    <init>(...);
}

# Media3
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Biometric
-keep class androidx.biometric.** { *; }

# Kotlin coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# Keep the application class
-keep class com.pichipie.pichinote.PichiNoteApp { *; }

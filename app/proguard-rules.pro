# Ramakoti ProGuard rules.

# Preserve Kotlin metadata for reflection-based APIs.
-keep class kotlin.Metadata { *; }

# Room: keep entities and DAOs (also handled by Room's own consumer rules).
-keep class com.ramakoti.app.data.database.entity.** { *; }

# Hilt / Dagger generated classes.
-keep class dagger.hilt.** { *; }
-keep class * extends dagger.hilt.android.HiltAndroidApp
-keep class hilt_aggregated_deps.** { *; }

# Kotlinx Serialization keeps @Serializable metadata via companion Serializer.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.ramakoti.app.**$$serializer { *; }
-keepclassmembers class com.ramakoti.app.** {
    *** Companion;
}
-keepclasseswithmembers class com.ramakoti.app.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# WorkManager
-keep class * extends androidx.work.Worker
-keep class * extends androidx.work.CoroutineWorker
-keep class * extends androidx.work.ListenableWorker

# Compose Navigation type-safe args use Kotlinx Serialization.
-keep class androidx.navigation.** { *; }

# Keep application class name.
-keep class com.ramakoti.app.RamakotiApp { *; }

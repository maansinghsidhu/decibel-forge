# R8 / ProGuard keep rules for DecibelForge (io.appfactory.decibelforge)
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-dontwarn kotlin.annotations.jvm.**

# kotlinx.serialization
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-dontwarn kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class io.appfactory.decibelforge.**.**$$serializer { *; }
-keepclassmembers class io.appfactory.decibelforge.**.** {
    *** Companion;
}
-keepclasseswithmembers class io.appfactory.decibelforge.**.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

# Domain models & reports
-keep class io.appfactory.decibelforge.domain.model.** { *; }
-keep class io.appfactory.decibelforge.domain.engine.SignedAcousticJsonReport { *; }

# Room entities, DAOs, database & type converters
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keep class io.appfactory.decibelforge.data.local.db.AcousticConverters { *; }
-keep class io.appfactory.decibelforge.data.local.db.AcousticSessionWithDetails { *; }

# Jetpack Glance AppWidget & Android components
-keep class io.appfactory.decibelforge.platform.DecibelGlanceWidget { *; }
-keep class io.appfactory.decibelforge.platform.DecibelGlanceWidgetReceiver { *; }
-keep class io.appfactory.decibelforge.platform.QuickMeterTileService { *; }
-keep class io.appfactory.decibelforge.platform.AcousticLoggingService { *; }
-keep class io.appfactory.decibelforge.platform.PlatformAccountAuthRepository { *; }
-keep class io.appfactory.decibelforge.platform.PlatformCloudSyncRepository { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }

# Coroutines & Play fallback safety
-dontwarn kotlinx.coroutines.debug.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn io.grpc.**
-dontwarn com.google.protobuf.**

# Play Billing v8 & Firebase / Guava R8 rules
-keep class com.android.billingclient.api.** { *; }
-dontwarn com.android.billingclient.api.**
-dontwarn com.google.android.gms.**
-dontwarn com.google.common.**
-dontwarn org.checkerframework.**
-dontwarn org.codehaus.mojo.animal_sniffer.**

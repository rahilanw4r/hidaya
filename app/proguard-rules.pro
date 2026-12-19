# ProGuard / R8 rules for Hidaya

# Preserve readable line numbers and source filenames in release stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve annotations used by Hilt, Room, and kotlinx.serialization
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# kotlinx.serialization runtime & generated serializers
-keep,includedescriptorclasses class com.bootscreen.hidaya.**$$serializer { *; }
-keepclassmembers class com.bootscreen.hidaya.** {
    *** Companion;
}
-keepclasseswithmembers class com.bootscreen.hidaya.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

# WorkManager & HiltWorker reflective constructors
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(...);
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(...);
}

# Room Database & DAO generated implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-dontwarn androidx.room.paging.**

# Media3 & MediaSessionService
-keep class androidx.media3.session.** { *; }
-keep class com.bootscreen.hidaya.audio.** { *; }

# Adhan2 & kotlinx-datetime
-dontwarn kotlinx.datetime.**
-dontwarn org.slf4j.**

# Google Play Billing & AdMob / UMP Consent
-keep class com.android.billingclient.api.** { *; }
-dontwarn com.google.android.gms.ads.**

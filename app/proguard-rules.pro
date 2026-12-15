# Keep Android launcher entry points, services, Room entities, and LibretroDroid lifecycle hooks intact under R8.
-keepattributes *Annotation*
-keep class org.medhatk.vela.MainActivity { *; }
-keep class org.medhatk.vela.VelaApplication { *; }
-keep class org.medhatk.vela.media.VelaMusicService { *; }
-keep class org.medhatk.vela.extras.VelaAccessibilityService { *; }
-keep class org.medhatk.vela.extras.VelaMediaListenerService { *; }
-keep class org.medhatk.vela.ui.emulator.EmulatorActivity { *; }
-keep class org.medhatk.vela.data.db.** { *; }
-keep class com.swordfish.libretrodroid.** { *; }
-keepclassmembers class com.swordfish.libretrodroid.** {
    @androidx.lifecycle.OnLifecycleEvent *;
}
-dontwarn org.bouncycastle.**

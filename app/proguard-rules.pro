# Keep Android launcher entry points, services, and Room entities intact under R8 minification.
-keep class org.medhatk.vela.MainActivity { *; }
-keep class org.medhatk.vela.VelaApplication { *; }
-keep class org.medhatk.vela.media.VelaMusicService { *; }
-keep class org.medhatk.vela.extras.VelaAccessibilityService { *; }
-keep class org.medhatk.vela.extras.VelaMediaListenerService { *; }
-keep class org.medhatk.vela.ui.emulator.EmulatorActivity { *; }
-keep class org.medhatk.vela.data.db.** { *; }
-keep class com.swordfish.libretrodroid.** { *; }
-dontwarn org.bouncycastle.**

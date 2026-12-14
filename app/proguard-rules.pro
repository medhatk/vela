# Keep Android launcher entry points and domain models intact when R8 minifies release builds.
-keep class org.medhatk.vela.MainActivity { *; }
-keep class org.medhatk.vela.VelaApplication { *; }

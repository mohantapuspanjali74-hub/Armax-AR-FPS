# Preserve optional ARCore reflection hooks
-keep class com.google.ar.core.** { *; }
-dontwarn com.google.ar.core.**

# Preserve MediaPipe JNI bindings
-keep class com.google.mediapipe.** { *; }

# Preserve Google Filament JNI & gltfio bindings
-keep class com.google.android.filament.** { *; }

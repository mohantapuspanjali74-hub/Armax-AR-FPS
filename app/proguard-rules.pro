# ==============================================================================
# Armax (com.promyth74.armax) — Production R8 / ProGuard Rules
# Created by promyth 74
# ==============================================================================

# Preserve line numbers and basic attributes for diagnostics & serialization
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# Keep BuildConfig fields
-keep class com.promyth74.armax.BuildConfig { *; }

# Keep native JNI entry points globally
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}

# ------------------------------------------------------------------------------
# MediaPipe Tasks Vision & Protobuf (100% Offline Pose Hit Detection)
# ------------------------------------------------------------------------------
-keep class com.google.mediapipe.** { *; }
-dontwarn com.google.mediapipe.**

-keep class com.google.protobuf.** { *; }
-keep class * extends com.google.protobuf.GeneratedMessageLite { *; }
-dontwarn com.google.protobuf.**

# ------------------------------------------------------------------------------
# Google Filament / SceneView & gltfio (Translucent 3D .glb Rendering)
# ------------------------------------------------------------------------------
-keep class com.google.android.filament.** { *; }
-dontwarn com.google.android.filament.**

# ------------------------------------------------------------------------------
# Optional Google ARCore SDK (never breaks non-ARCore devices like OPPO F11)
# ------------------------------------------------------------------------------
-keep class com.google.ar.core.** { *; }
-dontwarn com.google.ar.core.**

# ------------------------------------------------------------------------------
# kotlinx.serialization (@Serializable models, Companion serializers & routes)
# ------------------------------------------------------------------------------
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault

-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}

-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    *** serializer(...);
}

-keep,includedescriptorclasses class com.promyth74.armax.**$$serializer { *; }
-keepclassmembers class com.promyth74.armax.** {
    *** Companion;
}
-keepclasseswithmembers class com.promyth74.armax.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-dontwarn kotlinx.serialization.**

# ------------------------------------------------------------------------------
# Armax LAN / Network Packets & Serialized Data Models
# ------------------------------------------------------------------------------
-keep class com.promyth74.armax.network.** { *; }
-keep class com.promyth74.armax.lan.** { *; }
-keep class com.promyth74.armax.hud.** { *; }
-keep class com.promyth74.armax.assets.ModelTransform { *; }

# ------------------------------------------------------------------------------
# ZXing Offline QR Pairing & CameraX
# ------------------------------------------------------------------------------
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

-keep class com.journeyapps.barcodescanner.** { *; }
-dontwarn com.journeyapps.barcodescanner.**

-keep class androidx.camera.** { *; }
-dontwarn androidx.camera.**

# ------------------------------------------------------------------------------
# Google Play Services Location (Optional GNSS Radar)
# ------------------------------------------------------------------------------
-keep class com.google.android.gms.location.** { *; }
-dontwarn com.google.android.gms.location.**
-dontwarn com.google.android.gms.common.**

# ------------------------------------------------------------------------------
# Kotlin Coroutines / Metadata safety
# ------------------------------------------------------------------------------
-dontwarn kotlin.Metadata
-dontwarn kotlinx.coroutines.**
-dontwarn org.slf4j.**
-dontwarn com.google.auto.value.**
-dontwarn autovalue.shaded.**
-dontwarn javax.lang.model.SourceVersion
-dontwarn javax.lang.model.element.Element
-dontwarn javax.lang.model.type.TypeMirror
-dontwarn javax.lang.model.type.TypeVisitor
-dontwarn javax.lang.model.util.SimpleTypeVisitor8

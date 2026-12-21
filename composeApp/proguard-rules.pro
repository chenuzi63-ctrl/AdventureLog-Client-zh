# R8 / ProGuard rules for the Release APK build.
#
# Preserves reflection, JNI bridges, ServiceLoader targets, Koin KClass identities,
# kotlinx.serialization metadata, MapLibre FFI/Android callbacks, and Miuix 0.9.4 components.

# --- General attributes & crash stacktrace readability -------------------------------------
-keepattributes *Annotation*, InnerClasses, EnclosingMethod, Signature, RuntimeVisibleAnnotations, RuntimeInvisibleAnnotations, AnnotationDefault, SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# --- kotlinx.serialization -----------------------------------------------------------------
# Generated $$serializer nested classes, Companion.serializer() entry points, and Serializable
# enums/hierarchies looked up reflectively or through descriptor metadata.
-keepclassmembers class **$$serializer {
    *;
}
-keepclasseswithmembers class * {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
    public static kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}
-if @kotlinx.serialization.Serializable class ** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers class <1> {
    public static <1>[] values();
    public static <1> valueOf(java.lang.String);
}
-keep,includedescriptorclasses class com.desarrollodroide.adventurelog.**$$serializer { *; }
-keep,includedescriptorclasses class com.adventurelog.china.**$$serializer { *; }
-dontnote kotlinx.serialization.**
-dontwarn kotlinx.serialization.**

# Application serializable contracts, DTOs, domain models, offline cache envelopes, and Nav3 keys
-keep @kotlinx.serialization.Serializable class com.adventurelog.china.** { *; }
-keep @kotlinx.serialization.Serializable class com.desarrollodroide.adventurelog.** { *; }
-keep class com.adventurelog.china.contract.** { *; }
-keep class com.desarrollodroide.adventurelog.core.model.** { *; }
# Network DTOs are covered by the @Serializable keep rule above; preserve just the serializable
# contracts here instead of retaining API clients and transport internals wholesale.
-keep @kotlinx.serialization.Serializable class com.desarrollodroide.adventurelog.core.network.** { *; }
-keepclassmembers class com.desarrollodroide.adventurelog.core.network.** {
    static **$Companion Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshot { *; }
-keep class com.desarrollodroide.adventurelog.core.data.cache.OfflineSnapshot$** { *; }
-keep class com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.data.** { *; }

# --- Ktor Client, OkHttp & Coroutines ------------------------------------------------------
# Ktor resolves HTTP engines via ServiceLoader; OkHttp references optional JVM TLS providers.
-keep class io.ktor.client.engine.** { *; }
-keep class * implements io.ktor.client.HttpClientEngineContainer { *; }
-keep class * implements io.ktor.client.engine.HttpClientEngineFactory { *; }
-keepclassmembers class io.ktor.** {
    volatile <fields>;
}
-dontwarn io.ktor.**
-dontwarn org.slf4j.**
-dontwarn kotlinx.io.**

-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
-dontwarn kotlinx.coroutines.**

# Coil 3 Ktor network fetcher & decoder ServiceLoader targets
-keep class * implements coil3.util.FetcherServiceLoaderTarget { *; }
-keep class * implements coil3.util.DecoderServiceLoaderTarget { *; }
-dontwarn coil3.**

# --- Koin Dependency Injection -------------------------------------------------------------
# Keep Koin runtime intact and prevent R8 horizontal class merging from collapsing distinct
# ViewModels, UseCases, or Repositories onto the same KClass key in Koin's registry.
-keep class org.koin.** { *; }
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keepnames class * extends androidx.lifecycle.ViewModel
-keepnames class * implements org.koin.core.component.KoinComponent
-keepnames class com.desarrollodroide.adventurelog.core.domain.usecase.**
-keepnames class com.desarrollodroide.adventurelog.core.domain.repository.**
-keepnames class com.desarrollodroide.adventurelog.core.data.**
-dontwarn org.koin.**

# --- MapLibre Android SDK & MapLibre Compose / Native FFI ----------------------------------
# Keep all JNI native method bindings, FFI bridges, rustls platform verifier callbacks,
# GeoJSON spatialk serializers, and MapLibre SDK classes.
-keepclasseswithmembernames,includedescriptorclasses class * {
    native <methods>;
}
-keep,includedescriptorclasses class org.maplibre.nativeffi.** { *; }
-keep,includedescriptorclasses class org.maplibre.compose.mlnffi.** { *; }
-keep class org.maplibre.compose.** { *; }
-keep class org.maplibre.spatialk.** { *; }
-keep class org.maplibre.android.** { *; }
-keep class org.maplibre.geojson.** { *; }
-dontwarn org.maplibre.**

# --- Miuix 0.9.4 (UI, Preference, Squircle, Shader) & Compose -----------------------------
# Protect miuix-squircle, AGSL RuntimeShader / RenderEffect interop, and core UI
# components while still allowing R8 to tree-shake unused extended vector icons in miuix-icons.
-keep class top.yukonga.miuix.kmp.squircle.** { *; }
-keep class top.yukonga.miuix.kmp.shader.** { *; }
-keep class top.yukonga.miuix.kmp.basic.** { *; }
-keep class top.yukonga.miuix.kmp.preference.** { *; }
-keep class top.yukonga.miuix.kmp.theme.** { *; }
-keep class top.yukonga.miuix.kmp.overlay.** { *; }
-keep class top.yukonga.miuix.kmp.popup.** { *; }
-keep class top.yukonga.miuix.kmp.window.** { *; }
-keep class top.yukonga.miuix.kmp.layout.** { *; }
-keep class top.yukonga.miuix.kmp.menu.** { *; }
-keep class top.yukonga.miuix.kmp.anim.** { *; }
-keep class top.yukonga.miuix.kmp.color.** { *; }
-keep class top.yukonga.miuix.kmp.interfaces.** { *; }
-keep class top.yukonga.miuix.kmp.utils.** { *; }
-keepnames class top.yukonga.miuix.kmp.icon.**
-dontwarn top.yukonga.miuix.kmp.**
-dontwarn androidx.compose.**

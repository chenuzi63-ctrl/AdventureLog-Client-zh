@file:OptIn(ExperimentalKotlinGradlePluginApi::class)

import org.jetbrains.kotlin.compose.compiler.gradle.ComposeFeatureFlag
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.jetbrainsCompose)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.parcelize)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }
    
    sourceSets {

        androidMain.dependencies {
            // The Compose UI is Android only; iOS draws SwiftUI over the same ViewModels.
            implementation(projects.core.resources)
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.ui)
            implementation(libs.androidx.compose.material3)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
            implementation(libs.navigation.compose)
            implementation(libs.koin.compose)
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor)
            implementation(compose.preview)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.activity.ktx)
            implementation(libs.koin.android)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.kotlinx.coroutines.android)
        }

        commonMain.dependencies {
            api(projects.feature.login)
            api(projects.feature.home)
            api(projects.feature.locations)
            api(projects.feature.settings)
            api(projects.feature.detail)
            api(projects.feature.ui)
            api(projects.feature.calendar)
            api(projects.feature.collections)
            api(projects.feature.world)
            api(projects.feature.map)
            api(projects.core.model)
            api(projects.core.domain)
            implementation(projects.core.data)

            api(libs.koin.core)

            implementation(libs.ktor.client.core)

            implementation(libs.filekit.core)
        }
    }
}

android {
    namespace = "com.desarrollodroide.adventurelog"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.desarrollodroide.adventurelog"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = (findProperty("versionCode") as String).toInt()
        versionName = findProperty("versionName") as String
    }
    // Single GMS-free Android distribution flavor powered exclusively by MapLibre.
    flavorDimensions += "distribution"
    productFlavors {
        create("fdroid") {
            dimension = "distribution"
            ndk {
                abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
            }
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    // The keystore never lives in this repository. CI writes it from a secret and passes the
    // credentials as environment variables; a machine without them simply builds unsigned, so a
    // clone still compiles for anyone who is not publishing.
    val keystorePath: String? = System.getenv("KEYSTORE_PATH")

    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = System.getenv("RELEASE_STORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-DEBUG"
            resValue("string", "app_name", "AdventureLog (Dev)")
        }
        getByName("release") {
            // Play flagged both consequences of leaving this off: no mapping file for crash
            // reports, and a download larger than it needs to be.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (keystorePath != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
        // AGP 9 turns this off by default; the debug build type sets app_name through it.
        resValues = true
    }
    // AGP signs an encrypted list of the app's dependencies into every APK. F-Droid rejects
    // that opaque block, and the fdroid APK on the GitHub release is the binary it checks.
    // The bundle keeps it: Play reads it from the AAB.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    dependencies {
        debugImplementation(compose.uiTooling)
    }
}

// The universal fdroid APK compresses its native libraries: stored uncompressed (AGP's default,
// right for Play's per-device splits) MapLibre alone would add ~45 MB to the download.
androidComponents {
    onVariants(selector().withFlavor("distribution" to "fdroid")) { variant ->
        variant.packaging.jniLibs.useLegacyPackaging.set(true)
    }
}

composeCompiler {
    // Compose is compiled for Android only (see ComposeMultiplatformConventionPlugin).
    targetKotlinPlatforms.set(setOf(KotlinPlatformType.androidJvm))
    featureFlags = setOf(
        ComposeFeatureFlag.OptimizeNonSkippingGroups
    )
}
plugins {
    kotlin("multiplatform")
    id("com.android.application")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.gms.google-services")
}

kotlin {
    androidTarget()
    sourceSets {
        commonMain.dependencies {
            implementation(project(":shared"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.7.1")
        }
        androidMain.dependencies {
            implementation("androidx.activity:activity-compose:1.10.1")
            implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.0")
            implementation("app.cash.sqldelight:android-driver:2.0.2")
            implementation("com.google.android.gms:play-services-auth:22.0.0")
            implementation("androidx.work:work-runtime-ktx:2.10.1")
            implementation("com.squareup.okhttp3:okhttp:4.12.0")

            implementation(platform("com.google.firebase:firebase-bom:33.16.0"))
            implementation("com.google.firebase:firebase-auth")
            implementation("com.google.firebase:firebase-firestore")
            implementation("androidx.credentials:credentials:1.3.0")
            implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
            implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")
        }
    }
}

android {
    namespace = "com.alfamaniya.ghestyar"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.alfamaniya.ghestyar"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    val debugStorePassword = providers.environmentVariable("GHESYAR_DEBUG_STORE_PASSWORD").orNull
    val debugKeyAlias = providers.environmentVariable("GHESYAR_DEBUG_KEY_ALIAS").orNull
    val debugKeyPassword = providers.environmentVariable("GHESYAR_DEBUG_KEY_PASSWORD").orNull
    val hasStableDebugSigning = !debugStorePassword.isNullOrBlank() &&
        !debugKeyAlias.isNullOrBlank() &&
        !debugKeyPassword.isNullOrBlank()
    val requestedTasks = gradle.startParameter.taskNames
    val requestsApkOrBundle = requestedTasks.any {
        it.contains("assemble", ignoreCase = true) ||
            it.contains("bundle", ignoreCase = true)
    }

    if (!hasStableDebugSigning && requestsApkOrBundle) {
        error(
            "Stable debug signing is required to build an APK. Configure " +
                "GHESYAR_DEBUG_STORE_PASSWORD, GHESYAR_DEBUG_KEY_ALIAS and " +
                "GHESYAR_DEBUG_KEY_PASSWORD in the build environment."
        )
    }

    if (hasStableDebugSigning) {
        signingConfigs {
            create("stableDebug") {
                storeFile = rootProject.file("composeApp/ghestyar-debug.keystore")
                storePassword = debugStorePassword
                keyAlias = debugKeyAlias
                keyPassword = debugKeyPassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            if (hasStableDebugSigning) {
                signingConfig = signingConfigs.getByName("stableDebug")
            }
        }
    }
}

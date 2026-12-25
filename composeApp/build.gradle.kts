plugins {
    kotlin("multiplatform")
    id("com.android.application")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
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
            implementation("io.github.faridsolgi:persianDateTime:0.0.3")
        }
        androidMain.dependencies {
            implementation("androidx.activity:activity-compose:1.10.1")
            implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.0")
            implementation("app.cash.sqldelight:android-driver:2.0.2")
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

    signingConfigs {
        create("stableDebug") {
            storeFile = rootProject.file("composeApp/ghestyar-debug.keystore")
            storePassword = System.getenv("GHESYAR_DEBUG_STORE_PASSWORD")
                ?: error("GHESYAR_DEBUG_STORE_PASSWORD is required for a stable debug signature")
            keyAlias = System.getenv("GHESYAR_DEBUG_KEY_ALIAS")
                ?: error("GHESYAR_DEBUG_KEY_ALIAS is required for a stable debug signature")
            keyPassword = System.getenv("GHESYAR_DEBUG_KEY_PASSWORD")
                ?: error("GHESYAR_DEBUG_KEY_PASSWORD is required for a stable debug signature")
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("stableDebug")
        }
    }
}

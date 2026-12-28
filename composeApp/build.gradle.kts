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
        }
        androidMain.dependencies {
            implementation("androidx.activity:activity-compose:1.10.1")
            implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.0")
            implementation("app.cash.sqldelight:android-driver:2.0.2")
            implementation("com.google.android.gms:play-services-auth:22.0.0")
            implementation("androidx.work:work-runtime-ktx:2.10.1")
            implementation("com.squareup.okhttp3:okhttp:4.12.0")

        }
    }
}

android {
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    namespace = "com.alfamaniya.ghestyar"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.alfamaniya.ghestyar"
        minSdk = 24
        targetSdk = 35
        val appVersionName = providers.gradleProperty("ghestyar.versionName").get()
        val appVersionCode = providers.gradleProperty("ghestyar.versionCode").get().toIntOrNull()
            ?: error("ghestyar.versionCode must be a positive integer.")
        val semanticVersionPattern = Regex("""^\d+\.\d+\.\d+(?:-[0-9A-Za-z.-]+)?(?:\+[0-9A-Za-z.-]+)?$""")
        require(semanticVersionPattern.matches(appVersionName)) {
            "ghestyar.versionName must follow Semantic Versioning (MAJOR.MINOR.PATCH)."
        }
        require(appVersionCode > 0) { "ghestyar.versionCode must be a positive integer." }
        versionCode = appVersionCode
        versionName = appVersionName
    }

    // The same project-owned keystore signs both debug and release APKs/AABs.
    val signingStorePassword = providers.environmentVariable("GHESYAR_RELEASE_STORE_PASSWORD").orNull
    val signingKeyAlias = providers.environmentVariable("GHESYAR_RELEASE_KEY_ALIAS").orNull
    val signingKeyPassword = providers.environmentVariable("GHESYAR_RELEASE_KEY_PASSWORD").orNull
    val signingStoreFile = rootProject.file("composeApp/ghestyar-release.keystore")
    val hasProjectSigning = !signingStorePassword.isNullOrBlank() &&
        !signingKeyAlias.isNullOrBlank() &&
        !signingKeyPassword.isNullOrBlank() &&
        signingStoreFile.isFile

    val requestedTasks = gradle.startParameter.taskNames
    val requestsApkOrBundle = requestedTasks.any {
        it.contains("assemble", ignoreCase = true) ||
            it.contains("bundle", ignoreCase = true)
    }
    val requestsReleaseArtifact = requestedTasks.any {
        (it.contains("assemble", ignoreCase = true) ||
            it.contains("bundle", ignoreCase = true)) &&
            it.contains("release", ignoreCase = true)
    }

    if (!hasProjectSigning && requestsApkOrBundle) {
        error(
            "Project signing is required to build an APK/AAB. Configure " +
                "GHESYAR_RELEASE_STORE_PASSWORD, GHESYAR_RELEASE_KEY_ALIAS, " +
                "GHESYAR_RELEASE_KEY_PASSWORD and provide " +
                "composeApp/ghestyar-release.keystore."
        )
    }

    signingConfigs {
        if (hasProjectSigning) {
            create("ghestyar") {
                storeFile = signingStoreFile
                storePassword = signingStorePassword
                keyAlias = signingKeyAlias
                keyPassword = signingKeyPassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            if (hasProjectSigning) {
                signingConfig = signingConfigs.getByName("ghestyar")
            }
        }
        getByName("release") {
            if (hasProjectSigning) {
                signingConfig = signingConfigs.getByName("ghestyar")
            }
        }
    }
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.4")
}

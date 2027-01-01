plugins {
    kotlin("multiplatform")
    id("com.android.application")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

val androidTestKotlinStdlib by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
    isTransitive = false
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
            implementation("net.zetetic:sqlcipher-android:4.22.0@aar")
            implementation("androidx.sqlite:sqlite:2.7.0")
            implementation("com.google.android.gms:play-services-auth:22.0.0")
            implementation("androidx.work:work-runtime-ktx:2.10.1")
            implementation("com.squareup.okhttp3:okhttp:4.12.0")
        }
        androidUnitTest.dependencies {
            implementation(kotlin("test"))
            implementation("junit:junit:4.13.2")
            implementation("org.robolectric:robolectric:4.14.1")
            implementation("app.cash.sqldelight:sqlite-driver:2.0.2")
        }
        androidInstrumentedTest.dependencies {
            implementation("androidx.test:runner:1.6.2")
            implementation("androidx.test:core:1.6.1")
            implementation("androidx.test.ext:junit:1.2.1")
            implementation("junit:junit:4.13.2")
            implementation("net.zetetic:sqlcipher-android:4.22.0@aar")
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
    compileSdk = 36
    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
        manifestPlaceholders["appLabel"] = "قسط‌یار"
    }

    // Debug test APKs and release APKs/AABs must use the same project-owned signing key.
    val signingStorePassword = providers.environmentVariable("GHESYAR_RELEASE_STORE_PASSWORD").orNull
    val signingKeyAlias = providers.environmentVariable("GHESYAR_RELEASE_KEY_ALIAS").orNull
    val signingKeyPassword = providers.environmentVariable("GHESYAR_RELEASE_KEY_PASSWORD").orNull
    val signingStoreFile = rootProject.file("composeApp/ghestyar-release.keystore")
    val hasProjectSigning = !signingStorePassword.isNullOrBlank() &&
        !signingKeyAlias.isNullOrBlank() &&
        !signingKeyPassword.isNullOrBlank() &&
        signingStoreFile.isFile

    signingConfigs {
        create("ghestyar") {
            storeFile = signingStoreFile
            storePassword = signingStorePassword.orEmpty()
            keyAlias = signingKeyAlias.orEmpty()
            keyPassword = signingKeyPassword.orEmpty()
        }
    }

    // Fail before packaging if the shared signing material is missing; never fall back to Android's debug key.
    val requestedTasks = gradle.startParameter.taskNames
        .map { it.substringAfterLast(':') }
    val requestsAndroidArtifact = requestedTasks.any { taskName ->
        taskName.startsWith("assemble", ignoreCase = true) ||
            taskName.startsWith("bundle", ignoreCase = true)
    }
    if (requestsAndroidArtifact && !hasProjectSigning) {
        throw GradleException(
            "The project signing key is required for every Android APK/AAB. Configure " +
                "GHESYAR_RELEASE_STORE_PASSWORD, GHESYAR_RELEASE_KEY_ALIAS, " +
                "GHESYAR_RELEASE_KEY_PASSWORD and provide " +
                "composeApp/ghestyar-release.keystore."
        )
    }

    flavorDimensions += "environment"
    productFlavors {
        create("production") {
            dimension = "environment"
            // Production uses the shared application ID and the standard app label.
        }
        create("staging") {
            dimension = "environment"
            // Staging differs only by its launcher label; identity and version remain identical.
            manifestPlaceholders["appLabel"] = "قسط‌یار (تست)"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("ghestyar")
        }
        getByName("release") {
            signingConfig = signingConfigs.getByName("ghestyar")
        }
    }
}

val sqlCipherAndroidTestJniDir =
    layout.buildDirectory.dir("generated/androidTest/jniLibs")
val extractSqlCipherAndroidTestJni =
    tasks.register<Sync>("extractSqlCipherAndroidTestJni") {
        from({
            configurations.getByName("stagingDebugAndroidTestRuntimeClasspath")
                .filter { it.name.startsWith("sqlcipher-android-") && it.extension == "aar" }
                .map { zipTree(it) }
        }) {
            include("jni/**/*.so")
            eachFile {
                path = path.removePrefix("jni/")
            }
            includeEmptyDirs = false
        }
        into(sqlCipherAndroidTestJniDir)
    }

android.sourceSets.getByName("androidTest").jniLibs.srcDir(sqlCipherAndroidTestJniDir)
tasks.matching { it.name.endsWith("AndroidTestJniLibFolders") }.configureEach {
    dependsOn(extractSqlCipherAndroidTestJni)
}

dependencies {
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.4")
    // AGP omits the KMP stdlib module artifact from the isolated Android test APK.
    add(androidTestKotlinStdlib.name, kotlin("stdlib"))
    androidTestImplementation(files(androidTestKotlinStdlib))
}

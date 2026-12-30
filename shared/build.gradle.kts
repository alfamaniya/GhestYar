plugins {
    kotlin("multiplatform")
    id("com.android.library")
    id("app.cash.sqldelight")
}

kotlin {
    androidTarget()
    sourceSets {
        commonMain.dependencies {
            implementation("app.cash.sqldelight:runtime:2.0.2")
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        androidUnitTest.dependencies {
            implementation("app.cash.sqldelight:sqlite-driver:2.0.2")
        }
        androidMain.dependencies {
            implementation("app.cash.sqldelight:android-driver:2.0.2")
        }
    }
}

android {
    namespace = "com.alfamaniya.ghestyar.shared"
    compileSdk = 35
    defaultConfig { minSdk = 24 }
}

sqldelight {
    databases {
        create("GhestYarDatabase") {
            packageName.set("com.alfamaniya.ghestyar.database")
        }
    }
}

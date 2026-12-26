plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.thumbmiles.app"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.thumbmiles.app"
        // 28 is the first release where scroll events carry their own pixel deltas.
        minSdk = 28
        targetSdk = 36
        versionCode = 13
        versionName = "1.0"
    }

    // The signing key and its password stay out of the source. Without them, release builds use the debug key.
    val sideloadKey = rootProject.file("signing/thumb-miles.keystore")
    val sideloadPassword = rootProject.file("signing/password.txt")
    if (sideloadKey.exists() && sideloadPassword.exists()) {
        val password = sideloadPassword.readText().trim()
        signingConfigs.create("sideload") {
            storeFile = sideloadKey
            storePassword = password
            keyAlias = "thumbmiles"
            keyPassword = password
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("sideload") ?: signingConfigs.getByName("debug")
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.core:core-ktx:1.20.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")

    testImplementation("junit:junit:4.13.2")
}

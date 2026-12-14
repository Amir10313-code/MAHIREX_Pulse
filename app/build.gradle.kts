plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Release signing: when the CI provides a keystore (GitHub Secrets) the APK is signed with
// the owner's own stable key; otherwise it falls back to the debug key so builds never break.
val ksPath: String? = System.getenv("KEYSTORE_PATH")
val hasKeystore: Boolean = ksPath != null && file(ksPath).exists()

android {
    namespace = "com.mahirex.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.mahirex.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 13
        versionName = "2.5"
        setProperty("archivesBaseName", "MAHIREX Pulse")
    }

    signingConfigs {
        if (hasKeystore) {
            create("mahirexRelease") {
                storeFile = file(ksPath!!)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // R8 is OFF by default (current behaviour). Test with: ./gradlew assembleRelease -PenableR8=true
            val r8 = project.findProperty("enableR8") == "true"
            isMinifyEnabled = r8
            isShrinkResources = r8
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = if (hasKeystore) signingConfigs.getByName("mahirexRelease")
            else signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        // Optional Compose compiler metrics: ./gradlew assembleRelease -PcomposeMetrics=true
        if (project.findProperty("composeMetrics") == "true") {
            val out = layout.buildDirectory.dir("compose_metrics").get().asFile.absolutePath
            freeCompilerArgs += listOf(
                "-P", "plugin:androidx.compose.compiler.plugins.kotlin:metricsDestination=$out",
                "-P", "plugin:androidx.compose.compiler.plugins.kotlin:reportsDestination=$out"
            )
        }
    }
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" } // pairs with Kotlin 1.9.24
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")

    // --- Glass UI (Compose is used only for the new screens, hosted through ComposeView) ---
    implementation(platform("androidx.compose:compose-bom:2024.06.00")) // Compose 1.6.8, compileSdk 34
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("dev.chrisbanes.haze:haze:0.7.1") // built with Kotlin 1.9.23 - fits Kotlin 1.9.24

    // --- Glance widgets + periodic refresh ---
    implementation("androidx.glance:glance-appwidget:1.1.0")
    implementation("androidx.glance:glance-material3:1.1.0")
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    // --- Splash screen API (Android 12 style on every version) ---
    implementation("androidx.core:core-splashscreen:1.0.1")
}

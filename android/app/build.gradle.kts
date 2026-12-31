plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "labs.vestacore.kohai"
    compileSdk = 36

    defaultConfig {
        // the public id; the site opens the app by it (APP_PACKAGE in app/main.py)
        applicationId = "labs.vestacore.kohai"
        minSdk = 26 // Android 8
        targetSdk = 36 // Android 16
        versionCode = 30
        versionName = "1.0"
        // phones and tablets are ARM. The x86 copies of the TLS library were for emulators, and added about 6 MB
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    // Release signing comes from the environment (GitHub Actions secrets). No key is ever kept in this folder.
    val ks = System.getenv("ANDROID_KEYSTORE_FILE")
    signingConfigs {
        if (ks != null) create("release") {
            storeFile = file(ks)
            storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("ANDROID_KEY_ALIAS")
            keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
        }
    }
    buildTypes {
        // the test build that is handed out (assembleDebug, the test key) is not debuggable: on a phone with USB debugging
        // nobody can attach a debugger or read the app's files with run-as
        debug {
            isDebuggable = false
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (ks != null) signingConfig = signingConfigs.getByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2025.04.01")
    implementation(bom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    // saved passwords (Google Password Manager and the phone's other password managers): offer and save the sign-in
    implementation("androidx.credentials:credentials:1.5.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    // TLS inside the app with the post-quantum hybrid key exchange (X25519MLKEM768) on every Android version (Net.tls)
    implementation("org.conscrypt:conscrypt-android:2.10.0")
    // QR scanning without Google services: ZXing
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.arapcakelime.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.arapcakelime.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 14
        versionName = "3.1"
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    signingConfigs {
        create("sabit") {
            storeFile = file("kelime.keystore")
            storePassword = "kelime123"
            keyAlias = "kelime"
            keyPassword = "kelime123"
        }
    }

    buildTypes {
        debug { signingConfig = signingConfigs.getByName("sabit") }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("sabit")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    // sherpa-onnx (Piper sesleri için cihaz içi TTS). Dosya CI'da indirilir: app/libs/sherpa-onnx.aar
    implementation(files("libs/sherpa-onnx.aar"))
    // Google ML Kit çeviri (ücretsiz, cihaz içi; dil paketleri ilk kullanımda indirilir)
    implementation("com.google.mlkit:translate:17.0.3")
}

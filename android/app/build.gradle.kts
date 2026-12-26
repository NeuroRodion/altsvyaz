plugins {
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ru.neurorodion.altsvyaz"
    compileSdk = 34

    defaultConfig {
        applicationId = "ru.neurorodion.altsvyaz"
        minSdk = 24
        targetSdk = 34
        versionCode = 11
        versionName = "2.0.9"
    }

    flavorDimensions += "edition"
    productFlavors {
        create("site") {
            dimension = "edition"
            applicationIdSuffix = ".site"
            buildConfigField("boolean", "HAS_PRO_TAB", "true")
            versionNameSuffix = "-site"
        }
        create("rustore") {
            dimension = "edition"
            buildConfigField("boolean", "HAS_PRO_TAB", "false")
            versionNameSuffix = "-rustore"
        }
    }

    signingConfigs {
        create("release") {
            storeFile = file("C:/Users/Admin/Documents/altsvyaz/altsvyaz-keystore.jks")
            storePassword = "AltSvyaz_2026_Key"
            keyAlias = "altsvyaz"
            keyPassword = "AltSvyaz_2026_Key"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
        debug {
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf("-Xcontext-parameters")
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        // Корректная распаковка нативных .so библиотек WebRTC на всех устройствах.
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui:1.7.6")
    implementation("androidx.compose.ui:ui-graphics:1.7.6")
    implementation("androidx.compose.ui:ui-tooling-preview:1.7.6")
    implementation("androidx.compose.material3:material3:1.3.0")
    implementation("androidx.compose.material:material-icons-extended:1.7.6")
    implementation("androidx.navigation:navigation-compose:2.8.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-process:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // QR-код: генерация через ZXing в AuthScreen и сканирование камерой (CameraX + ML Kit).
    implementation("com.google.zxing:core:3.5.3")
    implementation("androidx.camera:camera-core:1.3.4")
    implementation("androidx.camera:camera-camera2:1.3.4")
    implementation("androidx.camera:camera-lifecycle:1.3.4")
    implementation("androidx.camera:camera-view:1.3.4")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")

    // Нативный P2P WebRTC (аудио/видео звонки АльтСвязь 2.0.7) — без WebView и сторонних сайтов.
    implementation("io.getstream:stream-webrtc-android:1.1.3")

    debugImplementation("androidx.compose.ui:ui-tooling:1.7.6")
    debugImplementation("androidx.compose.ui:ui-test-manifest:1.7.6")
}

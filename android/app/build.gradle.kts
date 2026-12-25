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
        versionCode = 2
        versionName = "2.0"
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
            storeFile = file(System.getenv("ALTSVYAZ_KEYSTORE") ?: "altsvyaz-keystore.jks")
            storePassword = System.getenv("ALTSVYAZ_KEYSTORE_PASS") ?: ""
            keyAlias = System.getenv("ALTSVYAZ_KEY_ALIAS") ?: "altsvyaz"
            keyPassword = System.getenv("ALTSVYAZ_KEYSTORE_PASS") ?: ""
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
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

    debugImplementation("androidx.compose.ui:ui-tooling:1.7.6")
    debugImplementation("androidx.compose.ui:ui-test-manifest:1.7.6")
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// GitHub Actions her derlemede numara verir; yerelde 1 olur
val calismaNo = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
val depo = System.getenv("GITHUB_REPOSITORY") ?: ""

android {
    namespace = "com.eren.ytdlpyakalayici"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.eren.ytdlpyakalayici"
        minSdk = 29
        targetSdk = 35
        versionCode = calismaNo
        versionName = "1.0.$calismaNo"
        buildConfigField("String", "GITHUB_DEPO", "\"$depo\"")
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    signingConfigs {
        create("imza") {
            storeFile = file("imza.jks")
            storePassword = "ytdlpyakalayici"
            keyAlias = "yakalayici"
            keyPassword = "ytdlpyakalayici"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("imza")
        }
        debug {
            signingConfig = signingConfigs.getByName("imza")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        jniLibs {
            // youtubedl-android python/ffmpeg'i .so olarak taşır, cihazda açılmaları gerekir
            useLegacyPackaging = true
        }
        resources {
            excludes += setOf("META-INF/DEPENDENCIES", "META-INF/LICENSE*", "META-INF/NOTICE*", "META-INF/*.kotlin_module")
        }
    }
}

dependencies {
    implementation("io.github.junkfood02.youtubedl-android:library:0.17.2")
    implementation("io.github.junkfood02.youtubedl-android:ffmpeg:0.17.2")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
}

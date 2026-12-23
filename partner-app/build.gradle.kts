import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

android {
    namespace = "com.hingoli.delivery"
    compileSdk = 36

    signingConfigs {
        create("release") {
            storeFile = file("hellohingoli-keystore")
            storePassword = "Som@1973"
            keyAlias = "hellohingoli-keystore"
            keyPassword = "Som@1973"
        }
    }

    defaultConfig {
        applicationId = "com.hellohingoli.info"
        minSdk = 26
        targetSdk = 36
        versionCode = 10
        versionName = "2.0.6"

        val localPropsFile = rootProject.file("local.properties")
        val localMapsApiKey = if (localPropsFile.exists()) {
            localPropsFile.readLines()
                .firstOrNull { line -> line.substringBefore("=").trim() == "MAPS_API_KEY" }
                ?.substringAfter("=")?.trim()?.takeIf { it.isNotBlank() }
        } else null
        val mapsApiKey = localMapsApiKey
            ?: (project.findProperty("MAPS_API_KEY") as String?)?.takeIf { value -> value.isNotBlank() }
            ?: System.getenv("MAPS_API_KEY")?.takeIf { value -> value.isNotBlank() }
            ?: ""
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
        buildConfigField("String", "MAPS_API_KEY", "\"$mapsApiKey\"")

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a")
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            configure<CrashlyticsExtension> {
                mappingFileUploadEnabled = false
            }
            buildConfigField("String", "API_BASE_URL", "\"https://hingoliconnect.in/api/v1/\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("release")
            buildConfigField("String", "API_BASE_URL", "\"https://hingoliconnect.in/api/v1/\"")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    
    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    lint {
        abortOnError = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // Shared core module (config, API envelopes, brand palette)
    implementation(project(":core"))

    // Core Android
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation("androidx.appcompat:appcompat:1.6.1")
    
    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    
    // Navigation
    implementation(libs.androidx.navigation.compose)
    
    // ViewModel
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    
    // Hilt
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    ksp(libs.hilt.compiler)
    
    // Retrofit
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)

    // Google Maps (live Rider & Delivery Boy pickup/drop screens)
    implementation("com.google.android.gms:play-services-maps:19.0.0")
    implementation("com.google.maps.android:maps-compose:6.1.2")

    // Google Identity Phone Number Hint API (zero-permission Dual-SIM selector)
    implementation("com.google.android.gms:play-services-auth:21.0.0")

    // Firebase Cloud Messaging + Analytics + Crashlytics + Realtime Database offload
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.database)
    implementation(libs.firebase.messaging)
    
    // DataStore
    implementation(libs.datastore.preferences)
    
    // Note: Firebase/google-services removed for com.hellohingoli.info (unused in partner-app/src/)
    // Re-add after registering com.hellohingoli.info in Firebase Console project hellohingoliapp
    
    // Coil for images
    implementation(libs.coil.compose)

    // Media3 ExoPlayer for prefetched popup video ads
    implementation("androidx.media3:media3-exoplayer:1.2.1")
    implementation("androidx.media3:media3-ui:1.2.1")
    implementation("androidx.media3:media3-common:1.2.1")

    // Live GPS location for Auto/Cab/Tempo captains
    implementation("com.google.android.gms:play-services-location:21.1.0")

    // WebRTC real-time in-app voice calling (16 KB page-size aligned)
    implementation("io.getstream:stream-webrtc-android:1.3.10")

    // Testing
    debugImplementation(libs.androidx.ui.tooling)
}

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
    namespace = "com.hingoli.hub"
    compileSdk = 36

    signingConfigs {
        create("release") {
            storeFile = rootProject.file("HINGOLIHUBKEY")
            storePassword = "Som@1973"
            keyAlias = "key0"
            keyPassword = "Som@1973"
        }
    }

    defaultConfig {
        applicationId = "com.hingoli.hub"
        minSdk = 26
        targetSdk = 36
        versionCode = 15
        versionName = "1.0.15"
        
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
        
        // Location Services & Google Maps SDK for real-time tracking & map selection
        val localFiles = listOfNotNull(
            rootProject.file("local.properties"),
            project.file("local.properties"),
            rootProject.file("app/local.properties")
        )
        val localMapsApiKey = localFiles
            .firstNotNullOfOrNull { candidate ->
                if (!candidate.isFile) return@firstNotNullOfOrNull null
                candidate.readLines()
                    .map { line -> line.trim() }
                    .firstOrNull { line ->
                        !line.startsWith("#") &&
                            !line.startsWith("!") &&
                            line.substringBefore("=").trim() == "MAPS_API_KEY"
                    }
                    ?.substringAfter("=")
                    ?.trim()
                    ?.removeSurrounding("\"")
                    ?.takeIf { value -> value.isNotBlank() }
            }
        val mapsApiKey = localMapsApiKey
            ?: (project.findProperty("MAPS_API_KEY") as String?)?.takeIf { value -> value.isNotBlank() }
            ?: System.getenv("MAPS_API_KEY")?.takeIf { value -> value.isNotBlank() }
            ?: ""
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
        buildConfigField("String", "MAPS_API_KEY", "\"$mapsApiKey\"")
        
        // NDK ABI filters - only include common architectures
        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a")
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            isShrinkResources = false
            configure<CrashlyticsExtension> {
                mappingFileUploadEnabled = false
            }
            buildConfigField("String", "API_BASE_URL", "\"https://hingoliconnect.in/api/v1/\"")
        }
        release {
            isMinifyEnabled = true      // Enable code shrinking
            isShrinkResources = true    // Enable resource shrinking
            signingConfig = signingConfigs.getByName("release")
            buildConfigField("String", "API_BASE_URL", "\"https://hingoliconnect.in/api/v1/\"")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    
    // ABI Splits - DISABLED for AAB (Play Store handles this automatically)
    // Enable only if building APKs directly
    splits {
        abi {
            isEnable = false  // Play Store AAB auto-splits by architecture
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
    
    // Packaging options to exclude duplicate files & support 16 KB page sizes (Android 15/16)
    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/DEPENDENCIES"
            excludes += "META-INF/LICENSE"
            excludes += "META-INF/LICENSE.txt"
            excludes += "META-INF/NOTICE"
            excludes += "META-INF/NOTICE.txt"
        }
    }
    
    // Lint configuration
    lint {
        abortOnError = false  // Don't fail build on lint errors
        checkReleaseBuilds = false  // Skip lint for release builds to avoid OOM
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
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    
    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended) // Needed - ProGuard strips unused
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.ui.tooling)
    
    // Network
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    
    // Hilt DI
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.hilt.navigation.compose)
    
    // Image Loading
    implementation(libs.coil.compose)
    
    // DataStore
    implementation(libs.datastore.preferences)
    
    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.auth)
    implementation(libs.firebase.database)
    implementation(libs.firebase.messaging)
    
    // SMS Retriever API (Auto OTP)
    implementation("com.google.android.gms:play-services-auth:21.0.0")
    implementation("com.google.android.gms:play-services-auth-api-phone:18.0.2")
    
    // Location Services & Google Maps Compose SDK
    implementation("com.google.android.gms:play-services-location:21.1.0")
    implementation("com.google.android.gms:play-services-maps:19.0.0")
    implementation("com.google.maps.android:maps-compose:6.1.2")
    
    // ExifInterface for image orientation handling
    implementation("androidx.exifinterface:exifinterface:1.3.7")
    
    // Baseline Profiles - 30-40% faster cold start
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    
    // Media3 ExoPlayer for video popup ads
    implementation("androidx.media3:media3-exoplayer:1.2.1")
    implementation("androidx.media3:media3-ui:1.2.1")
    implementation("androidx.media3:media3-common:1.2.1")

    // Razorpay Android Checkout SDK (1.6.41 fixes AGP 9 duplicate com.razorpay namespace)
    implementation("com.razorpay:checkout:1.6.41")

    // WebRTC real-time in-app voice calling (16 KB page-size aligned)
    implementation("io.getstream:stream-webrtc-android:1.3.10")
}

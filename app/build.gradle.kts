plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val firebaseJson = file("google-services.json")
val firebaseOn = firebaseJson.exists()
if (firebaseOn) {
    apply(plugin = "com.google.gms.google-services")
}

fun prop(name: String, def: String): String =
    (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() } ?: def

val ksPath: String? = System.getenv("APPRADAR_KEYSTORE_PATH")
val hasSigning = ksPath != null && file(ksPath).exists()

android {
    namespace = "com.techkadak.appradar"
    compileSdk = 34

    defaultConfig {
        applicationId = "in.techkadak.appradar"
        minSdk = 24
        targetSdk = 34
        versionCode = prop("APP_RADAR_VERSION_CODE", "10000").toInt()
        versionName = prop("APP_RADAR_VERSION_NAME", "1.0.0")

        buildConfigField("String", "GITHUB_OWNER", "\"${prop("APP_RADAR_GITHUB_OWNER", "techkadak")}\"")
        buildConfigField("String", "GITHUB_REPO", "\"${prop("APP_RADAR_GITHUB_REPO", "tech-kadak-app-radar")}\"")
        buildConfigField("String", "DEFAULT_API_BASE", "\"${prop("APP_RADAR_DEFAULT_API_BASE", "").trimEnd('/')}\"")
        buildConfigField("boolean", "FIREBASE_ENABLED", firebaseOn.toString())

        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        if (hasSigning) {
            create("release") {
                storeFile = file(ksPath!!)
                storeType = "PKCS12"
                storePassword = System.getenv("APPRADAR_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("APPRADAR_KEY_ALIAS")
                keyPassword = System.getenv("APPRADAR_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasSigning) signingConfig = signingConfigs.getByName("release")
        }
        // Every official APK (debug or release) from CI uses the SAME stable
        // signing key so updates install over existing installs without
        // uninstall/delete (same package + same signature).
        if (hasSigning) {
            getByName("debug") { signingConfig = signingConfigs.getByName("release") }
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
        resources {
            excludes += listOf("/META-INF/{AL2.0,LGPL2.1}", "META-INF/*.version")
        }
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.core:core-splashscreen:1.0.1")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")

    // Room (Offline Catalog, Daily 10 Archive, Downloads, Reviews, Search History)
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // DataStore Preferences (Themes, Custom Theme Studio, Notification/Privacy Prefs, Sessions)
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // WorkManager (Daily 10 & Catalog Background Sync)
    implementation("androidx.work:work-runtime-ktx:2.9.1")

    // Networking (Retrofit + OkHttp + Gson)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.google.code.gson:gson:2.11.0")

    // Image Loading & Replaceable Intro Lottie Animation
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("com.airbnb.android:lottie-compose:6.5.2")

    // Firebase Spark Free Tier (activates automatically when app/google-services.json exists)
    implementation(platform("com.google.firebase:firebase-bom:33.4.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-config")
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    // Google Gemma — free on-device LLM (MediaPipe LLM Inference)
    implementation("com.google.mediapipe:tasks-genai:0.10.27")

    // Unit Tests
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

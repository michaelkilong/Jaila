plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// MP3 export needs the LAME library (LGPL). It is OFF unless the build is run with -Pmp3=true
// (the CI workflow does this when the repo variable ENABLE_MP3 is set to "true").
val mp3Enabled = (project.findProperty("mp3") as String?) == "true"

android {
    namespace = "com.eimemes.jaila"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.eimemes.jaila"
        minSdk = 29
        targetSdk = 35
        versionCode = 16
        versionName = "1.6.4-lab"
        // ONNX Runtime ships every ABI; arm64 only keeps the APK small.
        ndk { abiFilters += listOf("arm64-v8a") }
        buildConfigField("boolean", "MP3_ENABLED", mp3Enabled.toString())
        buildConfigField("String", "REPORT_URL", "\"${project.findProperty("reportUrl") ?: ""}\"")
    }

    // Official builds are signed with a private key that GitHub keeps as a secret.
    // Without it (forks, pull requests) the build uses the normal debug key.
    val keystore = System.getenv("KEYSTORE_FILE")
    signingConfigs {
        getByName("debug") {
            if (keystore != null) {
                storeFile = file(keystore)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = "jaila"
                keyPassword = System.getenv("KEYSTORE_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Same key as the debug build, which is the one published today.
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Real MP3 encoder when enabled, a harmless stub otherwise.
    sourceSets {
        getByName("main") {
            java.srcDir(if (mp3Enabled) "src/mp3/java" else "src/nomp3/java")
        }
    }

    // The .onnx must stay uncompressed so it can be mapped/copied fast.
    androidResources { noCompress += listOf("onnx") }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.19.2")
    if (mp3Enabled) {
        implementation("com.github.axet:lame:1.0.9")
    }
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.vignesh.paymentapp"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.vignesh.paymentapp"
        minSdk = 24
        targetSdk = 35
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        versionName = "1.0.$versionCode"
    }

    // CI keeps one debug key so a new build can install over the old one.
    signingConfigs {
        getByName("debug") {
            val path = System.getenv("DEBUG_KEYSTORE")
            if (path != null) storeFile = file(path)
        }
    }

    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    implementation("com.razorpay:checkout:1.6.40")
    testImplementation("junit:junit:4.13.2")
}

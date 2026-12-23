plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "io.github.xavierro.helloclaude"
    compileSdk = 35
    defaultConfig {
        applicationId = "io.github.xavierro.helloclaude"
        minSdk = 26
        targetSdk = 35
        // Compteur interne : Android exige qu'il augmente, il n'est pas affiché
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toInt() ?: 1
        // Version affichée : à changer à la main avant de publier une release
        versionName = "0.5.0"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
}

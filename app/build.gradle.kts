plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Version affichée : à changer à la main avant de publier une release
val version = "0.7.0"

android {
    namespace = "io.github.xavierro.helloclaude"
    compileSdk = 35
    defaultConfig {
        applicationId = "io.github.xavierro.helloclaude"
        minSdk = 26
        targetSdk = 35
        // Compteur interne : Android exige qu'il augmente, il n'est pas affiché
        val build = System.getenv("GITHUB_RUN_NUMBER")?.toInt() ?: 1
        versionCode = build
        // Exemple : 0.5.0 (7)
        versionName = "$version ($build)"
    }
    signingConfigs {
        // Clé fixe fournie par GitHub Actions ; sans elle, clé de test habituelle
        System.getenv("KEYSTORE_FILE")?.let { path ->
            getByName("debug") {
                storeFile = file(path)
                storeType = "pkcs12"
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = "chess"
                keyPassword = System.getenv("KEYSTORE_PASSWORD")
            }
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
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
}

// CHANGELOG.md (à la racine) est embarqué dans l'APK pour l'écran Menu > Nouveautés
val copyChangelog = tasks.register<Copy>("copyChangelog") {
    from(rootProject.file("CHANGELOG.md"))
    into(layout.buildDirectory.dir("generated/changelog"))
}
android.sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/changelog"))
tasks.named("preBuild") { dependsOn(copyChangelog) }

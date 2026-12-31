import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose)
}

val currentGitSha: String = providers.exec {
    workingDir = rootProject.projectDir
    commandLine("git", "rev-parse", "HEAD")
    isIgnoreExitValue = true
}.standardOutput.asText.get().trim().takeIf { it.matches(Regex("[0-9a-fA-F]{7,40}")) } ?: "dev"
val releaseKeystoreFile = rootProject.file("keystore/lyang-release.jks")
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}
val defaultGeminiApiKey: String = (
    localProperties.getProperty("GEMINI_API_KEY")
        ?: System.getenv("GEMINI_API_KEY")
        ?: ""
).trim().replace("\\", "\\\\").replace("\"", "\\\"")

android {
    namespace = "com.lyang.fitness"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.lyang.fitness"
        minSdk = 31
        targetSdk = 36
        versionCode = 2
        versionName = "1.1.0"

        buildConfigField("String", "GIT_SHA", "\"$currentGitSha\"")
        buildConfigField("String", "GITHUB_REPO", "\"luongnghia6799/LyangFitness\"")
        buildConfigField("String", "DEFAULT_GEMINI_API_KEY", "\"$defaultGeminiApiKey\"")
    }

    signingConfigs {
        if (releaseKeystoreFile.exists()) {
            create("release") {
                val propsFile = rootProject.file("keystore/keystore.properties")
                val props = Properties()
                if (propsFile.exists()) {
                    propsFile.inputStream().use { props.load(it) }
                }
                storeFile = releaseKeystoreFile
                storePassword = props.getProperty("storePassword", "lyangfitness2026")
                keyAlias = props.getProperty("keyAlias", "lyang")
                keyPassword = props.getProperty("keyPassword", "lyangfitness2026")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
                ?: signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Keep 3D motion .bin files uncompressed so OpenGL player loads them quickly.
    androidResources {
        noCompress += "bin"
    }
}

dependencies {
    implementation(files("libs/exercise-player.aar"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.activity.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)

    debugImplementation(libs.compose.ui.tooling)
}

import java.util.Properties

plugins {
    id("com.android.application")
}

val signingPropertiesFile = rootProject.file("keystore.properties")
val signingProperties = Properties().apply {
    if (signingPropertiesFile.exists()) {
        signingPropertiesFile.inputStream().use { load(it) }
    }
}
val hasReleaseSigning = signingPropertiesFile.exists()

android {
    namespace = "ru.m7.audiofix"
    compileSdk = 35

    defaultConfig {
        applicationId = "ru.m7.audiofix"
        minSdk = 30
        targetSdk = 30
        versionCode = 8
        versionName = "1.0.0"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(signingProperties.getProperty("storeFile"))
                storePassword = signingProperties.getProperty("storePassword")
                keyAlias = signingProperties.getProperty("keyAlias")
                keyPassword = signingProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }

    // This app is intentionally kept on the Android 11 (API 30) behaviour
    // that was tested on the car head unit. It is distributed outside Google
    // Play, so the Play targetSdk requirement does not apply.
    lint {
        disable += "ExpiredTargetSdkVersion"
    }
}

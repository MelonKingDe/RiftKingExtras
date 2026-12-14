plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "de.melonclient.companion"
    compileSdk = 35

    defaultConfig {
        applicationId = "de.melonclient.companion"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.2.0"
    }

    signingConfigs {
        // fixed key in the repo, so every new APK installs over the old one
        create("companion") {
            storeFile = file("companion.keystore")
            storePassword = "melonclient"
            keyAlias = "companion"
            keyPassword = "melonclient"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("companion")
        }
        debug {
            signingConfig = signingConfigs.getByName("companion")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

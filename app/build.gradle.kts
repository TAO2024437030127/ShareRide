plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.shareride"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.example.shareride"
        minSdk = 24
        targetSdk = 36
        versionCode = 10
        versionName = "2.6"
    }

    signingConfigs {
        create("release") {
            storeFile = file("shareride-release.jks")
            storePassword = "shareride2026"
            keyAlias = "shareride"
            keyPassword = "shareride2026"
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.recyclerview)
}

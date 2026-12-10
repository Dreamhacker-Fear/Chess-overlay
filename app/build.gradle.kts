plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.dreamhacker.chessreview"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dreamhacker.chessreview"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0"
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation("com.github.bhlangonijr:chesslib:1.3.7")
}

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
        versionCode = 1
        versionName = "0.1.0"
    }
}

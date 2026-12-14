plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.amtocapcut.converter"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.amtocapcut.converter"
        minSdk = 26
        targetSdk = 35
        versionCode = 7
        versionName = "0.7.0"
    }
}

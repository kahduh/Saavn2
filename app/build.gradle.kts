plugins {
    id("com.android.application")
}

android {
    namespace = "com.saavnstream.hd.v16"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.saavnstream.hd.v16"
        minSdk = 24
        targetSdk = 35
        versionCode = 16
        versionName = "16.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.media:media:1.7.0")
}

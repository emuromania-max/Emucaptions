plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "ro.emucaptions.android"
    compileSdk = 35

    buildFeatures {
        compose = true
    }

    defaultConfig {
        applicationId = "ro.emucaptions.android"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.activity.compose)
}

// FFmpegKit's original distribution was retired. Enable only after choosing a maintained,
// compatible artifact/fork: ./gradlew :androidApp:assembleDebug -PwithFfmpegKit=true
if (providers.gradleProperty("withFfmpegKit").orNull == "true") {
    val coordinate = providers.gradleProperty("ffmpegKitCoordinate")
        .getOrElse("com.arthenica:ffmpeg-kit-full:6.0-2")
    dependencies {
        add("implementation", coordinate)
    }
}

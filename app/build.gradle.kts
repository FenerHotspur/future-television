import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("app.cash.paparazzi")
}

android {
    namespace = "dk.sefblood.futuretelevision"
    compileSdk = (project.findProperty("csdk") as String?)?.toInt() ?: 36
    (project.findProperty("btools") as String?)?.let { buildToolsVersion = it }

    defaultConfig {
        applicationId = "dk.sefblood.futuretelevision"
        minSdk = 24
        targetSdk = 34
        versionCode = 4
        versionName = "0.4-horizon"
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName("debug") // personal sideload build
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
    lint { checkReleaseBuilds = false; abortOnError = false }
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    implementation("androidx.compose.ui:ui:1.13.1")
    implementation("androidx.compose.foundation:foundation:1.13.1")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.0")
    implementation("androidx.media3:media3-exoplayer:1.11.2")
    implementation("androidx.media3:media3-exoplayer-hls:1.11.2")
    implementation("androidx.media3:media3-ui:1.11.2")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20231013")
}

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }

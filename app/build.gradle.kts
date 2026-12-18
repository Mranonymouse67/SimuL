plugins {
    alias(libs.plugins.android.application)
    // kotlin-android is NOT applied: AGP 9.0+ bundles Kotlin natively (same as the EspM project).
}

android {
    namespace         = "com.labscript"
    compileSdk        = 36
    buildToolsVersion = "36.1.0"

    defaultConfig {
        applicationId = "com.labscript"
        minSdk        = 26
        targetSdk     = 36
        versionCode   = 1
        versionName   = "0.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures { viewBinding = true }
}

dependencies {
    implementation(project(":engine"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.material)
}

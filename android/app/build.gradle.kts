plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.pokedexbinder"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.pokedexbinder"
        minSdk = 30
        targetSdk = 37
        versionCode = 2
        versionName = "1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            // Code shrinking/optimization is off: optimizing only part of the code (androidx/kotlin)
            // made the release build crash on start (IllegalAccessError in kotlin.collections).
            // The app is mostly a web page plus ML Kit models, so shrinking saves very little.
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
    // Card scanner: Google ML Kit text recognition, models bundled in the app (works offline)
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("com.google.mlkit:text-recognition-chinese:16.0.1")
    implementation("com.google.mlkit:text-recognition-japanese:16.0.1")
    implementation("com.google.mlkit:text-recognition-korean:16.0.1")
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
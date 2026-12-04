plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.quanlydonhang"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.quanlydonhang"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Dia chi may chu (phai ket thuc bang dau gach cheo). Dung https qua ngrok.
        // Muon chay may ao voi may chu local, doi tam thanh "http://10.0.2.2:8080/".
        buildConfigField("String", "BASE_URL", "\"https://myth-stump-squad.ngrok-free.dev/\"")
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
    // Goi REST API
    implementation("com.squareup.retrofit2:retrofit:3.0.0")
    implementation("com.squareup.retrofit2:converter-gson:3.0.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
}
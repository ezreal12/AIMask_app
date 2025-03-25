
plugins {
    id("com.android.application")
    
}

android {
    namespace = "com.siusiu.screenshot"
    compileSdk = 33
    
    defaultConfig {
        applicationId = "com.siusiu.screenshot"
        minSdk = 29
        targetSdk = 33
        versionCode = 1
        versionName = "1.0"
        
        vectorDrawables { 
            useSupportLibrary = true
        }
    }
    
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures {
        viewBinding = true
        
    }
    
}

dependencies {

    implementation ("com.squareup.okhttp3:okhttp:4.10.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("com.google.android.material:material:1.9.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    // 기본 텍스트 인식 (라틴 문자)
    implementation("com.google.mlkit:text-recognition:16.0.0")

    // 한국어 텍스트 인식 추가
    implementation("com.google.mlkit:text-recognition-korean:16.0.0")
    // Gson
    implementation("com.google.code.gson:gson:2.10.1")
    // 선택적: 다른 언어 지원이 필요한 경우
    // implementation("com.google.mlkit:text-recognition-chinese:16.0.0")
    // implementation("com.google.mlkit:text-recognition-japanese:16.0.0")
}

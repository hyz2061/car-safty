plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.truehelloworld"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.example.truehelloworld"
        minSdk = 30
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    // CameraX 核心库
    val  camerax_version = "1.4.0-beta01"
    implementation("androidx.camera:camera-core:${camerax_version}")
    implementation("androidx.camera:camera-camera2:${camerax_version}")
    implementation("androidx.camera:camera-lifecycle:${camerax_version}")
    implementation("androidx.camera:camera-view:${camerax_version}")
    implementation("com.google.guava:guava:31.0.1-android")

    // Socket.IO 客户端
    implementation("io.socket:socket.io-client:2.1.0")

    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)
}

//plugins {
//    alias(libs.plugins.android.application)
//    // 如果您使用Kotlin，请确保有kotlin-android插件
//    // id("org.jetbrains.kotlin.android") version "x.y.z"
//}
//
//android {
//    namespace = "com.example.truehelloworld"
//    compileSdk = 36 // 注意：targetSdk 36 是一个预览版，建议使用稳定的 34
//
//    defaultConfig {
//        applicationId = "com.example.truehelloworld"
//        minSdk = 24
//        targetSdk = 34 // 注意：建议使用稳定的 34
//        versionCode = 1
//        versionName = "1.0"
//
//        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
//    }
//
//    buildTypes {
//        release {
//            isMinifyEnabled = false
//            proguardFiles(
//                getDefaultProguardFile("proguard-android-optimize.txt"),
//                "proguard-rules.pro"
//            )
//        }
//    }
//    compileOptions {
//        sourceCompatibility = JavaVersion.VERSION_11
//        targetCompatibility = JavaVersion.VERSION_11
//    }
//    // 如果是Kotlin项目，需要kotlinOptions
//    // kotlinOptions {
//    //     jvmTarget = "11"
//    // }
//}
//
//// VVVV----- 将此代码块添加到您的文件中 -----VVVV
//configurations.all {
//    resolutionStrategy {
//        val cameraxVersion = "1.4.0-beta01"
//        force("androidx.camera:camera-core:$cameraxVersion")
//        force("androidx.camera:camera-camera2:$cameraxVersion")
//        force("androidx.camera:camera-lifecycle:$cameraxVersion")
//        force("androidx.camera:camera-view:$cameraxVersion")
//    }
//}
//// ^^^^----- 将此代码块添加到您的文件中 -----^^^^
//
//dependencies {
//    // CameraX 核心库
//    val camerax_version = "1.4.0-beta01"
//    implementation("androidx.camera:camera-core:${camerax_version}")
//    implementation("androidx.camera:camera-camera2:${camerax_version}")
//    implementation("androidx.camera:camera-lifecycle:${camerax_version}")
//    implementation("androidx.camera:camera-view:${camerax_version}")
//
//    // Guava是CameraX的依赖，显式声明一个较新版本是好习惯
//    implementation("com.google.guava:guava:32.1.1-android") // 建议更新Guava版本
//
//    implementation(libs.appcompat)
//    implementation(libs.material)
//    implementation(libs.activity)
//    implementation(libs.constraintlayout)
//    testImplementation(libs.junit)
//    androidTestImplementation(libs.ext.junit)
//    androidTestImplementation(libs.espresso.core)
//}
//

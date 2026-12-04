import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val admobAppId = providers.gradleProperty("admobAppId").get()
val admobNativeId = providers.gradleProperty("admobNativeId").get()
// Google's public test ids: always used in debug so debug builds never show real ads.
val testAppId = "ca-app-pub-3940256099942544~3347511713"
val historyNativeId = "ca-app-pub-6910652682395372/2662264189"
val testNativeId = "ca-app-pub-3940256099942544/2247696110"

android {
    namespace = "com.karim_eg.apkInstaller"
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "com.karim_eg.apkInstaller"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        // Play needs 16 KB aligned native libs on 64-bit ABIs. The bundled aapt2 for x86_64 is only
        // 4 KB aligned and there is no 16 KB build of it, so x86 ABIs are left out. arm64-v8a and
        // armeabi-v7a (aapt2 built 64 KB aligned) are kept; x86 devices run those through translation.
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
            storeFile = file(keystorePath)
            storePassword = System.getenv("STORE_PASSWORD")
            keyAlias = "upload"
            keyPassword = System.getenv("KEY_PASSWORD")
        }
        create("testBuild") {
            storeFile = rootProject.file("ci/installer-test.jks")
            storePassword = "installer"
            keyAlias = "installer"
            keyPassword = "installer"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            manifestPlaceholders["appLabel"] = "Apk Installer"
            manifestPlaceholders["admobAppId"] = admobAppId
            buildConfigField("String", "NATIVE_AD_UNIT_ID", "\"$admobNativeId\"")
            buildConfigField("String", "HISTORY_NATIVE_AD_UNIT_ID", "\"$historyNativeId\"")

            signingConfig = signingConfigs.getByName("release")
            ndk.debugSymbolLevel = "FULL"
        }

        debug {
            applicationIdSuffix = ".debug"
            manifestPlaceholders["appLabel"] = "[d] Apk Installer"
            manifestPlaceholders["admobAppId"] = testAppId
            buildConfigField("String", "NATIVE_AD_UNIT_ID", "\"$testNativeId\"")
            buildConfigField("String", "HISTORY_NATIVE_AD_UNIT_ID", "\"$testNativeId\"")
            signingConfig = signingConfigs.getByName("testBuild")
        }
    }

    packaging {
        jniLibs.useLegacyPackaging = true
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.play.services.ads)
    implementation(libs.ump)
    implementation(libs.apksig)
    testImplementation(libs.test.junit)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.compose.runtime)
}

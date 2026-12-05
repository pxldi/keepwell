import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// AGP 9 compiles Kotlin itself, so only the Compose compiler plugin is applied here.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "app.keepwell"
    compileSdk = 37
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "app.keepwell"
        // 29 keeps older phones in; shader effects switch on from 33 (RuntimeShader).
        // SceneView ships Java 21 bytecode, hence the JVM 21 target below.
        minSdk = 33
        targetSdk = 36
        versionCode = 2
        versionName = "0.2.0"
    }

    // CI signs releases with the key in the WARDIAN_* secrets, so every release carries the same
    // signature and Obtainium can update in place. Without them a local release uses the debug key.
    val releaseStore = System.getenv("WARDIAN_STORE_FILE")?.let(::file)?.takeIf { it.exists() }
    signingConfigs {
        if (releaseStore != null) create("release") {
            storeFile = releaseStore
            storePassword = System.getenv("WARDIAN_STORE_PASSWORD")
            keyAlias = System.getenv("WARDIAN_KEY_ALIAS")
            keyPassword = System.getenv("WARDIAN_KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            // Filament ships a native library per ABI; phones that run GLES 3 are arm64.
            ndk { abiFilters += "arm64-v8a" }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    // BuildConfig.DEBUG decides whether a first run gets the demo world.
    buildFeatures { compose = true; buildConfig = true }
    // The UI kit's screenshot tests render through Robolectric, which needs the merged resources.
    testOptions { unitTests.isIncludeAndroidResources = true }

    kotlin {
        compilerOptions { jvmTarget = JvmTarget.JVM_21 }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.sceneview)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.haze)
    implementation(libs.haze.glass)
    testImplementation(libs.junit)
    implementation(libs.compose.ui.text.google.fonts)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    testImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.test.manifest)
}

// Goldens live next to the tests so a pull request shows every changed pixel.
roborazzi { outputDir.set(file("src/test/screenshots")) }

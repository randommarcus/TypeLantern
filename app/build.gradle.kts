import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// Release signing: keystore.properties (local, gitignored; see docs/RELEASING.md) or TL_* environment variables (CI).
// Without either, release builds are left unsigned.
val keystoreProps = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
fun signingValue(key: String, env: String): String? = keystoreProps.getProperty(key) ?: System.getenv(env)
val releaseStore: String? = signingValue("storeFile", "TL_KEYSTORE_FILE")

android {
    namespace = "com.typelantern.tv"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.typelantern.tv"
        minSdk = 24          // keeps older Android TV boxes working (Play TV guideline: minSdk <= 31)
        targetSdk = 35       // Play requires >= 34 for Android TV
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (releaseStore != null) {
            create("release") {
                storeFile = rootProject.file(releaseStore)
                storePassword = signingValue("storePassword", "TL_KEYSTORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "TL_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "TL_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.findByName("release")
        }
        // Release-speed build for testing on a TV: R8, not debuggable, signed with the debug key.
        // Debug builds of Compose are several times slower; judge performance only on this one.
        create("qa") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Room schemas let MigrationTest build every old database version.
    sourceSets["androidTest"].assets.srcDir("$projectDir/schemas")

    buildFeatures {
        compose = true
    }

    lint {
        // lifecycle's LiveData detector crashes on Kotlin 2 analysis APIs (we use no LiveData).
        disable += "NullSafeMutableLiveData"
        // Compose runtime 1.10's detectors are built for a newer lint than AGP 8.7 ships (IncompatibleClassChangeError).
        // ProduceStateDoesNotAssignValue misfires on `?: return@produceState` with this lint (every producer assigns).
        disable += listOf("FrequentlyChangingValue", "RememberInComposition", "ProduceStateDoesNotAssignValue")
    }

    // The dependency-info blob is for Play only (F-Droid and other stores reject it in APKs).
    dependenciesInfo {
        includeInApk = false
        includeInBundle = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.tv.material)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.profileinstaller) // installs baseline profiles (ours + Compose's) on sideload too
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.org.json) // android.jar's org.json is stubbed on the JVM

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.test.espresso) // 3.7+ runs on Android 16+ (older ones crash in InputManager)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

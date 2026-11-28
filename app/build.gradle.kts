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

android {
    namespace = "com.keyquest.tv"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.keyquest.tv"
        minSdk = 24          // keeps older Android TV boxes working (Play TV guideline: minSdk <= 31)
        targetSdk = 35       // Play requires >= 34 for Android TV
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Signing config template is added in Phase 6.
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

    buildFeatures {
        compose = true
    }

    lint {
        // lifecycle's LiveData detector crashes on Kotlin 2 analysis APIs (we use no LiveData).
        disable += "NullSafeMutableLiveData"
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
    implementation(libs.zxing.core) // QR encoding only (pure Java, no camera/native code)
    ksp(libs.androidx.room.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.org.json) // android.jar's org.json is stubbed on the JVM

    debugImplementation(libs.androidx.compose.ui.tooling)
}

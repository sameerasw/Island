import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

composeCompiler {
    if (providers.gradleProperty("composeReports").isPresent) {
        reportsDestination.set(layout.buildDirectory.dir("compose_reports"))
        metricsDestination.set(layout.buildDirectory.dir("compose_reports"))
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
        optIn.addAll(
            "androidx.compose.material3.ExperimentalMaterial3Api",
            "androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
            "androidx.compose.foundation.ExperimentalFoundationApi",
            "androidx.compose.ui.text.ExperimentalTextApi",
            "androidx.compose.foundation.layout.ExperimentalLayoutApi",
        )
    }
}

android {
    namespace = "com.sameerasw.island.app"
    compileSdk = 37
    compileSdkMinor = 1

    androidResources {
        localeFilters +=
            listOf(
                "en",
                "ach",
                "af",
                "ar",
                "bn",
                "bn-rBD",
                "ca",
                "cs",
                "da",
                "de",
                "el",
                "es",
                "fi",
                "fil",
                "fil-rPH",
                "fr",
                "he",
                "hi",
                "hi-rIN",
                "hu",
                "id",
                "in",
                "in-rID",
                "it",
                "iw",
                "ja",
                "kk",
                "kk-rKZ",
                "ko",
                "ml",
                "ml-rIN",
                "ne",
                "ne-rNP",
                "nl",
                "no",
                "pl",
                "pt",
                "pt-rBR",
                "pt-rPT",
                "ro",
                "ru",
                "si",
                "sk",
                "sk-rSK",
                "sr",
                "sv",
                "ta",
                "ta-rIN",
                "tr",
                "uk",
                "vi",
                "zh",
                "zh-rCN",
                "zh-rTW",
            )
    }

    defaultConfig {
        applicationId = "com.sameerasw.island"
        minSdk = 26
        targetSdk = 37
        versionCode = 9
        versionName = "0.9"

        buildConfigField("boolean", "DEV_BUILD", "false")
    }

    flavorDimensions += "channel"
    productFlavors {
        create("standard") {
            dimension = "channel"
            isDefault = true
        }

        // Has its own id, so it installs next to the main app
        create("beta") {
            dimension = "channel"
            applicationIdSuffix = ".beta"
            versionNameSuffix = "-beta"
        }
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "DEV_BUILD", "true")
        }

        create("sideBySide") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".debug"
            matchingFallbacks += listOf("debug")
        }

//        optimized dev build
//           debug {
//              isMinifyEnabled = true
//              isShrinkResources = true
//              isDebuggable = false
//              buildConfigField("boolean", "DEV_BUILD", "false")
//              proguardFiles(
//                  getDefaultProguardFile("proguard-android-optimize.txt"),
//                  "proguard-rules.pro"
//              )
//           }
//        end

        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":island-core"))
    implementation(project(":island-sdk"))
    implementation(project(":island-bridge"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)

    debugImplementation(libs.androidx.compose.ui.tooling)
}

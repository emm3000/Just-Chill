import java.util.Properties

plugins {
    id("com.android.application") version "9.5.3"
    id("org.jetbrains.kotlin.plugin.compose") version "2.5.0"
    id("org.jetbrains.kotlin.plugin.serialization") version "2.5.0"
}

val signingFile: File? = providers.gradleProperty("signingFile").orNull?.let(::File)

android {
    namespace = "com.emm.drivetry"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        applicationId = "com.emm.drivetry"
        minSdk = 28
        targetSdk = 36
        versionCode = 2
        versionName = "2"
    }

    signingConfigs {
        if (signingFile != null) {
            val values: Properties = Properties().apply { signingFile.inputStream().use(::load) }
            create("drivetry") {
                storeFile = signingFile.resolveSibling(values.getProperty("storeFile"))
                storePassword = values.getProperty("storePassword")
                keyAlias = values.getProperty("keyAlias")
                keyPassword = values.getProperty("storePassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".falso"
        }
        release {
            signingConfig = signingConfigs.findByName("drivetry")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-process:2.11.1")
    implementation("androidx.work:work-runtime:2.11.2")
    implementation("com.google.android.gms:play-services-auth:22.0.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation(kotlin("test"))
}

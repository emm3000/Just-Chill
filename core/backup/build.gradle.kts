plugins {
    id("justchill.android.library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    testOptions.unitTests.isReturnDefaultValues = true
}

dependencies {
    implementation(projects.core.domain)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.datetime)
    implementation(libs.play.services.auth)
    testImplementation(projects.core.testing)
}

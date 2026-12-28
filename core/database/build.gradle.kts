import com.emm.buildlogic.SqlDelightConventionPlugin

plugins {
    id("justchill.android.library")
    id("justchill.sqldelight")
}

sqlDelightSnapshots {
    floor.set(3)
}

android {
    defaultConfig {
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    sourceSets.named("test") {
        resources.srcDir(SqlDelightConventionPlugin.SCHEMA_DIRECTORY)
    }
    sourceSets.named("androidTest") {
        resources.srcDir(SqlDelightConventionPlugin.SCHEMA_DIRECTORY)
    }
}

dependencies {
    implementation(projects.core.domain)
    api(libs.android.driver)
    implementation(libs.coroutines.extensions)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.datetime)
    testImplementation(libs.sqlite.driver)
    testImplementation(libs.robolectric)
    androidTestImplementation(kotlin("test-junit"))
    androidTestImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}

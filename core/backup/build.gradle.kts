plugins {
    id("justchill.android.library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

dependencies {
    implementation(projects.core.domain)
    api(platform(libs.supabase.bom))
    api(libs.supabase.auth.kt)
    api(libs.supabase.postgrest.kt)
    api(libs.supabase.storage.kt)
    api(libs.ktor.client.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.datetime)
    implementation(libs.okio)
    testImplementation(projects.core.testing)
    testImplementation(libs.ktor.client.mock)
}

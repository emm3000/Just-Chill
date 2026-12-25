plugins {
    // The root applies the gate only to run build-logic's own tests, which no module's gate can reach.
    id("justchill.quality.gate")
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.google.crashlytics) apply false
}

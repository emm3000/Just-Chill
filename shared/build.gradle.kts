plugins {
    id("justchill.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.domain)
            api(projects.core.presentation)
            api(projects.core.database)
            api(projects.core.backup)
            api(projects.feature.account)
            api(projects.feature.auth)
            api(projects.feature.category)
            api(projects.feature.loan)
            api(projects.feature.profile)
            api(projects.feature.report)
            api(projects.feature.transaction)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.multiplatform.settings)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
        }
        androidMain.dependencies {
            implementation(libs.androidx.lifecycle.process)
        }
        androidHostTest.dependencies {
            implementation(projects.core.testing)
            implementation(libs.sqlite.driver)
            implementation(libs.multiplatform.settings.test)
            implementation(libs.multiplatform.settings.no.arg)
        }
    }
}

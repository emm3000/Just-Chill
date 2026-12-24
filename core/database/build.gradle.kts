import com.emm.buildlogic.SqlDelightConventionPlugin

plugins {
    id("justchill.kmp.library")
    id("justchill.sqldelight")
}

sqlDelightSnapshots {
    floor.set(3)
}

kotlin {
    android {
        withDeviceTest {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.core.domain)
            implementation(libs.coroutines.extensions)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
        }
        androidMain.dependencies {
            api(libs.android.driver)
        }
        androidHostTest.dependencies {
            implementation(libs.sqlite.driver)
        }
        getByName("androidDeviceTest") {
            resources.srcDir(SqlDelightConventionPlugin.SCHEMA_DIRECTORY)
            dependencies {
                implementation(kotlin("test-junit"))
                implementation(libs.junit)
                implementation(libs.androidx.junit)
                implementation(libs.androidx.test.runner)
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.android.driver)
            }
        }
    }
}

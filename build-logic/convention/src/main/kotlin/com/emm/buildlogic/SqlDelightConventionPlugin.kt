package com.emm.buildlogic

import app.cash.sqldelight.gradle.SqlDelightExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class SqlDelightConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) = with(target) {
        pluginManager.apply("app.cash.sqldelight")

        extensions.configure<SqlDelightExtension> {
            databases.create(DATABASE_NAME) {
                packageName.set(DATABASE_PACKAGE)
                schemaOutputDirectory.set(file(SCHEMA_DIRECTORY))
                verifyMigrations.set(true)
            }
        }
    }

    companion object {
        const val SCHEMA_DIRECTORY: String = "src/commonMain/sqldelight/databases"
        private const val DATABASE_NAME: String = "JustChillDatabase"
        private const val DATABASE_PACKAGE: String = "com.emm.justchill.core.database"
    }
}

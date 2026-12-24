package com.emm.buildlogic

import com.emm.buildlogic.internal.BuildConventions
import com.emm.buildlogic.internal.configureKotlin
import com.emm.buildlogic.internal.configureUnitTestDependencies
import com.emm.buildlogic.internal.gateOn
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply

class JvmLibraryConventionPlugin : Plugin<Project> {

    override fun apply(target: Project) = with(target) {
        pluginManager.apply("org.jetbrains.kotlin.jvm")
        apply<DetektConventionPlugin>()
        apply<QualityGateConventionPlugin>()

        configureKotlin(BuildConventions.COROUTINES_OPT_INS)
        configureUnitTestDependencies()
        gateOn("test")
    }
}

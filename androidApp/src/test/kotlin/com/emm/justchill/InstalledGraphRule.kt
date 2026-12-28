package com.emm.justchill

import com.emm.justchill.shell.AppHostRule
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin

class InstalledGraphRule : TestRule {

    val host = AppHostRule()

    override fun apply(base: Statement, description: Description): Statement {
        val hosted: Statement = host.apply(
            statement {
                startKoin(host.app)
                base.evaluate()
            },
            description,
        )
        return statement {
            try {
                hosted.evaluate()
            } finally {
                stopKoin()
            }
        }
    }

    private fun statement(run: () -> Unit): Statement = object : Statement() {
        override fun evaluate() = run()
    }
}

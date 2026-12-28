package com.emm.justchill.core

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver

internal fun inMemorySqliteDriver(): JdbcSqliteDriver {
    registerSqliteDriverOfThisClassLoader()
    return JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
}

internal fun registerSqliteDriverOfThisClassLoader() {
    Class.forName("org.sqlite.JDBC")
}

package com.emm.justchill.core.database.shared

import app.cash.sqldelight.db.SqlDriver

internal fun SqlDriver.refuseInsertsInto(table: String) {
    execute(
        identifier = null,
        sql = "CREATE TRIGGER refuse_$table BEFORE INSERT ON $table BEGIN SELECT RAISE(ABORT, 'refused'); END",
        parameters = 0,
    )
}

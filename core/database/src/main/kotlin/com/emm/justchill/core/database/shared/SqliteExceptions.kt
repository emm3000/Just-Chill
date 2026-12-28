package com.emm.justchill.core.database.shared

import android.database.sqlite.SQLiteException

fun Throwable.isSqliteException(): Boolean = this is SQLiteException

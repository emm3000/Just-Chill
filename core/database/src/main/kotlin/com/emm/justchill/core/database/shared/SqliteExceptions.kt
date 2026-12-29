package com.emm.justchill.core.database.shared

import android.database.sqlite.SQLiteDatabaseLockedException
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import android.database.sqlite.SQLiteTableLockedException

fun Throwable.isSqliteException(): Boolean = this is SQLiteException

internal fun Throwable.isSqliteDefect(): Boolean = isSqliteException() && !isLockOrFullDisk()

private fun Throwable.isLockOrFullDisk(): Boolean =
    this is SQLiteDatabaseLockedException || this is SQLiteTableLockedException || this is SQLiteFullException

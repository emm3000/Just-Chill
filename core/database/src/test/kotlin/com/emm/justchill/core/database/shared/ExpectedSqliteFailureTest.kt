package com.emm.justchill.core.database.shared

import android.database.sqlite.SQLiteDatabaseLockedException
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import android.database.sqlite.SQLiteTableLockedException
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
class ExpectedSqliteFailureTest {

    private val expected: List<SQLiteException> = listOf(
        SQLiteDatabaseLockedException("database is locked"),
        SQLiteTableLockedException("database table is locked"),
        SQLiteFullException("database or disk is full"),
    )

    @Test
    fun `a read that finds the phone busy or full is no defect`() = runTest {
        expected.forEach { failure: SQLiteException ->
            val typed: DomainException.DatabaseReadError = assertFailsWith { safeDbRead<Unit> { throw failure } }
            assertFalse(typed.isDefect, failure.message)
        }
    }

    @Test
    fun `a write that finds the phone busy or full is no defect`() = runTest {
        expected.forEach { failure: SQLiteException ->
            val typed: DomainException.DatabaseError = assertFailsWith { safeDbWrite<Unit> { throw failure } }
            assertFalse(typed.isDefect, failure.message)
        }
    }

    @Test
    fun `an observed read that finds the phone busy or full is no defect`() = runTest {
        expected.forEach { failure: SQLiteException ->
            val typed: DomainException.DatabaseReadError = assertFailsWith {
                flow<Unit> { throw failure }.catchAsDomainException().toList()
            }
            assertFalse(typed.isDefect, failure.message)
        }
    }
}

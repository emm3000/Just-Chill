package com.emm.justchill.core.crash

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.emm.justchill.core.database.JustChillDatabase
import com.emm.justchill.core.database.shared.safeDbWrite
import com.emm.justchill.core.presentation.amount.TypedAmount
import com.emm.justchill.core.presentation.mvi.DefectReports
import com.emm.justchill.core.presentation.mvi.MviViewModel
import com.emm.justchill.core.presentation.mvi.UiEffect
import com.emm.justchill.core.presentation.mvi.UiIntent
import com.emm.justchill.core.presentation.mvi.UiState
import com.emm.justchill.core.testing.MainDispatcherRule
import com.google.firebase.crashlytics.FirebaseCrashlytics
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.FileInputStream
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val AMOUNT: String = "1234.567"
private const val PERSON: String = "Ana Torres"
private const val NOTE: String = "Entradas"
private const val FILE: String = "Mi copia.json"
private val PRIVATE: List<String> = listOf(AMOUNT, PERSON, NOTE, FILE)

@RunWith(RobolectricTestRunner::class)
class NothingPrivateIsRecordedTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val recorded: MutableList<Throwable> = mutableListOf()
    private val said: MutableList<String> = mutableListOf()
    private val driver: SqlDriver =
        AndroidSqliteDriver(JustChillDatabase.Schema, RuntimeEnvironment.getApplication(), name = null)

    private val defects: Map<String, suspend () -> Any?> = mapOf(
        "a column the database lacks" to {
            safeDbWrite { driver.execute(null, "UPDATE loans SET remark = '$NOTE' WHERE loanId = ''", 0) }
        },
        "a file that is no JSON" to { Json.parseToJsonElement("""{"person": "$PERSON" "amount": $AMOUNT}""") },
        "a date" to { LocalDate.parse("$PERSON $AMOUNT") },
        "a number" to { AMOUNT.toLong() },
        "an amount being typed" to { TypedAmount(AMOUNT) },
        "a key a map lacks" to { mapOf(NOTE to AMOUNT).getValue(PERSON) },
        "a file that is not there" to { FileInputStream("/sdcard/$FILE") },
    )

    @Before
    fun setUp() {
        val crashlytics: FirebaseCrashlytics = mockk()
        every { crashlytics.recordException(capture(recorded)) } just Runs
        every { crashlytics.log(capture(said)) } just Runs
        mockkStatic(FirebaseCrashlytics::class)
        every { FirebaseCrashlytics.getInstance() } returns crashlytics
        DefectReports.sendTo(CrashReportingDiagnosticsLogger())
    }

    @After
    fun tearDown() {
        DefectReports.sendTo(null)
        unmockkStatic(FirebaseCrashlytics::class)
        driver.close()
    }

    @Test
    fun `every one of these defects quotes something private in its own message`() {
        defects.forEach { [name: String, defect: suspend () -> Any?] ->
            val message: String = assertFails(name) { runBlocking { defect() } }.stackTraceToString()

            assertTrue(PRIVATE.any { it in message }, "$name: $message")
        }
    }

    @Test
    fun `a defect of a ViewModel is recorded with nothing private`() {
        defects.forEach { [name: String, defect: suspend () -> Any?] ->
            recorded.clear()

            DefectiveViewModel().run(defect)

            val sent: String = (recorded.map(Throwable::stackTraceToString) + said).joinToString()
            assertEquals(1, recorded.size, name)
            PRIVATE.forEach { secret: String -> assertFalse(secret in sent, "$name: $sent") }
        }
    }
}

private object NoState : UiState

private object NoIntent : UiIntent

private object NoEffect : UiEffect

private class DefectiveViewModel : MviViewModel<NoState, NoIntent, NoEffect>(NoState) {

    override fun onIntent(intent: NoIntent) = Unit

    fun run(defect: suspend () -> Any?) {
        runBlocking { launchSafe(onError = { null }) { val _: Any? = defect() }.join() }
    }
}

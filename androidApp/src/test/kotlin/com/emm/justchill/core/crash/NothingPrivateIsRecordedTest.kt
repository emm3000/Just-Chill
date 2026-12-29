package com.emm.justchill.core.crash

import android.content.Context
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
import com.russhwolf.settings.SettingsInitializer
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.minimalConfig
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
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
private const val ACCOUNT_ID: String = "user-1234"
private val PRIVATE: List<String> = listOf(AMOUNT, PERSON, NOTE, FILE, ACCOUNT_ID)

@OptIn(SupabaseInternal::class)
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
        "an answer of the server" to {
            clientAnsweredBy(
                MockEngine {
                    respond(
                        content = """{"statusCode":"400","error":"Invalid","message":"$PERSON $AMOUNT"}""",
                        status = HttpStatusCode.BadRequest,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                },
            ).downloadOwnCopy()
        },
        "a server that does not answer" to {
            clientAnsweredBy(MockEngine { request -> throw HttpRequestTimeoutException(request.url.toString(), 10) })
                .downloadOwnCopy()
        },
    )

    @Before
    fun setUp() {
        SettingsInitializer().create(mockk<Context>(relaxed = true))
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

    private fun clientAnsweredBy(engine: MockEngine): SupabaseClient =
        createSupabaseClient(supabaseUrl = "https://project.supabase.co", supabaseKey = "test-anon-key") {
            httpEngine = engine
            install(Auth) { minimalConfig() }
            install(Storage)
        }

    private suspend fun SupabaseClient.downloadOwnCopy(): ByteArray =
        storage.from("backups").downloadAuthenticated("$ACCOUNT_ID/copy.json")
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

package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.SupabaseConfig
import com.emm.justchill.core.backup.auth.DefaultAuthRepository
import com.emm.justchill.core.backup.startSnapshotBackup
import com.emm.justchill.core.di.provideSupabaseClient
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.domain.shared.backup.BackupMark
import com.emm.justchill.core.domain.shared.backup.BackupMetadataStore
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import com.emm.justchill.core.domain.shared.backup.SnapshotStore
import com.emm.justchill.core.testing.FakeBackupAvailability
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.MemorySessionManager
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.auth.user.UserSession
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock

private const val EMAIL: String = "ana@example.com"
private const val COPY: String = "backup-v6-2026-08-01T09-00-00Z.json"

@RunWith(RobolectricTestRunner::class)
class AccountWithoutTheCloudTest {

    private val sessions = MemorySessionManager()
    private val server = AccountServer()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module {
            factory<BackupAvailability> { FakeBackupAvailability(isAvailable = false) }
            factory<AuthRepository> { DefaultAuthRepository(get(), get()) }
            single<SupabaseClient> {
                provideSupabaseClient(
                    config = SupabaseConfig(url = "https://project.supabase.co", anonKey = "test-anon-key"),
                    sessions = sessions,
                    clock = Clock.System,
                    engine = MockEngine { request -> with(server) { answer(request) } },
                )
            }
        },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `signing out takes the row of the account away`() {
        signIn()

        signOut()

        composeRule.waitUntilGone(hasText(EMAIL), from = hasText("Traer una copia"))
    }

    @Test
    fun `signing out asks the server for nothing else`() {
        signIn()

        signOut()

        assertEquals(listOf("POST /auth/v1/logout"), server.requests)
    }

    @Test
    fun `signing out leaves the ledger as it was`() {
        signIn()
        val before: LocalSnapshot = ledgerWithDebts()

        signOut()

        assertSameRows(before)
    }

    @Test
    fun `deleting takes the row of the account away`() {
        signIn()

        deleteTheAccount()

        composeRule.waitUntilGone(hasText(EMAIL), from = hasText("Traer una copia"))
    }

    @Test
    fun `deleting erases the stored copies before the account`() {
        server.copies += COPY
        signIn()

        deleteTheAccount()

        composeRule.waitUntilDrawn(hasText(DELETED))
        assertEquals(emptyList(), server.copies)
        val copyErasedAt: Int = server.requests.indexOfFirst { it.startsWith("DELETE ") }
        assertTrue(copyErasedAt in 0..<server.requests.indexOf(DELETE_ACCOUNT), "${server.requests}")
    }

    @Test
    fun `deleting leaves the ledger as it was`() {
        server.copies += COPY
        signIn()
        val before: LocalSnapshot = ledgerWithDebts()

        deleteTheAccount()

        composeRule.waitUntilDrawn(hasText(DELETED))
        assertSameRows(before)
    }

    @Test
    fun `an account with no stored copy is deleted too`() {
        signIn()

        deleteTheAccount()

        composeRule.waitUntilDrawn(hasText(DELETED))
        assertEquals(1, server.requests.count { it == DELETE_ACCOUNT })
    }

    @Test
    fun `a copy whose delete got no proof of its end says that deleting had begun`() {
        stopHalfWay()

        composeRule.onNode(hasContentDescription(HALF_WAY)).assertExists()
    }

    @Test
    fun `a copy whose delete got no proof of its end keeps the account`() {
        stopHalfWay()

        assertEquals(0, server.requests.count { it == DELETE_ACCOUNT })
    }

    @Test
    fun `a deletion that stopped half way leaves the ledger as it was`() {
        val before: LocalSnapshot = ledgerWithDebts()

        stopHalfWay()

        assertSameRows(before)
    }

    @Test
    fun `no request goes out for a reader with no session`() {
        openAjustes()

        assertEquals(emptyList(), server.requests)
    }

    @Test
    fun `opening the account sends nothing by itself`() {
        signIn()

        openTheAccount()

        assertEquals(emptyList(), server.requests)
    }

    @Test
    fun `a copy made while the cloud was on is not looked for`() {
        host.get<BackupMetadataStore>().apply {
            setDestinationDisclosed("ana", 1_786_000_000_000L)
            setMark("ana", BackupMark.uploadedAt(1_786_000_000_000L))
        }
        signIn()
        startSnapshotBackup(host.app.koin)

        openTheAccount()

        assertEquals(emptyList(), server.requests)
    }

    private fun signOut() {
        openTheAccount()
        composeRule.onNode(hasText("Cerrar sesión") and hasClickAction()).performScrollTo().performClick()
        composeRule.waitUntilDrawn(hasText("Sesión cerrada. Tus datos siguen en este teléfono."))
    }

    private fun stopHalfWay() {
        server.copies += COPY
        server.isBreakingOnDelete = true
        signIn()
        deleteTheAccount()
        val saysHowItFailed: SemanticsMatcher =
            hasContentDescription("tu cuenta", substring = true, ignoreCase = true)
        composeRule.waitUntilDrawn(saysHowItFailed or hasText(DELETED))
    }

    private fun signIn(): Unit = runBlocking {
        sessions.saveSession(
            UserSession(
                accessToken = "access-token",
                refreshToken = "refresh-token",
                expiresIn = 3600L,
                tokenType = "bearer",
                user = UserInfo(id = "ana", aud = "authenticated", email = EMAIL),
            ),
        )
    }

    private fun ledgerWithDebts(): LocalSnapshot = runBlocking {
        host.saveASpend()
        host.get<CategoryRepository>().create(
            CategoryUpsert(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend),
        )
        val lentAt = LocalDateTime(2026, Month.AUGUST, 3, 9, 0)
        val loan: Loan = host.get<CreateLoanUseCase>()(
            LoanId("loan-ana"),
            LoanInsert(LoanDirection.Lent, "Ana", Money(20_000L), interestBps = 0, note = "Pasajes", lentAt = lentAt),
        )
        host.get<LoanPaymentRepository>().create(
            LoanPayment(LoanPaymentId("first"), loan.id, Money(5_000L), PaymentMethod.Cash, lentAt, note = ""),
        )
        host.get<MonthlyLimitRepository>()
            .replaceFromMonthOn(MonthlyLimit(YearMonth(2026, Month.AUGUST), Money(180_000L)))
        ledger().also { seeded: LocalSnapshot ->
            assertTrue(seeded.rowCounts().filterKeys { it != NO_LONGER_WRITTEN }.values.all { it > 0 }, "$seeded")
        }
    }

    private fun assertSameRows(before: LocalSnapshot) {
        val after: LocalSnapshot = ledger()
        assertEquals(before.rowCounts(), after.rowCounts())
        assertEquals(before, after)
    }

    private fun LocalSnapshot.rowCounts(): Map<String, Int> = mapOf(
        "accounts" to accounts.size,
        "categories" to categories.size,
        "transactions" to transactions.size,
        NO_LONGER_WRITTEN to recurringMovements.orEmpty().size,
        "loans" to loans.size,
        "loan payments" to loanPayments.size,
        "monthly limits" to monthlyLimits.orEmpty().size,
    )

    private fun ledger(): LocalSnapshot = runBlocking { host.get<SnapshotStore>().export() }

    private fun deleteTheAccount() {
        openTheAccount()
        composeRule.onNode(hasText("Eliminar mi cuenta") and hasClickAction()).performScrollTo().performClick()
        composeRule.waitUntilDrawn(hasText("¿Eliminar tu cuenta?"))
        composeRule.onNode(hasText("Eliminar mi cuenta") and hasClickAction() and hasAnyAncestor(isDialog()))
            .performClick()
    }

    private fun openTheAccount() {
        openAjustes()
        composeRule.waitUntilDrawn(hasText(EMAIL))
        composeRule.onNodeWithText(EMAIL).performScrollTo().performClick()
        composeRule.waitUntilDrawn(hasText("Eliminar mi cuenta"))
    }

    private fun openAjustes() {
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.openAjustes()
        composeRule.waitUntilDrawn(hasText("Traer una copia"))
    }

    private companion object {
        const val DELETE_ACCOUNT: String = "POST /rest/v1/rpc/delete_account"
        const val DELETED: String = "Cuenta eliminada. Tus datos siguen en este teléfono."
        const val HALF_WAY: String =
            "Empezamos a borrar lo que guarda tu cuenta y no terminamos. Tu cuenta no fue eliminada"
        const val NO_LONGER_WRITTEN: String = "recurring movements"
    }
}

private class AccountServer {

    val copies: MutableList<String> = CopyOnWriteArrayList()
    val requests: MutableList<String> = CopyOnWriteArrayList()

    @Volatile
    var isBreakingOnDelete: Boolean = false

    suspend fun MockRequestHandleScope.answer(request: HttpRequestData): HttpResponseData {
        requests += "${request.method.value} ${request.url.encodedPath}"
        val body: String = request.body.toByteArray().decodeToString()
        if (request.method == HttpMethod.Delete && isBreakingOnDelete) {
            return respond("""{"message":"boom"}""", HttpStatusCode.InternalServerError, jsonHeaders)
        }
        if (request.method == HttpMethod.Delete) copies.removeAll { copy: String -> copy in body }
        val isFirstPage: Boolean = "\"offset\":0" in body
        return respond(
            content = if (isFirstPage) copies.toListing() else "[]",
            status = HttpStatusCode.OK,
            headers = jsonHeaders,
        )
    }

    private fun List<String>.toListing(): String = joinToString(prefix = "[", postfix = "]") { name: String ->
        """{"name":"$name","id":"$name","metadata":{},""" +
            """"created_at":"$DAY","updated_at":"$DAY","last_accessed_at":"$DAY"}"""
    }

    private companion object {
        const val DAY: String = "2026-08-01T09:00:00Z"
        val jsonHeaders: Headers = headersOf(HttpHeaders.ContentType, "application/json")
    }
}

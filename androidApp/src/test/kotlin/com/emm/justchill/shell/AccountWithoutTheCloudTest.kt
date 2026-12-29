package com.emm.justchill.shell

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
import com.emm.justchill.core.di.provideSupabaseClient
import com.emm.justchill.core.domain.auth.AuthRepository
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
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
            factory<AuthRepository> { DefaultAuthRepository(get()) }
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
    fun `signing out takes the row away and leaves the ledger as it was`() {
        signIn()
        val before: LocalSnapshot = ledgerWithASpend()
        openTheAccount()

        composeRule.onNode(hasText("Cerrar sesión") and hasClickAction()).performScrollTo().performClick()

        composeRule.waitUntilDrawn(hasText("Sesión cerrada. Tus datos siguen en este teléfono."))
        composeRule.waitUntilGone(hasText(EMAIL), from = hasText("Traer una copia"))
        assertEquals(listOf("POST /auth/v1/logout"), server.requests)
        assertSameRows(before)
    }

    @Test
    fun `deleting erases the stored copies and the account, and leaves the ledger as it was`() {
        server.copies += COPY
        signIn()
        val before: LocalSnapshot = ledgerWithASpend()

        deleteTheAccount()

        composeRule.waitUntilDrawn(hasText("Cuenta eliminada. Tus datos siguen en este teléfono."))
        composeRule.waitUntilGone(hasText(EMAIL), from = hasText("Traer una copia"))
        assertEquals(emptyList(), server.copies)
        assertEquals(1, server.requests.count { it == DELETE_ACCOUNT })
        val copyErasedAt: Int = server.requests.indexOfFirst { it.startsWith("DELETE ") }
        assertTrue(copyErasedAt in 0..<server.requests.indexOf(DELETE_ACCOUNT), "${server.requests}")
        assertSameRows(before)
    }

    @Test
    fun `a copy whose delete got no proof of its end keeps the account, and says that deleting had begun`() {
        server.copies += COPY
        server.isBreakingOnDelete = true
        signIn()
        val before: LocalSnapshot = ledgerWithASpend()

        deleteTheAccount()

        composeRule.waitUntilDrawn(
            hasContentDescription(
                "Empezamos a borrar lo que guarda tu cuenta y no terminamos. Tu cuenta no fue eliminada",
            ),
        )
        assertEquals(0, server.requests.count { it == DELETE_ACCOUNT })
        assertSameRows(before)
    }

    @Test
    fun `an account with no stored copy is deleted too`() {
        signIn()

        deleteTheAccount()

        composeRule.waitUntilDrawn(hasText("Cuenta eliminada. Tus datos siguen en este teléfono."))
        assertEquals(0, server.requests.count { it.startsWith("DELETE ") })
        assertEquals(1, server.requests.count { it == DELETE_ACCOUNT })
    }

    @Test
    fun `a reader with no session sees no account and no request goes out for them`() {
        openAjustes()

        composeRule.onNodeWithText("Tu cuenta").assertDoesNotExist()
        assertEquals(emptyList(), server.requests)
    }

    @Test
    fun `opening the account sends nothing by itself`() {
        signIn()

        openTheAccount()

        assertEquals(emptyList(), server.requests)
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

    private fun ledgerWithASpend(): LocalSnapshot {
        host.saveASpend()
        val ledger: LocalSnapshot = ledger()
        assertEquals(1, ledger.transactions.size)
        return ledger
    }

    private fun assertSameRows(before: LocalSnapshot) {
        val after: LocalSnapshot = ledger()
        assertEquals(before.rowCounts(), after.rowCounts())
        assertEquals(before, after)
    }

    private fun LocalSnapshot.rowCounts(): List<Int?> = listOf(
        accounts.size,
        categories.size,
        transactions.size,
        recurringMovements?.size,
        loans.size,
        loanPayments.size,
        monthlyLimits?.size,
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

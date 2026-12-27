package com.emm.justchill.shell

import android.content.Context
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.CommitHash
import com.emm.justchill.core.appModules
import com.emm.justchill.core.closeGraph
import com.emm.justchill.core.domain.account.AccountRepository
import com.emm.justchill.core.domain.account.AccountUpsert
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.preferences.AppPreferences
import com.emm.justchill.core.testPlatformModule
import com.russhwolf.settings.SettingsInitializer
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.core.module.Module
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.time.Clock
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
class AppNavHostTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var app: KoinApplication
    private lateinit var backDispatcher: OnBackPressedDispatcher

    private val midAugust: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-08-15T15:00:00Z")
    }

    private val hostModule: Module = module {
        single { CommitHash("test") }
        factory<Clock> { midAugust }
        factory { TimeZone.of("America/Lima") }
    }

    @Before
    fun setUp() {
        registerSqliteDriverOfThisClassLoader()
        SettingsInitializer().create(mockk<Context>(relaxed = true))
        app = koinApplication { modules(appModules(testPlatformModule) + hostModule) }
        app.koin.get<AppPreferences>().firstLaunchSeen = true
    }

    @After
    fun tearDown() {
        app.koin.closeGraph()
    }

    @Test
    fun `Reporte keeps the month it was on after a visit to Cuentas`() {
        openApp()
        tab("Reporte").performClick()
        composeRule.onNodeWithContentDescription("Mes anterior").performClick()
        composeRule.onNodeWithText("Julio 2026").assertIsDisplayed()

        tab("Cuentas").performClick()
        tab("Reporte").performClick()

        composeRule.onNodeWithText("Julio 2026").assertIsDisplayed()
    }

    @Test
    fun `Reporte counts a movement saved after its first visit`() {
        openApp()
        tab("Reporte").performClick()
        tab("Cuentas").performClick()
        saveSpendOf(Money(4_500L))

        tab("Reporte").performClick()

        composeRule.waitUntil { composeRule.onAllNodesWithText("Sin categoría").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun `the selected tab and what is open over it survive a restore`() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { KoinIsolatedContext(app) { AppNavHost() } }
        tab("Más").performClick()
        composeRule.onNodeWithText("Préstamos").performClick()

        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithContentDescription("Volver").performClick()
        tab("Más").assertIsSelected()
    }

    @Test
    fun `back from a tab returns to Movimientos and leaves the app from there`() {
        openApp()
        tab("Reporte").performClick()
        tab("Cuentas").performClick()

        composeRule.runOnUiThread { backDispatcher.onBackPressed() }

        tab("Movimientos").assertIsSelected()
        composeRule.runOnIdle { assertFalse(backDispatcher.hasEnabledCallbacks()) }
    }

    @Test
    fun `a shortcut opens over the tab it finds and back returns to that tab`() {
        var requestId: Int by mutableIntStateOf(0)
        var shortcut: ShortcutIntent by mutableStateOf(ShortcutIntent())
        composeRule.setContent {
            KoinIsolatedContext(app) { AppNavHost(shortcut = shortcut, shortcutRequestId = requestId) }
        }
        tab("Cuentas").performClick()

        shortcut = ShortcutIntent(action = ACTION_ADD_TRANSACTION)
        requestId = 1
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        tab("Cuentas").assertIsSelected()
    }

    private fun registerSqliteDriverOfThisClassLoader() {
        Class.forName("org.sqlite.JDBC")
    }

    private fun openApp() {
        composeRule.setContent {
            backDispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            KoinIsolatedContext(app) { AppNavHost() }
        }
    }

    private fun saveSpendOf(amount: Money): Unit = runBlocking {
        val account = AccountUpsert(AccountId("yape"), "Yape")
        app.koin.get<AccountRepository>().create(account)
        app.koin.get<TransactionRepository>().create(
            TransactionInsert(
                type = TransactionType.Spend,
                amount = amount,
                description = "Menú",
                categoryId = null,
                occurredAt = LocalDateTime(2026, Month.AUGUST, 10, 13, 0),
                accountId = account.accountId,
            ),
        )
    }

    private fun tab(label: String): SemanticsNodeInteraction {
        val isTheTab: SemanticsMatcher = hasContentDescription(label) and isSelectable()
        return composeRule.onNode(isTheTab)
    }
}

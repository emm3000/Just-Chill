package com.emm.justchill.feature.home.limitpad

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.limit.MonthlyLimitRepository
import com.emm.justchill.core.domain.limit.RemoveMonthlyLimitUseCase
import com.emm.justchill.core.domain.limit.SetMonthlyLimitUseCase
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.domain.transaction.MonthLedgerRepository
import com.emm.justchill.core.testing.FakeMonthLedgerRepository
import com.emm.justchill.core.testing.FakeMonthlyLimits
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.home.DECEMBER
import com.emm.justchill.feature.home.HomeRoute
import com.emm.justchill.feature.home.LimitPadRoute
import com.emm.justchill.feature.home.TabRoute
import com.emm.justchill.feature.home.bindingsOver
import com.emm.justchill.feature.home.december
import com.emm.justchill.feature.home.homeEntries
import com.emm.justchill.feature.home.homeModule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.TimeZone
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

private const val ANSWERED_WITHIN_MS: Long = 10_000L

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class LimitPadEntriesTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val limits = FakeMonthlyLimits()
    private val backStack: NavBackStack<NavKey> = NavBackStack(TabRoute, HomeRoute, LimitPadRoute)
    private val noonInDecember: Clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-12-27T17:00:00Z")
    }
    private val graph: KoinApplication = koinApplication {
        modules(
            homeModule,
            module {
                single<MonthlyLimitRepository> { limits }
                single<MonthLedgerRepository> { FakeMonthLedgerRepository() }
                single<TodayFlow> { FakeTodayFlow(MutableStateFlow(december(27))) }
                single<Clock> { noonInDecember }
                single<TimeZone> { TimeZone.UTC }
                factoryOf(::SetMonthlyLimitUseCase)
                factoryOf(::RemoveMonthlyLimitUseCase)
            },
        )
    }

    @Test
    fun `a limit used goes back to the page that opened the pad`() {
        render()
        composeRule.onNodeWithContentDescription("5").performClick()

        composeRule.onNodeWithText("Usar este límite").performClick()
        composeRule.waitUntil(timeoutMillis = ANSWERED_WITHIN_MS) { LimitPadRoute !in backStack }

        assertEquals(listOf<NavKey>(TabRoute, HomeRoute), backStack.toList())
        assertEquals(listOf(MonthlyLimit(DECEMBER, Money(500L))), limits.changes)
    }

    @Test
    fun `going on without a limit writes nothing`() {
        render()

        composeRule.onNodeWithText("Seguir sin límite").performClick()

        assertEquals(listOf<NavKey>(TabRoute, HomeRoute), backStack.toList())
        assertEquals(0, limits.writes)
    }

    private fun render() {
        val resolveEntry: (NavKey) -> NavEntry<NavKey> = entryProvider {
            homeEntries(
                bindings = bindingsOver(backStack),
                onOpenSettings = {},
                onOpenTransaction = { _, _ -> },
                onBringCopy = {},
            )
        }
        val entry: NavEntry<NavKey> = resolveEntry(LimitPadRoute)

        composeRule.setContent { KoinIsolatedContext(graph) { EmmTheme { entry.Content() } } }
        composeRule.waitUntil(timeoutMillis = ANSWERED_WITHIN_MS) {
            composeRule.onAllNodesWithText("Usar este límite").fetchSemanticsNodes().isNotEmpty()
        }
    }
}

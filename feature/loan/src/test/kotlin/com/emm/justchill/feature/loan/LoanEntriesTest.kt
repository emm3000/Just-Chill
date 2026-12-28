package com.emm.justchill.feature.loan

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.emm.justchill.core.domain.loan.DeleteLoanUseCase
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.RegisterLoanPaymentUseCase
import com.emm.justchill.core.domain.loan.UpdateLoanPaymentUseCase
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.PlatformHostActions
import com.emm.justchill.core.ui.navigation.ResultSlot
import com.emm.justchill.core.ui.navigation.ScreenResults
import com.emm.justchill.core.ui.navigation.TabBackStacks
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.serialization.Serializable
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock

private const val LONGER_THAN_THE_RETRIES_MILLIS: Long = 10_000L

@Serializable
private data object HomeRoute : BottomBarRoute

private class RecordingPlatformHostActions : PlatformHostActions {
    val shares: MutableList<Pair<String, String>> = mutableListOf()

    override val showGoogleSignIn: Boolean = false
    override val supportsPrivacyPolicy: Boolean = false
    override val supportsBackup: Boolean = false
    override val onShareText: (String, String) -> Unit = { title, text -> shares += title to text }
    override val onOpenEmailApp: () -> Unit = {}
    override val requestExport: (String, String, (Boolean) -> Unit) -> Unit = { _, _, _ -> }
    override val requestImport: () -> Unit = {}
    override val shareCsv: (String, String, () -> Unit) -> Unit = { _, _, _ -> }
}

private class PageLifecycleOwner : LifecycleOwner {
    override val lifecycle: LifecycleRegistry = LifecycleRegistry(this)
}

@RunWith(RobolectricTestRunner::class)
class LoanEntriesTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val loans: FakeLoanRepository = FakeLoanRepository(unpaidLoan)
    private val payments: FakeLoanPaymentRepository = FakeLoanPaymentRepository()
    private val platform: RecordingPlatformHostActions = RecordingPlatformHostActions()
    private val page: PageLifecycleOwner = PageLifecycleOwner()
    private var isPageShown: Boolean by mutableStateOf(true)
    private val messagesTrueOnceHeld: MutableList<Boolean> = mutableListOf()

    private val graph: KoinApplication = koinApplication {
        modules(
            loanModule,
            module {
                single<LoanRepository> { loans }
                single<LoanPaymentRepository> { payments }
                single<TodayFlow> { FakeTodayFlow(MutableStateFlow(LocalDate(2026, 8, 10))) }
                single<Clock> { noonInLima }
                single<TimeZone> { lima }
                single<UniqueIdProvider> { FixedPaymentId }
                factory { DeleteLoanUseCase(get()) }
                factory { RegisterLoanPaymentUseCase(get(), get(), get(), get(), get()) }
                factory { UpdateLoanPaymentUseCase(get(), get(), get(), get()) }
            },
        )
    }

    @Test
    fun `coming back to Préstamos reads what could not be read`() {
        comesBackToARepairedPage(
            LoansRoute,
            unread = "tus préstamos",
            read = hasContentDescription("Ana, te debe", substring = true),
        )
    }

    @Test
    fun `coming back to a person reads what could not be read`() {
        comesBackToARepairedPage(
            route = PersonLoansRoute(personKey = "ana", personName = "Ana"),
            unread = "los préstamos de esta persona",
            read = hasText("Te debe"),
        )
    }

    @Test
    fun `coming back to a loan reads what could not be read`() {
        comesBackToARepairedPage(LoanDetailRoute("loan-1"), unread = "este préstamo", read = hasText("Abonos"))
    }

    @Test
    fun `the message of a loan goes to the phone's share sheet`() {
        sharesTheMessageOf(LoanDetailRoute("loan-1"))
    }

    @Test
    fun `the message for a person goes to the phone's share sheet`() {
        sharesTheMessageOf(PersonLoansRoute(personKey = "ana", personName = "Ana"))
    }

    @Test
    fun `a double tap on a loan opens one share sheet`() {
        opensOneShareSheetOnADoubleTap(LoanDetailRoute("loan-1"))
    }

    @Test
    fun `a double tap on a person opens one share sheet`() {
        opensOneShareSheetOnADoubleTap(PersonLoansRoute(personKey = "ana", personName = "Ana"))
    }

    @Test
    fun `a loan shares again once its share sheet is left`() {
        sharesAgainAfterTheShareSheet(LoanDetailRoute("loan-1"))
    }

    @Test
    fun `a person's message is shared again once its share sheet is left`() {
        sharesAgainAfterTheShareSheet(PersonLoansRoute(personKey = "ana", personName = "Ana"))
    }

    private fun opensOneShareSheetOnADoubleTap(route: NavKey) {
        render(route)

        repeat(2) { composeRule.onNodeWithContentDescription(REQUEST_ACTION).performClick() }
        composeRule.waitForIdle()

        assertEquals(1, platform.shares.size)
    }

    private fun sharesAgainAfterTheShareSheet(route: NavKey) {
        render(route)
        composeRule.onNodeWithContentDescription(REQUEST_ACTION).performClick()
        composeRule.waitForIdle()

        composeRule.runOnUiThread {
            page.lifecycle.currentState = Lifecycle.State.STARTED
            page.lifecycle.currentState = Lifecycle.State.RESUMED
        }
        composeRule.onNodeWithContentDescription(REQUEST_ACTION).performClick()
        composeRule.waitForIdle()

        assertEquals(2, platform.shares.size)
    }

    private fun sharesTheMessageOf(route: NavKey) {
        render(route)

        composeRule.onNodeWithContentDescription(REQUEST_ACTION).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("Compartir mensaje" to "Me debes S/\u00A01,000.00, ¿me yapeas?"), platform.shares)
    }

    private fun comesBackToARepairedPage(route: NavKey, unread: String, read: SemanticsMatcher) {
        loans.isListReadable = false
        payments.breakListReads()
        render(route)
        composeRule.waitUntil(timeoutMillis = LONGER_THAN_THE_RETRIES_MILLIS) {
            composeRule.onAllNodesWithText("No pudimos leer $unread", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        isPageShown = false
        composeRule.waitForIdle()
        loans.isListReadable = true
        payments.repairListReads()
        isPageShown = true

        composeRule.onNode(read).assertIsDisplayed()
        assertEquals(listOf(false), messagesTrueOnceHeld)
    }

    private fun render(route: NavKey) {
        val bindings: NavHostBindings = NavHostBindings(
            tabStacks = TabBackStacks(
                home = HomeRoute,
                stacks = mapOf(HomeRoute to NavBackStack(HomeRoute, route)),
                selectedTab = mutableStateOf(HomeRoute),
            ),
            snackbarHostState = SnackbarHostState(),
            platform = platform,
            results = ScreenResults(
                createdCategory = ResultSlot(mutableStateOf(null)),
                savedMonth = ResultSlot(mutableStateOf(null)),
                pickedBackup = ResultSlot(mutableStateOf(null)),
            ),
            onMessage = { _, _, isStillTrue -> messagesTrueOnceHeld += isStillTrue() },
            onUndoable = { _, _, _ -> },
        )
        val resolveEntry: (NavKey) -> NavEntry<NavKey> = entryProvider { loanEntries(bindings) }
        val entry: NavEntry<NavKey> = resolveEntry(route)

        composeRule.runOnUiThread { page.lifecycle.currentState = Lifecycle.State.RESUMED }
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides page) {
                KoinIsolatedContext(graph) {
                    EmmTheme { if (isPageShown) entry.Content() }
                }
            }
        }
    }
}

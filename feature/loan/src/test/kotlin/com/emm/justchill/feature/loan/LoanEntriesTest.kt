package com.emm.justchill.feature.loan

import android.content.ClipboardManager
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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.DeleteLoanUseCase
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPaymentRepository
import com.emm.justchill.core.domain.loan.LoanPaymentUndoRepository
import com.emm.justchill.core.domain.loan.LoanRepository
import com.emm.justchill.core.domain.loan.LoanUndoRepository
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.loan.PersonBalanceRepository
import com.emm.justchill.core.domain.loan.PersonLoansRepository
import com.emm.justchill.core.domain.loan.PersonPaymentRepository
import com.emm.justchill.core.domain.loan.RegisterLoanPaymentUseCase
import com.emm.justchill.core.domain.loan.RegisterPersonPaymentUseCase
import com.emm.justchill.core.domain.loan.UpdateLoanPaymentUseCase
import com.emm.justchill.core.domain.shared.UniqueIdProvider
import com.emm.justchill.core.domain.time.TodayFlow
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.testing.FakeLoanPaymentUndoRepository
import com.emm.justchill.core.testing.FakeLoanUndoRepository
import com.emm.justchill.core.testing.FakePersonBalanceRepository
import com.emm.justchill.core.testing.FakePersonLoansRepository
import com.emm.justchill.core.testing.FakePersonPaymentRepository
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.testing.failedRead
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.PlatformHostActions
import com.emm.justchill.core.ui.navigation.ResultSlot
import com.emm.justchill.core.ui.navigation.ScreenResults
import com.emm.justchill.core.ui.navigation.TabBackStacks
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.loan.loans.borrowedFromRosa
import com.emm.justchill.feature.loan.loans.lentToAna
import com.emm.justchill.feature.loan.personloans.airportTaxi
import com.emm.justchill.feature.loan.personloans.birthdayLunch
import com.emm.justchill.feature.loan.personloans.concertTickets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.serialization.Serializable
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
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
    override val requestExport: (String, String, (FileSaveResult) -> Unit) -> Unit = { _, _, _ -> }
    override val requestImport: (() -> Unit) -> Unit = {}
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
    private val personBalances: FakePersonBalanceRepository = FakePersonBalanceRepository { flowOf(listOf(lentToAna)) }
    private val personLoans: FakePersonLoansRepository =
        FakePersonLoansRepository { flowOf(listOf(concertTickets, birthdayLunch, airportTaxi)) }
    private val whatAnaOwes: PersonLoansRoute = PersonLoansRoute("ana torres", "Ana Torres", LoanDirection.Lent)
    private val whatIsOwedToAna: PersonLoansRoute = PersonLoansRoute("ana torres", "Ana Torres", LoanDirection.Borrowed)
    private lateinit var backStack: NavBackStack<NavKey>
    private val payments: FakeLoanPaymentRepository = FakeLoanPaymentRepository()
    private val platform: RecordingPlatformHostActions = RecordingPlatformHostActions()
    private val page: PageLifecycleOwner = PageLifecycleOwner()
    private var isPageShown: Boolean by mutableStateOf(true)
    private val messagesTrueOnceHeld: MutableList<Boolean> = mutableListOf()
    private val undoables: MutableList<Pair<String, AppRoute?>> = mutableListOf()
    private val clipboard: ClipboardManager
        get() = RuntimeEnvironment.getApplication().getSystemService(ClipboardManager::class.java)
    private val undos: MutableList<suspend () -> Unit> = mutableListOf()
    private val personPayments: FakePersonPaymentRepository =
        FakePersonPaymentRepository(listOf(concertTickets, birthdayLunch, airportTaxi).map { it.balance })
    private val paymentUndo: FakeLoanPaymentUndoRepository = FakeLoanPaymentUndoRepository()
    private val anaPays: AddPaymentRoute = AddPaymentRoute("ana torres", "Ana Torres", LoanDirection.Lent)
    private val takenBackFromAna = TakenBackPayment(
        paymentId = FixedPaymentId.id,
        cents = 20_000L,
        method = PaymentMethod.Cash,
        paidAt = LocalDateTime(2026, Month.AUGUST, 10, 12, 0),
        note = "",
    )
    private val takenBackFromLuis = TakenBackLoan(
        loanId = "loan-luis",
        direction = LoanDirection.Lent,
        personName = "Luis",
        cents = 5_000L,
        interestBps = 0,
        lentAt = LocalDateTime(2026, Month.AUGUST, 9, 12, 0),
        note = "",
    )

    private val graph: KoinApplication = koinApplication {
        modules(
            loanModule,
            module {
                single<LoanRepository> { loans }
                single<LoanPaymentRepository> { payments }
                single<PersonBalanceRepository> { personBalances }
                single<PersonLoansRepository> { personLoans }
                single<TodayFlow> { FakeTodayFlow(MutableStateFlow(LocalDate(2026, 8, 10))) }
                single<Clock> { noonInLima }
                single<TimeZone> { lima }
                single<UniqueIdProvider> { FixedPaymentId }
                single<LoanUndoRepository> { FakeLoanUndoRepository() }
                single<PersonPaymentRepository> { personPayments }
                single<LoanPaymentUndoRepository> { paymentUndo }
                factory { RegisterPersonPaymentUseCase(get(), get(), get(), get()) }
                factory { CreateLoanUseCase(get(), get(), get()) }
                factory { DeleteLoanUseCase(get()) }
                factory { RegisterLoanPaymentUseCase(get(), get(), get(), get(), get()) }
                factory { UpdateLoanPaymentUseCase(get(), get(), get(), get()) }
            },
        )
    }

    @Test
    fun `coming back to Deudas reads what could not be read`() {
        personBalances.read = { failedRead() }
        render(LoansRoute)
        waitUntilDrawn("No pudimos leer tus deudas")
        isPageShown = false
        composeRule.waitForIdle()

        personBalances.read = { flowOf(listOf(lentToAna)) }
        isPageShown = true

        composeRule.onNodeWithText("Ana Torres").assertIsDisplayed()
    }

    @Test
    fun `leaving Deudas after a failed read starts no read`() {
        var reads: Int = 0
        personBalances.read = {
            reads++
            failedRead()
        }
        render(LoansRoute)
        waitUntilDrawn("No pudimos leer tus deudas")

        isPageShown = false
        composeRule.waitForIdle()
        val readsOnceLeft: Int = reads
        isPageShown = true
        composeRule.waitForIdle()

        assertEquals(listOf(1, 2), listOf(readsOnceLeft, reads))
    }

    @Test
    fun `pressing a person of Deudas opens that person's page`() {
        render(LoansRoute)

        composeRule.onNodeWithText("Ana Torres").performClick()
        composeRule.waitForIdle()

        assertEquals<NavKey>(whatAnaOwes, backStack.last())
    }

    @Test
    fun `pressing whoever lent to the reader opens what the reader owes`() {
        personBalances.read = { flowOf(listOf(borrowedFromRosa)) }
        render(LoansRoute)

        composeRule.onNodeWithText("Rosa").performClick()
        composeRule.waitForIdle()

        assertEquals<NavKey>(PersonLoansRoute("rosa", "Rosa", LoanDirection.Borrowed), backStack.last())
    }

    @Test
    fun `the other direction takes the place of the page it was opened from`() {
        render(whatAnaOwes)

        composeRule.onNodeWithText("También le debes").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<NavKey>(HomeRoute, whatIsOwedToAna), backStack.toList())
    }

    @Test
    fun `each direction draws its own debts`() {
        render(whatIsOwedToAna)

        composeRule.onNodeWithText("Taxi al aeropuerto").assertIsDisplayed()
    }

    @Test
    fun `noting a payment opens its pad`() {
        render(whatAnaOwes)

        composeRule.onNodeWithText("Me pagó").performClick()
        composeRule.waitForIdle()

        assertEquals<NavKey>(anaPays, backStack.last())
    }

    @Test
    fun `a double tap on the payment opens one pad`() {
        render(whatAnaOwes)

        repeat(2) { composeRule.onNodeWithText("Me pagó").performClick() }
        composeRule.waitForIdle()

        assertEquals(listOf<NavKey>(HomeRoute, whatAnaOwes, anaPays), backStack.toList())
    }

    @Test
    fun `noting a payment goes back to the pad that was left under the person`() {
        val kept: AddPaymentRoute = anaPays.copy(takenBack = takenBackFromAna)
        render(whatAnaOwes, under = listOf(kept))

        composeRule.onNodeWithText("Me pagó").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<NavKey>(HomeRoute, kept), backStack.toList())
    }

    @Test
    fun `the pad left for the other direction is not taken for this one`() {
        render(whatAnaOwes, under = listOf(anaPays.copy(direction = LoanDirection.Borrowed)))

        composeRule.onNodeWithText("Me pagó").performClick()
        composeRule.waitForIdle()

        assertEquals<NavKey>(anaPays, backStack.last())
    }

    @Test
    fun `a payment saved goes back to the person with Deshacer`() {
        render(anaPays, under = listOf(whatAnaOwes))

        savePaymentOfTwoHundred()

        val expected = AddPaymentRoute(
            personKey = "ana torres",
            personName = "Ana Torres",
            direction = LoanDirection.Lent,
            takenBack = takenBackFromAna,
        )
        assertEquals(listOf<NavKey>(HomeRoute, whatAnaOwes), backStack.toList())
        assertEquals(
            listOf<Pair<String, AppRoute?>>("Guardaste S/\u00A0200.00 que te pagó Ana Torres" to expected),
            undoables.toList(),
        )
    }

    @Test
    fun `Deshacer takes back every payment of that save`() {
        render(anaPays, under = listOf(whatAnaOwes))
        savePaymentOfTwoHundred()

        runBlocking { undos.single()() }

        assertEquals(personPayments.savedTogether.toList(), paymentUndo.undoneSaves.toList())
        assertEquals(listOf(12_500L, 7_500L), paymentUndo.undoneSaves.single().map { it.amount.cents })
    }

    @Test
    fun `what the reader paid is told to the reader`() {
        render(anaPays.copy(direction = LoanDirection.Borrowed), under = listOf(whatIsOwedToAna))

        composeRule.onNodeWithText("Todo, S/\u00A040.00").performClick()
        savePayment()

        assertEquals(listOf("Guardaste S/\u00A040.00 que le pagaste a Ana Torres"), undoables.map { it.first })
    }

    @Test
    fun `the way back of a person leaves the page`() {
        render(whatAnaOwes)

        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<NavKey>(HomeRoute), backStack.toList())
    }

    @Test
    fun `noting a debt from Deudas opens its pad`() {
        render(LoansRoute)

        composeRule.onNodeWithContentDescription("Anotar una deuda").performClick()
        composeRule.waitForIdle()

        assertEquals<NavKey>(AddLoanRoute(), backStack.last())
    }

    @Test
    fun `noting a debt goes back to the pad that was left under Deudas`() {
        val kept = AddLoanRoute(takenBack = takenBackFromLuis)
        render(LoansRoute, under = listOf(kept))

        composeRule.onNodeWithContentDescription("Anotar una deuda").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<NavKey>(HomeRoute, kept), backStack.toList())
    }

    @Test
    fun `a debt saved goes back to Deudas with Deshacer`() {
        render(AddLoanRoute(), under = listOf(LoansRoute))

        saveFiftyFor("Ana Torres")

        assertEquals(listOf<NavKey>(HomeRoute, LoansRoute), backStack.toList())
        assertEquals(listOf("Guardaste S/\u00A050.00 que le prestaste a Ana Torres"), undoables.map { it.first })
    }

    @Test
    fun `Deshacer opens the pad with the debt that was saved`() {
        render(AddLoanRoute(), under = listOf(LoansRoute))
        composeRule.onNodeWithText("Me prestaron").performClick()

        saveFiftyFor("Ana Torres")

        val expected = TakenBackLoan(
            loanId = FixedPaymentId.id,
            direction = LoanDirection.Borrowed,
            personName = "Ana Torres",
            cents = 5_000L,
            interestBps = 0,
            lentAt = LocalDateTime(2026, Month.AUGUST, 10, 12, 0),
            note = "",
        )
        assertEquals(
            listOf<Pair<String, AppRoute?>>(
                "Guardaste S/\u00A050.00 que te prestó Ana Torres" to AddLoanRoute(takenBack = expected),
            ),
            undoables.toList(),
        )
    }

    @Test
    fun `coming back to a pad that already left says nothing twice`() {
        render(AddLoanRoute(), under = listOf(LoansRoute))
        saveFiftyFor("Ana Torres")

        composeRule.runOnUiThread {
            page.lifecycle.currentState = Lifecycle.State.STARTED
            page.lifecycle.currentState = Lifecycle.State.RESUMED
        }
        composeRule.waitForIdle()

        assertEquals(1, undoables.size)
        assertEquals(listOf<NavKey>(HomeRoute, LoansRoute), backStack.toList())
    }

    @Test
    fun `closing the pad saves nothing`() {
        render(AddLoanRoute(), under = listOf(LoansRoute))
        composeRule.onNodeWithContentDescription("5").performClick()

        composeRule.onNodeWithContentDescription("Cerrar").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<NavKey>(HomeRoute, LoansRoute), backStack.toList())
        assertEquals(emptyList(), undoables)
    }

    @Test
    fun `the way back of Deudas leaves it`() {
        render(LoansRoute)

        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf<NavKey>(HomeRoute), backStack.toList())
    }

    @Test
    fun `coming back to a person reads what could not be read`() {
        personLoans.read = { failedRead() }
        render(whatAnaOwes)
        waitUntilDrawn("No pudimos leer estas deudas")
        isPageShown = false
        composeRule.waitForIdle()

        personLoans.read = { flowOf(listOf(concertTickets)) }
        isPageShown = true

        composeRule.onNodeWithText("Te debe").assertIsDisplayed()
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
        renderAskingAna()

        composeRule.onNodeWithText("Enviar por…").performClick()
        composeRule.waitForIdle()

        val message: String = platform.shares.single().second
        assertTrue(message.startsWith("Hola, Ana Torres. ¿Me puedes pagar los S/\u00A0245.00 cuando tengas?"), message)
    }

    @Test
    fun `asking for the money sends nothing by itself`() {
        renderAskingAna()

        composeRule.onNodeWithText("Enviar por…").assertIsDisplayed()
        assertEquals(emptyList(), platform.shares)
    }

    @Test
    fun `copying the message leaves the telling to a phone that shows what it copied`() {
        copyTheMessageForAna()

        assertTrue(copiedText().startsWith("Hola, Ana Torres."), copiedText())
        assertEquals(emptyList(), messagesTrueOnceHeld)
    }

    @Test
    @Config(sdk = [28])
    fun `a phone that shows nothing is told that the message was copied`() {
        copyTheMessageForAna()

        assertTrue(copiedText().startsWith("Hola, Ana Torres."), copiedText())
        assertEquals(1, messagesTrueOnceHeld.size)
    }

    @Test
    fun `a double tap on a loan opens one share sheet`() {
        render(LoanDetailRoute("loan-1"))

        repeat(2) { composeRule.onNodeWithContentDescription(REQUEST_ACTION).performClick() }
        composeRule.waitForIdle()

        assertEquals(1, platform.shares.size)
    }

    @Test
    fun `a double tap on a person opens one share sheet`() {
        renderAskingAna()

        repeat(2) { composeRule.onNodeWithText("Enviar por…").performClick() }
        composeRule.waitForIdle()

        assertEquals(1, platform.shares.size)
    }

    @Test
    fun `a loan shares again once its share sheet is left`() {
        render(LoanDetailRoute("loan-1"))

        sharesAgainAfterTheShareSheet(hasContentDescription(REQUEST_ACTION))
    }

    @Test
    fun `a person's message is shared again once its share sheet is left`() {
        renderAskingAna()

        sharesAgainAfterTheShareSheet(hasText("Enviar por…"))
    }

    private fun saveFiftyFor(personName: String) {
        listOf("5", "0").forEach { key -> composeRule.onNodeWithContentDescription(key).performClick() }
        composeRule.onNodeWithText(personName).performClick()
        composeRule.waitUntil { undoables.isNotEmpty() }
        composeRule.waitForIdle()
    }

    private fun waitUntilDrawn(text: String) {
        composeRule.waitUntil(timeoutMillis = LONGER_THAN_THE_RETRIES_MILLIS) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun savePaymentOfTwoHundred() {
        listOf("2", "0", "0").forEach { key -> composeRule.onNodeWithContentDescription(key).performClick() }
        savePayment()
    }

    private fun savePayment() {
        composeRule.onNodeWithText("Guardar el pago").performClick()
        composeRule.waitUntil { undoables.isNotEmpty() }
        composeRule.waitForIdle()
    }

    private fun copyTheMessageForAna() {
        renderAskingAna()
        composeRule.onNodeWithText("Copiar").performClick()
        composeRule.waitUntil { clipboard.hasPrimaryClip() }
        composeRule.waitForIdle()
    }

    private fun copiedText(): String = clipboard.primaryClip?.getItemAt(0)?.text.toString()

    private fun renderAskingAna() {
        render(whatAnaOwes)
        composeRule.onNodeWithText("Pedirle la plata").performClick()
        composeRule.waitForIdle()
    }

    private fun sharesAgainAfterTheShareSheet(share: SemanticsMatcher) {
        composeRule.onNode(share).performClick()
        composeRule.waitForIdle()

        composeRule.runOnUiThread {
            page.lifecycle.currentState = Lifecycle.State.STARTED
            page.lifecycle.currentState = Lifecycle.State.RESUMED
        }
        composeRule.onNode(share).performClick()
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

    private fun render(route: NavKey, under: List<NavKey> = emptyList()) {
        backStack = NavBackStack<NavKey>(HomeRoute).apply { addAll(under + route) }
        val bindings: NavHostBindings = NavHostBindings(
            tabStacks = TabBackStacks(
                home = HomeRoute,
                stacks = mapOf(HomeRoute to backStack),
                selectedTab = mutableStateOf(HomeRoute),
            ),
            snackbarHostState = SnackbarHostState(),
            platform = platform,
            results = ScreenResults(
                createdCategory = ResultSlot(mutableStateOf(null)),
                savedMonth = ResultSlot(mutableStateOf(null)),
                pickedFile = ResultSlot(mutableStateOf(null)),
                padType = ResultSlot(mutableStateOf(null)),
            ),
            onMessage = { _, _, isStillTrue -> messagesTrueOnceHeld += isStillTrue() },
            onUndoable = { text, pageAfterUndo, undo ->
                undoables += text to pageAfterUndo
                undos += undo
            },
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

package com.emm.justchill.feature.transaction.capture

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.emm.justchill.core.domain.transaction.TransactionUndoRepository
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.testing.FakeTransactionUndoRepository
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.PlatformHostActions
import com.emm.justchill.core.ui.navigation.ResultSlot
import com.emm.justchill.core.ui.navigation.ScreenResults
import com.emm.justchill.core.ui.navigation.TabBackStacks
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.transaction.AddTransactionRoute
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.core.KoinApplication
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

private const val SAVED: String = "Guardaste S/\u00A018.00 en Comida"

@RunWith(RobolectricTestRunner::class)
class TransactionEntriesTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val messages: MutableList<String> = mutableListOf()
    private val undoables: MutableList<String> = mutableListOf()

    @Test
    fun `a save is told with Deshacer`() {
        val pad: AddTransactionViewModel = PadLedger().openPad()
        show(pad)

        saveIn(pad)

        assertEquals(listOf(SAVED), undoables)
        assertEquals(emptyList(), messages)
    }

    @Test
    fun `a save from before the process died is told without Deshacer`() {
        val ledger = PadLedger()
        saveIn(ledger.openPad())

        show(ledger.openPadOffScreen(ledger.savedState.leftByTheProcess()))

        assertEquals(listOf(SAVED), messages)
        assertEquals(emptyList(), undoables)
    }

    @Test
    fun `a save without a category is told so`() {
        val pad: AddTransactionViewModel = PadLedger().openPad()
        show(pad)

        saveIn(pad) { onIntent(AddTransactionIntent.OnNoCategoryPicked) }

        assertEquals(listOf("Guardaste S/\u00A018.00 sin categoría"), undoables)
    }

    private fun saveIn(pad: AddTransactionViewModel, pick: AddTransactionViewModel.() -> Unit = { tap(food) }) {
        composeRule.runOnUiThread {
            pad.press("18")
            pad.pick()
        }
        composeRule.waitUntil { pad.state.value.attempt is SaveAttempt.Done }
        composeRule.waitForIdle()
    }

    private fun show(pad: AddTransactionViewModel) {
        val route = AddTransactionRoute()
        val resolveEntry: (NavKey) -> NavEntry<NavKey> = entryProvider {
            transactionEntries(bindingsOver(route), onAddNewAccount = { true }, onAddNewCategory = { _, _ -> true })
        }
        val entry: NavEntry<NavKey> = resolveEntry(route)
        val page = ShownPage()
        val graph: KoinApplication = koinApplication {
            modules(
                module {
                    viewModel { pad }
                    single<TransactionUndoRepository> { FakeTransactionUndoRepository() }
                },
            )
        }

        composeRule.runOnUiThread { page.lifecycle.currentState = Lifecycle.State.RESUMED }
        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides page) {
                KoinIsolatedContext(graph) { EmmTheme { entry.Content() } }
            }
        }
        composeRule.waitForIdle()
    }

    private fun bindingsOver(route: AddTransactionRoute): NavHostBindings = NavHostBindings(
        tabStacks = TabBackStacks(
            home = HomeTab,
            stacks = mapOf(HomeTab to NavBackStack(HomeTab, route)),
            selectedTab = mutableStateOf(HomeTab),
        ),
        snackbarHostState = SnackbarHostState(),
        platform = NoPlatform,
        results = ScreenResults(
            createdCategory = ResultSlot(mutableStateOf(null)),
            savedMonth = ResultSlot(mutableStateOf(null)),
            pickedFile = ResultSlot(mutableStateOf(null)),
            padType = ResultSlot(mutableStateOf(null)),
        ),
        onMessage = { text, _, _ -> messages += text },
        onUndoable = { text, _, _ -> undoables += text },
    )
}

private data object HomeTab : BottomBarRoute

private class ShownPage : LifecycleOwner {
    override val lifecycle: LifecycleRegistry = LifecycleRegistry(this)
}

private data object NoPlatform : PlatformHostActions {
    override val showGoogleSignIn: Boolean = false
    override val supportsPrivacyPolicy: Boolean = false
    override val supportsBackup: Boolean = false
    override val onShareText: (String, String) -> Unit = { _, _ -> }
    override val onOpenEmailApp: () -> Unit = {}
    override val requestExport: (String, String, (FileSaveResult) -> Unit) -> Unit = { _, _, _ -> }
    override val requestImport: (() -> Unit) -> Unit = {}
    override val shareCsv: (String, String, () -> Unit) -> Unit = { _, _, _ -> }
}

package com.emm.justchill.feature.profile

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeDriveCopyMemory
import com.emm.justchill.core.testing.FakeMonthlyLimits
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.PlatformHostActions
import com.emm.justchill.core.ui.navigation.ResultSlot
import com.emm.justchill.core.ui.navigation.ScreenResults
import com.emm.justchill.core.ui.navigation.TabBackStacks
import com.emm.justchill.core.ui.theme.EmmTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.serialization.Serializable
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

@Serializable
private data object TabRoute : BottomBarRoute

private object SilentPlatformHostActions : PlatformHostActions {
    override val onShareText: (String, String) -> Unit = { _, _ -> }
    override val requestExport: (String, String, (FileSaveResult) -> Unit) -> Unit = { _, _, _ -> }
    override val requestImport: (() -> Unit) -> Unit = {}
    override val shareCsv: (String, String, () -> Unit) -> Unit = { _, _, _ -> }
}

@RunWith(RobolectricTestRunner::class)
class ProfileEntriesTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val backStack: NavBackStack<NavKey> = NavBackStack(TabRoute, ProfileRoute)
    private val graph: KoinApplication = koinApplication { modules(module { viewModel { profileViewModel() } }) }

    @Test
    fun `bringing a copy opens its page`() {
        openAjustes()

        composeRule.onNode(hasText("Traer una copia") and hasClickAction()).performScrollTo().performClick()

        assertEquals(listOf(TabRoute, ProfileRoute, BringCopyRoute), backStack.toList())
    }

    private fun openAjustes() {
        val bindings = NavHostBindings(
            tabStacks = TabBackStacks(
                home = TabRoute,
                stacks = mapOf(TabRoute to backStack),
                selectedTab = mutableStateOf(TabRoute),
            ),
            snackbarHostState = SnackbarHostState(),
            platform = SilentPlatformHostActions,
            results = ScreenResults(
                createdCategory = ResultSlot(mutableStateOf(null)),
                createdAccount = ResultSlot(mutableStateOf(null)),
                savedMonth = ResultSlot(mutableStateOf(null)),
                pickedFile = ResultSlot(mutableStateOf(null)),
                padType = ResultSlot(mutableStateOf(null)),
            ),
            onMessage = { _, _, _ -> },
            onUndoable = { _, _, _ -> },
        )
        val resolveEntry: (NavKey) -> NavEntry<NavKey> = entryProvider {
            profileEntries(
                bindings = bindings,
                appVersion = "2.7.0",
                onLimitClick = {},
                onCategoriesClick = {},
                onAccountsClick = {},
            )
        }
        val entry: NavEntry<NavKey> = resolveEntry(ProfileRoute)
        composeRule.setContent { KoinIsolatedContext(graph) { EmmTheme { entry.Content() } } }
        composeRule.waitForIdle()
    }

    private fun profileViewModel(): ProfileViewModel {
        val todayFlow = FakeTodayFlow(MutableStateFlow(LocalDate(2026, Month.DECEMBER, 27)))
        return ProfileViewModel(
            exportTransactionsCsv = mockk(),
            themeSetting = HeldTheme(),
            phoneFileExport = PhoneFileExport(
                backupRepository = mockk(),
                exportHistory = mockk { every { daysSinceLastExport(any()) } returns null },
                todayFlow = todayFlow,
                clock = mockk(),
                appVersion = "2.7.0",
            ),
            rows = ProfileRowsReader(
                todayFlow = todayFlow,
                monthlyLimitRepository = FakeMonthlyLimits(),
                categoryRepository = mockk { every { all() } returns flowOf(emptyList()) },
                accountRepository = ReadOnlyAccountRepository(),
                driveAvailability = FakeBackupAvailability(isAvailable = false),
                driveCopyMemory = FakeDriveCopyMemory(),
                zone = TimeZone.UTC,
            ),
        )
    }
}

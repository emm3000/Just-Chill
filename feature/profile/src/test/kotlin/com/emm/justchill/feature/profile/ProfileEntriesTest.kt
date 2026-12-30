package com.emm.justchill.feature.profile

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.emm.justchill.core.domain.auth.GetSessionStatusUseCase
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.testing.FakeBackupAvailability
import com.emm.justchill.core.testing.FakeMonthlyLimits
import com.emm.justchill.core.testing.FakeTodayFlow
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.PlatformHostActions
import com.emm.justchill.core.ui.navigation.ResultSlot
import com.emm.justchill.core.ui.navigation.ScreenResults
import com.emm.justchill.core.ui.navigation.TabBackStacks
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.profile.cloud.CloudCopyReader
import com.emm.justchill.feature.profile.cloud.CloudCopyRoute
import com.emm.justchill.feature.profile.cloud.CloudCopySeverity
import com.emm.justchill.feature.profile.cloud.CloudCopyStatus
import com.emm.justchill.feature.profile.cloud.FakeBackupController
import com.emm.justchill.feature.profile.cloud.FakeBackupRepository
import com.emm.justchill.feature.profile.cloud.action
import com.emm.justchill.feature.profile.cloud.dec27
import com.emm.justchill.feature.profile.cloud.everyCloudCopyStatus
import com.emm.justchill.feature.profile.cloud.severity
import com.emm.justchill.feature.profile.identity.FakeAuthRepository
import com.emm.justchill.feature.profile.replace.PhoneFileWriter
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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
    override val onOpenEmailApp: () -> Unit = {}
    override val requestExport: (String, String, (FileSaveResult) -> Unit) -> Unit = { _, _, _ -> }
    override val requestImport: (() -> Unit) -> Unit = {}
    override val shareCsv: (String, String, () -> Unit) -> Unit = { _, _, _ -> }
}

@RunWith(RobolectricTestRunner::class)
class ProfileEntriesTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val backStack: NavBackStack<NavKey> = NavBackStack(TabRoute, ProfileRoute)
    private val controller = FakeBackupController()
    private var isCloudBackupAvailable: Boolean = true
    private val status: MutableStateFlow<CloudCopyStatus> = MutableStateFlow(CloudCopyStatus.Loading)
    private val graph: KoinApplication = koinApplication { modules(module { viewModel { profileViewModel() } }) }

    private val notice: SemanticsMatcher = hasText("Abrir Copia en la nube") and hasClickAction()
    private val row: SemanticsMatcher = hasText("Copia en la nube") and hasClickAction()

    @Test
    fun `the notice of every status with an action opens the page of the cloud and starts nothing`() {
        openAjustes()

        for (shown: CloudCopyStatus in everyCloudCopyStatus.filter { it.action() != null && it.hasNotice() }) {
            assertOpensThePageAndStartsNothing(notice, shown)
        }
    }

    @Test
    fun `without a notice the row opens the page of the cloud and starts nothing`() {
        openAjustes()

        for (shown: CloudCopyStatus in everyCloudCopyStatus.filterNot { it.hasNotice() }) {
            composeRule.onNode(notice).assertDoesNotExist()
            assertOpensThePageAndStartsNothing(row, shown)
        }
    }

    @Test
    fun `with the cloud on, bringing a copy opens its page`() {
        isCloudBackupAvailable = true

        assertBringingACopyOpensItsPage()
    }

    @Test
    fun `with the cloud off, bringing a copy opens its page`() {
        isCloudBackupAvailable = false

        assertBringingACopyOpensItsPage()
    }

    private fun assertBringingACopyOpensItsPage() {
        openAjustes()

        composeRule.onNode(hasText("Traer una copia") and hasClickAction()).performScrollTo().performClick()

        assertEquals(listOf(TabRoute, ProfileRoute, BringCopyRoute), backStack.toList())
    }

    private fun CloudCopyStatus.hasNotice(): Boolean = severity() != CloudCopySeverity.Normal

    private fun assertOpensThePageAndStartsNothing(door: SemanticsMatcher, shown: CloudCopyStatus) {
        status.value = shown
        composeRule.waitForIdle()

        composeRule.onNode(door).performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(TabRoute, ProfileRoute, CloudCopyRoute), backStack.toList(), "$shown")
        assertEquals(emptyList(), controller.asked, "$shown")
        composeRule.onNode(isDialog()).assertDoesNotExist()
        backStack.removeLastOrNull()
        status.value = CloudCopyStatus.Loading
        composeRule.waitForIdle()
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
                onSignInClick = {},
            )
        }
        val entry: NavEntry<NavKey> = resolveEntry(ProfileRoute)
        composeRule.setContent { KoinIsolatedContext(graph) { EmmTheme { entry.Content() } } }
        composeRule.waitForIdle()
    }

    private fun profileViewModel(): ProfileViewModel {
        val todayFlow = FakeTodayFlow(MutableStateFlow(dec27))
        val repository = FakeBackupRepository()
        val statusReader: CloudCopyReader = mockk { every { this@mockk.invoke() } returns status }
        return ProfileViewModel(
            backupController = controller,
            cloudCopyReader = statusReader,
            backupAvailability = FakeBackupAvailability(isCloudBackupAvailable),
            exportTransactionsCsv = mockk(),
            themeSetting = HeldTheme(),
            phoneFileExport = PhoneFileExport(
                phoneFileWriter = PhoneFileWriter(
                    backupRepository = repository,
                    todayFlow = todayFlow,
                    clock = mockk(),
                    appVersion = "2.7.0",
                ),
                exportHistory = mockk { every { daysSinceLastExport(any()) } returns null },
                todayFlow = todayFlow,
            ),
            rows = ProfileRowsReader(
                todayFlow = todayFlow,
                monthlyLimitRepository = FakeMonthlyLimits(),
                categoryRepository = mockk { every { all() } returns flowOf(emptyList()) },
                accountRepository = ReadOnlyAccountRepository(),
                getSessionStatus = GetSessionStatusUseCase(FakeAuthRepository()),
            ),
        )
    }
}

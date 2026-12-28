package com.emm.justchill.feature.onboarding

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.PlatformHostActions
import com.emm.justchill.core.ui.navigation.ResultSlot
import com.emm.justchill.core.ui.navigation.ScreenResults
import com.emm.justchill.core.ui.navigation.TabBackStacks
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.Serializable
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@Serializable
private data object HomeRoute : BottomBarRoute

@Serializable
private data object PadRoute : AppRoute

private object SilentPlatformHostActions : PlatformHostActions {
    override val showGoogleSignIn: Boolean = false
    override val supportsPrivacyPolicy: Boolean = false
    override val supportsBackup: Boolean = false
    override val onShareText: (String, String) -> Unit = { _, _ -> }
    override val onOpenEmailApp: () -> Unit = {}
    override val requestExport: (String, String, (FileSaveResult) -> Unit) -> Unit = { _, _, _ -> }
    override val requestImport: (() -> Unit) -> Unit = {}
    override val shareCsv: (String, String, () -> Unit) -> Unit = { _, _, _ -> }
}

@RunWith(RobolectricTestRunner::class)
class OnboardingEntriesTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var firstLaunchSeenWrites: Int = 0
    private val isFirstLaunchSeen: MutableStateFlow<Boolean> = MutableStateFlow(false)
    private var isBringing: Boolean by mutableStateOf(false)

    @Test
    fun `the first spend opens its pad over the home list`() {
        val backStack: NavBackStack<NavKey> = NavBackStack(WelcomeRoute)
        renderWelcomeEntry(backStack)

        composeRule.onNodeWithText("Anotar mi primer gasto").performClick()

        composeRule.waitForIdle()
        assertEquals(1, firstLaunchSeenWrites)
        assertEquals(listOf<NavKey>(HomeRoute, PadRoute), backStack.toList())
    }

    @Test
    fun `a page already seen roots the stack at the home list`() {
        val backStack: NavBackStack<NavKey> = NavBackStack(WelcomeRoute)
        renderWelcomeEntry(backStack)

        isFirstLaunchSeen.value = true
        composeRule.waitForIdle()

        assertEquals(listOf<NavKey>(HomeRoute), backStack.toList())
    }

    @Test
    fun `a page seen while a copy is on its way waits for it`() {
        val backStack: NavBackStack<NavKey> = NavBackStack(WelcomeRoute)
        renderWelcomeEntry(backStack)
        composeRule.onNodeWithText("Ya tengo una copia").performClick()
        composeRule.waitForIdle()

        isFirstLaunchSeen.value = true
        composeRule.waitForIdle()
        val stackMeanwhile: List<NavKey> = backStack.toList()
        isBringing = false
        composeRule.waitForIdle()

        assertEquals(listOf<NavKey>(WelcomeRoute), stackMeanwhile)
        assertEquals(listOf<NavKey>(HomeRoute), backStack.toList())
    }

    @Test
    fun `asking for a copy stays on the page until it lands`() {
        val backStack: NavBackStack<NavKey> = NavBackStack(WelcomeRoute)
        renderWelcomeEntry(backStack)

        composeRule.onNodeWithText("Ya tengo una copia").performClick()

        composeRule.onNodeWithText("Trayendo tu copia…").assertIsDisplayed()
        assertEquals(0, firstLaunchSeenWrites)
        assertEquals(listOf<NavKey>(WelcomeRoute), backStack.toList())
    }

    private fun renderWelcomeEntry(backStack: NavBackStack<NavKey>) {
        val bindings: NavHostBindings = NavHostBindings(
            tabStacks = TabBackStacks(
                home = HomeRoute,
                stacks = mapOf(HomeRoute to backStack),
                selectedTab = mutableStateOf(HomeRoute),
            ),
            snackbarHostState = SnackbarHostState(),
            platform = SilentPlatformHostActions,
            results = ScreenResults(
                createdCategory = ResultSlot(mutableStateOf(null)),
                savedMonth = ResultSlot(mutableStateOf(null)),
                pickedFile = ResultSlot(mutableStateOf(null)),
                padType = ResultSlot(mutableStateOf(null)),
            ),
            onMessage = { _, _, _ -> },
            onUndoable = { _, _, _ -> },
        )
        val resolveEntry: (NavKey) -> NavEntry<NavKey> = entryProvider {
            onboardingEntries(
                bindings = bindings,
                home = HomeRoute,
                isFirstLaunchSeen = isFirstLaunchSeen,
                onFirstLaunchSeen = {
                    firstLaunchSeenWrites += 1
                    isFirstLaunchSeen.value = true
                },
                onFirstSpend = { nav -> nav.push(PadRoute) },
                bringCopyHost = { page -> page(isBringing) { isBringing = true } },
            )
        }
        val welcomeEntry: NavEntry<NavKey> = resolveEntry(backStack.last())

        composeRule.setContent {
            EmmTheme {
                welcomeEntry.Content()
            }
        }
    }
}

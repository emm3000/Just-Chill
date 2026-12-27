package com.emm.justchill.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.emm.justchill.core.CommitHash
import com.emm.justchill.core.backup.BackupDisclosureSignal
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.preferences.AppPreferences
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.ui.atoms.EmmSnackbarHost
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.atoms.showEmmSnackbar
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.PlatformHostActions
import com.emm.justchill.core.ui.navigation.TabBackStacks
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.core.ui.navigation.rememberTabBackStacks
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.onboarding.ManifestoRoute
import com.emm.justchill.feature.transaction.AddTransactionRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.core.qualifier.named

@Composable
fun AppNavHost(modifier: Modifier = Modifier, shortcut: ShortcutIntent = ShortcutIntent(), shortcutRequestId: Int = 0) {
    EmmTheme {
        val colors: EmmColors = LocalEmmColors.current
        val appPrefs: AppPreferences = koinInject()
        val appVersion: String = koinInject(named("appVersion"))
        val commitHash: String = koinInject<CommitHash>().value
        val disclosureSignal: BackupDisclosureSignal = koinInject()
        val disclosurePending: Boolean by disclosureSignal.isPending.collectAsStateWithLifecycle(false)

        val firstRoute: NavKey = remember {
            if (appPrefs.firstLaunchSeen) HOME_ROUTE else ManifestoRoute()
        }
        val tabStacks: TabBackStacks =
            rememberTabBackStacks(home = HOME_ROUTE, tabs = TAB_ROUTES, firstRoute = firstRoute)
        val hostNav: AppNavigator = rememberAppNavigator(tabStacks)
        LaunchedEffect(shortcutRequestId) {
            shortcutRouteToPush(shortcut, appPrefs.firstLaunchSeen, tabStacks.currentRoute)?.let(hostNav::pushToTop)
        }
        var pendingCategory by remember { mutableStateOf<SelectableCategory?>(null) }
        var pendingImportJson by remember { mutableStateOf<String?>(null) }
        var savedMonth by remember { mutableStateOf<YearMonth?>(null) }
        val snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
        val rootScope: CoroutineScope = rememberCoroutineScope()
        val showRootMessage: (String, EmmSnackbarTone) -> Unit = { message, tone ->
            rootScope.launch { snackbarHostState.showEmmSnackbar(message, tone) }
        }
        val platform: PlatformHostActions = rememberPlatformHostActions(
            snackbarHostState = snackbarHostState,
            scope = rootScope,
            onImport = { json -> pendingImportJson = json },
        )

        val bindings: NavHostBindings = NavHostBindings(
            tabStacks = tabStacks,
            snackbarHostState = snackbarHostState,
            showMessage = showRootMessage,
            platform = platform,
        )
        val channels: HostResultChannels = HostResultChannels(
            pendingCategory = { pendingCategory },
            onCategoryCaptured = { created -> pendingCategory = created },
            onPendingCategoryConsumed = { pendingCategory = null },
            savedMonth = { savedMonth },
            onMovementSaved = { month -> savedMonth = month },
            onSavedMonthConsumed = { savedMonth = null },
            pendingImportJson = { pendingImportJson },
            onImportHandled = { pendingImportJson = null },
        )

        val density: Density = LocalDensity.current
        val imeInsets: WindowInsets = WindowInsets.ime
        val imeVisible: Boolean by remember(density, imeInsets) {
            derivedStateOf { imeInsets.getBottom(density) > 0 }
        }
        val currentTab: BottomBarRoute? = tabStacks.currentRoute as? BottomBarRoute

        Scaffold(
            modifier = modifier.background(colors.bg),
            snackbarHost = { EmmSnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (currentTab != null && !imeVisible) {
                    AppBottomBar(
                        current = currentTab,
                        profileNeedsAttention = disclosurePending,
                        onSelectTab = hostNav::selectTab,
                        onAdd = { hostNav.push(AddTransactionRoute()) },
                    )
                }
            },
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { padding ->
            val resolveEntry: (NavKey) -> NavEntry<NavKey> = entryProvider {
                appEntryGraph(
                    bindings = bindings,
                    channels = channels,
                    appVersion = appVersion,
                    commitHash = commitHash,
                    onFirstLaunchSeen = { appPrefs.firstLaunchSeen = true },
                )
            }
            val transitions: ScreenTransitions = remember {
                ScreenTransitions(tabKeys = TAB_ROUTES.map { tab -> resolveEntry(tab).contentKey }.toSet())
            }

            NavDisplay(
                entries = rememberTabEntries(tabStacks, resolveEntry),
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.bg)
                    .padding(padding)
                    .consumeWindowInsets(padding),
                transitionSpec = transitions.forward,
                popTransitionSpec = transitions.backward,
                predictivePopTransitionSpec = transitions.predictiveBack,
                onBack = hostNav::pop,
            )
        }
    }
}

package com.emm.justchill.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.emm.justchill.core.ioDispatcher
import com.emm.justchill.core.preferences.AppPreferences
import com.emm.justchill.core.ui.atoms.EmmSnackbarHost
import com.emm.justchill.core.ui.atoms.EmmSnackbarTone
import com.emm.justchill.core.ui.navigation.AppNavigator
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.BottomBarSpace
import com.emm.justchill.core.ui.navigation.EffectsWhenResumed
import com.emm.justchill.core.ui.navigation.ForgetTheLastTapOnLeavingTheApp
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.PlatformHostActions
import com.emm.justchill.core.ui.navigation.ScreenResults
import com.emm.justchill.core.ui.navigation.TabBackStacks
import com.emm.justchill.core.ui.navigation.ignoreDoubleTapAcrossPages
import com.emm.justchill.core.ui.navigation.rememberAppNavigator
import com.emm.justchill.core.ui.navigation.rememberScreenResults
import com.emm.justchill.core.ui.navigation.rememberTabBackStacks
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.onboarding.WelcomeRoute
import org.koin.compose.koinInject
import org.koin.core.qualifier.named

private const val UNDO_FAILED_WITHOUT_NOTICE: String = "No se pudo deshacer"

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    isDark: Boolean = true,
    shortcut: ShortcutIntent = ShortcutIntent(),
    shortcutRequestId: Int = 0,
) {
    EmmTheme(isDark = isDark) {
        val colors: EmmColors = LocalEmmColors.current
        val appPrefs: AppPreferences = koinInject()
        val appVersion: String = koinInject(named("appVersion"))

        val firstRoute: NavKey = remember {
            if (appPrefs.firstLaunchSeen) HOME_ROUTE else WelcomeRoute
        }
        val tabStacks: TabBackStacks =
            rememberTabBackStacks(home = HOME_ROUTE, tabs = TAB_ROUTES, firstRoute = firstRoute)
        val hostNav: AppNavigator = rememberAppNavigator(tabStacks)
        val results: ScreenResults = rememberScreenResults()
        ForgetTheLastTapOnLeavingTheApp()
        LaunchedEffect(shortcutRequestId) {
            if (appPrefs.firstLaunchSeen) openShortcut(shortcut, hostNav, tabStacks, results.padType)
        }
        val snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
        val undoNotice: UndoNoticeLife = koinInject()
        val messages: HostMessages = rememberHostMessages(snackbarHostState, tabStacks, undoNotice)
        EffectsWhenResumed(undoNotice.effect) { effect ->
            when (effect) {
                is UndoNoticeEffect.OpenPage -> hostNav.pushToTop(effect.route)
                UndoNoticeEffect.SayUndoFailed -> messages.show(UNDO_FAILED_WITHOUT_NOTICE, EmmSnackbarTone.Error)
            }
        }
        val platform: PlatformHostActions = rememberPlatformHostActions(
            showMessage = messages::show,
            pickedFile = results.pickedFile,
            io = ioDispatcher,
        )

        val bindings: NavHostBindings = NavHostBindings(
            tabStacks = tabStacks,
            snackbarHostState = snackbarHostState,
            platform = platform,
            results = results,
            onMessage = messages::show,
            onUndoable = messages::showUndoable,
        )
        val density: Density = LocalDensity.current
        val imeInsets: WindowInsets = WindowInsets.ime
        val imeVisible: Boolean by remember(density, imeInsets) {
            derivedStateOf { imeInsets.getBottom(density) > 0 }
        }
        val barTab: BottomBarRoute? = (tabStacks.currentRoute as? BottomBarRoute).takeUnless { imeVisible }
        val messagesLift: Dp = if (barTab == null) LocalEmmSpacing.current.s0 else BottomBarSpace

        Scaffold(
            modifier = modifier.background(colors.bg).ignoreDoubleTapAcrossPages { tabStacks.currentRoute },
            snackbarHost = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2),
                    modifier = Modifier.padding(bottom = messagesLift),
                ) {
                    EmmSnackbarHost(hostState = snackbarHostState)
                    UndoNoticeHost(undoNotice)
                }
            },
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { padding ->
            val resolveEntry: (NavKey) -> NavEntry<NavKey> = entryProvider {
                appEntryGraph(
                    bindings = bindings,
                    appVersion = appVersion,
                    isFirstLaunchSeen = appPrefs.isFirstLaunchSeen,
                    onFirstLaunchSeen = { appPrefs.firstLaunchSeen = true },
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.bg)
                    .padding(padding)
                    .consumeWindowInsets(padding),
            ) {
                NavDisplay(
                    entries = rememberTabEntries(tabStacks, resolveEntry),
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = ScreenTransitions.forward,
                    popTransitionSpec = ScreenTransitions.backward,
                    predictivePopTransitionSpec = ScreenTransitions.predictiveBack,
                    onBack = hostNav::pop,
                )
                if (barTab != null) {
                    AppBottomBar(
                        current = barTab,
                        onSelectTab = hostNav::selectTab,
                        onAdd = { openPad(hostNav, tabStacks) },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
    }
}

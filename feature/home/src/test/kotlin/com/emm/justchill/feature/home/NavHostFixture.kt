package com.emm.justchill.feature.home

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.presentation.file.FileSaveResult
import com.emm.justchill.core.ui.navigation.BottomBarRoute
import com.emm.justchill.core.ui.navigation.NavHostBindings
import com.emm.justchill.core.ui.navigation.PlatformHostActions
import com.emm.justchill.core.ui.navigation.ResultSlot
import com.emm.justchill.core.ui.navigation.ScreenResults
import com.emm.justchill.core.ui.navigation.TabBackStacks
import kotlinx.serialization.Serializable

@Serializable
internal data object TabRoute : BottomBarRoute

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

internal fun bindingsOver(backStack: NavBackStack<NavKey>): NavHostBindings = NavHostBindings(
    tabStacks = TabBackStacks(
        home = TabRoute,
        stacks = mapOf(TabRoute to backStack),
        selectedTab = mutableStateOf(TabRoute),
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

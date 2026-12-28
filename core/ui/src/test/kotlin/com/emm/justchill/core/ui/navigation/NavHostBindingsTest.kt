package com.emm.justchill.core.ui.navigation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import com.emm.justchill.core.presentation.file.FileSaveResult
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

private data object HomeTab : BottomBarRoute

private data class PadRoute(val amount: String) : CaptureRoute

private data class SentUndoable(val text: String, val pageAfterUndo: AppRoute?, val undo: suspend () -> Unit)

class NavHostBindingsTest {

    private val sent: MutableList<SentUndoable> = mutableListOf()
    private var undone: Int = 0

    private val bindings = NavHostBindings(
        tabStacks = TabBackStacks(
            home = HomeTab,
            stacks = mapOf(HomeTab to NavBackStack(HomeTab)),
            selectedTab = mutableStateOf(HomeTab),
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
        onUndoable = { text, pageAfterUndo, undo -> sent += SentUndoable(text, pageAfterUndo, undo) },
    )

    @Test
    fun `an undoable message reaches the host whole`() = runTest {
        bindings.showUndoable("Guardaste S/ 18.00 en Comida", pageAfterUndo = PadRoute("18")) { undone++ }

        val message: SentUndoable = sent.single()
        assertEquals("Guardaste S/ 18.00 en Comida", message.text)
        assertEquals(PadRoute("18"), message.pageAfterUndo)
        message.undo()
        assertEquals(1, undone)
    }
}

private object SilentPlatformHostActions : PlatformHostActions {
    override val showGoogleSignIn: Boolean = false
    override val supportsPrivacyPolicy: Boolean = false
    override val supportsBackup: Boolean = false
    override val onShareText: (title: String, text: String) -> Unit = { _, _ -> }
    override val onOpenEmailApp: () -> Unit = { }
    override val requestExport: (fileName: String, json: String, onResult: (FileSaveResult) -> Unit) -> Unit =
        { _, _, _ -> }
    override val requestImport: (() -> Unit) -> Unit = {}
    override val shareCsv: (fileName: String, content: String, onFailed: () -> Unit) -> Unit = { _, _, _ -> }
}

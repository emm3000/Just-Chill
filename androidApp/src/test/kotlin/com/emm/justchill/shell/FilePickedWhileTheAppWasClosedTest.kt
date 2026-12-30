package com.emm.justchill.shell

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.emm.justchill.core.domain.shared.backup.BackupAvailability
import com.emm.justchill.core.testing.FakeBackupAvailability
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class FilePickedWhileTheAppWasClosedTest {

    private val documentPicker = DocumentPicker()

    @get:Rule(order = 0)
    val host = AppHostRule(
        overrides = module { factory<BackupAvailability> { FakeBackupAvailability(isAvailable = false) } },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var process: ViewModelStoreOwner by mutableStateOf(newProcess())
    private val restoration = StateRestorationTester(composeRule)

    @Test
    fun `a file picked after Android closed the app is asked about`() {
        host.saveASpend()
        val document = HeldDocument(id = "msf:1", json = copyFile("snapshot-v6.json"))
        openTheImportPicker()

        dieAndComeBack()
        composeRule.runOnUiThread { documentPicker.pick(document) }
        composeRule.finishReading(document)

        composeRule.waitUntilDrawn(hasText("¿Reemplazar todo lo de este teléfono?"))
        composeRule.onNodeWithText("Reemplazar todo").assertIsDisplayed()
    }

    private fun openTheImportPicker() {
        restoration.setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides process) {
                KoinIsolatedContext(host.app) { documentPicker.Provide { AppNavHost() } }
            }
        }
        composeRule.openAjustes()
        composeRule.openTheCopyPageFromAjustes()
        composeRule.openTheImportPicker()
    }

    private fun dieAndComeBack() {
        val dead: ViewModelStoreOwner = process
        process = newProcess()
        restoration.emulateSavedInstanceStateRestore()
        composeRule.runOnIdle { dead.viewModelStore.clear() }
    }

    private fun newProcess(): ViewModelStoreOwner = object : ViewModelStoreOwner {
        override val viewModelStore: ViewModelStore = ViewModelStore()
    }
}

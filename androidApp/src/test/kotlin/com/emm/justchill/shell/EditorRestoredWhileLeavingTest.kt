package com.emm.justchill.shell

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.emm.justchill.core.domain.shared.Money
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class EditorRestoredWhileLeavingTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val phone: PausableHost = PausableHost()
    private val restoration: StateRestorationTester = StateRestorationTester(composeRule)
    private val editor: SemanticsMatcher = hasContentDescription("Borrar gasto")
    private var process: ViewModelStoreOwner by mutableStateOf(newProcess())

    @Before
    fun leaveTheEditorWithTheAppPaused() {
        host.saveASpend()
        composeRule.runOnUiThread(phone::resume)
        restoration.setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides process) { phone.Content(host.app) }
        }
        composeRule.openFromInicio("Menú")
        composeRule.addAFiveTo("S/\u00A018.00")
        composeRule.askToLeave()
        composeRule.runOnUiThread(phone::pause)
        composeRule.onNode(leaveUnsavedButton).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(editor).assertIsDisplayed()
    }

    @Test
    fun `the editor that a new process brings back saves`() {
        val dead: ViewModelStoreOwner = process
        process = newProcess()
        restoration.emulateSavedInstanceStateRestore()
        composeRule.runOnIdle { dead.viewModelStore.clear() }
        composeRule.runOnUiThread(phone::resume)
        composeRule.waitUntilDrawn(editor)

        composeRule.addAFiveTo("S/\u00A018.00")
        composeRule.onNode(saveChangesButton).performClick()
        composeRule.waitUntilDrawn(hasText("Cambios guardados"))

        assertEquals(Money(18_500L), host.amountOf("menu"))
    }

    private fun newProcess(): ViewModelStoreOwner = object : ViewModelStoreOwner {
        override val viewModelStore: ViewModelStore = ViewModelStore()
    }
}

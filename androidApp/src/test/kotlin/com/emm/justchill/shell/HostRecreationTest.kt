package com.emm.justchill.shell

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.rules.ActivityScenarioRule
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val CONFIRM_IMPORT: String = "¿Reemplazar tu data?"
private const val IMPORT_FAILED: String = "No pude importar el archivo — capaz está dañado."

@RunWith(RobolectricTestRunner::class)
class HostRecreationTest {

    private val importPicker = ImportPicker()

    @get:Rule(order = 0)
    val host = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the dialog of the file picked to import stays open when the activity is recreated`() {
        openTheImportPicker()
        importPicker.pickReadable("{}")
        composeRule.waitUntil { composeRule.onAllNodesWithText(CONFIRM_IMPORT).fetchSemanticsNodes().isNotEmpty() }

        recreate()

        composeRule.onNodeWithText(CONFIRM_IMPORT).assertIsDisplayed()
    }

    @Test
    fun `a message held under the pad is still read when the activity is recreated meanwhile`() {
        openTheImportPicker()
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        importPicker.pickUnreadable()
        composeRule.waitUntil { importPicker.hasFailedToRead }
        composeRule.waitForIdle()

        recreate()
        composeRule.onNodeWithText(IMPORT_FAILED).assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.onNodeWithText(IMPORT_FAILED).assertIsDisplayed()
    }

    private fun openTheImportPicker() {
        showTheApp()
        composeRule.tab("Más").performClick()
        composeRule.onNodeWithText("Importar respaldo").performClick()
        composeRule.onNodeWithText("Reemplazar").performClick()
        composeRule.waitForIdle()
    }

    private fun recreate() {
        composeRule.activityRule.scenario.recreate()
        showTheApp()
        composeRule.waitForIdle()
    }

    private fun showTheApp() {
        composeRule.activityRule.scenario.onActivity { activity ->
            activity.setContent { KoinIsolatedContext(host.app) { importPicker.Provide { AppNavHost() } } }
        }
    }
}

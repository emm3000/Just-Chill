package com.emm.justchill.shell

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.emm.justchill.core.domain.shared.Money
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class EditorLeftBeforeARecreationTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    private val editor: SemanticsMatcher = hasContentDescription("Borrar gasto")

    @Before
    fun recreateTheActivityWhileTheEditorLeaves() {
        host.saveASpend()
        showTheApp()
        composeRule.openFromInicio("Menú")
        composeRule.addAFiveTo("S/\u00A018.00")
        composeRule.askToLeave()
        val leave: () -> Boolean = checkNotNull(
            composeRule.onNode(leaveUnsavedButton).fetchSemanticsNode().config[SemanticsActions.OnClick].action,
        )
        val activity: ActivityScenario<ComponentActivity> = composeRule.activityRule.scenario
        activity.moveToState(Lifecycle.State.STARTED)
        composeRule.runOnUiThread { check(leave()) }
        activity.recreate()
        showTheApp()
        activity.moveToState(Lifecycle.State.RESUMED)
    }

    @Test
    fun `the editor is left once the app is back`() {
        composeRule.waitUntilGone(editor, from = hasText("Gastaste", substring = true))
    }

    @Test
    fun `the editor opened again saves`() {
        composeRule.openFromInicio("Menú")
        composeRule.addAFiveTo("S/\u00A018.00")
        composeRule.onNode(saveChangesButton).performClick()
        composeRule.waitUntilDrawn(hasText("Cambios guardados"))

        assertEquals(Money(18_500L), host.amountOf("menu"))
    }

    private fun showTheApp() {
        composeRule.activityRule.scenario.onActivity { activity: ComponentActivity ->
            activity.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        }
    }
}

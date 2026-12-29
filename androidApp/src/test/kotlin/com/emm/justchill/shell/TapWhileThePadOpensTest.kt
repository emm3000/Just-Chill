package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.Dispatchers
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val WHILE_THE_PAD_COMES_IN_MILLIS: Long = 48L

@RunWith(RobolectricTestRunner::class)
class TapWhileThePadOpensTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(overrides = ledgerOver(Dispatchers.Unconfined))

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val day: SemanticsMatcher = hasContentDescription("Cuándo", substring = true) and hasClickAction()

    @Test
    fun `the day tapped while a pad with an account opens shows the days`() {
        host.saveASpend()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.waitUntilOnInicio(movementRow("Menú"))
        composeRule.waitForIdle()

        composeRule.mainClock.autoAdvance = false
        composeRule.onNode(hasContentDescription("Anotar movimiento")).performClick()
        composeRule.letTheHostWorkFor(WHILE_THE_PAD_COMES_IN_MILLIS)
        composeRule.onNode(day).performClick()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        composeRule.onAllNodes(isRoot()).assertCountEquals(2)
    }
}

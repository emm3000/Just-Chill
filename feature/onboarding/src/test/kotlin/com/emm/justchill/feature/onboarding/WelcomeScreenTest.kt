package com.emm.justchill.feature.onboarding

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class WelcomeScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val pressed: MutableList<String> = mutableListOf()

    @Test
    fun `the main button asks for the first spend`() {
        render()

        composeRule.onNodeWithText("Anotar mi primer gasto").assertIsEnabled().performClick()

        assertEquals(listOf("spend"), pressed)
    }

    @Test
    fun `whoever has a copy can bring it`() {
        render()

        composeRule.onNodeWithText("Ya tengo una copia").assertIsEnabled().performClick()

        assertEquals(listOf("copy"), pressed)
    }

    private fun render() {
        composeRule.setContent {
            EmmTheme {
                WelcomeScreen(
                    onFirstSpendClick = { pressed += "spend" },
                    onBringCopyClick = { pressed += "copy" },
                )
            }
        }
    }
}

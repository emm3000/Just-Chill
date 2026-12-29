package com.emm.justchill.feature.transaction.capture

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class PadExitTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val exits: MutableList<String> = mutableListOf()

    @Test
    fun `the close key leaves the pad once`() {
        openPad()

        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        assertEquals(listOf("close"), exits)
    }

    @Test
    fun `a tap on a chip leaves through the save exit`() {
        openPad()
        composeRule.onNodeWithContentDescription("5").performClick()

        composeRule.onNodeWithContentDescription("Guardar S/\u00A05.00 en Comida").performClick()
        composeRule.waitUntil { exits.isNotEmpty() }
        composeRule.waitForIdle()

        assertEquals(listOf("saved Comida"), exits)
    }

    private fun openPad() {
        val pad: AddTransactionViewModel = PadLedger().openPad()
        composeRule.setContent {
            EmmTheme {
                AddTransactionScreen(
                    vm = pad,
                    onClose = { exits += "close" },
                    onSave = { saved -> exits += "saved ${saved.movement.categoryName}" },
                )
            }
        }
        composeRule.waitForIdle()
    }
}

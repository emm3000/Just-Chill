package com.emm.justchill.core.ui.sheets

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
class DatePickerSheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `the picked day and its month survive a recreation, as when the phone changes theme`() {
        val today = LocalDate(2026, Month.DECEMBER, 27)
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            EmmTheme {
                DatePickerSheet(
                    currentDate = today,
                    today = today,
                    shortcuts = emptyList(),
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.onNodeWithContentDescription("Mes anterior").performClick()
        composeRule.onNodeWithText("15").performClick()

        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText("Noviembre 2026").assertIsDisplayed()
        composeRule.onNodeWithText("Confirmar · 15", substring = true).assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-xxhdpi", fontScale = 2f)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `every day is whole inside its circle at the largest font`() {
        val today = LocalDate(2026, Month.DECEMBER, 27)
        composeRule.setContent {
            EmmTheme {
                DatePickerSheet(
                    currentDate = today,
                    today = today,
                    shortcuts = emptyList(),
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }

        (1..31).forEach { day: Int ->
            val number: SemanticsNodeInteraction = composeRule.onNodeWithText("$day", useUnmergedTree = true)

            assertFalse(number.isTextCut(), "$day is cut")
        }
    }
}

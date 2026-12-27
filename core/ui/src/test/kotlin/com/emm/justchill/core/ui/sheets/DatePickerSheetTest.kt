package com.emm.justchill.core.ui.sheets

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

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
}

package com.emm.justchill.shell

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import kotlinx.datetime.Month
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class CategoryReportJourneyTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Before
    fun openTheCategoryInJuly() {
        host.saveASpend(Month.JULY)
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.tab("Reporte").performClick()
        composeRule.tapOnceDrawn(hasText("Agosto") and hasClickAction())
        composeRule.tapOnceDrawn(hasText("Jul"))
        composeRule.tapOnceDrawn(hasText("Sin categoría") and hasClickAction())
        composeRule.waitUntilDrawn(hasText("En julio"))
    }

    @Test
    fun `back from a category returns to the month it was opened from`() {
        composeRule.onNode(hasContentDescription("Volver")).performClick()

        composeRule.waitUntilDrawn(hasText("Gastaste en julio"))
        composeRule.tab("Reporte").assertIsDisplayed()
    }

    @Test
    fun `back from a movement returns to the category it was opened from`() {
        composeRule.tapOnceDrawn(hasText("Menú") and hasClickAction())
        composeRule.waitUntilDrawn(hasContentDescription("Borrar gasto"))

        composeRule.onNode(hasContentDescription("Volver")).performClick()

        composeRule.waitUntilDrawn(hasText("En julio"))
    }
}

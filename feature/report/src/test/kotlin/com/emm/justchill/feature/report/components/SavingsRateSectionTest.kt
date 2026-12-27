package com.emm.justchill.feature.report.components

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.report.TrendsUiData
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class SavingsRateSectionTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a period with nothing in shows words where the rate goes`() {
        composeRule.setContent {
            EmmTheme { SavingsRateSection(trends = TrendsUiData(isLoaded = true, savingsRatePercent = null)) }
        }

        composeRule.onNodeWithText("Sin ingresos").assertIsDisplayed()
        composeRule.onAllNodes(hasText("%", substring = true)).assertCountEquals(0)
    }
}

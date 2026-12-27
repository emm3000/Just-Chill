package com.emm.justchill.feature.report.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
class ComparisonValueTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `gives TalkBack the description the state carries`() {
        renderValue(description = "Bajó ${CURRENCY_PREFIX}660, 66%", directionUp = false)

        composeRule.onNodeWithContentDescription("Bajó ${CURRENCY_PREFIX}660, 66%").assertExists()
    }

    @Test
    fun `renders the text the state carries`() {
        renderValue(text = "${CURRENCY_PREFIX}712 · más de 999%", directionUp = true)

        composeRule.onNodeWithText("${CURRENCY_PREFIX}712 · más de 999%", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `renders an unchanged month with no direction`() {
        renderValue(text = "${CURRENCY_PREFIX}0 · 0%", description = "Sin cambio, 0%", directionUp = null)

        composeRule.onNodeWithContentDescription("Sin cambio, 0%").assertExists()
        assertNull(comparisonIcon(directionUp = null))
    }

    @Test
    fun `draws the arrow of the direction`() {
        assertEquals(Icons.Outlined.ArrowUpward, comparisonIcon(directionUp = true))
        assertEquals(Icons.Outlined.ArrowDownward, comparisonIcon(directionUp = false))
    }

    private fun renderValue(
        text: String = "${CURRENCY_PREFIX}660 · 66%",
        description: String = "Bajó ${CURRENCY_PREFIX}660, 66%",
        directionUp: Boolean?,
    ) {
        composeRule.setContent {
            EmmTheme {
                ComparisonValue(
                    text = text,
                    description = description,
                    directionUp = directionUp,
                    isPositive = directionUp?.let { true },
                )
            }
        }
    }
}

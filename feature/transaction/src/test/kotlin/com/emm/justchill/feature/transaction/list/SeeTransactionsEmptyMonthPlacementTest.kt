package com.emm.justchill.feature.transaction.list

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpRect
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class SeeTransactionsEmptyMonthPlacementTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `an empty month sits centred across the screen`() {
        composeRule.setContent {
            EmmTheme {
                SeeTransactionsContent(
                    state = monthOf(movements = 1).copy(days = emptyList()),
                    onIntent = {},
                    navigateToEdit = {},
                )
            }
        }

        val root: DpRect = composeRule.onRoot().getUnclippedBoundsInRoot()
        val headline: DpRect = composeRule.onNodeWithText("Sin movimientos este mes").getUnclippedBoundsInRoot()

        assertEquals((root.left + root.right).value, (headline.left + headline.right).value, absoluteTolerance = 1f)
    }
}

package com.emm.justchill.feature.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.presentation.format.formatIncome
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccountRowTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val sevenDigits: String = formatIncome("1,234,567.00")

    @Test
    fun `the row speaks one summary that scopes the net to this month`() {
        render(accountName = "BCP")

        composeRule
            .onNodeWithContentDescription("BCP, Banco · 3 movimientos, Neto este mes $sevenDigits")
            .assertExists()
    }

    @Test
    fun `the row leaves no loose text for TalkBack`() {
        render(accountName = "BCP")

        composeRule.onAllNodesWithText("BCP").assertCountEquals(0)
        composeRule.onAllNodesWithText("este mes").assertCountEquals(0)
    }

    @Test
    fun `the row menu names its account`() {
        render(accountName = "Yape")

        composeRule.onNodeWithContentDescription("Opciones de Yape").assertExists()
    }

    @Test
    fun `the row menu still edits`() {
        var edits: Int = 0
        render(accountName = "BCP", onEdit = { edits++ })

        composeRule.onNodeWithContentDescription("Opciones de BCP").performClick()
        composeRule.onNodeWithText("Editar").performClick()

        composeRule.runOnIdle { assertEquals(1, edits) }
    }

    @Test
    fun `the caption names a month kept after a failed read`() {
        assertEquals("en sept", accountNetCaption(YearMonth(2026, Month.SEPTEMBER)))
        assertEquals("este mes", accountNetCaption(null))
    }

    private fun render(accountName: String, onEdit: () -> Unit = {}) {
        composeRule.setContent {
            CompositionLocalProvider(LocalDensity provides Density(density = 1f)) {
                EmmTheme {
                    Box(modifier = Modifier.width(360.dp)) {
                        AccountRow(
                            row = AccountMonthUi(
                                account = Account(
                                    accountId = AccountId("acc-1"),
                                    name = accountName,
                                    type = AccountType.Bank,
                                ),
                                movementCount = 3,
                                net = sevenDigits,
                                netIsPositive = true,
                            ),
                            keptMonth = null,
                            onEdit = onEdit,
                            onDelete = {},
                        )
                    }
                }
            }
        }
    }
}

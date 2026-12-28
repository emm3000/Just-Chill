package com.emm.justchill.feature.transaction.capture

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import com.emm.justchill.core.domain.transaction.TransactionType
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w1000dp-h1000dp")
class CapturePageRowsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a 680dp window shows the note with every row whole`() {
        composeRule.showEditor(
            width = 360,
            height = 680,
            fontScale = 1f,
            state = { savedMovement(TransactionType.Income).copy(description = "") },
        )

        listOf("Agregar nota", "Categoría", "Cuenta", "Fecha").forEach { label: String ->
            assertWhole(label)
        }
    }

    @Test
    fun `each row opens its own sheet with one tap`() {
        val intents: MutableList<EditTransactionIntent> = mutableListOf()
        composeRule.showEditor(width = 360, height = 728, fontScale = 1f, onIntent = { intents += it })
        intents.clear()

        listOf("Categoría", "Cuenta", "Fecha").forEach { label: String ->
            composeRule.onNodeWithText(label).performClick()
        }

        val opened: List<EditTransactionIntent> = listOf(
            EditTransactionIntent.OnSheetRequested(TransactionSheet.Category),
            EditTransactionIntent.OnSheetRequested(TransactionSheet.Account),
            EditTransactionIntent.OnSheetRequested(TransactionSheet.Date),
        )
        assertEquals(opened, intents)
    }

    private fun assertWhole(label: String) {
        val row: SemanticsNodeInteraction = composeRule.onNode(hasText(label) and hasClickAction())
        val visible: DpRect = row.getBoundsInRoot()
        val whole: DpRect = row.getUnclippedBoundsInRoot()

        assertEquals(whole, visible, "$label is cut")
    }
}

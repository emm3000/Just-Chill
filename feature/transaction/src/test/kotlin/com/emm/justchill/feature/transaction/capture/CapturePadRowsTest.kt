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
import com.emm.justchill.core.presentation.transaction.Catalog
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w1000dp-h1000dp")
class CapturePadRowsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a 680dp window shows the note with every row whole`() {
        composeRule.showPad(width = 360, height = 680, fontScale = 1f)

        listOf("Agregar nota", "Categoría", "Cuenta", "Fecha").forEach { label: String ->
            assertWhole(label)
        }
    }

    @Test
    fun `each row opens its own sheet with one tap`() {
        val intents: MutableList<AddTransactionIntent> = mutableListOf()
        composeRule.showPad(width = 360, height = 728, fontScale = 1f, onIntent = { intents += it })
        intents.clear()

        listOf("Categoría", "Cuenta", "Fecha").forEach { label: String ->
            composeRule.onNodeWithText(label).performClick()
        }

        val opened: List<AddTransactionIntent> = listOf(
            AddTransactionIntent.OnSheetRequested(TransactionSheet.Category),
            AddTransactionIntent.OnSheetRequested(TransactionSheet.Account),
            AddTransactionIntent.OnSheetRequested(TransactionSheet.Date),
        )
        assertEquals(opened, intents)
    }

    @Test
    fun `without accounts a short window opens on the row that creates one`() {
        val populated: AddTransactionUiState = populatedCaptureState()
        val state: AddTransactionUiState =
            populated.copy(catalog = Catalog.Loaded(accounts = emptyList(), categories = emptyMap()))

        composeRule.showPad(width = 360, height = 568, fontScale = 1f, state = { state })

        assertWhole("Crear cuenta")
    }

    private fun assertWhole(label: String) {
        val row: SemanticsNodeInteraction = composeRule.onNode(hasText(label) and hasClickAction())
        val visible: DpRect = row.getBoundsInRoot()
        val whole: DpRect = row.getUnclippedBoundsInRoot()

        assertEquals(whole, visible, "$label is cut")
    }
}

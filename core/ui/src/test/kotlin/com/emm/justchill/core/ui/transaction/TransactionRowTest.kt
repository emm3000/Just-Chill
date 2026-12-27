package com.emm.justchill.core.ui.transaction

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.transaction.TransactionUi
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.LocalDateTime
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TransactionRowTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val phoneWidth: Dp = 360.dp
    private val contentColumn: Dp = 24.dp
    private val tagInset: Dp = 8.dp
    private val roundingTolerance: Float = 1f

    private val written = TransactionUi(
        transactionId = "movement-1",
        type = TransactionType.Spend,
        amount = "−S/ 48.20",
        description = "Pollo",
        occurredAt = LocalDateTime(2026, 5, 12, 9, 0),
        categoryName = "Comida",
        categoryColorId = "red",
    )

    private val crowded: TransactionUi = written.copy(
        amount = "−S/ 1,234,567.00",
        description = "Cuota inicial del departamento de mis padres en Arequipa",
        categoryName = "Cuidado personal, salud y seguros de la familia",
    )

    @Test
    fun `a written row reads note, tag, amount from left to right`() {
        render(written)

        val note: DpRect = boundsOf("Pollo")
        val tag: DpRect = boundsOf("Comida")
        val amount: DpRect = boundsOf("−S/ 48.20")

        assertEquals(contentColumn.value, note.left.value, roundingTolerance)
        assertTrue(note.right <= tag.left)
        assertTrue(tag.right <= amount.left)
    }

    @Test
    fun `without a note the tag takes the place of the note`() {
        render(written.copy(description = ""))

        composeRule.onAllNodesWithText("Comida", useUnmergedTree = true).assertCountEquals(1)
        assertEquals((contentColumn + tagInset).value, boundsOf("Comida").left.value, roundingTolerance)
    }

    @Test
    fun `a crowded row keeps its amount whole at the largest font`() {
        render(crowded, fontScale = 2f)
        val amount: DpRect = boundsOf(crowded.amount)
        val note: DpRect = boundsOf(crowded.description)

        assertEquals((phoneWidth - contentColumn).value, amount.right.value, roundingTolerance)
        assertTrue(note.right <= amount.left)
        assertFalse(composeRule.onNodeWithText(crowded.amount, useUnmergedTree = true).isTextCut())
    }

    @Test
    fun `the row is one item that speaks its summary and opens the movement`() {
        render(written)

        composeRule.onNodeWithContentDescription("Pollo, Comida, Gasto −S/ 48.20").assertHasClickAction()
    }

    @Test
    fun `a note that stands alone takes the tag's room`() {
        render(
            crowded.copy(amount = "−S/ 48.20", description = "Compra en el mercado de flores"),
            isTagBesideNote = false,
        )

        composeRule.onAllNodesWithText(crowded.categoryName, useUnmergedTree = true).assertCountEquals(0)
        assertFalse(
            composeRule.onNodeWithText("Compra en el mercado de flores", useUnmergedTree = true).isTextCut(),
        )
    }

    @Test
    fun `without a note the tag takes its place even where a note stands alone`() {
        render(written.copy(description = ""), isTagBesideNote = false)

        composeRule.onAllNodesWithText("Comida", useUnmergedTree = true).assertCountEquals(1)
        assertEquals((contentColumn + tagInset).value, boundsOf("Comida").left.value, roundingTolerance)
    }

    @Test
    fun `a note that stands alone still speaks its category`() {
        render(written, isTagBesideNote = false)

        composeRule.onNodeWithContentDescription("Pollo, Comida, Gasto −S/ 48.20").assertHasClickAction()
    }

    @Test
    fun `the note gives way first, down to half of the room`() {
        assertEquals(40, tagWidthBesideNote(available = 200, noteWidth = 500, tagWidth = 40, shortestTag = 30))
        assertEquals(100, tagWidthBesideNote(available = 200, noteWidth = 500, tagWidth = 300, shortestTag = 30))
    }

    @Test
    fun `a short note leaves the rest of the room to the tag`() {
        assertEquals(180, tagWidthBesideNote(available = 200, noteWidth = 20, tagWidth = 300, shortestTag = 30))
    }

    @Test
    fun `a tag too narrow to read leaves the row`() {
        assertEquals(0, tagWidthBesideNote(available = 50, noteWidth = 500, tagWidth = 300, shortestTag = 30))
    }

    private fun render(tx: TransactionUi, fontScale: Float = 1f, isTagBesideNote: Boolean = true) {
        composeRule.setContent {
            EmmTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    TransactionRow(
                        tx = tx,
                        onClick = {},
                        modifier = Modifier.width(phoneWidth),
                        isTagBesideNote = isTagBesideNote,
                    )
                }
            }
        }
    }

    private fun boundsOf(text: String): DpRect =
        composeRule.onNodeWithText(text, useUnmergedTree = true).getUnclippedBoundsInRoot()
}

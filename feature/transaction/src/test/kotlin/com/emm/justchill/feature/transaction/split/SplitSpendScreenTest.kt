package com.emm.justchill.feature.transaction.split

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.ForcedSize
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.then
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.split.SplitPerson
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w1000dp-h1000dp")
class SplitSpendScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val intents: MutableList<SplitSpendIntent> = mutableListOf()
    private val confirm: SemanticsMatcher = hasText("Repartir el gasto") and hasClickAction()
    private val lunch: SplitSpendUiState = SplitSpendUiState(
        today = LocalDate(2026, Month.DECEMBER, 27),
        spend = Transaction(
            transactionId = TransactionId("lunch"),
            type = TransactionType.Spend,
            amount = Money(8_000L),
            description = "Almuerzo",
            occurredAt = LocalDateTime(2026, Month.DECEMBER, 26, 13, 45),
            accountId = AccountId("yape"),
            categoryId = null,
        ),
    )
    private val amongThree: SplitSpendUiState = lunch.copy(
        people = listOf(SplitPerson("Ana", customShare = Money(1_000L)), SplitPerson("Beto")),
    )

    @Test
    fun `every number is on the page before the split`() {
        show(amongThree)

        listOf(
            hasText("Gasto") and hasText("${CURRENCY_PREFIX}80.00"),
            hasText("Tú") and hasText("${CURRENCY_PREFIX}35.00"),
            hasText("Ana") and hasText("${CURRENCY_PREFIX}10.00"),
            hasText("Beto") and hasText("${CURRENCY_PREFIX}35.00"),
        ).forEach { row: SemanticsMatcher -> composeRule.onNode(row).performScrollTo().assertIsDisplayed() }
    }

    @Test
    fun `the button says what the spend becomes`() {
        show(amongThree)

        composeRule.onNode(confirm and hasText("De ${CURRENCY_PREFIX}80.00 a ${CURRENCY_PREFIX}35.00"))
            .assertIsEnabled()
    }

    @Test
    fun `the page says the account will show the smaller amount`() {
        show(amongThree)

        composeRule.onNodeWithText(
            "Tu cuenta mostrará un gasto de ${CURRENCY_PREFIX}35.00, aunque de ella salieron ${CURRENCY_PREFIX}80.00.",
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `with nobody else the button waits`() {
        show(lunch)

        composeRule.onNode(confirm).assertIsDisplayed().assertIsNotEnabled()
    }

    @Test
    fun `a refused split says why above the waiting button`() {
        show(lunch.copy(people = listOf(SplitPerson("Ana", customShare = Money(9_000L)))))

        val reason: DpRect = composeRule.onNodeWithText("Las partes suman más que el gasto")
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()
        val button: DpRect = composeRule.onNode(confirm).assertIsNotEnabled().getUnclippedBoundsInRoot()
        assertTrue(reason.bottom <= button.top, "$reason covers $button")
    }

    @Test
    fun `a name still in the field asks to be added`() {
        show(lunch.copy(typedName = "Ana"))

        composeRule.onNodeWithText("Toca + para agregar a Ana").assertIsDisplayed()
    }

    @Test
    fun `a refused name is not asked for again`() {
        show(lunch.copy(typedName = "Ana", nameError = "Esa persona ya está en el reparto"))

        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Error, "Esa persona ya está en el reparto"),
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Toca + para agregar a Ana").assertDoesNotExist()
    }

    @Test
    fun `the field says its label once`() {
        show(lunch)

        composeRule.onNode(hasSetTextAction() and hasContentDescription("Nombre de la persona")).assertIsDisplayed()
        composeRule.onAllNodesWithContentDescription("Nombre de la persona").assertCountEquals(1)
    }

    @Test
    fun `the keyboard's action adds the person`() {
        show(lunch.copy(typedName = "Ana"))

        composeRule.onNode(hasSetTextAction()).performImeAction()

        assertEquals(listOf<SplitSpendIntent>(SplitSpendIntent.OnPersonAdd), intents)
    }

    @Test
    fun `a share and its removal are two targets of their own`() {
        show(amongThree)

        composeRule.onNode(hasText("Beto") and hasClickAction()).performScrollTo().performClick()
        composeRule.onNodeWithContentDescription("Quitar a Beto").performScrollTo().performClick()

        val expected: List<SplitSpendIntent> =
            listOf(SplitSpendIntent.OnShareClick("Beto"), SplitSpendIntent.OnPersonRemove("Beto"))
        assertEquals(expected, intents)
    }

    @Test
    fun `every target is 48dp whole at every font size`() {
        val state: SplitSpendUiState = amongThree.copy(typedName = "Caro")
        val scale: MutableFloatState = mutableFloatStateOf(1f)
        composeRule.setContent { Framed(state, scale.floatValue) }

        listOf(1f, 1.3f, 2f).forEach { fontScale: Float ->
            scale.floatValue = fontScale
            composeRule.waitForIdle()
            listOf(
                hasContentDescription("Volver"),
                hasContentDescription("Agregar al reparto"),
                hasText("Ana") and hasClickAction(),
                hasContentDescription("Quitar a Ana"),
                hasText("Partes iguales") and hasClickAction(),
                confirm,
            ).forEach { target: SemanticsMatcher -> assertRoomy(target, fontScale) }
        }
    }

    private fun assertRoomy(target: SemanticsMatcher, fontScale: Float) {
        val node: SemanticsNodeInteraction = composeRule.onNode(target)
        val bounds: DpRect = node.getUnclippedBoundsInRoot()

        assertTrue(bounds.width >= 48.dp && bounds.height >= 48.dp, "${target.description} at $fontScale: $bounds")
        assertTrue(bounds.left >= 0.dp && bounds.right <= 360.dp, "${target.description} at $fontScale: $bounds")
    }

    private fun show(state: SplitSpendUiState) {
        composeRule.setContent { Framed(state, fontScale = 1f) }
    }

    @Composable
    private fun Framed(state: SplitSpendUiState, fontScale: Float) {
        DeviceConfigurationOverride(
            DeviceConfigurationOverride.ForcedSize(DpSize(360.dp, 728.dp)) then
                DeviceConfigurationOverride.FontScale(fontScale),
        ) {
            EmmTheme { SplitSpendScreen(state = state, onIntent = { intents += it }, onBack = {}) }
        }
    }
}

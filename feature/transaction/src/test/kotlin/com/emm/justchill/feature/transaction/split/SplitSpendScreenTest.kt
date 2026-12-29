package com.emm.justchill.feature.transaction.split

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.split.SplitPerson
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

private const val SAVE: String = "Guardar el reparto"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xhdpi")
class SplitSpendScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val window: SplitWindow by lazy { SplitWindow(composeRule) }
    private val different: SplitSpendPage.Splitting = populatedSplitPage()
    private val equal: SplitSpendPage.Splitting =
        different.copy(people = listOf(SplitPerson("Ana Torres"), SplitPerson("Luis")))
    private val alone: SplitSpendPage.Splitting = different.copy(people = emptyList())

    @Test
    fun `with nobody the page asks who it was with`() {
        window.show(alone)

        composeRule.onNodeWithText("¿Con quiénes fue?").assertIsDisplayed()
        composeRule.onNodeWithText(SAVE).assertIsNotEnabled()
        composeRule.onNodeWithText("Te van a deber", substring = true).assertDoesNotExist()
    }

    @Test
    fun `equal shares say so`() {
        window.show(equal)

        composeRule.onNodeWithText("Entre 3, en partes iguales").assertIsDisplayed()
        composeRule.onNodeWithText("Partes iguales").assertDoesNotExist()
    }

    @Test
    fun `different shares can be made equal`() {
        window.show(different)

        composeRule.onNodeWithText("Entre 3, en partes distintas").assertIsDisplayed()
        composeRule.onNodeWithText("Partes iguales").performScrollTo().performClick()

        assertEquals(listOf<SplitSpendIntent>(SplitSpendIntent.EqualSharesClicked), window.intents)
    }

    @Test
    fun `the foot says what will happen`() {
        window.show(different)

        composeRule.onNodeWithText(
            "Te van a deber ${CURRENCY_PREFIX}32.50. Tu gasto baja a ${CURRENCY_PREFIX}12.50, " +
                "aunque de Yape salieron ${CURRENCY_PREFIX}45.00.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText(SAVE).assertIsEnabled()
    }

    @Test
    fun `the way back counts the debts`() {
        val words: (String) -> String = { debts: String ->
            "No hay Deshacer. Para volver atrás, pon otra vez ${CURRENCY_PREFIX}45.00 en el gasto y borra $debts."
        }
        window.show(equal)
        composeRule.onNodeWithText(words("las 2 deudas")).assertExists()

        window.page = equal.copy(people = listOf(SplitPerson("Luis")))

        composeRule.onNodeWithText(words("la deuda")).assertExists()
    }

    @Test
    fun `every refusal takes the place of the sentence`() {
        val refused: Map<String, SplitSpendPage.Splitting> = mapOf(
            "Las partes suman ${CURRENCY_PREFIX}5.00 más que el gasto" to withShares(3_000L, 2_000L),
            "Tu parte no puede quedar en cero" to withShares(2_500L, 2_000L),
            "Cada parte debe ser mayor a cero" to equal.copy(spend = equal.spend.copy(amount = Money(2L))),
            "El gasto cambió mientras lo repartías. Revisa las partes" to
                equal.copy(saving = SplitSaving().refusedWith(ValidationCode.SpendChangedMeanwhile)),
        )
        window.show()

        refused.forEach { (reason: String, page: SplitSpendPage.Splitting) ->
            window.page = page

            composeRule.onNodeWithText(reason, useUnmergedTree = true).assertIsDisplayed()
            composeRule.onNodeWithText("Te van a deber", substring = true).assertDoesNotExist()
            composeRule.onNodeWithText("No hay Deshacer", substring = true).assertDoesNotExist()
            composeRule.onNodeWithText(SAVE).assertIsNotEnabled()
        }
    }

    @Test
    fun `with shares above the spend the reader's own reads zero`() {
        window.show(withShares(3_000L, 2_000L))

        composeRule.onNode(hasText("Tú") and hasText("${CURRENCY_PREFIX}0.00")).assertExists()
    }

    @Test
    fun `a failed save leaves the sentence over an enabled button`() {
        window.show(equal.copy(saving = SplitSaving().failed()))

        composeRule.onNodeWithText("No se guardó. Prueba otra vez", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Te van a deber", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(SAVE).assertIsEnabled()
    }

    @Test
    fun `a name not added yet is missed at the foot`() {
        window.show(equal.copy(typed = TypedPerson("María ")))

        composeRule.onNodeWithText("Falta agregar a María").assertIsDisplayed()
        composeRule.onNodeWithText(SAVE).assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Agregar a María").performClick()

        assertEquals(listOf<SplitSpendIntent>(SplitSpendIntent.TypedPersonAdded("María ", 0)), window.intents)
    }

    @Test
    fun `the keyboard's action adds the person`() {
        window.show(equal.copy(typed = TypedPerson("María")))

        composeRule.onNode(hasSetTextAction()).performImeAction()

        assertEquals(listOf<SplitSpendIntent>(SplitSpendIntent.TypedPersonAdded("María", 0)), window.intents)
        composeRule.onNode(hasSetTextAction()).assertIsFocused()
    }

    @Test
    fun `someone already in is refused under the field`() {
        window.show(equal.copy(typed = TypedPerson("luis", refusal = NameRefusal.AlreadyIn)))

        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Error, "Esa persona ya está en el reparto"),
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Falta agregar", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText(SAVE).assertIsNotEnabled()
    }

    @Test
    fun `the reader is refused under the field in their own words`() {
        window.show(equal.copy(typed = TypedPerson("tu", NameRefusal.IsTheReader)))

        composeRule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.Error, "Tú ya estás en el reparto"),
        ).assertIsDisplayed()
        composeRule.onNodeWithText(SAVE).assertIsNotEnabled()
    }

    @Test
    fun `the known people who take part are chosen`() {
        window.show(equal)

        chip("Ana Torres").assertIsSelected()
        chip("Juan").assertIsNotSelected().performClick()

        assertEquals(listOf<SplitSpendIntent>(SplitSpendIntent.KnownPersonClicked("Juan")), window.intents)
    }

    @Test
    fun `a second tap over chips that moved picks nobody else`() {
        window.show(alone.copy(typed = TypedPerson("lu")))
        chip("Luis").performClick()
        window.page = equal

        chip("Ana Torres").performClick()
        window.letADoubleTapPass()
        chip("Ana Torres").performClick()

        val expected: List<SplitSpendIntent> =
            listOf(SplitSpendIntent.KnownPersonClicked("Luis"), SplitSpendIntent.KnownPersonClicked("Ana Torres"))
        assertEquals(expected, window.intents)
    }

    @Test
    fun `a second tap on a removal removes nobody else`() {
        window.show(equal)
        composeRule.onNodeWithContentDescription("Quitar a Ana Torres").performScrollTo().performClick()
        window.page = equal.copy(people = listOf(SplitPerson("Luis")))

        composeRule.onNodeWithContentDescription("Quitar a Luis").performClick()

        assertEquals(listOf<SplitSpendIntent>(SplitSpendIntent.PersonRemoved("Ana Torres")), window.intents)
    }

    @Test
    fun `a second tap on Listo does not save the split`() {
        window.show(equal.copy(personWithOpenShare = "Luis"))
        composeRule.onNodeWithText("Listo").performClick()
        window.page = equal

        composeRule.onNodeWithText(SAVE).performClick()
        assertEquals(0, window.saves)

        window.letADoubleTapPass()
        composeRule.onNodeWithText(SAVE).performClick()
        assertEquals(1, window.saves)
    }

    @Test
    fun `a share is changed in its sheet`() {
        window.show(equal)
        composeRule.onNodeWithContentDescription("${CURRENCY_PREFIX}15.00, cambiar la parte de Luis")
            .performScrollTo()
            .performClick()
        window.page = equal.copy(personWithOpenShare = "Luis")

        composeRule.onNodeWithText("¿Cuánto le toca a Luis?").assertIsDisplayed()
        composeRule.onNodeWithText("El gasto fue de ${CURRENCY_PREFIX}45.00.").assertIsDisplayed()
        composeRule.onNodeWithText("Listo").performClick()

        val expected: List<SplitSpendIntent> =
            listOf(SplitSpendIntent.ShareClicked("Luis"), SplitSpendIntent.ShareTyped(Money(1_500L)))
        assertEquals(expected, window.intents)
    }

    @Test
    fun `back waits for a save under way`() {
        val back: SemanticsMatcher = hasContentDescription("Volver")
        window.show(equal.copy(saving = SplitSaving().started()))
        composeRule.onNode(back).performClick()
        assertEquals(0, window.exits)

        window.page = equal

        composeRule.onNode(back).performClick()
        assertEquals(1, window.exits)
    }

    @Test
    fun `an unreadable spend is asked for again`() {
        window.show(SplitSpendPage.Unreadable(isRetrying = false))

        composeRule.onNodeWithText("No pudimos leer este gasto").assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").performClick()

        assertEquals(listOf<SplitSpendIntent>(SplitSpendIntent.RetryClicked), window.intents)
    }

    private fun chip(name: String): SemanticsNodeInteraction =
        composeRule.onNode(hasText(name) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected))

    private fun withShares(anaCents: Long, luisCents: Long): SplitSpendPage.Splitting = equal.copy(
        people = listOf(
            SplitPerson("Ana Torres", customShare = Money(anaCents)),
            SplitPerson("Luis", customShare = Money(luisCents)),
        ),
    )
}

package com.emm.justchill.feature.transaction.split

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.SemanticsNodeInteractionCollection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.ValidationCode
import com.emm.justchill.core.domain.split.SplitPerson
import com.emm.justchill.core.presentation.format.CURRENCY_PREFIX
import com.emm.justchill.feature.transaction.isTextCut
import kotlinx.coroutines.test.advanceTimeBy
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val SAVE: String = "Guardar el reparto"
private const val LOADING_SHOWS_AFTER_MILLIS: Long = 1_000L

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
class SplitFitsTheWindowTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val window: SplitWindow by lazy { SplitWindow(composeRule) }
    private val largest: SplitSpendPage.Splitting =
        populatedSplitPage().copy(spend = populatedSplitPage().spend.copy(amount = Money(999_999_999L)))
    private val equal: SplitSpendPage.Splitting =
        largest.copy(people = listOf(SplitPerson("Ana Torres"), SplitPerson("Maximiliano Fernández")))
    private val field: SemanticsNodeInteraction get() = composeRule.onNode(hasSetTextAction())

    @Test
    fun `nothing is cut with nobody else`() {
        window.show(populatedSplitPage().copy(people = emptyList()))

        window.inBothThemes {
            assertWholeInOrder(
                "Pollería",
                "¿Con quiénes fue?",
                "Agregar a alguien",
                "Rosa",
                "Tú",
            )
            listOf("Repartir", SAVE).forEach(window::assertWhole)
        }
    }

    @Test
    fun `nothing is cut in different shares`() {
        window.show(largest)

        window.inBothThemes {
            assertWholeInOrder("Entre 3, en partes distintas", "${CURRENCY_PREFIX}20.00", "Partes iguales")
            assertWholeInOrder(largest.wayBack())
            window.assertWhole(largest.whatWillHappen())
            window.assertIsATarget(SAVE, composeRule.onNodeWithText(SAVE))
        }
    }

    @Test
    fun `every control of a row keeps its target`() {
        window.show(equal)

        window.inBothThemes {
            listOf("${CURRENCY_PREFIX}3,333,333.33, cambiar la parte de ", "Quitar a ").forEach { words: String ->
                val control: String = words + "Maximiliano Fernández"
                val node: SemanticsNodeInteraction = composeRule.onNodeWithContentDescription(control)
                window.assertIsATarget(control, node.performScrollTo())
            }
        }
    }

    @Test
    fun `nothing is cut when a split is refused`() {
        val refusals: List<SplitSpendPage.Splitting> = listOf(
            largest.copy(people = listOf(SplitPerson("Luis", customShare = Money(1_999_999_998L)))),
            largest.copy(people = listOf(SplitPerson("Luis", customShare = Money(999_999_999L)))),
            equal.copy(spend = equal.spend.copy(amount = Money(2L))),
            equal.copy(saving = SplitSaving().refusedWith(ValidationCode.SpendChangedMeanwhile)),
            equal.copy(saving = SplitSaving().refusedWith(ValidationCode.DateInTheFuture)),
        )
        window.show()

        refusals.forEach { refused: SplitSpendPage.Splitting ->
            window.page = refused
            window.inBothThemes { listOf(checkNotNull(refused.refusalText()), SAVE).forEach(window::assertWhole) }
        }
    }

    @Test
    fun `nothing is cut when a save fails`() {
        window.show(equal.copy(saving = SplitSaving().failed()))

        window.inBothThemes { listOf(equal.whatWillHappen(), SPLIT_FAILED, SAVE).forEach(window::assertWhole) }
    }

    @Test
    fun `the button is whole while it saves`() {
        window.show(equal.copy(saving = SplitSaving().started()))

        window.inBothThemes { window.assertWhole(SAVE) }
    }

    @Test
    fun `the largest amount is whole on one line`() {
        window.show(largest)

        window.inBothThemes { assertWholeInOrder("${CURRENCY_PREFIX}9,999,999.99") }
    }

    @Test
    fun `the field stays whole over the keyboard while people are added`() {
        val alone: SplitSpendPage.Splitting =
            populatedSplitPage().copy(people = emptyList(), typed = TypedPerson("María"))
        val added: SplitSpendPage.Splitting = alone.copy(people = equal.people, typed = TypedPerson(rewriteCount = 1))
        window.show(alone)
        val typedAgain: SplitSpendPage.Splitting = added.copy(typed = TypedPerson("Rosa", rewriteCount = 2))
        window.openKeyboard()

        listOf(alone, added, typedAgain).forEach { page: SplitSpendPage.Splitting ->
            window.page = page
            window.inBothThemes {
                window.assertIsATarget("the field", field)
                window.assertIsATarget(SAVE, composeRule.onNodeWithText(SAVE))
            }
        }
    }

    @Test
    fun `over the keyboard the largest amounts leave the box of the field`() {
        window.show(equal.copy(typed = TypedPerson("María")))
        window.openKeyboard()
        window.page = equal.copy(typed = TypedPerson(rewriteCount = 1))

        window.inBothThemes {
            val shown: DpRect = field.getBoundsInRoot()
            assertEquals(field.getUnclippedBoundsInRoot().bottom, shown.bottom)
            assertTrue(shown.height >= 56.dp, "the field shows ${shown.height}")
        }
    }

    @Test
    fun `the foot stays whole over the keyboard`() {
        val pages: Map<String, SplitSpendPage.Splitting> = mapOf(
            equal.whatWillHappen() to equal,
            "Falta agregar a María" to equal.copy(typed = TypedPerson("María")),
            "El gasto cambió mientras lo repartías. Revisa las partes" to
                equal.copy(saving = SplitSaving().refusedWith(ValidationCode.SpendChangedMeanwhile)),
        )
        window.show(equal)
        window.openKeyboard()

        pages.forEach { [words: String, page: SplitSpendPage.Splitting] ->
            window.page = page
            window.inBothThemes { listOf(words, SAVE).forEach(window::assertWhole) }
        }
    }

    @Test
    fun `someone already in is told whole over the keyboard`() {
        window.show(equal)
        window.openKeyboard()
        window.page = equal.copy(typed = TypedPerson("ana torres", NameRefusal.AlreadyIn, rewriteCount = 1))

        window.inBothThemes {
            window.assertWhole("Esa persona ya está en el reparto")
            window.assertIsATarget("Agregar", composeRule.onNodeWithContentDescription("Agregar a ana torres"))
        }
    }

    @Test
    fun `the known people take two lines at most`() {
        val crowd: List<String> = (1..30).map { number: Int -> "Persona $number" }
        window.show(equal.copy(knownPeople = crowd))

        val chips: SemanticsNodeInteractionCollection =
            composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected))
        val lines: Set<Float> = chips.fetchSemanticsNodes().map { it.positionInRoot.y }.toSet()

        composeRule.onNodeWithText("Persona 1").assertExists()
        assertEquals(2, lines.size)
    }

    @Test
    fun `nothing is cut in the sheet of a share`() {
        window.show(equal.copy(personWithOpenShare = "Maximiliano Fernández"))

        window.inBothThemes {
            listOf(
                "¿Cuánto le toca a Maximiliano Fernández?",
                "El gasto fue de ${CURRENCY_PREFIX}9,999,999.99.",
                "Listo",
            ).forEach { text: String ->
                val node: SemanticsNodeInteraction = composeRule.onNodeWithText(text, useUnmergedTree = true)
                node.assertIsDisplayed()
                assertFalse(node.isTextCut(), text)
            }
        }
    }

    @Test
    fun `nothing is cut on a page without its spend`() {
        window.show(SplitSpendPage.Unreadable(isRetrying = false))

        window.inBothThemes { listOf("No pudimos leer este gasto", "Reintentar").forEach(window::assertWhole) }
    }

    @Test
    fun `the page says it is loading`() {
        composeRule.mainClock.autoAdvance = false
        window.show(SplitSpendPage.Loading)
        composeRule.mainClock.advanceTimeBy(LOADING_SHOWS_AFTER_MILLIS)

        window.inBothThemes {
            window.assertWhole("Repartir")
            composeRule.onNodeWithContentDescription("Cargando").assertIsDisplayed()
        }
    }

    private fun assertWholeInOrder(vararg texts: String) {
        texts.forEach { text: String ->
            composeRule.onNodeWithText(text, useUnmergedTree = true).performScrollTo()
            window.assertWhole(text)
        }
    }
}

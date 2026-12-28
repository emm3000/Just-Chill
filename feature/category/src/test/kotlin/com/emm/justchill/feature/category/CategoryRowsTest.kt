package com.emm.justchill.feature.category

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.ui.theme.EmmTheme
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
class CategoryRowsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val taxi: Category = category("c1", "Taxi")
    private val longName: String = "Cuidado personal, salud y seguros de toda la familia"
    private val intents: MutableList<CategoriesIntent> = mutableListOf()

    @Test
    fun `a category is read as its name with its count`() {
        render(taxi, movementCount = 8)

        composeRule.onNodeWithText("Taxi").assertTextEquals("Taxi", "8 mov.")
    }

    @Test
    fun `a category is a button`() {
        render(taxi, movementCount = 8)

        composeRule.onNodeWithText("Taxi")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
    }

    @Test
    fun `a category says that a tap edits it`() {
        render(taxi, movementCount = 8)

        composeRule.onNodeWithText("Taxi").assert(
            SemanticsMatcher("says Editar categoría") { node ->
                node.config[SemanticsActions.OnClick].label == "Editar categoría"
            },
        )
    }

    @Test
    fun `a category is a 48dp target`() {
        render(taxi, movementCount = 8)

        composeRule.onNodeWithText("Taxi").assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun `a tap on a category opens its editor`() {
        render(taxi, movementCount = 8)

        composeRule.onNodeWithText("Taxi").performClick()

        assertEquals(listOf<CategoriesIntent>(CategoriesIntent.OnEditClick(taxi)), intents)
    }

    @Test
    fun `movements without a category are read as one item`() {
        render(taxi, movementCount = 8)

        composeRule.onNodeWithText("Sin categoría").assertTextEquals("Sin categoría", "3 mov.")
    }

    @Test
    fun `movements without a category offer no action`() {
        render(taxi, movementCount = 8)

        composeRule.onNodeWithText("Sin categoría").assertHasNoClickAction()
    }

    @Test
    fun `a long name is cut before its count at font scale 1_3`() {
        render(category("c1", longName), movementCount = 1234, fontScale = 1.3f)

        val count: TextLayoutResult = textLayout("1234 mov.")
        val countRight: Float = composeRule.onNodeWithText("1234 mov.", useUnmergedTree = true)
            .getUnclippedBoundsInRoot().right.value

        assertTrue(textLayout(longName).isLineEllipsized(0))
        assertEquals(1, count.lineCount)
        assertFalse(count.isLineEllipsized(0))
        assertEquals(340f, countRight, absoluteTolerance = 1f)
    }

    private fun textLayout(text: String): TextLayoutResult {
        val layouts: MutableList<TextLayoutResult> = mutableListOf()
        composeRule.onNodeWithText(text, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { read -> val _: Boolean = read(layouts) }
        return layouts.single()
    }

    private fun render(category: Category, movementCount: Int, fontScale: Float = 1f) {
        composeRule.setContent {
            val density: Density = Density(density = LocalDensity.current.density, fontScale = fontScale)
            CompositionLocalProvider(LocalDensity provides density) {
                EmmTheme {
                    CategoriesScreen(
                        state = CategoriesUiState(
                            isLoaded = true,
                            categories = listOf(category),
                            txCountByCategory = mapOf(category.categoryId to movementCount),
                            uncategorizedSpendCount = 3,
                        ),
                        onIntent = { intent: CategoriesIntent -> intents += intent },
                        onAddCategory = {},
                        onBack = {},
                        modifier = Modifier.width(360.dp),
                    )
                }
            }
        }
    }
}

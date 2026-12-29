package com.emm.justchill.feature.category.form

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.category.CategoryUpdate
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val LEAST_TARGET_DP: Float = 48f

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h640dp-xxhdpi", fontScale = 1.3f)
class CategoryPickersTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val changes: MutableList<CategoryFormChange> = mutableListOf()
    private val pets = CategoryFormUi(start = CategoryUpdate("Mascotas", "pets", "teal"))

    @Test
    fun `the ten colours are said by name in their order`() {
        renderColors(pets)

        assertEquals(
            listOf(
                "Rojo", "Naranja", "Amarillo", "Verde", "Turquesa",
                "Azul", "Morado", "Rosado", "Marrón", "Gris",
            ),
            options().map { option: SemanticsNode ->
                option.config[SemanticsProperties.ContentDescription].single()
            },
        )
    }

    @Test
    fun `only the colour of the category is chosen`() {
        renderColors(pets)

        composeRule.onNodeWithContentDescription("Turquesa").assertIsSelected()
        composeRule.onNodeWithContentDescription("Rojo").assertIsNotSelected().performClick()

        assertEquals(listOf<CategoryFormChange>(CategoryFormChange.ColorPicked("red")), changes)
    }

    @Test
    fun `a colour that is not offered leaves none chosen`() {
        renderColors(pets.copy(start = pets.start.copy(color = "catGraphite")))

        assertEquals(10, options().size)
        assertTrue(options().none { option: SemanticsNode -> option.config[SemanticsProperties.Selected] })
    }

    @Test
    fun `every option is a target of 48dp`() {
        composeRule.setContent {
            EmmTheme {
                Column {
                    CategoryColorPicker(form = pets, onChange = {})
                    IconGrid(form = pets, onPick = {})
                }
            }
        }

        val leastTarget: Float = LEAST_TARGET_DP * composeRule.density.density
        assertTrue(options().size > 10)
        assertTrue(
            options().all { option: SemanticsNode ->
                option.size.width >= leastTarget && option.size.height >= leastTarget
            },
        )
    }

    @Test
    fun `only the icon of the category is chosen`() {
        renderIcons(pets)

        composeRule.onNodeWithContentDescription("Mascotas").assertIsSelected()
        assertEquals(1, options().count { option: SemanticsNode -> option.config[SemanticsProperties.Selected] })
    }

    @Test
    fun `a tap on an icon picks it`() {
        renderIcons(pets)

        composeRule.onNodeWithContentDescription("Bebé").assertIsNotSelected().performScrollTo().performClick()

        assertEquals(listOf<CategoryFormChange>(CategoryFormChange.IconPicked("baby")), changes)
    }

    @Test
    fun `an icon that is not offered leaves none chosen`() {
        renderIcons(pets.copy(start = pets.start.copy(icon = "fax")))

        assertTrue(options().isNotEmpty())
        assertTrue(options().none { option: SemanticsNode -> option.config[SemanticsProperties.Selected] })
    }

    @Test
    fun `the search opens from its button`() {
        renderIcons(pets)

        composeRule.onNodeWithContentDescription("Buscar un dibujo").performClick()

        assertEquals(listOf<CategoryFormChange>(CategoryFormChange.IconSearchOpened), changes)
    }

    @Test
    fun `an open search takes the keyboard and closes from its button`() {
        renderIcons(pets.copy(iconQuery = ""))

        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetText)).assertIsFocused()
        composeRule.onNodeWithContentDescription("Cerrar la búsqueda").performClick()

        assertEquals(listOf<CategoryFormChange>(CategoryFormChange.IconSearchClosed), changes)
    }

    @Test
    fun `a search that finds nothing says what it looked for`() {
        renderIcons(pets.copy(iconQuery = "dinosaurio "))

        composeRule.onNodeWithText("No hay dibujos para «dinosaurio». Prueba con otra palabra.").assertIsDisplayed()
        assertEquals(emptyList(), options())
    }

    private fun options(): List<SemanticsNode> = composeRule.onAllNodes(
        SemanticsMatcher("is a radio button") { node: SemanticsNode ->
            node.config.getOrNull(SemanticsProperties.Role) == Role.RadioButton
        },
    ).fetchSemanticsNodes()

    private fun renderColors(form: CategoryFormUi) {
        composeRule.setContent { EmmTheme { CategoryColorPicker(form = form, onChange = { changes += it }) } }
    }

    private fun renderIcons(form: CategoryFormUi) {
        composeRule.setContent {
            EmmTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    CategoryIconPicker(form = form, isUnderASheet = false, onChange = { changes += it })
                }
            }
        }
    }
}

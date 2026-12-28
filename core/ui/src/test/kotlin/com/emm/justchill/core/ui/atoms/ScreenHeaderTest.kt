package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.KeyboardMode
import com.emm.justchill.core.ui.colorAt
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.isWordBroken
import com.emm.justchill.core.ui.textLayout
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val HEADER: String = "header"
private const val MONTH: String = "Septiembre de 2025"
private const val CHANGE_MONTH: String = "Cambiar de mes"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class ScreenHeaderTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var pressed: List<String> = emptyList()

    @Test
    fun `the title of a tab's root starts on the column`() {
        render { ScreenHeader(title = "Deudas", modifier = Modifier.testTag(HEADER)) }

        assertEquals(20.dp, boundsOf("Deudas").left)
        header().assertHeightIsEqualTo(56.dp)
        composeRule.onNodeWithContentDescription("Volver").assertDoesNotExist()
    }

    @Test
    fun `a title that is pressed starts on the column too`() {
        render { ScreenHeader(title = "Diciembre", titleAction = changeMonth()) }

        assertEquals(20.dp, boundsOf("Diciembre").left)
    }

    @Test
    fun `the arrow back is a button of 48dp that goes back`() {
        render { ScreenHeader(title = "Ajustes", exit = HeaderExit.Back { pressed += "back" }) }

        back().assertHeightIsEqualTo(48.dp).assertWidthIsEqualTo(48.dp)
        back().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        back().performClick()

        assertEquals(listOf("back"), pressed)
    }

    @Test
    fun `the arrow back is drawn on the column`() {
        render { ScreenHeader(title = "Ajustes", exit = HeaderExit.Back {}) }

        assertEquals(8.dp, back().getUnclippedBoundsInRoot().left)
    }

    @Test
    fun `a page without a title keeps its arrow back`() {
        render {
            ScreenHeader(
                title = null,
                exit = HeaderExit.Back { pressed += "back" },
                modifier = Modifier.testTag(HEADER),
            )
        }

        back().performClick()

        assertEquals(listOf("back"), pressed)
        header().assertHeightIsEqualTo(56.dp)
        composeRule.onNode(isHeading()).assertDoesNotExist()
    }

    @Test
    fun `a page that is closed has a cross that says so`() {
        render { ScreenHeader(title = "Ana te pagó", exit = HeaderExit.Close { pressed += "close" }) }

        composeRule.onNodeWithContentDescription("Volver").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        assertEquals(listOf("close"), pressed)
    }

    @Test
    fun `a control takes the place of the title`() {
        render { SpendOrIncome() }

        composeRule.onNodeWithText("Ingreso").performClick()
        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        assertEquals(listOf("Ingreso", "close"), pressed)
        assertEquals(340.dp, composeRule.onNodeWithText("Ingreso").getUnclippedBoundsInRoot().right)
        header().assertHeightIsEqualTo(56.dp)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a control in the title's place is whole at font scale 1_3`() {
        render { SpendOrIncome() }

        listOf("Gasto", "Ingreso").forEach { words: String ->
            val text: SemanticsNodeInteraction = composeRule.onNodeWithText(words, useUnmergedTree = true)
            assertFalse(text.isTextCut() || text.isWordBroken(), words)
        }
    }

    @Test
    fun `the title is a heading`() {
        render { ScreenHeader(title = "Deudas") }

        composeRule.onNodeWithText("Deudas", useUnmergedTree = true).assertExists()
        composeRule.onNode(isHeading()).assertExists()
    }

    @Test
    fun `a title that changes the month is a heading that says so`() {
        render { ScreenHeader(title = "Diciembre", titleAction = changeMonth()) }
        val title: SemanticsNodeInteraction = composeRule.onNodeWithText("Diciembre")

        title.assert(isHeading()).assertHeightIsEqualTo(48.dp)
        assertEquals(CHANGE_MONTH, title.fetchSemanticsNode().config[SemanticsActions.OnClick].label)
        title.performClick()

        assertEquals(listOf("month"), pressed)
    }

    @Test
    fun `two icons end with their drawing on the column`() {
        render { ScreenHeader(title = "Diciembre", actions = { SearchAndSettings() }) }

        assertEquals(352.dp, composeRule.onNodeWithContentDescription("Ajustes").getUnclippedBoundsInRoot().right)
    }

    @Test
    fun `a chip ends on the column`() {
        render {
            ScreenHeader(
                title = "Deudas",
                actionsArtwork = LocalEmmSpacing.current.s12,
                actions = { EmmChip(label = "Deuda", onClick = {}) },
            )
        }

        assertEquals(340.dp, composeRule.onNodeWithText("Deuda").getUnclippedBoundsInRoot().right)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `the longest month is whole beside two icons at font scale 1_3`() {
        render { ScreenHeader(title = MONTH, titleAction = changeMonth(), actions = { SearchAndSettings() }) }

        assertWhole(MONTH)
        val search: DpRect = composeRule.onNodeWithContentDescription("Buscar").getUnclippedBoundsInRoot()
        assertTrue(boundsOf(MONTH).right <= search.left)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a title is whole between the arrow back and a chip at font scale 1_3`() {
        render {
            ScreenHeader(
                title = "Categorías",
                exit = HeaderExit.Back {},
                actionsArtwork = LocalEmmSpacing.current.s12,
                actions = { EmmChip(label = "Nueva", onClick = {}) },
            )
        }

        assertWhole("Categorías")
        assertWhole("Nueva")
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a long name wraps under itself`() {
        val name: String = "María Fernanda de los Ángeles Quispe"
        render { ScreenHeader(title = name, exit = HeaderExit.Back {}) }

        assertWhole(name)
        assertTrue(composeRule.onNodeWithText(name).textLayout().lineCount > 1)
    }

    @Test
    fun `focus from a keyboard draws a ring around an icon`() {
        render { ScreenHeader(title = "Diciembre", actions = { SearchAndSettings() }) }
        val search: DpRect = composeRule.onNodeWithContentDescription("Buscar").getUnclippedBoundsInRoot()
        val middle: Dp = (search.left + search.right) / 2
        assertEquals(colors.bg, composeRule.onRoot().colorAt(middle, search.top - 3.5.dp))

        composeRule.onNodeWithContentDescription("Buscar").performSemanticsAction(SemanticsActions.RequestFocus)
        composeRule.waitForIdle()

        assertEquals(colors.accentInk, composeRule.onRoot().colorAt(middle, search.top - 3.5.dp))
    }

    @Composable
    private fun SearchAndSettings() {
        HeaderButton(icon = Icons.Rounded.Search, contentDescription = "Buscar", onClick = {})
        HeaderButton(icon = Icons.Rounded.Settings, contentDescription = "Ajustes", onClick = {})
    }

    @Composable
    private fun SpendOrIncome() {
        ControlHeader(
            exit = HeaderExit.Close { pressed += "close" },
            modifier = Modifier.testTag(HEADER),
        ) {
            TwoWayControl(
                first = "Gasto",
                second = "Ingreso",
                selected = "Gasto",
                onSelect = { pressed += it },
                label = { it },
            )
        }
    }

    private fun changeMonth(): LabeledAction = LabeledAction(label = CHANGE_MONTH, onClick = { pressed += "month" })

    private fun assertWhole(words: String) {
        val text: SemanticsNodeInteraction = composeRule.onNodeWithText(words, useUnmergedTree = true)
        assertFalse(text.isTextCut() || text.isWordBroken(), words)
    }

    private fun header(): SemanticsNodeInteraction = composeRule.onNodeWithTag(HEADER)

    private fun back(): SemanticsNodeInteraction = composeRule.onNodeWithContentDescription("Volver")

    private fun boundsOf(words: String): DpRect =
        composeRule.onNodeWithText(words, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun render(header: @Composable () -> Unit) {
        composeRule.setContent {
            EmmTheme {
                colors = LocalEmmColors.current
                CompositionLocalProvider(LocalInputModeManager provides KeyboardMode) {
                    Column(modifier = Modifier.fillMaxSize().background(colors.bg)) { header() }
                }
            }
        }
        composeRule.waitForIdle()
    }
}

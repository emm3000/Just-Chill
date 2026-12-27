package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val PHONE_WIDTH: Dp = 360.dp
private val TAB_NAMES: List<String> = listOf("Lista", "Categorías")

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LedgerViewStripTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val chosen: MutableList<LedgerView> = mutableListOf()

    @Test
    fun `the strip offers a place for every view`() {
        render()

        assertEquals(LedgerView.entries.size, TAB_NAMES.size)
        TAB_NAMES.forEach { name: String -> tab(name).assertExists() }
    }

    @Test
    fun `the shown view is announced as selected`() {
        render(selected = LedgerView.Categories)

        tab("Categorías").assertIsSelected()
    }

    @Test
    fun `the other view is announced as not selected`() {
        render(selected = LedgerView.Categories)

        tab("Lista").assertIsNotSelected()
    }

    @Test
    fun `every view is announced as a tab`() {
        render()

        TAB_NAMES.forEach { name: String ->
            tab(name).assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        }
    }

    @Test
    fun `every view is a 48dp target`() {
        render()

        TAB_NAMES.forEach { name: String -> tab(name).assertHeightIsAtLeast(48.dp).assertWidthIsAtLeast(48.dp) }
    }

    @Test
    fun `a tap on a view chooses it`() {
        render()

        tab("Categorías").performClick()

        assertEquals(listOf(LedgerView.Categories), chosen)
    }

    @Test
    fun `at twice the font the strip still fits a 360dp phone`() {
        render(fontScale = 2f)

        val end: Dp = tab("Categorías").getUnclippedBoundsInRoot().right
        assertTrue(end < PHONE_WIDTH, "the strip ends at $end")
    }

    private fun tab(name: String): SemanticsNodeInteraction = composeRule.onNodeWithText(name)

    private fun render(selected: LedgerView = LedgerView.List, fontScale: Float = 1f) {
        composeRule.setContent {
            val density: Density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                EmmTheme {
                    Box(Modifier.requiredWidth(PHONE_WIDTH)) {
                        LedgerViewStrip(selected = selected, onSelect = chosen::add)
                    }
                }
            }
        }
    }
}

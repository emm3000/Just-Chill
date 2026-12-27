package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onChildAt
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.talkBackStops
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
class PageHeaderTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `the cover is hidden from TalkBack`() {
        render { PageCover() }

        val coverStops: List<Int> = composeRule.onRoot(useUnmergedTree = true)
            .onChildren()
            .fetchSemanticsNodes()
            .indices
            .flatMap { composeRule.onRoot(useUnmergedTree = true).onChildAt(it).talkBackStops() }

        assertEquals(emptyList(), coverStops)
    }

    @Test
    fun `a title that opens a picker is a 48dp heading that says its action`() {
        render { SearchableHeader(title = "Diciembre") }

        composeRule.onNodeWithText("Diciembre")
            .assertHeightIsAtLeast(48.dp)
            .assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            .assert(
                SemanticsMatcher("says Cambiar de mes") { node ->
                    node.config[SemanticsActions.OnClick].label == "Cambiar de mes"
                },
            )
    }

    @Test
    fun `the actions sit beside a title that fits`() {
        render { SearchableHeader(title = "Mayo") }

        assertTrue(boundsOfSearch().top < boundsOfTitle("Mayo").bottom)
    }

    @Test
    fun `a word too long for the room beside the actions sends them below it`() {
        val longWord: String = "Otorrinolaringólogo"
        render(fontScale = 2f) { SearchableHeader(title = longWord) }

        assertTrue(boundsOfSearch().top >= boundsOfTitle(longWord).bottom)
        assertFalse(composeRule.onNodeWithText(longWord, useUnmergedTree = true).isTextCut())
    }

    @Composable
    private fun SearchableHeader(title: String) {
        PageHeader(title = title, titleAction = LabeledAction(label = "Cambiar de mes", onClick = {})) {
            IconBtn(icon = Icons.Outlined.Search, onClick = {}, contentDescription = "Buscar")
        }
    }

    private fun boundsOfSearch(): DpRect = composeRule.onNodeWithContentDescription("Buscar").getUnclippedBoundsInRoot()

    private fun boundsOfTitle(title: String): DpRect =
        composeRule.onNodeWithText(title, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun render(fontScale: Float = 1f, content: @Composable () -> Unit) {
        composeRule.setContent {
            EmmTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                    Box(modifier = Modifier.width(360.dp)) { content() }
                }
            }
        }
    }
}

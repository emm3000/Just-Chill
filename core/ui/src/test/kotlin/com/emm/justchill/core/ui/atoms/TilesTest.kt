package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.presentation.category.selectableColorIds
import com.emm.justchill.core.ui.ControlOnGround
import com.emm.justchill.core.ui.category.resolvedHue
import com.emm.justchill.core.ui.colorAt
import com.emm.justchill.core.ui.colorsDownTheMiddle
import com.emm.justchill.core.ui.hasPixelOf
import com.emm.justchill.core.ui.talkBackNodes
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.TagHue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val TILE: String = "tile"
private const val PIXELS_PER_DP: Float = 3f

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class TilesTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)
    private var colorId: String? by mutableStateOf(null)

    @Test
    fun `a category tile takes the ground of its resolved hue`() {
        render { CategoryTile(icon = Icons.Rounded.Restaurant, colorId = colorId, modifier = Modifier.testTag(TILE)) }

        forEachHue { hue: TagHue, name: String -> assertEquals(hue.ground, tile().colorAt(22.dp, 4.dp), name) }
    }

    @Test
    fun `a category tile draws its icon in the ink of its resolved hue`() {
        render { CategoryTile(icon = Icons.Rounded.Restaurant, colorId = colorId, modifier = Modifier.testTag(TILE)) }

        forEachHue { hue: TagHue, name: String -> assertTrue(tile().hasPixelOf(hue.ink), name) }
    }

    @Test
    fun `every tile is 44dp square`() {
        render {
            CategoryTile(icon = Icons.Rounded.Restaurant, colorId = "red", modifier = Modifier.testTag("category"))
            IconPlate(icon = Icons.Rounded.Speed, modifier = Modifier.testTag("plate"))
            PersonTile(name = "Ana Torres", modifier = Modifier.testTag("person"))
        }

        listOf("category", "plate", "person").forEach { tag: String ->
            composeRule.onNodeWithTag(tag).assertHeightIsEqualTo(44.dp).assertWidthIsEqualTo(44.dp)
        }
    }

    @Test
    fun `a larger plate has a larger icon`() {
        render {
            IconPlate(icon = Icons.Rounded.Stop, modifier = Modifier.testTag("plate"))
            IconPlate(icon = Icons.Rounded.Stop, size = 64.dp, modifier = Modifier.testTag("large"))
        }

        composeRule.onNodeWithTag("large").assertHeightIsEqualTo(64.dp).assertWidthIsEqualTo(64.dp)
        assertEquals(12f, iconHeightOf("plate"), absoluteTolerance = 1f)
        assertEquals(17.5f, iconHeightOf("large"), absoluteTolerance = 1f)
    }

    @Test
    fun `a person's tile is round with their initial`() {
        render { PersonTile(name = "ana Torres", modifier = Modifier.testTag(TILE)) }

        assertEquals(colors.bg, tile().colorAt(4.dp, 4.dp))
        assertEquals(colors.surface2, tile().colorAt(22.dp, 3.dp))
        assertTrue(tile().hasPixelOf(colors.textPrimary))
    }

    @Test
    fun `a person who is settled has a quiet initial`() {
        render { PersonTile(name = "Juan", isSettled = true, modifier = Modifier.testTag(TILE)) }

        assertTrue(tile().hasPixelOf(colors.textSecondary))
        assertFalse(tile().hasPixelOf(colors.textPrimary))
    }

    @Test
    fun `TalkBack never stops on a tile`() {
        render {
            Column(modifier = Modifier.testTag(TILE)) {
                CategoryTile(icon = Icons.Rounded.Restaurant, colorId = "red")
                IconPlate(icon = Icons.Rounded.Speed)
                PersonTile(name = "Ana Torres")
            }
        }

        tile().assertHeightIsEqualTo(132.dp)
        assertEquals(emptyList(), tile().talkBackNodes())
    }

    private fun forEachHue(check: (hue: TagHue, name: String) -> Unit) {
        listOf(true, false).forEach { dark: Boolean ->
            (selectableColorIds + "unknown" + null).forEach { id: String? ->
                isDark = dark
                colorId = id
                composeRule.waitForIdle()
                check(colors.resolvedHue(id), "$id, dark is $dark")
            }
        }
    }

    private fun iconHeightOf(tag: String): Float =
        composeRule.onNodeWithTag(tag).colorsDownTheMiddle().count { it == colors.textPrimary } / PIXELS_PER_DP

    private fun tile(): SemanticsNodeInteraction = composeRule.onNodeWithTag(TILE)

    private fun render(tiles: @Composable () -> Unit) {
        composeRule.setContent {
            ControlOnGround(isDark = isDark) {
                colors = LocalEmmColors.current
                Column { tiles() }
            }
        }
        composeRule.waitForIdle()
    }
}

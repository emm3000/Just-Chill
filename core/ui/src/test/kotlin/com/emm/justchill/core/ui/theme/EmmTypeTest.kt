package com.emm.justchill.core.ui.theme

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "xxhdpi")
class EmmTypeTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var measurer: TextMeasurer

    private val roles: Map<String, TextStyle> = mapOf(
        "amountTyped" to emmType.amountTyped,
        "amountHero" to emmType.amountHero,
        "amountM" to emmType.amountM,
        "amountS" to emmType.amountS,
        "headlineHero" to emmType.headlineHero,
        "headlineL" to emmType.headlineL,
        "headlineM" to emmType.headlineM,
        "titleL" to emmType.titleL,
        "titleM" to emmType.titleM,
        "bodyL" to emmType.bodyL,
        "bodyM" to emmType.bodyM,
        "action" to emmType.action,
        "labelL" to emmType.labelL,
        "labelM" to emmType.labelM,
        "caption" to emmType.caption,
    )

    @Before
    fun readTheMeasurer() {
        composeRule.setContent { measurer = rememberTextMeasurer() }
        composeRule.waitForIdle()
    }

    @Test
    fun `every role draws figures of one width`() {
        roles.forEach { (name: String, style: TextStyle) ->
            val widths: Set<Int> = ('0'..'9').map { digit: Char -> widthOf(digit.toString().repeat(8), style) }.toSet()

            assertEquals(1, widths.size, "$name draws figures of $widths")
        }
    }

    @Test
    fun `a heavier weight of Gabarito is drawn heavier`() {
        assertWiderWhenHeavier(emmType.titleL, lighter = FontWeight.W700, heavier = FontWeight.W800)
    }

    @Test
    fun `a heavier weight of Figtree is drawn heavier`() {
        assertWiderWhenHeavier(emmType.bodyL, lighter = FontWeight.W500, heavier = FontWeight.W700)
    }

    private fun assertWiderWhenHeavier(style: TextStyle, lighter: FontWeight, heavier: FontWeight) {
        val sentence: String = "Anota lo que gastas y relájate"
        val lighterWidth: Int = widthOf(sentence, style.copy(fontWeight = lighter))
        val heavierWidth: Int = widthOf(sentence, style.copy(fontWeight = heavier))

        assertTrue(heavierWidth > lighterWidth, "$heavier takes $heavierWidth, $lighter takes $lighterWidth")
    }

    private fun widthOf(text: String, style: TextStyle): Int = measurer.measure(text, style).size.width
}

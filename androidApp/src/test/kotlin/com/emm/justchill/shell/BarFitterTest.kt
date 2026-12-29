package com.emm.justchill.shell

import android.content.Context
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmType
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val DENSITY: Float = 3f
private const val WIDTH_AT_360DP: Int = 966
private const val NARROWEST_PLACE: Int = 144
private val FONT_SCALES: List<Float> = listOf(1f, 1.15f, 1.3f, 1.5f, 1.8f, 2f)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BarFitterTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var caption: TextStyle
    private lateinit var title: TextStyle
    private val names: List<String> = listOf("Inicio", "Resumen", "Deudas")
    private val spaces: BarSpaces =
        BarSpaces(besideName = 12, narrowestPlace = NARROWEST_PLACE, besideAction = 48, actionIconAndGap = 84)

    @Before
    fun readTheStylesOfTheApp() {
        composeRule.setContent {
            EmmTheme {
                caption = LocalEmmType.current.caption
                title = LocalEmmType.current.titleM
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `every name keeps its margins beside the whole action at every font scale`() {
        FONT_SCALES.forEach { scale: Float ->
            val fit: BarFit = fitAt(scale)
            val measurer: TextMeasurer = measurerAt(scale)
            val icon: Int = if (fit.hasActionIcon) spaces.actionIconAndGap else 0
            val action: Int = measurer.measure("Anotar", fit.actionStyle).size.width + spaces.besideAction * 2 + icon

            names.zip(fit.placeWidths).forEach { (name: String, place: Int) ->
                val width: Int = measurer.measure(name, fit.nameStyle).size.width
                assertTrue(place - width >= spaces.besideName * 2, "$name takes $width of $place at $scale")
            }
            assertTrue(fit.placeWidths.sum() + action <= WIDTH_AT_360DP, "the action does not fit at $scale")
        }
    }

    @Test
    fun `no place is narrower than a target`() {
        FONT_SCALES.forEach { scale: Float ->
            assertTrue(fitAt(scale).placeWidths.all { place: Int -> place >= NARROWEST_PLACE }, "at $scale")
        }
    }

    @Test
    fun `at font scale 1 everything is at full size with its icon`() {
        val fit: BarFit = fitAt(1f)

        assertEquals(12f, fit.nameStyle.fontSize.value)
        assertTrue(fit.hasActionIcon)
    }

    @Test
    fun `the icon of the action leaves before a name shrinks`() {
        val fits: List<BarFit> = FONT_SCALES.map { scale: Float -> fitAt(scale) }
        val shrunk: List<BarFit> = fits.filter { fit: BarFit -> fit.nameStyle.fontSize.value < 12f }

        assertTrue(shrunk.isNotEmpty())
        assertTrue(shrunk.none(BarFit::hasActionIcon))
    }

    @Test
    fun `a larger font never draws a smaller name`() {
        val drawnSizes: List<Float> = FONT_SCALES
            .map { scale: Float -> fitAt(scale).nameStyle.fontSize.value * scale }

        assertTrue(drawnSizes.all { size: Float -> size >= drawnSizes.first() }, "$drawnSizes")
    }

    private fun fitAt(scale: Float): BarFit =
        BarFitter(measurerAt(scale), nameStyle = caption, actionStyle = title, spaces = spaces)
            .fit(names = names, action = "Anotar", width = WIDTH_AT_360DP)

    private fun measurerAt(scale: Float): TextMeasurer {
        val resolver: FontFamily.Resolver =
            createFontFamilyResolver(ApplicationProvider.getApplicationContext<Context>())
        return TextMeasurer(resolver, LocaleList("es"), Density(DENSITY, scale), LayoutDirection.Ltr)
    }
}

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
private const val MARGIN: Int = 12
private const val SIDE_AT_360DP: Int = 432
private const val SIDE_AT_600DP: Int = 720

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BarFitterTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var caption: TextStyle
    private val leading: List<String> = listOf("Movimientos", "Reporte")
    private val trailing: List<String> = listOf("Cuentas", "Más")

    @Before
    fun readTheAppsCaption() {
        composeRule.setContent { EmmTheme { caption = LocalEmmType.current.caption } }
        composeRule.waitForIdle()
    }

    @Test
    fun `every label keeps its margins at every font scale`() {
        listOf(1f, 1.3f, 2f).forEach { scale: Float ->
            val (fit: BarFit, measurer: TextMeasurer) = fitAt(scale)

            (leading + trailing).zip(fit.leadingSlots + fit.trailingSlots).forEach { (label: String, slot: Int) ->
                val width: Int = measurer.measure(label, fit.labelStyle).size.width
                assertTrue(slot - width >= MARGIN * 2, "$label takes $width of $slot at $scale")
            }
        }
    }

    @Test
    fun `at font scale 1 the labels are at full size`() {
        val (fit: BarFit) = fitAt(1f)

        assertEquals(12f, fit.labelStyle.fontSize.value)
    }

    @Test
    fun `a larger font never draws a smaller label`() {
        val drawnSizes: List<Float> = listOf(1f, 1.15f, 1.3f, 1.5f, 1.8f, 2f)
            .map { scale: Float -> fitAt(scale).first.labelStyle.fontSize.value * scale }

        assertTrue(drawnSizes.all { it >= drawnSizes.first() }, "$drawnSizes")
    }

    @Test
    fun `slots whose labels fit are equal`() {
        val (fit: BarFit) = fitAt(2f, side = SIDE_AT_600DP * 2)

        assertEquals(listOf(SIDE_AT_600DP, SIDE_AT_600DP), fit.leadingSlots)
    }

    private fun fitAt(scale: Float, side: Int = SIDE_AT_360DP): Pair<BarFit, TextMeasurer> {
        val resolver: FontFamily.Resolver =
            createFontFamilyResolver(ApplicationProvider.getApplicationContext<Context>())
        val measurer: TextMeasurer =
            TextMeasurer(resolver, LocaleList("es"), Density(DENSITY, scale), LayoutDirection.Ltr)
        return BarFitter(measurer, caption, MARGIN).fit(leading, trailing, side) to measurer
    }
}

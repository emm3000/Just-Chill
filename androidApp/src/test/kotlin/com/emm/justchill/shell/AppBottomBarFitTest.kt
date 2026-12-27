package com.emm.justchill.shell

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.transaction.SeeTransactionRoute
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val PIXELS_PER_DP: Int = 3
private const val BAR_WIDTH: Int = 360 * PIXELS_PER_DP
private const val EDGE: Int = 3 * PIXELS_PER_DP
private const val HAIRLINE: Int = PIXELS_PER_DP

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class AppBottomBarFitTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var host: View
    private var drawnFontScale: Float by mutableFloatStateOf(1f)

    @Test
    fun `nothing is drawn at the edges of the bar`() {
        render(fontScale = 1f)

        assertEquals(emptyList(), inkedEdgeColumns())
    }

    @Test
    fun `nothing is drawn at the edges of the bar at font scale 1_3`() {
        render(fontScale = 1.3f)

        assertEquals(emptyList(), inkedEdgeColumns())
    }

    @Test
    fun `nothing is drawn at the edges of the bar at the largest font`() {
        render(fontScale = 2f)

        assertEquals(emptyList(), inkedEdgeColumns())
    }

    @Test
    fun `every tab is a 48dp target at every font scale`() {
        render(fontScale = 1f)
        listOf(1f, 1.3f, 2f).forEach { scale: Float ->
            drawnFontScale = scale
            listOf("Movimientos", "Reporte", "Cuentas", "Más").forEach { label: String ->
                assertTrue(boundsOf(label).width >= 48.dp, "$label at $scale")
            }
        }
    }

    private fun boundsOf(label: String): DpRect = composeRule.tab(label).getUnclippedBoundsInRoot()

    private fun inkedEdgeColumns(): List<Int> {
        val height: Int = (composeRule.tab("Más").getUnclippedBoundsInRoot().bottom.value * PIXELS_PER_DP).toInt()
        val drawn: Bitmap = Bitmap.createBitmap(BAR_WIDTH, height, Bitmap.Config.ARGB_8888)
        composeRule.runOnIdle { host.draw(Canvas(drawn)) }
        val ground: Int = drawn.getPixel(0, height - 1)
        val rows: IntRange = HAIRLINE until height
        val edges: List<Int> = (0 until EDGE) + (BAR_WIDTH - EDGE until BAR_WIDTH)
        return edges.filter { column: Int -> rows.any { row: Int -> drawn.getPixel(column, row) != ground } }
    }

    private fun render(fontScale: Float) {
        drawnFontScale = fontScale
        composeRule.setContent {
            host = LocalView.current
            CompositionLocalProvider(LocalDensity provides Density(PIXELS_PER_DP.toFloat(), drawnFontScale)) {
                EmmTheme {
                    AppBottomBar(
                        current = SeeTransactionRoute,
                        profileNeedsAttention = false,
                        onSelectTab = {},
                        onAdd = {},
                    )
                }
            }
        }
    }
}

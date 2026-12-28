package com.emm.justchill.feature.transaction.capture

import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.transaction.TransactionType
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertTrue

@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(qualifiers = "w1000dp-h1000dp")
class CapturePageHeroTest(private val width: Int, private val height: Int) {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `the hero has room for a full-size line at the default font scale`() {
        var heroFontSize: Dp = 0.dp
        composeRule.showEditor(
            width = width,
            height = height,
            fontScale = 1f,
            state = { savedMovement(TransactionType.Income) },
            onAmountHero = { amountHero, density ->
                heroFontSize = with(density) { amountHero.fontSize.toDp() }
            },
        )

        val hero: DpRect = composeRule.onNodeWithContentDescription("Ingreso de +S/\u00A080.00").getBoundsInRoot()
        val room: Dp = hero.bottom - hero.top
        val minHeight: Dp = heroFontSize * LINE_BOX_EM

        assertTrue(room >= minHeight, "the hero holds $room, under $minHeight")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}x{1}")
        fun cells(): List<Array<Any>> = (EDITOR_WINDOWS - SHORT_WINDOWS.toSet())
            .map { (width, height) -> arrayOf<Any>(width, height) }

        private val SHORT_WINDOWS: List<Pair<Int, Int>> = listOf(360 to 640, 360 to 568, 320 to 640)

        private const val LINE_BOX_EM: Float = 1.2f
    }
}

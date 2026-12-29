package com.emm.justchill.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.atoms.ScreenHeader
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WayBackOfTheSignInTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var step: AuthUiState? by mutableStateOf(null)

    @Test
    fun `every step goes back with the arrow of the other pages`() {
        renderTheHeaderOfAnotherPage()
        val arrow: DpRect = wayBack().getUnclippedBoundsInRoot()
        val drawing: List<Color> = wayBack().drawing()
        assertEquals(listOf(48.dp, 48.dp), listOf(arrow.width, arrow.height))

        listOf(AuthUiState.Form(), AuthUiState.Form(mode = AuthMode.SignUp), AuthUiState.CheckEmail("ana@correo.com"))
            .forEach { shown: AuthUiState ->
                step = shown
                composeRule.waitForIdle()

                assertEquals(arrow, wayBack().getUnclippedBoundsInRoot(), "$shown")
                assertEquals(drawing, wayBack().drawing(), "$shown")
            }
    }

    private fun wayBack(): SemanticsNodeInteraction = composeRule.onNodeWithContentDescription("Volver")

    private fun SemanticsNodeInteraction.drawing(): List<Color> {
        val pixels: PixelMap = captureToImage().toPixelMap()
        return (0 until pixels.height).flatMap { y: Int -> (0 until pixels.width).map { x: Int -> pixels[x, y] } }
    }

    private fun renderTheHeaderOfAnotherPage() {
        composeRule.setContent {
            EmmTheme {
                val shown: AuthUiState? = step
                if (shown == null) {
                    Box(modifier = Modifier.background(LocalEmmColors.current.bg)) {
                        ScreenHeader(title = "Categorías", exit = HeaderExit.Back {})
                    }
                } else {
                    AuthContent(state = shown, onIntent = {})
                }
            }
        }
    }
}

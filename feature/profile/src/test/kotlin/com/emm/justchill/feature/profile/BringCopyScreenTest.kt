package com.emm.justchill.feature.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = SMALL_PHONE)
class BringCopyScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var pressed: List<String> = emptyList()
    private var isFileOnItsWay: Boolean by mutableStateOf(false)
    private var isBringing: Boolean by mutableStateOf(false)
    private var isDark: Boolean by mutableStateOf(true)

    @Test
    fun `no text is cut or broken on a small phone with large letters`() {
        render()

        for (isPageBringing: Boolean in listOf(false, true)) {
            for (isPageDark: Boolean in listOf(true, false)) {
                isBringing = isPageBringing
                isDark = isPageDark
                composeRule.waitForIdle()
                composeRule.assertEveryTextIsWhole("bringing: $isPageBringing, dark: $isPageDark")
            }
        }
    }

    @Test
    fun `the row of the file asks for one`() {
        render()

        composeRule.onNodeWithText("Desde un archivo").performClick()

        assertEquals(listOf("file"), pressed)
    }

    @Test
    fun `no file can be chosen while a copy comes`() {
        render()
        assertFileCanBeChosen()

        isFileOnItsWay = true
        assertNoFileCanBeChosen()

        isFileOnItsWay = false
        assertFileCanBeChosen()

        isBringing = true
        assertNoFileCanBeChosen()
    }

    private fun assertFileCanBeChosen() {
        composeRule.onNodeWithText("Desde un archivo").assertHasClickAction()
    }

    private fun assertNoFileCanBeChosen() {
        composeRule.onNodeWithText("Trayendo tu copia…").assertExists()
        composeRule.onNodeWithText("Desde un archivo").assertHasNoClickAction()
    }

    private fun render() {
        RuntimeEnvironment.setFontScale(LARGE_FONT_SCALE)
        composeRule.setContent {
            key(isDark) {
                WithFontScale(LARGE_FONT_SCALE, isDark) {
                    BringCopyScreen(
                        state = BringCopyUiState(isBringing = isBringing),
                        isFileOnItsWay = isFileOnItsWay,
                        onBack = { pressed += "back" },
                        onFromFileClick = { pressed += "file" },
                        onUpdateAppClick = {},
                        onIntent = {},
                    )
                }
            }
        }
    }
}

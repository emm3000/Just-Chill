package com.emm.justchill.core.ui.sheets

import android.view.View
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog
import kotlin.test.Test
import kotlin.test.assertTrue

private const val KEYBOARD_HEIGHT: Int = 300

@RunWith(RobolectricTestRunner::class)
class CategoryPickerSheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `the new category button stays above the keyboard`() {
        composeRule.setContent {
            EmmTheme {
                CategoryPickerSheet(
                    frequent = emptyList(),
                    other = emptyList(),
                    search = { emptyList() },
                    selectedCategoryId = null,
                    onSelect = {},
                    onAddNew = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()

        val keyboardTop: Float = composeRule.openKeyboardOverTheSheet()

        val button: Rect = composeRule.onNode(hasText("Nueva categoría") and hasClickAction())
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            button.bottom <= keyboardTop,
            "the button ends at ${button.bottom}, under the keyboard at $keyboardTop",
        )
    }
}

private fun ComposeContentTestRule.openKeyboardOverTheSheet(): Float {
    val sheetWindow: View = checkNotNull(ShadowDialog.getLatestDialog().window).decorView
    val keyboard: WindowInsetsCompat = WindowInsetsCompat.Builder()
        .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, KEYBOARD_HEIGHT))
        .build()
    runOnUiThread { ViewCompat.dispatchApplyWindowInsets(sheetWindow, keyboard) }
    waitForIdle()
    return (sheetWindow.height - KEYBOARD_HEIGHT).toFloat()
}

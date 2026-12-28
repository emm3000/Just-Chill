package com.emm.justchill.feature.transaction.list

import android.view.View
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog
import kotlin.test.Test
import kotlin.test.assertTrue

private const val KEYBOARD_HEIGHT: Int = 300

@RunWith(RobolectricTestRunner::class)
class CategoryFilterSheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `the clear button stays above the keyboard`() {
        composeRule.setContent {
            EmmTheme {
                CategoryFilterSheet(
                    items = emptyList(),
                    categoriesState = FilterCategoriesState.Ready,
                    incomeCount = 0,
                    spendCount = 0,
                    hasActiveFilter = true,
                    initialSegment = CategoryType.Spend,
                    minAmount = null,
                    maxAmount = null,
                    search = { _, _ -> emptyList() },
                    onSelect = {},
                    onClear = {},
                    onAmountBoundClick = {},
                    onAmountBoundClear = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()

        val keyboardTop: Float = composeRule.openKeyboardOverTheSheet()

        val button: Rect = composeRule.onNode(hasText("Limpiar filtro") and hasClickAction())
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

package com.emm.justchill.core.ui.atoms

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.isWordBroken
import com.emm.justchill.core.ui.textLayout
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val LONG_CONFIRM: String = "Reemplazar todo"
private const val DISMISS: String = "Cancelar"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class EmmDialogActionsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `two actions that fit share one line`() {
        render(LONG_CONFIRM)

        assertEquals(boundsOf(DISMISS).top, boundsOf(LONG_CONFIRM).top)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `two actions that fit share one line at font scale 1_3`() {
        render(LONG_CONFIRM)

        assertEquals(boundsOf(DISMISS).top, boundsOf(LONG_CONFIRM).top)
    }

    @Test
    @Config(fontScale = 2f)
    fun `two actions that do not fit are stacked with the confirming one on top`() {
        render(LONG_CONFIRM)

        assertTrue(boundsOf(LONG_CONFIRM).bottom <= boundsOf(DISMISS).top)
    }

    @Test
    @Config(fontScale = 2f)
    fun `short actions stay on one line at the largest font`() {
        render("Borrar")

        assertEquals(boundsOf(DISMISS).top, boundsOf("Borrar").top)
    }

    @Test
    @Config(fontScale = 2f)
    fun `a stacked action is whole on one line`() {
        render(LONG_CONFIRM)

        assertEquals(1, text(LONG_CONFIRM).textLayout().lineCount)
    }

    @Test
    @Config(fontScale = 2f)
    fun `an action wider than the dialog breaks between words`() {
        val label: String = "Reemplazar todos los datos guardados"
        render(label)

        val action: SemanticsNodeInteraction = text(label)
        assertFalse(action.isTextCut() || action.isWordBroken())
    }

    private fun boundsOf(label: String): DpRect = composeRule.onNodeWithText(label).getUnclippedBoundsInRoot()

    private fun text(label: String): SemanticsNodeInteraction =
        composeRule.onNodeWithText(label, useUnmergedTree = true)

    private fun render(confirmLabel: String) {
        composeRule.setContent {
            EmmTheme {
                EmmDialog(
                    title = "¿Reemplazar tu data?",
                    confirmLabel = confirmLabel,
                    onConfirm = {},
                    dismissLabel = DISMISS,
                    onDismiss = {},
                )
            }
        }
    }
}

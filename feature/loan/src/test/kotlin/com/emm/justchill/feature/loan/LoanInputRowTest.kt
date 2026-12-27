package com.emm.justchill.feature.loan

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.atoms.UnderlineTextField
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LoanInputRowTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a field for long text takes the whole row under its label`() {
        renderInput(takesWholeRow = true)

        assertEquals(16.dp, fieldLeft())
    }

    @Test
    fun `a field for short text stays beside its label`() {
        renderInput(takesWholeRow = false)

        assertTrue(fieldLeft() > 100.dp)
    }

    private fun renderInput(takesWholeRow: Boolean) {
        composeRule.setContent {
            EmmTheme {
                LoanInputRow(icon = Icons.Outlined.Person, label = "Persona", takesWholeRow = takesWholeRow) {
                    UnderlineTextField(value = "Ana", onValueChange = {})
                }
            }
        }
    }

    private fun fieldLeft(): Dp = composeRule.onNode(hasSetTextAction()).getUnclippedBoundsInRoot().left
}

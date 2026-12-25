package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class FormMetaRowTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a label as short as Hoy keeps the 48dp touch target`() {
        composeRule.setContent {
            EmmTheme { FormMetaRow(dateLabel = "Hoy", note = "", onDateClick = {}, onNoteClick = {}) }
        }

        val target: DpRect = composeRule.onNodeWithText("Hoy").getUnclippedBoundsInRoot()

        assertTrue(target.width >= 48.dp && target.height >= 48.dp, "the date target measures $target")
    }
}

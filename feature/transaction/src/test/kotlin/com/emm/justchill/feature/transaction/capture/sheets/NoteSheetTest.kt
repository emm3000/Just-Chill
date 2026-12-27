package com.emm.justchill.feature.transaction.capture.sheets

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class NoteSheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a note being typed survives a recreation, as when the phone changes theme`() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent {
            EmmTheme { NoteSheet(initialNote = "", onSave = {}, onDismiss = {}) }
        }
        composeRule.onNode(hasSetTextAction()).performTextInput("pan")

        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithText("pan").assertIsDisplayed()
    }
}

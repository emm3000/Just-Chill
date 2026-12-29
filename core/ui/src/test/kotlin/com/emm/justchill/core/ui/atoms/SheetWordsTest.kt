package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class SheetWordsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    @Config(qualifiers = "en-rUS")
    fun `TalkBack reads a sheet in Spanish on a phone in English`() {
        assertSpanish()
    }

    @Test
    @Config(qualifiers = "fr-rFR")
    fun `TalkBack reads a sheet in Spanish on a phone in French`() {
        assertSpanish()
    }

    private fun assertSpanish() {
        composeRule.setContent {
            EmmTheme { EmmSheet(onDismissRequest = {}) { Box(Modifier.size(100.dp)) } }
        }
        composeRule.waitForIdle()

        composeRule.onNode(hasContentDescription("Cerrar hoja")).assertExists()
        assertEquals("Hoja inferior", valueOf(SemanticsProperties.PaneTitle))
        assertEquals("Cierra la hoja inferior", valueOf(SemanticsActions.Dismiss).label)
    }

    private fun <T> valueOf(key: SemanticsPropertyKey<T>): T =
        composeRule.onNode(SemanticsMatcher.keyIsDefined(key)).fetchSemanticsNode().config[key]
}

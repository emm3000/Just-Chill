package com.emm.justchill.core.ui.atoms

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutInput
import androidx.compose.ui.text.font.FontWeight
import com.emm.justchill.core.ui.textLayout
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class HighlightQuotedTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `the quoted name is heavier than the message around it`() {
        showSnackbar()

        val message: TextLayoutInput = composeRule.onNodeWithText(MESSAGE).textLayout().layoutInput
        val nameWeight: FontWeight = checkNotNull(message.text.spanStyles.single().item.fontWeight)
        val messageWeight: FontWeight = weightOf(MESSAGE)
        assertTrue(nameWeight > messageWeight, "the name is $nameWeight in a message of $messageWeight")
    }

    @Test
    fun `the action is heavier than the message beside it`() {
        showSnackbar()

        val messageWeight: FontWeight = weightOf(MESSAGE)
        val actionWeight: FontWeight = weightOf(ACTION)
        assertTrue(actionWeight > messageWeight, "the action is $actionWeight beside a message of $messageWeight")
    }

    @Test
    fun `no markers returns plain text without spans`() {
        val result = highlightQuoted("Hello world")
        assertEquals("Hello world", result.text)
        assertTrue(result.spanStyles.isEmpty())
    }

    @Test
    fun `one pair bolds inner text without removing guillemets`() {
        val result = highlightQuoted("Categoría «Regalos» creada")
        assertEquals("Categoría «Regalos» creada", result.text)
        assertEquals(1, result.spanStyles.size)
        val span = result.spanStyles[0]
        val inner = result.text.substring(span.start, span.end)
        assertEquals("Regalos", inner)
        assertEquals(FontWeight.W700, span.item.fontWeight)
    }

    @Test
    fun `unclosed open guillemet is rendered literally with no bold span`() {
        val result = highlightQuoted("Categoría «sin cerrar")
        assertEquals("Categoría «sin cerrar", result.text)
        assertTrue(result.spanStyles.isEmpty())
    }

    @Test
    fun `multiple pairs are each independently bolded`() {
        val result = highlightQuoted("«Uno» y «Dos»")
        assertEquals("«Uno» y «Dos»", result.text)
        assertEquals(2, result.spanStyles.size)

        val firstInner = result.text.substring(result.spanStyles[0].start, result.spanStyles[0].end)
        val secondInner = result.text.substring(result.spanStyles[1].start, result.spanStyles[1].end)
        assertEquals("Uno", firstInner)
        assertEquals("Dos", secondInner)
        result.spanStyles.forEach { span ->
            assertEquals(FontWeight.W700, span.item.fontWeight)
        }
    }

    @Test
    fun `empty pair produces a bold span over zero characters`() {
        val result = highlightQuoted("Vacío: «»")
        assertEquals("Vacío: «»", result.text)
        assertEquals(1, result.spanStyles.size)
        val span = result.spanStyles[0]
        assertEquals(span.start, span.end)
        assertEquals(FontWeight.W700, span.item.fontWeight)
    }

    private fun showSnackbar() {
        val host = SnackbarHostState()
        composeRule.setContent {
            EmmTheme { EmmSnackbarHost(host) }
            LaunchedEffect(host) { host.showEmmSnackbar(MESSAGE, actionLabel = ACTION) }
        }
        composeRule.waitForIdle()
    }

    private fun weightOf(text: String): FontWeight =
        checkNotNull(composeRule.onNodeWithText(text).textLayout().layoutInput.style.fontWeight)

    private companion object {
        const val MESSAGE: String = "Categoría «Regalos» creada"
        const val ACTION: String = "Deshacer"
    }
}

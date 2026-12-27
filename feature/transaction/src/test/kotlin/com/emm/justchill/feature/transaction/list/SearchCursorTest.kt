package com.emm.justchill.feature.transaction.list

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextInputSelection
import androidx.compose.ui.text.TextRange
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class SearchCursorTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var query: String by mutableStateOf("")

    @Test
    fun `after a recreation typing goes on at the end of the search`() {
        val activity = StateRestorationTester(composeRule)
        activity.setContent { SearchUnderTest() }
        field().performTextInput("pan")

        activity.emulateSavedInstanceStateRestore()
        field().performTextInput("es")

        assertEquals("panes", query)
    }

    @Test
    fun `a letter typed in the middle leaves the cursor after it`() {
        composeRule.setContent { SearchUnderTest() }
        field().performTextInput("pn")
        field().performTextInputSelection(TextRange(1))

        field().performTextInput("a")

        assertEquals("pan", query)
        assertEquals(TextRange(2), field().fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange])
    }

    @Test
    fun `clearing the search empties the field`() {
        composeRule.setContent { SearchUnderTest() }
        field().performTextInput("pan")

        composeRule.onNodeWithContentDescription("Limpiar búsqueda").performClick()
        field().performTextInput("té")

        assertEquals("té", query)
    }

    @Test
    fun `a recreation does not take the focus again`() {
        val activity = StateRestorationTester(composeRule)
        activity.setContent { SearchUnderTest() }
        field().assertIsFocused()

        activity.emulateSavedInstanceStateRestore()

        field().assertIsNotFocused()
    }

    private fun field(): SemanticsNodeInteraction = composeRule.onNode(hasSetTextAction())

    @Composable
    private fun SearchUnderTest() {
        EmmTheme {
            SearchBar(
                query = query,
                onQueryChange = { query = it },
                onClose = {},
                focusRequester = rememberSearchFocus(isSearchOpen = true),
            )
        }
    }
}

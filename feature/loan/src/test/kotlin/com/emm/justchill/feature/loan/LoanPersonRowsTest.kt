package com.emm.justchill.feature.loan

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class LoanPersonRowsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val chosenNames: MutableList<String> = mutableListOf()

    @Test
    fun `a tap on a known person fills in their name`() {
        composeRule.setContent {
            EmmTheme {
                LoanPersonRows(
                    personName = "",
                    offeredPeople = listOf("Ana", "Luis"),
                    onPersonNameChange = { name -> chosenNames.add(name) },
                )
            }
        }

        composeRule.onNodeWithText("Luis").assertHasClickAction().performClick()

        assertEquals("Luis", chosenNames.single())
    }
}

package com.emm.justchill.feature.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val FAILURE: String = "Hubo un problema guardando tu data"

@RunWith(RobolectricTestRunner::class)
class EditAccountFieldsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var edit: AccountEditUi by mutableStateOf(
        AccountEditUi(Account(accountId = AccountId("acc-1"), name = "BCP", type = AccountType.Bank)),
    )

    @Test
    fun `a failure is drawn under the name it is about`() {
        edit = edit.withFailure(FAILURE)
        render()

        val field: Rect = composeRule.onNode(hasSetTextAction()).fetchSemanticsNode().boundsInRoot
        val failure: Rect = composeRule.onNodeWithText(FAILURE).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(failure.top >= field.bottom, "the failure $failure covers the field $field")
    }

    @Test
    fun `a failure is announced as it arrives`() {
        val politeLiveRegion: SemanticsMatcher =
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        render()
        val regionBeforeTheFailure: Int = composeRule.onNode(politeLiveRegion).fetchSemanticsNode().id

        edit = edit.withFailure(FAILURE)
        composeRule.waitForIdle()

        val regionWithTheFailure: Int =
            composeRule.onNode(politeLiveRegion and hasText(FAILURE)).assertIsDisplayed().fetchSemanticsNode().id
        assertEquals(regionBeforeTheFailure, regionWithTheFailure)
    }

    private fun render() {
        composeRule.setContent {
            EmmTheme {
                EditAccountFields(edit = edit, onNameChange = {})
            }
        }
        composeRule.waitForIdle()
    }
}

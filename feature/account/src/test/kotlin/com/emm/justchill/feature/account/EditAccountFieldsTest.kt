package com.emm.justchill.feature.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private const val FAILURE: String = "Hubo un problema guardando tu data"
private const val ONE_ACCESSIBILITY_PASS_MS: Long = 100
private const val LONG_ENOUGH_TO_BE_TOLD_MS: Long = 1_000

private val tellsTheFailure: SemanticsMatcher = SemanticsMatcher.expectValue(SemanticsProperties.Error, FAILURE)
private val isLiveRegion: SemanticsMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)

@RunWith(RobolectricTestRunner::class)
class EditAccountFieldsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var edit: AccountEditUi by mutableStateOf(
        AccountEditUi(Account(accountId = AccountId("acc-1"), name = "BCP", type = AccountType.Bank)),
    )

    @Test
    fun `a failure is told by the name it is about`() {
        edit = edit.withFailure(FAILURE)
        render()
        waitUntilTold()

        composeRule.onNode(hasSetTextAction()).assert(tellsTheFailure)
    }

    @Test
    fun `a failure is told by nothing but the name it is about`() {
        edit = edit.withFailure(FAILURE)
        render()
        waitUntilTold()

        composeRule.onNode(hasSetTextAction()).assert(tellsTheFailure)
        composeRule.onAllNodes(hasText(FAILURE) or isLiveRegion, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun `failing twice in the same words is told twice`() {
        edit = edit.withFailure(FAILURE)
        render()
        waitUntilTold()

        edit = edit.withFailure(FAILURE)
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(ONE_ACCESSIBILITY_PASS_MS)
        composeRule.onNode(hasSetTextAction()).assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))

        waitUntilTold()
        composeRule.onNode(hasSetTextAction()).assert(tellsTheFailure)
    }

    private fun waitUntilTold() {
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(LONG_ENOUGH_TO_BE_TOLD_MS)
        composeRule.waitForIdle()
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

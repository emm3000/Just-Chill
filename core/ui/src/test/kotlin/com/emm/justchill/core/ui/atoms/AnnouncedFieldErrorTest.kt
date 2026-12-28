package com.emm.justchill.core.ui.atoms

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertNotEquals

private const val FAILURE: String = "Hubo un problema guardando tu data"

@RunWith(RobolectricTestRunner::class)
class AnnouncedFieldErrorTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var failureCount: Int by mutableIntStateOf(1)

    @Test
    fun `a second failure in the same words is a new message to announce`() {
        composeRule.setContent {
            EmmTheme { AnnouncedFieldError(message = FAILURE, failureCount = failureCount) }
        }
        val firstId: Int = failureId()

        failureCount = 2
        composeRule.waitForIdle()

        assertNotEquals(firstId, failureId())
    }

    private fun failureId(): Int =
        composeRule.onNodeWithText(FAILURE, useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().id
}

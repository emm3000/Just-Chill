package com.emm.justchill.shell

import android.view.ViewConfiguration
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput

private val personField: SemanticsMatcher = hasSetTextAction() and hasContentDescription("Agregar a alguien")

internal val saveSplitButton: SemanticsMatcher = hasText("Guardar el reparto") and hasClickAction()

internal fun ComposeTestRule.openTheSplit() {
    val split: SemanticsMatcher = hasText("Repartir") and hasClickAction()
    waitUntilDrawn(split)
    onNode(split).performScrollTo().performClick()
    waitUntilDrawn(personField)
}

internal fun ComposeTestRule.addToTheSplit(name: String) {
    onNode(personField).performTextInput(name)
    onNode(personField).performImeAction()
    letADoubleTapPass()
}

internal fun ComposeTestRule.splitWith(name: String) {
    addToTheSplit(name)
    onNode(saveSplitButton).performClick()
}

private fun ComposeTestRule.letADoubleTapPass() {
    waitForIdle()
    mainClock.advanceTimeBy(ViewConfiguration.getDoubleTapTimeout() + 1L)
    waitForIdle()
}

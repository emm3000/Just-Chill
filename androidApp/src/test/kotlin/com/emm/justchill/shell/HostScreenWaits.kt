package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.emm.justchill.feature.profile.cloud.CLOUD_COPY_LOADING_TITLE

internal fun ComposeTestRule.waitUntilDrawn(node: SemanticsMatcher) {
    waitUntil { isDrawn(node) }
}

internal fun ComposeTestRule.tapOnceDrawn(node: SemanticsMatcher) {
    waitUntilDrawn(node)
    onNode(node).performClick()
}

internal fun ComposeTestRule.openFromInicio(movement: String) {
    waitUntilOnInicio(movement)
    onNode(movementRow(movement)).performClick()
}

internal fun ComposeTestRule.waitUntilOnInicio(movement: String) {
    waitUntilDrawn(hasText("Gastaste", substring = true))
    onNode(hasScrollToNodeAction()).performScrollToNode(movementRow(movement))
}

internal fun movementRow(title: String): SemanticsMatcher = hasText(title) and hasClickAction()

internal fun ComposeTestRule.finishReading(document: HeldDocument, reads: Int = 1) {
    waitForIdle()
    document.releaseAndAwaitItsReads(reads)
}

internal fun ComposeTestRule.waitUntilMoreStopsMoving() {
    waitUntil { isDrawn(hasText("Traer una copia")) && !isDrawn(hasText(CLOUD_COPY_LOADING_TITLE)) }
}

internal fun ComposeTestRule.waitUntilOpen(picker: DocumentPicker) {
    waitUntil {
        waitForIdle()
        picker.isOpen
    }
}

internal fun ComposeTestRule.openTheImportPicker() {
    onNodeWithText("Traer una copia").performScrollTo().performClick()
    waitForIdle()
}

internal fun ComposeTestRule.openDeudas() {
    tab("Deudas").performClick()
}

internal fun ComposeTestRule.openAjustes() {
    onNodeWithContentDescription("Ajustes").performClick()
}

internal fun ComposeTestRule.askForAFullBackup() {
    onNodeWithText("Guardar en un archivo").performScrollTo().performClick()
    tapOnceDrawn(hasText("Copia completa"))
    waitForIdle()
}

private fun ComposeTestRule.isDrawn(node: SemanticsMatcher): Boolean =
    onAllNodes(node).fetchSemanticsNodes().isNotEmpty()

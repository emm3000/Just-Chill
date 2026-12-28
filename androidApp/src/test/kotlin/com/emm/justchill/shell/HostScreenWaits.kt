package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.feature.profile.BACKUP_LOADING_TITLE

internal fun ComposeTestRule.waitUntilDrawn(node: SemanticsMatcher) {
    waitUntil { isDrawn(node) }
}

internal fun ComposeTestRule.tapOnceDrawn(node: SemanticsMatcher) {
    waitUntilDrawn(node)
    onNode(node).performClick()
}

internal fun ComposeTestRule.finishReading(document: HeldDocument, reads: Int = 1) {
    waitForIdle()
    document.releaseAndAwaitItsReads(reads)
}

internal fun ComposeTestRule.waitUntilMoreStopsMoving() {
    waitUntil { isDrawn(hasText("Traer una copia")) && !isDrawn(hasText(BACKUP_LOADING_TITLE)) }
}

internal fun ComposeTestRule.openTheImportWarning() {
    onNodeWithText("Traer una copia").performScrollTo().performClick()
    waitUntilDrawn(hasText("Reemplazar"))
}

internal fun ComposeTestRule.openTheImportPicker() {
    openTheImportWarning()
    tapOnceDrawn(hasText("Reemplazar"))
    waitForIdle()
}

internal fun ComposeContentTestRule.openDeudas() {
    tab("Más").performClick()
    onNodeWithText("Deudas").performScrollTo().performClick()
}

internal fun ComposeTestRule.askForAFullBackup() {
    onNodeWithText("Guardar en un archivo").performScrollTo().performClick()
    tapOnceDrawn(hasText("Respaldo completo"))
    waitForIdle()
}

private fun ComposeTestRule.isDrawn(node: SemanticsMatcher): Boolean =
    onAllNodes(node).fetchSemanticsNodes().isNotEmpty()

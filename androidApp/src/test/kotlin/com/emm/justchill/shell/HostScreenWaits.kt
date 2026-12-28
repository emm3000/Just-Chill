package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.feature.profile.BACKUP_LOADING_SENTENCE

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
    waitUntil { isDrawn(hasText("Importar respaldo")) && !isDrawn(hasText(BACKUP_LOADING_SENTENCE)) }
}

internal fun ComposeTestRule.openTheImportWarning() {
    waitUntilMoreStopsMoving()
    onNodeWithText("Importar respaldo").performScrollTo().performClick()
    waitUntilDrawn(hasText("Reemplazar"))
}

internal fun ComposeTestRule.openTheImportPicker() {
    openTheImportWarning()
    tapOnceDrawn(hasText("Reemplazar"))
    waitForIdle()
}

internal fun ComposeTestRule.askForAFullBackup() {
    waitUntilMoreStopsMoving()
    onNodeWithText("Exportar mi data").performScrollTo().performClick()
    tapOnceDrawn(hasText("Respaldo completo"))
    waitForIdle()
}

private fun ComposeTestRule.isDrawn(node: SemanticsMatcher): Boolean =
    onAllNodes(node).fetchSemanticsNodes().isNotEmpty()

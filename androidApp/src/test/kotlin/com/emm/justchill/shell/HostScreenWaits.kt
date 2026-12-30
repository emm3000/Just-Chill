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

internal const val HOST_WAIT_MILLIS: Long = 10_000L

internal fun ComposeTestRule.waitUntilDrawn(node: SemanticsMatcher) {
    waitUntil(HOST_WAIT_MILLIS) { isDrawn(node) }
}

internal fun ComposeTestRule.waitUntilStill(node: SemanticsMatcher) {
    waitUntilDrawn(node)
    waitForIdle()
}

internal fun ComposeTestRule.waitUntilGone(node: SemanticsMatcher, from: SemanticsMatcher) {
    waitUntil(HOST_WAIT_MILLIS) { isDrawn(from) && !isDrawn(node) }
}

internal fun ComposeTestRule.tapOnceDrawn(node: SemanticsMatcher) {
    waitUntilDrawn(node)
    onNode(node).performClick()
}

internal fun ComposeTestRule.openFromInicio(movement: String) {
    waitUntilOnInicio(movementRow(movement))
    onNode(movementRow(movement)).performClick()
}

internal fun ComposeTestRule.waitUntilOnInicio(row: SemanticsMatcher) {
    waitUntilDrawn(hasText("Gastaste", substring = true))
    waitUntil(HOST_WAIT_MILLIS) { hasScrolledTo(row) }
}

internal fun control(label: String): SemanticsMatcher = hasText(label, substring = true) and hasClickAction()

internal fun movementRow(title: String): SemanticsMatcher = hasText(title) and hasClickAction()

internal fun ComposeTestRule.finishReading(document: HeldDocument, reads: Int = 1) {
    waitForIdle()
    document.releaseAndAwaitItsReads(reads)
}

internal fun ComposeTestRule.waitUntilMoreStopsMoving() {
    waitUntil(HOST_WAIT_MILLIS) { isDrawn(hasText("Traer una copia")) && !isDrawn(hasText(CLOUD_COPY_LOADING_TITLE)) }
}

internal fun ComposeTestRule.waitUntilOpen(picker: DocumentPicker) {
    waitUntil(HOST_WAIT_MILLIS) {
        waitForIdle()
        picker.isOpen
    }
}

internal fun ComposeTestRule.openTheCopyPageFromAjustes() {
    onNodeWithText("Traer una copia").performScrollTo().performClick()
    waitUntilDrawn(hasText("Desde un archivo"))
    waitForIdle()
}

internal fun ComposeTestRule.openTheImportPicker() {
    onNodeWithText("Desde un archivo").performClick()
    waitForIdle()
}

internal fun ComposeTestRule.openDeudas() {
    tab("Deudas").performClick()
}

internal fun ComposeTestRule.openAjustes() {
    onNodeWithContentDescription("Ajustes").performClick()
}

internal fun ComposeTestRule.openSignInFromAjustes() {
    openAjustes()
    onNode(hasText("Copia en la nube") and hasClickAction()).performScrollTo().performClick()
    tapOnceDrawn(hasText("Entrar") and hasClickAction())
    waitUntilDrawn(hasText("Entra a tu cuenta"))
}

internal fun ComposeTestRule.askForAFullBackup() {
    onNodeWithText("Guardar en un archivo").performScrollTo().performClick()
    tapOnceDrawn(hasText("Copia completa"))
    waitForIdle()
}

private fun ComposeTestRule.hasScrolledTo(row: SemanticsMatcher): Boolean = try {
    onNode(hasScrollToNodeAction()).performScrollToNode(row)
    true
} catch (_: AssertionError) {
    false
}

private fun ComposeTestRule.isDrawn(node: SemanticsMatcher): Boolean =
    onAllNodes(node).fetchSemanticsNodes().isNotEmpty()

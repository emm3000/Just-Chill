package com.emm.justchill.shell

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement

internal val leaveUnsavedButton: SemanticsMatcher = hasText("Salir sin guardar") and hasClickAction()
internal val saveChangesButton: SemanticsMatcher = hasText("Guardar cambios") and hasClickAction()

internal fun ComposeTestRule.openTheDebt() {
    openThePageOfAna()
    tapOnceDrawn(hasText("Pasajes") and hasClickAction())
}

internal fun ComposeTestRule.openThePayment() {
    openThePageOfAna()
    tapOnceDrawn(hasText("Te pagó") and hasClickAction())
}

internal fun ComposeTestRule.openThePaymentPad() {
    openThePageOfAna()
    tapOnceDrawn(hasText("Me pagó") and hasClickAction())
    waitUntilDrawn(hasContentDescription("Sin monto"))
}

internal fun ComposeTestRule.openTheCategory() {
    openCategorias()
    tapOnceDrawn(hasText("Comida") and hasClickAction())
}

internal fun ComposeTestRule.openANewCategory() {
    openCategorias()
    tapOnceDrawn(hasText("Nueva") and hasClickAction())
}

internal fun ComposeTestRule.addAFiveTo(amount: String) {
    tapOnceDrawn(hasText(amount) and hasClickAction())
    tapOnceDrawn(hasContentDescription("5") and hasClickAction())
    onNode(hasText("Listo") and hasClickAction()).performClick()
    waitUntilDrawn(saveChangesButton)
}

internal fun ComposeTestRule.typeTheName(name: String) {
    val field: SemanticsMatcher = hasSetTextAction() and hasContentDescription("Nombre")
    waitUntilDrawn(field)
    onNode(field).performTextReplacement(name)
    waitForIdle()
}

internal fun ComposeTestRule.askToLeave() {
    onNode(hasContentDescription("Volver")).performClick()
    waitUntilDrawn(leaveUnsavedButton)
}

private fun ComposeTestRule.openThePageOfAna() {
    openDeudas()
    tapOnceDrawn(hasText("Ana") and hasClickAction())
}

internal fun ComposeTestRule.openCategorias() {
    openAjustes()
    waitUntilDrawn(hasText("Categorías"))
    onNode(hasText("Categorías")).performScrollTo().performClick()
}

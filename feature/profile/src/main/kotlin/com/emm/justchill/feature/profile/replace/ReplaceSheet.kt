package com.emm.justchill.feature.profile.replace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.shared.backup.preview.OnlyOnPhone
import com.emm.justchill.core.ui.atoms.AskSheet
import com.emm.justchill.core.ui.atoms.AskSheetTone
import com.emm.justchill.core.ui.atoms.IconPlate
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun ReplaceSheet(
    question: ReplaceQuestion,
    onSaveFirst: () -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AskSheet(
        title = "¿Reemplazar todo lo de este teléfono?",
        confirmLabel = "Reemplazar todo",
        onConfirm = onConfirm,
        dismissLabel = "Cancelar",
        onDismiss = onDismiss,
        tone = AskSheetTone.Danger,
        isInFlight = question.step == ReplaceStep.Replacing,
        failure = question.failure?.toText(),
        failureCount = question.failureCount,
    ) {
        WhatIsReplaced(question = question, onSaveFirst = onSaveFirst)
    }
}

@Composable
private fun WhatIsReplaced(question: ReplaceQuestion, onSaveFirst: () -> Unit) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val inTheColumn: Modifier = Modifier.padding(horizontal = spacing.s5)

    Column(verticalArrangement = Arrangement.spacedBy(spacing.s4)) {
        LedgerSides(preview = question.preview, today = question.today, modifier = inTheColumn)
        question.unreadSentence()?.let { sentence -> LeadSentence(text = sentence, modifier = inTheColumn) }
        Loss(question = question, modifier = inTheColumn)
        question.preview.leftAlone.toText()?.let { text -> LeftAloneBlock(text = text, modifier = inTheColumn) }
        SaveFirstRow(question = question, onSaveFirst = onSaveFirst)
    }
}

@Composable
private fun Loss(question: ReplaceQuestion, modifier: Modifier = Modifier) {
    val lost: OnlyOnPhone = question.preview.onlyOnPhone
    val named: List<String> = lost.namedLines()

    Column(verticalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2), modifier = modifier) {
        LeadSentence(question.lossSentence())
        if (named.isNotEmpty() && lost.hasCounts()) LossDetail("También solo está aquí:")
        named.forEach { line: String -> LossDetail(line) }
    }
}

@Composable
private fun LeadSentence(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = LocalEmmType.current.titleM,
        color = LocalEmmColors.current.textPrimary,
        modifier = modifier,
    )
}

@Composable
private fun LossDetail(text: String) {
    Text(text = text, style = LocalEmmType.current.bodyL, color = LocalEmmColors.current.textSecondary)
}

@Composable
private fun SaveFirstRow(question: ReplaceQuestion, onSaveFirst: () -> Unit) {
    val canSave: Boolean = question.step == ReplaceStep.Asking
    ListRow(
        title = "Guardar antes en un archivo",
        secondLine = if (question.hasSavedPhoneFirst) {
            "Listo, ya guardaste lo de ahora"
        } else {
            "Así puedes volver a como está ahora"
        },
        end = if (canSave) RowEnd.Chevron else RowEnd.Bare,
        lead = { IconPlate(icon = Icons.Rounded.Download) },
        action = if (canSave) LabeledAction(label = "Guardar", onClick = onSaveFirst) else null,
    )
}

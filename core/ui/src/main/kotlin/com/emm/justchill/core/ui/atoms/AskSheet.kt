package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.EmmType
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
fun AskSheet(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String,
    onDismiss: () -> Unit,
    tone: AskSheetTone,
    modifier: Modifier = Modifier,
    isInFlight: Boolean = false,
    failure: String? = null,
    failureCount: Int = 0,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val inTheColumn: Modifier = Modifier.padding(horizontal = spacing.s5)

    EmmSheet(onDismissRequest = onDismiss, modifier = modifier, isDismissible = !isInFlight) {
        Question(title = title, text = text, modifier = inTheColumn.weight(1f, fill = false))
        FailureLine(
            message = failure,
            failureCount = failureCount,
            modifier = inTheColumn.padding(top = if (failure == null) spacing.s0 else spacing.s4),
        )
        ConfirmButton(
            label = confirmLabel,
            onClick = onConfirm,
            tone = tone,
            state = if (isInFlight) ButtonState.Busy else ButtonState.Enabled,
            modifier = inTheColumn.padding(top = spacing.s4),
        )
        QuietButton(
            label = dismissLabel,
            onClick = onDismiss,
            isEnabled = !isInFlight,
            modifier = inTheColumn.fillMaxWidth().padding(bottom = spacing.s2),
        )
    }
}

@Composable
private fun Question(title: String, text: String, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current

    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        Text(
            text = title,
            style = type.headlineM.copy(lineBreak = LineBreak.Heading),
            color = colors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = text,
            style = type.bodyL,
            color = colors.textSecondary,
            modifier = Modifier.padding(top = LocalEmmSpacing.current.s2),
        )
    }
}

@Composable
private fun ConfirmButton(
    label: String,
    onClick: () -> Unit,
    tone: AskSheetTone,
    state: ButtonState,
    modifier: Modifier = Modifier,
) {
    when (tone) {
        AskSheetTone.Main -> MainButton(label = label, onClick = onClick, state = state, modifier = modifier)
        AskSheetTone.Danger -> DangerButton(label = label, onClick = onClick, state = state, modifier = modifier)
    }
}

@PreviewAtom
@Composable
private fun AskSheetPreview() {
    EmmTheme {
        AskSheet(
            title = "¿Borrar «Comida»?",
            text = "142 movimientos se quedan sin categoría. Sus montos no cambian. No se puede deshacer.",
            confirmLabel = "Borrar categoría",
            onConfirm = {},
            dismissLabel = "Cancelar",
            onDismiss = {},
            tone = AskSheetTone.Danger,
        )
    }
}

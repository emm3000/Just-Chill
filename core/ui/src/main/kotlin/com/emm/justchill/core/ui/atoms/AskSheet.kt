package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Box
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
    confirmLabel: String,
    onConfirm: () -> Unit,
    dismissLabel: String,
    onDismiss: () -> Unit,
    tone: AskSheetTone,
    modifier: Modifier = Modifier,
    isInFlight: Boolean = false,
    failure: String? = null,
    failureCount: Int = 0,
    text: String? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val inTheColumn: Modifier = Modifier.padding(horizontal = spacing.s5)

    EmmSheet(onDismissRequest = onDismiss, modifier = modifier, isDismissible = !isInFlight) {
        Question(title = title, text = text, content = content, modifier = Modifier.weight(1f, fill = false))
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
private fun Question(title: String, text: String?, content: (@Composable () -> Unit)?, modifier: Modifier = Modifier) {
    val colors: EmmColors = LocalEmmColors.current
    val type: EmmType = LocalEmmType.current
    val spacing: EmmSpacing = LocalEmmSpacing.current

    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text(
            text = title,
            style = type.headlineM.copy(lineBreak = LineBreak.Heading),
            color = colors.textPrimary,
            modifier = Modifier.padding(horizontal = spacing.s5).semantics { heading() },
        )
        if (text != null) {
            Text(
                text = text,
                style = type.bodyL,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = spacing.s5).padding(top = spacing.s2),
            )
        }
        if (content != null) Box(modifier = Modifier.padding(top = spacing.s4)) { content() }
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

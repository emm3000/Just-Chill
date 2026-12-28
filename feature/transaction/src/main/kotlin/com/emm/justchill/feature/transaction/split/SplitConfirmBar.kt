package com.emm.justchill.feature.transaction.split

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.domain.split.SpendSplit
import com.emm.justchill.core.domain.split.SplitPerson
import com.emm.justchill.core.presentation.format.balanceFormatted
import com.emm.justchill.core.ui.atoms.CtaInteraction
import com.emm.justchill.core.ui.atoms.Hairline
import com.emm.justchill.core.ui.atoms.StickyCTA
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun SplitConfirmBar(state: SplitSpendUiState, onConfirm: () -> Unit) {
    val colors: EmmColors = LocalEmmColors.current
    val error: String? = state.error
    val hint: String? = state.pendingName?.let { name: String -> "Toca + para agregar a $name" }
    val accountSentence: String? = state.split
        ?.takeIf { state.isReady && !state.isNamePending }
        ?.accountSentence()

    Column {
        if (error != null || hint != null || accountSentence != null) Hairline()
        when {
            error != null -> BarText(text = error, color = colors.danger, modifier = Modifier.announced())
            hint != null -> BarText(text = hint, color = colors.textSecondary, modifier = Modifier.announced())
        }
        if (accountSentence != null) BarText(text = accountSentence, color = colors.textPrimary)
        StickyCTA(
            label = "Repartir el gasto",
            interaction = when {
                state.isSaving -> CtaInteraction.Loading
                state.canConfirm -> CtaInteraction.Enabled
                else -> CtaInteraction.Disabled
            },
            onClick = onConfirm,
        )
    }
}

@Composable
private fun BarText(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = LocalEmmType.current.bodyM,
        color = color,
        modifier = modifier.padding(horizontal = LocalEmmSpacing.current.s4, vertical = LocalEmmSpacing.current.s2),
    )
}

private fun Modifier.announced(): Modifier = semantics { liveRegion = LiveRegionMode.Polite }

private fun SpendSplit.accountSentence(): String =
    "Tu cuenta mostrará un gasto de ${ownShare.balanceFormatted()}, aunque salieron ${spend.amount.balanceFormatted()}"

@PreviewAtom
@Composable
private fun SplitConfirmBarPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            SplitConfirmBar(state = lunchSplit, onConfirm = {})
            SplitConfirmBar(state = lunchSplit.copy(people = listOf(SplitPerson("Ana"))), onConfirm = {})
        }
    }
}

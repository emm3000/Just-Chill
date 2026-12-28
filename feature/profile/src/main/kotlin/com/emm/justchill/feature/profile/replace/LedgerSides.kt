package com.emm.justchill.feature.profile.replace

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import com.emm.justchill.core.domain.shared.backup.preview.LedgerFigures
import com.emm.justchill.core.domain.shared.backup.preview.RestorePreview
import com.emm.justchill.core.presentation.format.NumberFormatEs
import com.emm.justchill.core.ui.atoms.Block
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.profile.phrase.CountedThing
import com.emm.justchill.feature.profile.phrase.DEBTS
import com.emm.justchill.feature.profile.phrase.MOVEMENTS
import com.emm.justchill.feature.profile.phrase.named
import kotlinx.datetime.LocalDate

@Composable
internal fun LedgerSides(preview: RestorePreview, today: LocalDate, modifier: Modifier = Modifier) {
    val hasDebts: Boolean = preview.copy.debts > 0 || preview.phone.debts > 0

    Row(
        horizontalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2),
        modifier = modifier.height(IntrinsicSize.Min),
    ) {
        LedgerSide(
            name = "La copia",
            moment = copyMomentText(preview.copyTakenAt, today),
            figures = preview.copy,
            hasDebts = hasDebts,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        LedgerSide(
            name = "Este teléfono",
            moment = "Ahora",
            figures = preview.phone,
            hasDebts = hasDebts,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
    }
}

@Composable
private fun LedgerSide(
    name: String,
    moment: String,
    figures: LedgerFigures,
    hasDebts: Boolean,
    modifier: Modifier = Modifier,
) {
    Block(modifier = modifier.semantics(mergeDescendants = true) {}) {
        Text(text = name, style = LocalEmmType.current.titleM, color = LocalEmmColors.current.textPrimary)
        SmallText(moment)
        Figure(count = figures.movements, thing = MOVEMENTS)
        if (hasDebts) Figure(count = figures.debts, thing = DEBTS)
    }
}

@Composable
private fun Figure(count: Int, thing: CountedThing) {
    Column(modifier = Modifier.padding(top = LocalEmmSpacing.current.s2)) {
        Text(
            text = NumberFormatEs.integer(count.toLong()),
            style = LocalEmmType.current.headlineM,
            color = LocalEmmColors.current.textPrimary,
        )
        SmallText(thing.named(count))
    }
}

@Composable
private fun SmallText(text: String) {
    Text(text = text, style = LocalEmmType.current.bodyM, color = LocalEmmColors.current.textSecondary)
}

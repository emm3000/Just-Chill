package com.emm.justchill.feature.profile.replace

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.shared.backup.preview.LedgerFigures
import com.emm.justchill.core.domain.shared.backup.preview.RestorePreview
import com.emm.justchill.core.presentation.format.NumberFormatEs
import com.emm.justchill.core.ui.atoms.Block
import com.emm.justchill.core.ui.atoms.HalvesOrStack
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
    val gap: Dp = LocalEmmSpacing.current.s2

    HalvesOrStack(columnGap = gap, rowGap = gap, modifier = modifier) {
        LedgerSide(
            name = "La copia",
            moment = copyMomentText(preview.copyTakenAt, today),
            figures = preview.copy,
            hasDebts = hasDebts,
        )
        LedgerSide(
            name = "Este teléfono",
            moment = "Ahora",
            figures = preview.phone,
            hasDebts = hasDebts,
        )
    }
}

@Composable
private fun LedgerSide(name: String, moment: String, figures: LedgerFigures, hasDebts: Boolean) {
    Block(modifier = Modifier.semantics(mergeDescendants = true) {}) {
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

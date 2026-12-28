package com.emm.justchill.feature.loan.loans

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.ui.atoms.LabeledAction
import com.emm.justchill.core.ui.atoms.ListRow
import com.emm.justchill.core.ui.atoms.PersonTile
import com.emm.justchill.core.ui.atoms.RowEnd
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors

@Composable
internal fun PersonRow(person: PersonRowUi, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    ListRow(
        title = person.personName,
        secondLine = person.dateLine,
        isSecondLineWhole = true,
        end = person.rowEnd(),
        lead = { PersonTile(name = person.personName, isSettled = person.remaining == null) },
        action = LabeledAction(label = person.direction.openingWords(), onClick = onOpen),
        modifier = modifier,
    )
}

private fun PersonRowUi.rowEnd(): RowEnd = when (remaining) {
    null -> RowEnd.Chevron
    else -> RowEnd.Amount(text = remaining, spokenText = "${direction.owingWords()} $remaining")
}

private fun LoanDirection.openingWords(): String = when (this) {
    LoanDirection.Lent -> "Ver sus deudas"
    LoanDirection.Borrowed -> "Ver tus deudas"
}

private fun LoanDirection.owingWords(): String = when (this) {
    LoanDirection.Lent -> "te debe"
    LoanDirection.Borrowed -> "le debes"
}

@PreviewAtom
@Composable
private fun PersonRowPreview() {
    EmmTheme {
        Column(modifier = Modifier.background(LocalEmmColors.current.bg)) {
            PersonRow(
                person = PersonRowUi(
                    personKey = "ana torres",
                    personName = "Ana Torres",
                    direction = LoanDirection.Lent,
                    dateLine = "Desde el 22 de noviembre",
                    remaining = "S/\u00A0245.00",
                ),
                onOpen = {},
            )
            PersonRow(
                person = PersonRowUi(
                    personKey = "juan",
                    personName = "Juan",
                    direction = LoanDirection.Lent,
                    dateLine = "Terminó de pagarte el 20 de diciembre",
                    remaining = null,
                ),
                onOpen = {},
            )
        }
    }
}

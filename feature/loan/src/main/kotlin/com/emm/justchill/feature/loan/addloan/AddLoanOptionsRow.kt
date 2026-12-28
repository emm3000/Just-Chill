package com.emm.justchill.feature.loan.addloan

import com.emm.justchill.feature.loan.percentLabel
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.loan.PadOption
import com.emm.justchill.feature.loan.PadOptionsRow
import com.emm.justchill.feature.loan.dayOption
import com.emm.justchill.feature.loan.noteOption

private const val NO_INTEREST: String = "Interés"

@Composable
internal fun AddLoanOptionsRow(
    state: AddLoanUiState,
    onRequestSheet: (AddLoanSheet) -> Unit,
    modifier: Modifier = Modifier,
) {
    PadOptionsRow(
        options = listOf(
            dayOption(state.dateLabel, onClick = { onRequestSheet(AddLoanSheet.Day) }),
            noteOption(state.note, onClick = { onRequestSheet(AddLoanSheet.Note) }),
            interestOption(state.interest.percentLabel, onClick = { onRequestSheet(AddLoanSheet.Interest) }),
        ),
        modifier = modifier,
    )
}

private fun interestOption(percent: String?, onClick: () -> Unit): PadOption = PadOption(
    label = percent ?: NO_INTEREST,
    spokenLabel = if (percent == null) "Agregar interés" else "Interés: $percent",
    spokenAction = if (percent == null) null else "Cambiar el interés",
    icon = Icons.Rounded.Percent,
    onClick = onClick,
)

@PreviewAtom
@Composable
private fun AddLoanOptionsRowPreview() {
    EmmTheme {
        AddLoanOptionsRow(state = populatedAddLoanState(), onRequestSheet = {})
    }
}

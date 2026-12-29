package com.emm.justchill.feature.loan.editloan

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.atoms.EmmSheet
import com.emm.justchill.core.ui.chips.CHIP_COLUMNS
import com.emm.justchill.core.ui.chips.ChipGridFit
import com.emm.justchill.core.ui.chips.ChipTextMeasurer
import com.emm.justchill.core.ui.chips.gridOf
import com.emm.justchill.core.ui.chips.rememberChipTextMeasurer
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.sheets.SheetTitle
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmType
import com.emm.justchill.feature.loan.personchooser.OTHER_PERSON_LABEL
import com.emm.justchill.feature.loan.personchooser.PersonChipGrid
import com.emm.justchill.feature.loan.personchooser.PersonChipPress
import com.emm.justchill.feature.loan.personchooser.chipInitialSize
import com.emm.justchill.feature.loan.personchooser.personQuestion

@Composable
internal fun LoanPersonSheet(
    page: EditLoanPage.Editing,
    onPick: (String) -> Unit,
    onOther: () -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val paidGoesAlong: String? = page.paidGoesAlong()

    EmmSheet(onDismissRequest = onDismiss) {
        SheetTitle(text = page.stored.direction.personQuestion)
        if (paidGoesAlong != null) {
            Text(
                text = paidGoesAlong,
                style = LocalEmmType.current.bodyL,
                color = LocalEmmColors.current.textSecondary,
                modifier = Modifier.padding(horizontal = spacing.s5).padding(bottom = spacing.s3),
            )
        }
        BoxWithConstraints(modifier = Modifier.weight(1f, fill = false).padding(horizontal = spacing.s5)) {
            PersonChipGrid(
                fit = rememberGridOf(page.people),
                rowGap = spacing.s2,
                press = PersonChipPress.Choose(chosen = page.personName),
                onPick = onPick,
                onOther = onOther,
                modifier = Modifier.padding(bottom = spacing.s4),
            )
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.rememberGridOf(people: List<String>): ChipGridFit<String> {
    val text: ChipTextMeasurer = rememberChipTextMeasurer()
    val initialSize: Dp = chipInitialSize
    val gap: Int = with(LocalDensity.current) { LocalEmmSpacing.current.s2.roundToPx() }
    val chipWidth: Int = (constraints.maxWidth - gap) / CHIP_COLUMNS

    return remember(people, text, chipWidth) {
        text.gridOf(people, nameOf = { name: String -> name }, OTHER_PERSON_LABEL, chipWidth, initialSize)
    }
}

@PreviewAtom
@Composable
private fun LoanPersonSheetPreview() {
    EmmTheme { LoanPersonSheet(page = populatedEditLoanPage(), onPick = {}, onOther = {}, onDismiss = {}) }
}

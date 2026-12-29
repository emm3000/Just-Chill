package com.emm.justchill.feature.loan.personchooser

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.personKey
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.ui.atoms.ChipTone
import com.emm.justchill.core.ui.atoms.EmmChip
import com.emm.justchill.core.ui.atoms.scrollThumb
import com.emm.justchill.core.ui.chips.CHIP_COLUMNS
import com.emm.justchill.core.ui.chips.ChipGridFit
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.loan.saveWords

internal const val OTHER_PERSON_LABEL: String = "Otra persona"

private val PreviewAmount: Money = Money(5_000L)

@Composable
internal fun PersonChipGrid(
    fit: ChipGridFit<String>,
    rowGap: Dp,
    press: PersonChipPress,
    onPick: (String) -> Unit,
    onOther: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scroll: ScrollState = rememberScrollState()
    val rowHeight: Dp = with(LocalDensity.current) { fit.rowHeight.toDp() }
    val cells: List<String?> = fit.chips + null

    Column(
        verticalArrangement = Arrangement.spacedBy(rowGap),
        modifier = modifier.scrollThumb(scroll).verticalScroll(scroll),
    ) {
        cells.chunked(CHIP_COLUMNS).forEach { row: List<String?> ->
            Row(horizontalArrangement = Arrangement.spacedBy(LocalEmmSpacing.current.s2)) {
                row.forEach { name: String? ->
                    val cell: Modifier = Modifier.weight(1f).heightIn(min = rowHeight)
                    if (name == null) {
                        OtherPersonChip(onClick = onOther, modifier = cell)
                    } else {
                        PersonChip(
                            name = name,
                            press = press,
                            hasInitial = fit.hasDrawings,
                            onClick = { onPick(name) },
                            modifier = cell,
                        )
                    }
                }
                if (row.size < CHIP_COLUMNS) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PersonChip(
    name: String,
    press: PersonChipPress,
    hasInitial: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmmChip(
        label = name,
        onClick = onClick,
        modifier = modifier,
        tone = if (press.hasNoAmount) ChipTone.Muted else ChipTone.Filled,
        isSelected = (press as? PersonChipPress.Choose)?.let { personKey(it.chosen) == personKey(name) },
        spokenLabel = press.spokenLabel(name),
        leading = if (hasInitial) ({ PersonInitial(name, isMuted = press.hasNoAmount) }) else null,
    )
}

private val PersonChipPress.hasNoAmount: Boolean
    get() = this is PersonChipPress.Save && amount == Money.Zero

private fun PersonChipPress.spokenLabel(name: String): String? = when (this) {
    is PersonChipPress.Choose -> null
    is PersonChipPress.Save -> if (hasNoAmount) null else direction.saveWords(amount, name)
}

@Composable
private fun OtherPersonChip(onClick: () -> Unit, modifier: Modifier = Modifier) {
    EmmChip(
        label = OTHER_PERSON_LABEL,
        onClick = onClick,
        modifier = modifier,
        tone = ChipTone.Outlined,
        leading = {
            Icon(
                imageVector = Icons.Rounded.PersonAdd,
                contentDescription = null,
                tint = LocalEmmColors.current.textSecondary,
                modifier = Modifier.size(LocalEmmSpacing.current.s6),
            )
        },
    )
}

@PreviewAtom
@Composable
private fun PersonChipGridPreview() {
    EmmTheme {
        PersonChipGrid(
            fit = ChipGridFit(listOf("Ana Torres", "Luis", "Juan", "Rosa"), rowHeight = 0, hasDrawings = true),
            rowGap = LocalEmmSpacing.current.s2,
            press = PersonChipPress.Save(LoanDirection.Lent, PreviewAmount),
            onPick = {},
            onOther = {},
        )
    }
}

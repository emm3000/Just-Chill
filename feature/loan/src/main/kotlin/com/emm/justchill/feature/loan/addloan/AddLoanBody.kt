package com.emm.justchill.feature.loan.addloan

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.atoms.Keypad
import com.emm.justchill.core.ui.atoms.ShortestKeypadHeight
import com.emm.justchill.core.ui.atoms.TypedAmountLine
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.loan.ChipTextRoom
import com.emm.justchill.feature.loan.padLineHeight
import com.emm.justchill.feature.loan.personchooser.CHIP_COLUMNS
import com.emm.justchill.feature.loan.personchooser.PersonChipGrid
import com.emm.justchill.feature.loan.personchooser.PersonChipPress
import com.emm.justchill.feature.loan.personchooser.chipInitialSize
import com.emm.justchill.feature.loan.personchooser.gridOf
import com.emm.justchill.feature.loan.rememberChipTextRoom
import kotlinx.coroutines.flow.take

private const val MOST_ROWS: Int = 5
private const val FEWEST_ROWS: Int = 3

@Composable
internal fun AddLoanBody(state: AddLoanUiState, onIntent: (AddLoanIntent) -> Unit, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val density: Density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.padding(horizontal = spacing.s5)) {
        val fit: AddLoanFit = addLoanFit(state)
        val gap: Dp = with(density) { fit.gap.toDp() }

        Column(modifier = Modifier.fillMaxSize()) {
            TypedAmountLine(
                typed = state.typed,
                modifier = Modifier
                    .padding(top = spacing.s1)
                    .heightIn(max = with(density) { fit.tallestAmount.toDp() }),
            )
            Spacer(modifier = Modifier.height(gap))
            AddLoanOptionsRow(
                state = state,
                onRequestSheet = { sheet -> onIntent(AddLoanIntent.OnSheetRequested(sheet)) },
            )
            Spacer(modifier = Modifier.height(spacing.s3))
            Spacer(modifier = Modifier.weight(1f))
            if (state.knownPeople != KnownPeople.Loading) {
                AddLoanPromptLine(state.prompt, state.direction, state.attemptCount)
                if (state.knownPeople is KnownPeople.Unread) {
                    UnreadPeopleNotice(
                        isRetrying = state.knownPeople.isRetrying,
                        onRetry = { onIntent(AddLoanIntent.OnRetryClicked) },
                    )
                }
                PersonChipGrid(
                    fit = fit.grid,
                    rowGap = gap,
                    press = PersonChipPress.Save(state.direction, state.typed.money),
                    onPick = { name -> onIntent(AddLoanIntent.OnPersonPicked(name)) },
                    onOther = { onIntent(AddLoanIntent.OnSheetRequested(AddLoanSheet.OtherPerson)) },
                    modifier = Modifier
                        .padding(top = gap, bottom = spacing.s1)
                        .fillMaxWidth()
                        .height(with(density) { fit.gridHeight.toDp() }),
                )
            }
            Keypad(onKey = { key -> onIntent(AddLoanIntent.OnKeyPressed(key)) }, isEnabled = !state.isSaving)
        }
    }
}

@Composable
private fun BoxWithConstraintsScope.addLoanFit(state: AddLoanUiState): AddLoanFit {
    val text: ChipTextRoom = rememberChipTextRoom()
    val initialSize: Dp = chipInitialSize
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val promptHeight: Dp = padLineHeight()
    val density: Density = LocalDensity.current
    val noticeHeight: Dp = when (state.knownPeople) {
        is KnownPeople.Unread -> unreadPeopleNoticeHeight()
        KnownPeople.Loading, is KnownPeople.Loaded -> spacing.s0
    }
    val people: List<String> = state.people

    return remember(people, constraints, text, promptHeight, noticeHeight) {
        with(density) {
            val chipWidth: Int = (constraints.maxWidth - spacing.s2.roundToPx()) / CHIP_COLUMNS
            val optionsHeight: Int = text.heightOf(state.dateLabel, constraints.maxWidth, drawingSize = null)
            val gaps: Int = spacing.s1.roundToPx() * 2 + spacing.s3.roundToPx()
            val linesHeight: Int = promptHeight.roundToPx() + noticeHeight.roundToPx()
            val fixedHeight: Int = gaps + optionsHeight + linesHeight + ShortestKeypadHeight.roundToPx()

            AddLoanRoom(
                spareHeight = constraints.maxHeight - fixedHeight,
                shortestAmount = spacing.s10.roundToPx(),
                tightGap = spacing.s1.roundToPx(),
                looseGap = spacing.s2.roundToPx(),
            ).fit(
                (MOST_ROWS downTo FEWEST_ROWS).map { rows: Int ->
                    text.gridOf(people.take(rows * CHIP_COLUMNS - 1), chipWidth, initialSize)
                },
            )
        }
    }
}

@PreviewAtom
@Composable
private fun AddLoanBodyPreview() {
    EmmTheme {
        AddLoanBody(state = populatedAddLoanState(), onIntent = {})
    }
}

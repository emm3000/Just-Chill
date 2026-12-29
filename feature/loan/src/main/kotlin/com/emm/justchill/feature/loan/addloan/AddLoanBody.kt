package com.emm.justchill.feature.loan.addloan

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.atoms.Keypad
import com.emm.justchill.core.ui.atoms.TypedAmountLine
import com.emm.justchill.core.ui.pad.PadFit
import com.emm.justchill.core.ui.pad.overPadAmount
import com.emm.justchill.core.ui.pad.overPadKeys
import com.emm.justchill.core.ui.pad.rememberPadFit
import com.emm.justchill.core.ui.pad.underPadOptions
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.loan.padLineHeight
import com.emm.justchill.feature.loan.personchooser.OTHER_PERSON_LABEL
import com.emm.justchill.feature.loan.personchooser.PersonChipGrid
import com.emm.justchill.feature.loan.personchooser.PersonChipPress
import com.emm.justchill.feature.loan.personchooser.chipInitialSize

@Composable
internal fun AddLoanBody(state: AddLoanUiState, onIntent: (AddLoanIntent) -> Unit, modifier: Modifier = Modifier) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val density: Density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.padding(horizontal = spacing.s5)) {
        val fit: PadFit<String> = rememberPadFit(
            chipsFor = state.people::take,
            nameOf = { name: String -> name },
            lastLabel = OTHER_PERSON_LABEL,
            drawingSize = chipInitialSize,
            dateLabel = state.dateLabel,
            promptAndNoticeHeight = promptAndNoticeHeight(state.knownPeople),
        )
        val gap: Dp = with(density) { fit.gap.toDp() }

        Column(modifier = Modifier.fillMaxSize()) {
            TypedAmountLine(
                typed = state.typed,
                modifier = Modifier
                    .padding(top = spacing.overPadAmount)
                    .heightIn(max = with(density) { fit.amountMaxHeight.toDp() }),
            )
            Spacer(modifier = Modifier.height(gap))
            AddLoanOptionsRow(
                state = state,
                onRequestSheet = { sheet -> onIntent(AddLoanIntent.OnSheetRequested(sheet)) },
            )
            Spacer(modifier = Modifier.height(spacing.underPadOptions))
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
                        .padding(top = gap, bottom = spacing.overPadKeys)
                        .fillMaxWidth()
                        .height(with(density) { fit.gridHeight.toDp() }),
                )
            }
            Keypad(onKey = { key -> onIntent(AddLoanIntent.OnKeyPressed(key)) }, isEnabled = !state.isSaving)
        }
    }
}

@Composable
private fun promptAndNoticeHeight(knownPeople: KnownPeople): Int = with(LocalDensity.current) {
    val noticeHeight: Dp = when (knownPeople) {
        is KnownPeople.Unread -> unreadPeopleNoticeHeight()
        KnownPeople.Loading, is KnownPeople.Loaded -> LocalEmmSpacing.current.s0
    }
    padLineHeight().roundToPx() + noticeHeight.roundToPx()
}

@PreviewAtom
@Composable
private fun AddLoanBodyPreview() {
    EmmTheme {
        AddLoanBody(state = populatedAddLoanState(), onIntent = {})
    }
}

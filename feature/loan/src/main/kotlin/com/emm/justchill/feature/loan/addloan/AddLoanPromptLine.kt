package com.emm.justchill.feature.loan.addloan

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.feature.loan.PadLine

@Composable
internal fun AddLoanPromptLine(
    prompt: AddLoanPrompt,
    direction: LoanDirection,
    attemptCount: Int,
    modifier: Modifier = Modifier,
) {
    PadLine(
        text = prompt.textFor(direction),
        ink = LocalEmmColors.current.promptInk(prompt),
        isAnnounced = prompt.answersATap,
        announcementCount = attemptCount,
        modifier = modifier,
    )
}

private val AddLoanPrompt.answersATap: Boolean
    get() = when (this) {
        AddLoanPrompt.AmountMissing, AddLoanPrompt.SaveFailed, AddLoanPrompt.AlreadyNoted,
        AddLoanPrompt.AskPersonAgain,
        -> true

        AddLoanPrompt.AskAmount, AddLoanPrompt.AskPerson -> false
    }

private fun EmmColors.promptInk(prompt: AddLoanPrompt): Color = when (prompt) {
    AddLoanPrompt.AskAmount -> textSecondary
    AddLoanPrompt.AmountMissing, AddLoanPrompt.AlreadyNoted -> warning
    AddLoanPrompt.AskPerson, AddLoanPrompt.AskPersonAgain -> textPrimary
    AddLoanPrompt.SaveFailed -> danger
}

@PreviewAtom
@Composable
private fun AddLoanPromptLinePreview() {
    EmmTheme {
        AddLoanPromptLine(prompt = AddLoanPrompt.AskPerson, direction = LoanDirection.Borrowed, attemptCount = 0)
    }
}

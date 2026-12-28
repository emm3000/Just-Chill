package com.emm.justchill.feature.loan.addloan

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.ui.atoms.rememberFailureToldOncePerCount
import com.emm.justchill.core.ui.preview.PreviewAtom
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import com.emm.justchill.core.ui.theme.LocalEmmType

@Composable
internal fun addLoanPromptHeight(): Dp = with(LocalDensity.current) { LocalEmmType.current.titleM.lineHeight.toDp() }

@Composable
internal fun AddLoanPromptLine(
    prompt: AddLoanPrompt,
    direction: LoanDirection,
    attemptCount: Int,
    modifier: Modifier = Modifier,
) {
    val text: String = prompt.textFor(direction)
    val toldText: String? = rememberFailureToldOncePerCount(text, attemptCount)
    val style: TextStyle = LocalEmmType.current.titleM

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(addLoanPromptHeight())
            .semantics(mergeDescendants = true) {
                if (prompt.answersATap) liveRegion = LiveRegionMode.Polite
                if (toldText != null) contentDescription = toldText
            },
    ) {
        Text(
            text = text,
            style = style,
            color = LocalEmmColors.current.promptInk(prompt),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize / 2, maxFontSize = style.fontSize),
            modifier = Modifier.semantics { hideFromAccessibility() },
        )
    }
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

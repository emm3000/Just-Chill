package com.emm.justchill.feature.home.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.home.LineReference
import com.emm.justchill.feature.home.MonthAnswer

@Composable
internal fun MonthAnswerSection(
    answer: MonthAnswer,
    lineHeight: Dp,
    isLimitNoticeAllowed: Boolean,
    onRetryLimit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val unreadableLimit: LineReference.UnreadableLimit? = answer.unreadableLimit

    Column(modifier = modifier) {
        if (unreadableLimit == null || answer.isSpendTheFigure) AnswerHeadline(answer = answer)
        if (unreadableLimit != null && isLimitNoticeAllowed) {
            UnreadableLimitNotice(
                isRetrying = unreadableLimit.isRetrying,
                onRetry = onRetryLimit,
                modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s2),
            )
        }
        MonthLine(answer = answer, lineHeight = lineHeight, modifier = Modifier.padding(top = spacing.s2))
        AmountsUnderTheLine(
            answer = answer,
            modifier = Modifier.padding(start = spacing.s5, top = spacing.s4, end = spacing.s5),
        )
    }
}

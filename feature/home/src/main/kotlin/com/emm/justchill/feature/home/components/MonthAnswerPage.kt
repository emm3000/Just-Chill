package com.emm.justchill.feature.home.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.ui.atoms.OutdatedRowsNotice
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.home.LineReference
import com.emm.justchill.feature.home.MonthAnswer
import com.emm.justchill.feature.home.ReadFailure

private val RoomForTheTallLine: Dp = 600.dp

private val TallLineHeight: Dp = 168.dp

private val ShortLineHeight: Dp = 112.dp

@Composable
internal fun MonthAnswerPage(
    answer: MonthAnswer,
    failure: ReadFailure?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val isFirstDay: Boolean = answer.reference == LineReference.FirstDayOfLedger

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val lineHeight: Dp = if (isFirstDay || maxHeight < RoomForTheTallLine) ShortLineHeight else TallLineHeight

        Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = spacing.s6)) {
            if (failure != null) {
                OutdatedRowsNotice(
                    text = "No pudimos volver a leer tus movimientos.",
                    isRetrying = failure.isRetrying,
                    onRetry = onRetry,
                    modifier = Modifier.padding(horizontal = spacing.s5, vertical = spacing.s2),
                )
            }
            SpentHeadline(answer = answer)
            MonthLine(answer = answer, lineHeight = lineHeight, modifier = Modifier.padding(top = spacing.s2))
            if (answer.income != Money.Zero) {
                IncomeAndNet(
                    income = answer.income,
                    net = answer.net,
                    modifier = Modifier.padding(start = spacing.s5, top = spacing.s4, end = spacing.s5),
                )
            }
        }
    }
}

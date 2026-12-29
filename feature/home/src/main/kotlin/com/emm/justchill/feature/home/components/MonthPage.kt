package com.emm.justchill.feature.home.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.ui.navigation.BottomBarSpace
import com.emm.justchill.core.ui.theme.EmmSpacing
import com.emm.justchill.core.ui.theme.LocalEmmSpacing
import com.emm.justchill.feature.home.HomePage
import com.emm.justchill.feature.home.LineReference
import com.emm.justchill.feature.home.ReadFailure

private val RoomForTheTallLine: Dp = 600.dp

private val TallLineHeight: Dp = 168.dp

private val ShortLineHeight: Dp = 112.dp

@Composable
internal fun MonthPage(
    page: HomePage.Answered,
    listState: LazyListState,
    failure: ReadFailure?,
    onRetry: () -> Unit,
    onOpenTransaction: (TransactionId) -> Unit,
    onSetLimit: () -> Unit,
    onDeclineLimit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing: EmmSpacing = LocalEmmSpacing.current
    val isFirstDay: Boolean = page.answer.reference == LineReference.FirstDayOfLedger

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isShortForTheLine: Boolean = maxHeight - BottomBarSpace < RoomForTheTallLine
        val lineHeight: Dp = if (isFirstDay || isShortForTheLine) ShortLineHeight else TallLineHeight

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = BottomBarSpace + spacing.s6),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "answer", contentType = "answer") {
                Column {
                    if (failure != null) {
                        OutdatedPageNotice(
                            isRetrying = failure.isRetrying,
                            isLimitUnreadable = page.answer.unreadableLimit != null,
                            onRetry = onRetry,
                        )
                    }
                    MonthAnswerSection(
                        answer = page.answer,
                        lineHeight = lineHeight,
                        isLimitNoticeAllowed = failure == null,
                        onRetryLimit = onRetry,
                    )
                    if (page.isLimitOffered) {
                        LimitOfferCard(
                            onSetLimit = onSetLimit,
                            onDecline = onDeclineLimit,
                            modifier = Modifier.padding(start = spacing.s5, top = spacing.s5, end = spacing.s5),
                        )
                    }
                }
            }
            if (page.days.isEmpty()) {
                item(key = "empty-month", contentType = "empty-month") { EmptyMonth(answer = page.answer) }
            }
            dayItems(days = page.days, onOpenTransaction = onOpenTransaction)
        }
    }
}

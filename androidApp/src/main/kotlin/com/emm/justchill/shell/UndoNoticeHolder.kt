package com.emm.justchill.shell

import androidx.navigation3.runtime.NavKey
import com.emm.justchill.core.ledger.LedgerWrites
import com.emm.justchill.core.ui.navigation.AppRoute
import com.emm.justchill.core.ui.navigation.NoticeFreeRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

internal val NOTICE_TIME: Duration = 10.seconds

internal class UndoNoticeHolder(
    private val scope: CoroutineScope,
    private val timeSource: TimeSource,
    private val ledgerWrites: LedgerWrites,
) {

    private val _state: MutableStateFlow<UndoNoticeState?> = MutableStateFlow(null)
    val state: StateFlow<UndoNoticeState?> = _state.asStateFlow()

    private val _effect: Channel<UndoNoticeEffect> = Channel(Channel.BUFFERED, onUndeliveredElement = ::sendEffect)
    val effect: Flow<UndoNoticeEffect> = _effect.receiveAsFlow()

    private var timeLimit: Duration = NOTICE_TIME
    private var startedAt: TimeMark = timeSource.markNow()
    private var writesWhenShown: Long = ledgerWrites.count.value
    private var senderPage: NoticeFreeRoute? = null
    private var ending: Job? = null

    private val isTimeOver: Boolean
        get() = startedAt.elapsedNow() >= timeLimit

    private val hasLedgerMovedOn: Boolean
        get() = ledgerWrites.count.value != writesWhenShown

    fun show(notice: UndoNotice, sentFrom: NavKey) {
        senderPage = sentFrom as? NoticeFreeRoute
        writesWhenShown = ledgerWrites.count.value
        showWithItsWholeTime(UndoNoticeState(notice, UndoProgress.Offered))
    }

    fun keepFor(limit: Duration) {
        if (timeLimit.isInfinite()) startedAt = timeSource.markNow()
        timeLimit = limit
        endWhenDue()
    }

    fun followTopRoute(route: NavKey) {
        val page: NoticeFreeRoute? = route as? NoticeFreeRoute
        if (page == null) senderPage = null
        if (page != senderPage) end()
    }

    fun undo(notice: UndoNotice) {
        val shown: UndoNoticeState? = _state.value
        if (shown?.notice !== notice || shown.progress == UndoProgress.Undoing) return
        if (isTimeOver || hasLedgerMovedOn) return end()
        ending?.cancel()
        _state.value = UndoNoticeState(notice, UndoProgress.Undoing)
        scope.launch { settle(notice, isUndone = ledgerWrites.withoutCounting(notice::tryToUndo)) }
    }

    fun end() {
        ending?.cancel()
        _state.value = null
    }

    private fun settle(notice: UndoNotice, isUndone: Boolean) {
        val isStillShown: Boolean = _state.value?.notice === notice
        if (!isUndone && isStillShown && !hasLedgerMovedOn) {
            return showWithItsWholeTime(UndoNoticeState(notice, UndoProgress.Failed))
        }
        if (isStillShown) end()
        if (!isUndone) sendEffect(UndoNoticeEffect.SayUndoFailed)
        if (isUndone && isStillShown) openThePageThatAsksAgain(notice)
    }

    private fun openThePageThatAsksAgain(notice: UndoNotice) {
        val page: AppRoute = notice.pageAfterUndo ?: return
        sendEffect(UndoNoticeEffect.OpenPage(page))
    }

    private fun sendEffect(effect: UndoNoticeEffect) {
        scope.launch { _effect.send(effect) }
    }

    private fun showWithItsWholeTime(shown: UndoNoticeState) {
        startedAt = timeSource.markNow()
        _state.value = shown
        endWhenDue()
    }

    private fun endWhenDue() {
        ending?.cancel()
        val shown: UndoNoticeState? = _state.value
        if (shown == null || shown.progress == UndoProgress.Undoing) return
        if (isTimeOver) return end()
        ending = scope.launch {
            withTimeoutOrNull(timeLimit - startedAt.elapsedNow()) {
                ledgerWrites.count.first { writes -> writes != writesWhenShown }
            }
            end()
        }
    }
}

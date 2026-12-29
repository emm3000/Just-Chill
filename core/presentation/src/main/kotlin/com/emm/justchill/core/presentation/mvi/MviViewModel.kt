package com.emm.justchill.core.presentation.mvi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emm.justchill.core.domain.shared.error.DomainException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val COLLECTOR_RETRIES = 3
private const val COLLECTOR_RETRY_BASE_DELAY_MS = 200L

abstract class MviViewModel<S : UiState, I : UiIntent, E : UiEffect>(protected val initialState: S) : ViewModel() {

    private val _state: MutableStateFlow<S> = MutableStateFlow(initialState)
    val state: StateFlow<S> = _state.asStateFlow()

    private val _effect: Channel<E> = Channel(Channel.BUFFERED, onUndeliveredElement = ::sendEffect)
    val effect: Flow<E> = _effect.receiveAsFlow()

    protected val currentState: S get() = _state.value

    protected fun updateState(reducer: S.() -> S) {
        _state.update { it.reducer() }
    }

    protected fun sendEffect(effect: E) {
        viewModelScope.launch { _effect.send(effect) }
    }

    protected fun launchSafe(onError: (DomainException) -> E?, block: suspend () -> Unit): Job =
        viewModelScope.launch { funnel(onError, block) }

    protected fun <T> Flow<T>.launchSafeIn(onError: (DomainException) -> E?): Job =
        viewModelScope.launch { funnel(onError) { retryUnlessCancelled().collect() } }

    private fun <T> Flow<T>.retryUnlessCancelled(): Flow<T> {
        var retriesSinceLastValue: Int = 0
        return onEach { retriesSinceLastValue = 0 }.retryWhen { cause: Throwable, _: Long ->
            val isRetryable: Boolean = cause !is CancellationException && retriesSinceLastValue < COLLECTOR_RETRIES
            if (isRetryable) delay(COLLECTOR_RETRY_BASE_DELAY_MS shl retriesSinceLastValue++)
            isRetryable
        }
    }

    @Suppress("TooGenericExceptionCaught")
    private suspend fun funnel(onError: (DomainException) -> E?, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: DomainException) {
            tell(e, onError)
        } catch (e: Exception) {
            tell(DomainException.Unknown(e), onError)
        }
    }

    private fun tell(failure: DomainException, onError: (DomainException) -> E?) {
        try {
            onError(failure)?.let(::sendEffect)
        } finally {
            if (failure.isDefect) DefectReports.report(failure)
        }
    }

    abstract fun onIntent(intent: I)
}

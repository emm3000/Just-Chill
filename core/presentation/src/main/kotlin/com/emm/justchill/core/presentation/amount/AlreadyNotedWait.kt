package com.emm.justchill.core.presentation.amount

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest

const val TIME_TO_READ_ALREADY_NOTED_MS: Long = 1_500L

fun Flow<Boolean>.onceAlreadyNotedIsRead(offerAnother: () -> Unit): Flow<Unit> = distinctUntilChanged()
    .mapLatest { isWaitingUnderItsWords: Boolean ->
        if (isWaitingUnderItsWords) {
            delay(TIME_TO_READ_ALREADY_NOTED_MS)
            offerAnother()
        }
    }

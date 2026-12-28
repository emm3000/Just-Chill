package com.emm.justchill.feature.home.limitpad

sealed interface LimitAttempt {

    data object None : LimitAttempt

    data class Running(val change: LimitChange) : LimitAttempt

    data object Refused : LimitAttempt

    data class Failed(val change: LimitChange) : LimitAttempt
}

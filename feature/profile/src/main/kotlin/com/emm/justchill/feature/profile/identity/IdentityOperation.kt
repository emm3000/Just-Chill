package com.emm.justchill.feature.profile.identity

sealed interface IdentityOperation {

    data object None : IdentityOperation

    data object SigningOut : IdentityOperation

    data class Deletion(val isRunning: Boolean = false, val failure: String? = null, val failureCount: Int = 0) :
        IdentityOperation {

        fun started(): Deletion = copy(isRunning = true, failure = null)

        fun failed(reason: String): Deletion =
            Deletion(isRunning = false, failure = reason, failureCount = failureCount + 1)
    }
}

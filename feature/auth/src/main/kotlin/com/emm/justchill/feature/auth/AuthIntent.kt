package com.emm.justchill.feature.auth

import com.emm.justchill.core.presentation.mvi.UiIntent

sealed interface AuthIntent : UiIntent {
    data class EmailChanged(val value: String) : AuthIntent {
        override fun toString(): String = "EmailChanged"
    }

    data class PasswordChanged(val value: String) : AuthIntent {
        override fun toString(): String = "PasswordChanged"
    }

    data object ToggleMode : AuthIntent
    data class Submit(val email: String, val password: String) : AuthIntent {
        override fun toString(): String = "Submit"
    }

    data object Back : AuthIntent
    data object OpenEmailApp : AuthIntent
    data object ResendEmail : AuthIntent
    data object BackToSignIn : AuthIntent
    data object GoogleSignInClicked : AuthIntent
}

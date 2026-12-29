package com.emm.justchill.feature.auth

internal data class AskedSignIn(val mode: AuthMode, val email: String, val password: String)

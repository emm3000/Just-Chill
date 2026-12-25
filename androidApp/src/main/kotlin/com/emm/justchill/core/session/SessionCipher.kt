package com.emm.justchill.core.session

internal interface SessionCipher {

    fun encrypt(plaintext: String): String

    fun decrypt(payload: String): Result<String>
}

package com.emm.justchill.core.session

import java.util.Base64

private const val PAYLOAD_SEPARATOR = '.'

private const val IV_BYTE_COUNT = 12

internal object SessionPayloadCodec {

    fun wrap(iv: ByteArray, ciphertext: ByteArray): String = "${encode(iv)}$PAYLOAD_SEPARATOR${encode(ciphertext)}"

    fun unwrap(payload: String): Pair<ByteArray, ByteArray> {
        val separator = payload.indexOf(PAYLOAD_SEPARATOR)
        require(separator >= 0) { "Payload carries no separator" }
        val iv = decode(payload.substring(0, separator))
        require(iv.size == IV_BYTE_COUNT) { "IV is ${iv.size} bytes, expected $IV_BYTE_COUNT" }
        return iv to decode(payload.substring(separator + 1))
    }

    private fun encode(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)

    private fun decode(value: String): ByteArray = Base64.getDecoder().decode(value)
}

package com.emm.justchill.feature.loan

internal fun paymentRequestMessage(remaining: String, note: String?): String {
    val reason: String = if (note == null) "" else " por «$note»"
    return "Me debes $remaining$reason, ¿me yapeas?"
}

package com.emm.justchill.feature.loan

internal fun paymentRequestMessage(remaining: String, loanName: String?): String {
    val reason: String = if (loanName == null) "" else " por «$loanName»"
    return "Me debes $remaining$reason, ¿me yapeas?"
}

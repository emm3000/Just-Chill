package com.emm.justchill.feature.loan.addpayment

internal class AddPaymentRoom(spareHeight: Int, amountMinHeight: Int, keypadMinHeight: Int) {

    private val extraHeight: Int = (spareHeight - amountMinHeight - keypadMinHeight).coerceAtLeast(0)

    val keypadMaxHeight: Int = keypadMinHeight + extraHeight / 4

    val amountMaxHeight: Int = amountMinHeight + extraHeight - extraHeight / 4
}

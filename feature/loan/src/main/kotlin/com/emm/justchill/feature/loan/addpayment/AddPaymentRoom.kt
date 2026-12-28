package com.emm.justchill.feature.loan.addpayment

internal class AddPaymentRoom(spareHeight: Int, shortestAmount: Int, shortestKeypad: Int) {

    private val extraHeight: Int = (spareHeight - shortestAmount - shortestKeypad).coerceAtLeast(0)

    val tallestKeypad: Int = shortestKeypad + extraHeight / 4

    val tallestAmount: Int = shortestAmount + extraHeight - extraHeight / 4
}

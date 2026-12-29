package com.emm.justchill.core.presentation.format

import kotlin.math.abs
import kotlin.math.round

object NumberFormatEs {

    private const val GROUP = ','
    private const val DECIMAL = '.'

    private const val DIGITS_PER_GROUP = 3

    private fun groupDigits(digits: String): String {
        if (digits.length <= DIGITS_PER_GROUP) return digits
        val sb = StringBuilder()
        val firstGroup: Int = digits.length % DIGITS_PER_GROUP
        var index: Int = 0
        if (firstGroup > 0) {
            sb.append(digits, 0, firstGroup)
            index = firstGroup
        }
        while (index < digits.length) {
            if (sb.isNotEmpty()) sb.append(GROUP)
            sb.append(digits, index, index + DIGITS_PER_GROUP)
            index += DIGITS_PER_GROUP
        }
        return sb.toString()
    }

    fun integer(nonNegative: Long): String = groupDigits(nonNegative.toString())

    fun integerRounded(value: Double): String = groupDigits(round(abs(value)).toLong().toString())

    private const val CENTS_PER_SOL = 100L

    fun cents(cents: Long): String {
        val abs: Long = abs(cents)
        val grouped: String = groupDigits((abs / CENTS_PER_SOL).toString())
        val centsStr: String = (abs % CENTS_PER_SOL).toString().padStart(2, '0')
        return "$grouped$DECIMAL$centsStr"
    }
}

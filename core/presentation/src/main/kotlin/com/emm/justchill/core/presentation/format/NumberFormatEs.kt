package com.emm.justchill.core.presentation.format

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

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

    // Takes no negative and does not check: -123456 comes out as "-,123,456".
    fun integer(value: Long): String = groupDigits(value.toString())

    fun integerRounded(value: Double): String = groupDigits(roundHalfEven(abs(value)).toString())

    private const val MIDPOINT = 0.5

    private fun roundHalfEven(value: Double): Long {
        val floorValue: Double = floor(value)
        val diff: Double = value - floorValue
        val floorLong: Long = floorValue.toLong()
        return when {
            diff < MIDPOINT -> floorLong
            diff > MIDPOINT -> floorLong + 1
            floorLong % 2 == 0L -> floorLong
            else -> floorLong + 1
        }
    }

    private const val CENTS_PER_SOL = 100L

    // Drops the sign: a caller whose amount can be negative writes it.
    fun cents(cents: Long): String {
        val abs: Long = abs(cents)
        val grouped: String = groupDigits((abs / CENTS_PER_SOL).toString())
        val centsStr: String = (abs % CENTS_PER_SOL).toString().padStart(2, '0')
        return "$grouped$DECIMAL$centsStr"
    }

    fun decimal2(value: Double): String = cents((abs(value) * CENTS_PER_SOL).roundToLong())
}
